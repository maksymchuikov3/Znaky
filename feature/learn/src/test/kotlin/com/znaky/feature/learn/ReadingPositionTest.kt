package com.znaky.feature.learn

import org.junit.Assert.assertEquals
import org.junit.Test

/** A saved place finds its point again, also after the rules were updated. */
class ReadingPositionTest {
    private fun point(n: String, heading: String? = null, note: Boolean = false) = PdrPoint(n = n, heading = heading, note = note, blocks = emptyList())
    private val section = PdrSection(n = 16, title = "Проїзд перехресть", points = listOf(point("16.1"), point("16.2"), point("16.5", heading = "Регульовані перехрестя"), point("16.6")))

    @Test
    fun `the point is found by its number`() {
        assertEquals(2, section.findPoint("16.5", 2))
        assertEquals(2, section.findPoint("16.5", 0))
        assertEquals(-1, section.findPoint("16.9", 2))
        assertEquals(-1, section.findPoint("", 2))
    }

    @Test
    fun `items with the same number are told apart by position`() {
        val notes = section.copy(points = listOf(point("3.45", note = true), point("3.45", note = true)))
        assertEquals(1, notes.findPoint("3.45", 1))
        assertEquals("", notes.placeOf("pdr", 1, asBook = false, finished = false).label)
    }

    @Test
    fun `rows count the cards and headings above a point`() {
        // Top bar, title, mode switch and the contents card come first; the third point has a heading.
        assertEquals(listOf(4, 5, 7, 8), section.pointRows("pdr"))
        assertEquals(listOf(3), section.copy(points = listOf(point("1"))).pointRows("boat"))
    }
}
