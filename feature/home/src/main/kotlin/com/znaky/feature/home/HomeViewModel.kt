package com.znaky.feature.home

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.znaky.core.art.Situations3D
import com.znaky.core.domain.plan.ExamPlanner
import com.znaky.core.domain.progress.streakLength
import com.znaky.core.domain.readiness.ReadinessCalculator
import com.znaky.core.domain.repository.CourseRepository
import com.znaky.core.domain.repository.LessonProgress
import com.znaky.core.domain.repository.ProgressRepository
import com.znaky.core.domain.repository.QuestionRepository
import com.znaky.core.domain.repository.SettingsRepository
import com.znaky.core.model.ExamBlock
import com.znaky.core.model.LicenseCategory
import com.znaky.core.model.Topic
import com.znaky.core.model.TopicProgress
import com.znaky.core.model.Vehicle
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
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
    /** Mock exams taken; the profile shows the readiness only after the first one. */
    val examsTaken: Int = 0,
    /** 0..100: share of the course's questions last answered correctly. */
    val learned: Int = 0,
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
        /** Saved questions and 3D situations, as listed in «Збережене». */
        val saved: Int,
        val streak: Int,
        val category: LicenseCategory = LicenseCategory.B,
        val plan: HomePlan = HomePlan(),
        val counts: HomeCounts = HomeCounts(),
        /** «Почати вчитись» was pressed before: the button now says «Продовжити навчання». */
        val started: Boolean = false,
        /** The plan banner was closed with ×; the full plan stays in the profile. */
        val bannerClosed: Boolean = false,
        /** Lessons of the boat course: the progress on its picture. */
        val lessons: LessonProgress = LessonProgress(0, 0),
    ) : HomeUiState
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class HomeViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    questions: QuestionRepository,
    progress: ProgressRepository,
    private val settings: SettingsRepository,
    calculator: ReadinessCalculator,
    private val courses: CourseRepository,
) : ViewModel() {
    private val prefs = context.getSharedPreferences("home", Context.MODE_PRIVATE)

    /** Each course is started on its own: «Продовжити навчання» shows only where something was opened. */
    private val started = MutableStateFlow(Vehicle.entries.filter { prefs.getBoolean(startedKey(it), false) }.toSet())
    private val bannerClosed = MutableStateFlow(prefs.getBoolean(KEY_BANNER_CLOSED, false))

    /** «Почати вчитись» / «Продовжити»: [open] gets the ПДР section to continue with, or null. */
    fun openCourse(open: (Int?) -> Unit) {
        viewModelScope.launch {
            val v = settings.licenseCategory.first().vehicle
            val section = courses.resumeSection(v)
            if (v !in started.value) {
                prefs.edit().putBoolean(startedKey(v), true).apply()
                started.value = started.value + v
            }
            open(section)
        }
    }

    /** Tile order of each kind of vehicle: their tile sets differ, so each keeps its own arrangement. */
    private val orders = MutableStateFlow(
        Vehicle.entries.associateWith { v ->
            // The single order saved before vehicles had their own one belongs to the car.
            val saved = prefs.getString(orderKey(v), null) ?: if (v == Vehicle.CAR) prefs.getString(KEY_TILE_ORDER, null) else null
            saved?.split(',')?.filter { it.isNotBlank() }.orEmpty()
        },
    )

    /** Tile ids in the order the user arranged them for the chosen vehicle; empty means the default order. */
    val tileOrder: StateFlow<List<String>> = combine(orders, settings.licenseCategory) { o, c -> o[c.vehicle].orEmpty() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun setTileOrder(order: List<String>) = saveOrder(order)

    fun resetTileOrder() = saveOrder(emptyList())

    private fun saveOrder(order: List<String>) {
        viewModelScope.launch {
            val v = settings.licenseCategory.first().vehicle
            prefs.edit().apply { if (order.isEmpty()) remove(orderKey(v)) else putString(orderKey(v), order.joinToString(",")) }.apply()
            orders.value = orders.value + (v to order)
        }
    }

    private val tipClosed = MutableStateFlow(prefs.getBoolean(KEY_REORDER_TIP_CLOSED, false))

    /** The «Головна, як тобі зручно» tip about rearranging tiles was closed with ×. */
    val reorderTipClosed: StateFlow<Boolean> = tipClosed

    fun closeReorderTip() {
        prefs.edit().putBoolean(KEY_REORDER_TIP_CLOSED, true).apply()
        tipClosed.value = true
    }

    fun closeBanner() {
        prefs.edit().putBoolean(KEY_BANNER_CLOSED, true).apply()
        bannerClosed.value = true
    }

    private val contentState = MutableStateFlow<Boolean?>(null)
    private val today = LocalDate.now().toEpochDay()

    init {
        viewModelScope.launch {
            contentState.value = runCatching { questions.ensureContentLoaded() }.isSuccess
        }
    }

    private val route = combine(questions.observeTopics(), progress.observeTopicProgress()) { topics, p -> studyRoute(topics, p) }

    /** What «Збережене» lists: bookmarked questions that still exist plus saved 3D situations. Mistakes live in «Помилки». */
    private val saved = progress.observeBookmarks().map { ids ->
        val set = ids.toSet()
        val scenes = set.count { Situations3D.fromBookmark(it) != null }
        val pages = set.count { com.znaky.core.model.SavedPage.fromBookmark(it) != null }
        scenes + pages + questions.getQuestions(set.filterNot { it.startsWith(Situations3D.BOOKMARK_PREFIX) || it.startsWith(com.znaky.core.model.SavedPage.PREFIX) }).size
    }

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
        val correct = topicProgress.sumOf { it.correctlyAnsweredQuestions }
        val remaining = (total - correct).coerceAtLeast(0)
        HomePlan(
            examDate = exam,
            daysLeft = exam?.let { ExamPlanner.daysLeft(today, it) },
            readiness = calculator.calculate(exams, topicProgress).score,
            examsTaken = exams.size,
            learned = if (total == 0) 0 else (correct * 100 / total).coerceIn(0, 100),
            answeredToday = answered,
            todayTarget = ExamPlanner.newPerDay(remaining, today, exam, study).coerceIn(if (remaining > 0) 10 else 0, 80),
        )
    }

    private val counts = combine(progress.observeDueForReview(), saved, route) { due, s, r ->
        HomeCounts(questions = r.sumOf { it.questions }, due = due.size, saved = s)
    }

    private val course = combine(started, bannerClosed, courses.observeBoatLessons()) { s, b, l -> Triple(s, b, l) }

    private val extras = combine(plan, counts, course) { p, c, k -> Triple(p, c, k) }

    val uiState: StateFlow<HomeUiState> = combine(contentState, settings.licenseCategory, combine(streak, extras) { a, b -> a to b }) { loaded, category, rest ->
        when (loaded) {
            null -> HomeUiState.Loading
            false -> HomeUiState.ContentError
            true -> {
                val (st, ex) = rest
                val (p, c, k) = ex
                val (startedCourses, closed, lessons) = k
                HomeUiState.Ready(st.second, st.first, category, p, c, category.vehicle in startedCourses, closed, lessons)
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState.Loading)
}

private const val KEY_BANNER_CLOSED = "plan_banner_closed"
private const val KEY_REORDER_TIP_CLOSED = "reorder_tip_closed"
private const val KEY_TILE_ORDER = "tile_order"

private fun startedKey(v: Vehicle) = "started_${v.key}"

private fun orderKey(v: Vehicle) = "tile_order_${v.name.lowercase()}"
