package com.znaky.core.domain.resume

import com.znaky.core.domain.repository.BoatCourse
import com.znaky.core.domain.repository.Lesson
import com.znaky.core.domain.repository.nextLesson
import com.znaky.core.model.ExamBlock
import com.znaky.core.model.PDR_BOOK
import com.znaky.core.model.ReviewCard
import com.znaky.core.model.Topic
import com.znaky.core.model.Vehicle
import com.znaky.core.model.isOther
import com.znaky.core.model.sectionNumber
import kotlinx.coroutines.flow.Flow

/** Where reading stopped in a course. */
data class ReadingPlace(
    /** «pdr», «boat» or «psvv». */
    val book: String,
    val section: Int,
    /** Number of the point («16.5»); empty when only the section is known or the item has no number. */
    val point: String = "",
    /** The number as it is shown («1.4.1-1.4.7»); empty for notes. */
    val label: String = "",
    /** Position among the points of the section, tells apart items with the same number; -1 when unknown. */
    val index: Int = -1,
    /** Always true since the list «Пункти» is gone; kept so saved progress and its copies stay readable. */
    val asBook: Boolean = false,
    /** The end of the section was reached. */
    val finished: Boolean = false,
    val savedAtMillis: Long = 0,
)

/** A practice session left before its end. */
data class StoredPractice(
    val mode: String,
    val topicId: String? = null,
    val filter: String? = null,
    val count: Int? = null,
    /** The title the session was opened with, if any. */
    val title: String? = null,
    /** The title in the header of the session. */
    val name: String,
    /** In the order of the session, second tries of mistakes included. */
    val questionIds: List<String>,
    /** Question id to its answer ids in the order they were shown. */
    val answerOrder: Map<String, List<String>>,
    /** Questions the session started with. */
    val goal: Int,
    val index: Int,
    /** The answer given to the current question; null when it is not answered yet. */
    val selectedAnswerId: String? = null,
    val results: List<Boolean?>,
    /** Repetition card of the current question before that answer. */
    val cardBefore: ReviewCard? = null,
    val doubtful: Boolean = false,
    /** Made for one day (the lesson of the plan, the repetition queue): out of date tomorrow. */
    val daily: Boolean = false,
    val epochDay: Long,
    val savedAtMillis: Long = 0,
    /** Question id to the answer given, of the questions already passed. */
    val given: Map<String, String> = emptyMap(),
    /** The ПДР section or the topic outside the sections whose test this is; null for every other practice. */
    val section: Int? = null,
) {
    val isRetry: Boolean get() = index >= goal

    fun isCurrent(today: Long): Boolean = !daily || epochDay == today

    companion object {
        /** The [mode] of «Мої помилки». */
        const val MISTAKES = "mistakes"
    }
}

/** How many questions the short test of a section has. */
const val SHORT_TEST = 10

/** The quickest check of a section just read. */
const val QUICK_TEST = 5

/** The test of a ПДР section: the official questions of its [topics]. */
data class SectionQuestions(val topics: List<Topic>) {
    /** As a practice session lists them. */
    val topicIds: String get() = topics.joinToString(",") { it.id }
    val total: Int get() = topics.sumOf { it.questionCount }

    /** The number of questions to pick; null when the section has too few to pick from. */
    val count: Int? get() = SHORT_TEST.takeIf { total > it }
}

/** Official questions by ПДР section: «33» spans the seven sign groups (33.1 … 33.7), the others have one topic each. */
fun List<Topic>.byRoadSection(): Map<Int, SectionQuestions> =
    filter { it.block == ExamBlock.TRAFFIC_RULES && it.id.startsWith("tr-") }
        .groupBy { it.number.substringBefore('.').toIntOrNull() ?: 0 }
        .filterKeys { it in 1..34 }
        .mapValues { SectionQuestions(it.value) }

/** The section whose whole test the comma-separated [topicIds] are; null for a part of a section or anything else. */
fun List<Topic>.sectionOf(topicIds: String?): Int? {
    val ids = topicIds.orEmpty().split(',').map { it.trim() }.filter { it.isNotEmpty() }.toSet()
    return byRoadSection().entries.firstOrNull { (_, test) -> test.topics.map { it.id }.toSet() == ids }?.key
}

/** Topics of the exam that no section of the Rules covers (35–39 and those of the category), by number. */
fun List<Topic>.otherTopics(): List<Topic> =
    filter { it.isOther }.sortedBy { it.sectionNumber }

/** The number a finished test is remembered by: the section, or a topic outside the sections. */
fun List<Topic>.testedNumber(topicIds: String?): Int? =
    sectionOf(topicIds) ?: firstOrNull { it.isOther && it.id == topicIds?.trim() }?.sectionNumber

/** Keeps the reading place, the finished section tests and the unfinished practice of every course. */
interface ResumeStore {
    fun observeReading(vehicle: Vehicle): Flow<ReadingPlace?>

    /** The unfinished test of a section, or with [sectionTest] = false the unfinished practice of any other kind. */
    fun observePractice(vehicle: Vehicle, sectionTest: Boolean): Flow<StoredPractice?>

    /** Sections whose test was finished at least once. */
    fun observeTested(vehicle: Vehicle): Flow<Set<Int>>

    suspend fun saveReading(vehicle: Vehicle, place: ReadingPlace)

    /** A section test and another practice do not replace each other. */
    suspend fun savePractice(vehicle: Vehicle, practice: StoredPractice)

    suspend fun clearPractice(vehicle: Vehicle, sectionTest: Boolean)

    suspend fun markTested(vehicle: Vehicle, section: Int)
}

/** What the main button of home opens. */
sealed interface ResumeTarget {
    /** A course without history: its first lesson. Null when the course has no texts. */
    data class Start(val lesson: Lesson?) : ResumeTarget

    data class Reading(val place: ReadingPlace, val title: String) : ResumeTarget

    /** The section is read, its test is not finished; [practice] is the test left halfway. */
    data class SectionTest(val lesson: Lesson, val questions: SectionQuestions, val practice: StoredPractice? = null) : ResumeTarget

    data class NextLesson(val lesson: Lesson) : ResumeTarget

    /** Lesson [number] of [total] of the skipper course, open at [card] (from 0). */
    data class BoatLesson(
        val id: String,
        val number: Int,
        val total: Int,
        val title: String,
        val card: Int = 0,
        /** Something of the course has been read before. */
        val started: Boolean = false,
        /** Every lesson is finished: the course starts over. */
        val courseDone: Boolean = false,
    ) : ResumeTarget

    /** Every section is read: the exam also asks about topics outside them. [practice] is the topic left halfway. */
    data class OtherTopic(val topic: Topic, val practice: StoredPractice? = null) : ResumeTarget

    /** Every section and every other topic is gone through: the mock exam. */
    data object Extra : ResumeTarget
}

/**
 * One route through the course: read a section, take its test, go on to the next unread section; after the last
 * one the [others], topics of the exam outside the sections, and then the mock exam.
 * Practice of any other kind never changes it. [lessons] are the sections in order, [tests] and [tested] go by
 * section number, [test] is the section or topic test left halfway.
 */
fun resumeTarget(
    reading: ReadingPlace?,
    test: StoredPractice?,
    lessons: List<Lesson>,
    tests: Map<Int, SectionQuestions>,
    tested: Set<Int>,
    answeredBefore: Boolean,
    others: List<Topic> = emptyList(),
): ResumeTarget {
    val here = reading?.let { r -> lessons.indexOfFirst { it.book == r.book && it.section == r.section } } ?: -1
    if (reading != null && here >= 0) {
        val lesson = lessons[here]
        if (!reading.finished) return ResumeTarget.Reading(reading, lesson.title)
        val questions = tests[lesson.section]?.takeIf { lesson.book == PDR_BOOK && it.total > 0 }
        if (questions != null && lesson.section !in tested) {
            return ResumeTarget.SectionTest(lesson, questions, test?.takeIf { it.section == lesson.section })
        }
    }

    // Appendices are reference material, not lessons.
    val route = lessons.withIndex().filter { !it.value.appendix }
    val read = route.indices.filter { route[it].value.read }.mapTo(HashSet()) { it + 1 }
    if (here < 0 && !answeredBefore && read.isEmpty()) return ResumeTarget.Start(route.firstOrNull()?.value)
    val last = route.indexOfLast { it.index <= here } + 1
    val next = nextLesson(last.coerceAtLeast(1), read, route.size)
    if (next != null) return ResumeTarget.NextLesson(route[next - 1].value)
    val other = others.firstOrNull { it.sectionNumber !in tested } ?: return ResumeTarget.Extra
    return ResumeTarget.OtherTopic(other, test?.takeIf { it.section == other.sectionNumber })
}

/** What comes after the test of [section], a section or a topic outside them, whatever is read meanwhile. */
fun targetAfter(
    section: Int,
    lessons: List<Lesson>,
    tests: Map<Int, SectionQuestions>,
    tested: Set<Int>,
    others: List<Topic>,
): ResumeTarget {
    val done = tested + section
    others.firstOrNull { it.sectionNumber > section && it.sectionNumber !in done }
        ?.takeIf { others.any { topic -> topic.sectionNumber == section } }
        ?.let { return ResumeTarget.OtherTopic(it) }
    val place = lessons.firstOrNull { it.book == PDR_BOOK && it.section == section }?.let { ReadingPlace(PDR_BOOK, section, finished = true) }
    return resumeTarget(place, test = null, lessons = lessons, tests = tests, tested = done, answeredBefore = true, others = others)
}

/** The lesson left halfway, or the first one that is not finished; after the last lesson the course starts over. */
fun boatTarget(course: BoatCourse): ResumeTarget {
    val lessons = course.lessons
    if (lessons.isEmpty()) return ResumeTarget.Start(null)
    val left = lessons.indexOfFirst { it.id == course.lastLesson && !it.done }
    val at = if (left >= 0) left else lessons.indexOfFirst { !it.done }
    val lesson = lessons[at.coerceAtLeast(0)]
    return ResumeTarget.BoatLesson(
        id = lesson.id,
        number = at.coerceAtLeast(0) + 1,
        total = lessons.size,
        title = lesson.title,
        card = if (left >= 0) course.lastCard.coerceIn(0, (lesson.cards - 1).coerceAtLeast(0)) else 0,
        started = left >= 0 || lessons.any { it.done },
        courseDone = at < 0,
    )
}

/** What to keep when a section is only opened, before anything is read in it; null = keep what is saved. */
fun placeOnOpening(current: ReadingPlace?, opened: ReadingPlace): ReadingPlace? {
    val same = current?.book == opened.book && current.section == opened.section
    return when {
        !same || current == null -> opened
        current.finished -> null
        // Kept by an older version: only the section is known.
        current.index < 0 -> opened
        else -> current.copy(savedAtMillis = opened.savedAtMillis)
    }
}
