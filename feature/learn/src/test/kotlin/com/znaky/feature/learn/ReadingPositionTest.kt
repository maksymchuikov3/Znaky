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
        assertEquals(1, section.placeOf("pdr", 1, asBook = true, finished = false).index)
        assertEquals("14.2", section.placeOf("pdr", 1, asBook = true, finished = false).label)
        assertEquals("", section.placeOf("pdr", 2, asBook = true, finished = false).label)
    }

    @Test
    fun `the reader shows every point in force, and a section without points too`() {
        assertEquals(listOf("14.2", "14.3"), section.readerPoints().map { it.n })
        assertEquals(1, section.copy(points = emptyList()).readerPoints().size)
    }

    @Test
    fun `the point is found by its number, items with the same number by position`() {
        assertEquals(1, section.findPoint("14.2", 0))
        assertEquals(-1, section.findPoint("14.9", 1))
        val same = section.copy(points = listOf(PdrPoint("3.45", blocks = text), PdrPoint("3.45", blocks = text)))
        assertEquals(1, same.findPoint("3.45", 1))
    }

    @Test
    fun `rows count the cards and headings above a point, there is no contents card`() {
        // Top bar, title, mode switch and the introduction come first.
        assertEquals(listOf(4, 5, 6), section.pointRows("pdr"))
        assertEquals(listOf(4), section.copy(intro = emptyList(), points = listOf(PdrPoint("1", heading = "Назва", blocks = text))).pointRows("boat"))
    }

    @Test
    fun `an excluded point leads to the next one in the book`() {
        assertEquals(1, section.readableFrom(0))
        assertEquals(1, section.readableFrom(-1))
        assertEquals(2, section.readableFrom(2))
        assertEquals(-1, section.copy(points = emptyList()).readableFrom(0))
    }
}
