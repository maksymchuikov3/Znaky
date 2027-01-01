package com.znaky.feature.learn

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

/** Kinds of text in the reader, each with its own style ([ReaderStyles]). */
internal enum class TextKind { Title, Heading, Rule, Body, Note, Table }

/** One piece of a reader page: a run of text, a picture, the signs of a point (33) or a marking (34). */
internal sealed interface Piece {
    data class Txt(val text: String, val kind: TextKind) : Piece
    data class Pic(val ill: PointIllustration) : Piece
    data class Signs(val point: PdrPoint) : Piece
    data class Marking(val point: PdrPoint) : Piece
    /** A picture of the official document itself (ПСВВШУ appendices), [w]×[h] px. */
    data class Doc(val src: String, val w: Int, val h: Int, val description: String) : Piece
}

/**
 * One screen of the reader: what fits on it and the points that start there ([starts]). [point] is the first of them,
 * or the point that goes on from the page before when none starts here.
 */
internal data class ReaderPage(val point: Int, val pieces: List<Piece>, val starts: List<Int>)

/** Text styles of the reader (no colours): the same styles measure the text and draw it. */
internal class ReaderStyles(private val size: Float, private val family: FontFamily) {
    fun of(kind: TextKind): TextStyle = when (kind) {
        TextKind.Title -> TextStyle(fontFamily = family, fontWeight = FontWeight.Bold, fontSize = (26 * size).sp, lineHeight = (32 * size).sp)
        TextKind.Heading -> TextStyle(fontFamily = family, fontWeight = FontWeight.SemiBold, fontSize = (20 * size).sp)
        TextKind.Rule -> TextStyle(fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 17.sp, letterSpacing = 0.5.sp)
        TextKind.Body, TextKind.Note -> TextStyle(fontFamily = family, fontSize = (18 * size).sp, lineHeight = (30 * size).sp)
        TextKind.Table -> TextStyle(fontFamily = family, fontSize = (15 * size).sp, lineHeight = (22 * size).sp)
    }
    val caption = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
}

private fun blockPieces(blocks: List<PdrBlock>): List<Piece> = buildList {
    blocks.forEach { b ->
        when (b.t) {
            "li" -> add(Piece.Txt("${b.mark.orEmpty()} ${b.text}", TextKind.Body))
            "table" -> b.rows.forEach { r -> add(Piece.Txt(r.joinToString("  ·  "), TextKind.Table)) }
            "note" -> add(Piece.Txt(b.text, TextKind.Note))
            "img" -> b.src?.let { add(Piece.Doc(it, b.w, b.h, b.text)) }
            else -> add(Piece.Txt(b.text, TextKind.Body))
        }
    }
}

/** The pieces of one point, in reading order (the rules text word for word, each picture after the block it shows). */
internal fun pointPieces(p: PdrPoint, pictures: List<PointIllustration>, signSection: Int?): List<Piece> = buildList {
    p.heading?.let { add(Piece.Txt(it, TextKind.Heading)) }
    addAll(blockPieces(p.headingIntro))
    // «§ 3.8.1»; figures and signs of the ПСВВШУ appendices keep their printed label («Рис. 5», «А.1»).
    if (!p.note) add(Piece.Txt(if (p.label.firstOrNull()?.isDigit() == true) "§ ${p.label}" else p.label, TextKind.Rule))
    textWithPictures(p.blocks, pictures).forEach { (text, ills) ->
        addAll(blockPieces(text))
        ills.forEach { add(Piece.Pic(it)) }
    }
    when (signSection) {
        33 -> if (!p.note && !p.excluded && p.linkedSigns().isNotEmpty()) add(Piece.Signs(p))
        34 -> if (p.markingCodes().isNotEmpty()) add(Piece.Marking(p))
    }
}

/**
 * Sizes of the reader screen and of each piece on it. [width] and [pageHeight] are the room for text in px
 * (the screen without the side margins, the top bar and the bottom bar).
 */
internal class PageMetrics(
    val width: Int,
    val pageHeight: Int,
    private val density: Density,
    private val measurer: TextMeasurer,
    val styles: ReaderStyles,
) {
    val gap = with(density) { GAP.roundToPx() }
    private val picTop = with(density) { 6.dp.roundToPx() }
    private val capGap = with(density) { 6.dp.roundToPx() }

    /** Height of a caption that may wrap («Мал. 1.1 · Знак 1.1 «…»»). */
    private fun captionOf(text: String) =
        measurer.measure(AnnotatedString(text), styles.caption, constraints = Constraints(maxWidth = width.coerceAtLeast(1))).size.height

    private fun layout(text: String, kind: TextKind) =
        measurer.measure(AnnotatedString(text), styles.of(kind), constraints = Constraints(maxWidth = width.coerceAtLeast(1)))

    /** Picture height: full width, but never taller than one page (then it is drawn narrower). */
    fun pictureHeight(caption: String): Int =
        minOf((width / PICTURE_RATIO).roundToInt(), pageHeight - picTop - capGap - captionOf(caption)).coerceAtLeast(1)

    fun signSize(point: PdrPoint): Int = if (point.linkedSigns().size > 4) 64 else 88

    fun height(p: Piece): Int = when (p) {
        is Piece.Txt -> layout(p.text, p.kind).size.height
        is Piece.Pic -> picTop + pictureHeight(p.ill.caption) + capGap + captionOf(p.ill.caption)
        is Piece.Signs -> with(density) {
            val n = p.point.linkedSigns().size
            val s = signSize(p.point).dp.roundToPx()
            val g = 12.dp.roundToPx()
            val perRow = ((width + g) / (s + g)).coerceAtLeast(1)
            val rows = (n + perRow - 1) / perRow
            picTop + rows * s + (rows - 1) * g + capGap + captionOf(signMarkingCaption(33, p.point))
        }
        is Piece.Marking -> {
            val n = p.point.markingCodes().size
            val pictures = if (n <= 1) {
                (width * 96f / 160f).roundToInt()
            } else {
                // Two columns, each picture with its number under it (see MarkingGrid).
                val g = with(density) { MARKING_GAP.roundToPx() }
                val cell = (((width - g) / 2) * 96f / 160f).roundToInt() + with(density) { 2.dp.roundToPx() } + captionOf("2.1.1")
                val rows = (n + 1) / 2
                rows * cell + (rows - 1) * g
            }
            picTop + pictures + capGap + captionOf(signMarkingCaption(34, p.point))
        }
        is Piece.Doc -> picTop + docHeight(p)
    }

    /** A document picture at full width, or narrower when that would be taller than a page. */
    fun docHeight(p: Piece.Doc): Int {
        val full = if (p.w > 0 && p.h > 0) (width * p.h.toFloat() / p.w).roundToInt() else (width / PICTURE_RATIO).roundToInt()
        return minOf(full + with(density) { 12.dp.roundToPx() }, pageHeight - picTop).coerceAtLeast(1)
    }

    /** Splits a long text between whole lines so that the first part fits in [room] px; null if not even one line fits. */
    fun split(p: Piece, room: Int): Pair<Piece, Piece>? {
        if (p !is Piece.Txt || p.kind == TextKind.Title || p.kind == TextKind.Heading || p.kind == TextKind.Rule) return null
        val l = layout(p.text, p.kind)
        var last = -1
        for (i in 0 until l.lineCount) if (l.getLineBottom(i) <= room) last = i else break
        if (last < 0 || last >= l.lineCount - 1) return null
        val end = l.getLineEnd(last)
        val head = p.text.substring(0, end).trimEnd()
        val tail = p.text.substring(end).trimStart()
        if (head.isEmpty() || tail.isEmpty()) return null
        return p.copy(text = head) to p.copy(text = tail)
    }

    companion object {
        val GAP = 14.dp
    }
}

/**
 * Lays the points out on pages that never scroll, one after another like in a printed book: a point starts right
 * under the one before it, and whatever does not fit goes on the next page (a long text is cut between lines, a
 * picture moves whole). Pure: sizes come from [height] / [split].
 */
internal fun paginate(
    points: List<List<Piece>>,
    pageHeight: Int,
    gap: Int,
    height: (Piece) -> Int,
    split: (Piece, Int) -> Pair<Piece, Piece>?,
): List<ReaderPage> {
    /** [first]: the point starts with this piece. */
    class Item(val point: Int, val piece: Piece, val first: Boolean)

    val pages = mutableListOf<ReaderPage>()
    fun addPage(items: List<Item>) {
        val starts = items.filter { it.first }.map { it.point }
        pages += ReaderPage(starts.firstOrNull() ?: items.first().point, items.map { it.piece }, starts)
    }
    var cur = mutableListOf<Item>()
    var used = 0
    val queue = ArrayDeque(points.flatMapIndexed { index, pieces -> pieces.mapIndexed { k, piece -> Item(index, piece, k == 0) } })
    while (queue.isNotEmpty()) {
        val item = queue.removeFirst()
        val h = height(item.piece)
        val lead = if (cur.isEmpty()) 0 else gap
        if (used + lead + h <= pageHeight) {
            cur += item; used += lead + h; continue
        }
        val parts = split(item.piece, pageHeight - used - lead)
        when {
            parts != null -> { cur += Item(item.point, parts.first, item.first); queue.addFirst(Item(item.point, parts.second, false)) }
            cur.isNotEmpty() -> queue.addFirst(item)
            else -> cur += item // taller than a page and cannot be cut: shown alone
        }
        // A title or a «§» line must not be left alone at the bottom of a page.
        val carry = mutableListOf<Item>()
        while (cur.size > 1 && (cur.last().piece as? Piece.Txt)?.kind.let { it == TextKind.Title || it == TextKind.Heading || it == TextKind.Rule }) carry.add(0, cur.removeAt(cur.lastIndex))
        addPage(cur)
        carry.asReversed().forEach { queue.addFirst(it) }
        cur = mutableListOf(); used = 0
    }
    if (cur.isNotEmpty()) addPage(cur)
    return pages
}

/**
 * The points that make up the reader's pages; a saved page is a position in this list. A section
 * with an introduction only (the last one of the boat rules) is one unnumbered point.
 */
internal fun PdrSection.readerPoints(): List<PdrPoint> =
    points.filter { it.isRead() }.ifEmpty { listOf(PdrPoint(n = "", note = true, blocks = emptyList())) }

internal fun PdrPoint.isRead() = !excluded && blocks.isNotEmpty()

/**
 * All pages of one section of a book: what the reader shows, page by page. The whole text is here: the section's
 * introduction and closing note, and the numbered headings that have no text of their own (ПСВВШУ, appendix 5).
 */
internal fun buildReaderPages(context: android.content.Context, bookKey: String, s: PdrSection, points: List<PdrPoint>, metrics: PageMetrics): List<ReaderPage> = paginate(
    points.mapIndexed { i, p ->
        buildList {
            if (i == 0) {
                add(Piece.Txt(s.title, TextKind.Title))
                addAll(blockPieces(s.intro))
            }
            s.points.take(s.points.indexOfFirst { it === p }.coerceAtLeast(0)).takeLastWhile { !it.isRead() }
                .filter { !it.excluded && it.heading != null }.forEach { addAll(pointPieces(it, emptyList(), null)) }
            addAll(
                pointPieces(
                    p,
                    // Sections 33–34 reuse sign and marking numbers (4.1, 5.38.1…), so the point pictures of sections 1–32 must not show there.
                    pictures = if (bookKey == PdrText.PDR && s.n < 33) PointIllustrations.forPoint(context, p.n) else emptyList(),
                    signSection = if (bookKey == PdrText.PDR && s.n >= 33) s.n else null,
                ),
            )
            if (i == points.lastIndex) addAll(blockPieces(s.footnote))
        }
    },
    metrics.pageHeight, metrics.gap, metrics::height, metrics::split,
)

internal const val PICTURE_RATIO = 1140f / 660f
