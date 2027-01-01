package com.znaky.feature.learn

import kotlin.math.roundToInt
import android.content.Context
import android.app.Activity
import android.content.BroadcastReceiver
import android.content.ContextWrapper
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import androidx.compose.foundation.border
import androidx.compose.ui.platform.LocalView
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.text.BasicText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBarsIgnoringVisibility
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBackIos
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.znaky.core.designsystem.R as DsR
import com.znaky.core.designsystem.component.LoadingBox
import com.znaky.core.designsystem.component.MovingPicture
import com.znaky.core.model.SavedPage
import kotlinx.coroutines.launch

/** Reader look, kept on the phone: text size, theme and typeface. */
private class ReaderPrefs(context: Context) {
    private val p = context.getSharedPreferences("reader", Context.MODE_PRIVATE)
    var size by mutableFloatStateOf(p.getFloat("size", 1f))
    /**
     * 0 paper, 1 sepia, 2 night, -1 follow the app theme (the default). Kept under a new key so a choice
     * saved by older builds does not stick: the reader first opens in the app's own light or dark theme.
     */
    var theme by mutableIntStateOf(p.getInt("theme2", -1))
    var serif by mutableStateOf(p.getBoolean("serif", true))
    var marks by mutableStateOf(p.getStringSet("marks", emptySet()).orEmpty().toSet())
    /**
     * «Режим читання»: true = horizontal (swipe left / right, the default, like a book), false = vertical.
     * Kept under a new key «dir» so the old saved «horizontal = false» (written by every save, even without a
     * choice) does not stick: everyone starts in horizontal, and a choice made from now on is kept.
     */
    var horizontal by mutableStateOf(p.getBoolean("dir", true))

    fun save() { p.edit().putFloat("size", size).putInt("theme2", theme).putBoolean("serif", serif).putStringSet("marks", marks).putBoolean("dir", horizontal).apply() }
    fun lastPage(key: String) = p.getInt("page:$key", 0)
    fun rememberPage(key: String, page: Int) { p.edit().putInt("page:$key", page).apply() }
}

internal class ReaderColors(val bg: Color, val text: Color, val muted: Color, val accent: Color, val panel: Color, val mark: Color)

internal val Paper = ReaderColors(Color(0xFFFBF8F1), Color(0xFF26221D), Color(0xFF6F675C), Color(0xFF3A68C6), Color(0xFFEFE9DC), Color(0xFFFDE68A))
internal val Sepia = ReaderColors(Color(0xFFF3E7CF), Color(0xFF3B2F1E), Color(0xFF6E5B3F), Color(0xFF8A5A1F), Color(0xFFE7D7B6), Color(0xFFF2C46B))
internal val Night = ReaderColors(Color(0xFF16140F), Color(0xFFCFC8BA), Color(0xFF9C9486), Color(0xFF8FB0F2), Color(0xFF26231C), Color(0xFF5C4A18))

/**
 * «Читалка»: the rules as running text, page by page, a serif typeface, calm colours. Tap the middle for the
 * menu, the edges turn pages. Text is the rules word for word.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ReaderScreen(
    section: Int,
    bookKey: String,
    onBack: () -> Unit,
    /** Page to open on (from «Збережене»); -1 resumes where the reader stopped. */
    startPage: Int = -1,
    /** Point to open on («9.4»); a sign or marking code not found in [section] is looked up in sections 33–34. */
    startPoint: String = "",
    /** Position of [startPoint] in the section, tells apart items with the same number; -1 when unknown. */
    startIndex: Int = -1,
    /** Only a look: the place where reading stopped stays as it was. */
    peek: Boolean = false,
    onTest: (SectionTest) -> Unit = {},
    onOpenSection: (Int) -> Unit = {},
    /** «Пункти»: the same place in the general view of the section; the point's number and position in the section. */
    onPoints: (section: Int, point: String, at: Int) -> Unit = { _, _, _ -> },
    viewModel: RulesViewModel = hiltViewModel(),
) {
    val book by viewModel.book(bookKey).collectAsStateWithLifecycle()
    val s = book?.sections?.let { all ->
        fun PdrSection.has() = points.any { it.n == startPoint && !it.excluded && it.blocks.isNotEmpty() }
        if (startPoint.isEmpty()) null
        else all.firstOrNull { it.n == section && it.has() } ?: all.firstOrNull { it.n in 33..34 && it.has() }
    } ?: book?.sections?.firstOrNull { it.n == section } ?: return LoadingBox()
    val context = LocalContext.current
    val prefs = remember { ReaderPrefs(context) }
    val narrator = rememberSectionNarrator()
    val points = remember(s) { s.readerPoints() }
    val topics by viewModel.topics.collectAsStateWithLifecycle()
    val vehicle by viewModel.vehicle.collectAsStateWithLifecycle()
    val course = vehicle ?: return LoadingBox()
    val key = "$bookKey-${s.n}"
    // The page is kept per course: cars and motorcycles read the same ПДР separately.
    val pageKey = "${course.readingKey(bookKey)}-${s.n}"
    val scope = rememberCoroutineScope()
    var panel by remember { mutableStateOf(false) }
    var listenChoice by remember { mutableStateOf(false) }
    val dark = com.znaky.core.designsystem.theme.ZnakyTheme.colors.isDark
    val colors = when (if (prefs.theme == -1) (if (dark) 2 else 0) else prefs.theme) { 1 -> Sepia; 2 -> Night; else -> Paper }
    val family = if (prefs.serif) FontFamily.Serif else FontFamily.SansSerif
    DisposableEffect(Unit) { onDispose { prefs.save() } }
    val saved by viewModel.bookmarks.collectAsStateWithLifecycle()
    val sectionNo = book?.sectionNumber(s.n)
    val unit = book?.unit ?: "Розділ"
    val guide = bookKey == PdrText.GUIDE
    fun pageTitle(i: Int) = points[i].let { p -> if (guide) "${p.n} ${p.heading.orEmpty()}" else if (p.note) "Сторінка ${i + 1}" else "п. ${p.label}" }
    val sectionTitle = "$unit $sectionNo · ${s.title}".replace("|", " ")
    // Pages saved before they moved to «Збережене» (kept only in the reader's own settings).
    LaunchedEffect(key) {
        val old = prefs.marks.filter { it.startsWith("$key:") }
        old.forEach { m -> m.substringAfterLast(':').toIntOrNull()?.takeIf { it in points.indices }?.let { i -> viewModel.setBookmarked(SavedPage(bookKey, s.n, i, sectionTitle, pageTitle(i)).bookmarkId, true) } }
        if (old.isNotEmpty()) { prefs.marks = prefs.marks - old.toSet(); prefs.save() }
    }
    val toast = com.znaky.core.designsystem.component.rememberSavedToastState()

    HideStatusBar()
    com.znaky.core.designsystem.theme.SystemBarIcons(colors.bg)
    BoxWithConstraints(Modifier.fillMaxSize().background(colors.bg)) {
        // Pages never scroll (Maks): a long point is laid out on several pages that turn like the others.
        val density = LocalDensity.current
        val measurer = rememberTextMeasurer(cacheSize = 64)
        val top = WindowInsets.statusBarsIgnoringVisibility.getTop(density) + with(density) { 56.dp.roundToPx() }
        val bottom = maxOf(with(density) { 96.dp.roundToPx() }, WindowInsets.navigationBars.getBottom(density) + with(density) { 80.dp.roundToPx() })
        val widthPx = (constraints.maxWidth - with(density) { 56.dp.roundToPx() }).coerceAtLeast(1)
        val heightPx = (constraints.maxHeight - top - bottom - with(density) { 4.dp.roundToPx() }).coerceAtLeast(1)
        val styles = remember(prefs.size, family) { ReaderStyles(prefs.size, family) }
        val metrics = remember(widthPx, heightPx, styles, density) { PageMetrics(widthPx, heightPx, density, measurer, styles) }
        val pages = remember(metrics, points) { buildReaderPages(context, bookKey, s, points, metrics) }
        fun firstPageOf(point: Int) = pages.indexOfFirst { point in it.starts }.coerceAtLeast(0)
        val resumed = s.points.getOrNull(startIndex)?.takeIf { it.n == startPoint }
        val pointIndex = when {
            resumed != null -> points.indexOfFirst { it === resumed }
            startPoint.isEmpty() -> -1
            else -> points.indexOfFirst { it.n == startPoint }
        }
        val startAt = (if (pointIndex >= 0) pointIndex else if (startPage >= 0) startPage else if (startPoint.isNotEmpty() || peek) 0 else prefs.lastPage(pageKey))
            .coerceIn(0, points.lastIndex)
            // A section read to the end opens from its beginning again.
            .let { if (pointIndex < 0 && startPage < 0 && it == points.lastIndex) 0 else it }
        // Where the reader is: the point and the page within it (pages change with the text size, points do not).
        var anchor by remember { mutableIntStateOf(startAt) }
        var anchorStep by remember { mutableIntStateOf(0) }
        var seenPage by remember { mutableIntStateOf(firstPageOf(startAt)) }
        var laidOut by remember { mutableStateOf(pages) }
        // Until the first page is turned the section is only opened.
        var turned by remember { mutableStateOf(false) }
        fun anchorPage(): Int {
            val first = firstPageOf(anchor)
            val last = pages.indexOfLast { anchor in it.starts || it.point == anchor }.coerceAtLeast(first)
            return (first + anchorStep).coerceAtMost(last)
        }
        // After the text comes one more page: the section test and the next section. Not when a rule is only looked up.
        val pageCount = pages.size + if (peek) 0 else 1
        // A new pager for each reading direction, opened on the page being read (Maks: switching the
        // direction must not go back to the start of the section).
        val pager = key(prefs.horizontal) { rememberPagerState(initialPage = seenPage.coerceIn(0, pageCount - 1)) { pageCount } }
        LaunchedEffect(pager.currentPage, pages) {
            if (laidOut !== pages) {
                // New text size or typeface: stay on the same point and about the same place in it.
                laidOut = pages
                pager.scrollToPage(anchorPage())
                return@LaunchedEffect
            }
            seenPage = pager.currentPage
            anchor = pages.getOrNull(pager.currentPage)?.point ?: anchor
            anchorStep = pager.currentPage - firstPageOf(anchor)
            if (!peek) {
                // The last page may begin with an earlier point: the last one marks the section as read to the end.
                prefs.rememberPage(pageKey, if (pager.currentPage >= pages.lastIndex) points.lastIndex else anchor)
                // The boat «Вчити» screen resumes from the last section opened and marks a section read at its last point.
                // The guide is no part of the course: «Продовжити навчання» stays where the rules were left.
                if (!guide) {
                    viewModel.rememberSection(bookKey, s.n)
                    val place = s.placeOf(bookKey, s.points.indexOfFirst { it === points[anchor] }, asBook = true, finished = pager.currentPage >= pages.lastIndex)
                    if (turned) viewModel.movePlace(place) else viewModel.openInReader(place)
                }
                turned = true
            }
            if (pager.currentPage >= pages.lastIndex) viewModel.markRead(bookKey, s.n)
        }
        val page = pager.currentPage.coerceIn(0, pages.lastIndex)
        val point = pages[page].point
        // While the section is read aloud, the pages turn after the voice.
        val listening = narrator.playing && narrator.current == key
        LaunchedEffect(narrator.position, listening) {
            val at = narrator.position
            if (listening && at in pages.indices && at != pager.currentPage) pager.animateScrollToPage(at)
        }
        // Saved is a point; the page shows the mark of any point that starts on it.
        val markPrefixes = (pages[page].starts + point).distinct().map { "${SavedPage.PREFIX}$bookKey:${s.n}:$it|" }
        val savedId = saved.firstOrNull { id -> markPrefixes.any { id.startsWith(it) } }

        SwipePages(pager, onMiddleTap = { panel = false }, modifier = Modifier.fillMaxSize(), horizontal = prefs.horizontal) { i ->
            // Taps are read by SwipePages on the pager itself (no overlay); edges turn pages, the middle closes the menu.
            Column(
                Modifier.fillMaxSize()
                    .windowInsetsPadding(WindowInsets.statusBarsIgnoringVisibility)
                    .padding(horizontal = 28.dp).padding(top = 56.dp),
                verticalArrangement = Arrangement.spacedBy(PageMetrics.GAP),
            ) {
                val shown = pages.getOrNull(i)
                if (shown != null) {
                    // Only the page being read runs its 3D scene; the pages beside it wait with the still picture.
                    shown.pieces.forEach { piece -> ReaderPiece(piece, metrics, colors, live = pager.settledPage == i) }
                } else {
                    val sectionTopics = if (bookKey == PdrText.PDR) topics[s.n].orEmpty() else emptyList()
                    val next = book?.sections.orEmpty().let { all -> all.getOrNull(all.indexOfFirst { it.n == s.n } + 1) }
                    SectionEnd(
                        number = sectionNo ?: s.n.toString(),
                        questions = sectionTopics.sumOf { it.questionCount },
                        onTest = { count -> onTest(SectionTest(sectionTopics.joinToString(",") { it.id }, "Тест · розділ ${s.n}", count)) },
                        next = next?.let { (book?.sectionNumber(it.n) ?: it.n.toString()) to it.title },
                        onNext = { next?.let { onOpenSection(it.n) } },
                        modifier = Modifier.padding(bottom = 96.dp),
                        unit = unit,
                    )
                }
            }
        }
        if (panel) {
            ReadingMenu(
                prefs = prefs,
                colors = colors,
                listening = listening,
                onListen = { if (listening) narrator.stop() else { panel = false; listenChoice = true } },
                pageSaved = savedId != null,
                onToggleSave = {
                    val add = savedId == null
                    viewModel.setBookmarked(savedId ?: SavedPage(bookKey, s.n, point, sectionTitle, pageTitle(point)).bookmarkId, add)
                    panel = false
                    toast.show(add)
                },
                onDismiss = { panel = false },
            )
        }
        if (listenChoice) {
            ListenFromSheet(page + 1, colors, onDismiss = { listenChoice = false }, of = if (guide) "глави" else "розділу") { fromStart ->
                listenChoice = false
                narrator.play(spokenPages(pages, if (fromStart) 0 else page), key)
            }
        }
        // The top bar is always shown (Maks), the text starts right under it.
        Box(Modifier.align(Alignment.TopCenter)) {
            Row(Modifier.fillMaxWidth().background(colors.panel).windowInsetsPadding(WindowInsets.statusBarsIgnoringVisibility).padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                ReaderIcon(rememberVectorPainter(Icons.AutoMirrored.Rounded.ArrowBackIos), "Назад", colors.accent, onBack)
                Text("$unit ${book?.sectionNumber(s.n)} · ${s.title}", Modifier.weight(1f).padding(horizontal = 4.dp), style = TextStyle(fontSize = 13.sp), color = colors.muted, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                if (!guide) Row(
                    Modifier.heightIn(min = 48.dp).clip(RoundedCornerShape(12.dp))
                        .clickable(role = Role.Button, onClickLabel = "Загальний вигляд розділу") {
                            val at = s.points.indexOfFirst { it === points[anchor] }
                            // From the start of the section the general view opens at its top, with the title.
                            if (at > 0 && anchor > 0) onPoints(s.n, s.points[at].n, at) else onPoints(s.n, "", -1)
                        }.padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(painterResource(DsR.drawable.ph_list), contentDescription = null, tint = colors.accent, modifier = Modifier.size(18.dp))
                    Text("Пункти", style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.SemiBold), color = colors.accent, maxLines = 1)
                }
            }
        }
        Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth()) {
            Column(Modifier.fillMaxWidth().background(colors.bg).navigationBarsPadding().padding(horizontal = 28.dp, vertical = 10.dp)) {
                Box(Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(2.dp)).background(colors.panel)) {
                    Box(Modifier.fillMaxWidth((page + 1f) / pages.size).fillMaxHeight().background(colors.accent))
                }
                Row(Modifier.fillMaxWidth().padding(top = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                    ReaderClock(colors.muted)
                    Text("стор. ${page + 1} з ${pages.size}", Modifier.weight(1f).testTag("reader-counter"), style = TextStyle(fontSize = 11.5.sp), color = colors.muted)
                    Row(
                        Modifier.heightIn(min = 40.dp).clip(RoundedCornerShape(8.dp)).clickable(role = Role.Button, onClickLabel = "Меню читання") { panel = true }.padding(start = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("МЕНЮ", style = TextStyle(fontSize = 12.sp, letterSpacing = 0.6.sp), color = colors.muted)
                        Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = null, tint = colors.muted, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
        com.znaky.core.designsystem.component.SavedToastHost(toast, Modifier.align(Alignment.BottomCenter))
    }
}

/**
 * One piece of a reader page, drawn with the same styles and sizes it was measured with ([PageMetrics]).
 * BasicText, not Text: Text mixes in the theme's text style (letter spacing, line height), and the page would no
 * longer match its measurement.
 */
@Composable
internal fun ReaderPiece(piece: Piece, metrics: PageMetrics, colors: ReaderColors, live: Boolean = true) {
    val dark = colors == Night
    when (piece) {
        is Piece.Txt -> when (piece.kind) {
            // Point number «§ 1.2» centred between two hairlines (variant D).
            TextKind.Rule -> Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(PageMetrics.RULE_GAP)) {
                val line = colors.muted.copy(alpha = 0.3f)
                Box(Modifier.weight(1f).height(1.dp).background(line))
                BasicText(piece.text, style = metrics.styles.of(TextKind.Rule).copy(color = colors.accent))
                Box(Modifier.weight(1f).height(1.dp).background(line))
            }
            TextKind.Note -> BasicText(piece.text, style = metrics.styles.of(piece.kind).copy(color = colors.muted))
            else -> BasicText(piece.text, style = metrics.styles.of(piece.kind).copy(color = colors.text))
        }
        is Piece.Pic -> Column(Modifier.fillMaxWidth().padding(top = 6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            val h = with(LocalDensity.current) { metrics.pictureHeight(piece.ill.caption).toDp() }
            AssetPicture("pdr/ill/${piece.ill.file}_${if (dark) "D" else "L"}.webp", piece.ill.caption, Modifier.align(Alignment.CenterHorizontally).height(h).aspectRatio(PICTURE_RATIO))
            BasicText(piece.ill.caption, style = metrics.styles.caption.copy(color = colors.muted))
        }
        is Piece.Signs -> SignMarkingPicture(33, piece.point, dark, colors.muted, Modifier.padding(top = 6.dp))
        is Piece.Marking -> SignMarkingPicture(34, piece.point, dark, colors.muted, Modifier.padding(top = 6.dp))
        is Piece.Doc -> Box(Modifier.fillMaxWidth().padding(top = 6.dp), contentAlignment = Alignment.TopCenter) {
            val h = with(LocalDensity.current) { metrics.docHeight(piece).toDp() }
            val ratio = if (piece.w > 0 && piece.h > 0) piece.w.toFloat() / piece.h else PICTURE_RATIO
            DocumentPicture(piece.src, piece.w, piece.h, piece.description, Modifier.height(h).aspectRatio(ratio, matchHeightConstraintsFirst = true))
        }
        is Piece.Step -> Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(PageMetrics.BADGE_GAP)) {
            if (piece.mark.isEmpty()) Box(Modifier.size(PageMetrics.BADGE))
            else Box(Modifier.size(PageMetrics.BADGE).clip(CircleShape).background(if (dark) BadgeDark else Badge), contentAlignment = Alignment.Center) {
                BasicText(piece.mark, style = metrics.styles.badge.copy(color = if (dark) Color(0xFF2B1508) else Color.White))
            }
            BasicText(piece.words, Modifier.weight(1f), style = metrics.styles.of(TextKind.Body).copy(color = colors.text))
        }
        is Piece.Panel -> {
            val (back, ink) = when (piece.kind) {
                PanelKind.Law -> if (dark) Color(0xFF23324D) to Color(0xFFB3C8F5) else Color(0xFFE8EFFC) to Color(0xFF2A4F9E)
                PanelKind.Tip -> if (dark) Color(0xFF22362C) to Color(0xFFB5DEC6) else Color(0xFFE3F2E8) to Color(0xFF1F5B3D)
                PanelKind.Warn -> if (dark) Color(0xFF3A2A22) to Color(0xFFF6C6AC) else Color(0xFFFBE9DF) to Color(0xFF7A3A18)
            }
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(back).padding(PageMetrics.PANEL_PAD),
                verticalArrangement = Arrangement.spacedBy(PageMetrics.LABEL_GAP),
            ) {
                if (piece.label.isNotEmpty()) BasicText(piece.label, style = metrics.styles.caption.copy(color = ink))
                BasicText(piece.text, style = metrics.styles.panel.copy(color = ink))
            }
        }
        is Piece.Live -> Column(Modifier.fillMaxWidth().padding(top = 6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            val h = with(LocalDensity.current) { metrics.livePictureHeight(piece.caption).toDp() }
            // 44 dp of the picture on each side still turn the page, as everywhere on the screen.
            MovingPicture(piece.scene, dark, piece.description, Modifier.align(Alignment.CenterHorizontally).height(h), live = live, edge = 44.dp)
            BasicText(piece.caption, style = metrics.styles.caption.copy(color = colors.muted))
        }
        is Piece.Grid -> {
            val widths = remember(piece, metrics) { metrics.columns(piece) }
            val density = LocalDensity.current
            val line = colors.muted.copy(alpha = 0.25f)
            Column(Modifier.fillMaxWidth()) {
                piece.rows.forEachIndexed { r, row ->
                    Row(
                        Modifier.fillMaxWidth().drawBehind { drawLine(line, Offset(0f, size.height), Offset(size.width, size.height), 1.dp.toPx()) }
                            .padding(vertical = PageMetrics.CELL_PAD),
                        horizontalArrangement = Arrangement.spacedBy(PageMetrics.CELL_GAP),
                    ) {
                        row.forEachIndexed { c, text ->
                            val style = if (r == 0) metrics.styles.cellHead.copy(color = GridTints[text]?.let { if (dark) it.second else it.first } ?: colors.muted) else metrics.styles.cell.copy(color = colors.text)
                            BasicText(text, Modifier.width(with(density) { widths[c].toDp() }), style = style)
                        }
                    }
                }
            }
        }
    }
}

/** Orange of the numbers on the 3D pictures; the numbers in the text match them. */
private val Badge = Color(0xFFD9632F)
private val BadgeDark = Color(0xFFF0905F)

/** Columns named like the coloured stretches of road on the picture above the table (light and dark theme). */
private val GridTints = mapOf("Реакція" to (Color(0xFF9A5B00) to Color(0xFFF0A63C)), "Гальмування" to (Color(0xFFC0392F) to Color(0xFFF08A82)))

@Composable
private fun ReaderIcon(icon: androidx.compose.ui.graphics.painter.Painter, label: String, tint: Color, onClick: () -> Unit) {
    Box(Modifier.size(48.dp).clip(CircleShape).clickable(role = Role.Button, onClickLabel = label, onClick = onClick), contentAlignment = Alignment.Center) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(22.dp))
    }
}


/**
 * Menu «S2 · Нижня шторка» behind «МЕНЮ»: «Режим читання» (two cards, Горизонтальний / Вертикальний), theme (Світла / Темна / Системна), font size, «Слухати» the whole section and
 * «Зберегти» this page (tap again to remove it; the button shows «Збережено» with a filled bookmark).
 */
@Composable
private fun ReadingMenu(
    prefs: ReaderPrefs,
    colors: ReaderColors,
    listening: Boolean,
    onListen: () -> Unit,
    pageSaved: Boolean,
    onToggleSave: () -> Unit,
    onDismiss: () -> Unit,
) {
    com.znaky.core.designsystem.component.ZSheet(onDismiss = onDismiss, containerColor = colors.bg) {
        Column(Modifier.padding(start = 20.dp, end = 20.dp, bottom = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Читання", Modifier.weight(1f), style = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.Bold), color = colors.text)
                Box(
                    Modifier.size(28.dp).clip(CircleShape).background(colors.panel).clickable(role = Role.Button, onClickLabel = "Закрити", onClick = onDismiss),
                    contentAlignment = Alignment.Center,
                ) { Icon(painterResource(DsR.drawable.ph_x), contentDescription = "Закрити", tint = colors.muted, modifier = Modifier.size(14.dp)) }
            }
            Text("Режим читання", style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.SemiBold), color = colors.muted)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ModeCard(true, prefs.horizontal, colors, Modifier.weight(1f)) { prefs.horizontal = true; prefs.save() }
                ModeCard(false, !prefs.horizontal, colors, Modifier.weight(1f)) { prefs.horizontal = false; prefs.save() }
            }
            Text("Тема", Modifier.padding(top = 4.dp), style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.SemiBold), color = colors.muted)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(Triple("Світла", 0, DsR.drawable.ph_sun), Triple("Темна", 2, DsR.drawable.ph_moon), Triple("Системна", -1, DsR.drawable.ph_device_mobile)).forEach { (name, id, icon) ->
                    val on = prefs.theme == id
                    Column(
                        Modifier.weight(1f).heightIn(min = 60.dp).clip(RoundedCornerShape(16.dp)).background(if (on) colors.accent else colors.panel)
                            .clickable(role = Role.RadioButton) { prefs.theme = id; prefs.save() }.padding(vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(painterResource(icon), contentDescription = null, tint = if (on) colors.bg else colors.text, modifier = Modifier.size(20.dp))
                        Text(name, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = if (on) colors.bg else colors.text)
                    }
                }
            }
            Text("Розмір шрифту", Modifier.padding(top = 4.dp), style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.SemiBold), color = colors.muted)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("A", fontSize = 14.sp, fontFamily = FontFamily.Serif, color = colors.text)
                Slider(
                    value = prefs.size, onValueChange = { prefs.size = it }, onValueChangeFinished = { prefs.save() }, valueRange = 0.85f..1.6f,
                    modifier = Modifier.weight(1f),
                    colors = SliderDefaults.colors(thumbColor = colors.accent, activeTrackColor = colors.accent, inactiveTrackColor = colors.muted.copy(alpha = 0.35f)),
                )
                Text("A", fontSize = 24.sp, fontFamily = FontFamily.Serif, color = colors.text)
                Text("${(18 * prefs.size).roundToInt()}", fontSize = 13.sp, color = colors.muted)
            }
            Row(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MenuButton(if (listening) "Зупинити" else "Слухати", DsR.drawable.ph_headphones, colors, Modifier.weight(1f), onListen)
                MenuButton(
                    if (pageSaved) "Збережено" else "Зберегти",
                    if (pageSaved) DsR.drawable.ph_bookmark_simple_fill else DsR.drawable.ph_bookmark_simple,
                    colors, Modifier.weight(1f), onToggleSave,
                )
            }
        }
    }
}

/**
 * Where «Слухати» starts: «З цієї сторінки» (first, highlighted) or «З початку розділу». Nothing is remembered.
 */
@Composable
private fun ListenFromSheet(page: Int, colors: ReaderColors, onDismiss: () -> Unit, of: String, onPick: (fromStart: Boolean) -> Unit) {
    com.znaky.core.designsystem.component.ZSheet(onDismiss = onDismiss, containerColor = colors.bg) {
        ListenFromContent(page, colors, onDismiss, of, onPick)
    }
}

/** The inside of [ListenFromSheet] (also drawn by the screenshot test). */
@Composable
internal fun ListenFromContent(page: Int, colors: ReaderColors, onDismiss: () -> Unit, of: String = "розділу", onPick: (fromStart: Boolean) -> Unit) {
    Column(Modifier.padding(start = 20.dp, end = 20.dp, bottom = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Слухати", Modifier.weight(1f), style = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.Bold), color = colors.text)
            Box(
                Modifier.size(28.dp).clip(CircleShape).background(colors.panel).clickable(role = Role.Button, onClickLabel = "Закрити", onClick = onDismiss),
                contentAlignment = Alignment.Center,
            ) { Icon(painterResource(DsR.drawable.ph_x), contentDescription = "Закрити", tint = colors.muted, modifier = Modifier.size(14.dp)) }
        }
        ListenOption("З цієї сторінки", "стор. $page", DsR.drawable.ph_play, true, colors) { onPick(false) }
        ListenOption("З початку $of", "стор. 1", DsR.drawable.ph_book_open_text, false, colors) { onPick(true) }
    }
}

@Composable
private fun ListenOption(title: String, hint: String, icon: Int, main: Boolean, colors: ReaderColors, onClick: () -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    Row(
        Modifier.fillMaxWidth().heightIn(min = 60.dp).clip(shape).background(if (main) colors.accent.copy(alpha = 0.12f) else colors.panel)
            .then(if (main) Modifier.border(1.5.dp, colors.accent, shape) else Modifier)
            .clickable(role = Role.Button, onClickLabel = title, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(painterResource(icon), contentDescription = null, tint = if (main) colors.accent else colors.text, modifier = Modifier.size(22.dp))
        Text(title, Modifier.weight(1f).padding(start = 12.dp), fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = if (main) colors.accent else colors.text)
        Text(hint, fontSize = 12.5.sp, color = colors.muted)
    }
}

/**
 * One «Режим читання» card (variant B): a small drawing of two pages side by side (horizontal) or one above the other
 * (vertical) with an arrow, the mode name and which swipe turns the page.
 */
@Composable
private fun ModeCard(horizontal: Boolean, on: Boolean, colors: ReaderColors, modifier: Modifier, onClick: () -> Unit) {
    val tint = if (on) colors.accent else colors.muted
    val name = if (horizontal) "Горизонтальний" else "Вертикальний"
    Column(
        modifier.clip(RoundedCornerShape(18.dp)).background(if (on) colors.accent.copy(alpha = 0.12f) else colors.panel)
            .then(if (on) Modifier.border(1.5.dp, colors.accent, RoundedCornerShape(18.dp)) else Modifier)
            .clickable(role = Role.RadioButton, onClickLabel = name, onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.height(56.dp).fillMaxWidth(), contentAlignment = Alignment.Center) {
            if (horizontal) {
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) { ModePage(26, 40, colors.bg, tint); ModePage(26, 40, colors.bg, tint.copy(alpha = 0.4f)) }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) { ModePage(42, 24, colors.bg, tint); ModePage(42, 24, colors.bg, tint.copy(alpha = 0.4f)) }
            }
            Text(if (horizontal) "↔" else "↕", Modifier.align(Alignment.TopEnd).padding(end = 6.dp), fontSize = 18.sp, fontWeight = FontWeight.Bold, color = tint)
        }
        Text(name, Modifier.padding(top = 6.dp), fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = if (on) colors.accent else colors.text)
        Text(if (horizontal) "свайп вліво / вправо" else "свайп вгору / вниз", fontSize = 11.5.sp, color = colors.muted)
    }
}

@Composable
private fun ModePage(w: Int, h: Int, fill: Color, line: Color) =
    Box(Modifier.size(w.dp, h.dp).clip(RoundedCornerShape(5.dp)).background(fill).border(1.5.dp, line, RoundedCornerShape(5.dp)))

@Composable
private fun MenuButton(label: String, icon: Int, colors: ReaderColors, modifier: Modifier, onClick: () -> Unit) {
    Row(
        modifier.heightIn(min = 52.dp).clip(CircleShape).background(colors.panel).clickable(role = Role.Button, onClick = onClick),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(painterResource(icon), contentDescription = null, tint = colors.text, modifier = Modifier.size(20.dp))
        Text(label, Modifier.padding(start = 8.dp), fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = colors.text)
    }
}

/** The system status bar is hidden while reading (it was unreadable on paper colours); a swipe from the top shows it for a moment. */
@Composable
private fun HideStatusBar() {
    val view = LocalView.current
    DisposableEffect(view) {
        var c = view.context
        while (c is ContextWrapper && c !is Activity) c = c.baseContext
        val window = (c as? Activity)?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        controller?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller?.hide(WindowInsetsCompat.Type.statusBars())
        onDispose { controller?.show(WindowInsetsCompat.Type.statusBars()) }
    }
}

/** Battery and time in the reader's bottom line, in the theme's muted colour (like an e-reader). */
@Composable
private fun ReaderClock(tint: Color) {
    val context = LocalContext.current
    var level by remember { mutableIntStateOf(-1) }
    var time by remember { mutableStateOf("") }
    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context, intent: Intent) {
                val l = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                val sc = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
                if (l >= 0 && sc > 0) level = l * 100 / sc
            }
        }
        ContextCompat.registerReceiver(context, receiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED), ContextCompat.RECEIVER_NOT_EXPORTED)
            ?.let { receiver.onReceive(context, it) }
        onDispose { context.unregisterReceiver(receiver) }
    }
    LaunchedEffect(Unit) {
        val fmt = android.text.format.DateFormat.getTimeFormat(context)
        while (true) {
            time = fmt.format(java.util.Date())
            kotlinx.coroutines.delay(60_000L - System.currentTimeMillis() % 60_000L)
        }
    }
    val small = TextStyle(fontSize = 11.5.sp)
    Row(Modifier.padding(end = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        if (level >= 0) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(width = 18.dp, height = 9.dp).border(1.dp, tint, RoundedCornerShape(2.dp)).padding(1.5.dp)) {
                    Box(Modifier.fillMaxWidth(level / 100f).fillMaxHeight().clip(RoundedCornerShape(1.dp)).background(tint))
                }
                Box(Modifier.size(width = 1.5.dp, height = 4.dp).background(tint))
            }
            Text("$level%", Modifier.padding(start = 4.dp, end = 10.dp), style = small, color = tint)
        }
        Text(time, style = small, color = tint)
    }
}
