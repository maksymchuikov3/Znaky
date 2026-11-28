package com.znaky.feature.home

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.znaky.core.domain.plan.ExamPlanner
import com.znaky.core.domain.progress.streakLength
import com.znaky.core.domain.readiness.ReadinessCalculator
import com.znaky.core.domain.repository.ProgressRepository
import com.znaky.core.domain.repository.QuestionRepository
import com.znaky.core.domain.repository.SettingsRepository
import com.znaky.core.model.ExamBlock
import com.znaky.core.model.LicenseCategory
import com.znaky.core.model.Topic
import com.znaky.core.model.TopicProgress
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

/** A topic counts as learned when 90% of its questions were last answered correctly. */
internal const val LEARNED = 0.9f

/** How many questions each block contributes to the 20-question exam ticket. */
internal fun ExamBlock.examShare() = when (this) {
    ExamBlock.TRAFFIC_RULES -> 10
    ExamBlock.ROAD_SAFETY -> 4
    ExamBlock.VEHICLE -> 4
    ExamBlock.FIRST_AID -> 2
}

/** A topic on the study route, in the order of the road rules. */
@Immutable
data class PlanTopic(
    val id: String,
    val number: String,
    val title: String,
    val completion: Float,
    val block: ExamBlock = ExamBlock.TRAFFIC_RULES,
    val questions: Int = 0,
)

/** Topics in route order (by rule section number), with their completion. */
internal fun studyRoute(topics: List<Topic>, progress: List<TopicProgress>): List<PlanTopic> {
    val byId = progress.associateBy { it.topicId }
    return topics
        .sortedWith(compareBy({ it.number.substringBefore('.').toIntOrNull() ?: Int.MAX_VALUE }, { it.number }))
        .map {
            val p = byId[it.id]
            PlanTopic(it.id, it.number, it.title, p?.completion ?: 0f, it.block, p?.totalQuestions ?: it.questionCount)
        }
}

/** Share of a block's questions last answered correctly. */
internal fun blockCompletion(route: List<PlanTopic>): Map<ExamBlock, Float> =
    ExamBlock.entries.associateWith { block ->
        val topics = route.filter { it.block == block }
        val total = topics.sumOf { it.questions }
        if (total == 0) 0f else topics.sumOf { (it.completion * it.questions).toDouble() }.toFloat() / total
    }

/** The small exam-plan banner on home. */
@Immutable
data class HomePlan(
    /** Exam day as a local epoch day, or null when not chosen. */
    val examDate: Long? = null,
    val daysLeft: Int? = null,
    /** 0..100 */
    val readiness: Int = 0,
    val answeredToday: Int = 0,
    val todayTarget: Int = 0,
)

/** Numbers shown on the home tiles. */
@Immutable
data class HomeCounts(
    val questions: Int = 0,
    val due: Int = 0,
    val saved: Int = 0,
)

sealed interface HomeUiState {
    data object Loading : HomeUiState
    data object ContentError : HomeUiState

    @Immutable
    data class Ready(
        val chapters: List<BookChapter>,
        /** Index of the chapter to do next; -1 once the whole book is done. */
        val current: Int,
        /** Bookmarked questions plus questions last answered wrong. */
        val saved: Int,
        val streak: Int,
        val category: LicenseCategory = LicenseCategory.B,
        val plan: HomePlan = HomePlan(),
        val counts: HomeCounts = HomeCounts(),
        /** «Почати вчитись» was pressed before: the button now says «Продовжити навчання». */
        val started: Boolean = false,
        /** The plan banner was closed with ×; the full plan stays in the profile. */
        val bannerClosed: Boolean = false,
    ) : HomeUiState {
        val doneCount: Int get() = chapters.count { it.done }
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class HomeViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    questions: QuestionRepository,
    progress: ProgressRepository,
    private val settings: SettingsRepository,
    calculator: ReadinessCalculator,
) : ViewModel() {
    private val prefs = context.getSharedPreferences("home", Context.MODE_PRIVATE)
    private val flags = MutableStateFlow(prefs.getBoolean(KEY_STARTED, false) to prefs.getBoolean(KEY_BANNER_CLOSED, false))

    fun markStarted() {
        if (flags.value.first) return
        prefs.edit().putBoolean(KEY_STARTED, true).apply()
        flags.value = true to flags.value.second
    }

    private val _tileOrder = MutableStateFlow(prefs.getString(KEY_TILE_ORDER, null)?.split(',')?.filter { it.isNotBlank() }.orEmpty())

    /** Tile ids in the order the user arranged them; empty means the default order. */
    val tileOrder: StateFlow<List<String>> = _tileOrder

    fun setTileOrder(order: List<String>) {
        prefs.edit().putString(KEY_TILE_ORDER, order.joinToString(",")).apply()
        _tileOrder.value = order
    }

    fun resetTileOrder() {
        prefs.edit().remove(KEY_TILE_ORDER).apply()
        _tileOrder.value = emptyList()
    }

    fun closeBanner() {
        prefs.edit().putBoolean(KEY_BANNER_CLOSED, true).apply()
        flags.value = flags.value.first to true
    }

    private val contentState = MutableStateFlow<Boolean?>(null)
    private val readState = MutableStateFlow(readChapters(context))
    private val today = LocalDate.now().toEpochDay()

    init {
        viewModelScope.launch {
            contentState.value = runCatching { questions.ensureContentLoaded() }.isSuccess
        }
    }

    /** Reading progress lives outside Room, so the screen asks for a refresh when it comes back. */
    fun refresh() {
        readState.value = readChapters(context)
    }

    fun setCategory(category: LicenseCategory) {
        viewModelScope.launch { settings.setLicenseCategory(category) }
    }

    private val book = settings.licenseCategory
        .mapLatest { category -> category to loadBook(context, category) }
        .flowOn(Dispatchers.IO)

    private val route = combine(questions.observeTopics(), progress.observeTopicProgress()) { topics, p -> studyRoute(topics, p) }

    private val saved = combine(progress.observeBookmarks(), progress.observeMistakes()) { b, m -> (b.toSet() + m.keys).size }

    // 60 days back is enough to count a realistic streak.
    private val streak = combine(progress.observeActiveDays(today - 60), saved) { days, s -> streakLength(days, today) to s }

    private val plan = combine(
        settings.examDate,
        settings.studyPlan,
        progress.observeExamResults(),
        progress.observeTopicProgress(),
        progress.observeAnswerCountSince(today),
    ) { exam, study, exams, topicProgress, answered ->
        val total = topicProgress.sumOf { it.totalQuestions }
        val remaining = (total - topicProgress.sumOf { it.correctlyAnsweredQuestions }).coerceAtLeast(0)
        HomePlan(
            examDate = exam,
            daysLeft = exam?.let { ExamPlanner.daysLeft(today, it) },
            readiness = calculator.calculate(exams, topicProgress).score,
            answeredToday = answered,
            todayTarget = ExamPlanner.newPerDay(remaining, today, exam, study).coerceIn(if (remaining > 0) 10 else 0, 80),
        )
    }

    private val counts = combine(progress.observeDueForReview(), progress.observeBookmarks(), progress.observeMistakes(), route) { due, b, m, r ->
        HomeCounts(questions = r.sumOf { it.questions }, due = due.size, saved = (b.toSet() + m.keys).size)
    }

    private val extras = combine(plan, counts, flags) { p, c, f -> Triple(p, c, f) }

    val uiState: StateFlow<HomeUiState> = combine(contentState, book, route, readState, combine(streak, extras) { a, b -> a to b }) { loaded, b, r, read, rest ->
        when (loaded) {
            null -> HomeUiState.Loading
            false -> HomeUiState.ContentError
            true -> {
                val (category, specs) = b
                val (st, ex) = rest
                val (p, c, f) = ex
                val chapters = buildBook(specs, r, read, category)
                HomeUiState.Ready(chapters, chapters.indexOfFirst { !it.done }, st.second, st.first, category, p, c, f.first, f.second)
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState.Loading)
}

private const val KEY_STARTED = "started"
private const val KEY_BANNER_CLOSED = "plan_banner_closed"
private const val KEY_TILE_ORDER = "tile_order"
