package com.znaky.feature.learn

import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.znaky.core.designsystem.component.ButtonKind
import com.znaky.core.designsystem.component.LoadingBox
import com.znaky.core.designsystem.component.Pill
import com.znaky.core.designsystem.component.SearchField
import com.znaky.core.designsystem.component.SegmentedControl
import com.znaky.core.designsystem.component.TopBar
import com.znaky.core.designsystem.component.ZButton
import com.znaky.core.designsystem.component.ZSheet
import com.znaky.core.designsystem.theme.ZnakyTheme
import com.znaky.core.designsystem.theme.ZnakyType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

// «Знаки й сигнали» of the skipper course: annexes 4 and 5 of «Правила судноплавства на ВВШ». Names and purposes are
// copied word for word, the pictures are vector copies of the official ones (assets/water, tools/content/boat_course.py).

/** A picture (its size in dp), words, or a picture with its caption. */
@Serializable
internal data class WaterItem(val image: String? = null, val w: Int = 0, val h: Int = 0, val text: String = "")

@Serializable
internal data class WaterRow(val head: String, val cells: List<List<WaterItem>>)

/** The looks or the lights of a sign, laid out as in the table of the annex. */
@Serializable
internal data class WaterGrid(val title: String, val columns: List<String>, val rows: List<WaterRow>)

@Serializable
internal data class WaterSign(
    val id: String,
    /** As in the annex: «А.1», «01». */
    val index: String,
    val name: String,
    val about: String,
    val image: String,
    val w: Int,
    val h: Int,
    /** Whether the card opens with [image]; otherwise [looks] or [lights] show the sign, so that it is never drawn twice. */
    val top: Boolean,
    val looks: WaterGrid? = null,
    val lights: WaterGrid? = null,
    val notes: List<String> = emptyList(),
    /** Section of psvv.json and the place of the sign among its points. */
    val section: Int,
    val at: Int,
)

@Serializable
internal data class WaterSignGroup(val id: String, val title: String, val signs: List<WaterSign>)

@Serializable
private data class WaterSignBook(val groups: List<WaterSignGroup>)

internal val waterJson = Json { ignoreUnknownKeys = true }

internal fun parseWaterSigns(text: String): List<WaterSignGroup> = waterJson.decodeFromString(WaterSignBook.serializer(), text).groups

private fun Context.loadWaterSigns() = assets.open("water/signs.json").bufferedReader().use { parseWaterSigns(it.readText()) }

@Composable
internal fun rememberWaterSigns(): List<WaterSignGroup>? {
    val context = LocalContext.current
    val groups by produceState<List<WaterSignGroup>?>(null) { value = withContext(Dispatchers.IO) { context.loadWaterSigns() } }
    return groups
}

/** By the index («А.5», «а5») or by any word of the name or the purpose. */
internal fun WaterSign.matches(query: String): Boolean {
    val q = query.trim().lowercase()
    if (q.isEmpty()) return true
    val short = index.lowercase()
    return short.startsWith(q) || short.replace(".", "").startsWith(q) || name.lowercase().contains(q) || about.lowercase().contains(q)
}

@Composable
internal fun WaterSignsScreen(onBack: () -> Unit, onPlay: () -> Unit, onOpenPoint: (WaterSign) -> Unit) {
    val groups = rememberWaterSigns() ?: return LoadingBox()
    WaterSigns(groups, onBack, onPlay, onOpenPoint)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun WaterSigns(groups: List<WaterSignGroup>, onBack: () -> Unit, onPlay: () -> Unit, onOpenPoint: (WaterSign) -> Unit, startTab: Int = 0) {
    val c = ZnakyTheme.colors
    var tab by rememberSaveable { mutableIntStateOf(startTab) }
    var query by rememberSaveable { mutableStateOf("") }
    var opened by rememberSaveable { mutableStateOf<String?>(null) }
    // A search looks through both annexes.
    val shown = (if (query.isNotBlank()) groups else groups.filter { (it.id == "signals") == (tab == 0) })
        .map { it.copy(signs = it.signs.filter { s -> s.matches(query) }) }.filter { it.signs.isNotEmpty() }
    val columns = if (LocalDensity.current.fontScale >= 1.5f) 1 else 2
    LazyVerticalGrid(
        columns = GridCells.Fixed(columns),
        modifier = Modifier.fillMaxSize().background(c.background).statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 32.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item(key = "top", span = { GridItemSpan(maxLineSpan) }) {
            TopBar(onBack = onBack) { Pill("Назвати знак", icon = Icons.Rounded.Bolt, onClick = onPlay) }
        }
        item(key = "title", span = { GridItemSpan(maxLineSpan) }) {
            Column(Modifier.padding(horizontal = 4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Знаки й сигнали", style = ZnakyType.largeTitle, color = c.textPrimary, modifier = Modifier.semantics { heading() })
                Text("Правила судноплавства на ВВШ, додатки 4 і 5", style = ZnakyType.callout, color = c.textSecondary)
            }
        }
        item(key = "search", span = { GridItemSpan(maxLineSpan) }) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // The grid has the side padding of the screen already.
                SearchField(query, { query = it }, "Назва або номер знака", sidePadding = 0.dp)
                if (query.isBlank()) SegmentedControl(listOf("Сигнальні знаки", "Обстановка"), tab, { tab = it })
            }
        }
        if (shown.isEmpty()) item(key = "none", span = { GridItemSpan(maxLineSpan) }) {
            Text("Такого знака в додатках немає", style = ZnakyType.callout, color = c.textSecondary, modifier = Modifier.padding(8.dp))
        }
        shown.forEach { group ->
            if (query.isNotBlank() || tab == 1) item(key = "h:${group.id}", span = { GridItemSpan(maxLineSpan) }) {
                Text(
                    group.title.uppercase(), style = ZnakyType.footnote, color = c.textTertiary,
                    modifier = Modifier.padding(start = 6.dp, top = 6.dp).semantics { heading() },
                )
            }
            items(group.signs, key = { it.id }) { sign ->
                Column(
                    Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(c.surface)
                        .clickable(role = Role.Button, onClickLabel = "Відкрити знак") { opened = sign.id }
                        .padding(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    SignPicture(sign, "", Modifier.fillMaxWidth().height(110.dp))
                    Text(sign.index, style = ZnakyType.caption, color = c.textTertiary)
                    Text(sign.name, style = ZnakyType.footnote, color = c.textPrimary, textAlign = TextAlign.Center, minLines = 2)
                }
            }
        }
    }
    groups.flatMap { it.signs }.firstOrNull { it.id == opened }?.let { sign ->
        ZSheet(onDismiss = { opened = null }) { SignDetails(sign) { opened = null; onOpenPoint(sign) } }
    }
}

/** The sign, its purpose word for word, its lights and the remarks of the official table. The sheet scrolls it. */
@Composable
internal fun SignDetails(sign: WaterSign, onOpenPoint: () -> Unit) {
    val c = ZnakyTheme.colors
    Column(
        Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("${sign.index} · ${sign.name}", style = ZnakyType.title2, color = c.textPrimary, modifier = Modifier.semantics { heading() })
        if (sign.top) SignPicture(sign, "Знак ${sign.index}", Modifier.fillMaxWidth().height(170.dp))
        sign.looks?.let { SignGrid(it) }
        Text(sign.about, style = ZnakyType.body, color = c.textPrimary)
        sign.notes.forEach { Text(it, style = ZnakyType.callout, color = c.textSecondary) }
        sign.lights?.let { SignGrid(it) }
        Text(
            "Правила судноплавства на ВВШ, додаток ${sign.section - ANNEX_BASE}", style = ZnakyType.footnote, color = c.textSecondary,
        )
        ZButton("Відкрити пункт", onClick = onOpenPoint, kind = ButtonKind.Tinted, modifier = Modifier.fillMaxWidth())
    }
}

/** Titles and captions in the colours of the theme, the pictures on white as printed. */
@Composable
internal fun SignGrid(grid: WaterGrid) {
    val c = ZnakyTheme.colors
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(c.background).padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (grid.title.isNotEmpty()) {
            Text(grid.title, style = ZnakyType.footnote, color = c.textSecondary, modifier = Modifier.semantics { heading() })
        }
        if (grid.columns.isNotEmpty()) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            grid.columns.forEach {
                Text(it, style = ZnakyType.caption, color = c.textSecondary, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
            }
        }
        grid.rows.forEach { row ->
            if (row.head.isNotEmpty()) {
                Text(row.head, style = ZnakyType.footnote, color = c.textPrimary, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            }
            val pictures = row.cells.any { cell -> cell.any { it.image != null } }
            Row(
                if (pictures) Modifier.clip(RoundedCornerShape(10.dp)).background(Color.White).padding(8.dp) else Modifier,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = if (pictures) Alignment.CenterVertically else Alignment.Top,
            ) {
                row.cells.forEach { SignCell(it, if (pictures) Color(0xFF1C1C1E) else c.textPrimary, Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun SignCell(items: List<WaterItem>, color: Color, modifier: Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        items.forEach { item ->
            item.image?.let {
                WaterPicture(it, "", Modifier.widthIn(max = item.w.dp).fillMaxWidth().aspectRatio(item.w.toFloat() / item.h))
            }
            if (item.text.isNotEmpty()) {
                Text(item.text, style = ZnakyType.footnote, color = color, textAlign = TextAlign.Center)
            }
        }
    }
}

/** Annex 1 is section 9 of the book. */
private const val ANNEX_BASE = 8

/** On white in both themes, as printed. */
@Composable
internal fun SignPicture(sign: WaterSign, description: String, modifier: Modifier = Modifier) {
    Box(modifier.clip(RoundedCornerShape(14.dp)).background(Color.White).padding(10.dp), contentAlignment = Alignment.Center) {
        WaterPicture(sign.image, description, Modifier.aspectRatio(sign.w.toFloat() / sign.h, matchHeightConstraintsFirst = sign.w < sign.h * 1.4f))
    }
}

/** Keeps its place while the picture is being read. */
@Composable
internal fun WaterPicture(src: String, description: String, modifier: Modifier) {
    val context = LocalContext.current
    val bitmap by produceState<ImageBitmap?>(null, src) {
        value = withContext(Dispatchers.IO) { runCatching { context.assets.open(src).use { BitmapFactory.decodeStream(it)?.asImageBitmap() } }.getOrNull() }
    }
    Box(modifier) {
        bitmap?.let {
            Image(
                it, contentDescription = description.ifEmpty { null }, contentScale = ContentScale.Fit, filterQuality = FilterQuality.High,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}
