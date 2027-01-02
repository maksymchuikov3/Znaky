package com.znaky.feature.practice

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.znaky.core.domain.plan.PlanSessionUseCase
import com.znaky.core.domain.repository.ProgressRepository
import com.znaky.core.domain.repository.QuestionRepository
import com.znaky.core.domain.repository.SettingsRepository
import com.znaky.core.domain.resume.AfterTest
import com.znaky.core.domain.resume.ObserveResumeUseCase
import com.znaky.core.domain.resume.ResumeStore
import com.znaky.core.domain.resume.StoredPractice
import com.znaky.core.domain.resume.testedNumber
import com.znaky.core.domain.review.SimilarQuestion
import com.znaky.core.domain.review.SimilarQuestionsUseCase
import com.znaky.core.model.AnswerRecord
import com.znaky.core.model.ExamBlock
import com.znaky.core.model.Question
import com.znaky.core.model.ReviewCard
import com.znaky.core.model.BOAT_TOPIC_PREFIX
import com.znaky.core.model.MOTO_TOPIC_PREFIX
import com.znaky.core.model.Topic
import com.znaky.core.model.isOther
import com.znaky.core.model.shortTitle
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

/** Questions in a «20 випадкових» session. */
internal const val RANDOM_COUNT = 20

data class PracticeUiState(
    val mode: String = PracticeMode.TOPIC,
    val title: String = "",
    val isLoading: Boolean = true,
    val questions: List<Question> = emptyList(),
    /** Questions the session started with; the ones after them are second tries of mistakes. */
    val goal: Int = 0,
    val index: Int = 0,
    val selectedAnswerId: String? = null,
    /** Per question: true/false once answered, null before. */
    val results: List<Boolean?> = emptyList(),
    /** Topic id to its label, e.g. «Розділ 16 · Проїзд перехресть». */
    val topicLabels: Map<String, String> = emptyMap(),
    /** Rule point to clause text, quoted under the explanation. */
    val rules: Map<String, String> = emptyMap(),
    /** Question id to another official question on the same clause; filled soon after the session opens. */
    val similar: Map<String, SimilarQuestion> = emptyMap(),
    /** Time of the latest mistake per question, captured when the session starts. */
    val lastMistakes: Map<String, Long> = emptyMap(),
    /** Repetition cards as they were when the session started. */
    val cards: Map<String, ReviewCard> = emptyMap(),
    /** The card of the current question before and after the answer. */
    val cardBefore: ReviewCard? = null,
    val cardAfter: ReviewCard? = null,
    /** The right answer is marked as not certain. */
    val doubtful: Boolean = false,
    val isFinished: Boolean = false,
    /** Once finished: questions still to repeat today and the nearest later day with some. */
    val dueLeft: Int? = null,
    val nextDueDay: Long? = null,
    /** The answers given, second tries left out. */
    val given: Map<String, String> = emptyMap(),
    /** The test of a section or of another topic is finished: what it was and what comes next. */
    val after: AfterTest? = null,
    /** Such a test: its result leads on through the course. */
    val inCourse: Boolean = false,
    /** The unfinished session cannot go on: an update of the bank changed its questions. */
    val isOutdated: Boolean = false,
) {
    val current: Question? get() = questions.getOrNull(index)
    val revealed: Boolean get() = selectedAnswerId != null
    val isRetry: Boolean get() = index >= goal
    /** What «Розібрати» goes through: the mistakes of this session only. */
    val mistakes: List<Question> get() = questions.take(goal).filterIndexed { i, _ -> results.getOrNull(i) == false }
    val correctCount: Int get() = results.take(goal).count { it == true }

    /** Sessions of the repetition queue: they show the next date and ask a mistake once more at the end. */
    val isTracked: Boolean get() = mode == PracticeMode.REVIEW || mode == PracticeMode.MISTAKES || mode == PracticeMode.PLAN

    /** The current question was a mistake and comes once more at the end of this session. */
    val comesBack: Boolean get() = isTracked && !isRetry && results.getOrNull(index) == false

    /** Doubt matters only when the next date is later than tomorrow. */
    fun canDoubt(today: Long): Boolean = results.getOrNull(index) == true && (doubtful || (cardAfter?.dueEpochDay ?: 0L) > today + 1)
}

internal fun ExamBlock.shortTitle() = when (this) {
    ExamBlock.TRAFFIC_RULES -> "ПДР"
    ExamBlock.ROAD_SAFETY -> "Безпека руху"
    ExamBlock.VEHICLE -> "Будова авто"
    ExamBlock.FIRST_AID -> "Домедична допомога"
}

/** «Розділ 16 · Проїзд перехресть» for rule sections, the name alone for topics outside them, «Мото · …», «Судноводій · …» for the extra courses, «Будова авто · Гальма» otherwise. */
internal fun Topic.label(): String = when {
    id.startsWith(MOTO_TOPIC_PREFIX) -> "Мото · $title"
    id.startsWith(BOAT_TOPIC_PREFIX) -> "Судноводій · $title"
    isOther -> shortTitle
    number.substringBefore('.').toIntOrNull() != null -> "Розділ $number · $title"
    else -> "${block.shortTitle()} · $title"
}

@HiltViewModel
class PracticeViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val questions: QuestionRepository,
    private val progress: ProgressRepository,
    private val settings: SettingsRepository,
    private val planSession: PlanSessionUseCase,
    private val similarQuestions: SimilarQuestionsUseCase,
    private val resume: ResumeStore,
    private val course: ObserveResumeUseCase,
) : ViewModel() {
    private val route = savedStateHandle.toRoute<PracticeRoute>()
    private val _state = MutableStateFlow(PracticeUiState(mode = route.mode))
    val state: StateFlow<PracticeUiState> = _state.asStateFlow()

    val bookmarks: StateFlow<Set<String>> = progress.observeBookmarks()
        .map { it.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    /** The latest write of an answer or its doubt mark; the next one waits for it. */
    private var writing: Job? = null

    init {
        // The same test or «20 випадкових» goes on where it was left; other sessions are made anew from what is left
        // of them. Any session goes on after the system closed the app in the middle of it.
        if (route.mode == PracticeMode.TOPIC || route.mode == PracticeMode.RANDOM || savedStateHandle.get<Boolean>(KEY_ANSWERED) == true) restore() else load(route.count, route.topicId)
    }

    private suspend fun vehicle() = settings.licenseCategory.first().vehicle

    /** The ПДР section or other topic this session is the test of, if it is one. */
    private suspend fun section(): Int? {
        if (route.mode != PracticeMode.TOPIC || route.filter != null && route.filter != TopicFilter.NEW) return null
        return questions.observeTopics().first().testedNumber(route.topicId)
    }

    private fun StoredPractice.isThisSession() =
        mode == route.mode && topicId == route.topicId && filter == route.filter && count == route.count && isCurrent(LocalDate.now().toEpochDay())

    /** The same questions in the same order with the answers given; a new session when nothing is saved. */
    private fun restore() {
        viewModelScope.launch {
            questions.ensureContentLoaded()
            val vehicle = vehicle()
            val sectionTest = section() != null
            val saved = resume.observePractice(vehicle, sectionTest).first()?.takeIf { it.isThisSession() }
            if (saved == null) {
                load(route.count, route.topicId)
                return@launch
            }
            val list = questions.getQuestions(saved.questionIds).mapNotNull { q ->
                val order = saved.answerOrder[q.id].orEmpty()
                q.takeIf { it.answers.map { a -> a.id }.toSet() == order.toSet() }?.copy(answers = order.mapNotNull { id -> q.answers.firstOrNull { it.id == id } })
            }
            val current = list.getOrNull(saved.index)
            if (current == null || list.size != saved.questionIds.size || saved.results.size != list.size) {
                resume.clearPractice(vehicle, sectionTest)
                _state.value = PracticeUiState(mode = route.mode, title = saved.name, isLoading = false, isOutdated = true)
                return@launch
            }
            val revealed = saved.selectedAnswerId != null
            val cards = progress.observeReviewCards().first().associateBy { it.questionId }
            val mistakes = progress.observeLastMistakes().first()
            _state.value = PracticeUiState(
                mode = route.mode,
                title = saved.name,
                isLoading = false,
                questions = list,
                goal = saved.goal,
                index = saved.index,
                selectedAnswerId = saved.selectedAnswerId,
                results = saved.results,
                topicLabels = questions.observeTopics().first().associate { it.id to it.label() },
                rules = questions.getRuleClauses(),
                lastMistakes = if (revealed) mistakes - current.id else mistakes,
                // The reason above the question is the one before its answer.
                cards = if (revealed) saved.cardBefore?.let { cards + (current.id to it) } ?: (cards - current.id) else cards,
                cardBefore = saved.cardBefore,
                cardAfter = if (revealed) cards[current.id] else null,
                doubtful = saved.doubtful,
                given = saved.given,
                inCourse = sectionTest,
            )
            findSimilar(list)
        }
    }

    /** Keeps the unfinished session and marks a finished section test; called after every answer and step. */
    private suspend fun keep(s: PracticeUiState) {
        val section = section()
        if (s.isFinished) {
            savedStateHandle[KEY_ANSWERED] = false
            resume.clearPractice(vehicle(), section != null)
            if (section != null) {
                resume.markTested(vehicle(), section)
                val after = course.after(section)
                _state.update { if (it.isFinished) it.copy(after = after) else it }
            }
            return
        }
        savedStateHandle[KEY_ANSWERED] = true
        resume.savePractice(
            vehicle(),
            StoredPractice(
                mode = route.mode, topicId = route.topicId, filter = route.filter, count = route.count, title = route.title, name = s.title,
                questionIds = s.questions.map { it.id },
                answerOrder = s.questions.associate { q -> q.id to q.answers.map { it.id } },
                goal = s.goal, index = s.index, selectedAnswerId = s.selectedAnswerId, results = s.results,
                cardBefore = s.cardBefore, doubtful = s.doubtful,
                daily = route.mode == PracticeMode.PLAN || route.mode == PracticeMode.REVIEW,
                epochDay = LocalDate.now().toEpochDay(), savedAtMillis = System.currentTimeMillis(),
                section = section, given = s.given,
            ),
        )
    }

    /** A new session of the same kind instead of the outdated one. */
    fun restart() {
        _state.value = PracticeUiState(mode = route.mode)
        load(route.count, route.topicId)
    }

    private fun load(count: Int?, reviewTopic: String?) {
        viewModelScope.launch {
            questions.ensureContentLoaded()
            val list: List<Question> = when (route.mode) {
                PracticeMode.REVIEW -> questions.getQuestions(progress.observeDueForReview().first())
                    .filter { reviewTopic == null || it.topicId == reviewTopic }
                    .let { due -> if (count == null) due else due.take(count.coerceAtLeast(1)) }
                PracticeMode.PLAN -> planSession(LocalDate.now().toEpochDay())
                PracticeMode.RANDOM -> questions.getQuestionPool(settings.licenseCategory.first()).shuffled().take(route.count ?: RANDOM_COUNT)
                PracticeMode.MISTAKES -> {
                    // Only the mistakes that belong to the chosen vehicle's question pool.
                    val pool = questions.getQuestionPool(settings.licenseCategory.first()).map { it.id }.toSet()
                    questions.getQuestions(progress.observeMistakes().first().keys.filter { it in pool })
                }
                PracticeMode.BOOKMARKS -> questions.getQuestions(progress.observeBookmarks().first())
                    .filter { q ->
                        route.filter == null ||
                            if (route.filter.startsWith("ids:")) q.id in route.filter.removePrefix("ids:").split(',') else blockFilter(route.filter, q.block)
                    }
                else -> route.topicId.orEmpty().split(',').filter { it.isNotBlank() }
                    .flatMap { questions.getQuestionsForTopic(it.trim()) }
                    .let { all ->
                        when (route.filter) {
                            null -> all
                            // Every question has a card since its first answer, so each comes once until all were shown.
                            TopicFilter.NEW -> notShown(all, progress.observeReviewCards().first().mapTo(HashSet()) { it.questionId })
                            TopicFilter.MISTAKES -> progress.observeMistakes().first().keys.let { wrong -> all.filter { it.id in wrong } }
                            else -> all.filter { matchesFilter(it, route.filter) }
                        }
                    }
                    .shuffled()
                    .let { all -> route.count?.let { all.take(it) } ?: all }
            }
            val topics = questions.observeTopics().first()
            val title = when (route.mode) {
                PracticeMode.REVIEW -> "Повторення"
                PracticeMode.PLAN -> "Заняття"
                PracticeMode.RANDOM -> route.title ?: "$RANDOM_COUNT випадкових"
                PracticeMode.MISTAKES -> "Мої помилки"
                PracticeMode.BOOKMARKS -> "Збережене"
                else -> route.title ?: topics.firstOrNull { it.id == route.topicId }?.shortTitle ?: "Тема"
            }
            _state.value = PracticeUiState(
                mode = route.mode,
                title = title,
                isLoading = false,
                questions = list.map { it.withShuffledAnswers() },
                goal = list.size,
                results = List(list.size) { null },
                topicLabels = topics.associate { it.id to it.label() },
                rules = questions.getRuleClauses(),
                inCourse = section() != null,
                lastMistakes = progress.observeLastMistakes().first(),
                cards = progress.observeReviewCards().first().associateBy { it.questionId },
            )
            findSimilar(list)
        }
    }

    private suspend fun findSimilar(list: List<Question>) {
        val similar = similarQuestions(list)
        _state.update { it.copy(similar = similar) }
    }

    fun answer(answerId: String) {
        val s = _state.value
        val question = s.current ?: return
        if (s.revealed) return
        val correct = question.isCorrect(answerId)
        _state.update { st ->
            val answered = st.copy(
                selectedAnswerId = answerId,
                results = st.results.toMutableList().also { it[st.index] = correct },
                given = if (st.isRetry) st.given else st.given + (question.id to answerId),
            )
            if (answered.comesBack) answered.copy(questions = answered.questions + question, results = answered.results + null) else answered
        }
        write {
            val before = progress.getReviewCard(question.id)
            val card = progress.recordAnswer(AnswerRecord(question.id, answerId, correct, System.currentTimeMillis()))
            _state.update { if (it.index == s.index) it.copy(cardBefore = before, cardAfter = card) else it }
            keep(_state.value)
        }
    }

    /** Marks the right answer just given as not certain: the question comes back tomorrow. */
    fun setDoubtful(doubtful: Boolean) {
        val s = _state.value
        val question = s.current ?: return
        if (s.cardAfter == null || s.results.getOrNull(s.index) != true) return
        _state.update { it.copy(doubtful = doubtful) }
        write {
            val card = progress.setDoubtful(question.id, s.cardBefore, doubtful)
            _state.update { if (it.index == s.index) it.copy(cardAfter = card) else it }
            keep(_state.value)
        }
    }

    private fun write(block: suspend () -> Unit) {
        val previous = writing
        writing = viewModelScope.launch {
            previous?.join()
            block()
        }
    }

    fun toggleBookmark(id: String) {
        val saved = id in bookmarks.value
        viewModelScope.launch { progress.setBookmarked(id, !saved) }
    }

    fun next() {
        _state.update {
            if (it.index + 1 >= it.questions.size) it.copy(isFinished = true)
            else it.copy(index = it.index + 1, selectedAnswerId = null, cardBefore = null, cardAfter = null, doubtful = false)
        }
        write { keep(_state.value) }
        if (_state.value.isFinished && route.mode == PracticeMode.REVIEW) viewModelScope.launch {
            writing?.join()
            val today = LocalDate.now().toEpochDay()
            val due = progress.observeDueForReview().first().size
            val next = progress.observeReviewCards().first().map { it.dueEpochDay }.filter { it > today }.minOrNull()
            _state.update { it.copy(dueLeft = due, nextDueDay = next) }
        }
    }

    /** One more short session of today's queue. */
    fun more() {
        _state.value = PracticeUiState(mode = route.mode)
        load(SHORT_REVIEW, null)
    }
}

/** Something was answered in this session, so it is saved. */
private const val KEY_ANSWERED = "answered"

/**
 * Topic-session filter: «ref:14.6» keeps the questions that cite that point of the road rules (also its
 * lettered parts, «14.6 д)»); any other text keeps the questions whose wording contains it.
 */
internal fun matchesFilter(q: Question, filter: String): Boolean =
    if (filter.startsWith("ref:")) {
        val ref = filter.removePrefix("ref:")
        q.ruleRefs.any { it == ref || it.startsWith("$ref ") }
    } else q.text.contains(filter, ignoreCase = true)

/** Bookmark filters: «rules» = road rules and safety, «vehicle» = vehicle and first aid. */
internal fun blockFilter(filter: String, block: ExamBlock): Boolean = when (filter) {
    "rules" -> block == ExamBlock.TRAFFIC_RULES || block == ExamBlock.ROAD_SAFETY
    "vehicle" -> block == ExamBlock.VEHICLE || block == ExamBlock.FIRST_AID
    else -> true
}

/**
 * Answer order is shuffled each time so users learn the content, not the position. Official
 * questions keep the exam order: their options refer to each other by number.
 */
internal fun Question.withShuffledAnswers(): Question = if (official) this else copy(answers = answers.shuffled())

/** What is left of a topic; the whole topic again once every question was [shown]. */
internal fun notShown(all: List<Question>, shown: Set<String>): List<Question> = all.filterNot { it.id in shown }.ifEmpty { all }
