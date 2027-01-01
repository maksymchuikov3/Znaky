package com.znaky.feature.stats

import androidx.compose.runtime.Immutable
import com.znaky.core.domain.plan.DailyGoal
import com.znaky.core.domain.plan.ExamPlanner
import com.znaky.core.domain.plan.PlanDayKind
import com.znaky.core.domain.plan.ScheduleOption
import com.znaky.core.domain.plan.StudyDay
import com.znaky.core.domain.repository.StudyPlan
import com.znaky.core.model.isOther
import com.znaky.core.model.pluralForm
import com.znaky.core.model.questionsCount
import java.time.LocalDate

internal val MonthsGen = listOf("січня", "лютого", "березня", "квітня", "травня", "червня", "липня", "серпня", "вересня", "жовтня", "листопада", "грудня")
internal val MonthsNom = listOf("Січень", "Лютий", "Березень", "Квітень", "Травень", "Червень", "Липень", "Серпень", "Вересень", "Жовтень", "Листопад", "Грудень")
internal val WeekdaysShort = listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Нд")
private val WeekdaysAcc = listOf("понеділок", "вівторок", "середу", "четвер", "п’ятницю", "суботу", "неділю")

internal fun daysWord(n: Int): String = pluralForm(n, "день", "дні", "днів")

internal fun LocalDate.dayMonth(): String = "$dayOfMonth ${MonthsGen[monthValue - 1]}"

/** «понеділок, 4 січня», in the accusative. */
private fun LocalDate.weekdayDate(): String = "${WeekdaysAcc[dayOfWeek.value - 1]}, ${dayMonth()}"

private fun LocalDate.inWeekday(): String = "у ${weekdayDate()}"

/** The one thing the plan offers today. */
enum class PlanAction { LESSON, DONE, REST, MOCK, EXAM }

@Immutable
data class PlanUiState(
    val day: StudyDay,
    val action: PlanAction,
    /** Above the title, e.g. «Сьогодні · розділ 16». */
    val eyebrow: String,
    val title: String,
    /** The amount of today's work, or when the next lesson is; null after a finished lesson. */
    val detail: String?,
    /** «Наступне заняття · завтра» with its topic, or null. */
    val nextLabel: String?,
    val nextTitle: String?,
    /** The missed day whose questions no longer fit before the exam, with the ways to catch up. */
    val missed: LocalDate?,
    val options: List<ScheduleOption>,
    /** Questions whose latest answer was wrong. */
    val mistakes: Int,
) {
    val today: LocalDate get() = LocalDate.ofEpochDay(day.today)
    val exam: LocalDate? get() = day.exam?.let(LocalDate::ofEpochDay)
    val started: Boolean get() = day.goal.done > 0

    fun kind(date: LocalDate): PlanDayKind = ExamPlanner.kind(date.toEpochDay(), day.today, day.exam, day.plan, day.activeDays)
}

private const val REPEAT = "Повторення"

internal fun planUiState(day: StudyDay, mistakes: Int): PlanUiState {
    val today = LocalDate.ofEpochDay(day.today)
    val goal = day.goal
    val action = when {
        day.kind == PlanDayKind.EXAM -> PlanAction.EXAM
        // With every question answered and nothing to repeat, a mock exam is the most useful thing left.
        day.kind == PlanDayKind.MOCK || day.kind == PlanDayKind.STUDY && goal.total == 0 -> PlanAction.MOCK
        day.kind == PlanDayKind.REST -> PlanAction.REST
        goal.left == 0 -> PlanAction.DONE
        else -> PlanAction.LESSON
    }
    val topic = day.topic.takeIf { goal.newLeft > 0 }
    // Topics outside the 34 sections of the Rules are not called a section.
    val section = topic?.takeIf { !it.isOther }?.number?.toIntOrNull()
    val nextDay = (day.today + 1..day.today + 14).firstOrNull {
        ExamPlanner.kind(it, day.today, day.exam, day.plan, day.activeDays) != PlanDayKind.REST
    }?.let(LocalDate::ofEpochDay)
    val nextKind = nextDay?.let { ExamPlanner.kind(it.toEpochDay(), day.today, day.exam, day.plan, day.activeDays) }
    val showNext = day.exam != null && (action == PlanAction.LESSON || action == PlanAction.DONE) && nextKind != PlanDayKind.EXAM
    val missed = ExamPlanner.lastMissedDay(day.today, day.plan, day.activeDays)?.takeIf { it != day.plan.keptAfterMissed }
    val exam = day.exam
    val options = if (exam == null || missed == null) emptyList() else ExamPlanner.options(day.state, day.plan, day.today, exam)
    return PlanUiState(
        day = day,
        action = action,
        eyebrow = when {
            action == PlanAction.EXAM -> "Сьогодні · ${today.dayMonth()}"
            action == PlanAction.LESSON && section != null -> "Сьогодні · розділ $section"
            else -> "Сьогодні"
        },
        title = when (action) {
            PlanAction.LESSON -> topic?.title ?: REPEAT
            PlanAction.DONE -> "Заняття завершено"
            PlanAction.REST -> "Вихідний за планом"
            PlanAction.MOCK -> "Пробний іспит"
            PlanAction.EXAM -> "Іспит у ТСЦ"
        },
        detail = when (action) {
            PlanAction.LESSON -> amount(goal)
            PlanAction.DONE -> null
            PlanAction.REST -> nextDay?.let { (if (nextKind == PlanDayKind.EXAM) "Іспит у ТСЦ " else "Наступне заняття ") + it.inWeekday() }
            PlanAction.MOCK -> "20 питань · 20 хв"
            PlanAction.EXAM -> "20 питань · 20 хв · допускаються 2 помилки"
        },
        nextLabel = nextDay?.takeIf { showNext }?.let { "Наступне заняття · " + if (it == today.plusDays(1)) "завтра" else it.dayMonth() },
        nextTitle = if (!showNext) null else if (nextKind == PlanDayKind.MOCK) "Пробний іспит" else day.nextTopic?.title ?: REPEAT,
        missed = missed?.takeIf { options.isNotEmpty() }?.let(LocalDate::ofEpochDay),
        options = options,
        mistakes = mistakes,
    )
}

/** «Залишилося 12 питань · ≈ 12 хв». */
private fun amount(goal: DailyGoal): String {
    val questions = questionsCount(goal.left)
    val time = "≈ ${goal.minutesLeft} хв"
    return if (goal.done > 0) "Залишилося $questions · $time" else "$questions · $time"
}

/** Title and result of a way to catch up. */
internal fun optionText(option: ScheduleOption, plan: StudyPlan, total: Int): Pair<String, String> = when (option) {
    is ScheduleOption.ExtraDays -> {
        val n = option.days.size
        val all = "усі ${questionsCount(total)}"
        if (n == 1) "Додати ${LocalDate.ofEpochDay(option.days.first()).weekdayDate()}" to "${plan.minutesPerDay} хв на день · $all"
        else "Додати $n ${pluralForm(n, "заняття", "заняття", "занять")} у вихідні" to
            "До ${LocalDate.ofEpochDay(option.days.last()).dayMonth()} · $all"
    }
    is ScheduleOption.LongerDays -> "Займатися по ${option.minutes} хв" to "Дні без змін · усі ${questionsCount(total)}"
    is ScheduleOption.Keep -> "Залишити графік" to
        "${plan.minutesPerDay} хв на день · ${option.forecast.covered} із ${questionsCount(option.forecast.total)}"
}

/** The plan after choosing [option]; extra days that have passed are dropped. */
internal fun StudyPlan.with(option: ScheduleOption, today: Long, missed: Long?): StudyPlan = when (option) {
    is ScheduleOption.ExtraDays -> copy(extraDays = extraDays.filterTo(HashSet()) { it >= today } + option.days)
    is ScheduleOption.LongerDays -> copy(minutesPerDay = option.minutes)
    is ScheduleOption.Keep -> copy(keptAfterMissed = missed)
}
