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
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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

    fun save() { p.edit().putFloat("size", size).putInt("theme2", theme).putBoolean("serif", serif).putStringSet("marks", marks).apply() }
    fun lastPage(key: String) = p.getInt("page:$key", 0)
    fun rememberPage(key: String, page: Int) { p.edit().putInt("page:$key", page).apply() }
}

private class ReaderColors(val bg: Color, val text: Color, val muted: Color, val accent: Color, val panel: Color, val mark: Color)

private val Paper = ReaderColors(Color(0xFFFBF8F1), Color(0xFF26221D), Color(0xFF6F675C), Color(0xFF3A68C6), Color(0xFFEFE9DC), Color(0xFFFDE68A))
private val Sepia = ReaderColors(Color(0xFFF3E7CF), Color(0xFF3B2F1E), Color(0xFF6E5B3F), Color(0xFF8A5A1F), Color(0xFFE7D7B6), Color(0xFFF2C46B))
private val Night = ReaderColors(Color(0xFF16140F), Color(0xFFCFC8BA), Color(0xFF9C9486), Color(0xFF8FB0F2), Color(0xFF26231C), Color(0xFF5C4A18))

/**
 * «Читалка»: one point of the rules per page, a serif typeface, calm colours. Tap the middle for the
 * menu, the edges turn pages. Text is the rules word for word.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ReaderScreen(
    section: Int,
    bookKey: String,
    onBack: () -> Unit,
    viewModel: RulesViewModel = hiltViewModel(),
) {
    val book by viewModel.book(bookKey).collectAsStateWithLifecycle()
    val s = book?.sections?.firstOrNull { it.n == section } ?: return LoadingBox()
    val context = LocalContext.current
    val prefs = remember { ReaderPrefs(context) }
    val narrator = rememberSectionNarrator()
    val points = remember(s) { s.points.filter { !it.excluded && it.blocks.isNotEmpty() } }
    if (points.isEmpty()) return LoadingBox()
    val key = "$bookKey-${s.n}"
    val pager = rememberPagerState(initialPage = prefs.lastPage(key).coerceIn(0, points.lastIndex)) { points.size }
    val scope = rememberCoroutineScope()
    var panel by remember { mutableStateOf(false) }
    val dark = com.znaky.core.designsystem.theme.ZnakyTheme.colors.isDark
    val colors = when (if (prefs.theme == -1) (if (dark) 2 else 0) else prefs.theme) { 1 -> Sepia; 2 -> Night; else -> Paper }
    val family = if (prefs.serif) FontFamily.Serif else FontFamily.SansSerif
    LaunchedEffect(pager.currentPage) { prefs.rememberPage(key, pager.currentPage) }
    DisposableEffect(Unit) { onDispose { prefs.save() } }
    val page = pager.currentPage
    val mark = "$key:$page"

    HideStatusBar()
    Box(Modifier.fillMaxSize().background(colors.bg)) {
        VerticalPager(pager, Modifier.fillMaxSize()) { i ->
            val p = points[i]
            // Taps are read inside the page (not by an overlay on top of it), so a long point such as
            // 1.10 scrolls to its very end; edges turn pages, the middle closes the menu.
            Column(
                Modifier.fillMaxSize()
                    .pointerInput(Unit) {
                        val edge = 72.dp.toPx()
                        detectTapGestures { o ->
                            val cur = pager.currentPage
                            when {
                                o.x < edge -> scope.launch { pager.animateScrollToPage((cur - 1).coerceAtLeast(0)) }
                                o.x > size.width - edge -> scope.launch { pager.animateScrollToPage((cur + 1).coerceAtMost(points.lastIndex)) }
                                else -> panel = false
                            }
                        }
                    }
                    .windowInsetsPadding(WindowInsets.statusBarsIgnoringVisibility).verticalScroll(rememberScrollState())
                    .padding(horizontal = 28.dp).padding(top = 56.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                if (i == 0) Text(s.title, style = TextStyle(fontFamily = family, fontWeight = FontWeight.Bold, fontSize = (26 * prefs.size).sp, lineHeight = (32 * prefs.size).sp), color = colors.text)
                p.heading?.let { Text(it, style = TextStyle(fontFamily = family, fontWeight = FontWeight.SemiBold, fontSize = (20 * prefs.size).sp), color = colors.text) }
                if (!p.note) {
                    Text(
                        "п. ${p.label}",
                        Modifier.clip(RoundedCornerShape(50)).background(colors.accent.copy(alpha = 0.13f)).padding(horizontal = 12.dp, vertical = 5.dp),
                        style = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 13.sp, letterSpacing = 0.3.sp),
                        color = colors.accent,
                    )
                }
                p.blocks.forEach { b ->
                    val style = TextStyle(fontFamily = family, fontSize = (18 * prefs.size).sp, lineHeight = (30 * prefs.size).sp, color = colors.text)
                    when (b.t) {
                        "li" -> Text("${b.mark.orEmpty()} ${b.text}", style = style)
                        "table" -> b.rows.forEach { r -> Text(r.joinToString("  ·  "), style = style.copy(fontSize = (15 * prefs.size).sp, lineHeight = (22 * prefs.size).sp)) }
                        else -> Text(b.text, style = if (b.t == "note") style.copy(color = colors.muted) else style)
                    }
                }
                if (bookKey == PdrText.PDR) PointPictures(p.n, colors == Night, colors.muted, Modifier.padding(top = 6.dp))
            }
        }
        if (panel) {
            ReadingMenu(
                prefs = prefs,
                colors = colors,
                listening = narrator.playing && narrator.current == key,
                onListen = { narrator.toggle(s.spokenLines(), key) },
                saved = prefs.marks.filter { it.startsWith("$key:") }.mapNotNull { it.substringAfterLast(':').toIntOrNull() }.filter { it in points.indices }.sorted(),
                savedLabel = { i -> points[i].let { p -> if (p.note) "Сторінка ${i + 1}" else "п. ${p.label}" } },
                onOpenSaved = { i -> panel = false; scope.launch { pager.animateScrollToPage(i) } },
                pageSaved = mark in prefs.marks,
                onToggleSave = { prefs.marks = if (mark in prefs.marks) prefs.marks - mark else prefs.marks + mark; prefs.save() },
                onDismiss = { panel = false },
            )
        }
        // The top bar is always shown (Maks), the text starts right under it.
        Box(Modifier.align(Alignment.TopCenter)) {
            Row(Modifier.fillMaxWidth().background(colors.panel).windowInsetsPadding(WindowInsets.statusBarsIgnoringVisibility).padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                ReaderIcon(rememberVectorPainter(Icons.AutoMirrored.Rounded.ArrowBackIos), "Назад", colors.accent, onBack)
                Text("Розділ ${book?.sectionNumber(s.n)} · ${s.title}", Modifier.weight(1f).padding(horizontal = 4.dp), style = TextStyle(fontSize = 13.sp), color = colors.muted, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
            }
        }
        Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth()) {
            Column(Modifier.fillMaxWidth().background(colors.bg).navigationBarsPadding().padding(horizontal = 28.dp, vertical = 10.dp)) {
                Box(Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(2.dp)).background(colors.panel)) {
                    Box(Modifier.fillMaxWidth((page + 1f) / points.size).fillMaxHeight().background(colors.accent))
                }
                Row(Modifier.fillMaxWidth().padding(top = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                    ReaderClock(colors.muted)
                    Text("стор. ${page + 1} з ${points.size}", Modifier.weight(1f), style = TextStyle(fontSize = 11.5.sp), color = colors.muted)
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
    }
}

@Composable
private fun ReaderIcon(icon: androidx.compose.ui.graphics.painter.Painter, label: String, tint: Color, onClick: () -> Unit) {
    Box(Modifier.size(48.dp).clip(CircleShape).clickable(role = Role.Button, onClickLabel = label, onClick = onClick), contentAlignment = Alignment.Center) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(22.dp))
    }
}


/**
 * Menu «S2 · Нижня шторка» behind «Тт»: theme (Світла / Темна / Системна), font size, «Слухати» the whole section and
 * «Збережені» pages of this section.
 */
@Composable
private fun ReadingMenu(
    prefs: ReaderPrefs,
    colors: ReaderColors,
    listening: Boolean,
    onListen: () -> Unit,
    saved: List<Int>,
    savedLabel: (Int) -> String,
    onOpenSaved: (Int) -> Unit,
    pageSaved: Boolean,
    onToggleSave: () -> Unit,
    onDismiss: () -> Unit,
) {
    var showSaved by remember { mutableStateOf(false) }
    com.znaky.core.designsystem.component.ZSheet(onDismiss = onDismiss, containerColor = colors.bg) {
        Column(Modifier.padding(start = 20.dp, end = 20.dp, bottom = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Читання", Modifier.weight(1f), style = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.Bold), color = colors.text)
                Box(
                    Modifier.size(32.dp).clip(CircleShape).background(colors.panel).clickable(role = Role.Button, onClickLabel = "Закрити", onClick = onDismiss),
                    contentAlignment = Alignment.Center,
                ) { Icon(painterResource(DsR.drawable.ph_x), contentDescription = "Закрити", tint = colors.muted, modifier = Modifier.size(16.dp)) }
            }
            Text("Тема", style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.SemiBold), color = colors.muted)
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
                MenuButton("Збережені", DsR.drawable.ph_bookmark_simple, colors, Modifier.weight(1f)) { showSaved = !showSaved }
            }
            MenuButton(if (pageSaved) "Прибрати зі збережених" else "Зберегти сторінку", DsR.drawable.ph_bookmark_simple, colors, Modifier.fillMaxWidth(), onToggleSave)
            if (showSaved) {
                if (saved.isEmpty()) {
                    Text("Поки немає збережених сторінок", fontSize = 14.sp, color = colors.muted)
                } else {
                    saved.forEach { i ->
                        Text(
                            savedLabel(i),
                            Modifier.fillMaxWidth().heightIn(min = 44.dp).clip(RoundedCornerShape(12.dp)).clickable { onOpenSaved(i) }.padding(horizontal = 4.dp, vertical = 12.dp),
                            fontSize = 15.sp,
                            color = colors.accent,
                        )
                    }
                }
            }
        }
    }
}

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
