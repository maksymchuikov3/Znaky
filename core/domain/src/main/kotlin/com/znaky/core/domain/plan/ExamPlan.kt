package com.znaky.core.domain.plan

import com.znaky.core.domain.repository.StudyPlan
import java.time.DayOfWeek
import java.time.LocalDate

/** What a day of the study plan is for. */
enum class PlanDayKind { STUDY, MOCK, REST, EXAM, DONE, MISSED }

/** The questions of one day: new ones and repeated ones, each question counted once. */
data class DailyGoal(
    val newTarget: Int = 0,
    val newDone: Int = 0,
    val reviewTarget: Int = 0,
    val reviewDone: Int = 0,
    val secondsPerQuestion: Int = ExamPlanner.DEFAULT_PACE,
) {
    val total: Int get() = newTarget + reviewTarget
    val newLeft: Int get() = (newTarget - newDone).coerceAtLeast(0)
    val reviewLeft: Int get() = (reviewTarget - reviewDone).coerceAtLeast(0)
    val left: Int get() = newLeft + reviewLeft
    val done: Int get() = total - left

    /** Minutes the rest of the day takes, rounded up. */
    val minutesLeft: Int get() = (left * secondsPerQuestion + 59) / 60
}

/** Where the learner stands. Everything about today is counted from the state at its start, so the goal stays put while studying. */
data class StudyState(
    /** Questions of the course not answered before today. */
    val remaining: Int,
    /** Of them, answered for the first time today. */
    val newToday: Int = 0,
    /** Questions to repeat today, the ones already repeated included. */
    val reviewPool: Int = 0,
    val repeatedToday: Int = 0,
    val secondsPerQuestion: Int = ExamPlanner.DEFAULT_PACE,
)

/** How far the plan gets: [covered] of [total] questions before the mock-exam days, the last of them on [finish]. */
data class PlanForecast(val covered: Int, val total: Int, val finish: Long?) {
    val short: Int get() = total - covered
}

/** A way to catch up with the questions that no longer fit before the exam. */
sealed interface ScheduleOption {
    data class ExtraDays(val days: List<Long>) : ScheduleOption

    data class LongerDays(val minutes: Int) : ScheduleOption

    data class Keep(val forecast: PlanForecast) : ScheduleOption
}

/**
 * Plans the days left until the exam. Every study day takes the time the learner chose: a part goes to repetition,
 * the rest to new questions. The last three days before the exam are for mock exams.
 */
object ExamPlanner {
    /** Days before the exam reserved for mock exams. */
    const val MOCK_DAYS = 3

    /** Seconds one question takes until the learner's own pace is known. */
    const val DEFAULT_PACE = 60

    /** Minutes of a study day kept for repetition; at most two thirds of a short day. */
    private const val REVIEW_MINUTES = 10

    const val MAX_MINUTES = 120

    /** Without an exam date the forecast looks this far ahead. */
    private const val HORIZON_DAYS = 730

    /** Pauses outside this range are not a question being answered. */
    private val PACE_GAP = 3_000L..180_000L
    private const val PACE_MIN_GAPS = 50

    fun daysLeft(todayEpochDay: Long, examEpochDay: Long): Int = (examEpochDay - todayEpochDay).toInt()

    fun isRestDay(epochDay: Long, plan: StudyPlan): Boolean =
        epochDay !in plan.extraDays && !plan.studiesOn(LocalDate.ofEpochDay(epochDay).dayOfWeek.value - 1)

    fun kind(epochDay: Long, todayEpochDay: Long, examEpochDay: Long?, plan: StudyPlan, activeDays: Set<Long>): PlanDayKind {
        if (epochDay < todayEpochDay) return when {
            epochDay in activeDays -> PlanDayKind.DONE
            // Nothing is missed before the first lesson or on a day off.
            isRestDay(epochDay, plan) || activeDays.none { it < epochDay } -> PlanDayKind.REST
            else -> PlanDayKind.MISSED
        }
        if (examEpochDay != null) {
            if (epochDay == examEpochDay) return PlanDayKind.EXAM
            if (epochDay > examEpochDay) return PlanDayKind.REST
            if (examEpochDay - epochDay <= MOCK_DAYS) return PlanDayKind.MOCK
        }
        return if (isRestDay(epochDay, plan)) PlanDayKind.REST else PlanDayKind.STUDY
    }

    /** Questions that fit into [minutes]. */
    fun questionsIn(minutes: Int, secondsPerQuestion: Int): Int = (minutes * 60 / secondsPerQuestion).coerceAtLeast(1)

    private fun reviewReserve(plan: StudyPlan, secondsPerQuestion: Int): Int =
        questionsIn(plan.minutesPerDay, secondsPerQuestion) - newPerDay(plan, secondsPerQuestion)

    /** New questions of a usual study day, after the time for repetition. */
    fun newPerDay(plan: StudyPlan, secondsPerQuestion: Int): Int {
        val review = minOf(REVIEW_MINUTES, plan.minutesPerDay * 2 / 3)
        return questionsIn(plan.minutesPerDay - review, secondsPerQuestion)
    }

    /** The one daily goal that home, the profile and the plan show. Time that repetition does not need goes to new questions and back. */
    fun goal(state: StudyState, plan: StudyPlan): DailyGoal {
        val capacity = questionsIn(plan.minutesPerDay, state.secondsPerQuestion)
        val review = minOf(reviewReserve(plan, state.secondsPerQuestion), state.reviewPool)
        val new = minOf(capacity - review, state.remaining)
        return DailyGoal(
            newTarget = new,
            newDone = state.newToday,
            reviewTarget = minOf(capacity - new, state.reviewPool),
            reviewDone = state.repeatedToday,
            secondsPerQuestion = state.secondsPerQuestion,
        )
    }

    fun forecast(state: StudyState, plan: StudyPlan, todayEpochDay: Long, examEpochDay: Long?): PlanForecast {
        val end = if (examEpochDay != null) examEpochDay - MOCK_DAYS else todayEpochDay + HORIZON_DAYS
        val perDay = newPerDay(plan, state.secondsPerQuestion)
        var left = state.remaining
        var finish: Long? = null
        for (day in todayEpochDay..<maxOf(end, todayEpochDay + 1)) {
            if (left <= 0) break
            val study = day < end && !isRestDay(day, plan)
            left -= when {
                day == todayEpochDay -> if (study) maxOf(goal(state, plan).newTarget, state.newToday) else state.newToday
                study -> perDay
                else -> 0
            }
            if (left <= 0) finish = day
        }
        return PlanForecast(state.remaining - left.coerceAtLeast(0), state.remaining, finish)
    }

    /** The shortest day that covers the whole bank before the exam, or null when even [MAX_MINUTES] is not enough. */
    fun minutesToCover(state: StudyState, plan: StudyPlan, todayEpochDay: Long, examEpochDay: Long, step: Int = 1): Int? =
        (plan.minutesPerDay + 1..MAX_MINUTES)
            .filter { it % step == 0 }
            .firstOrNull { forecast(state, plan.copy(minutesPerDay = it), todayEpochDay, examEpochDay).short == 0 }

    /** Ways to catch up, the gentlest first; empty when everything fits. The last one keeps the schedule. */
    fun options(state: StudyState, plan: StudyPlan, todayEpochDay: Long, examEpochDay: Long): List<ScheduleOption> {
        val forecast = forecast(state, plan, todayEpochDay, examEpochDay)
        if (forecast.short == 0) return emptyList()
        val free = (todayEpochDay + 1..<examEpochDay - MOCK_DAYS).filter { isRestDay(it, plan) }
        val perDay = newPerDay(plan, state.secondsPerQuestion)
        val needed = (forecast.short + perDay - 1) / perDay
        return listOfNotNull(
            free.take(needed).takeIf { it.size == needed }?.let(ScheduleOption::ExtraDays),
            minutesToCover(state, plan, todayEpochDay, examEpochDay)?.let(ScheduleOption::LongerDays),
            ScheduleOption.Keep(forecast),
        )
    }

    /** The last study day before today when nothing was studied on it, or null. */
    fun lastMissedDay(todayEpochDay: Long, plan: StudyPlan, activeDays: Set<Long>): Long? =
        (todayEpochDay - 1 downTo todayEpochDay - 7)
            .firstOrNull { kind(it, todayEpochDay, null, plan, activeDays) != PlanDayKind.REST }
            ?.takeIf { it !in activeDays }

    /**
     * Seconds the learner usually spends on a question, from the times of recent answers in any order. The answers of
     * an exam are saved together, and breaks are long: such pauses are left out.
     */
    fun pace(answerTimesMillis: List<Long>): Int {
        val gaps = answerTimesMillis.sorted().zipWithNext { a, b -> b - a }.filter { it in PACE_GAP }.sorted()
        if (gaps.size < PACE_MIN_GAPS) return DEFAULT_PACE
        return (((gaps[gaps.size / 2] + 2_500) / 5_000).toInt() * 5).coerceIn(20, 120)
    }

    /** Monday of the week that holds [epochDay]. */
    fun weekStart(epochDay: Long): Long = LocalDate.ofEpochDay(epochDay).with(DayOfWeek.MONDAY).toEpochDay()
}
