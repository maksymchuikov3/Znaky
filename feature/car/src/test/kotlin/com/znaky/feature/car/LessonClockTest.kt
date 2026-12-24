package com.znaky.feature.car

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class LessonClockTest {
    private val frame = 1f / 60
    private val book = Json { ignoreUnknownKeys = true }
        .decodeFromString(OverviewBook.serializer(), File("src/main/assets/overview/overview.json").readText())

    /** Plays a whole lesson with a voice that says [rate] characters a second; checks no step ends before it is read out. */
    private fun playAloud(lesson: OverviewLesson, rate: Float, speed: Int) {
        val clock = LessonClock(lesson.steps.map { it.text }, lesson.period / lesson.steps.size)
        repeat(lesson.steps.size) { i ->
            assertEquals(i, clock.step)
            val run = clock.run
            val needed = lesson.steps[i].text.length / rate / speed
            var t = 0f
            while (clock.run == run) {
                clock.tick(frame, speed, if (t < needed) Speech.Speaking else Speech.Done)
                t += frame
            }
            assertTrue("${lesson.title}, крок ${i + 1}: $t < $needed", t >= needed + LessonClock.PAUSE - 2 * frame)
            assertTrue("${lesson.title}, крок ${i + 1}: задовга пауза", t <= needed + LessonClock.PAUSE + 3 * frame)
        }
        assertEquals(0, clock.step)
    }

    @Test
    fun `every step of every vehicle is read to the end`() {
        val keys = book.vehicles.map { v -> v.id to v.groups.flatMap { it.systems }.mapNotNull { it.lesson } }
        assertTrue(keys.all { it.second.isNotEmpty() })
        for (lesson in book.lessons.values) for (rate in listOf(7f, 13f, 20f)) for (speed in 1..2) playAloud(lesson, rate, speed)
    }

    @Test
    fun `without voice a step lasts as long as its text and speed halves it`() {
        fun seconds(text: String, speed: Int): Float {
            val clock = LessonClock(listOf(text, "далі"), 2f)
            var t = 0f
            while (clock.step == 0) { clock.tick(frame, speed, Speech.Off); t += frame }
            return t
        }
        assertEquals(2f, seconds("Коротко", 1), 0.1f)
        assertEquals(7f, seconds("а".repeat(90), 1), 0.1f)
        assertEquals(3.5f, seconds("а".repeat(90), 2), 0.1f)
    }

    @Test
    fun `waits for the engine but not for ever for a silent one`() {
        val clock = LessonClock(listOf("Перший крок", "Другий крок"), 2f)
        repeat(6000) { clock.tick(frame, 1, Speech.Waiting) }
        assertEquals(0, clock.step)
        assertEquals(0f, clock.frac, 0f)
        repeat(60 * 14) { clock.tick(frame, 1, Speech.Speaking) }
        assertEquals(1, clock.step)
    }
}
