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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.produceState
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.znaky.core.designsystem.component.Pill
import com.znaky.core.designsystem.component.TopBar
import com.znaky.core.designsystem.component.ZSheet
import com.znaky.core.designsystem.component.ZButton
import com.znaky.core.designsystem.theme.ZnakyTheme
import com.znaky.core.designsystem.theme.ZnakyType

/**
 * «Медицина» (variant B «Сітка 2.0», Maks 2026-12-19): the points of ПДР in tabs, each shown whole
 * and word for word from its first word; then a grid of first-aid topics with our own 3D pictures
 * of one size. A card opens from the bottom with numbered steps, what never to do, and the test.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MedicineScreen(onBack: () -> Unit, onTest: () -> Unit) {
    val c = ZnakyTheme.colors
    val artBg = if (c.isDark) c.surfaceMuted else c.primaryTint
    var opened by rememberSaveable { mutableStateOf<String?>(null) }
    var tab by rememberSaveable { mutableStateOf(MedicinePdrQuotes.first().point) }
    val context = LocalContext.current
    val points by produceState(emptyMap<String, PdrPoint>()) {
        val wanted = MedicinePdrQuotes.map { it.point }.toSet()
        value = PdrText.load(context).sections.flatMap { it.points }.filter { it.n in wanted }.associateBy { it.n }
    }
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = Modifier.fillMaxSize().background(c.background).statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item(key = "top", span = { GridItemSpan(maxLineSpan) }) {
            TopBar(onBack = onBack)
        }
        item(key = "title", span = { GridItemSpan(maxLineSpan) }) {
            Column(Modifier.padding(horizontal = 4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Медицина", style = ZnakyType.largeTitle, color = c.textPrimary, modifier = Modifier.semantics { heading() })
                Text("Домедична допомога після ДТП: що робити і в якому порядку", style = ZnakyType.callout, color = c.textSecondary)
            }
        }
        item(key = "pdr-head", span = { GridItemSpan(maxLineSpan) }) {
            Text("З ПРАВИЛ ДОРОЖНЬОГО РУХУ", style = ZnakyType.caption, color = c.textTertiary, modifier = Modifier.padding(start = 4.dp, top = 6.dp))
        }
        item(key = "pdr-tabs", span = { GridItemSpan(maxLineSpan) }) {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MedicinePdrQuotes.forEach { q ->
                    val on = q.point == tab
                    Text(
                        "п. ${q.point}",
                        style = ZnakyType.footnote,
                        color = if (on) Color.White else c.textSecondary,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (on) c.primary else c.surface)
                            .clickable(role = Role.Tab, onClickLabel = "Пункт ${q.point}") { tab = q.point }
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                    )
                }
            }
        }
        item(key = "pdr-quote", span = { GridItemSpan(maxLineSpan) }) {
            val quote = MedicinePdrQuotes.first { it.point == tab }
            PdrQuoteCard(quote, points[quote.point])
        }
        item(key = "moz-head", span = { GridItemSpan(maxLineSpan) }) {
            Text("НАКАЗ МОЗ № 441 ВІД 09.03.2022 · ${Medicine.chapters.size} ТЕМ", style = ZnakyType.caption, color = c.textTertiary, modifier = Modifier.padding(start = 4.dp, top = 10.dp))
        }
        itemsIndexed(Medicine.chapters, key = { _, ch -> ch.id }) { i, ch ->
            Column(
                Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(c.surface)
                    .clickable(role = Role.Button, onClickLabel = "Відкрити «${ch.title}»") { opened = ch.id }
                    .padding(6.dp),
            ) {
                Box(Modifier.fillMaxWidth().aspectRatio(ART_RATIO).clip(RoundedCornerShape(15.dp)).background(artBg)) {
                    Image(
                        painterResource(medicineArt(ch.art, c.isDark)),
                        contentDescription = ch.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Text(
                        "${i + 1}",
                        style = ZnakyType.caption,
                        color = c.link,
                        modifier = Modifier.align(Alignment.TopStart).padding(7.dp).clip(CircleShape).background(c.surface).padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
                Column(Modifier.padding(start = 6.dp, end = 6.dp, top = 8.dp, bottom = 4.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(ch.title, style = ZnakyType.footnote, color = c.textPrimary, minLines = 2, maxLines = 2, overflow = TextOverflow.Ellipsis)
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
        ZSheet(onDismiss = { opened = null }) {
            Column(
                Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(ch.title, style = ZnakyType.title2, color = c.textPrimary)
                Image(
                    painterResource(medicineArt(ch.art, c.isDark)),
                    contentDescription = ch.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxWidth().aspectRatio(ART_RATIO).clip(RoundedCornerShape(22.dp)).background(artBg),
                )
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

/** Width : height of the 3D pictures (all rendered with one camera, so they share one size). */
private const val ART_RATIO = 1.4f

/** One point of ПДР, whole: the first paragraph, lettered sub-items а), б)… and notes, verbatim. */
@Composable
private fun PdrQuoteCard(quote: PdrQuote, point: PdrPoint?) {
    val c = ZnakyTheme.colors
    val mark = if (c.isDark) Color(0xFF4A4020) else Color(0xFFFFF1B8)
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(c.surface).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Pill("ПДР, п. ${quote.point}", background = c.primaryTint, contentColor = c.link)
            Text(quote.title, style = ZnakyType.subhead.copy(fontWeight = FontWeight.SemiBold), color = c.textPrimary, modifier = Modifier.weight(1f))
        }
        point?.blocks?.forEach { b ->
            val tinted = quote.highlight != null && b.text.startsWith(quote.highlight)
            val body = Modifier.fillMaxWidth().let { if (tinted) it.clip(RoundedCornerShape(8.dp)).background(mark).padding(horizontal = 6.dp, vertical = 3.dp) else it }
            when (b.t) {
                "li" -> Text(
                    buildAnnotatedString {
                        withStyle(SpanStyle(color = c.link, fontWeight = FontWeight.SemiBold)) { append(b.mark.orEmpty()) }
                        append(" ")
                        append(b.text)
                    },
                    style = ZnakyType.callout,
                    color = c.textPrimary,
                    modifier = body,
                )
                "note" -> Text(b.text, style = ZnakyType.callout.copy(fontWeight = FontWeight.SemiBold), color = c.textPrimary, modifier = body)
                "table" -> b.rows.forEach { r -> Text(r.joinToString("  ·  "), style = ZnakyType.callout, color = c.textPrimary) }
                else -> Text(b.text, style = ZnakyType.callout, color = c.textPrimary, modifier = body)
            }
        }
    }
}
