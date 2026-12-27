package com.znaky.core.domain

import com.znaky.core.domain.readiness.ReadinessCalculator
import com.znaky.core.domain.readiness.ReadinessCalculator.Level
import com.znaky.core.model.ExamResult
import com.znaky.core.model.TopicProgress
import org.junit.Assert.assertEquals
import org.junit.Test

class ReadinessCalculatorTest {
    private val calc = ReadinessCalculator()

    private fun exam(correct: Int, at: Long) =
        ExamResult(startedAtMillis = at, finishedAtMillis = at, totalQuestions = 20, correctAnswers = correct, mistakes = 20 - correct, passed = correct >= 18)

    @Test
    fun `too early before three exams`() {
        val r = calc.calculate(listOf(exam(20, 1), exam(20, 2)), listOf(TopicProgress("t", 10, 10, 10)))
        assertEquals(Level.TOO_EARLY, r.level)
    }

    @Test
    fun `ready after three passed exams and full coverage`() {
        val r = calc.calculate((1L..3L).map { exam(19, it) }, listOf(TopicProgress("t", 10, 10, 10)))
        assertEquals(Level.READY, r.level)
        assertEquals(97, r.score)
    }

    @Test
    fun `a recent failed exam blocks READY`() {
        val exams = listOf(exam(19, 1), exam(19, 2), exam(15, 3))
        val r = calc.calculate(exams, listOf(TopicProgress("t", 10, 10, 10)))
        assertEquals(Level.ALMOST, r.level)
    }

    @Test
    fun `an interrupted attempt does not lower the readiness`() {
        val passed = (1L..3L).map { exam(19, it) }
        val left = ExamResult(startedAtMillis = 4, finishedAtMillis = 60_004, totalQuestions = 20, correctAnswers = 1, mistakes = 0, passed = false)
        val topics = listOf(TopicProgress("t", 10, 10, 10))
        assertEquals(calc.calculate(passed, topics), calc.calculate(passed + left, topics))
        // Out of time is a result like any other.
        val timeOut = left.copy(finishedAtMillis = 1_200_004)
        assertEquals(Level.ALMOST, calc.calculate(passed + timeOut, topics).level)
    }

    private val half = listOf(TopicProgress("t", 1762, 930, 881))
    private fun interrupted(at: Long) =
        ExamResult(startedAtMillis = at, finishedAtMillis = at + 60_000, totalQuestions = 20, correctAnswers = 1, mistakes = 0, passed = false)

    @Test
    fun `no rating before the first counted exam`() {
        for (exams in listOf(emptyList(), listOf(interrupted(1)))) {
            val r = calc.calculate(exams, half)
            assertEquals(null, r.percent)
            assertEquals("—", r.label)
            assertEquals(false, r.isPreliminary)
        }
    }

    @Test
    fun `the rating is preliminary until the third exam`() {
        assertEquals(listOf("≈74%", "≈74%", "74%"), (1L..3L).map { n -> calc.calculate((1..n).map { exam(18, it) }, half).label })
        // An interrupted attempt does not bring the rating closer.
        assertEquals("≈74%", calc.calculate(listOf(exam(18, 1), exam(18, 2), interrupted(3)), half).label)
    }

    @Test
    fun `an exam that ran out of time opens the rating`() {
        val timeOut = interrupted(0).copy(correctAnswers = 10, finishedAtMillis = 1_200_000)
        assertEquals("≈50%", calc.calculate(listOf(timeOut), half).label)
    }

    @Test
    fun `the shown parts add up to the score`() {
        for (correct in 0..20) for (known in 0..100) {
            val r = calc.calculate(listOf(exam(correct, 1)), listOf(TopicProgress("t", 100, 100, known)))
            assertEquals(r.score, r.examPoints + r.coveragePoints)
        }
    }
}
