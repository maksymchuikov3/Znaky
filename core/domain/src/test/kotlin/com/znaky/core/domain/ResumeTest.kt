package com.znaky.core.domain

import com.znaky.core.domain.repository.BoatCourse
import com.znaky.core.domain.repository.BoatLesson
import com.znaky.core.domain.repository.Lesson
import com.znaky.core.domain.repository.LessonProgress
import com.znaky.core.domain.resume.ReadingPlace
import com.znaky.core.domain.resume.ResumeTarget
import com.znaky.core.domain.resume.StoredPractice
import com.znaky.core.domain.resume.boatTarget
import com.znaky.core.domain.resume.byRoadSection
import com.znaky.core.domain.resume.otherTopics
import com.znaky.core.domain.resume.placeOnOpening
import com.znaky.core.domain.resume.resumeTarget
import com.znaky.core.domain.resume.sectionOf
import com.znaky.core.domain.resume.targetAfter
import com.znaky.core.domain.resume.testedNumber
import com.znaky.core.model.ExamBlock
import com.znaky.core.model.Topic
import com.znaky.core.model.sectionNumber
import com.znaky.core.model.shortTitle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** What the main button of home opens. */
class ResumeTest {
    private fun lessons(vararg read: Int) = (1..34).map { Lesson("pdr", it, "Розділ $it", read = it in read) }
    private val reading = ReadingPlace("pdr", 16, "16.5", "16.5", 4, savedAtMillis = 100)
    private val done = reading.copy(finished = true)
    private val topics = (1..32).map { Topic("tr-$it", "$it", "Розділ $it", ExamBlock.TRAFFIC_RULES, if (it == 29) 1 else 40) } +
        (1..7).map { Topic("tr-33-$it", "33.$it", "Знаки", ExamBlock.TRAFFIC_RULES, 20) } +
        Topic("fa-37", "37", "Домедична допомога", ExamBlock.FIRST_AID, 60)
    private val tests = topics.byRoadSection()
    private fun left(section: Int) = StoredPractice(
        mode = "topic", topicId = "tr-$section", count = 10, name = "Тест · розділ $section", questionIds = List(10) { "q$it" }, answerOrder = emptyMap(),
        goal = 10, index = 3, results = List(10) { if (it < 3) true else null }, epochDay = 20_000, section = section,
    )

    private fun target(
        place: ReadingPlace? = null, test: StoredPractice? = null, read: IntArray = intArrayOf(), tested: Set<Int> = emptySet(), answered: Boolean = false,
    ) = resumeTarget(place, test, lessons(*read), tests, tested, answered)

    @Test
    fun `a course without history starts from the first section`() =
        assertEquals(ResumeTarget.Start(lessons()[0]), target())

    @Test
    fun `an unfinished section is read first, whatever test was left`() {
        assertEquals(ResumeTarget.Reading(reading, "Розділ 16"), target(place = reading, answered = true))
        assertEquals(ResumeTarget.Reading(reading, "Розділ 16"), target(place = reading, test = left(16), answered = true))
    }

    @Test
    fun `the theory is followed by the test of the same section, then by the next section`() {
        val section = lessons(16)[15]
        assertEquals(ResumeTarget.SectionTest(section, tests.getValue(16)), target(place = done, read = intArrayOf(16)))
        assertEquals(ResumeTarget.SectionTest(section, tests.getValue(16), left(16)), target(place = done, test = left(16), read = intArrayOf(16)))
        assertEquals("the test of another section", ResumeTarget.SectionTest(section, tests.getValue(16)), target(place = done, test = left(3), read = intArrayOf(16)))
        assertEquals(ResumeTarget.NextLesson(lessons()[16]), target(place = done, read = intArrayOf(16), tested = setOf(16)))
        assertEquals("read before", ResumeTarget.NextLesson(lessons()[17]), target(place = done, read = intArrayOf(16, 17), tested = setOf(16)))
    }

    @Test
    fun `a section without questions has no test`() =
        assertEquals(ResumeTarget.NextLesson(lessons()[0]), target(place = done.copy(section = 34), read = intArrayOf(34)))

    @Test
    fun `questions answered before the theory lead to the first section, and the end to extra practice`() {
        assertEquals(ResumeTarget.NextLesson(lessons()[0]), target(answered = true))
        assertEquals(ResumeTarget.Extra, target(place = done, read = (1..34).toList().toIntArray(), tested = setOf(16)))
    }

    @Test
    fun `after the last section come the other topics of the exam, then the exam`() {
        val all = (1..34).toList().toIntArray()
        val others = listOf(
            Topic("cat-b-45", "45", "Категорії B1, B: будова і терміни", ExamBlock.VEHICLE, 33),
            Topic("rs-35", "35", "Основи безпечного водіння", ExamBlock.ROAD_SAFETY, 171),
        )
        val road = topics.filter { it.id.startsWith("tr-") } + others
        fun after(tested: Set<Int>, test: StoredPractice? = null) =
            resumeTarget(done, test, lessons(*all), road.byRoadSection(), tested, answeredBefore = true, others = road.otherTopics())
        assertEquals(listOf(35, 45), road.otherTopics().map { it.sectionNumber })
        assertEquals(ResumeTarget.OtherTopic(others[1]), after(setOf(16)))
        assertEquals(ResumeTarget.OtherTopic(others[1], left(35)), after(setOf(16), left(35)))
        assertEquals(ResumeTarget.OtherTopic(others[0]), after(setOf(16, 35), left(35)))
        assertEquals(ResumeTarget.Extra, after(setOf(16, 35, 45)))
        assertEquals("Автомобіль: будова і терміни", others[0].shortTitle)
        assertEquals(45, road.testedNumber("cat-b-45"))
        assertNull("one sign group", road.testedNumber("tr-33-1"))
    }

    @Test
    fun `the result of a test leads on from its own section`() {
        val others = listOf(Topic("rs-35", "35", "Безпека", ExamBlock.ROAD_SAFETY, 171), Topic("tr-36", "36", "Право", ExamBlock.TRAFFIC_RULES, 8))
        fun after(section: Int, vararg read: Int, tested: Set<Int> = emptySet()) = targetAfter(section, lessons(*read), tests, tested, others)
        assertEquals(ResumeTarget.NextLesson(lessons()[16]), after(16, 16))
        assertEquals("the last section, the first one is not read yet", ResumeTarget.NextLesson(lessons()[0]), after(34, 34))
        assertEquals(ResumeTarget.OtherTopic(others[0]), after(34, *(1..34).toList().toIntArray()))
        assertEquals("a topic taken before the sections", ResumeTarget.OtherTopic(others[1]), after(35))
        assertEquals(ResumeTarget.Extra, after(36, *(1..34).toList().toIntArray(), tested = setOf(35)))
    }

    @Test
    fun `the topics of a section make its test`() {
        assertEquals(10, tests.getValue(16).count)
        assertNull("too few to pick from", tests.getValue(29).count)
        assertEquals(16, topics.sectionOf("tr-16"))
        assertEquals(33, topics.sectionOf(tests.getValue(33).topicIds))
        assertNull("one sign group is a part of the section", topics.sectionOf("tr-33-1"))
        assertNull(topics.sectionOf("fa-37"))
        assertNull(topics.sectionOf(null))
    }

    @Test
    fun `the skipper course continues the card it was left at`() {
        fun lessons(vararg done: Int) = (1..8).map { BoatLesson("w$it", "Урок $it", cards = 5, done = it in done) }
        assertEquals(ResumeTarget.BoatLesson("w1", 1, 8, "Урок 1"), boatTarget(BoatCourse(lessons())))
        // Opened from the list out of turn: that lesson goes on, not the first one.
        assertEquals(ResumeTarget.BoatLesson("w3", 3, 8, "Урок 3", card = 2, started = true), boatTarget(BoatCourse(lessons(1), "w3", 2)))
        assertEquals(ResumeTarget.BoatLesson("w2", 2, 8, "Урок 2", started = true), boatTarget(BoatCourse(lessons(1, 3))))
        assertEquals("a card the lesson no longer has", 4, (boatTarget(BoatCourse(lessons(), "w1", 9)) as ResumeTarget.BoatLesson).card)
        val all = BoatCourse(lessons(*(1..8).toList().toIntArray()))
        assertEquals(ResumeTarget.BoatLesson("w1", 1, 8, "Урок 1", started = true, courseDone = true), boatTarget(all))
        assertEquals(LessonProgress(8, 8), all.progress)
    }

    @Test
    fun `a section that left the book is not continued`() =
        assertEquals(ResumeTarget.NextLesson(lessons()[0]), target(place = reading.copy(section = 99), answered = true))

    @Test
    fun `opening a section keeps the place inside it`() {
        val opened = ReadingPlace("pdr", 16, "16.1", "16.1", 0, savedAtMillis = 300)
        assertEquals(opened, placeOnOpening(null, opened))
        assertEquals(reading.copy(savedAtMillis = 300), placeOnOpening(reading, opened))
        assertEquals(opened, placeOnOpening(ReadingPlace("pdr", 16), opened))
        assertNull(placeOnOpening(done, opened))
        assertEquals(opened.copy(section = 2), placeOnOpening(reading, opened.copy(section = 2)))
    }
}
