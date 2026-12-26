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

    /**
     * The ПДР section to continue with: the one opened last, or the next one not read yet when that one is finished.
     * Null when nothing was opened, everything is read, or the course does not study the ПДР.
     */
    suspend fun resumeSection(vehicle: Vehicle): Int?
}

/** The section to continue with after [last] was opened, given the [read] ones; see [CourseRepository.resumeSection]. */
fun nextLesson(last: Int, read: Set<Int>, total: Int): Int? =
    if (last !in 1..total) null else (last..total).firstOrNull { it !in read } ?: (1 until last).firstOrNull { it !in read }
