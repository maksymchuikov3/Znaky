package com.znaky.feature.car

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import kotlinx.coroutines.launch
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.znaky.core.designsystem.R as DsR
import com.znaky.core.designsystem.component.LinearBar
import com.znaky.core.designsystem.component.SegmentedControl
import com.znaky.core.designsystem.component.TopBar
import com.znaky.core.designsystem.theme.ZnakyTheme
import com.znaky.core.designsystem.theme.ZnakyType
import com.znaky.core.model.pluralForm

/** The two cars behind the title of «Будова авто». */
private val CarKinds = listOf("car" to "Авто з ДВЗ", "ev" to "Електромобіль")

private fun overviewTitle(vehicle: String) = when (vehicle) {
    "moto" -> "Будова мотоцикла"
    "boat" -> "Будова судна"
    else -> "Будова авто"
}

/**
 * «Будова авто» of the chosen vehicle. «Блоки»: groups of parts, every part has a page with its live scene.
 * «Деталі»: the exploded 3D model or the schematic, progress, «Продовжити», systems by group.
 */
@Composable
internal fun OverviewScreen(
    initialVehicle: String,
    onBack: () -> Unit,
    onOpenSystem: (String) -> Unit,
    onOpen3D: (String) -> Unit = {},
    onFullscreen: (String) -> Unit,
    onBlock: (String) -> Unit = {},
    onTopic: (block: String, topic: String) -> Unit = { _, _ -> },
    viewModel: OverviewViewModel = hiltViewModel(),
) {
    val c = ZnakyTheme.colors
    val done by viewModel.done.collectAsStateWithLifecycle()
    val last by viewModel.last.collectAsStateWithLifecycle()
    var vehicleId by rememberSaveable { mutableStateOf(initialVehicle) }
    var details by rememberSaveable { mutableStateOf(false) }
    val blocks = rememberBlocks()
    var schema by rememberSaveable { mutableStateOf(false) }
    val vehicle = viewModel.book.vehicles.firstOrNull { it.id == vehicleId } ?: viewModel.book.vehicles.first()
    val systems = vehicle.groups.flatMap { it.systems }
    val learned = systems.count { it.id in done }
    val animations = systems.count { it.lesson != null }
    val next = last?.let { id -> systems.firstOrNull { it.id == id && id !in done } } ?: systems.firstOrNull { it.id !in done }
    val config = androidx.compose.ui.platform.LocalConfiguration.current
    val columns = if (config.screenWidthDp >= 640 * config.fontScale.coerceAtLeast(1f)) 2 else 1
    val catalog = androidx.compose.foundation.lazy.rememberLazyListState()
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    Column(Modifier.fillMaxSize().background(c.background).statusBarsPadding()) {
        // Stays above the scrolling list, so «Назад» is always at hand.
        TopBar(onBack = onBack) {
            if (CarKinds.any { it.first == vehicle.id }) CarPicker(vehicle.id, Modifier.weight(1f)) { vehicleId = it }
            else Text(overviewTitle(vehicle.id), style = ZnakyType.title2, color = c.textPrimary, modifier = Modifier.weight(1f).semantics { heading() })
            if (details) HeaderPill("До уроків") {
                // The progress card follows the 3D stage.
                scope.launch { catalog.scrollToItem(1) }
            } else HeaderPill("3D", "3D-модель на весь екран") { onFullscreen(anatomyKind(vehicle.id)) }
        }
        SegmentedControl(listOf("Блоки", "Деталі"), if (details) 1 else 0, { details = it == 1 }, Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp))
        if (!details) LazyColumn(Modifier.weight(1f).fillMaxWidth(), contentPadding = PaddingValues(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (blocks != null) blockTiles(vehicle.id, blocks, done, columns * 2, onBlock, onTopic)
        } else LazyColumn(
            Modifier.weight(1f).fillMaxWidth(),
            state = catalog,
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            explodedStage(vehicle, schema, { schema = it }, onOpenSystem,
                onFullscreen = { onFullscreen(anatomyKind(vehicle.id)) },
                onAnatomy = { onOpen3D(anatomyKind(vehicle.id)) })
            item(key = "progress:${vehicle.id}") {
                Column(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp).clip(RoundedCornerShape(20.dp)).background(c.surface).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Вивчено $learned із ${systems.size}", style = ZnakyType.headline, color = c.textPrimary, modifier = Modifier.weight(1f))
                        Text("$animations ${pluralForm(animations, "анімація", "анімації", "анімацій")}", style = ZnakyType.footnote, color = c.textSecondary)
                    }
                    LinearBar(if (systems.isEmpty()) 0f else learned / systems.size.toFloat(), color = c.primary)
                }
            }
            if (next != null) item(key = "next:${vehicle.id}") {
                LeadCard(DsR.drawable.ph_play, onClick = { onOpenSystem(next.id) }, modifier = Modifier.padding(horizontal = 16.dp), back = c.surface) {
                    Column(Modifier.weight(1f)) {
                        Text(if (learned == 0 && last == null) "Почати" else "Продовжити", style = ZnakyType.footnote, color = c.textSecondary)
                        Text(next.title, style = ZnakyType.bodyStrong, color = c.textPrimary)
                    }
                }
            }
            vehicle.groups.forEachIndexed { gi, g ->
                    item(key = "g:${vehicle.id}:$gi") {
                    Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 20.dp, top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        GroupDot(g.hue)
                        Text("  ${g.name}", style = ZnakyType.headline, color = c.textPrimary, modifier = Modifier.weight(1f).semantics { heading() })
                        Text("${g.systems.size}", style = ZnakyType.footnote, color = c.textTertiary)
                    }
                }
                g.systems.chunked(columns).forEachIndexed { ri, row ->
                    item(key = "r:${vehicle.id}:$gi:$ri") {
                        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            row.forEach { s -> SystemTile(s, viewModel.book.lessons[s.lesson], s.id in done, Modifier.weight(1f)) { onOpenSystem(s.id) } }
                            if (row.size < columns) Box(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeaderPill(text: String, label: String = text, onClick: () -> Unit) {
    val c = ZnakyTheme.colors
    Text(text, style = ZnakyType.callout, fontWeight = FontWeight.SemiBold, color = c.onPrimaryTint,
        modifier = Modifier.clip(CircleShape).background(c.primaryTint).clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label }.padding(horizontal = 16.dp, vertical = 12.dp))
}

/** The title of the screen that opens the choice between the two cars. */
@Composable
private fun CarPicker(current: String, modifier: Modifier, onPick: (String) -> Unit) {
    val c = ZnakyTheme.colors
    var open by remember { mutableStateOf(false) }
    Box(modifier) {
        Row(
            Modifier.clip(RoundedCornerShape(14.dp)).clickable(role = Role.DropdownList, onClickLabel = "Вибрати авто") { open = true }.heightIn(min = 48.dp).padding(horizontal = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(CarKinds.first { it.first == current }.second, style = ZnakyType.title2, color = c.textPrimary, modifier = Modifier.weight(1f, fill = false).semantics { heading() })
            Icon(painterResource(DsR.drawable.ph_caret_down), null, tint = c.textPrimary, modifier = Modifier.size(16.dp))
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }, shape = RoundedCornerShape(18.dp), containerColor = c.surface) {
            CarKinds.forEach { (id, name) ->
                val on = id == current
                DropdownMenuItem(
                    text = { Text(name, style = ZnakyType.callout, fontWeight = if (on) FontWeight.Bold else FontWeight.Medium, color = if (on) c.onPrimaryTint else c.textPrimary) },
                    trailingIcon = if (on) ({ Icon(painterResource(DsR.drawable.ph_check), "Вибрано", tint = c.onPrimaryTint, modifier = Modifier.size(18.dp)) }) else null,
                    onClick = {
                        open = false
                        onPick(id)
                    },
                )
            }
        }
    }
}

@Composable
private fun SystemTile(s: OverviewSystem, lesson: OverviewLesson?, done: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val c = ZnakyTheme.colors
    val count = lesson?.steps?.size ?: 0
    val (icon, label) = when {
        done -> DsR.drawable.ph_check_circle to "Вивчено"
        count > 0 -> DsR.drawable.ph_play to "Анімація · $count ${pluralForm(count, "крок", "кроки", "кроків")}"
        else -> DsR.drawable.ph_book_open_text to "Картка"
    }
    Row(
        modifier.clip(RoundedCornerShape(20.dp)).background(c.surface)
            .clickable(role = Role.Button, onClick = onClick).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.size(40.dp).background(c.primaryTint, CircleShape), contentAlignment = Alignment.Center) {
            Icon(painterResource(icon), contentDescription = null,
                tint = c.onPrimaryTint, modifier = Modifier.size(21.dp))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(s.title, style = ZnakyType.bodyStrong, color = c.textPrimary)
            Text(label, style = ZnakyType.footnote, color = c.textSecondary)
        }
        Icon(painterResource(DsR.drawable.ph_caret_right), contentDescription = null,
            tint = c.textTertiary, modifier = Modifier.size(18.dp))
    }
}
