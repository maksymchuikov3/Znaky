package com.znaky.feature.car

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.znaky.core.designsystem.R as DsR
import com.znaky.core.designsystem.component.TopBar
import com.znaky.core.designsystem.theme.ZnakyTheme
import com.znaky.core.designsystem.theme.ZnakyType

/** The two cars behind the title of «Будова авто». */
private val CarKinds = listOf("car" to "Авто з ДВЗ", "ev" to "Електромобіль")

private fun overviewTitle(vehicle: String) = when (vehicle) {
    "moto" -> "Будова мотоцикла"
    "boat" -> "Будова судна"
    else -> "Будова авто"
}

/** «Будова» of the chosen vehicle on one screen: the 3D model, the topic to go on with, the blocks of parts, a search over all topics. */
@Composable
internal fun OverviewScreen(
    initialVehicle: String,
    onBack: () -> Unit,
    onOpen3D: (kind: String) -> Unit,
    onBlock: (String) -> Unit,
    onTopic: (block: String, topic: String) -> Unit,
    viewModel: OverviewViewModel = hiltViewModel(),
) {
    val c = ZnakyTheme.colors
    val done by viewModel.done.collectAsStateWithLifecycle()
    val last by viewModel.last.collectAsStateWithLifecycle()
    var vehicle by rememberSaveable { mutableStateOf(initialVehicle) }
    // Null while the search is closed.
    var query by rememberSaveable { mutableStateOf<String?>(null) }
    val book = rememberBlocks()
    val config = LocalConfiguration.current
    val columns = if (config.screenWidthDp >= 640 * config.fontScale.coerceAtLeast(1f)) 4 else 2
    val side = Modifier.padding(horizontal = 16.dp)
    BackHandler(enabled = query != null) { query = null }
    Column(Modifier.fillMaxSize().background(c.background).statusBarsPadding()) {
        // Stays above the scrolling list, so «Назад» is always at hand.
        TopBar(onBack = { if (query != null) query = null else onBack() }) {
            if (CarKinds.any { it.first == vehicle }) CarPicker(vehicle, Modifier.weight(1f)) { vehicle = it }
            else Text(overviewTitle(vehicle), style = ZnakyType.title2, color = c.textPrimary, modifier = Modifier.weight(1f).semantics { heading() })
            if (query == null) IconButton(onClick = { query = "" }) {
                Box(Modifier.size(40.dp).background(c.surface, CircleShape), contentAlignment = Alignment.Center) {
                    Icon(painterResource(DsR.drawable.ph_magnifying_glass), "Пошук", tint = c.textPrimary, modifier = Modifier.size(20.dp))
                }
            }
        }
        val text = query
        if (text != null) {
            SearchField(text, { query = it }, c.surface, side.padding(bottom = 12.dp))
            if (book != null) Results(book, vehicle, text, done, onTopic)
        } else LazyColumn(Modifier.weight(1f).fillMaxWidth(), contentPadding = PaddingValues(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item(key = "model:$vehicle") { ModelCard(vehicle, side) { onOpen3D(anatomyKind(vehicle)) } }
            if (book != null) {
                val topics = book.topicsOf(vehicle)
                book.next(vehicle, done, last)?.let { (block, id) ->
                    item(key = "next") {
                        ContinueCard(book.topics.getValue(id).title, topics.count { topicKey(it) in done }, topics.size, side) { onTopic(block.id, id) }
                    }
                }
                book.of(vehicle).chunked(columns).forEachIndexed { i, row ->
                    item(key = "blocks:$vehicle:$i") {
                        Row(side.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            row.forEach { b ->
                                BlockTile(b, b.topics.count { topicKey(it) in done }, Modifier.weight(1f).fillMaxHeight()) {
                                    b.topics.singleOrNull()?.let { onTopic(b.id, it) } ?: onBlock(b.id)
                                }
                            }
                            repeat(columns - row.size) { Box(Modifier.weight(1f)) }
                        }
                    }
                }
            }
        }
    }
}

/** The opening pose of the 3D model; a tap opens the model on the whole screen. */
@Composable
private fun ModelCard(vehicle: String, modifier: Modifier, onClick: () -> Unit) {
    val c = ZnakyTheme.colors
    Box(
        modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(sectionLook.stageCard)
            .clickable(role = Role.Button, onClick = onClick).aspectRatio(1.75f),
    ) {
        VehiclePreview(vehicle, ContentScale.Crop)
        Text(
            "Відкрити 3D", style = ZnakyType.callout, fontWeight = FontWeight.SemiBold, color = c.onPrimaryTint,
            modifier = Modifier.align(Alignment.BottomEnd).padding(10.dp).background(c.primaryTint, CircleShape).padding(horizontal = 16.dp, vertical = 9.dp),
        )
    }
}

@Composable
private fun Results(book: BlockBook, vehicle: String, query: String, done: Set<String>, onTopic: (block: String, topic: String) -> Unit) {
    val c = ZnakyTheme.colors
    val found = remember(book, vehicle, query) { book.search(vehicle, query) }
    if (found.isEmpty()) {
        if (query.isNotBlank()) Text("Нічого не знайдено", style = ZnakyType.callout, color = c.textSecondary, modifier = Modifier.padding(horizontal = 20.dp))
        return
    }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(found, key = { it.second }) { (block, id) ->
            Box(Modifier.clip(RoundedCornerShape(20.dp)).background(c.surface)) { TopicRow(book.topics.getValue(id), block.title, topicKey(id) in done) { onTopic(block.id, id) } }
        }
    }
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
