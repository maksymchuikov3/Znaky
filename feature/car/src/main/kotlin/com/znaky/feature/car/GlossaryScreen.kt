package com.znaky.feature.car

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.znaky.core.designsystem.R as DsR
import com.znaky.core.designsystem.component.SearchField
import com.znaky.core.designsystem.component.TopBar
import com.znaky.core.designsystem.theme.ZnakyTheme
import com.znaky.core.designsystem.theme.ZnakyType
import java.text.Collator
import java.util.Locale

internal data class GlossaryTerm(
    val term: String,
    val category: TermCategory,
    val text: String,
    val source: String,
    val see: String? = null,
    val synonyms: String? = null,
)

private fun String.norm() = lowercase(Locale.ROOT).replace("’", "").replace("'", "").replace("ʼ", "")

private val ukCollator: Collator = Collator.getInstance(Locale.forLanguageTag("uk"))

/** Filters by chapter and query; name matches come first, then matches in the explanation. */
internal fun filterGlossary(terms: List<GlossaryTerm>, category: TermCategory?, query: String): List<GlossaryTerm> {
    val q = query.trim().norm()
    return terms
        .filter { category == null || it.category == category }
        .filter { q.isEmpty() || it.term.norm().contains(q) || it.text.norm().contains(q) || it.synonyms?.norm()?.contains(q) == true }
        .sortedWith(
            compareBy<GlossaryTerm> {
                val n = it.term.norm()
                when {
                    q.isEmpty() -> 0
                    n.startsWith(q) -> 0
                    n.contains(q) -> 1
                    it.synonyms?.norm()?.contains(q) == true -> 1
                    else -> 2
                }
            }.thenComparator { a, b -> ukCollator.compare(a.term, b.term) },
        )
}

/**
 * «Словник водія»: two game tiles on top («Вгадай термін» and «Картки»), search, chapter chips and
 * a list of short term rows. Tapping a term raises its full explanation from the bottom.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun GlossaryScreen(onBack: () -> Unit, onQuiz: (chapter: String?) -> Unit, onCards: (chapter: String?) -> Unit) {
    val c = ZnakyTheme.colors
    var query by rememberSaveable { mutableStateOf("") }
    var chapterName by rememberSaveable { mutableStateOf<String?>(null) }
    var openedTerm by rememberSaveable { mutableStateOf<String?>(null) }
    val chapter = chapterName?.let { TermCategory.valueOf(it) }
    val results = remember(query, chapter) { filterGlossary(GlossaryTerms, chapter, query) }
    val grouped = remember(results, query) {
        if (query.isBlank()) results.groupBy { it.term.first().uppercaseChar().toString() } else mapOf("" to results)
    }
    val context = LocalContext.current
    val best = remember { GlossaryScores.best(context) }

    LazyColumn(Modifier.fillMaxSize().background(c.background).statusBarsPadding()) {
        item(key = "top") { TopBar(onBack = onBack) }
        item(key = "title") {
            Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Словник водія", style = ZnakyType.largeTitle, color = c.textPrimary, modifier = Modifier.semantics { heading() })
                Text("${termsCount(GlossaryTerms.size)} простими словами: ПДР, будова авто, мото і човни", style = ZnakyType.callout, color = c.textSecondary)
            }
        }
        item(key = "games") {
            Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GameTile(
                    title = "Вгадай термін",
                    subtitle = if (best > 0) "Рекорд: $best з $QUIZ_ROUNDS" else "Читаєш пояснення, обираєш слово",
                    icon = DsR.drawable.ph_seal_question,
                    hue = Color(0xFFE0707E),
                    onClick = { onQuiz(chapterName) },
                    modifier = Modifier.weight(1f),
                )
                GameTile(
                    title = "Картки",
                    subtitle = "Гортай і перевіряй, що пам'ятаєш",
                    icon = DsR.drawable.ph_cards,
                    hue = GlossaryAccent,
                    onClick = { onCards(chapterName) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
        item(key = "search") {
            SearchField(query, { query = it }, "Пошук: кліренс, ABS, транець…", Modifier.padding(top = 16.dp))
        }
        item(key = "chips") { ChapterChips(chapter) { chapterName = it?.name } }
        if (chapter != null && query.isBlank()) {
            item(key = "intro:${chapter.name}") {
                Text(chapter.intro, style = ZnakyType.subhead, color = c.textSecondary, modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 4.dp))
            }
        }
        item(key = "count") {
            Text(
                if (results.isEmpty()) "Нічого не знайдено. Спробуйте інше слово." else termsCount(results.size).uppercase(),
                style = if (results.isEmpty()) ZnakyType.callout else ZnakyType.caption,
                color = c.textTertiary,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
            )
        }
        grouped.forEach { (letter, terms) ->
            if (letter.isNotEmpty()) {
                item(key = "L-$letter") {
                    Text(
                        letter,
                        style = ZnakyType.headline,
                        color = c.textTertiary,
                        modifier = Modifier.padding(start = 22.dp, top = 12.dp, bottom = 4.dp).semantics { heading() },
                    )
                }
            }
            items(terms, key = { "T-${it.term}" }) { t -> TermRow(t, showChapter = chapter == null) { openedTerm = t.term } }
        }
        item(key = "note") {
            Text(
                "Визначення з ПДР (п. 1.10) переказані своїми словами. Офіційне формулювання дивіться в тексті Правил дорожнього руху України.",
                style = ZnakyType.footnote,
                color = c.textTertiary,
                modifier = Modifier.padding(20.dp).navigationBarsPadding(),
            )
        }
    }

    val index = results.indexOfFirst { it.term == openedTerm }
    val opened = results.getOrNull(index) ?: GlossaryTerms.firstOrNull { it.term == openedTerm }
    if (opened != null) {
        val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(onDismissRequest = { openedTerm = null }, sheetState = sheet, containerColor = c.surface) {
            TermSheet(
                term = opened,
                onPrevious = results.getOrNull(index - 1)?.let { prev -> { openedTerm = prev.term } },
                onNext = results.getOrNull(index + 1)?.let { next -> { openedTerm = next.term } },
                onQuiz = {
                    openedTerm = null
                    onQuiz(opened.category.name)
                },
            )
        }
    }
}

@Composable
private fun GameTile(title: String, subtitle: String, icon: Int, hue: Color, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val c = ZnakyTheme.colors
    Column(
        modifier
            .clip(RoundedCornerShape(22.dp))
            .background(softOf(hue, c.isDark))
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 118.dp)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(
            Modifier.size(42.dp).clip(CircleShape).background(if (c.isDark) Color.White.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.7f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(painterResource(icon), contentDescription = null, tint = inkOf(hue, c.isDark), modifier = Modifier.size(24.dp))
        }
        Spacer(Modifier.height(4.dp))
        Text(title, style = ZnakyType.headline, color = c.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(subtitle, style = ZnakyType.footnote, color = c.textSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun ChapterChips(selected: TermCategory?, onSelect: (TermCategory?) -> Unit) {
    val c = ZnakyTheme.colors
    val stripState = androidx.compose.foundation.lazy.rememberLazyListState()
    androidx.compose.foundation.layout.Column {
    LazyRow(
        Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 0.dp),
        state = stripState,
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item(key = "all") {
            Chip("Усі · ${GlossaryTerms.size}", null, GlossaryAccent, selected == null) { onSelect(null) }
        }
        items(TermCategory.entries, key = { it.name }) { ch ->
            val s = ch.style
            val on = ch == selected
            Chip("${s.short} · ${GlossaryTerms.count { it.category == ch }}", s.icon, s.hue, on) { onSelect(if (on) null else ch) }
        }
    }
    com.znaky.core.designsystem.component.ScrollTrack(stripState)
    }
}

@Composable
private fun Chip(label: String, icon: Int?, hue: Color, on: Boolean, onClick: () -> Unit) {
    val c = ZnakyTheme.colors
    val bg by animateColorAsState(if (on) softOf(hue, c.isDark) else c.surface, label = "chip")
    Row(
        Modifier
            .clip(CircleShape)
            .background(bg)
            .border(if (on) 1.5.dp else 0.dp, if (on) inkOf(hue, c.isDark) else Color.Transparent, CircleShape)
            .clickable(role = Role.Tab, onClick = onClick)
            .semantics { selected = on }
            .heightIn(min = 40.dp)
            .padding(start = if (icon != null) 10.dp else 14.dp, end = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (icon != null) Icon(painterResource(icon), contentDescription = null, tint = inkOf(hue, c.isDark), modifier = Modifier.size(18.dp))
        Text(label, style = ZnakyType.footnote, color = if (on) c.textPrimary else c.textSecondary, maxLines = 1)
    }
}

@Composable
private fun TermRow(t: GlossaryTerm, showChapter: Boolean, onClick: () -> Unit) {
    val c = ZnakyTheme.colors
    val s = t.category.style
    Row(
        Modifier
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(c.surface)
            .clickable(role = Role.Button, onClickLabel = "Відкрити пояснення", onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.size(40.dp).clip(CircleShape).background(s.soft(c.isDark)), contentAlignment = Alignment.Center) {
            if (showChapter) {
                Icon(painterResource(s.icon), contentDescription = null, tint = s.ink(c.isDark), modifier = Modifier.size(22.dp))
            } else {
                Text(t.term.first().uppercase(), style = ZnakyType.headline, color = s.ink(c.isDark))
            }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(t.term, style = ZnakyType.headline, color = c.textPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(t.text, style = ZnakyType.subhead, color = c.textSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        Icon(painterResource(DsR.drawable.ph_caret_right), contentDescription = null, tint = c.textTertiary, modifier = Modifier.size(18.dp))
    }
}

/** The term's full card inside the bottom sheet. */
@Composable
private fun TermSheet(term: GlossaryTerm, onPrevious: (() -> Unit)?, onNext: (() -> Unit)?, onQuiz: () -> Unit) {
    val c = ZnakyTheme.colors
    val s = term.category.style
    Column(
        Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .heightIn(max = 620.dp)
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            Modifier.clip(CircleShape).background(s.soft(c.isDark)).padding(start = 8.dp, end = 12.dp, top = 5.dp, bottom = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(painterResource(s.icon), contentDescription = null, tint = s.ink(c.isDark), modifier = Modifier.size(18.dp))
            Text(term.category.title, style = ZnakyType.footnote, color = s.ink(c.isDark))
        }
        Text(term.term, style = ZnakyType.title, color = c.textPrimary, modifier = Modifier.semantics { heading() })
        Text(term.text, style = ZnakyType.body, color = c.textPrimary)
        if (term.synonyms != null) InfoLine("Також кажуть", term.synonyms)
        if (term.see != null) InfoLine("Дивись також", term.see)
        InfoLine("Джерело", term.source)
        Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SheetButton("Попередній", DsR.drawable.ph_caret_left, onPrevious, Modifier.weight(1f))
            SheetButton("Наступний", DsR.drawable.ph_caret_right, onNext, Modifier.weight(1f), iconAfter = true)
        }
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(Color(0xFFE0707E))
                .clickable(role = Role.Button, onClick = onQuiz)
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(painterResource(DsR.drawable.ph_seal_question), contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
            Text("Перевірити себе: «${s.short}»", style = ZnakyType.headline, color = Color.White, modifier = Modifier.padding(start = 8.dp), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun InfoLine(label: String, value: String) {
    val c = ZnakyTheme.colors
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(c.surfaceMuted).padding(horizontal = 12.dp, vertical = 9.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(label.uppercase(), style = ZnakyType.caption, color = c.textTertiary)
        Text(value, style = ZnakyType.subhead.copy(fontWeight = FontWeight.SemiBold), color = c.textSecondary)
    }
}

@Composable
private fun SheetButton(text: String, icon: Int, onClick: (() -> Unit)?, modifier: Modifier, iconAfter: Boolean = false) {
    val c = ZnakyTheme.colors
    val enabled = onClick != null
    val tint = if (enabled) c.onPrimaryTint else c.textTertiary.copy(alpha = 0.5f)
    Row(
        modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (enabled) c.primaryTint else c.surfaceMuted)
            .clickable(enabled = enabled, role = Role.Button) { onClick?.invoke() },
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (!iconAfter) Icon(painterResource(icon), contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
        Text(text, style = ZnakyType.bodyStrong, color = tint, modifier = Modifier.padding(horizontal = 6.dp))
        if (iconAfter) Icon(painterResource(icon), contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
    }
}

internal fun termsCount(n: Int): String {
    val f = n % 10
    val h = n % 100
    val word = when {
        f == 1 && h != 11 -> "термін"
        f in 2..4 && h !in 12..14 -> "терміни"
        else -> "термінів"
    }
    return "$n $word"
}
