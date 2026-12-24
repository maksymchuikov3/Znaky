package com.znaky.core.domain

import com.znaky.core.domain.plan.ExamPlanner
import com.znaky.core.domain.plan.PlanDayKind
import com.znaky.core.domain.repository.StudyPlan
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ExamPlanTest {
    private val monday = LocalDate.of(2026, 11, 30).toEpochDay()
    private val plan = StudyPlan(daysPerWeek = 6, minutesPerDay = 25)

    @Test fun sundayIsRestWithSixDays() = assertTrue(ExamPlanner.isRestDay(monday + 6, plan))

    @Test fun mondayIsNotRest() = assertTrue(!ExamPlanner.isRestDay(monday, plan))

    @Test fun lastThreeDaysAreMocks() {
        val exam = monday + 20
        assertEquals(PlanDayKind.MOCK, ExamPlanner.kind(exam - 1, monday, exam, plan, emptySet()))
        assertEquals(PlanDayKind.MOCK, ExamPlanner.kind(exam - 3, monday, exam, plan, emptySet()))
        assertEquals(PlanDayKind.EXAM, ExamPlanner.kind(exam, monday, exam, plan, emptySet()))
    }

    @Test fun pastDaysAreDoneOrMissed() {
        assertEquals(PlanDayKind.DONE, ExamPlanner.kind(monday - 1, monday, null, plan, setOf(monday - 1)))
        assertEquals(PlanDayKind.MISSED, ExamPlanner.kind(monday - 2, monday, null, plan, emptySet()))
    }

    @Test fun everyThirdStudyDayIsMistakes() {
        assertEquals(PlanDayKind.NEW, ExamPlanner.kind(monday, monday, null, plan, emptySet()))
        assertEquals(PlanDayKind.MISTAKES, ExamPlanner.kind(monday + 2, monday, null, plan, emptySet()))
    }

    @Test fun newPerDayCoversTheBank() {
        val exam = monday + 30
        val days = ExamPlanner.newQuestionDays(monday, exam, plan)
        val perDay = ExamPlanner.newPerDay(1000, monday, exam, plan)
        assertTrue(perDay * days >= 1000)
        assertTrue((perDay - 1) * days < 1000)
    }

    @Test fun nothingLeftMeansZero() = assertEquals(0, ExamPlanner.newPerDay(0, monday, monday + 10, plan))

    @Test fun dailyTargetsAgreeWithCalendarAcrossWeekBoundaries() {
        for (days in 3..7) for (offset in 0..6) for (span in 0..35) {
            val start = monday + offset
            val end = start + span
            val settings = StudyPlan(days, 25)
            val expected = (start until end).count {
                ExamPlanner.kind(it, start, end, settings, emptySet()) == PlanDayKind.NEW
            }
            assertEquals(expected, ExamPlanner.newQuestionDays(start, end, settings))
        }
    }
}
