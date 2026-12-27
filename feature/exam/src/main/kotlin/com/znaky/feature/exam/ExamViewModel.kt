package com.znaky.feature.exam

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.znaky.core.domain.StartExamUseCase
import com.znaky.core.domain.exam.ExamAttempt
import com.znaky.core.domain.exam.ExamAttempts
import com.znaky.core.domain.exam.ExamClock
import com.znaky.core.domain.exam.ExamRules
import com.znaky.core.domain.exam.ExamSession
import com.znaky.core.domain.plan.ExamPlanner
import com.znaky.core.domain.readiness.ReadinessCalculator
import com.znaky.core.domain.repository.ProgressRepository
import com.znaky.core.domain.repository.QuestionRepository
import com.znaky.core.domain.repository.SettingsRepository
import com.znaky.core.domain.review.SimilarQuestionsUseCase
import com.znaky.core.model.AnswerRecord
import com.znaky.core.model.ExamResult
import com.znaky.core.model.OfficialSource
import com.znaky.core.model.Vehicle
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

sealed interface ExamUiState {
    data object Loading : ExamUiState
    /** No exam in this course: the screen goes back to the course. */
    data object NotEnoughQuestions : ExamUiState
    data class Running(val session: ExamSession, val remainingSeconds: Int) : ExamUiState
}

/** An exam taken before. */
@Immutable
data class PastExam(val finishedAtMillis: Long, val correct: Int, val total: Int, val passed: Boolean, val interrupted: Boolean = false)

/** The «Іспит» tab. */
@Immutable
data class ExamHomeState(
    val vehicle: Vehicle,
    val rules: ExamRules,
    /** Whether the course has questions for an exam at all. */
    val available: Boolean,
    /** Days to the exam, or null while its date is not chosen. */
    val daysLeft: Int?,
    /** Latest first. */
    val past: List<PastExam>,
    /** Order the questions come from; null for the boat course, whose texts are on their own page. */
    val bank: OfficialSource? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ExamHomeViewModel @Inject constructor(
    questions: QuestionRepository,
    settings: SettingsRepository,
    progress: ProgressRepository,
    calculator: ReadinessCalculator,
    attempts: ExamAttempts,
) : ViewModel() {
    /** The previous attempt was cut off by a restart of the phone. */
    private val _interrupted = MutableStateFlow(false)
    val interrupted: StateFlow<Boolean> = _interrupted.asStateFlow()

    // The course can change behind the tab, in the settings.
    private val course = settings.licenseCategory.mapLatest { category ->
        runCatching { questions.ensureContentLoaded() }
        Triple(category, questions.getQuestionPool(category).isNotEmpty(), questions.getSources()?.bank?.takeIf { !category.isWater })
    }

    val state: StateFlow<ExamHomeState?> = combine(course, settings.examDate, progress.observeExamResults()) { (category, available, bank), date, exams ->
        val today = LocalDate.now().toEpochDay()
        ExamHomeState(
            vehicle = category.vehicle,
            rules = ExamRules.of(category),
            available = available,
            daysLeft = date?.takeIf { it >= today }?.let { ExamPlanner.daysLeft(today, it) },
            past = exams.sortedByDescending { it.finishedAtMillis }.take(PAST_EXAMS)
                .map { PastExam(it.finishedAtMillis, it.correctAnswers, it.totalQuestions, it.passed, calculator.isInterrupted(it)) },
            bank = bank,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    init {
        viewModelScope.launch { _interrupted.value = attempts.takeInterrupted() }
    }

    private companion object {
        const val PAST_EXAMS = 10
    }
}

@HiltViewModel
class ExamViewModel @Inject constructor(
    private val startExam: StartExamUseCase,
    private val questions: QuestionRepository,
    private val progress: ProgressRepository,
    private val attempts: ExamAttempts,
    private val clock: ExamClock,
    private val similarQuestions: SimilarQuestionsUseCase,
) : ViewModel() {
    /** Calendar start of the attempt, for the history. */
    private var startedAtWallMillis = 0L
    private val _state = MutableStateFlow<ExamUiState>(ExamUiState.Loading)
    val state: StateFlow<ExamUiState> = _state.asStateFlow()

    /** What the mistakes review needs: verbatim clauses of the Rules and topic titles (= ПДР section titles). */
    private val _review = MutableStateFlow(ReviewData())
    val review: StateFlow<ReviewData> = _review.asStateFlow()

    val bookmarks: StateFlow<Set<String>> = progress.observeBookmarks().map { it.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    init {
        viewModelScope.launch {
            questions.ensureContentLoaded()
            launch {
                val rules = questions.getRuleClauses()
                val titles = questions.observeTopics().first().associate { it.id to it.title }
                _review.update { it.copy(rules = rules, topicTitles = titles) }
            }
            launch {
                progress.observeReviewCards().collect { cards ->
                    _review.update { data -> data.copy(dueDays = cards.associate { it.questionId to it.dueEpochDay }) }
                }
            }
            // An attempt cut off when the system closed the app goes on with the time that is really left.
            val attempt = attempts.resume() ?: startExam()?.also { attempts.save(it) }
            if (attempt == null) {
                _state.value = ExamUiState.NotEnoughQuestions
                return@launch
            }
            launch {
                val similar = similarQuestions(attempt.session.questions, onlyUnseen = true)
                _review.update { it.copy(similar = similar) }
            }
            startedAtWallMillis = attempt.startedAtWallMillis
            val now = clock.elapsedMillis()
            _state.value = ExamUiState.Running(attempt.session, attempt.session.remainingSeconds(now))
            update(attempt.session.tick(now))
            runTimer()
        }
    }

    private suspend fun runTimer() {
        while (viewModelScope.isActive) {
            val running = _state.value as? ExamUiState.Running ?: return
            if (running.session.isFinished) return
            delay(running.session.millisToNextSecond(clock.elapsedMillis()))
            refresh()
        }
    }

    /** Brings the time up to date, also when the learner returns to the app. */
    fun refresh() {
        val running = _state.value as? ExamUiState.Running ?: return
        if (!running.session.isFinished) update(running.session.tick(clock.elapsedMillis()))
    }

    fun answer(answerId: String) {
        val running = _state.value as? ExamUiState.Running ?: return
        val question = running.session.currentQuestion ?: return
        val next = running.session.answer(question.id, answerId, clock.elapsedMillis())
        if (next.answers[question.id] == answerId && question.id !in running.session.answers) {
            viewModelScope.launch {
                progress.recordAnswer(AnswerRecord(question.id, answerId, question.isCorrect(answerId), clock.wallMillis()))
            }
        }
        update(next)
    }

    fun goTo(index: Int) {
        val running = _state.value as? ExamUiState.Running ?: return
        update(running.session.goTo(index))
    }

    fun toggleBookmark(questionId: String) {
        val saved = questionId in bookmarks.value
        viewModelScope.launch { progress.setBookmarked(questionId, !saved) }
    }

    fun abandon() {
        val running = _state.value as? ExamUiState.Running ?: return
        update(running.session.abandon(clock.elapsedMillis()))
    }

    private fun update(session: ExamSession) {
        val previous = (_state.value as? ExamUiState.Running)?.session
        _state.value = ExamUiState.Running(session, session.remainingSeconds(clock.elapsedMillis()))
        when {
            session === previous -> Unit
            !session.isFinished -> viewModelScope.launch { attempts.save(ExamAttempt(session, startedAtWallMillis)) }
            previous?.isFinished == false -> saveResult(session)
        }
    }

    private fun saveResult(session: ExamSession) = viewModelScope.launch {
        // The app may have been closed after saving the result but before the attempt was cleared.
        if (progress.observeExamResults().first().none { it.startedAtMillis == startedAtWallMillis }) {
            progress.saveExamResult(
                ExamResult(
                    startedAtMillis = startedAtWallMillis,
                    finishedAtMillis = startedAtWallMillis + session.durationMillis,
                    totalQuestions = session.questions.size,
                    correctAnswers = session.correctAnswers,
                    mistakes = session.mistakes,
                    passed = session.isPassed,
                ),
            )
        }
        attempts.clear()
    }
}
