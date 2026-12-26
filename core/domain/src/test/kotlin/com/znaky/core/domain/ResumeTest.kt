package com.znaky.core.domain

import com.znaky.core.domain.repository.Lesson
import com.znaky.core.domain.resume.ReadingPlace
import com.znaky.core.domain.resume.ResumeTarget
import com.znaky.core.domain.resume.StoredPractice
import com.znaky.core.domain.resume.placeOnOpening
import com.znaky.core.domain.resume.resumeTarget
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** What «Продовжити навчання» opens. */
class ResumeTest {
    private val today = 20_000L
    private fun lessons(vararg read: Int) = (1..34).map { Lesson("pdr", it, "Розділ $it", read = it in read) }
    private val reading = ReadingPlace("pdr", 16, "16.5", "16.5", 4, savedAtMillis = 100)
    private fun practice(at: Long, daily: Boolean = false, day: Long = today) = StoredPractice(
        mode = "topic", name = "Проїзд перехресть", questionIds = List(20) { "q$it" }, answerOrder = emptyMap(), goal = 20, index = 7,
        results = List(20) { if (it < 7) true else null }, daily = daily, epochDay = day, savedAtMillis = at,
    )

    private fun target(
        place: ReadingPlace? = null, session: StoredPractice? = null, read: IntArray = intArrayOf(), answered: Boolean = false, left: Int = 0,
        lessons: List<Lesson> = lessons(*read), questions: Boolean = true,
    ) = resumeTarget(place, session, lessons, answered, left, today, questions)

    @Test
    fun `a course without history starts from the first section`() =
        assertEquals(ResumeTarget.Start(lessons()[0]), target(left = 25))

    @Test
    fun `an unread first section does not replace the place`() =
        assertEquals(ResumeTarget.Reading(reading, "Розділ 16"), target(place = reading, left = 12))

    @Test
    fun `the latest unfinished activity wins`() {
        assertEquals(ResumeTarget.Practice(practice(200)), target(place = reading, session = practice(200)))
        assertEquals(ResumeTarget.Reading(reading, "Розділ 16"), target(place = reading, session = practice(50)))
        assertEquals(ResumeTarget.Practice(practice(50)), target(place = reading.copy(finished = true), session = practice(50)))
    }

    @Test
    fun `the lesson of another day is out of date`() {
        assertEquals(ResumeTarget.TodayLesson(12), target(session = practice(200, daily = true, day = today - 1), answered = true, left = 12))
        assertEquals(ResumeTarget.Practice(practice(200, daily = true)), target(session = practice(200, daily = true), answered = true, left = 12))
    }

    @Test
    fun `after everything started is finished comes the next step`() {
        val done = reading.copy(finished = true)
        assertEquals(ResumeTarget.TodayLesson(12), target(place = done, read = intArrayOf(16), left = 12))
        assertEquals(ResumeTarget.NextLesson(lessons()[16]), target(place = done, read = intArrayOf(16)))
        assertEquals(ResumeTarget.NextLesson(lessons()[0]), target(answered = true))
        assertEquals(ResumeTarget.Extra, target(place = done, read = (1..34).toList().toIntArray()))
    }

    @Test
    fun `the skipper course continues its own books and skips the appendices`() {
        val books = listOf(Lesson("boat", 1, "Загальні положення", read = true), Lesson("psvv", 9, "Сигналізація", appendix = true), Lesson("psvv", 3, "Візуальна сигналізація суден"))
        val place = ReadingPlace("boat", 1, finished = true)
        assertEquals(ResumeTarget.NextLesson(books[2]), target(place = place, lessons = books, questions = false))
        val appendix = ReadingPlace("psvv", 9, "1", savedAtMillis = 5)
        assertEquals(ResumeTarget.Reading(appendix, "Сигналізація"), target(place = appendix, lessons = books, questions = false))
    }

    @Test
    fun `a section that left the book is not continued`() =
        assertEquals(ResumeTarget.NextLesson(lessons()[0]), target(place = reading.copy(section = 99), answered = true))

    @Test
    fun `opening a section keeps the place inside it and an unfinished session`() {
        val opened = ReadingPlace("pdr", 16, "16.1", "16.1", 0, savedAtMillis = 300)
        assertEquals(opened, placeOnOpening(null, null, opened, today))
        assertEquals(reading.copy(savedAtMillis = 300), placeOnOpening(reading, null, opened, today))
        assertEquals(opened, placeOnOpening(ReadingPlace("pdr", 16), null, opened, today))
        assertNull(placeOnOpening(reading.copy(finished = true), null, opened, today))
        assertNull(placeOnOpening(reading, practice(200), opened.copy(section = 2), today))
        assertEquals(opened.copy(section = 2), placeOnOpening(reading, practice(50), opened.copy(section = 2), today))
    }
}
