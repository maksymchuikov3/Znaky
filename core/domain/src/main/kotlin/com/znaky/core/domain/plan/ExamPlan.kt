package com.znaky.core.domain.plan

import com.znaky.core.domain.repository.StudyPlan
import java.time.DayOfWeek
import java.time.LocalDate

/** What a day of the study plan is for. */
enum class PlanDayKind { NEW, MISTAKES, MOCK, REST, EXAM, DONE, MISSED }

/**
 * Plans the days left until the exam: new questions on most study days, every third study day
 * for mistakes, the last three days before the exam for mock exams, and rest days at the end
 * of each week when the learner studies fewer than seven days.
 */
object ExamPlanner {
    /** Days before the exam reserved for mock exams. */
    const val MOCK_DAYS = 3

    fun daysLeft(todayEpochDay: Long, examEpochDay: Long): Int = (examEpochDay - todayEpochDay).toInt()

    /** Rest days fall on Sunday, then Saturday, Friday… for each missing study day. */
    fun isRestDay(epochDay: Long, plan: StudyPlan): Boolean {
        val dow = LocalDate.ofEpochDay(epochDay).dayOfWeek.value // 1 = Monday … 7 = Sunday
        return dow > plan.daysPerWeek.coerceIn(1, 7)
    }

    fun kind(epochDay: Long, todayEpochDay: Long, examEpochDay: Long?, plan: StudyPlan, activeDays: Set<Long>): PlanDayKind {
        if (epochDay < todayEpochDay) return if (epochDay in activeDays) PlanDayKind.DONE else PlanDayKind.MISSED
        if (examEpochDay != null) {
            if (epochDay == examEpochDay) return PlanDayKind.EXAM
            if (epochDay > examEpochDay) return PlanDayKind.REST
            if (examEpochDay - epochDay <= MOCK_DAYS) return PlanDayKind.MOCK
        }
        if (isRestDay(epochDay, plan)) return PlanDayKind.REST
        val studyIndex = (todayEpochDay..epochDay).count { !isRestDay(it, plan) }
        return if (studyIndex % 3 == 0) PlanDayKind.MISTAKES else PlanDayKind.NEW
    }

    /** Study days for new questions from today until the mock-exam days start. */
    fun newQuestionDays(todayEpochDay: Long, examEpochDay: Long?, plan: StudyPlan): Int {
        val end = (examEpochDay ?: (todayEpochDay + 30)) - MOCK_DAYS - 1
        if (end < todayEpochDay) return 0
        val span = (end - todayEpochDay + 1).toInt()
        val study = span / 7 * plan.daysPerWeek.coerceIn(1, 7) +
            (0 until span % 7).count { !isRestDay(todayEpochDay + it, plan) }
        return study - study / 3
    }

    /** New questions to take each study day so the whole bank is covered before the mock-exam days. */
    fun newPerDay(remainingQuestions: Int, todayEpochDay: Long, examEpochDay: Long?, plan: StudyPlan): Int {
        if (remainingQuestions <= 0) return 0
        val days = newQuestionDays(todayEpochDay, examEpochDay, plan)
        return if (days == 0) remainingQuestions else (remainingQuestions + days - 1) / days
    }

    /** Monday of the week that holds [epochDay]. */
    fun weekStart(epochDay: Long): Long = LocalDate.ofEpochDay(epochDay).with(DayOfWeek.MONDAY).toEpochDay()
}
