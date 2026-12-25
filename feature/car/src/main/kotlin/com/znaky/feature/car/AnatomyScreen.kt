package com.znaky.feature.car

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.znaky.core.designsystem.R as DsR
import com.znaky.core.designsystem.component.LoadingBox
import com.znaky.core.designsystem.component.RuleTarget
import com.znaky.core.designsystem.theme.ZnakyTheme
import com.znaky.core.designsystem.theme.ZnakyType

private val Kinds = listOf("ice", "ev", "moto", "boat")
private val Views = listOf("Зовні", "Розріз", "Схема")

/** «Розріз»: the view that shows almost every part. */
private const val CUTAWAY = 1

/**
 * «Будова»: the schematic on top, everything else in a sheet over it. Without a choice the sheet holds the search and the
 * list of parts, with one it is the same [PartSheet] as in the full-screen 3D viewer.
 */
@Composable
internal fun AnatomyScreen(
    startKind: String, startFullscreen: Boolean = false, onBack: () -> Unit,
    onOpenLessons: (kind: String) -> Unit, onOpenTheory: (RuleTarget) -> Unit = {},
) {
    val data = rememberAnatomyData()
    val look = if (ZnakyTheme.colors.isDark) DarkLook else LightLook
    var kindIndex by rememberSaveable { mutableIntStateOf(Kinds.indexOf(startKind).coerceAtLeast(0)) }
    var query by rememberSaveable(kindIndex) { mutableStateOf("") }
    var selected by rememberSaveable(kindIndex) { mutableStateOf<String?>(null) }
    var stop by rememberSaveable { mutableStateOf(SheetStop.Half) }
    var full by rememberSaveable { mutableStateOf(startFullscreen) }
    var direct by rememberSaveable { mutableStateOf(startFullscreen) }
    var studying by rememberSaveable { mutableStateOf(false) }
    var viewIndex by rememberSaveable { mutableIntStateOf(CUTAWAY) }
    val kindKey = Kinds[kindIndex]
    if (data != null && full) {
        val exitViewer: () -> Unit = { if (direct) onBack() else full = false }
        BackHandler(onBack = exitViewer)
        VehicleExplorer(kindKey, data, selected, onClose = exitViewer, onOpenTheory = onOpenTheory) {
            direct = false
            query = ""
            selected = it
            stop = SheetStop.Half
            studying = true
            viewIndex = CUTAWAY
            full = false
        }
        return
    }
    if (data != null && studying && selected != null) {
        BackHandler { studying = false }
        PartLesson(kindKey, data, requireNotNull(selected), onOpenTheory) { studying = false }
        return
    }
    BackHandler(enabled = selected != null) {
        if (stop == SheetStop.Full) stop = SheetStop.Half else selected = null
    }
    var covered by remember { mutableStateOf(0.dp) }
    Box(Modifier.fillMaxSize().background(look.stage)) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding()) {
            Header(
                titles = data?.let { d -> Kinds.map { d.kinds.getValue(it).title } }.orEmpty(), current = kindIndex, look = look, onBack = onBack,
                onKind = { kindIndex = it }, on3D = { full = true },
            )
            if (data == null) {
                LoadingBox()
                return@Column
            }
            val ids = remember(kindKey) { data.kinds.getValue(kindKey).parts.filter { it in data.parts } }
            val part = selected?.let { data.parts[it] }
            // The outside view hides most parts, so a choice by name or by the arrows opens the cutaway.
            fun pick(id: String) {
                selected = id
                if (viewIndex == 0) viewIndex = CUTAWAY
            }
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().clipToBounds()) {
                SchemaStage(
                    kindKey, selected, viewIndex, part?.name,
                    Modifier.fillMaxSize().padding(top = 58.dp, bottom = (covered - 20.dp).coerceIn(0.dp, maxHeight - 118.dp)),
                ) {
                    if (selected == null) stop = SheetStop.Half
                    selected = it
                }
                ViewSwitch(viewIndex, look) { viewIndex = it }
                if (selected == null || part == null) {
                    PartsSheet(kindKey, data, ids, query, look, onQuery = { query = it }, onOpenLessons = { onOpenLessons(kindKey) }, onRest = { covered = it }) {
                        stop = SheetStop.Half
                        pick(it)
                    }
                } else {
                    val index = ids.indexOf(selected)
                    PartSheet(
                        part = part, index = index, count = ids.size, look = look, stop = stop, onStop = { stop = it },
                        onStep = { pick(ids[(index + it).coerceIn(0, ids.lastIndex)]) },
                        onList = { selected = null },
                        onLesson = { studying = true },
                        onRest = { covered = it },
                        quotes = data.quotes(ids[index]), onOpenTheory = onOpenTheory, lessonFirst = true,
                    )
                }
            }
        }
        // The system bar area continues the sheet.
        Spacer(Modifier.align(Alignment.BottomCenter).fillMaxWidth().windowInsetsBottomHeight(WindowInsets.navigationBars).background(look.panel))
    }
}

/** Back, the vehicle (a tap on its name opens the choice of four) and the full-screen 3D model. */
@Composable
private fun Header(titles: List<String>, current: Int, look: ExplorerLook, onBack: () -> Unit, onKind: (Int) -> Unit, on3D: () -> Unit) {
    var open by remember { mutableStateOf(false) }
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack) {
            Box(Modifier.size(40.dp).background(look.panel, CircleShape), contentAlignment = Alignment.Center) {
                Icon(painterResource(DsR.drawable.ph_caret_left), "Назад", tint = look.ink, modifier = Modifier.size(21.dp))
            }
        }
        Box(Modifier.weight(1f)) {
            Row(
                Modifier.clip(RoundedCornerShape(14.dp)).clickable(role = Role.DropdownList, onClickLabel = "Вибрати транспорт") { open = true }
                    .heightIn(min = 48.dp).padding(horizontal = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(titles.getOrElse(current) { "" }, style = ZnakyType.headline, color = look.ink, modifier = Modifier.weight(1f, fill = false).semantics { heading() })
                if (titles.isNotEmpty()) Icon(painterResource(DsR.drawable.ph_caret_down), null, tint = look.ink, modifier = Modifier.size(16.dp))
            }
            DropdownMenu(expanded = open, onDismissRequest = { open = false }, shape = RoundedCornerShape(18.dp), containerColor = look.panel) {
                titles.forEachIndexed { i, title ->
                    DropdownMenuItem(
                        text = { Text(title, style = ZnakyType.callout, fontWeight = if (i == current) FontWeight.Bold else FontWeight.Medium, color = if (i == current) look.onTint else look.ink) },
                        trailingIcon = if (i == current) ({ Icon(painterResource(DsR.drawable.ph_check), "Вибрано", tint = look.onTint, modifier = Modifier.size(18.dp)) }) else null,
                        onClick = {
                            open = false
                            onKind(i)
                        },
                    )
                }
            }
        }
        Surface(onClick = on3D, shape = CircleShape, color = look.panel, contentColor = look.ink) {
            Row(
                Modifier.heightIn(min = 48.dp).padding(horizontal = 16.dp).semantics(mergeDescendants = true) { contentDescription = "3D-модель на весь екран" },
                horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(painterResource(DsR.drawable.ph_arrows_out_simple), null, Modifier.size(17.dp))
                Text("3D", style = ZnakyType.callout, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun ViewSwitch(current: Int, look: ExplorerLook, onSelect: (Int) -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp).background(look.panel, CircleShape).padding(horizontal = 4.dp).selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Views.forEachIndexed { i, name ->
            Box(
                Modifier.weight(1f).heightIn(min = 48.dp).selectable(selected = i == current, role = Role.Tab, onClick = { onSelect(i) })
                    .padding(vertical = 4.dp).background(if (i == current) look.accent else Color.Transparent, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(name, style = ZnakyType.callout, fontWeight = FontWeight.SemiBold, color = if (i == current) look.onAccent else look.muted, modifier = Modifier.padding(vertical = 8.dp))
            }
        }
    }
}

/** Search and all parts by name. It grows to the full height for typing and scrolling; the handle and a drag bring it back. */
@Composable
private fun BoxWithConstraintsScope.PartsSheet(
    kind: String, data: AnatomyData, ids: List<String>, query: String, look: ExplorerLook,
    onQuery: (String) -> Unit, onOpenLessons: () -> Unit, onRest: (Dp) -> Unit, onPick: (String) -> Unit,
) {
    val context = LocalContext.current
    val focus = LocalFocusManager.current
    var tall by rememberSaveable(kind) { mutableStateOf(false) }
    val rest = maxHeight * 0.5f
    val height by animateDpAsState(if (tall) maxHeight - 8.dp else rest, label = "parts-sheet")
    val list = rememberLazyListState()
    val found = remember(ids, query) {
        val q = query.trim()
        ids.filter { id -> data.parts.getValue(id).let { q.isEmpty() || it.name.contains(q, ignoreCase = true) || it.kid.contains(q, ignoreCase = true) } }
    }
    val done = remember(kind) {
        val prefs = context.getSharedPreferences("anatomy_steps", Context.MODE_PRIVATE)
        ids.filterTo(HashSet()) { prefs.getBoolean("$kind.$it.done", false) }
    }
    fun fold() {
        focus.clearFocus()
        tall = false
    }
    BackHandler(enabled = tall) { fold() }
    // The keyboard shrinks the space, but the schematic behind the raised sheet stays where it was.
    LaunchedEffect(rest, tall) { if (!tall) onRest(rest) }
    LaunchedEffect(list) { snapshotFlow { list.isScrollInProgress && list.canScrollBackward }.collect { if (it) tall = true } }
    LaunchedEffect(query) { list.scrollToItem(0) }
    LaunchedEffect(tall) { if (!tall) list.scrollToItem(0) }
    Column(
        Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(height)
            .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)).background(look.panel)
            .pointerInput(Unit) {}, // Taps between the rows must not reach the schematic underneath.
    ) {
        Column(
            Modifier.fillMaxWidth().draggable(
                rememberDraggableState { }, Orientation.Vertical,
                onDragStopped = { velocity -> if (velocity < 0f) tall = true else if (velocity > 0f) fold() },
            ),
        ) {
            Box(
                Modifier.fillMaxWidth().clickable(onClickLabel = if (tall) "Згорнути список" else "Розгорнути список") { if (tall) fold() else tall = true }
                    .padding(top = 8.dp, bottom = 10.dp),
                contentAlignment = Alignment.Center,
            ) { Box(Modifier.size(36.dp, 4.dp).background(look.line, CircleShape)) }
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 18.dp).background(look.tint.copy(alpha = 0.6f), CircleShape).padding(start = 16.dp, end = 4.dp).height(48.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(painterResource(DsR.drawable.ph_magnifying_glass), null, tint = look.muted, modifier = Modifier.size(19.dp))
                Box(Modifier.weight(1f)) {
                    if (query.isEmpty()) Text("Знайти деталь", style = ZnakyType.callout, color = look.muted)
                    BasicTextField(
                        value = query, onValueChange = onQuery, singleLine = true,
                        textStyle = ZnakyType.callout.copy(color = look.ink), cursorBrush = SolidColor(look.accent),
                        modifier = Modifier.fillMaxWidth().onFocusChanged { if (it.isFocused) tall = true }.semantics { contentDescription = "Знайти деталь" },
                    )
                }
                if (query.isNotEmpty()) IconButton(onClick = { onQuery("") }) {
                    Icon(painterResource(DsR.drawable.ph_x), "Стерти", tint = look.muted, modifier = Modifier.size(17.dp))
                }
            }
            Row(Modifier.padding(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(if (query.isBlank()) "Усі деталі" else "Знайдено: ${found.size}", style = ZnakyType.headline, color = look.ink, modifier = Modifier.weight(1f).semantics { heading() })
                Text("Вивчено ${done.size} із ${ids.size}", style = ZnakyType.footnote, color = look.muted)
            }
        }
        LazyColumn(Modifier.weight(1f).fillMaxWidth(), state = list, contentPadding = PaddingValues(start = 18.dp, end = 18.dp, bottom = 18.dp)) {
            if (found.isEmpty()) item(key = "none") {
                Text("Деталей не знайдено", style = ZnakyType.callout, color = look.muted, modifier = Modifier.padding(vertical = 14.dp))
            }
            items(found, key = { it }) { id ->
                HorizontalDivider(color = look.line)
                Row(
                    Modifier.fillMaxWidth().clickable(role = Role.Button) {
                        focus.clearFocus()
                        onPick(id)
                    }.heightIn(min = 50.dp).padding(vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(data.parts.getValue(id).name, style = ZnakyType.callout, fontWeight = FontWeight.Medium, color = look.ink, modifier = Modifier.weight(1f))
                    if (id in done) Icon(painterResource(DsR.drawable.ph_check), "Вивчено", tint = look.onTint, modifier = Modifier.size(17.dp))
                    Icon(painterResource(DsR.drawable.ph_caret_right), null, tint = look.muted, modifier = Modifier.size(16.dp))
                }
            }
            if (query.isBlank()) item(key = "lessons") {
                Row(
                    Modifier.fillMaxWidth().padding(top = 10.dp).clip(RoundedCornerShape(18.dp)).background(look.tint)
                        .clickable(role = Role.Button, onClick = onOpenLessons).padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(painterResource(DsR.drawable.ph_book_open_text), null, tint = look.onTint, modifier = Modifier.size(20.dp))
                    Text(
                        when (kind) {
                            "moto" -> "Курс «Мотоцикл»: екіпірування, швидкість, пасажир"
                            "boat" -> "Курс «Судноводій»: правила плавання і безпека"
                            else -> "3D-уроки: як працюють двигун, гальма і батарея"
                        },
                        style = ZnakyType.callout, fontWeight = FontWeight.SemiBold, color = look.onTint, modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}
