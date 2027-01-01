package com.znaky.feature.car

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.znaky.core.designsystem.R as DsR
import com.znaky.core.designsystem.component.ScrollTopButton
import com.znaky.core.designsystem.component.SearchField
import com.znaky.core.designsystem.component.TopBar
import com.znaky.core.designsystem.component.ZSheet
import com.znaky.core.designsystem.theme.ZnakyTheme
import com.znaky.core.designsystem.theme.ZnakyType
import com.znaky.core.domain.repository.SettingsRepository
import com.znaky.core.model.Vehicle
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * «Словник водія» (variant A, 2026-12-13): search first, chapter chips, both games in one row and a plain
 * list with a picture or the chapter icon. A term opens as a sheet: name, definition, picture, related terms.
 */
@Composable
internal fun GlossaryScreen(
    onBack: () -> Unit,
    onQuiz: (chapter: String?) -> Unit,
    onCards: (chapter: String?) -> Unit,
    viewModel: GlossaryViewModel = hiltViewModel(),
) {
    val c = ZnakyTheme.colors
    var query by rememberSaveable { mutableStateOf("") }
    // Opens on the shelf of the learner's licence (Човен for skippers, Мото for A/A1) until a tab is tapped.
    val home by viewModel.homeShelf.collectAsStateWithLifecycle()
    var chosenShelf by rememberSaveable { mutableStateOf<String?>(null) }
    val shelfName = chosenShelf ?: home.name
    var chapterName by rememberSaveable { mutableStateOf<String?>(null) }
    var openedTerm by rememberSaveable { mutableStateOf<String?>(null) }
    val shelf = GlossaryShelf.valueOf(shelfName)
    // «Мото» and «Човен» are one chapter each; under «Авто» a chapter chip narrows the list.
    val chapter = shelf.chapter ?: chapterName?.let { TermCategory.valueOf(it) }
    val chapterKey = chapter?.name
    val results = remember(query, shelf, chapter) {
        // Browsing stays on the chosen shelf; a typed query looks through every term.
        if (query.isBlank()) filterGlossary(shelfTerms(GlossaryTerms, shelf), chapter, "")
        else filterGlossary(GlossaryTerms, chapter.takeIf { shelf == GlossaryShelf.CAR }, query)
    }
    val grouped = remember(results, query) {
        if (query.isBlank()) results.groupBy { it.term.first().uppercaseChar().toString() } else mapOf("" to results)
    }

    val list = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val showTop by remember { derivedStateOf { list.firstVisibleItemIndex > 8 } }
    Box(Modifier.fillMaxSize().background(c.background)) {
        LazyColumn(Modifier.fillMaxSize().statusBarsPadding(), state = list) {
            item(key = "top") { TopBar(onBack = onBack) }
            item(key = "title") {
                Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Словник водія", style = ZnakyType.largeTitle, color = c.textPrimary, modifier = Modifier.semantics { heading() })
                    Text("${termsCount(GlossaryTerms.size)} · ${GlossaryTerms.count { it.official }} з офіційних правил дослівно", style = ZnakyType.callout, color = c.textSecondary)
                }
            }
            item(key = "search") {
                SearchField(query, { query = it }, "Термін, скорочення або синонім", Modifier.padding(top = 14.dp), outlined = true)
            }
            item(key = "shelves") {
                ShelfTabs(shelf) {
                    chosenShelf = it.name
                    chapterName = null
                }
            }
            if (shelf == GlossaryShelf.CAR) item(key = "chips") { ChapterChips(chapter) { chapterName = it?.name } }
            if (query.isBlank()) {
                item(key = "games") {
                    Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GameButton("Вгадати термін", DsR.drawable.ph_seal_question, Modifier.weight(1f)) { onQuiz(chapterKey) }
                        GameButton("Картки", DsR.drawable.ph_cards, Modifier.weight(1f)) { onCards(chapterKey) }
                    }
                }
            }
            if (chapter != null && query.isBlank()) {
                item(key = "intro:${chapter.name}") {
                    Text(chapter.intro, style = ZnakyType.subhead, color = c.textSecondary, modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp))
                }
            }
            if (query.isNotBlank()) {
                item(key = "count") {
                    Text(
                        if (results.isEmpty()) "Нічого не знайдено. Пошук розуміє скорочення (ABS, ESP), синоніми й помилку в одну літеру." else matchSummary(results, query),
                        style = ZnakyType.footnote,
                        color = c.textTertiary,
                        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 4.dp),
                    )
                }
            }
            grouped.forEach { (letter, terms) ->
                if (letter.isNotEmpty()) {
                    item(key = "L-$letter") {
                        Text(
                            letter,
                            style = ZnakyType.caption.copy(fontWeight = FontWeight.Bold),
                            color = c.textTertiary,
                            modifier = Modifier.padding(start = 20.dp, top = 14.dp, bottom = 2.dp).semantics { heading() },
                        )
                    }
                }
                items(terms, key = { "T-${it.term}" }) { t -> TermRow(t, query) { openedTerm = t.term } }
            }
            if (query.isNotBlank() && results.isNotEmpty()) {
                item(key = "hint") {
                    Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 18.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("НЕМАЄ ПОТРІБНОГО?", style = ZnakyType.caption.copy(fontWeight = FontWeight.Bold), color = c.textTertiary)
                        Text("Пошук розуміє скорочення (ABS, ESP), синоніми й помилки в одну літеру.", style = ZnakyType.subhead, color = c.textSecondary)
                    }
                }
            }
            item(key = "note") {
                Text(
                    "Терміни Правил і поняття з інших розділів ПДР наведені дослівно з чинної редакції Правил дорожнього руху України. Терміни для малих суден з позначкою ПСВВШУ чи «Правила» — дослівно з Правил судноплавства на внутрішніх водних шляхах України та типової форми правил плавання. Решта — довідка застосунку, вона не є офіційним текстом. Малюнки власні.",
                    style = ZnakyType.footnote,
                    color = c.textTertiary,
                    modifier = Modifier.padding(20.dp).navigationBarsPadding(),
                )
            }
        }
        AnimatedVisibility(
            showTop,
            modifier = Modifier.align(Alignment.BottomEnd).navigationBarsPadding().padding(20.dp),
            enter = fadeIn() + scaleIn(),
            exit = fadeOut() + scaleOut(),
        ) {
            ScrollTopButton { scope.launch { list.animateScrollToItem(0) } }
        }
    }

    // As in the mockup («12 / 117»): with no chapter or query chosen, ‹ › page through the term's own chapter.
    val openedAny = GlossaryTerms.firstOrNull { it.term == openedTerm }
    val pages = remember(results, openedAny?.category, query, chapter) {
        if (openedAny != null && chapter == null && query.isBlank()) results.filter { it.category == openedAny.category } else results
    }
    val index = pages.indexOfFirst { it.term == openedTerm }
    val opened = pages.getOrNull(index) ?: openedAny
    if (opened != null) {
        ZSheet(onDismiss = { openedTerm = null }) {
            TermSheet(
                term = opened,
                position = if (index >= 0) index + 1 to pages.size else null,
                onPrevious = pages.getOrNull(index - 1)?.takeIf { index > 0 }?.let { prev -> { openedTerm = prev.term } },
                onNext = pages.getOrNull(index + 1)?.takeIf { index >= 0 }?.let { next -> { openedTerm = next.term } },
                onOpen = { name -> openedTerm = name },
                onClose = { openedTerm = null },
                onQuiz = {
                    openedTerm = null
                    onQuiz(opened.category.name)
                },
            )
        }
    }
}

@Composable
private fun GameButton(title: String, icon: Int, modifier: Modifier, onClick: () -> Unit) {
    val c = ZnakyTheme.colors
    Row(
        modifier
            .heightIn(min = 44.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(c.primaryTint)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(painterResource(icon), contentDescription = null, tint = c.onPrimaryTint, modifier = Modifier.size(18.dp))
        Text(title, style = ZnakyType.subhead.copy(fontWeight = FontWeight.SemiBold), color = c.onPrimaryTint, modifier = Modifier.padding(start = 6.dp), maxLines = 1)
    }
}

/** Авто / Мото / Човен, with the same icons and colours as the switch on home and the number of terms. */
@Composable
private fun ShelfTabs(selected: GlossaryShelf, onSelect: (GlossaryShelf) -> Unit) {
    val c = ZnakyTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 12.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(c.surfaceMuted)
            .padding(4.dp)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        GlossaryShelf.entries.forEach { sh ->
            val on = sh == selected
            val look = sh.look
            val bg by animateColorAsState(if (on) softOf(look.hue, c.isDark) else Color.Transparent, label = "shelf")
            Row(
                Modifier
                    .weight(1f)
                    .heightIn(min = 44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(bg)
                    .selectable(selected = on, role = Role.Tab) { if (!on) onSelect(sh) }
                    .padding(horizontal = 6.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(painterResource(look.icon), contentDescription = null, tint = if (on) inkOf(look.hue, c.isDark) else c.textTertiary, modifier = Modifier.size(20.dp))
                Text(
                    sh.label,
                    style = ZnakyType.subhead.copy(fontWeight = FontWeight.SemiBold),
                    color = if (on) c.textPrimary else c.textSecondary,
                    maxLines = 1,
                    modifier = Modifier.padding(start = 6.dp),
                )
                Text(
                    shelfTerms(GlossaryTerms, sh).size.toString(),
                    style = ZnakyType.footnote,
                    color = if (on) inkOf(look.hue, c.isDark) else c.textTertiary,
                    maxLines = 1,
                    modifier = Modifier.padding(start = 5.dp),
                )
            }
        }
    }
}

@Composable
private fun ChapterChips(selected: TermCategory?, onSelect: (TermCategory?) -> Unit) {
    LazyRow(
        Modifier.fillMaxWidth().padding(top = 12.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        item(key = "all") { Chip("Усі", GlossaryAccent, selected == null) { onSelect(null) } }
        items(CarChapters, key = { it.name }) { ch ->
            val on = ch == selected
            Chip(ch.style.short, ch.style.hue, on) { onSelect(if (on) null else ch) }
        }
    }
}

@Composable
private fun Chip(label: String, hue: Color, on: Boolean, onClick: () -> Unit) {
    val c = ZnakyTheme.colors
    val bg by animateColorAsState(if (on) inkOf(hue, c.isDark) else c.surfaceMuted, label = "chip")
    Box(
        Modifier
            .clip(CircleShape)
            .background(bg)
            .clickable(role = Role.Tab, onClick = onClick)
            .semantics { selected = on }
            .heightIn(min = 36.dp)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, style = ZnakyType.footnote.copy(fontWeight = FontWeight.SemiBold), color = if (on) (if (c.isDark) Color(0xFF16171A) else Color.White) else c.textSecondary, maxLines = 1)
    }
}

/** Highlights [query] inside [text] (case and apostrophes ignored). */
@Composable
private fun highlighted(text: String, query: String): androidx.compose.ui.text.AnnotatedString {
    val c = ZnakyTheme.colors
    val q = query.trim()
    val at = if (q.isEmpty()) -1 else text.lowercase(Locale.ROOT).indexOf(q.lowercase(Locale.ROOT))
    return androidx.compose.ui.text.buildAnnotatedString {
        append(text)
        if (at >= 0) addStyle(androidx.compose.ui.text.SpanStyle(background = if (c.isDark) Color(0xFF7A6420) else Color(0xFFF3D98A)), at, at + q.length)
    }
}

@Composable
private fun TermRow(t: GlossaryTerm, query: String, onClick: () -> Unit) {
    val c = ZnakyTheme.colors
    val bySynonym = matchedBySynonym(t, query)
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClickLabel = "Відкрити пояснення", onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        TermThumb(t)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(highlighted(t.term, query), style = ZnakyType.headline, color = c.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                if (t.official) Badge(t.officialBadge, Color(0xFF5B7BC0))
            }
            if (bySynonym) {
                Text(highlighted("також: ${t.synonyms}", query), style = ZnakyType.footnote, color = c.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            } else {
                Text(t.text.replace('\n', ' '), style = ZnakyType.footnote, color = c.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

/** 48 dp square: the term's own picture, or the chapter icon on its pastel. */
@Composable
private fun TermThumb(t: GlossaryTerm) {
    val c = ZnakyTheme.colors
    val s = t.category.style
    if (t.picture != null) {
        GlossaryPicture(t.picture, c.isDark, t.term, Modifier.size(48.dp), corner = 12, ratio = null, sample = 4)
    } else {
        Box(Modifier.size(48.dp).clip(RoundedCornerShape(12.dp)).background(s.soft(c.isDark)), contentAlignment = Alignment.Center) {
            Icon(painterResource(s.icon), contentDescription = null, tint = s.ink(c.isDark), modifier = Modifier.size(22.dp))
        }
    }
}

/** The term's card in the bottom sheet: name → definition → picture → related. */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun TermSheet(
    term: GlossaryTerm,
    position: Pair<Int, Int>?,
    onPrevious: (() -> Unit)?,
    onNext: (() -> Unit)?,
    onOpen: (String) -> Unit,
    onClose: () -> Unit,
    onQuiz: () -> Unit,
) {
    val c = ZnakyTheme.colors
    val s = term.category.style
    Column(Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(
                    Modifier.clip(CircleShape).background(s.soft(c.isDark)).padding(start = 8.dp, end = 12.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(painterResource(s.icon), contentDescription = null, tint = s.ink(c.isDark), modifier = Modifier.size(16.dp))
                    Text(s.short, style = ZnakyType.footnote.copy(fontWeight = FontWeight.SemiBold), color = s.ink(c.isDark))
                }
                Spacer(Modifier.weight(1f))
                Box(
                    Modifier.size(28.dp).clip(CircleShape).background(c.surfaceMuted).clickable(role = Role.Button, onClickLabel = "Закрити", onClick = onClose),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(painterResource(DsR.drawable.ph_x), contentDescription = "Закрити", tint = c.textSecondary, modifier = Modifier.size(14.dp))
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(term.term, style = ZnakyType.title, color = c.textPrimary, modifier = Modifier.semantics { heading() })
                if (term.synonyms != null && !term.official) Text("також: ${term.synonyms}", style = ZnakyType.subhead, color = c.textSecondary)
            }
            if (term.official) OfficialQuote(term) else Definition(term.text)
            if (term.picture != null) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (term.picture in GlossaryScenes) GlossaryMovingPicture(term.picture, c.isDark, term.term) else GlossaryPicture(term.picture, c.isDark, term.term)
                    Text(
                        "Мал. ${GlossaryPictureNumbers[term.term]} · ${term.term}",
                        style = ZnakyType.footnote.copy(fontStyle = androidx.compose.ui.text.font.FontStyle.Italic),
                        color = c.textTertiary,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    )
                }
            }
            if (!term.official) Text(if (term.category == TermCategory.WATER) "Довідка застосунку, не текст правил" else "Довідка застосунку, не текст ПДР", style = ZnakyType.footnote, color = c.textTertiary)
            val related = relatedItems(term.see)
            if (related.isNotEmpty()) {
                Text("ПОВ’ЯЗАНІ", style = ZnakyType.caption.copy(fontWeight = FontWeight.Bold), color = c.textTertiary, modifier = Modifier.padding(top = 4.dp))
                androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    related.forEach { name ->
                        val target = GlossaryTerms.firstOrNull { it.term.equals(name, ignoreCase = true) }
                        RelatedChip(name, target?.let { t -> { onOpen(t.term) } })
                    }
                }
            }
        }
        Box(Modifier.padding(top = 16.dp).fillMaxWidth().height(1.dp).background(c.separator))
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            NavCircle(DsR.drawable.ph_caret_left, "Попередній термін", onPrevious)
            if (position != null) {
                Text("${position.first} / ${position.second}", style = ZnakyType.footnote.copy(fontWeight = FontWeight.SemiBold), color = c.textSecondary, modifier = Modifier.padding(horizontal = 2.dp))
            }
            NavCircle(DsR.drawable.ph_caret_right, "Наступний термін", onNext)
            Spacer(Modifier.weight(1f))
            Row(
                Modifier
                    .heightIn(min = 40.dp)
                    .clip(CircleShape)
                    .border(1.5.dp, c.onPrimaryTint, CircleShape)
                    .clickable(role = Role.Button, onClick = onQuiz)
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(painterResource(DsR.drawable.ph_seal_question), contentDescription = null, tint = c.onPrimaryTint, modifier = Modifier.size(16.dp))
                Text("Перевірити себе", style = ZnakyType.subhead.copy(fontWeight = FontWeight.SemiBold), color = c.onPrimaryTint, maxLines = 1)
            }
        }
    }
}

/** The app's own text; «1) … 2) …» meanings become a numbered list. */
@Composable
private fun Definition(text: String) {
    val c = ZnakyTheme.colors
    val (lead, meanings) = splitMeanings(text)
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(lead, style = ZnakyType.body, color = c.textPrimary)
        meanings.forEachIndexed { i, m ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("${i + 1}.", style = ZnakyType.body.copy(fontWeight = FontWeight.SemiBold), color = c.textSecondary)
                Text(m, style = ZnakyType.body, color = c.textPrimary)
            }
        }
    }
}

@Composable
private fun RelatedChip(name: String, onClick: (() -> Unit)?) {
    val c = ZnakyTheme.colors
    Row(
        Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (onClick != null) c.primaryTint else c.surfaceMuted)
            .clickable(enabled = onClick != null, role = Role.Button) { onClick?.invoke() }
            .heightIn(min = 34.dp)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (onClick == null) Icon(painterResource(DsR.drawable.ph_book_open_text), contentDescription = null, tint = c.textSecondary, modifier = Modifier.size(14.dp))
        Text(name, style = ZnakyType.footnote.copy(fontWeight = FontWeight.SemiBold), color = if (onClick != null) c.onPrimaryTint else c.textSecondary)
        if (onClick != null) Icon(painterResource(DsR.drawable.ph_caret_right), contentDescription = null, tint = c.onPrimaryTint, modifier = Modifier.size(12.dp))
    }
}

@Composable
private fun NavCircle(icon: Int, description: String, onClick: (() -> Unit)?) {
    val c = ZnakyTheme.colors
    Box(
        Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(c.surfaceMuted)
            .clickable(enabled = onClick != null, role = Role.Button, onClickLabel = description) { onClick?.invoke() },
        contentAlignment = Alignment.Center,
    ) {
        Icon(painterResource(icon), contentDescription = description, tint = if (onClick != null) c.textSecondary else c.textTertiary.copy(alpha = 0.4f), modifier = Modifier.size(18.dp))
    }
}

/** Verbatim text of the Rules: a quote block with its point number. */
/** Sources whose terms come from a «term - definition» list. */
private val DefinitionLists = setOf("ПСВВШУ п. 1.1", "ПСВВШУ п. 6.1.4")

@Composable
private fun OfficialQuote(term: GlossaryTerm) {
    val c = ZnakyTheme.colors
    val blue = Color(0xFF5B7BC0)
    // Definitions lists («term - text;»): the term is printed before its text, as in the rules.
    val list = term.category == TermCategory.PDR || term.source in DefinitionLists || term.source.startsWith("Типова форма")
    val text = if (list) {
        androidx.compose.ui.text.buildAnnotatedString {
            val head = term.synonyms?.substringAfterLast(", ")?.takeIf { term.term.lowercase() != it && it.first().isLowerCase() } ?: term.term.removeSuffix(" (судноплавство)").lowercase()
            pushStyle(androidx.compose.ui.text.SpanStyle(fontWeight = FontWeight.Bold))
            append(head)
            pop()
            append(" — ")
            append(term.text)
        }
    } else {
        androidx.compose.ui.text.AnnotatedString(term.text)
    }
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
        Box(Modifier.width(3.dp).fillMaxHeight().clip(RoundedCornerShape(2.dp)).background(blue))
        Column(Modifier.padding(start = 12.dp, top = 2.dp, bottom = 2.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Icon(painterResource(DsR.drawable.ph_book_open_text), contentDescription = null, tint = if (c.isDark) Color(0xFFA9BCEA) else blue, modifier = Modifier.size(14.dp))
                Text("${term.source.uppercase()} · ДОСЛІВНО", style = ZnakyType.caption.copy(fontWeight = FontWeight.Bold), color = if (c.isDark) Color(0xFFA9BCEA) else blue)
            }
            Text(text, style = ZnakyType.body, color = c.textPrimary)
        }
    }
}

@Composable
private fun Badge(text: String, hue: Color) {
    val c = ZnakyTheme.colors
    Text(
        text,
        style = ZnakyType.caption.copy(fontWeight = FontWeight.Bold),
        color = if (c.isDark) Color(0xFFA9BCEA) else hue,
        modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(hue.copy(alpha = if (c.isDark) 0.25f else 0.14f)).padding(horizontal = 6.dp, vertical = 2.dp),
    )
}

/**
 * Own illustration from assets glossary/<id>_L|D.webp. [ratio] null fills [modifier]'s box (thumbnails);
 * [sample] decodes a smaller bitmap (4 → a quarter of each side) for list rows.
 */
@Composable
internal fun GlossaryPicture(
    id: String,
    dark: Boolean,
    description: String,
    modifier: Modifier = Modifier.fillMaxWidth(),
    corner: Int = 16,
    ratio: Float? = GLOSSARY_PICTURE_RATIO,
    sample: Int = 1,
) {
    val context = LocalContext.current
    val path = "glossary/${id}_${if (dark) "D" else "L"}.webp"
    var bitmap by remember(path, sample) { mutableStateOf<androidx.compose.ui.graphics.ImageBitmap?>(null) }
    androidx.compose.runtime.LaunchedEffect(path, sample) {
        bitmap = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            runCatching {
                val opts = android.graphics.BitmapFactory.Options().apply { inSampleSize = sample }
                context.assets.open(path).use { android.graphics.BitmapFactory.decodeStream(it, null, opts)?.asImageBitmap() }
            }.getOrNull()
        }
    }
    val box = (if (ratio != null) modifier.aspectRatio(ratio) else modifier).clip(RoundedCornerShape(corner.dp))
    val b = bitmap
    if (b == null) {
        Box(box.background(Color(0x14808080)))
    } else {
        androidx.compose.foundation.Image(b, contentDescription = description, modifier = box, contentScale = androidx.compose.ui.layout.ContentScale.Crop)
    }
}

internal const val GLOSSARY_PICTURE_RATIO = 312f / 170f


/** The glossary shelf that matches the licence chosen in onboarding: boat, motorcycle or car. */
@HiltViewModel
internal class GlossaryViewModel @Inject constructor(settings: SettingsRepository) : ViewModel() {
    val homeShelf: StateFlow<GlossaryShelf> = settings.licenseCategory
        .map { shelfFor(it.vehicle) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, GlossaryShelf.CAR)
}

internal fun shelfFor(vehicle: Vehicle): GlossaryShelf = when (vehicle) {
    Vehicle.BOAT -> GlossaryShelf.BOAT
    Vehicle.MOTO -> GlossaryShelf.MOTO
    Vehicle.CAR -> GlossaryShelf.CAR
}
