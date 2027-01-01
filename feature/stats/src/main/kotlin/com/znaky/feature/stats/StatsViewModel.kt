package com.znaky.feature.stats

import com.znaky.core.domain.resume.ObserveResumeUseCase
import com.znaky.core.domain.resume.ResumeTarget
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.znaky.core.domain.plan.ExamPlanner
import com.znaky.core.domain.plan.ObserveStudyDayUseCase
import com.znaky.core.domain.plan.ScheduleOption
import com.znaky.core.domain.progress.streakLength
import com.znaky.core.domain.repository.StudyPlan
import com.znaky.core.model.ExamBlock
import com.znaky.core.domain.readiness.ReadinessCalculator
import com.znaky.core.domain.repository.CourseRepository
import com.znaky.core.domain.repository.LessonProgress
import com.znaky.core.domain.repository.ProgressRepository
import com.znaky.core.domain.repository.QuestionRepository
import com.znaky.core.domain.repository.SettingsRepository
import com.znaky.core.domain.repository.ThemeMode
import com.znaky.core.domain.reminder.ReminderScheduler
import com.znaky.core.domain.reminder.scheduleSavedEvening
import com.znaky.core.model.ContentSources
import com.znaky.core.model.LicenseCategory
import com.znaky.core.model.ExamResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import javax.inject.Inject

@Immutable
data class WeekDay(val label: String, val active: Boolean, val isToday: Boolean)

@Immutable
data class WeakTopic(val id: String, val title: String, val completion: Float)

@Immutable
data class TopicRow(val id: String, val number: String, val title: String, val completion: Float)

@Immutable
data class StatsUiState(
    val readiness: ReadinessCalculator.Readiness,
    val week: List<WeekDay>,
    val streak: Int,
    /** Oldest first, for the bar chart. */
    val recentExams: List<ExamResult>,
    val weakTopics: List<WeakTopic>,
    /** Every topic, weakest first. */
    val topics: List<TopicRow> = emptyList(),
    /** Of the last (at most 5) exams, how many were passed, and how many of the latest in a row. */
    val passedOfLast5: Int = 0,
    val lastExamsCount: Int = 0,
    val passedInARow: Int = 0,
    /** Questions of the course whose latest answer is wrong, as on home. */
    val mistakes: Int = 0,
    /** The latest mock exam was not passed. */
    val lastFailed: Boolean = false,
)

@Immutable
data class ProfileState(
    val examDate: LocalDate?,
    val daysLeft: Int?,
    val dueToday: Int,
    val accuracy: Int,
    val answered: Int,
    val totalQuestions: Int,
    val strong: List<TopicRow>,
    val learning: List<TopicRow>,
    val weak: List<TopicRow>,
    val notStarted: List<TopicRow>,
)

/** What «Налаштування» shows: reminders and the licence category. */
@Immutable
data class ProfileSettings(
    /** Minute of the day of the daily reminder, null = off. */
    val reminderAt: Int?,
    /** The time that comes back when the reminder is switched on. */
    val lastReminderAt: Int,
    /** Bit d (0 = Monday) set = remind on that weekday. */
    val reminderDays: Int,
    val examAlert: Boolean,
    val eveningReview: Boolean,
    /** Minute of the day. */
    val eveningAt: Int,
    val category: LicenseCategory,
    /** Explanations are read aloud when they open. */
    val explanationVoice: Boolean,
)

private val dayLabels = listOf("П", "В", "С", "Ч", "П", "С", "Н")

@HiltViewModel
class StatsViewModel @Inject constructor(
    progress: ProgressRepository,
    questions: QuestionRepository,
    calculator: ReadinessCalculator,
    private val settings: SettingsRepository,
    private val reminders: ReminderScheduler,
    courses: CourseRepository,
    studyDay: ObserveStudyDayUseCase,
    resumeTarget: ObserveResumeUseCase,
) : ViewModel() {
    /** What the main button of home opens now. */
    val resume: StateFlow<ResumeTarget?> = resumeTarget().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val profileSettings: StateFlow<ProfileSettings?> = combine(
        combine(settings.reminderAt, settings.lastReminderAt, ::Pair),
        settings.reminderDays,
        settings.examAlert,
        combine(settings.eveningReview, settings.eveningAt, ::Pair),
        combine(settings.licenseCategory, settings.explanationVoice, ::Pair),
    ) { (at, lastAt), days, alert, (evening, eveningAt), (category, voice) ->
        ProfileSettings(at, lastAt, days, alert, evening, eveningAt, category, voice)
    }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** For «Про базу питань» in the settings. */
    val sources: StateFlow<ContentSources?> = flow { emit(questions.getSources()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Turns the daily reminder on at [minuteOfDay], or off with null. */
    fun setReminderAt(minuteOfDay: Int?) {
        viewModelScope.launch {
            settings.setReminderAt(minuteOfDay)
            reminders.schedule(minuteOfDay)
        }
    }

    /** Toggles one weekday (0 = Monday); at least one day stays on, otherwise the reminder never fires. */
    fun toggleReminderDay(day: Int) {
        val mask = profileSettings.value?.reminderDays ?: return
        val next = mask xor (1 shl day)
        if (next == 0) return
        viewModelScope.launch { settings.setReminderDays(next) }
    }

    fun setExamAlert(on: Boolean) {
        viewModelScope.launch { settings.setExamAlert(on) }
    }

    fun setExplanationVoice(on: Boolean) {
        viewModelScope.launch { settings.setExplanationVoice(on) }
    }

    fun setEveningReview(on: Boolean) {
        viewModelScope.launch {
            settings.setEveningReview(on)
            reminders.scheduleSavedEvening(settings)
        }
    }

    fun setEveningAt(minuteOfDay: Int) {
        viewModelScope.launch {
            settings.setEveningAt(minuteOfDay)
            reminders.scheduleSavedEvening(settings)
        }
    }

    /** Lessons of the boat course, which has no questions and no exam. */
    val boatLessons: StateFlow<LessonProgress?> = courses.observeBoatCourse().map { it.progress }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun setCategory(category: LicenseCategory) {
        viewModelScope.launch { settings.setLicenseCategory(category) }
    }

    val themeMode: StateFlow<ThemeMode> = settings.themeMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ThemeMode.LIGHT)

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { settings.setThemeMode(mode) }
    }

    private val today = LocalDate.now()
    private val monday = today.with(DayOfWeek.MONDAY)

    fun saveExamDate(epochDay: Long?) {
        viewModelScope.launch { settings.setExamDate(epochDay) }
    }

    fun savePlan(plan: StudyPlan) {
        viewModelScope.launch { settings.setStudyPlan(plan) }
    }

    /** The study plan of today: one lesson, the same amount as on home. */
    val plan: StateFlow<PlanUiState?> = combine(studyDay(today.toEpochDay()), progress.observeMistakes()) { day, mistakes ->
        planUiState(day, mistakes.size)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Applies the chosen way to catch up after a missed day. */
    fun updateSchedule(option: ScheduleOption) {
        val p = plan.value ?: return
        savePlan(p.day.plan.with(option, p.day.today, p.missed?.toEpochDay()))
    }

    val profile: StateFlow<ProfileState?> = combine(
        settings.examDate,
        progress.observeDueForReview(),
        progress.observeTopicProgress(),
        questions.observeTopics(),
    ) { examDate, due, topicProgress, topics ->
        val todayDay = today.toEpochDay()
        val exam = examDate?.takeIf { it >= todayDay }
        val byId = topicProgress.associateBy { it.topicId }
        val rows = topics.filter { it.block == ExamBlock.TRAFFIC_RULES && it.number.substringBefore('.').toIntOrNull() != null }
            .map { t -> TopicRow(t.id, t.number, t.title, byId[t.id]?.completion ?: 0f) to (byId[t.id]?.answeredQuestions ?: 0) }
        val answered = topicProgress.sumOf { it.answeredQuestions }
        val correct = topicProgress.sumOf { it.correctlyAnsweredQuestions }
        ProfileState(
            examDate = exam?.let(LocalDate::ofEpochDay),
            daysLeft = exam?.let { ExamPlanner.daysLeft(todayDay, it) },
            dueToday = due.size,
            accuracy = if (answered == 0) 0 else correct * 100 / answered,
            answered = answered,
            totalQuestions = topics.sumOf { it.questionCount },
            strong = rows.filter { it.first.completion >= 0.85f }.map { it.first },
            learning = rows.filter { it.first.completion >= 0.7f && it.first.completion < 0.85f }.map { it.first },
            weak = rows.filter { it.first.completion < 0.7f && it.second > 0 }.map { it.first },
            notStarted = rows.filter { it.second == 0 }.map { it.first },
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val state: StateFlow<StatsUiState?> = combine(
        progress.observeExamResults(),
        progress.observeTopicProgress(),
        questions.observeTopics(),
        // 60 days back is enough to count a realistic streak.
        progress.observeActiveDays(today.minusDays(60).toEpochDay()),
        progress.observeMistakes(),
    ) { exams, topicProgress, topics, activeDays, mistakes ->
        val week = (0..6).map { i ->
            val day = monday.plusDays(i.toLong())
            WeekDay(dayLabels[i], day.toEpochDay() in activeDays, day == today)
        }
        val streak = streakLength(activeDays, today.toEpochDay())

        val titles = topics.associate { it.id to it.title }
        val weak = topicProgress
            .filter { it.totalQuestions > 0 && it.completion < 0.9f }
            .sortedBy { it.completion }
            .take(5)
            .map { WeakTopic(it.topicId, titles[it.topicId] ?: it.topicId, it.completion) }

        val byId = topicProgress.associateBy { it.topicId }
        val rows = topics
            .map { t -> TopicRow(t.id, t.number.takeIf { n -> n.substringBefore('.').toIntOrNull() != null }.orEmpty(), t.title, byId[t.id]?.completion ?: 0f) }
            .sortedBy { it.completion }
        val last5 = exams.sortedByDescending { it.finishedAtMillis }.take(5)
        StatsUiState(
            readiness = calculator.calculate(exams, topicProgress),
            week = week,
            streak = streak,
            recentExams = exams.take(8).reversed(),
            weakTopics = weak,
            topics = rows,
            passedOfLast5 = last5.count { it.passed },
            lastExamsCount = last5.size,
            passedInARow = last5.takeWhile { it.passed }.size,
            mistakes = mistakes.size,
            lastFailed = exams.maxByOrNull { it.finishedAtMillis }?.passed == false,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}
