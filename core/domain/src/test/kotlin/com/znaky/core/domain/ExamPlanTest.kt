package com.znaky.core.domain

import com.znaky.core.domain.plan.ExamPlanner
import com.znaky.core.domain.plan.PlanDayKind
import com.znaky.core.domain.plan.ScheduleOption
import com.znaky.core.domain.plan.StudyState
import com.znaky.core.domain.repository.StudyPlan
import com.znaky.core.domain.repository.WEEKDAYS_MASK
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ExamPlanTest {
    private fun day(year: Int, month: Int, day: Int) = LocalDate.of(year, month, day).toEpochDay()

    private val monday = day(2026, 12, 28)
    private val exam = day(2027, 1, 21)
    private val plan = StudyPlan(weekdays = WEEKDAYS_MASK, minutesPerDay = 30)

    private fun kind(day: Long, active: Set<Long> = emptySet(), today: Long = monday, plan: StudyPlan = this.plan) =
        ExamPlanner.kind(day, today, exam, plan, active)

    @Test fun chosenWeekdaysAreStudyDays() {
        val weekend = plan.copy(weekdays = 0b1100000)
        assertEquals(PlanDayKind.REST, kind(monday, plan = weekend))
        assertEquals(PlanDayKind.STUDY, kind(monday + 5, plan = weekend))
        assertEquals(PlanDayKind.STUDY, kind(monday))
        assertEquals(PlanDayKind.REST, kind(monday + 5))
        assertEquals(PlanDayKind.STUDY, kind(monday + 5, plan = plan.copy(extraDays = setOf(monday + 5))))
    }

    @Test fun lastThreeDaysAreMocks() {
        assertEquals(PlanDayKind.MOCK, kind(exam - 1))
        assertEquals(PlanDayKind.MOCK, kind(exam - 3))
        assertEquals(PlanDayKind.EXAM, kind(exam))
        assertEquals(PlanDayKind.REST, kind(exam - 4)) // Sunday
    }

    @Test fun onlyStudyDaysAfterTheFirstLessonAreMissed() {
        val today = monday + 8
        assertEquals(PlanDayKind.DONE, kind(monday, setOf(monday), today))
        assertEquals(PlanDayKind.MISSED, kind(monday + 7, setOf(monday), today))
        assertEquals(PlanDayKind.REST, kind(monday + 5, setOf(monday), today))
        assertEquals(PlanDayKind.REST, kind(monday + 7, emptySet(), today))
        assertEquals(monday + 7, ExamPlanner.lastMissedDay(today, plan, setOf(monday)))
        assertNull(ExamPlanner.lastMissedDay(today, plan, setOf(monday, monday + 7)))
        assertNull(ExamPlanner.lastMissedDay(today, plan, emptySet()))
    }

    @Test fun timeDecidesTheAmount() {
        val state = StudyState(remaining = 1762, reviewPool = 40)
        assertEquals(20 to 10, ExamPlanner.goal(state, plan).let { it.newTarget to it.reviewTarget })
        assertEquals(5 to 10, ExamPlanner.goal(state, plan.copy(minutesPerDay = 15)).let { it.newTarget to it.reviewTarget })
        // Twice the pace, twice the questions.
        assertEquals(60, ExamPlanner.goal(state.copy(secondsPerQuestion = 30), plan).total)
    }

    @Test fun freeTimeGoesToWhatIsLeft() {
        assertEquals(30 to 0, ExamPlanner.goal(StudyState(1762), plan).let { it.newTarget to it.reviewTarget })
        assertEquals(3 to 27, ExamPlanner.goal(StudyState(3, reviewPool = 90), plan).let { it.newTarget to it.reviewTarget })
        assertEquals(0, ExamPlanner.goal(StudyState(0), plan).total)
    }

    @Test fun goalStaysPutWhileStudying() {
        val goal = ExamPlanner.goal(StudyState(remaining = 300, newToday = 15, reviewPool = 10, repeatedToday = 3), plan)
        assertEquals(30, goal.total)
        assertEquals(18, goal.done)
        assertEquals(12, goal.left)
        assertEquals(12, goal.minutesLeft)
        // More new questions than planned do not replace repetition.
        assertEquals(10, ExamPlanner.goal(StudyState(300, newToday = 50, reviewPool = 10), plan).left)
    }

    @Test fun forecastEndsBeforeTheMockDays() {
        val state = StudyState(remaining = 300, reviewPool = 10)
        val all = ExamPlanner.forecast(state, plan, monday, exam)
        assertEquals(0, all.short)
        assertEquals(day(2027, 1, 15), all.finish)
        val short = ExamPlanner.forecast(state, plan.copy(minutesPerDay = 15), monday, exam)
        assertEquals(75, short.covered)
        assertNull(short.finish)
        assertEquals(30, ExamPlanner.minutesToCover(state, plan.copy(minutesPerDay = 15), monday, exam, step = 5))
    }

    @Test fun missedDayOffersWaysToCatchUp() {
        val today = day(2027, 1, 5)
        val state = StudyState(remaining = 200, reviewPool = 10)
        val options = ExamPlanner.options(state, plan, today, exam)
        assertEquals(ScheduleOption.ExtraDays(listOf(day(2027, 1, 9))), options[0])
        assertEquals(ScheduleOption.LongerDays(33), options[1])
        assertEquals(180, (options[2] as ScheduleOption.Keep).forecast.covered)
        assertTrue(ExamPlanner.options(state, plan.copy(extraDays = setOf(day(2027, 1, 9))), today, exam).isEmpty())
        assertTrue(ExamPlanner.options(state, plan.copy(minutesPerDay = 33), today, exam).isEmpty())
    }

    @Test fun noStudyDayLeftBeforeTheExam() {
        val f = ExamPlanner.forecast(StudyState(50), plan, exam - 1, exam)
        assertEquals(0, f.covered)
        assertNull(ExamPlanner.minutesToCover(StudyState(50), plan, exam - 1, exam))
        assertEquals(1, ExamPlanner.options(StudyState(50), plan, exam - 1, exam).size)
    }

    @Test fun paceComesFromRealAnswers() {
        assertEquals(ExamPlanner.DEFAULT_PACE, ExamPlanner.pace(List(20) { it * 30_000L }))
        assertEquals(30, ExamPlanner.pace(List(60) { it * 31_000L }.shuffled()))
        // Answers of an exam are saved at once, and a night between lessons is not a pause.
        assertEquals(ExamPlanner.DEFAULT_PACE, ExamPlanner.pace(List(200) { 1_000L }))
        assertEquals(40, ExamPlanner.pace(List(60) { it * 40_000L } + List(60) { 90_000_000L + it * 40_000L }))
    }
}
