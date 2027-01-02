package com.znaky.feature.learn

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** [paginate] with fake sizes: one text line = 10 px, a picture = 50 px, gap = 2 px, a page = 100 px. */
class ReaderPagingTest {
    private fun t(lines: Int, kind: TextKind = TextKind.Body) = Piece.Txt("x".repeat(lines), kind)
    private val pic = Piece.Pic(PointIllustration("f", "Мал. 1"))
    private fun h(p: Piece) = if (p is Piece.Txt) p.text.length * 10 else 50
    private fun split(p: Piece, room: Int): Pair<Piece, Piece>? {
        if (p !is Piece.Txt || p.kind != TextKind.Body) return null
        val n = room / 10
        if (n < 1 || n >= p.text.length) return null
        return p.copy(text = p.text.take(n)) to p.copy(text = p.text.drop(n))
    }
    private fun pages(vararg points: List<Piece>) = paginate(points.toList(), 100, 2, ::h, ::split)
    private fun used(page: ReaderPage) = page.pieces.sumOf(::h) + (page.pieces.size - 1).coerceAtLeast(0) * 2

    @Test fun pointsFollowOneAnotherOnThePage() {
        val p = pages(listOf(t(3)), listOf(t(4)))
        assertEquals(1, p.size)
        assertEquals(listOf(0, 1), p.single().starts)
    }

    @Test fun aPointGoesOnToTheNextPageAndTheNextOneStartsUnderIt() {
        val p = pages(listOf(t(1, TextKind.Rule), t(12)), listOf(t(1, TextKind.Rule), t(2)))
        assertEquals(2, p.size)
        assertEquals(listOf(0), p[0].starts)
        assertEquals(listOf(1), p[1].starts)
        // Opened by the point that starts here, not by the end of the one before.
        assertEquals(1, p[1].point)
        assertTrue(p.all { used(it) <= 100 })
    }

    @Test fun longTextIsCutBetweenLinesAndNeverOverflows() {
        val p = pages(listOf(t(1, TextKind.Rule), t(35)))
        assertEquals(4, p.size)
        assertTrue(p.all { it.point == 0 && used(it) <= 100 })
        assertEquals(35, p.flatMap { it.pieces }.filter { (it as Piece.Txt).kind == TextKind.Body }.sumOf { (it as Piece.Txt).text.length })
    }

    @Test fun pictureMovesWholeToTheNextPage() {
        val p = pages(listOf(t(7), pic))
        assertEquals(2, p.size)
        assertEquals(listOf<Piece>(pic), p[1].pieces)
    }

    @Test fun ruleLineIsNotLeftAloneAtThePageBottom() {
        // 8 lines + «§» line fill the page; the picture after it cannot be cut, so «§» moves with the picture.
        val p = pages(listOf(t(8), t(1, TextKind.Rule), pic))
        assertEquals(2, p.size)
        assertEquals(TextKind.Rule, (p[1].pieces.first() as Piece.Txt).kind)
    }

    // The end of a section is 50 px tall here, as a picture.
    private val end = Piece.End("1", "Розділ", 79, "2" to "Обов’язки")
    private fun ended(vararg points: List<Piece>) = paginate(points.toList(), 100, 2, ::h, ::split, end).also { p ->
        assertEquals(end, p.last().pieces.last())
        assertEquals(1, p.sumOf { page -> page.pieces.count { it is Piece.End } })
        assertTrue("Кінець розділу сам на сторінці", p.last().pieces.size > 1)
        assertTrue(p.all { used(it) <= 100 })
    }

    @Test fun theEndStandsUnderTheLastText() {
        assertEquals(1, ended(listOf(t(1, TextKind.Rule), t(3))).size)
    }

    @Test fun theLastPointMovesToTheEndThatDoesNotFit() {
        val p = ended(listOf(t(1, TextKind.Rule), t(4)), listOf(t(1, TextKind.Rule), t(2)))
        assertEquals(2, p.size)
        assertEquals(listOf(0), p[0].starts)
        assertEquals(listOf(1), p[1].starts)
    }

    @Test fun aLongLastTextIsCutForTheEnd() {
        val p = ended(listOf(t(1, TextKind.Rule), t(8)))
        assertEquals(2, p.size)
        // The «§» line keeps some of its text, and no line is lost.
        assertEquals(2, p[0].pieces.size)
        assertEquals(8, p.flatMap { it.pieces }.filterIsInstance<Piece.Txt>().filter { it.kind == TextKind.Body }.sumOf { it.text.length })
    }
}
