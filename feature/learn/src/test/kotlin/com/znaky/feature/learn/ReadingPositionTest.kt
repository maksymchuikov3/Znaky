package com.znaky.feature.learn

import org.junit.Assert.assertEquals
import org.junit.Test

class ReadingPositionTest {
    private val text = listOf(PdrBlock(t = "p", text = "Текст"))
    private val section = PdrSection(
        n = 14, title = "Обгін", intro = text,
        points = listOf(PdrPoint("14.1", excluded = true, blocks = text), PdrPoint("14.2", blocks = text), PdrPoint("14.3", note = true, blocks = text)),
    )

    @Test
    fun `a place keeps the position in the section, a note has no label`() {
        assertEquals(1, section.placeOf("pdr", 1, finished = false).index)
        assertEquals("14.2", section.placeOf("pdr", 1, finished = false).label)
        assertEquals("", section.placeOf("pdr", 2, finished = false).label)
    }

    @Test
    fun `the reader shows every point in force, and a section without points too`() {
        assertEquals(listOf("14.2", "14.3"), section.readerPoints().map { it.n })
        assertEquals(1, section.copy(points = emptyList()).readerPoints().size)
    }
}
