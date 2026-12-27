package com.znaky.core.domain.repository

import com.znaky.core.model.Vehicle
import kotlinx.coroutines.flow.Flow

/** Lessons read to the end. */
data class LessonProgress(val done: Int, val total: Int) {
    /** 0..1 */
    val share: Float get() = if (total == 0) 0f else (done.toFloat() / total).coerceIn(0f, 1f)
}

/** Where the learner is in the theory of a course. */
interface CourseRepository {
    /** The skipper lessons: sections of the two books of navigation rules, appendices not counted. */
    fun observeBoatLessons(): Flow<LessonProgress>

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
