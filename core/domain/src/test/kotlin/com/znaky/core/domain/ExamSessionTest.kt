package com.znaky.core.domain

import com.znaky.core.domain.exam.ExamRules
import com.znaky.core.domain.exam.ExamSession
import com.znaky.core.domain.exam.ExamSession.FinishReason
import com.znaky.core.domain.exam.TicketGenerator
import com.znaky.core.domain.exam.contentKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class ExamSessionTest {
    private val rules = ExamRules.Default
    private val questions = TicketGenerator(rules, Random(1)).generate(testPool())

    private fun answerAll(session: ExamSession, wrong: Int): ExamSession {
        var s = session
        questions.forEachIndexed { i, q -> s = s.answer(q.id, if (i < wrong) "b" else "a", nowMillis = 1_000L + i) }
        return s
    }

    @Test
    fun `ticket follows the 10-4-4-2 distribution`() {
        assertEquals(20, questions.size)
        val byBlock = questions.groupingBy { it.block }.eachCount()
        assertEquals(rules.blockDistribution, byBlock)
    }

    @Test
    fun `two mistakes still pass`() {
        val s = answerAll(ExamSession.start(rules, questions, 0), wrong = 2)
        assertEquals(FinishReason.ALL_ANSWERED, s.finishReason)
        assertTrue(s.isPassed)
        assertEquals(18, s.correctAnswers)
    }

    @Test
    fun `third mistake ends the exam immediately`() {
        var s = ExamSession.start(rules, questions, 0)
        questions.take(3).forEach { s = s.answer(it.id, "b", 1_000) }
        assertEquals(FinishReason.TOO_MANY_MISTAKES, s.finishReason)
        assertFalse(s.isPassed)
        assertEquals(3, s.answers.size)
    }

    @Test
    fun `the test for skippers asks all ten questions and needs seven right answers`() {
        val boat = ExamRules.Boat
        val ticket = TicketGenerator(boat, Random(1)).generate(testPool())
        fun run(wrong: Int) = ticket.foldIndexed(ExamSession.start(boat, ticket, 0)) { i, s, q -> s.answer(q.id, if (i < wrong) "b" else "a", 1_000L + i) }
        assertEquals(10, ticket.size)
        assertEquals(7, boat.minCorrectToPass)
        assertTrue(run(3).isPassed)
        val failed = run(4)
        assertEquals(FinishReason.ALL_ANSWERED, failed.finishReason)
        assertEquals(6, failed.correctAnswers)
        assertFalse(failed.isPassed)
    }

    @Test
    fun `answer cannot be changed`() {
        val q = questions.first()
        val s = ExamSession.start(rules, questions, 0)
            .answer(q.id, "b", 1)
            .answer(q.id, "a", 2)
        assertEquals("b", s.answers[q.id])
    }

    @Test
    fun `time out finishes and fails the exam`() {
        val s = ExamSession.start(rules, questions, 0).tick(rules.durationSeconds * 1000L)
        assertEquals(FinishReason.TIME_OUT, s.finishReason)
        assertFalse(s.isPassed)
    }

    @Test
    fun `answer after time is up is ignored`() {
        val q = questions.first()
        val s = ExamSession.start(rules, questions, 0).answer(q.id, "a", rules.durationSeconds * 1000L + 1)
        assertEquals(FinishReason.TIME_OUT, s.finishReason)
        assertTrue(s.answers.isEmpty())
    }

    @Test
    fun `skipped question is offered again after the last one`() {
        var s = ExamSession.start(rules, questions, 0).goTo(1)
        questions.drop(1).forEach { s = s.answer(it.id, "a", 10) }
        assertEquals(0, s.currentIndex)
        assertFalse(s.isFinished)
    }

    @Test
    fun `small pool is filled from other blocks`() {
        val pool = testPool(perBlock = 30).filter { it.block.name != "FIRST_AID" }
        assertEquals(20, TicketGenerator(rules, Random(2)).generate(pool).distinct().size)
    }

    @Test
    fun `a ticket never has the same question twice and takes the other one from the same block`() {
        // Every question is in the bank twice, under ids of its own.
        val pool = testPool(perBlock = 12).flatMap { listOf(it, it.copy(id = "${it.id}-copy", text = " ${it.text}  ")) }
        repeat(200) { seed ->
            val ticket = TicketGenerator(rules, Random(seed)).generate(pool)
            assertEquals(20, ticket.map(::contentKey).distinct().size)
            assertEquals(rules.blockDistribution, ticket.groupingBy { it.block }.eachCount())
        }
    }

    @Test
    fun `the same text with another picture or other answers is another question`() {
        val q = testQuestion("1").copy(imageAsset = "content/img/a.webp")
        assertEquals(contentKey(q), contentKey(q.copy(id = "2")))
        assertFalse(contentKey(q) == contentKey(q.copy(imageAsset = "content/img/b.webp")))
        assertFalse(contentKey(q) == contentKey(q.copy(answers = q.answers.reversed())))
    }

    @Test
    fun `time left is rounded up and ends exactly at the deadline`() {
        val s = ExamSession.start(rules, questions, 5_000)
        assertEquals(1200, s.remainingSeconds(5_000))
        assertEquals(900, s.remainingSeconds(5_000 + 300_000))
        assertEquals(1, s.remainingSeconds(5_000 + 1_199_999))
        assertEquals(0, s.remainingSeconds(5_000 + 1_200_000))
        assertEquals(1, s.answer(questions[0].id, "a", 5_000 + 1_199_999).answers.size)
        assertEquals(0, s.answer(questions[0].id, "a", 5_000 + 1_200_000).answers.size)
    }

    @Test
    fun `time out noticed late still lasts 20 minutes`() {
        val s = ExamSession.start(rules, questions, 5_000).tick(5_000 + 3_600_000)
        assertEquals(FinishReason.TIME_OUT, s.finishReason)
        assertEquals(1_200_000, s.durationMillis)
    }

    @Test
    fun `next tick comes when the shown second changes`() {
        val s = ExamSession.start(rules, questions, 0)
        assertEquals(1000, s.millisToNextSecond(0))
        assertEquals(600, s.millisToNextSecond(400))
        assertEquals(1000, s.millisToNextSecond(3_000))
    }
}
