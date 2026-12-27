package com.znaky.core.domain.resume

import com.znaky.core.domain.repository.BoatCourse
import com.znaky.core.domain.repository.Lesson
import com.znaky.core.domain.repository.nextLesson
import com.znaky.core.model.ReviewCard
import com.znaky.core.model.Vehicle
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
    /** Read in «Як книга», not in «Пункти». */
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
) {
    val isRetry: Boolean get() = index >= goal

    /** A session over the questions whose latest answer was wrong. */
    val isMistakes: Boolean get() = mode == MISTAKES

    fun isCurrent(today: Long): Boolean = !daily || epochDay == today

    companion object {
        /** The [mode] of «Мої помилки». */
        const val MISTAKES = "mistakes"
    }
}

/** Keeps one reading place and one unfinished practice session for every course. */
interface ResumeStore {
    fun observeReading(vehicle: Vehicle): Flow<ReadingPlace?>

    fun observePractice(vehicle: Vehicle): Flow<StoredPractice?>

    suspend fun saveReading(vehicle: Vehicle, place: ReadingPlace)

    suspend fun savePractice(vehicle: Vehicle, practice: StoredPractice)

    suspend fun clearPractice(vehicle: Vehicle)
}

/** What the main button of home opens. */
sealed interface ResumeTarget {
    /** A course without history: its first lesson. Null when the course has no texts. */
    data class Start(val lesson: Lesson?) : ResumeTarget

    data class Reading(val place: ReadingPlace, val title: String) : ResumeTarget

    data class Practice(val practice: StoredPractice) : ResumeTarget

    /** Everything started is finished; today's lesson of the plan is not. */
    data class TodayLesson(val questions: Int) : ResumeTarget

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

    /** Everything is read and done for today. */
    data object Extra : ResumeTarget
}

/**
 * The latest unfinished activity; when there is none, the next step: today's lesson, then the next unread section.
 * [lessons] are the sections of the course in order, [questionsLeft] is what is left of today's lesson.
 */
fun resumeTarget(
    reading: ReadingPlace?,
    practice: StoredPractice?,
    lessons: List<Lesson>,
    answeredBefore: Boolean,
    questionsLeft: Int,
    today: Long,
    hasQuestions: Boolean = true,
): ResumeTarget {
    val here = reading?.let { r -> lessons.indexOfFirst { it.book == r.book && it.section == r.section } } ?: -1
    val unread = reading?.takeIf { here >= 0 && !it.finished }
    val session = practice?.takeIf { it.isCurrent(today) }
    if (session != null && (unread == null || session.savedAtMillis >= unread.savedAtMillis)) return ResumeTarget.Practice(session)
    if (unread != null) return ResumeTarget.Reading(unread, lessons[here].title)

    // Appendices are reference material, not lessons.
    val route = lessons.withIndex().filter { !it.value.appendix }
    val read = route.indices.filter { route[it].value.read }.mapTo(HashSet()) { it + 1 }
    if (here < 0 && !answeredBefore && read.isEmpty()) return ResumeTarget.Start(route.firstOrNull()?.value)
    if (questionsLeft > 0) return ResumeTarget.TodayLesson(questionsLeft)
    val last = route.indexOfLast { it.index <= here } + 1
    val next = nextLesson(last.coerceAtLeast(1), read, route.size)
    if (next != null) return ResumeTarget.NextLesson(route[next - 1].value)
    return if (hasQuestions) ResumeTarget.Extra else ResumeTarget.Start(route.firstOrNull()?.value)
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

/**
 * What to keep when a section is only opened, before anything is read in it; null = keep what is saved.
 * The place inside the same section stays, and an unfinished practice session stays the latest activity.
 */
fun placeOnOpening(current: ReadingPlace?, practice: StoredPractice?, opened: ReadingPlace, today: Long): ReadingPlace? {
    if (practice != null && practice.isCurrent(today) && practice.savedAtMillis > (current?.savedAtMillis ?: 0)) return null
    val same = current?.book == opened.book && current.section == opened.section
    return when {
        !same || current == null -> opened
        current.finished -> null
        // Kept by an older version: only the section is known.
        current.index < 0 -> opened
        else -> current.copy(savedAtMillis = opened.savedAtMillis)
    }
}
