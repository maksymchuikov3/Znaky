package com.znaky.feature.learn

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.znaky.core.designsystem.component.SCENE_RATIO
import kotlin.math.roundToInt

/** Kinds of text in the reader, each with its own style ([ReaderStyles]). */
internal enum class TextKind { Title, Heading, Rule, Body, Note, Table }

/** Coloured panels of the guide. */
internal enum class PanelKind { Warn, Tip, Law }

/** One piece of a reader page: a run of text, a picture, the signs of a point (33) or a marking (34). */
internal sealed interface Piece {
    data class Txt(val text: String, val kind: TextKind) : Piece
    data class Pic(val ill: PointIllustration) : Piece
    data class Signs(val point: PdrPoint) : Piece
    data class Marking(val point: PdrPoint) : Piece
    /** A picture of the official document itself (ПСВВШУ appendices), [w]×[h] px. */
    data class Doc(val src: String, val w: Int, val h: Int, val description: String) : Piece
    /** The guide: an item with the number of the picture; the rest of an item cut between pages has neither number nor [head]. */
    data class Step(val mark: String, val head: String, val text: String) : Piece {
        val words: AnnotatedString get() = AnnotatedString.Builder().apply {
            if (head.isNotEmpty()) { pushStyle(SpanStyle(fontWeight = FontWeight.Bold)); append("$head. "); pop() }
            append(text)
        }.toAnnotatedString()
    }
    /** The guide: a warning, practical advice, or a quote of the rules with its point as [label]. */
    data class Panel(val kind: PanelKind, val label: String, val text: String) : Piece
    /** The guide: a live 3D scene, with the same caption as the other pictures. */
    data class Live(val scene: String, val caption: String, val description: String) : Piece
    data class Grid(val rows: List<List<String>>) : Piece
    /**
     * The end of a section, right under its last text or picture: the section test ([questions]; 0 = none) and the
     * [next] section (number and title; null after the last one).
     */
    data class End(val number: String, val unit: String, val questions: Int, val next: Pair<String, String>?) : Piece {
        val done: String get() = "${if (unit == "Глава") "Главу" else unit} $number прочитано"
        val nextLabel: String get() = "Далі · ${unit.lowercase()} ${next?.first.orEmpty()}"
    }
}

/** What the narrator reads in a piece: the running text, without captions and tables. */
internal val Piece.spoken: String?
    get() = when (this) {
        is Piece.Txt -> text
        is Piece.Step -> if (head.isEmpty()) text else "$head. $text"
        is Piece.Panel -> if (label.isEmpty()) text else "$label. $text"
        else -> null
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
        TextKind.Rule -> TextStyle(fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 17.sp, letterSpacing = 0.5.sp, textAlign = TextAlign.Center)
        TextKind.Body, TextKind.Note -> TextStyle(fontFamily = family, fontSize = (18 * size).sp, lineHeight = (30 * size).sp)
        TextKind.Table -> TextStyle(fontFamily = family, fontSize = (15 * size).sp, lineHeight = (22 * size).sp)
    }
    val caption = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    val panel = TextStyle(fontFamily = family, fontSize = (16.5f * size).sp, lineHeight = (25 * size).sp)
    // The end of a section is a control, not the text of a book: it keeps its size when the text grows.
    val endTitle = TextStyle(fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold)
    val endNote = TextStyle(fontSize = 13.sp, lineHeight = 18.sp)
    val endButton = TextStyle(fontSize = 17.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold)
    val badge = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Bold)
    // Four columns still have to fit: the table grows less than the text.
    private val cellSize = size.coerceAtMost(1.15f)
    val cell = TextStyle(fontFamily = family, fontSize = (15 * cellSize).sp, lineHeight = (20 * cellSize).sp)
    val cellHead = TextStyle(fontSize = (12 * cellSize).sp, lineHeight = (16 * cellSize).sp, fontWeight = FontWeight.SemiBold)
}

private fun blockPieces(blocks: List<PdrBlock>): List<Piece> = buildList {
    blocks.forEach { b ->
        when (b.t) {
            "li" -> add(Piece.Txt("${b.mark.orEmpty()} ${b.text}", TextKind.Body))
            "table" -> b.rows.forEach { r -> add(Piece.Txt(r.joinToString("  ·  "), TextKind.Table)) }
            "note" -> add(Piece.Txt(b.text, TextKind.Note))
            "img" -> b.src?.let { add(Piece.Doc(it, b.w, b.h, b.text)) }
            "step" -> add(Piece.Step(b.mark.orEmpty(), b.head, b.text))
            "warn" -> add(Piece.Panel(PanelKind.Warn, label = "", text = b.text))
            "tip" -> add(Piece.Panel(PanelKind.Tip, label = b.mark.orEmpty(), text = b.text))
            "law" -> add(Piece.Panel(PanelKind.Law, label = b.mark.orEmpty(), text = b.text))
            "live" -> b.src?.let { add(Piece.Live(it, b.mark.orEmpty(), b.text)) }
            "grid" -> add(Piece.Grid(b.rows))
            else -> add(Piece.Txt(b.text, TextKind.Body))
        }
    }
}

/** A theme of the guide: its number and name on one line, then the blocks as they are written. */
private fun guidePieces(p: PdrPoint): List<Piece> = listOf(Piece.Txt("${p.n} ${p.heading.orEmpty()}", TextKind.Rule)) + blockPieces(p.blocks)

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

    private fun measure(text: AnnotatedString, style: TextStyle, room: Int) =
        measurer.measure(text, style, constraints = Constraints(maxWidth = room.coerceAtLeast(1)))

    /** The number of a point stands between two lines, each [RULE_GAP] away from it. */
    private fun layout(text: String, kind: TextKind) =
        measure(AnnotatedString(text), styles.of(kind), if (kind == TextKind.Rule) width - 2 * with(density) { RULE_GAP.roundToPx() } else width)

    private val badge = with(density) { BADGE.roundToPx() }
    private val stepWidth = width - badge - with(density) { BADGE_GAP.roundToPx() }
    private val panelPad = with(density) { PANEL_PAD.roundToPx() }
    private val labelGap = with(density) { LABEL_GAP.roundToPx() }
    private val cellPad = with(density) { CELL_PAD.roundToPx() }
    private val cellGap = with(density) { CELL_GAP.roundToPx() }

    /** What a panel needs besides its text: the padding and the line with the point of the rules. */
    private fun panelFrame(p: Piece.Panel) =
        2 * panelPad + if (p.label.isEmpty()) 0 else measure(AnnotatedString(p.label), styles.caption, width - 2 * panelPad).size.height + labelGap

    fun livePictureHeight(caption: String): Int =
        minOf((width / SCENE_RATIO).roundToInt(), pageHeight - picTop - capGap - captionOf(caption)).coerceAtLeast(1)

    private fun cellStyle(row: Int) = if (row == 0) styles.cellHead else styles.cell

    /**
     * Column widths of a table, as in a browser: a column gets the width of its longest cell; when they do not fit,
     * of its longest word and a share of what is left.
     */
    fun columns(p: Piece.Grid): List<Int> {
        val n = p.rows.maxOf { it.size }
        val room = width - cellGap * (n - 1)
        fun widest(col: Int, texts: (String) -> List<String>) = p.rows.withIndex().maxOf { (r, row) ->
            texts(row.getOrElse(col) { "" }).maxOf { measurer.measure(AnnotatedString(it), cellStyle(r), softWrap = false).size.width }
        } + 1
        val full = List(n) { c -> widest(c) { listOf(it) } }
        if (full.sum() <= room) return full.map { it + (room - full.sum()) / n }
        val word = List(n) { c -> widest(c) { it.split(' ') } }
        val left = room - word.sum()
        if (left <= 0) return word.map { (it.toLong() * room / word.sum()).toInt().coerceAtLeast(1) }
        val extra = List(n) { full[it] - word[it] }
        return word.mapIndexed { i, w -> w + (left.toLong() * extra[i] / extra.sum().coerceAtLeast(1)).toInt() }
    }

    private fun gridHeight(p: Piece.Grid): Int {
        val cols = columns(p)
        return p.rows.withIndex().sumOf { (r, row) ->
            row.withIndex().maxOf { (c, text) -> measure(AnnotatedString(text), cellStyle(r), cols[c]).size.height } + 2 * cellPad
        }
    }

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
        is Piece.Step -> maxOf(badge, measure(p.words, styles.of(TextKind.Body), stepWidth).size.height)
        is Piece.Panel -> panelFrame(p) + measure(AnnotatedString(p.text), styles.panel, width - 2 * panelPad).size.height
        is Piece.Live -> picTop + livePictureHeight(p.caption) + capGap + captionOf(p.caption)
        is Piece.Grid -> gridHeight(p)
        is Piece.End -> endHeight(p)
    }

    /** The rows of [SectionEnd], [GAP] apart, each as tall as it is drawn there. */
    private fun endHeight(p: Piece.End): Int = with(density) {
        fun line(text: String, style: TextStyle, room: Int = width) = measure(AnnotatedString(text), style, room).size.height
        val rows = buildList {
            add(line(p.done, styles.caption, width - 2 * RULE_GAP.roundToPx()))
            if (p.questions > 0) {
                val sizes = testSizes(p.questions)
                if (sizes.size > 1) {
                    val room = width - (END_SIZE * sizes.size + END_SIZES_PAD * 2 + END_GAP).roundToPx()
                    add(maxOf(END_ROW.roundToPx(), line(END_COUNT, styles.endTitle, room) + line(END_COUNT_NOTE, styles.endNote, room)))
                }
                add(maxOf(END_BUTTON.roundToPx(), line(END_TEST, styles.endButton) + 2 * END_GAP.roundToPx()))
            }
            p.next?.let { (_, title) ->
                val room = width - (END_ARROW + END_GAP).roundToPx()
                add(maxOf(END_ROW.roundToPx(), line(p.nextLabel, styles.endNote, room) + line(title, styles.endTitle, room)))
            }
        }
        rows.sum() + (rows.size - 1) * gap
    }

    /** A document picture at full width, or narrower when that would be taller than a page. */
    fun docHeight(p: Piece.Doc): Int {
        val full = if (p.w > 0 && p.h > 0) (width * p.h.toFloat() / p.w).roundToInt() else (width / PICTURE_RATIO).roundToInt()
        return minOf(full + with(density) { 12.dp.roundToPx() }, pageHeight - picTop).coerceAtLeast(1)
    }

    /**
     * Splits a long text between whole lines so that the first part fits in [room] px; null if not even one line fits.
     * A line that becomes the last one may be a few px taller than it was inside the text: then one line less.
     */
    fun split(p: Piece, room: Int): Pair<Piece, Piece>? {
        var limit = room
        while (true) {
            val parts = splitOnce(p, limit) ?: return null
            val over = height(parts.first) - room
            if (over <= 0) return parts
            limit -= over
        }
    }

    private fun splitOnce(p: Piece, room: Int): Pair<Piece, Piece>? {
        when (p) {
            is Piece.Step -> {
                val parts = cut(p.words.text, measure(p.words, styles.of(TextKind.Body), stepWidth), room) ?: return null
                // The bold words stay with at least a little of the text after them.
                val lead = p.words.length - p.text.length
                if (parts.first.length <= lead) return null
                return p.copy(text = parts.first.substring(lead)) to Piece.Step("", "", parts.second)
            }
            is Piece.Panel -> {
                val parts = cut(p.text, measure(AnnotatedString(p.text), styles.panel, width - 2 * panelPad), room - panelFrame(p)) ?: return null
                return p.copy(text = parts.first) to p.copy(label = "", text = parts.second)
            }
            is Piece.Txt -> {
                if (p.kind == TextKind.Title || p.kind == TextKind.Heading || p.kind == TextKind.Rule) return null
                val parts = cut(p.text, layout(p.text, p.kind), room) ?: return null
                return p.copy(text = parts.first) to p.copy(text = parts.second)
            }
            else -> return null
        }
    }

    private fun cut(text: String, l: TextLayoutResult, room: Int): Pair<String, String>? {
        var last = -1
        for (i in 0 until l.lineCount) if (l.getLineBottom(i) <= room) last = i else break
        if (last < 0 || last >= l.lineCount - 1) return null
        val end = l.getLineEnd(last)
        val head = text.substring(0, end).trimEnd()
        val tail = text.substring(end).trimStart()
        if (head.isEmpty() || tail.isEmpty()) return null
        return head to tail
    }

    companion object {
        val GAP = 14.dp
        val RULE_GAP = 12.dp
        val BADGE = 28.dp
        val BADGE_GAP = 12.dp
        val PANEL_PAD = 14.dp
        val LABEL_GAP = 4.dp
        val CELL_PAD = 8.dp
        val CELL_GAP = 10.dp
        val END_GAP = 12.dp
        val END_ROW = 48.dp
        val END_BUTTON = 56.dp
        val END_ARROW = 22.dp
        /** One choice of how many questions to take, and the frame around the choices. */
        val END_SIZE = 48.dp
        val END_SIZES_PAD = 3.dp
    }
}

/**
 * Lays the points out on pages that never scroll, one after another like in a printed book: a point starts right
 * under the one before it, and whatever does not fit goes on the next page (a long text is cut between lines, a
 * picture moves whole). [end] stands under the last piece; when there is no room for it, the last of the text moves
 * to a new page with it, so that it is never alone on a page. Pure: sizes come from [height] / [split].
 */
internal fun paginate(
    points: List<List<Piece>>,
    pageHeight: Int,
    gap: Int,
    height: (Piece) -> Int,
    split: (Piece, Int) -> Pair<Piece, Piece>?,
    end: Piece? = null,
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
        while (cur.size > 1 && cur.last().piece.isHead()) carry.add(0, cur.removeAt(cur.lastIndex))
        addPage(cur)
        carry.asReversed().forEach { queue.addFirst(it) }
        cur = mutableListOf(); used = 0
    }
    if (end == null || cur.isEmpty()) {
        if (cur.isNotEmpty()) addPage(cur)
        return pages
    }
    val last = Item(cur.last().point, end, false)
    val endHeight = height(end)
    /** Room for the text above [end] on a page. */
    val room = pageHeight - endHeight - gap
    fun List<Item>.tall() = sumOf { height(it.piece) } + (size - 1).coerceAtLeast(0) * gap
    if (used <= room) {
        addPage(cur + last)
        return pages
    }
    // The whole last point goes along if it fits, else as much of it as does, but not away from its «§» line.
    val from = cur.indexOfLast { it.first }.coerceAtLeast(1)
    val cut = (from..cur.lastIndex).firstOrNull { !cur[it - 1].piece.isHead() && cur.drop(it).tall() <= room }
    if (cut != null) {
        addPage(cur.take(cut))
        addPage(cur.drop(cut) + last)
        return pages
    }
    // One long text: its last lines go along, as many as fit.
    val tail = cur.last()
    val whole = height(tail.piece)
    val parts = generateSequence((whole - room).coerceAtLeast(1)) { it + gap.coerceAtLeast(1) }.takeWhile { it < whole }
        .mapNotNull { split(tail.piece, it) }.firstOrNull { height(it.second) <= room }
    if (parts != null) {
        addPage(cur.dropLast(1) + Item(tail.point, parts.first, tail.first))
        addPage(listOf(Item(tail.point, parts.second, false), last))
    } else {
        addPage(cur)
        addPage(listOf(last))
    }
    return pages
}

/** A title, a heading or a «§» line: stays with what follows it. */
private fun Piece.isHead() = this is Piece.Txt && (kind == TextKind.Title || kind == TextKind.Heading || kind == TextKind.Rule)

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
internal fun buildReaderPages(context: android.content.Context, bookKey: String, s: PdrSection, points: List<PdrPoint>, metrics: PageMetrics, end: Piece.End? = null): List<ReaderPage> = paginate(
    points.mapIndexed { i, p ->
        buildList {
            if (i == 0) {
                add(Piece.Txt(s.title, TextKind.Title))
                addAll(blockPieces(s.intro))
            }
            s.points.take(s.points.indexOfFirst { it === p }.coerceAtLeast(0)).takeLastWhile { !it.isRead() }
                .filter { !it.excluded && it.heading != null }.forEach { addAll(pointPieces(it, emptyList(), null)) }
            if (bookKey == PdrText.GUIDE) addAll(guidePieces(p))
            else addAll(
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
    metrics.pageHeight, metrics.gap, metrics::height, metrics::split, end,
)

internal const val PICTURE_RATIO = 1140f / 660f
