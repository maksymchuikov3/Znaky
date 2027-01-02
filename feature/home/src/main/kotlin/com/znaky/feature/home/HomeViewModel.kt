package com.znaky.feature.home

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.znaky.core.art.Situations3D
import com.znaky.core.domain.backup.ProgressBackup
import com.znaky.core.domain.backup.RestoreNotice
import com.znaky.core.domain.plan.ExamPlanner
import com.znaky.core.domain.plan.ObserveStudyDayUseCase
import com.znaky.core.domain.plan.inStudyOrder
import com.znaky.core.domain.progress.streakLength
import com.znaky.core.domain.readiness.ReadinessCalculator
import com.znaky.core.domain.reminder.ReminderScheduler
import com.znaky.core.domain.repository.CourseRepository
import com.znaky.core.domain.repository.LessonProgress
import com.znaky.core.domain.repository.ProgressRepository
import com.znaky.core.domain.repository.QuestionRepository
import com.znaky.core.domain.repository.SettingsRepository
import com.znaky.core.domain.repository.ALL_DAYS_MASK
import com.znaky.core.domain.repository.DEFAULT_REMINDER_AT
import com.znaky.core.domain.resume.ObserveResumeUseCase
import com.znaky.core.domain.resume.ResumeTarget
import com.znaky.core.model.ExamBlock
import com.znaky.core.model.LicenseCategory
import com.znaky.core.model.Topic
import com.znaky.core.model.TopicProgress
import com.znaky.core.model.Vehicle
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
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
        .inStudyOrder()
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
    /** The same rating as in the profile; null while loading. */
    val readiness: ReadinessCalculator.Readiness? = null,
    /** Of the daily goal of the study plan; both are 0 on days without a lesson. */
    val answeredToday: Int = 0,
    val todayTarget: Int = 0,
)

/** Numbers shown on the home tiles. */
@Immutable
data class HomeCounts(
    val questions: Int = 0,
    val due: Int = 0,
    val saved: Int = 0,
    /** Questions of the course whose latest answer is wrong: exactly what «Мої помилки» opens with. */
    val mistakes: Int = 0,
    /** At least one question of the course has been answered. */
    val practised: Boolean = true,
)

sealed interface HomeUiState {
    data object Loading : HomeUiState
    /** [again]: another try did not help either; [loading]: a try is going on. */
    data class ContentError(val again: Boolean = false, val loading: Boolean = false) : HomeUiState

    @Immutable
    data class Ready(
        /** Saved questions and 3D situations, as listed in «Збережене». */
        val saved: Int,
        val streak: Int,
        val category: LicenseCategory = LicenseCategory.B,
        val plan: HomePlan = HomePlan(),
        val counts: HomeCounts = HomeCounts(),
        /** What the button on the vehicle card opens; without history the button says «Почати навчання». */
        val resume: ResumeTarget = ResumeTarget.Start(null),
        /** The plan banner was closed with ×; the full plan stays in the profile. */
        val bannerClosed: Boolean = false,
        /** Lessons of the boat course, shown in place of the exam plan. */
        val lessons: LessonProgress = LessonProgress(0, 0),
        /** Sections of the ПДР read to the end. */
        val theory: LessonProgress = LessonProgress(0, 0),
        /** How many chapters of the guide «Основи керування ТЗ» are read to the end. */
        val guideRead: Int = 0,
        val boatGuideRead: Int = 0,
        /** The question to ask over home, if there is one. */
        val prompt: HomePrompt? = null,
    ) : HomeUiState {
        /**
         * The number in «Опрацювати 8 помилок»; 0 hides the row: no mistakes or a course without questions.
         */
        val mistakesToFix: Int
            get() = if (category.vehicle.roadRules) counts.mistakes else 0
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class HomeViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val questions: QuestionRepository,
    progress: ProgressRepository,
    private val settings: SettingsRepository,
    calculator: ReadinessCalculator,
    courses: CourseRepository,
    studyDay: ObserveStudyDayUseCase,
    resumeTarget: ObserveResumeUseCase,
    private val reminders: ReminderScheduler,
    private val backup: ProgressBackup,
) : ViewModel() {
    /** The progress has just come from another phone or a file. */
    val restored: StateFlow<RestoreNotice?> = backup.notice

    fun closeRestored() = backup.closeNotice()

    private val prefs = context.getSharedPreferences("home", Context.MODE_PRIVATE)

    private val bannerClosed = MutableStateFlow(prefs.getBoolean(KEY_BANNER_CLOSED, false))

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

    /** The «Головна на свій смак» tip about rearranging tiles was closed with × or used. */
    val reorderTipClosed: StateFlow<Boolean> = tipClosed

    fun closeReorderTip() {
        prefs.edit().putBoolean(KEY_REORDER_TIP_CLOSED, true).apply()
        tipClosed.value = true
    }

    fun closeBanner() {
        prefs.edit().putBoolean(KEY_BANNER_CLOSED, true).apply()
        bannerClosed.value = true
    }

    /** The progress of the course left behind stays with it. */
    fun setVehicle(vehicle: Vehicle) {
        viewModelScope.launch { settings.setLicenseCategory(vehicle.category) }
    }

    /** Saves the chosen exam day; null removes it. */
    fun saveExamDate(date: LocalDate?) {
        viewModelScope.launch { settings.setExamDate(date?.toEpochDay()) }
    }

    fun confirmExamDate() {
        viewModelScope.launch { settings.confirmExamDate() }
    }

    /** Either answer to «Скласти план до іспиту?»: it is not asked again, the date stays on home and in the «Іспит» tab. */
    fun closePlanOffer() {
        val step = (uiState.value as? HomeUiState.Ready)?.resume?.step
        prefs.edit().putString(KEY_OFFERED_AT, step).apply()
        offeredAt.value = step
        viewModelScope.launch { settings.setPlanOffer(false) }
    }

    /** Notifications are allowed: the reminder comes every day, the time and the days are changed in the settings. */
    fun acceptReminder() {
        viewModelScope.launch {
            settings.setReminderDays(ALL_DAYS_MASK)
            settings.setReminderAt(DEFAULT_REMINDER_AT)
            settings.setReminderOffer(false)
            reminders.schedule(DEFAULT_REMINDER_AT)
        }
    }

    fun declineReminder() {
        viewModelScope.launch { settings.setReminderOffer(false) }
    }

    /** Null while loading for the first time, then the failure or [Loaded]. */
    private sealed interface Content
    private data object Loaded : Content
    private data class Failed(val error: HomeUiState.ContentError) : Content

    private val contentState = MutableStateFlow<Content?>(null)
    private val today = LocalDate.now().toEpochDay()

    init {
        viewModelScope.launch {
            contentState.value = load(again = false)
        }
    }

    private suspend fun load(again: Boolean): Content = try {
        questions.ensureContentLoaded()
        Loaded
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Failed(HomeUiState.ContentError(again = again))
    }

    /** One try at a time. */
    fun retry() {
        val failed = (contentState.value as? Failed)?.error?.takeIf { !it.loading } ?: return
        contentState.value = Failed(failed.copy(loading = true))
        viewModelScope.launch { contentState.value = load(again = true) }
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
        studyDay(today),
        progress.observeExamResults(),
        progress.observeTopicProgress(),
    ) { exam, day, exams, topicProgress ->
        HomePlan(
            examDate = exam,
            daysLeft = exam?.let { ExamPlanner.daysLeft(today, it) },
            readiness = calculator.calculate(exams, topicProgress),
            answeredToday = day.goal.done,
            todayTarget = day.goal.total,
        )
    }

    private val counts = combine(progress.observeDueForReview(), saved, route, progress.observeMistakes(), progress.observeTopicProgress()) { due, s, r, m, p ->
        HomeCounts(questions = r.sumOf { it.questions }, due = due.size, saved = s, mistakes = m.size, practised = p.any { it.answeredQuestions > 0 })
    }

    private val course = combine(resumeTarget(), bannerClosed, courses.observeBoatCourse()) { r, b, l -> Triple(r, b, l.progress) }

    private val theory = settings.licenseCategory.flatMapLatest { courses.observeLessons(it.vehicle) }.map { all ->
        val sections = all.filterNot { it.appendix }
        LessonProgress(sections.count { it.read }, sections.size)
    }

    private val guide = callbackFlow {
        val prefs = context.getSharedPreferences("theory_read", Context.MODE_PRIVATE)
        fun send() { val read = prefs.getStringSet("read", emptySet()).orEmpty(); trySend(guideChapters(read) to boatGuideChapters(read)) }
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> send() }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        send()
        awaitClose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }.conflate()

    /** The step of the course the plan was offered at: the reminder waits for another one. */
    private val offeredAt = MutableStateFlow(prefs.getString(KEY_OFFERED_AT, null))

    private val asks = combine(
        combine(settings.examDateUnchecked, settings.examDate, settings.planOffer) { unchecked, date, plan -> Triple(unchecked, date, plan) },
        settings.reminderOffer, settings.reminderAt, offeredAt,
    ) { (unchecked, date, plan), offer, reminderAt, at ->
        HomeOffers(
            checkDate = unchecked && date != null && date >= today,
            plan = plan && date == null,
            reminder = offer && reminderAt == null,
            offeredAt = at,
        )
    }

    private val extras = combine(plan, counts, combine(course, asks, combine(theory, guide) { t, g -> t to g }) { k, a, t -> Triple(k, a, t) }) { p, c, k -> Triple(p, c, k) }

    val uiState: StateFlow<HomeUiState> = combine(contentState, settings.licenseCategory, combine(streak, extras) { a, b -> a to b }) { loaded, category, rest ->
        when (loaded) {
            null -> HomeUiState.Loading
            is Failed -> loaded.error
            Loaded -> {
                val (st, ex) = rest
                val (p, c, k) = ex
                val (resume, closed, lessons) = k.first
                HomeUiState.Ready(
                    st.second, st.first, category, p, c, resume, closed, lessons, theory = k.third.first, guideRead = k.third.second.first, boatGuideRead = k.third.second.second,
                    prompt = homePrompt(category.vehicle, k.second, resume),
                )
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState.Loading)
}

/** How many chapters of «Основи керування ТЗ» are among the [read] sections of every book («osnovy-4»). */
internal fun guideChapters(read: Set<String>): Int = (1..GUIDE_CHAPTERS).count { "osnovy-$it" in read }

/** Chapters in assets/pdr/osnovy.json of feature:learn. */
internal const val GUIDE_CHAPTERS = 9

/** The same for «Основи судноводіння» (assets/pdr/sudno.json). */
internal fun boatGuideChapters(read: Set<String>): Int = (1..BOAT_GUIDE_CHAPTERS).count { "sudno-$it" in read }

internal const val BOAT_GUIDE_CHAPTERS = 10

/** What home still has to ask about; [offeredAt] is the [step] at which the plan was offered. */
internal data class HomeOffers(val checkDate: Boolean = false, val plan: Boolean = false, val reminder: Boolean = false, val offeredAt: String? = null)

/** One question at a time: a doubtful date, after the first lesson the plan, after the next one the reminder. */
internal fun homePrompt(vehicle: Vehicle, offers: HomeOffers, resume: ResumeTarget): HomePrompt? = when {
    offers.checkDate && vehicle.roadRules -> HomePrompt.CHECK_DATE
    !resume.afterLesson -> null
    offers.plan && vehicle.roadRules -> HomePrompt.PLAN
    offers.reminder && resume.step != offers.offeredAt -> HomePrompt.REMINDER
    else -> null
}

/** Names the place in the course, so that two questions do not come at the same one. */
internal val ResumeTarget.step: String
    get() = when (this) {
        is ResumeTarget.SectionTest -> "test-${lesson.section}"
        is ResumeTarget.NextLesson -> "lesson-${lesson.section}"
        is ResumeTarget.OtherTopic -> "topic-${topic.number}"
        is ResumeTarget.BoatLesson -> "boat-$number"
        else -> javaClass.simpleName
    }

/** Something was finished in the course and nothing is left halfway. */
private val ResumeTarget.afterLesson: Boolean
    get() = this is ResumeTarget.SectionTest && practice == null || this is ResumeTarget.NextLesson || this is ResumeTarget.OtherTopic || this is ResumeTarget.Extra ||
        this is ResumeTarget.BoatLesson && started && card == 0

private const val KEY_OFFERED_AT = "plan_offered_at"
private const val KEY_BANNER_CLOSED = "plan_banner_closed"
private const val KEY_REORDER_TIP_CLOSED = "reorder_tip_closed"
private const val KEY_TILE_ORDER = "tile_order"

private fun orderKey(v: Vehicle) = "tile_order_${v.name.lowercase()}"
