package com.znaky.core.domain

import com.znaky.core.domain.review.LeitnerScheduler
import com.znaky.core.model.ReviewCard
import org.junit.Assert.assertEquals
import org.junit.Test

class LeitnerSchedulerTest {
    private val scheduler = LeitnerScheduler()

    @Test
    fun `mistake resets to box 1 due today`() {
        val card = scheduler.schedule(ReviewCard("q", 4, 100), "q", wasCorrect = false, todayEpochDay = 50)
        assertEquals(ReviewCard("q", 1, 50), card)
    }

    @Test
    fun `correct answer moves one box up`() {
        val card = scheduler.schedule(ReviewCard("q", 2, 0), "q", wasCorrect = true, todayEpochDay = 10)
        assertEquals(ReviewCard("q", 3, 13), card)
    }

    @Test
    fun `box is capped at max`() {
        val card = scheduler.schedule(ReviewCard("q", 5, 0), "q", wasCorrect = true, todayEpochDay = 0)
        assertEquals(ReviewCard.MAX_BOX, card.box)
    }

    @Test
    fun `practice ahead of time keeps the date`() {
        var card = scheduler.schedule(null, "q", wasCorrect = true, todayEpochDay = 10)
        repeat(5) { card = scheduler.schedule(card, "q", wasCorrect = true, todayEpochDay = 10) }
        assertEquals(ReviewCard("q", 2, 11), card)
    }

    @Test
    fun `steps are 1, 3, 7, 14 and 60 days`() {
        var card = scheduler.schedule(null, "q", wasCorrect = false, todayEpochDay = 10)
        val steps = List(6) {
            val today = card.dueEpochDay
            card = scheduler.schedule(card, "q", wasCorrect = true, todayEpochDay = today)
            card.dueEpochDay - today
        }
        assertEquals(listOf(1L, 3L, 7L, 14L, 60L, 60L), steps)
    }

    @Test
    fun `second mistake in a row waits until tomorrow`() {
        val first = scheduler.schedule(ReviewCard("q", 3, 10), "q", wasCorrect = false, todayEpochDay = 10)
        assertEquals(10L, first.dueEpochDay)
        assertEquals(ReviewCard("q", 1, 11), scheduler.schedule(first, "q", wasCorrect = false, todayEpochDay = 10))
        assertEquals(ReviewCard("q", 2, 11), scheduler.schedule(first, "q", wasCorrect = true, todayEpochDay = 10))
    }

    @Test
    fun `doubtful answer keeps the box and returns tomorrow`() {
        assertEquals(ReviewCard("q", 4, 11), scheduler.schedule(ReviewCard("q", 4, 10), "q", wasCorrect = true, todayEpochDay = 10, doubtful = true))
        assertEquals(ReviewCard("q", 2, 11), scheduler.schedule(null, "q", wasCorrect = true, todayEpochDay = 10, doubtful = true))
    }

    @Test
    fun `long steps end in the week before the exam`() {
        val days = (1..200).map { scheduler.schedule(ReviewCard("q$it", 5, 10), "q$it", wasCorrect = true, todayEpochDay = 10, examEpochDay = 40).dueEpochDay }
        assertEquals((33L..39L).toSet(), days.toSet())
        // Too close to the exam to come back once more; a short step is not touched.
        assertEquals(70L, scheduler.schedule(ReviewCard("q", 5, 10), "q", wasCorrect = true, todayEpochDay = 10, examEpochDay = 13).dueEpochDay)
        assertEquals(17L, scheduler.schedule(ReviewCard("q", 3, 10), "q", wasCorrect = true, todayEpochDay = 10, examEpochDay = 15).dueEpochDay)
    }
}
