package com.znaky.feature.car

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.runtime.key
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.material3.TextButton
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp
import kotlinx.serialization.builtins.ListSerializer
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.znaky.core.designsystem.component.LoadingBox
import com.znaky.core.designsystem.component.SegmentedControl
import com.znaky.core.designsystem.component.TopBar
import com.znaky.core.designsystem.theme.ZnakyTheme
import com.znaky.core.designsystem.theme.ZnakyType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlin.math.hypot

@Serializable
internal data class AnatomyPart(
    val name: String,
    val color: Long,
    val tag: String = "",
    val kid: String = "",
    val how: List<String> = emptyList(),
    val facts: List<List<String>> = emptyList(),
    val check: List<String> = emptyList(),
    val exam: String = "",
) {
    /** The colour as ARGB (the asset stores 0xRRGGBB). */
    val argb: Long get() = 0xFF000000 or color
}

@Serializable
internal data class AnatomyKind(val title: String, val lead: String, val parts: List<String>)

@Serializable
internal data class AnatomyData(val kinds: Map<String, AnatomyKind>, val parts: Map<String, AnatomyPart>)

private val json = Json { ignoreUnknownKeys = true }

private val Kinds = listOf("ice", "ev", "moto", "boat")

/** Vehicle parts from the asset; null while they load. */
@Composable
internal fun rememberAnatomyData(): AnatomyData? {
    val context = LocalContext.current
    val data by produceState<AnatomyData?>(null) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                context.assets.open("anatomy/parts.json").bufferedReader().use { json.decodeFromString(AnatomyData.serializer(), it.readText()) }
            }.getOrNull()
        }
    }
    return data
}

@Composable
internal fun AnatomyScreen(startKind: String, startFullscreen: Boolean = false, onBack: () -> Unit, onOpenLessons: (kind: String) -> Unit) {
    val context = LocalContext.current
    val data = rememberAnatomyData()
    val c = ZnakyTheme.colors
    var kindIndex by rememberSaveable { mutableIntStateOf(Kinds.indexOf(startKind).coerceAtLeast(0)) }
    var query by rememberSaveable(kindIndex) { mutableStateOf("") }
    var selected by rememberSaveable(kindIndex) { mutableStateOf<String?>(null) }
    var full by rememberSaveable { mutableStateOf(startFullscreen) }
    var direct by rememberSaveable { mutableStateOf(startFullscreen) }
    var studying by rememberSaveable { mutableStateOf(false) }
    var viewIndex by rememberSaveable { mutableIntStateOf(1) }
    val d = data
    val kindKey = Kinds[kindIndex]
    if (d != null && full) {
        val exitViewer: () -> Unit = { if (direct) onBack() else full = false }
        BackHandler(onBack = exitViewer)
        key(kindKey) {
            VehicleExplorer(kindKey, d, selected, onClose = exitViewer) {
                direct = false
                query = ""
                selected = it
                studying = true
                viewIndex = 1
                full = false
            }
        }
        return
    }
    if (d != null && studying && selected != null) {
        BackHandler { studying = false }
        PartLesson(kindKey, d, requireNotNull(selected)) { studying = false }
        return
    }
    Column(Modifier.fillMaxSize().background(c.background).statusBarsPadding().navigationBarsPadding()) {
        TopBar(onBack = onBack) {
            TextButton(onClick = { full = true }) {
                Text("На весь екран · 3D", color = c.primary)
            }
        }
        if (d == null) {
            LoadingBox()
            return@Column
        }
        val info = d.kinds.getValue(kindKey)
        val ids = info.parts.filter { it in d.parts }
        val visible = ids.filter { id ->
            val part = d.parts.getValue(id)
            query.isBlank() || part.name.contains(query.trim(), ignoreCase = true) ||
                part.kid.contains(query.trim(), ignoreCase = true)
        }
        val prefs = remember(context) { context.getSharedPreferences("anatomy_steps", android.content.Context.MODE_PRIVATE) }
        val completed = ids.count { prefs.getBoolean("$kindKey.$it.done", false) }
        val listState = key(kindKey) { rememberLazyListState() }
        LaunchedEffect(kindKey, selected, query) {
            val i = visible.indexOf(selected)
            if (i >= 0) listState.animateScrollToItem(HEADER_ITEMS + i) else listState.scrollToItem(0)
        }
        Text(when (Kinds[kindIndex]) { "moto" -> "Будова мотоцикла"; "boat" -> "Будова катера"; "ev" -> "Будова електромобіля"; else -> "Будова авто" }, style = ZnakyType.title2, color = c.textPrimary, modifier = Modifier.padding(horizontal = 20.dp))
        SegmentedControl(
            listOf("Авто", "Електро", "Мото", "Човен"),
            selectedIndex = kindIndex,
            onSelect = { kindIndex = it },
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
        )
        // The model stays pinned while the list of parts scrolls under it.
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            key(kindKey, viewIndex) { ModelView(kindKey, selected, viewIndex, onSelect = { query = ""; selected = if (selected == it) null else it }) }
        }
        SegmentedControl(
            listOf("Зовні", "Розріз", "Схема"),
            selectedIndex = viewIndex,
            onSelect = { viewIndex = it },
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
        )
        LazyColumn(
            Modifier.fillMaxSize(),
            state = listState,
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "lead") {
                Text("Вивчено $completed із ${ids.size}", style = ZnakyType.bodyStrong, color = c.primary, modifier = Modifier.padding(horizontal = 20.dp))
                Box(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp)
                    .height(5.dp).clip(CircleShape).background(c.surfaceMuted)) {
                    Box(Modifier.fillMaxWidth(completed.toFloat() / ids.size.coerceAtLeast(1))
                        .height(5.dp).clip(CircleShape).background(c.primary))
                }
                androidx.compose.material3.OutlinedTextField(
                    value = query, onValueChange = { query = it; selected = null },
                    placeholder = { Text("Знайти деталь", color = c.textSecondary) },
                    textStyle = ZnakyType.bodyStrong.copy(color = c.textPrimary),
                    singleLine = true, shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                    trailingIcon = if (query.isEmpty()) null else { { TextButton(onClick = { query = "" }) { Text("Стерти") } } },
                )
                if (visible.isEmpty()) Text("Деталей не знайдено", color = c.textSecondary, modifier = Modifier.padding(horizontal = 20.dp))

            }
            itemsIndexed(visible, key = { _, id -> "$kindKey-$id" }) { i, id ->
                val part = d.parts.getValue(id)
                PartRow(
                    number = ids.indexOf(id) + 1,
                    part = part,
                    expanded = selected == id,
                    first = i == 0,
                    last = i == visible.lastIndex,
                    onStudy = { studying = true },
                    onClick = {
                        selected = if (selected == id) null else id
                        if (selected != null) viewIndex = 1
                    },
                )
            }
            item(key = "lessons") {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(c.primaryTint)
                        .clickable { onOpenLessons(kindKey) }
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(Icons.Rounded.School, contentDescription = null, tint = c.link)
                    Text(when (kindKey) { "moto" -> "Курс «Мотоцикл»: екіпірування, швидкість, пасажир"; "boat" -> "Курс «Судноводій»: правила плавання і безпека"; else -> "3D-уроки: як працюють двигун, гальма і батарея" }, style = ZnakyType.bodyStrong, color = c.onPrimaryTint, modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

/** Items above the part list in the LazyColumn: the lead. */
private const val HEADER_ITEMS = 1

/** One numbered badge of a schematic: where the part is ([ax], [ay]) and where its badge sits, in 0…1 of the picture. */
@Serializable
internal data class SchemaBadge(val id: String, val n: Int, val hue: String, val ax: Float, val ay: Float, val bx: Float, val by: Float)

private val Looks = listOf("out", "xr", "sch")

/**
 * A flat schematic of the vehicle for the chosen view (Зовні: side, Наскрізь: side see-through, Схема: from above).
 * Numbers sit in a row above and below the picture with thin leaders to their parts, so they never overlap.
 * Tapping a number (or the part's dot) selects that part; the other numbers fade.
 */
@Composable
internal fun ModelView(kindKey: String, selected: String?, viewIndex: Int, onSelect: ((String) -> Unit)?) {
    val c = ZnakyTheme.colors
    val context = LocalContext.current
    val handleTap by rememberUpdatedState(onSelect)
    val availableHeight = LocalConfiguration.current.screenHeightDp
    val look = Looks[viewIndex.coerceIn(0, 2)]
    val image = rememberAssetImage("anatomy/schema/${kindKey}_${look}_${if (c.isDark) "dark" else "light"}.webp")
    val badges by produceState(emptyList<SchemaBadge>(), kindKey, look) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                context.assets.open("anatomy/schema/${kindKey}_$look.json").bufferedReader().use { json.decodeFromString(ListSerializer(SchemaBadge.serializer()), it.readText()) }
            }.getOrDefault(emptyList())
        }
    }
    val measurer = rememberTextMeasurer()
    val card = if (c.isDark) Color(0xFF222428) else Color(0xFFFFFDFA)
    val line = if (c.isDark) Color(0xFFA9ACB3) else Color(0xFF655C54)
    Box(
        Modifier
            .heightIn(max = (availableHeight * (if (availableHeight < 500) 0.22f else 0.35f)).dp)
            .aspectRatio(1.2f)
            .clip(RoundedCornerShape(26.dp))
            .background(SchemaArt.card(c.isDark))
            .semantics { contentDescription = if (onSelect == null) "Схема з виділеною деталлю" else "Дотик до точки або вибір зі списку відкриває деталь." }
            .pointerInput(badges, selected) {
                detectTapGestures { pos ->
                    val reach = 24.dp.toPx()
                    badges.minByOrNull { b ->
                        minOf(if (b.id != selected) Float.MAX_VALUE else hypot(b.bx * size.width - pos.x, b.by * size.height - pos.y), hypot(b.ax * size.width - pos.x, b.ay * size.height - pos.y))
                    }?.takeIf { b ->
                        minOf(if (b.id != selected) Float.MAX_VALUE else hypot(b.bx * size.width - pos.x, b.by * size.height - pos.y), hypot(b.ax * size.width - pos.x, b.ay * size.height - pos.y)) < reach
                    }?.let { handleTap?.invoke(it.id) }
                }
            },
    ) {
        image?.let { Image(it, contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Fit) }
        Canvas(Modifier.fillMaxSize()) {
            val r = 9.5.dp.toPx()
            val style = TextStyle(fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White)
            // Selected last, so its leader and badge lie on top.
            badges.sortedBy { it.id == selected }.forEach { b ->
                val on = b.id == selected
                if (!on) {
                    val pos = Offset(b.ax * size.width, b.ay * size.height)
                    if (selected == null) {
                        drawCircle(card, 4.dp.toPx(), pos)
                        drawCircle(c.primary, 2.6.dp.toPx(), pos)
                    }
                    return@forEach
                }
                val alpha = 1f
                val hue = if (on) c.accent else SchemaArt.hue(b.hue, c.isDark)
                val a = Offset(b.ax * size.width, b.ay * size.height)
                val p = Offset(b.bx * size.width, b.by * size.height)
                val mid = (a.y + p.y) / 2
                val path = Path().apply { moveTo(p.x, p.y); lineTo(p.x, mid); lineTo(a.x, mid); lineTo(a.x, a.y) }
                drawPath(path, if (on) hue else line.copy(alpha = 0.6f * alpha), style = Stroke(if (on) 1.6.dp.toPx() else 1.dp.toPx()))
                drawCircle(card.copy(alpha = alpha), 3.8.dp.toPx(), a)
                drawCircle(hue.copy(alpha = alpha), 2.6.dp.toPx(), a)
                val rr = if (on) r * 1.25f else r
                drawCircle(card.copy(alpha = alpha), rr + 2.dp.toPx(), p)
                drawCircle(hue.copy(alpha = alpha), rr, p)
                val t = measurer.measure("${b.n}", style)
                drawText(t, color = Color.White.copy(alpha = alpha), topLeft = Offset(p.x - t.size.width / 2f, p.y - t.size.height / 2f))
            }
        }
    }
}

@Composable
private fun PartRow(number: Int, part: AnatomyPart, expanded: Boolean, first: Boolean, last: Boolean, onStudy: () -> Unit, onClick: () -> Unit) {
    val c = ZnakyTheme.colors
    val top = if (first) 20.dp else 0.dp
    val bottom = if (last) 20.dp else 0.dp
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(topStart = top, topEnd = top, bottomStart = bottom, bottomEnd = bottom))
            .background(if (expanded) c.primaryTint else c.surface)
            .clickable(onClick = onClick),
    ) {
        if (!first) HorizontalDivider(Modifier.padding(start = 52.dp), thickness = 1.dp, color = c.separator)
        Row(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.size(26.dp).clip(CircleShape).background(if (expanded) c.accent else c.primary), contentAlignment = Alignment.Center) {
                Text("$number", style = ZnakyType.footnote, color = c.onPrimary)
            }
            Text(
                buildAnnotatedString {
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = c.textPrimary)) { append(part.name) }
                    if (expanded) append(" — ${part.kid}")
                },
                style = ZnakyType.subhead,
                color = c.textSecondary,
                modifier = Modifier.weight(1f),
            )
        }
        if (expanded) {
            TextButton(onClick = onStudy, modifier = Modifier.padding(start = 42.dp)) {
                Text("Як це працює · Мініурок", color = c.primary)
            }
            PartDetails(part)
        }
    }
}

@Composable
private fun PartDetails(part: AnatomyPart) {
    val c = ZnakyTheme.colors
    Column(Modifier.padding(start = 52.dp, end = 14.dp, bottom = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (part.facts.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                part.facts.chunked(2).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        row.forEach { f ->
                            Column(Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(c.surface).padding(8.dp)) {
                                Text(f.getOrElse(0) { "" }, style = ZnakyType.headline, color = c.textPrimary)
                                Text(f.getOrElse(1) { "" }, style = ZnakyType.caption.copy(fontWeight = FontWeight.Normal), color = c.textSecondary)
                            }
                        }
                        if (row.size == 1) Box(Modifier.weight(1f))
                    }
                }
            }
        }
        if (part.how.isNotEmpty()) {
            Text("ЯК ПРАЦЮЄ", style = ZnakyType.caption, color = c.textTertiary)
            part.how.forEachIndexed { i, step ->
                Text("${i + 1}. $step", style = ZnakyType.subhead, color = c.textPrimary)
            }
        }
        if (part.check.isNotEmpty()) {
            Text("ЩО ПЕРЕВІРЯТИ", style = ZnakyType.caption, color = c.textTertiary)
            part.check.forEach { Text("• $it", style = ZnakyType.subhead, color = c.textPrimary) }
        }
        if (part.exam.isNotBlank()) {
            Text(
                "На іспиті: ${part.exam}",
                style = ZnakyType.subhead,
                color = c.onAccentTint,
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(c.accentTint).padding(10.dp),
            )
        }
    }
}
