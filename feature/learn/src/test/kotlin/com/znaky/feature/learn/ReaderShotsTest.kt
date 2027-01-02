package com.znaky.feature.learn

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.activity.ComponentActivity
import android.graphics.Canvas
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * The reader never scrolls: every page of every section fits the screen. Also saves pictures of a few pages
 * (light and dark) to build/reader-shots for the pull request.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w393dp-h851dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ReaderShotsTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private val books = listOf(PdrText.PDR, PdrText.GUIDE).associateWith { runBlocking { PdrText.load(ApplicationProvider.getApplicationContext(), it) } }
    private var bookKey by mutableStateOf(PdrText.PDR)
    private val book get() = books.getValue(bookKey)
    private var textSize by mutableStateOf(1f)

    private var pages by mutableStateOf<List<ReaderPage>>(emptyList())
    private var metrics: PageMetrics? = null
    private var section by mutableStateOf(1)
    private var pageNo by mutableStateOf(0)
    private var colors by mutableStateOf(Paper)

    private fun points(s: PdrSection) = s.readerPoints()

    /** As in the reader: only the ПДР have section tests. */
    private fun endOf(s: PdrSection) = Piece.End(
        number = book.sectionNumber(s.n),
        unit = book.unit,
        questions = if (bookKey == PdrText.PDR) 79 else 0,
        next = book.sections.getOrNull(book.sections.indexOf(s) + 1)?.let { book.sectionNumber(it.n) to it.title },
    )

    /**
     * [draw] false: the pages are only split and measured. A drawn picture comes from an IO thread, which under the test
     * dispatcher recomposes the screen itself, in the middle of the main thread's layout of the next section.
     */
    private fun setReader(draw: Boolean = true) = rule.setContent {
        val s = book.sections.first { it.n == section }
        BoxWithConstraints(Modifier.fillMaxSize().background(colors.bg).testTag("shot")) {
            val density = LocalDensity.current
            val measurer = rememberTextMeasurer()
            val context = LocalContext.current
            // Same room as the reader: 56 dp under the top bar, 96 dp above the bottom, 28 dp side margins.
            val w = (constraints.maxWidth - with(density) { 56.dp.roundToPx() }).coerceAtLeast(1)
            val h = (constraints.maxHeight - with(density) { (56 + 96 + 4).dp.roundToPx() }).coerceAtLeast(1)
            val m = remember(w, h, textSize) { PageMetrics(w, h, density, measurer, ReaderStyles(textSize, FontFamily.Serif)) }
            metrics = m
            pages = remember(s, m) { buildReaderPages(context, bookKey, s, points(s), m, endOf(s)) }
            Column(Modifier.fillMaxSize().padding(horizontal = 28.dp).padding(top = 56.dp), verticalArrangement = Arrangement.spacedBy(PageMetrics.GAP)) {
                if (draw) pages.getOrNull(pageNo)?.pieces?.forEach { ReaderPiece(it, m, colors) }
            }
            Row(Modifier.fillMaxWidth().height(44.dp).background(colors.panel).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("‹   ${book.unit} ${book.sectionNumber(s.n)} · ${s.title}", style = TextStyle(fontSize = 13.sp), color = colors.muted, maxLines = 1)
            }
            Row(Modifier.align(Alignment.BottomCenter).fillMaxWidth().background(colors.bg).padding(horizontal = 28.dp, vertical = 18.dp)) {
                Text("100%  11:43   стор. ${pageNo + 1} з ${pages.size}", Modifier.weight(1f), style = TextStyle(fontSize = 11.5.sp), color = colors.muted)
                Text("МЕНЮ ^", style = TextStyle(fontSize = 12.sp), color = colors.muted)
            }
        }
    }

    @Test
    fun everyPageFitsTheScreen() {
        setReader(draw = false)
        for (s in book.sections) {
            section = s.n
            rule.waitForIdle()
            // The text measurer keeps a cache and belongs to the main thread, which may still be drawing the page.
            rule.runOnIdle {
                val m = metrics!!
                assertTrue("Розділ ${s.n}: немає сторінок", pages.isNotEmpty())
                assertTrue("Розділ ${s.n}: кінець розділу сам на сторінці", pages.last().pieces.let { it.last() is Piece.End && it.size > 1 })
                pages.forEachIndexed { i, p ->
                    val used = p.pieces.sumOf { m.height(it) } + (p.pieces.size - 1).coerceAtLeast(0) * m.gap
                    assertTrue("Розділ ${s.n}, стор. ${i + 1}: $used > ${m.pageHeight}", used <= m.pageHeight)
                }
            }
        }
    }

    /** The guide has pieces of its own (numbered items, quotes, tables, scenes): they fit in the largest text too. */
    @Test
    fun everyPageOfTheGuideFitsTheScreen() {
        bookKey = PdrText.GUIDE
        setReader(draw = false)
        for (size in listOf(1f, 1.6f)) for (s in book.sections) {
            textSize = size
            section = s.n
            rule.waitForIdle()
            rule.runOnIdle {
                val m = metrics!!
                pages.forEachIndexed { i, p ->
                    val used = p.pieces.sumOf { m.height(it) } + (p.pieces.size - 1).coerceAtLeast(0) * m.gap
                    assertTrue("Глава ${s.n}, розмір $size, стор. ${i + 1}: $used > ${m.pageHeight}", used <= m.pageHeight)
                    p.pieces.filterIsInstance<Piece.Grid>().forEach { g ->
                        val total = m.columns(g).sum() + with(Density(rule.activity)) { PageMetrics.CELL_GAP.roundToPx() } * (g.rows[0].size - 1)
                        assertTrue("Глава ${s.n}: таблиця $total > ${m.width}", total <= m.width)
                    }
                }
            }
        }
    }

    /** Sections open in the reader: nothing of a section may be missing from its pages. */
    @Test
    fun theWholeTextIsOnThePages() {
        fun String.bare() = filterNot { it.isWhitespace() }
        setReader(draw = false)
        rule.waitForIdle()
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        for (key in listOf(PdrText.PDR, PdrText.BOAT, PdrText.PSVV, PdrText.GUIDE)) {
            val rules = runBlocking { PdrText.load(context, key) }
            for (s in rules.sections) rule.runOnIdle {
                val shown = buildReaderPages(context, key, s, s.readerPoints(), metrics!!)
                    .flatMap { it.pieces }.joinToString("") { if (it is Piece.Live) it.caption + it.description else it.spoken.orEmpty() }.bare()
                val inForce = s.points.filter { !it.excluded }
                val texts = listOf(s.title) + inForce.mapNotNull { it.heading } +
                    (s.intro + s.footnote + inForce.flatMap { it.headingIntro + it.blocks }).filter { it.t !in setOf("img", "table", "grid") }.map { it.text }
                texts.forEach { assertTrue("$key, розділ ${s.n}: немає «${it.take(60)}»", it.bare() in shown) }
            }
        }
    }

    @Test
    fun theLastPageHasTheTestAndTheNextSection() {
        var opened = false
        var count: Int? = -1
        rule.setContent {
            com.znaky.core.designsystem.theme.ZnakyTheme {
                SectionEnd(Piece.End("2", "Розділ", 60, "3" to "Рух транспортних засобів"), ReaderStyles(1f, FontFamily.Serif), Paper, onTest = { count = it }, onNext = { opened = true })
            }
        }
        rule.onNodeWithText("Розділ 2 прочитано").assertExists()
        rule.onNodeWithText("Закріпити тему").performClick()
        assertEquals(5, count)
        rule.onNodeWithText("60").performClick()
        rule.onNodeWithText("Закріпити тему").performClick()
        assertEquals(null, count)
        rule.onNodeWithText("Рух транспортних засобів").performClick()
        assertTrue(opened)
    }

    /** The end of a section is drawn exactly as tall as it was measured, or it would run under the bottom bar. */
    @Test
    fun theEndIsAsTallAsMeasured() {
        var measured = 0
        val end = Piece.End("1", "Розділ", 79, "2" to "Обов’язки і права водіїв механічних транспортних засобів")
        rule.setContent {
            BoxWithConstraints(Modifier.fillMaxSize().padding(horizontal = 28.dp)) {
                val m = PageMetrics(constraints.maxWidth, constraints.maxHeight, LocalDensity.current, rememberTextMeasurer(), ReaderStyles(1f, FontFamily.Serif))
                measured = m.height(end)
                SectionEnd(end, m.styles, Paper, onTest = {}, onNext = {}, modifier = Modifier.testTag("end"))
            }
        }
        val drawn = rule.onNodeWithTag("end").fetchSemanticsNode().size.height
        assertTrue("$drawn, виміряно $measured", kotlin.math.abs(drawn - measured) <= 4)
    }

    @Test
    fun saveShots() {
        val out = File("build/reader-shots").apply { mkdirs() }
        setReader()
        // §1.1 without a picture, the long §1.10 over several pages, a picture page, tables 22.5 and 31.4.
        val wanted = listOf(1 to "1.1", 1 to "1.10", 5 to "5.5", 8 to "8.7.3", 22 to "22.5", 31 to "31.4").map { PdrText.PDR to it } +
            listOf(1 to "1.1", 4 to "4.1", 7 to "7.5").map { PdrText.GUIDE to it }
        for ((night, name) in listOf(false to "light", true to "dark")) {
            colors = if (night) Night else Paper
            for ((key, place) in wanted) {
                val (sec, label) = place
                bookKey = key
                section = sec
                pageNo = 0
                rule.waitForIdle()
                val idx = points(book.sections.first { it.n == sec }).indexOfFirst { it.label == label }
                val list = pages.indices.filter { idx in pages[it].starts || pages[it].point == idx }
                // The last page of a section too: it carries the section test.
                (list.take(3) + pages.lastIndex.takeIf { it in list }).filterNotNull().distinct().forEach { pg ->
                    pageNo = pg
                    // Pictures are decoded off the main thread: give them a moment.
                    repeat(4) { Thread.sleep(150); rule.waitForIdle() }
                    // captureToImage() hangs under Robolectric: draw the window into a bitmap instead.
                    val view = rule.activity.window.decorView
                    val bmp = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
                    rule.runOnUiThread { view.draw(Canvas(bmp)) }
                    File(out, "$name-$key-$label-${pg + 1}.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
                }
            }
        }
    }
}
