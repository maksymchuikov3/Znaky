package com.znaky.feature.learn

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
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
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.znaky.core.art.FirstAid
import com.znaky.core.designsystem.art.ArtImage
import com.znaky.core.designsystem.component.Pill
import com.znaky.core.designsystem.component.TopBar
import com.znaky.core.designsystem.component.ZButton
import com.znaky.core.designsystem.theme.ZnakyTheme
import com.znaky.core.designsystem.theme.ZnakyType

/**
 * «Медицина»: first aid after a crash, in the order of actions. A grid of cards like the sign
 * catalogue; a card opens from the bottom with numbered steps, what never to do, and the test.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MedicineScreen(onBack: () -> Unit, onTest: () -> Unit) {
    val c = ZnakyTheme.colors
    var opened by rememberSaveable { mutableStateOf<String?>(null) }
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
                Text("Медицина", style = ZnakyType.largeTitle, color = c.textPrimary, modifier = Modifier.semantics { heading() })
                Text("Домедична допомога після ДТП: що робити і в якому порядку", style = ZnakyType.callout, color = c.textSecondary)
            }
        }
        item(key = "order", span = { GridItemSpan(maxLineSpan) }) {
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(c.redTint).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text("ПОРЯДОК ДІЙ", style = ZnakyType.caption, color = c.red)
                Text("1 Безпека   2 Виклик 103   3 Кровотеча   4 Дихання   5 Реанімація або положення на боці", style = ZnakyType.subhead, color = c.textPrimary)
            }
        }
        item(key = "pdr-head", span = { GridItemSpan(maxLineSpan) }) {
            Text("З ПРАВИЛ ДОРОЖНЬОГО РУХУ", style = ZnakyType.caption, color = c.textTertiary, modifier = Modifier.padding(start = 4.dp, top = 6.dp))
        }
        MedicinePdrQuotes.forEach { quote ->
            item(key = "pdr-${quote.point}", span = { GridItemSpan(maxLineSpan) }) {
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(c.surface).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text("ПДР, п. ${quote.point}", style = ZnakyType.caption, color = c.link)
                    Text(quote.text, style = ZnakyType.callout, color = c.textPrimary)
                }
            }
        }
        item(key = "moz-head", span = { GridItemSpan(maxLineSpan) }) {
            Text("ПОРЯДКИ МОЗ · НАКАЗ № 441 ВІД 09.03.2022", style = ZnakyType.caption, color = c.textTertiary, modifier = Modifier.padding(start = 4.dp, top = 10.dp))
        }
        itemsIndexed(Medicine.chapters, key = { _, ch -> ch.id }) { i, ch ->
            Column(
                Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(c.surface)
                    .clickable(role = Role.Button, onClickLabel = "Відкрити «${ch.title}»") { opened = ch.id },
            ) {
                Box(Modifier.fillMaxWidth().aspectRatio(1.35f).background(if (c.isDark) c.surfaceMuted else c.sandTint), contentAlignment = Alignment.Center) {
                    ArtImage(ch.title, Modifier.fillMaxSize().padding(6.dp)) { FirstAid.draw(this, ch.art, c.isDark) }
                    Text(
                        "${i + 1}",
                        style = ZnakyType.caption,
                        color = c.onPrimaryTint,
                        modifier = Modifier.align(Alignment.TopStart).padding(8.dp).clip(CircleShape).background(c.primaryTint).padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
                Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(ch.title, style = ZnakyType.footnote, color = c.textPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(ch.short, style = ZnakyType.caption.copy(fontWeight = ZnakyType.subhead.fontWeight), color = c.textTertiary, minLines = 2, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        item(key = "test", span = { GridItemSpan(maxLineSpan) }) {
            ZButton("Тест: 60 офіційних питань", onClick = onTest, icon = Icons.Rounded.Quiz, modifier = Modifier.fillMaxWidth().padding(top = 6.dp))
        }
        item(key = "footer", span = { GridItemSpan(maxLineSpan) }) {
            Text(
                "Джерело: ${Medicine.SOURCE}.",
                style = ZnakyType.footnote.copy(fontWeight = ZnakyType.subhead.fontWeight),
                color = c.textTertiary,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            )
        }
    }
    val ch = Medicine.chapters.firstOrNull { it.id == opened }
    if (ch != null) {
        val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(onDismissRequest = { opened = null }, sheetState = sheet, containerColor = c.surface) {
            Column(
                Modifier.fillMaxWidth().navigationBarsPadding().verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(ch.title, style = ZnakyType.title2, color = c.textPrimary)
                Box(
                    Modifier.fillMaxWidth().aspectRatio(1.6f).clip(RoundedCornerShape(22.dp)).background(if (c.isDark) c.surfaceMuted else c.sandTint),
                    contentAlignment = Alignment.Center,
                ) {
                    ArtImage(ch.title, Modifier.fillMaxSize().padding(10.dp)) { FirstAid.draw(this, ch.art, c.isDark) }
                }
                ch.steps.forEachIndexed { i, step ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(Modifier.size(26.dp).clip(CircleShape).background(c.primaryTint), contentAlignment = Alignment.Center) {
                            Text("${i + 1}", style = ZnakyType.footnote, color = c.onPrimaryTint)
                        }
                        Text(step, style = ZnakyType.body, color = c.textPrimary, modifier = Modifier.weight(1f))
                    }
                }
                ch.never.forEach { n ->
                    Text(
                        n,
                        style = ZnakyType.subhead,
                        color = c.textPrimary,
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(c.redTint).padding(12.dp),
                    )
                }
                Pill(ch.source, background = c.surfaceMuted, contentColor = c.textSecondary)
                ZButton("Тест з домедичної допомоги", onClick = {
                    opened = null
                    onTest()
                }, icon = Icons.Rounded.Quiz, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}
