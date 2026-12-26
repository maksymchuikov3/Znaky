package com.znaky.feature.stats

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.znaky.core.domain.plan.ExamPlanner
import com.znaky.core.domain.plan.PlanDayKind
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
import com.znaky.core.model.LicenseCategory
import com.znaky.core.model.ExamResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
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
)

/** One day of the plan calendar. */
@Immutable
data class PlanDay(val epochDay: Long, val dayOfMonth: Int, val kind: PlanDayKind, val isToday: Boolean)

@Immutable
data class ProfileState(
    val examDate: LocalDate?,
    val daysLeft: Int?,
    val plan: StudyPlan,
    /** Monday-first weeks from this week to the exam week (at most 6). */
    val weeks: List<List<PlanDay>>,
    val todayKind: PlanDayKind,
    val newToday: Int,
    val newTarget: Int,
    val dueToday: Int,
    val accuracy: Int,
    val answered: Int,
    val correct: Int,
    val totalQuestions: Int,
    val streak: Int,
    val examsPassed: Int,
    val examsTaken: Int,
    val strong: List<TopicRow>,
    val learning: List<TopicRow>,
    val weak: List<TopicRow>,
    val notStarted: List<TopicRow>,
    val bookmarks: Int,
    val mistakes: Int,
)

/** What the «Налаштування» tab of the profile shows: reminders and the licence category. */
@Immutable
data class ProfileSettings(
    /** Daily reminder hour, null = off. */
    val reminderHour: Int?,
    /** Bit d (0 = Monday) set = remind on that weekday. */
    val reminderDays: Int,
    val examAlert: Boolean,
    val eveningReview: Boolean,
    val category: LicenseCategory,
)

private val dayLabels = listOf("П", "В", "С", "Ч", "П", "С", "Н")

private data class PlanInputs(val examDate: Long?, val plan: StudyPlan, val answeredToday: Int, val due: Int)

@HiltViewModel
class StatsViewModel @Inject constructor(
    progress: ProgressRepository,
    questions: QuestionRepository,
    calculator: ReadinessCalculator,
    private val settings: SettingsRepository,
    private val reminders: ReminderScheduler,
    courses: CourseRepository,
) : ViewModel() {
    val profileSettings: StateFlow<ProfileSettings?> = combine(
        settings.reminderHour,
        settings.reminderDays,
        settings.examAlert,
        settings.eveningReview,
        settings.licenseCategory,
    ) { hour, days, alert, evening, category -> ProfileSettings(hour, days, alert, evening, category) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Turns the daily reminder on at [hour]:00, or off with null. */
    fun setReminderHour(hour: Int?) {
        viewModelScope.launch {
            settings.setReminderHour(hour)
            reminders.schedule(hour)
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

    fun setEveningReview(on: Boolean) {
        viewModelScope.launch {
            settings.setEveningReview(on)
            reminders.scheduleEvening(on)
        }
    }

    /** Lessons of the boat course, which has no questions and no exam. */
    val boatLessons: StateFlow<LessonProgress?> = courses.observeBoatLessons()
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

    private val planInputs = combine(settings.examDate, settings.studyPlan, progress.observeAnswerCountSince(today.toEpochDay()), progress.observeDueForReview()) { exam, plan, todayCount, due ->
        PlanInputs(exam, plan, todayCount, due.size)
    }

    private val saved = combine(progress.observeBookmarks(), progress.observeMistakes()) { b, m -> b.size to m.size }

    val profile: StateFlow<ProfileState?> = combine(
        planInputs,
        saved,
        progress.observeTopicProgress(),
        questions.observeTopics(),
        combine(progress.observeActiveDays(today.minusDays(60).toEpochDay()), progress.observeExamResults()) { a, e -> a to e },
    ) { inputs, (bookmarks, mistakes), topicProgress, topics, (activeDays, exams) ->
        val todayDay = today.toEpochDay()
        val exam = inputs.examDate?.takeIf { it >= todayDay }
        val firstMonday = ExamPlanner.weekStart(todayDay)
        val lastDay = exam?.let { ExamPlanner.weekStart(it) + 6 } ?: (firstMonday + 27)
        val weeks = (firstMonday..lastDay).chunked(7).take(6).map { week ->
            week.map { d -> PlanDay(d, LocalDate.ofEpochDay(d).dayOfMonth, ExamPlanner.kind(d, todayDay, exam, inputs.plan, activeDays), d == todayDay) }
        }
        val byId = topicProgress.associateBy { it.topicId }
        val rows = topics.filter { it.block == ExamBlock.TRAFFIC_RULES && it.number.substringBefore('.').toIntOrNull() != null }
            .map { t -> TopicRow(t.id, t.number, t.title, byId[t.id]?.completion ?: 0f) to (byId[t.id]?.answeredQuestions ?: 0) }
        val total = topics.sumOf { it.questionCount }
        val answered = topicProgress.sumOf { it.answeredQuestions }
        val correct = topicProgress.sumOf { it.correctlyAnsweredQuestions }
        val remaining = (total - answered).coerceAtLeast(0)
        ProfileState(
            examDate = exam?.let(LocalDate::ofEpochDay),
            daysLeft = exam?.let { ExamPlanner.daysLeft(todayDay, it) },
            plan = inputs.plan,
            weeks = weeks,
            todayKind = ExamPlanner.kind(todayDay, todayDay, exam, inputs.plan, activeDays),
            newToday = inputs.answeredToday,
            newTarget = ExamPlanner.newPerDay(remaining + inputs.answeredToday, todayDay, exam, inputs.plan).coerceAtLeast(1),
            dueToday = inputs.due,
            accuracy = if (answered == 0) 0 else correct * 100 / answered,
            answered = answered,
            correct = correct,
            totalQuestions = total,
            streak = streakLength(activeDays, todayDay),
            examsPassed = exams.count { it.passed },
            examsTaken = exams.size,
            strong = rows.filter { it.first.completion >= 0.85f }.map { it.first },
            learning = rows.filter { it.first.completion >= 0.7f && it.first.completion < 0.85f }.map { it.first },
            weak = rows.filter { it.first.completion < 0.7f && it.second > 0 }.map { it.first },
            notStarted = rows.filter { it.second == 0 }.map { it.first },
            bookmarks = bookmarks,
            mistakes = mistakes,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val state: StateFlow<StatsUiState?> = combine(
        progress.observeExamResults(),
        progress.observeTopicProgress(),
        questions.observeTopics(),
        // 60 days back is enough to count a realistic streak.
        progress.observeActiveDays(today.minusDays(60).toEpochDay()),
    ) { exams, topicProgress, topics, activeDays ->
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
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}
