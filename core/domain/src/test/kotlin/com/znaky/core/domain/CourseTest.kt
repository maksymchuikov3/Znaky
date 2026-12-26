package com.znaky.core.domain

import com.znaky.core.domain.repository.LessonProgress
import com.znaky.core.domain.repository.nextLesson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CourseTest {
    @Test
    fun `an unfinished lesson is continued`() = assertEquals(8, nextLesson(last = 8, read = setOf(1, 2), total = 34))

    @Test
    fun `after a finished lesson comes the next unread one`() = assertEquals(10, nextLesson(last = 8, read = setOf(8, 9), total = 34))

    @Test
    fun `after the last lesson the skipped ones remain`() = assertEquals(2, nextLesson(last = 3, read = setOf(1, 3), total = 3))

    @Test
    fun `nothing opened or everything read means the contents`() {
        assertNull(nextLesson(last = -1, read = emptySet(), total = 34))
        assertNull(nextLesson(last = 2, read = setOf(1, 2, 3), total = 3))
    }

    @Test
    fun `lesson share stays within the whole`() {
        assertEquals(0f, LessonProgress(0, 0).share)
        assertEquals(1f, LessonProgress(20, 14).share)
    }
}
