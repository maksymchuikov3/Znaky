package com.znaky.feature.stats

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.znaky.core.designsystem.R as DsR
import com.znaky.core.designsystem.component.CloseButton
import com.znaky.core.designsystem.component.ZButton
import com.znaky.core.designsystem.component.ZSheet
import com.znaky.core.designsystem.hero.HeroScene
import com.znaky.core.designsystem.theme.ZnakyTheme
import com.znaky.core.designsystem.theme.ZnakyType
import com.znaky.core.model.Vehicle

/** Under «Тип транспорту» in the settings: the current choice with its categories. */
private val Vehicle.short: String
    get() = when (this) {
        Vehicle.CAR -> "$title · B"
        Vehicle.MOTO -> "$title · A, A1"
        Vehicle.BOAT -> title
    }

/** With a large phone font the picture moves above the name, so the name keeps the whole width of a narrow screen. */
@Composable
private fun largeFont(): Boolean = LocalDensity.current.fontScale >= 1.3f

/** The still home scene of a vehicle as a small picture. */
@Composable
private fun VehiclePicture(vehicle: Vehicle, width: Dp, height: Dp) {
    HeroScene(
        category = vehicle.category,
        dark = ZnakyTheme.colors.isDark,
        description = "",
        modifier = Modifier.size(width, height).clip(RoundedCornerShape(12.dp)).clearAndSetSemantics { },
        frozen = true,
    )
}

/** The only place that changes the vehicle after the first launch (Maks, 2026-12-26). */
@Composable
internal fun VehicleRow(vehicle: Vehicle, onClick: () -> Unit) {
    val c = ZnakyTheme.colors
    Row(
        Modifier.fillMaxWidth().heightIn(min = 60.dp).clickable(role = Role.Button, onClick = onClick).padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (!largeFont()) VehiclePicture(vehicle, 58.dp, 42.dp)
        Column(Modifier.weight(1f)) {
            if (largeFont()) VehiclePicture(vehicle, 76.dp, 52.dp)
            Text("Тип транспорту", style = ZnakyType.bodyStrong, color = c.textPrimary)
            Text(vehicle.short, style = ZnakyType.footnote, color = c.textSecondary)
        }
        Icon(painterResource(DsR.drawable.ph_caret_right), contentDescription = null, tint = c.textTertiary, modifier = Modifier.size(16.dp))
    }
}

/**
 * «Тип транспорту»: the choice counts only after «Зберегти». The ×, a swipe down, a tap outside and «Назад»
 * leave everything as it was.
 */
@Composable
internal fun VehicleSheet(current: Vehicle, onSave: (Vehicle) -> Unit, onDismiss: () -> Unit) {
    ZSheet(onDismiss) { VehicleChoice(current, onSave, onDismiss) }
}

@Composable
internal fun VehicleChoice(current: Vehicle, onSave: (Vehicle) -> Unit, onDismiss: () -> Unit, initial: Vehicle = current) {
    val c = ZnakyTheme.colors
    var chosen by rememberSaveable { mutableStateOf(initial) }
    Column(Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, bottom = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Тип транспорту", style = ZnakyType.title2, color = c.textPrimary, modifier = Modifier.weight(1f).semantics { heading() })
            CloseButton(onDismiss, "Закрити без збереження", c.surfaceMuted, c.textSecondary)
        }
        Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Vehicle.entries.forEach { v -> VehicleOption(v, v == chosen) { chosen = v } }
        }
        Text("Прогрес кожного курсу зберігається окремо", style = ZnakyType.footnote, color = c.textSecondary, modifier = Modifier.padding(horizontal = 4.dp))
        ZButton("Зберегти", onClick = { onSave(chosen) }, enabled = chosen != current, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun VehicleOption(vehicle: Vehicle, selected: Boolean, onSelect: () -> Unit) {
    val c = ZnakyTheme.colors
    val shape = RoundedCornerShape(20.dp)
    val mark = if (c.isDark) c.link else c.primary
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 72.dp)
            .clip(shape)
            .background(if (selected) c.primaryTint else Color.Transparent)
            .border(1.5.dp, if (selected) mark else c.separator, shape)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onSelect)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(13.dp),
    ) {
        if (!largeFont()) VehiclePicture(vehicle, 76.dp, 52.dp)
        Column(Modifier.weight(1f)) {
            if (largeFont()) VehiclePicture(vehicle, 76.dp, 52.dp)
            Text(vehicle.title, style = ZnakyType.bodyStrong, color = c.textPrimary)
            Text(vehicle.categories, style = ZnakyType.footnote, color = c.textSecondary)
        }
        Box(
            Modifier.size(24.dp).clip(CircleShape).background(if (selected) mark else Color.Transparent)
                .border(2.dp, if (selected) mark else c.textTertiary, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            if (selected) Icon(painterResource(DsR.drawable.ph_check), contentDescription = null, tint = if (c.isDark) c.background else c.onPrimary, modifier = Modifier.size(14.dp))
        }
    }
}
