package com.znaky.core.domain.repository

import com.znaky.core.model.Vehicle
import kotlinx.coroutines.flow.Flow

/** Lessons read to the end. */
data class LessonProgress(val done: Int, val total: Int) {
    /** 0..1 */
    val share: Float get() = if (total == 0) 0f else (done.toFloat() / total).coerceIn(0f, 1f)
}

/** A lesson of the skipper course: [cards] of verbatim clauses. */
data class BoatLesson(val id: String, val title: String, val cards: Int, val done: Boolean = false)

/** The skipper course with the card where the last unfinished lesson was left. */
data class BoatCourse(val lessons: List<BoatLesson> = emptyList(), val lastLesson: String? = null, val lastCard: Int = 0) {
    val progress: LessonProgress get() = LessonProgress(lessons.count { it.done }, lessons.size)
}

/** Where the learner is in the theory of a course. */
interface CourseRepository {
    /** The skipper lessons. Reading the books of rules does not count as lessons. */
    fun observeBoatCourse(): Flow<BoatCourse>

    /** Keeps the card that is on the screen; a lesson that is read again keeps nothing. */
    fun saveBoatCard(lesson: String, card: Int)

    fun finishBoatLesson(lesson: String)

    /** Sections of the course with text, in study order. */
    fun observeLessons(vehicle: Vehicle): Flow<List<Lesson>>
}

/** The section to continue with after [last] was opened, given the [read] ones. */
fun nextLesson(last: Int, read: Set<Int>, total: Int): Int? =
    if (last !in 1..total) null else (last..total).firstOrNull { it !in read } ?: (1 until last).firstOrNull { it !in read }

/** A section of a book of rules as a lesson of the course. */
data class Lesson(
    val book: String,
    val section: Int,
    val title: String,
    val read: Boolean = false,
    /** Reference material after the lessons («Д1»). */
    val appendix: Boolean = false,
    /** How many points the section has. */
    val points: Int = 0,
)
