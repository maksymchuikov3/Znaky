package com.znaky.core.domain.review

import com.znaky.core.model.ReviewCard

/**
 * Spaced repetition with Leitner boxes. A correct answer moves the question one box up
 * (1 → 3 → 7 → 14 days, then learned and checked after 60); a mistake sends it back to box 1, due today,
 * and a second mistake in a row leaves it for tomorrow. Practice ahead of time does not shorten the way.
 */
class LeitnerScheduler(
    /** Days until the next review, indexed by box - 1. */
    private val intervalsDays: List<Int> = listOf(0, 1, 3, 7, 14, 60),
) {
    init {
        require(intervalsDays.size == ReviewCard.MAX_BOX)
    }

    /**
     * [doubtful]: right, but not sure. Such an answer keeps the box and comes back tomorrow.
     * With [examEpochDay] the long steps end before the exam instead of after it.
     */
    fun schedule(
        previous: ReviewCard?,
        questionId: String,
        wasCorrect: Boolean,
        todayEpochDay: Long,
        examEpochDay: Long? = null,
        doubtful: Boolean = false,
    ): ReviewCard {
        if (!wasCorrect) {
            val again = previous != null && previous.box == ReviewCard.MIN_BOX && previous.dueEpochDay >= todayEpochDay
            return ReviewCard(questionId, ReviewCard.MIN_BOX, if (again) todayEpochDay + 1 else todayEpochDay)
        }
        if (previous != null && previous.box > ReviewCard.MIN_BOX) {
            if (doubtful) return previous.copy(dueEpochDay = todayEpochDay + 1)
            if (previous.dueEpochDay > todayEpochDay) return previous
        }
        val box = ((previous?.box ?: ReviewCard.MIN_BOX) + 1).coerceAtMost(ReviewCard.MAX_BOX)
        return ReviewCard(questionId, box, dueDay(questionId, intervalsDays[box - 1], todayEpochDay, examEpochDay))
    }

    /** A long step over the exam lands in the week before it; the questions are spread over that week. */
    private fun dueDay(questionId: String, interval: Int, today: Long, exam: Long?): Long {
        val due = today + interval
        if (exam == null || interval < LONG_STEP || due < exam) return due
        val first = maxOf(exam - LAST_DAYS, today + MIN_GAP)
        return if (first < exam) first + questionId.hashCode().mod((exam - first).toInt()) else due
    }

    private companion object {
        const val LONG_STEP = 14
        const val LAST_DAYS = 7
        const val MIN_GAP = 3
    }
}
