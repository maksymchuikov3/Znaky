package com.znaky.core.domain.exam

import com.znaky.core.domain.repository.QuestionRepository
import com.znaky.core.model.BOAT_TOPIC_PREFIX

/** What is kept of a running attempt so that it survives the app being closed by the system. */
data class StoredAttempt(
    val questionIds: List<String>,
    /** questionId -> answerId */
    val answers: Map<String, String>,
    val currentIndex: Int,
    /** By [ExamClock.elapsedMillis]. */
    val startedAtMillis: Long,
    val startedAtWallMillis: Long,
    val bootId: Int,
)

/** Keeps at most one running attempt. */
interface ExamAttemptStore {
    suspend fun load(): StoredAttempt?

    suspend fun save(attempt: StoredAttempt)

    suspend fun clear()
}

/** A running attempt with its calendar date. */
data class ExamAttempt(val session: ExamSession, val startedAtWallMillis: Long)

/** The attempt left unfinished when the app was closed. */
class ExamAttempts(
    private val questions: QuestionRepository,
    private val store: ExamAttemptStore,
    private val clock: ExamClock,
) {
    /** Whether an attempt can be continued, or its result shown when the time has run out meanwhile. */
    suspend fun hasRunning(): Boolean {
        if (store.load()?.let(::isOfThisBoot) != true) return false
        questions.ensureContentLoaded()
        return resume() != null
    }

    /** Continues the saved attempt; null when there is none or the phone was restarted since. */
    suspend fun resume(): ExamAttempt? {
        val saved = store.load()?.takeIf(::isOfThisBoot) ?: return null
        val ticket = questions.getQuestions(saved.questionIds)
        // The question bank was updated and a question is gone: such a ticket cannot be continued.
        if (ticket.isEmpty() || ticket.size != saved.questionIds.size) {
            store.clear()
            return null
        }
        val rules = if (ticket.all { it.topicId.startsWith(BOAT_TOPIC_PREFIX) }) ExamRules.Boat else ExamRules.Default
        val session = ExamSession(rules, ticket, saved.startedAtMillis, saved.answers, saved.currentIndex)
        return ExamAttempt(session, saved.startedAtWallMillis)
    }

    /** True once after a restart of the phone interrupted an attempt; the attempt is dropped. */
    suspend fun takeInterrupted(): Boolean {
        val saved = store.load() ?: return false
        if (isOfThisBoot(saved)) return false
        store.clear()
        return true
    }

    suspend fun save(attempt: ExamAttempt) = with(attempt.session) {
        store.save(StoredAttempt(questions.map { it.id }, answers, currentIndex, startedAtMillis, attempt.startedAtWallMillis, clock.bootId()))
    }

    suspend fun clear() = store.clear()

    private fun isOfThisBoot(saved: StoredAttempt) =
        saved.bootId == clock.bootId() && saved.startedAtMillis <= clock.elapsedMillis()
}
