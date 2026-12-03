package com.znaky.feature.learn

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBackIos
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.TextFields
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
    /** 0 paper, 1 sepia, 2 night, -1 follow the system. */
    var theme by mutableIntStateOf(p.getInt("theme", -1))
    var serif by mutableStateOf(p.getBoolean("serif", true))
    var marks by mutableStateOf(p.getStringSet("marks", emptySet()).orEmpty().toSet())

    fun save() { p.edit().putFloat("size", size).putInt("theme", theme).putBoolean("serif", serif).putStringSet("marks", marks).apply() }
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
    var chrome by remember { mutableStateOf(true) }
    var panel by remember { mutableStateOf(false) }
    val dark = com.znaky.core.designsystem.theme.ZnakyTheme.colors.isDark
    val colors = when (if (prefs.theme == -1) (if (dark) 2 else 0) else prefs.theme) { 1 -> Sepia; 2 -> Night; else -> Paper }
    val family = if (prefs.serif) FontFamily.Serif else FontFamily.SansSerif
    LaunchedEffect(pager.currentPage) { prefs.rememberPage(key, pager.currentPage) }
    DisposableEffect(Unit) { onDispose { prefs.save() } }
    val page = pager.currentPage
    val mark = "$key:$page"
    val minutes = ((points.drop(page).sumOf { p -> p.blocks.sumOf { it.length } }) / 900).coerceAtLeast(1)

    Box(Modifier.fillMaxSize().background(colors.bg)) {
        HorizontalPager(pager, Modifier.fillMaxSize()) { i ->
            val p = points[i]
            Column(
                Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState())
                    .padding(horizontal = 28.dp).padding(top = 72.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                if (i == 0) Text(s.title, style = TextStyle(fontFamily = family, fontWeight = FontWeight.Bold, fontSize = (26 * prefs.size).sp, lineHeight = (32 * prefs.size).sp), color = colors.text)
                p.heading?.let { Text(it, style = TextStyle(fontFamily = family, fontWeight = FontWeight.SemiBold, fontSize = (20 * prefs.size).sp), color = colors.text) }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (!p.note) Text("п. ${p.label}", style = TextStyle(fontWeight = FontWeight.Bold, fontSize = 12.sp), color = colors.accent)
                    val on = narrator.playing && narrator.current == p.label
                    Box(
                        Modifier.size(44.dp).clip(CircleShape).clickable(role = Role.Button, onClickLabel = if (on) "Зупинити озвучення" else "Слухати пункт") { narrator.toggle(p.spokenLines(), p.label) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            if (on) rememberVectorPainter(Icons.Rounded.Stop) else painterResource(DsR.drawable.ph_speaker_high),
                            contentDescription = null, tint = if (on) colors.accent else colors.muted, modifier = Modifier.size(20.dp),
                        )
                    }
                }
                p.blocks.forEach { b ->
                    val style = TextStyle(fontFamily = family, fontSize = (18 * prefs.size).sp, lineHeight = (30 * prefs.size).sp, color = colors.text)
                    when (b.t) {
                        "li" -> Text("${b.mark.orEmpty()} ${b.text}", style = style)
                        "table" -> b.rows.forEach { r -> Text(r.joinToString("  ·  "), style = style.copy(fontSize = (15 * prefs.size).sp, lineHeight = (22 * prefs.size).sp)) }
                        else -> Text(b.text, style = if (b.t == "note") style.copy(color = colors.muted) else style)
                    }
                }
            }
        }
        // Tap zones: edges turn pages, the middle shows or hides the menu.
        Row(Modifier.fillMaxSize()) {
            val none = remember { MutableInteractionSource() }
            Box(Modifier.width(72.dp).fillMaxHeight().clickable(none, null) { scope.launch { pager.animateScrollToPage((page - 1).coerceAtLeast(0)) } })
            Box(Modifier.weight(1f).fillMaxHeight().clickable(none, null) { chrome = !chrome; if (!chrome) panel = false })
            Box(Modifier.width(72.dp).fillMaxHeight().clickable(none, null) { scope.launch { pager.animateScrollToPage((page + 1).coerceAtMost(points.lastIndex)) } })
        }
        AnimatedVisibility(chrome, Modifier.align(Alignment.TopCenter), enter = fadeIn(), exit = fadeOut()) {
            Row(Modifier.fillMaxWidth().background(colors.panel).statusBarsPadding().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                ReaderIcon(rememberVectorPainter(Icons.AutoMirrored.Rounded.ArrowBackIos), "Назад", colors.accent, onBack)
                Text("Розділ ${book?.sectionNumber(s.n)} · ${s.title}", Modifier.weight(1f).padding(horizontal = 4.dp), style = TextStyle(fontSize = 13.sp), color = colors.muted, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                val has = mark in prefs.marks
                ReaderIcon(rememberVectorPainter(if (has) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder), if (has) "Прибрати закладку" else "Додати закладку", colors.accent) {
                    prefs.marks = if (has) prefs.marks - mark else prefs.marks + mark; prefs.save()
                }
                ReaderIcon(rememberVectorPainter(Icons.Rounded.TextFields), "Вигляд тексту", colors.accent) { panel = !panel }
            }
        }
        Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth()) {
            AnimatedVisibility(panel && chrome, enter = fadeIn(), exit = fadeOut()) {
                Column(Modifier.padding(12.dp).clip(RoundedCornerShape(22.dp)).background(colors.panel).padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("A", fontSize = 13.sp, color = colors.text)
                        Slider(
                            value = prefs.size, onValueChange = { prefs.size = it }, onValueChangeFinished = { prefs.save() }, valueRange = 0.85f..1.6f,
                            modifier = Modifier.weight(1f),
                            colors = SliderDefaults.colors(thumbColor = colors.accent, activeTrackColor = colors.accent, inactiveTrackColor = colors.muted.copy(alpha = 0.35f)),
                        )
                        Text("A", fontSize = 24.sp, color = colors.text)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(Triple("Папір", 0, Paper), Triple("Сепія", 1, Sepia), Triple("Ніч", 2, Night)).forEach { (name, id, c) ->
                            val on = colors === c
                            Box(
                                Modifier.weight(1f).heightIn(min = 48.dp).clip(RoundedCornerShape(14.dp)).background(c.bg)
                                    .clickable(role = Role.RadioButton) { prefs.theme = id; prefs.save() },
                                contentAlignment = Alignment.Center,
                            ) { Text(name + if (on) " ✓" else "", color = c.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold) }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("З засічками" to true, "Без засічок" to false).forEach { (name, v) ->
                            val on = prefs.serif == v
                            Box(
                                Modifier.weight(1f).heightIn(min = 48.dp).clip(RoundedCornerShape(14.dp)).background(if (on) colors.accent else colors.muted.copy(alpha = 0.15f))
                                    .clickable(role = Role.RadioButton) { prefs.serif = v; prefs.save() },
                                contentAlignment = Alignment.Center,
                            ) { Text(name, fontSize = 13.sp, color = if (on) colors.bg else colors.text, fontFamily = if (v) FontFamily.Serif else FontFamily.SansSerif) }
                        }
                    }
                }
            }
            Column(Modifier.fillMaxWidth().background(colors.bg).navigationBarsPadding().padding(horizontal = 28.dp, vertical = 10.dp)) {
                Box(Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(2.dp)).background(colors.panel)) {
                    Box(Modifier.fillMaxWidth((page + 1f) / points.size).fillMaxHeight().background(colors.accent))
                }
                Text("стор. ${page + 1} з ${points.size} · ~$minutes хв до кінця", Modifier.padding(top = 6.dp), style = TextStyle(fontSize = 11.5.sp), color = colors.muted)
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
