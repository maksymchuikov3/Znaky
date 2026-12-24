package com.znaky.feature.car

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import kotlinx.coroutines.launch
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.znaky.core.designsystem.R as DsR
import com.znaky.core.designsystem.component.TopBar
import com.znaky.core.designsystem.theme.ZnakyTheme
import com.znaky.core.designsystem.theme.ZnakyType

/** «Огляд ТЗ» catalogue: vehicle tabs, the exploded 3D model (car and EV), progress, «Продовжити», systems by group as pastel tiles. */
@Composable
internal fun OverviewScreen(
    initialVehicle: String,
    onBack: () -> Unit,
    onOpenSystem: (String) -> Unit,
    onOpen3D: (String) -> Unit = {},
    onFullscreen: (String) -> Unit,
    viewModel: OverviewViewModel = hiltViewModel(),
) {
    val c = ZnakyTheme.colors
    val done by viewModel.done.collectAsStateWithLifecycle()
    val last by viewModel.last.collectAsStateWithLifecycle()
    var vehicleId by rememberSaveable { mutableStateOf(initialVehicle) }
    val vehicle = viewModel.book.vehicles.firstOrNull { it.id == vehicleId } ?: viewModel.book.vehicles.first()
    val systems = vehicle.groups.flatMap { it.systems }
    val learned = systems.count { it.id in done }
    val animations = systems.count { it.lesson != null }
    val next = last?.let { id -> systems.firstOrNull { it.id == id && id !in done } } ?: systems.firstOrNull { it.id !in done }
    val config = androidx.compose.ui.platform.LocalConfiguration.current
    val columns = if (config.screenWidthDp >= 640 * config.fontScale.coerceAtLeast(1f)) 2 else 1
    val catalog = androidx.compose.foundation.lazy.rememberLazyListState()
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    LazyColumn(
        Modifier.fillMaxSize().background(c.background).statusBarsPadding(),
        state = catalog,
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "top") {
            TopBar(onBack = onBack) {
                Text("Огляд ТЗ", style = ZnakyType.title2, color = c.textPrimary,
                    modifier = Modifier.weight(1f).semantics { heading() })
                if (hasExplodedModel(vehicle.id)) {
                    Text("До уроків", style = ZnakyType.bodyStrong, color = c.primary,
                        modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable(role = Role.Button) {
                            // The progress card follows the title, tabs, shortcuts and 3D stage.
                            scope.launch { catalog.scrollToItem(4) }
                        }.padding(horizontal = 12.dp, vertical = 14.dp))
                }
            }
        }
        if (!hasExplodedModel(vehicle.id)) item(key = "hero:${vehicleId}") {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp).clip(RoundedCornerShape(22.dp))
                    .background(Brush.linearGradient(listOf(c.primaryTint, c.purpleTint))).padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Зсередини в 3D", style = ZnakyType.title2, color = c.textPrimary)
                    Text("Модель обертається пальцем, видно все, що під кузовом.", style = ZnakyType.footnote, color = c.textSecondary)
                }
                Row(
                    Modifier.clip(RoundedCornerShape(14.dp)).background(c.primary)
                        .clickable(role = Role.Button) { onOpen3D(anatomyKind(vehicleId)) }.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Відкрити 3D", style = ZnakyType.footnote, color = c.onPrimary, maxLines = 1)
                }
            }
        }
        item(key = "tabs") {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp).clip(RoundedCornerShape(18.dp)).background(c.surface).padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                viewModel.book.vehicles.forEach { v ->
                    val on = v.id == vehicle.id
                    val bg by animateColorAsState(if (on) c.primary else Color.Transparent, label = "tab")
                    BoxWithConstraints(
                        Modifier.weight(1f).heightIn(min = 48.dp).clip(RoundedCornerShape(14.dp)).background(bg)
                            .selectable(on, role = Role.Tab) { vehicleId = v.id },
                        contentAlignment = Alignment.Center,
                    ) {
                        val fg = if (on) c.onPrimary else c.textSecondary
                        // On narrow phones the icon gives way, so the name («Електро») is never cut off.
                        val wide = maxWidth >= 106.dp
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (wide) {
                                Icon(painterResource(vehicleIcon(v.id)), contentDescription = null, tint = fg, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                            }
                            Text(v.name, style = ZnakyType.footnote, color = fg, softWrap = true)
                        }
                    }
                }
            }
        }
        if (hasExplodedModel(vehicle.id)) {
            item(key = "vehicle-actions") {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        Modifier.weight(1.4f).clip(RoundedCornerShape(16.dp)).background(c.primary)
                            .clickable(role = Role.Button) { onFullscreen(anatomyKind(vehicle.id)) }
                            .heightIn(min = 52.dp).padding(8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(painterResource(DsR.drawable.ph_arrows_out_simple), null, tint = c.onPrimary, modifier = Modifier.size(18.dp))
                            Text("На весь екран · 3D", style = ZnakyType.footnote, color = c.onPrimary)
                        }
                    }
                    Box(
                        Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).background(c.primaryTint)
                            .clickable(role = Role.Button) { onOpen3D(anatomyKind(vehicle.id)) }
                            .heightIn(min = 52.dp).padding(8.dp),
                        contentAlignment = Alignment.Center,
                    ) { Text("Схема й деталі", style = ZnakyType.footnote, color = c.onPrimaryTint) }
                }
            }
            explodedStage(vehicle, onOpenSystem)
        }
        item(key = "progress:${vehicle.id}") {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp).clip(RoundedCornerShape(22.dp))
                    .background(Brush.linearGradient(listOf(c.purpleTint, c.primaryTint))).padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Вивчено", style = ZnakyType.footnote, color = c.textSecondary)
                    Text("${if (systems.isEmpty()) 0 else learned * 100 / systems.size}%", style = ZnakyType.title2, color = c.textPrimary)
                    Box(Modifier.fillMaxWidth().height(7.dp).clip(CircleShape).background(c.surface)) {
                        Box(Modifier.fillMaxWidth(if (systems.isEmpty()) 0f else learned / systems.size.toFloat()).height(7.dp).clip(CircleShape).background(c.success))
                    }
                }
                Column(
                    Modifier.padding(start = 14.dp).clip(RoundedCornerShape(16.dp)).background(c.surface).padding(horizontal = 14.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(painterResource(DsR.drawable.ph_play), contentDescription = null, tint = c.success, modifier = Modifier.size(18.dp))
                    Text("$animations", style = ZnakyType.title2, color = c.textPrimary)
                    Text("анімацій", style = ZnakyType.caption, color = c.textTertiary)
                }
            }
        }
        if (next != null) item(key = "next:${vehicle.id}") {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp).clip(RoundedCornerShape(20.dp)).background(c.surface)
                    .clickable(role = Role.Button) { onOpenSystem(next.id) }.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(c.success), contentAlignment = Alignment.Center) {
                    Icon(painterResource(DsR.drawable.ph_play), contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
                }
                Column(Modifier.weight(1f)) {
                    Text(if (learned == 0 && last == null) "Почати" else "Продовжити", style = ZnakyType.footnote, color = c.textTertiary)
                    Text(next.title, style = ZnakyType.bodyStrong, color = c.textPrimary)
                }
                Icon(painterResource(DsR.drawable.ph_caret_right), contentDescription = null, tint = c.textTertiary, modifier = Modifier.size(18.dp))
            }
        }
        vehicle.groups.forEachIndexed { gi, g ->
            val (tint, ink) = hueColors(g.hue, c.isDark)
            item(key = "g:${vehicle.id}:$gi") {
                Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 20.dp, top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(34.dp).clip(RoundedCornerShape(11.dp)).background(tint), contentAlignment = Alignment.Center) {
                        Icon(painterResource(groupIcon(g.icon)), contentDescription = null, tint = ink, modifier = Modifier.size(20.dp))
                    }
                    Text("  ${g.name}", style = ZnakyType.headline, color = c.textPrimary, modifier = Modifier.weight(1f).semantics { heading() })
                    Text("${g.systems.size}", style = ZnakyType.footnote, color = c.textTertiary)
                }
            }
            g.systems.chunked(columns).forEachIndexed { ri, row ->
                item(key = "r:${vehicle.id}:$gi:$ri") {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        row.forEach { s -> SystemTile(s, viewModel.book.lessons[s.lesson], s.id in done, tint, ink, Modifier.weight(1f)) { onOpenSystem(s.id) } }
                        if (row.size < columns) Box(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun SystemTile(s: OverviewSystem, lesson: OverviewLesson?, done: Boolean, tint: Color, ink: Color, modifier: Modifier, onClick: () -> Unit) {
    val c = ZnakyTheme.colors
    val count = lesson?.steps?.size ?: 0
    val (icon, label) = when {
        done -> DsR.drawable.ph_check_circle to "Вивчено"
        count > 0 -> DsR.drawable.ph_play to "Анімація · $count ${stepsWord(count)}"
        else -> DsR.drawable.ph_book_open_text to "Картка"
    }
    Row(
        modifier.clip(RoundedCornerShape(18.dp)).background(c.surface)
            .clickable(role = Role.Button, onClick = onClick).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.size(40.dp).clip(RoundedCornerShape(13.dp))
            .background(if (done) c.successTint else tint), contentAlignment = Alignment.Center) {
            Icon(painterResource(icon), contentDescription = null,
                tint = if (done) c.success else ink, modifier = Modifier.size(21.dp))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(s.title, style = ZnakyType.bodyStrong, color = c.textPrimary)
            Text(label, style = ZnakyType.footnote, color = if (done) c.success else c.textSecondary)
        }
        Icon(painterResource(DsR.drawable.ph_caret_right), contentDescription = null,
            tint = c.textTertiary, modifier = Modifier.size(18.dp))
    }
}

private fun stepsWord(n: Int) = when {
    n % 100 in 11..14 -> "кроків"
    n % 10 == 1 -> "крок"
    n % 10 in 2..4 -> "кроки"
    else -> "кроків"
}
