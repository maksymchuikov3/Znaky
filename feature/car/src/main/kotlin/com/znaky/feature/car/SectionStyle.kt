package com.znaky.feature.car

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.znaky.core.designsystem.R as DsR
import com.znaky.core.designsystem.component.LocalPillStyle
import com.znaky.core.designsystem.theme.LocalZnakyColors
import com.znaky.core.designsystem.theme.SystemBarIcons
import com.znaky.core.designsystem.theme.ZnakyColors
import com.znaky.core.designsystem.theme.ZnakyTheme
import com.znaky.core.designsystem.theme.ZnakyType

/** The palette of «Будова» for the current theme. */
internal val sectionLook: ExplorerLook
    @Composable @ReadOnlyComposable get() = if (ZnakyTheme.colors.isDark) DarkLook else LightLook

private fun ZnakyColors.withLook(l: ExplorerLook) = copy(
    background = l.stage, surface = l.panel, surfaceMuted = if (isDark) l.line else Color(0xFFCBD3E4), separator = l.line,
    textPrimary = l.ink, textSecondary = l.muted, textTertiary = l.muted,
    primary = l.accent, onPrimary = l.onAccent, link = l.onTint, primaryTint = l.tint, onPrimaryTint = l.onTint,
)

/** One look for every screen about the vehicle: the 3D viewer's colours, pill-shaped buttons and switches, round «Назад». */
@Composable
internal fun SectionTheme(content: @Composable () -> Unit) {
    val base = ZnakyTheme.colors
    val look = sectionLook
    val colors = remember(base, look) { base.withLook(look) }
    SystemBarIcons(look.stage)
    CompositionLocalProvider(LocalZnakyColors provides colors, LocalPillStyle provides true, content = content)
}

@Composable
internal fun SearchField(query: String, onQuery: (String) -> Unit, back: Color, modifier: Modifier = Modifier) {
    val look = sectionLook
    Row(
        modifier.fillMaxWidth().background(back, CircleShape).padding(start = 16.dp, end = 4.dp).height(48.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(painterResource(DsR.drawable.ph_magnifying_glass), null, tint = look.muted, modifier = Modifier.size(19.dp))
        Box(Modifier.weight(1f)) {
            if (query.isEmpty()) Text("Знайти деталь", style = ZnakyType.callout, color = look.muted)
            BasicTextField(
                value = query, onValueChange = onQuery, singleLine = true,
                textStyle = ZnakyType.callout.copy(color = look.ink), cursorBrush = SolidColor(look.accent),
                modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Знайти деталь" },
            )
        }
        if (query.isNotEmpty()) IconButton(onClick = { onQuery("") }) {
            Icon(painterResource(DsR.drawable.ph_x), "Стерти", tint = look.muted, modifier = Modifier.size(17.dp))
        }
    }
}

/** A tinted card that leads on: a round icon, text, an arrow. */
@Composable
internal fun LeadCard(icon: Int, onClick: () -> Unit, modifier: Modifier = Modifier, back: Color = sectionLook.tint, text: @Composable RowScope.() -> Unit) {
    val look = sectionLook
    Row(
        modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(back).clickable(role = Role.Button, onClick = onClick).padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(44.dp).background(look.accent, CircleShape), contentAlignment = Alignment.Center) {
            Icon(painterResource(icon), null, tint = look.onAccent, modifier = Modifier.size(20.dp))
        }
        text()
        Icon(painterResource(DsR.drawable.ph_caret_right), null, tint = look.muted, modifier = Modifier.size(16.dp))
    }
}

/** A row of a list in the sheet: name, an optional second line, a tick when learned. */
@Composable
internal fun SheetRow(title: String, note: String?, done: Boolean, onClick: () -> Unit) {
    val look = sectionLook
    Row(
        Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick).heightIn(min = 50.dp).padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = ZnakyType.callout, fontWeight = FontWeight.Medium, color = look.ink)
            if (note != null) Text(note, style = ZnakyType.footnote, fontWeight = FontWeight.Normal, color = look.muted)
        }
        if (done) Icon(painterResource(DsR.drawable.ph_check), "Вивчено", tint = look.onTint, modifier = Modifier.size(17.dp))
        Icon(painterResource(DsR.drawable.ph_caret_right), null, tint = look.muted, modifier = Modifier.size(16.dp))
    }
}
