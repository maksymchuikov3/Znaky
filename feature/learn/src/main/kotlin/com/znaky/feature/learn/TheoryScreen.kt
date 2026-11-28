package com.znaky.feature.learn

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.znaky.core.designsystem.R as DsR
import com.znaky.core.designsystem.component.TopBar
import com.znaky.core.designsystem.theme.ZnakyTheme
import com.znaky.core.designsystem.theme.ZnakyType

/**
 * «Теорія ПДР»: the reference books (signs, markings, traffic controller) on top, then all 34
 * sections of the Rules in order, each marked as read, «ви тут» or not started.
 */
@Composable
internal fun TheoryScreen(
    pdr: PdrBook,
    read: Set<String>,
    onBack: () -> Unit,
    onOpen: (Int) -> Unit,
    onOpenSigns: () -> Unit,
    onOpenMarkings: () -> Unit,
    onOpenOfficer: () -> Unit,
) {
    val c = ZnakyTheme.colors
    val isRead: (PdrSection) -> Boolean = { "${PdrText.PDR}-${it.n}" in read }
    val here = pdr.sections.firstOrNull { !isRead(it) }?.n
    val readCount = pdr.sections.count(isRead)
    LazyColumn(
        Modifier.fillMaxSize().background(c.background).statusBarsPadding(),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item(key = "top") { TopBar(onBack = onBack) }
        item(key = "title") {
            Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Теорія ПДР", style = ZnakyType.largeTitle, color = c.textPrimary, modifier = Modifier.semantics { heading() })
                Text("Повний текст Правил дорожнього руху, як у підручнику", style = ZnakyType.callout, color = c.textSecondary)
            }
        }
        item(key = "refsHeader") { Header("Довідники") }
        item(key = "signs") {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(c.surface)
                    .clickable(role = Role.Button, onClick = onOpenSigns)
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(Modifier.size(width = 84.dp, height = 64.dp)) {
                    RoadSign("4.1", "", Modifier.size(48.dp))
                    RoadSign("2.1", "", Modifier.size(48.dp).align(Alignment.BottomEnd))
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Дорожні знаки", style = ZnakyType.headline, color = c.textPrimary)
                    Text("${signCount(SignCatalog.signs.size)}: малюнки, номери і пояснення", style = ZnakyType.subhead, color = c.textSecondary)
                }
                Chevron()
            }
        }
        item(key = "refs") {
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SmallRef("Розмітка", "Лінії і стрілки", DsR.drawable.ph_road_horizon, c.teal, c.tealTint, Modifier.weight(1f), onOpenMarkings)
                SmallRef("Регулювальник", "Жести і сигнали", DsR.drawable.ph_hand_palm, c.onAccentTint, c.accentTint, Modifier.weight(1f), onOpenOfficer)
            }
        }
        item(key = "sectionsHeader") { Header("Розділи ПДР по порядку · $readCount з ${pdr.sections.size}") }
        itemsIndexed(pdr.sections, key = { _, s -> "s${s.n}" }) { _, s ->
            SectionRow(pdr.sectionNumber(s.n), s, isRead(s), s.n == here) { onOpen(s.n) }
        }
        item(key = "source") {
            Text(
                "${pdr.source}, ${pdr.edition}.",
                style = ZnakyType.caption,
                color = c.textTertiary,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 6.dp),
            )
        }
    }
}

@Composable
private fun Header(text: String) {
    Text(
        text.uppercase(),
        style = ZnakyType.footnote,
        color = ZnakyTheme.colors.textTertiary,
        modifier = Modifier.padding(start = 22.dp, end = 22.dp, top = 8.dp).semantics { heading() },
    )
}

@Composable
private fun Chevron() {
    Icon(painterResource(DsR.drawable.ph_caret_right), contentDescription = null, tint = ZnakyTheme.colors.textTertiary, modifier = Modifier.size(18.dp))
}

@Composable
private fun SmallRef(title: String, subtitle: String, icon: Int, tint: Color, bg: Color, modifier: Modifier, onClick: () -> Unit) {
    val c = ZnakyTheme.colors
    Row(
        modifier
            .clip(RoundedCornerShape(18.dp))
            .background(c.surface)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(bg), contentAlignment = Alignment.Center) {
            Icon(painterResource(icon), contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
        }
        Column {
            Text(title, style = ZnakyType.footnote, color = c.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, style = ZnakyType.caption.copy(fontWeight = ZnakyType.subhead.fontWeight), color = c.textTertiary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun SectionRow(number: String, s: PdrSection, read: Boolean, here: Boolean, onClick: () -> Unit) {
    val c = ZnakyTheme.colors
    val shape = RoundedCornerShape(18.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(shape)
            .background(c.surface)
            .border(if (here) 2.dp else 0.dp, if (here) c.red.copy(alpha = 0.55f) else Color.Transparent, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 60.dp)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        val (badgeBg, badgeFg) = when {
            here -> c.red to Color.White
            read -> c.successTint to c.success
            else -> c.surfaceMuted to c.textTertiary
        }
        Box(Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(badgeBg), contentAlignment = Alignment.Center) {
            Text(number, style = ZnakyType.footnote, color = badgeFg)
        }
        Column(Modifier.weight(1f)) {
            Text(s.title, style = ZnakyType.bodyStrong, color = c.textPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(
                when {
                    read -> "Прочитано"
                    here -> "Ви тут · ${s.readMinutes} хв читання"
                    else -> "${s.readMinutes} хв читання"
                },
                style = ZnakyType.caption.copy(fontWeight = ZnakyType.subhead.fontWeight),
                color = if (here) c.red else c.textTertiary,
            )
        }
        if (read) Icon(painterResource(DsR.drawable.ph_check_circle), contentDescription = "Прочитано", tint = c.success, modifier = Modifier.size(22.dp))
        else Chevron()
    }
}
