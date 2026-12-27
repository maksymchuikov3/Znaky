package com.znaky.core.domain

import com.znaky.core.domain.exam.ExamAttempt
import com.znaky.core.domain.exam.ExamAttemptStore
import com.znaky.core.domain.exam.ExamAttempts
import com.znaky.core.domain.exam.ExamClock
import com.znaky.core.domain.exam.ExamRules
import com.znaky.core.domain.exam.ExamSession
import com.znaky.core.domain.exam.StoredAttempt
import com.znaky.core.domain.exam.TicketGenerator
import com.znaky.core.domain.repository.QuestionRepository
import com.znaky.core.model.LicenseCategory
import com.znaky.core.model.Question
import com.znaky.core.model.Topic
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/** An exam survives the app being closed, does not follow the calendar clock and ends with a restart of the phone. */
class ExamAttemptsTest {
    private class Clock(var elapsed: Long = 50_000, var wall: Long = 1_000_000_000, var boot: Int = 7) : ExamClock {
        override fun elapsedMillis() = elapsed
        override fun wallMillis() = wall
        override fun bootId() = boot
    }

    private class Store : ExamAttemptStore {
        var saved: StoredAttempt? = null
        override suspend fun load() = saved
        override suspend fun save(attempt: StoredAttempt) { saved = attempt }
        override suspend fun clear() { saved = null }
    }

    private class Questions(var all: List<Question>) : QuestionRepository {
        override fun observeTopics(): Flow<List<Topic>> = flowOf(emptyList())
        override suspend fun getTopic(topicId: String): Topic? = null
        override suspend fun getQuestionsForTopic(topicId: String) = emptyList<Question>()
        override suspend fun getQuestions(ids: Collection<String>) = ids.mapNotNull { id -> all.firstOrNull { it.id == id } }
        override suspend fun getQuestionPool(category: LicenseCategory) = all
        override suspend fun getRuleClauses() = emptyMap<String, String>()
        override suspend fun getSources() = null
        override suspend fun ensureContentLoaded() = Unit
    }

    private val rules = ExamRules.Default
    private val clock = Clock()
    private val store = Store()
    private val bank = Questions(testPool())
    private val attempts = ExamAttempts(bank, store, clock)

    private fun running(): ExamAttempt {
        val ticket = TicketGenerator(rules, Random(1), shuffleAnswers = false).generate(bank.all)
        return ExamAttempt(ExamSession.start(rules, ticket, clock.elapsed).answer(ticket[0].id, "b", clock.elapsed), clock.wall)
    }

    @Test
    fun `attempt goes on with the time really left whatever the calendar says`() = runTest {
        val before = running()
        attempts.save(before)
        clock.elapsed += 300_000
        for (shift in listOf(-3_600_000L, 3_600_000L)) {
            clock.wall += shift
            assertTrue(attempts.hasRunning())
            val after = attempts.resume()!!
            assertEquals(before, after)
            assertEquals(900, after.session.remainingSeconds(clock.elapsedMillis()))
        }
    }

    @Test
    fun `restart of the phone interrupts the attempt once`() = runTest {
        attempts.save(running())
        clock.boot++
        clock.elapsed = 90_000
        assertFalse(attempts.hasRunning())
        assertNull(attempts.resume())
        assertTrue(attempts.takeInterrupted())
        assertFalse(attempts.takeInterrupted())
    }

    @Test
    fun `running attempt is not reported as interrupted`() = runTest {
        attempts.save(running())
        assertFalse(attempts.takeInterrupted())
        assertTrue(attempts.hasRunning())
    }

    @Test
    fun `the test for skippers comes back with its own rules`() = runTest {
        bank.all = List(12) { testQuestion("o-w-$it").copy(topicId = "bt-ruh") }
        val ticket = TicketGenerator(ExamRules.Boat, Random(1), shuffleAnswers = false).generate(bank.all)
        attempts.save(ExamAttempt(ExamSession.start(ExamRules.Boat, ticket, clock.elapsed), clock.wall))
        assertEquals(ExamRules.Boat, attempts.resume()?.session?.rules)
    }

    @Test
    fun `ticket with a question gone from the bank is dropped`() = runTest {
        val attempt = running()
        attempts.save(attempt)
        bank.all = bank.all - attempt.session.questions[3]
        assertFalse(attempts.hasRunning())
        assertNull(store.saved)
    }
}
