package com.znaky.feature.learn

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.rememberLazyListState
import com.znaky.core.designsystem.component.ScrollTrack
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.znaky.core.art.Markings
import com.znaky.core.designsystem.art.ArtImage
import com.znaky.core.designsystem.component.Pill
import com.znaky.core.designsystem.component.TopBar
import com.znaky.core.designsystem.component.ZButton
import com.znaky.core.designsystem.theme.ZnakyTheme
import com.znaky.core.designsystem.theme.ZnakyType

/**
 * Road markings, laid out like the sign catalogue: a strip of groups on top (four groups of
 * horizontal markings and the vertical ones), a two-column grid of cards, and the card of a
 * marking from the bottom with the official text of section 34 and a plain explanation.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MarkingsScreen(onBack: () -> Unit, onTest: () -> Unit, viewModel: RulesViewModel = hiltViewModel()) {
    val c = ZnakyTheme.colors
    val book by viewModel.book(PdrText.PDR).collectAsStateWithLifecycle()
    var selected by rememberSaveable { mutableStateOf(MarkingCatalog.groups.first().id) }
    var opened by rememberSaveable { mutableStateOf<String?>(null) }
    val group = MarkingCatalog.groups.first { it.id == selected }
    val shown = MarkingCatalog.inGroup(selected)
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = Modifier.fillMaxSize().background(c.background).statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item(key = "top", span = { GridItemSpan(maxLineSpan) }) {
            TopBar(onBack = onBack) { Pill("Тест", icon = Icons.Rounded.Quiz, onClick = onTest) }
        }
        item(key = "title", span = { GridItemSpan(maxLineSpan) }) {
            Column(Modifier.padding(horizontal = 4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Дорожня розмітка", style = ZnakyType.largeTitle, color = c.textPrimary, modifier = Modifier.semantics { heading() })
                Text(
                    "${MarkingCatalog.items.size} позицій розділу 34 ПДР: горизонтальна розмітка на дорозі й вертикальна на спорудах",
                    style = ZnakyType.callout,
                    color = c.textSecondary,
                )
            }
        }
        item(key = "groups", span = { GridItemSpan(maxLineSpan) }) {
            val stripState = rememberLazyListState()
            Column {
            LazyRow(state = stripState, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(MarkingCatalog.groups, key = { it.id }) { g ->
                    val on = g.id == selected
                    val bg by animateColorAsState(if (on) g.color.copy(alpha = 0.16f) else c.surface, label = "group")
                    Row(
                        Modifier
                            .clip(CircleShape)
                            .background(bg)
                            .border(if (on) 2.dp else 0.dp, if (on) g.color else c.surface, CircleShape)
                            .clickable(role = Role.Tab) { selected = g.id }
                            .semantics { this.selected = on }
                            .heightIn(min = 44.dp)
                            .padding(start = 6.dp, end = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        ArtImage(null, Modifier.size(width = 40.dp, height = 28.dp).clip(RoundedCornerShape(14.dp))) { Markings.draw(this, g.sample, c.isDark) }
                        Text(
                            g.name,
                            style = ZnakyType.footnote,
                            color = if (on) c.textPrimary else c.textSecondary,
                            maxLines = 1,
                        )
                    }
                }
            }
                ScrollTrack(stripState, Modifier.padding(horizontal = 0.dp))
            }
        }
        item(key = "note:$selected", span = { GridItemSpan(maxLineSpan) }) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                val kind = if (selected == "vertical") "ВЕРТИКАЛЬНА РОЗМІТКА" else "ГОРИЗОНТАЛЬНА · ${group.name.uppercase()}"
                Text("$kind · ${shown.size}", style = ZnakyType.footnote, color = group.color)
                Text(group.note, style = ZnakyType.subhead, color = c.textSecondary)
            }
        }
        items(shown, key = { it.code }) { m ->
            Column(
                Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(c.surface)
                    .clickable(role = Role.Button, onClickLabel = "Відкрити розмітку ${m.codes}") { opened = m.code },
            ) {
                ArtImage("Розмітка ${m.codes}", Modifier.fillMaxWidth().aspectRatio(160f / 96f)) { Markings.draw(this, m.code, c.isDark) }
                Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(m.codes, style = ZnakyType.caption, color = c.textTertiary)
                    Text(m.name, style = ZnakyType.footnote, color = c.textPrimary, minLines = 2, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        if (selected == "lines") {
            item(key = "crossing", span = { GridItemSpan(maxLineSpan) }) {
                Text(
                    MarkingCatalog.CROSSING_RULE,
                    style = ZnakyType.subhead,
                    color = c.textSecondary,
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(c.sandTint).padding(14.dp),
                )
            }
        }
        item(key = "footer", span = { GridItemSpan(maxLineSpan) }) {
            Text(
                "Розмітка намальована спрощено, щоб було видно форму і колір; розміри не в масштабі.",
                style = ZnakyType.footnote.copy(fontWeight = ZnakyType.subhead.fontWeight),
                color = c.textTertiary,
                textAlign = TextAlign.Start,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            )
        }
    }
    val m = opened?.let(MarkingCatalog::byCode)
    if (m != null) {
        val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val g = MarkingCatalog.groups.first { it.id == m.group }
        val official = book?.sections?.firstOrNull { it.n == 34 }?.points
            ?.lastOrNull { it.n == m.code && !it.note }
            ?.blocks?.firstOrNull()?.text
        ModalBottomSheet(onDismissRequest = { opened = null }, sheetState = sheet, containerColor = c.surface) {
            Column(
                Modifier.fillMaxWidth().navigationBarsPadding().verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("${m.codes} · ${m.name}", style = ZnakyType.title2, color = c.textPrimary)
                Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)), contentAlignment = Alignment.Center) {
                    ArtImage("Розмітка ${m.codes}", Modifier.fillMaxWidth().aspectRatio(160f / 96f)) { Markings.draw(this, m.code, c.isDark) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Pill(g.name, background = g.color.copy(alpha = 0.16f), contentColor = g.color)
                    when (m.cross) {
                        true -> Pill("Перетинати можна", background = c.successTint, contentColor = c.success)
                        false -> Pill("Перетинати не можна", background = c.redTint, contentColor = c.red)
                        null -> {}
                    }
                }
                Text(m.plain, style = ZnakyType.body, color = c.textPrimary)
                if (official != null) {
                    Column(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(c.surfaceMuted).padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text("ТЕКСТ ПДР · РОЗДІЛ 34", style = ZnakyType.caption, color = c.textTertiary)
                        Text(official, style = ZnakyType.subhead, color = c.textSecondary)
                    }
                }
                ZButton("Тест з розмітки", onClick = {
                    opened = null
                    onTest()
                }, icon = Icons.Rounded.Quiz, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}
