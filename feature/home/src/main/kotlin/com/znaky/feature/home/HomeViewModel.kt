package com.znaky.feature.home

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.znaky.core.art.Situations3D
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
) : ViewModel() {
    private val prefs = context.getSharedPreferences("home", Context.MODE_PRIVATE)
    private val flags = MutableStateFlow(prefs.getBoolean(KEY_STARTED, false) to prefs.getBoolean(KEY_BANNER_CLOSED, false))

    fun markStarted() {
        if (flags.value.first) return
        prefs.edit().putBoolean(KEY_STARTED, true).apply()
        flags.value = true to flags.value.second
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

    /** Size of each tile chosen in edit mode, per vehicle; a tile missing here keeps its default size. */
    private val sizes = MutableStateFlow(
        Vehicle.entries.associateWith { v ->
            prefs.getString(sizeKey(v), null).orEmpty().split(',').mapNotNull { e ->
                val (id, name) = e.split(':').takeIf { it.size == 2 } ?: return@mapNotNull null
                TileSize.entries.firstOrNull { it.name == name }?.let { id to it }
            }.toMap()
        },
    )

    val tileSizes: StateFlow<Map<String, TileSize>> = combine(sizes, settings.licenseCategory) { m, c -> m[c.vehicle].orEmpty() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    fun setTileSize(id: String, size: TileSize) {
        viewModelScope.launch {
            val v = settings.licenseCategory.first().vehicle
            val next = sizes.value[v].orEmpty() + (id to size)
            prefs.edit().putString(sizeKey(v), next.entries.joinToString(",") { "${it.key}:${it.value.name}" }).apply()
            sizes.value = sizes.value + (v to next)
        }
    }

    fun resetTileSizes() {
        viewModelScope.launch {
            val v = settings.licenseCategory.first().vehicle
            prefs.edit().remove(sizeKey(v)).apply()
            sizes.value = sizes.value + (v to emptyMap())
        }
    }

    /** ПДР sections already read («pdr-12»), shared with the theory screens; drives «Теорія ПДР · розділ N». */
    private val readPrefs = context.getSharedPreferences("theory_read", Context.MODE_PRIVATE)
    private val readSections = MutableStateFlow(readPrefs.readSet())
    private val readListener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { p, _ -> readSections.value = p.readSet() }

    val theory: StateFlow<TheoryProgress> = readSections.map { TheoryProgress.of(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TheoryProgress.of(readSections.value))

    override fun onCleared() {
        readPrefs.unregisterOnSharedPreferenceChangeListener(readListener)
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
        flags.value = flags.value.first to true
    }

    private val contentState = MutableStateFlow<Boolean?>(null)
    private val today = LocalDate.now().toEpochDay()

    init {
        readPrefs.registerOnSharedPreferenceChangeListener(readListener)
        viewModelScope.launch {
            contentState.value = runCatching { questions.ensureContentLoaded() }.isSuccess
        }
    }

    fun setCategory(category: LicenseCategory) {
        viewModelScope.launch { settings.setLicenseCategory(category) }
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
        val remaining = (total - topicProgress.sumOf { it.correctlyAnsweredQuestions }).coerceAtLeast(0)
        HomePlan(
            examDate = exam,
            daysLeft = exam?.let { ExamPlanner.daysLeft(today, it) },
            readiness = calculator.calculate(exams, topicProgress).score,
            answeredToday = answered,
            todayTarget = ExamPlanner.newPerDay(remaining, today, exam, study).coerceIn(if (remaining > 0) 10 else 0, 80),
        )
    }

    private val counts = combine(progress.observeDueForReview(), saved, route) { due, s, r ->
        HomeCounts(questions = r.sumOf { it.questions }, due = due.size, saved = s)
    }

    private val extras = combine(plan, counts, flags) { p, c, f -> Triple(p, c, f) }

    val uiState: StateFlow<HomeUiState> = combine(contentState, settings.licenseCategory, combine(streak, extras) { a, b -> a to b }) { loaded, category, rest ->
        when (loaded) {
            null -> HomeUiState.Loading
            false -> HomeUiState.ContentError
            true -> {
                val (st, ex) = rest
                val (p, c, f) = ex
                HomeUiState.Ready(st.second, st.first, category, p, c, f.first, f.second)
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState.Loading)
}

private const val KEY_STARTED = "started"
private const val KEY_BANNER_CLOSED = "plan_banner_closed"
private const val KEY_REORDER_TIP_CLOSED = "reorder_tip_closed"
private const val KEY_TILE_ORDER = "tile_order"
private fun sizeKey(v: Vehicle) = "tile_size_${v.name.lowercase()}"
private fun android.content.SharedPreferences.readSet(): Set<String> = getStringSet("read", emptySet()).orEmpty().toSet()

/** How a home tile is drawn; chosen per tile in edit mode. */
enum class TileSize(val label: String) {
    /** Half the width, tall: icon in a circle at the top, title at the bottom. */
    BIG("Велика"),
    /** The whole width. */
    WIDE("Широка"),
    /** Half the width, a low stadium pill. */
    PILL("Пігулка"),
}

/** Where the reader is in the 34 ПДР sections: the first one not yet read, and how many are read. */
@Immutable
data class TheoryProgress(val next: Int, val read: Int) {
    val share: Float get() = read / SECTIONS.toFloat()

    companion object {
        const val SECTIONS = 34
        fun of(read: Set<String>): TheoryProgress {
            val done = (1..SECTIONS).filter { "pdr-$it" in read }
            return TheoryProgress((1..SECTIONS).firstOrNull { "pdr-$it" !in read } ?: 1, done.size)
        }
    }
}

private fun orderKey(v: Vehicle) = "tile_order_${v.name.lowercase()}"
