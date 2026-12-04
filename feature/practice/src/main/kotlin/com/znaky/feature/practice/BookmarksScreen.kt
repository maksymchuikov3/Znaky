package com.znaky.feature.practice

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.material.icons.rounded.Check
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.znaky.core.art.RoadSigns
import com.znaky.core.art.Situations3D
import com.znaky.core.designsystem.R
import com.znaky.core.designsystem.art.ArtImage
import com.znaky.core.designsystem.component.ButtonKind
import com.znaky.core.designsystem.component.LargeTitle
import com.znaky.core.designsystem.component.LoadingBox
import com.znaky.core.designsystem.component.SavedToastHost
import com.znaky.core.designsystem.component.SegmentedControl
import com.znaky.core.designsystem.component.rememberSavedToastState
import com.znaky.core.designsystem.component.TopBar
import com.znaky.core.designsystem.component.ZButton
import com.znaky.core.designsystem.theme.ZnakyTheme
import com.znaky.core.designsystem.theme.ZnakyType
import com.znaky.core.domain.repository.ProgressRepository
import com.znaky.core.domain.repository.QuestionRepository
import com.znaky.core.model.Question
import com.znaky.core.model.SavedPage
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@Immutable
data class BookmarkItem(val question: Question, val label: String)

/** A saved «Ситуації в 3D» scene. */
@Immutable
data class SavedSituation(val id: String, val title: String, val topic: String)

@HiltViewModel
class BookmarksViewModel @Inject constructor(
    private val progress: ProgressRepository,
    private val questions: QuestionRepository,
) : ViewModel() {
    val items: StateFlow<List<BookmarkItem>?> = combine(progress.observeBookmarks(), questions.observeTopics()) { ids, topics ->
        val labels = topics.associate { it.id to it.label() }
        questions.getQuestions(ids).map { BookmarkItem(it, labels[it.topicId].orEmpty()) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val situations: StateFlow<List<SavedSituation>> = progress.observeBookmarks()
        .map { ids -> ids.mapNotNull { Situations3D.fromBookmark(it) }.map { SavedSituation(it.id, it.title, it.topic.title) } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Theory pages saved in the reader, newest first. */
    val pages: StateFlow<List<SavedPage>> = progress.observeBookmarks()
        .map { ids -> ids.mapNotNull { SavedPage.fromBookmark(it) } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun removePage(page: SavedPage) {
        viewModelScope.launch { progress.setBookmarked(page.bookmarkId, false) }
    }

    fun removeSituation(id: String) {
        viewModelScope.launch { progress.setBookmarked(Situations3D.BOOKMARK_PREFIX + id, false) }
    }

    fun remove(id: String) {
        viewModelScope.launch { progress.setBookmarked(id, false) }
    }
}

private val Filters = listOf(null, "rules", "vehicle")

@Composable
internal fun BookmarksScreen(
    onBack: () -> Unit,
    onStart: (String?) -> Unit,
    onOpenSituation: (String) -> Unit = {},
    /** Opens a saved theory page in the reader: book, section, page. */
    onOpenPage: (String, Int, Int) -> Unit = { _, _, _ -> },
    viewModel: BookmarksViewModel = hiltViewModel(),
) {
    val items by viewModel.items.collectAsStateWithLifecycle()
    val situations by viewModel.situations.collectAsStateWithLifecycle()
    val pages by viewModel.pages.collectAsStateWithLifecycle()
    val all = items ?: return LoadingBox()
    val c = ZnakyTheme.colors
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val filter = Filters[tab]
    // Questions the user ticked to practise; empty means «all of them».
    var picked by rememberSaveable { mutableStateOf(listOf<String>()) }
    val shown = all.filter { filter == null || blockFilter(filter, it.question.block) }
    val total = all.size + situations.size + pages.size
    val counts = Filters.map { f -> all.count { f == null || blockFilter(f, it.question.block) } }
        .mapIndexed { i, n -> when (i) { 0 -> n + situations.size + pages.size; 1 -> n + pages.size; else -> n } }
    val toast = rememberSavedToastState()
    Box(Modifier.fillMaxSize().background(c.background)) {
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        LazyColumn(
            Modifier.weight(1f),
            contentPadding = PaddingValues(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item(key = "back") { TopBar(onBack = onBack, backLabel = "Тренування") }
            item(key = "title") {
                LargeTitle("Збережене", subtitle = if (total == 0) "Закладки для питань і ситуацій, до яких хочеться повернутись" else "Збережено: $total. Тут те, до чого ти хотів повернутись")
            }
            item(key = "segments") {
                SegmentedControl(
                    listOf("Усі · ${counts[0]}", "ПДР · ${counts[1]}", "Будова · ${counts[2]}"),
                    selectedIndex = tab,
                    onSelect = { tab = it },
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }
            if (pages.isNotEmpty() && tab != 2) {
                item(key = "pages") {
                    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("ТЕОРІЯ", style = ZnakyType.footnote, color = c.textTertiary, modifier = Modifier.padding(horizontal = 6.dp))
                        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(c.surface)) {
                            pages.forEachIndexed { i, p ->
                                if (i > 0) HorizontalDivider(Modifier.padding(start = 64.dp), thickness = 1.dp, color = c.separator)
                                PageRow(p, onOpen = { onOpenPage(p.book, p.section, p.page) }, onRemove = { viewModel.removePage(p); toast.show(false) })
                            }
                        }
                    }
                }
            }
            if (situations.isNotEmpty() && tab != 2) {
                item(key = "situations") {
                    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("СИТУАЦІЇ В 3D", style = ZnakyType.footnote, color = c.textTertiary, modifier = Modifier.padding(horizontal = 6.dp))
                        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(c.surface)) {
                            situations.forEachIndexed { i, sit ->
                                if (i > 0) HorizontalDivider(Modifier.padding(start = 64.dp), thickness = 1.dp, color = c.separator)
                                SituationRow(sit, onOpen = { onOpenSituation(sit.id) }, onRemove = { viewModel.removeSituation(sit.id); toast.show(false) })
                            }
                        }
                    }
                }
            }
            if (shown.isEmpty() && ((situations.isEmpty() && pages.isEmpty()) || tab == 2)) {
                item(key = "empty") { EmptySaved(tab = tab, onBack = onBack) }
            } else if (shown.isNotEmpty()) {
                item(key = "list") {
                    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp).clip(RoundedCornerShape(20.dp)).background(c.surface)) {
                        shown.forEachIndexed { i, item ->
                            if (i > 0) HorizontalDivider(Modifier.padding(start = 64.dp), thickness = 1.dp, color = c.separator)
                            val id = item.question.id
                            BookmarkRow(
                                item,
                                selected = id in picked,
                                onToggle = { picked = if (id in picked) picked - id else picked + id },
                                onRemove = { viewModel.remove(id); picked = picked - id; toast.show(false) },
                            )
                        }
                    }
                }
                item(key = "hint") {
                    Text(
                        "Торкніться питань, щоб вибрати, що пройти. Значок закладки прибирає питання",
                        style = ZnakyType.footnote,
                        color = c.textTertiary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
        if (shown.isNotEmpty()) {
            val chosen = picked.filter { id -> shown.any { it.question.id == id } }
            ZButton(
                if (chosen.isEmpty()) "Пройти всі ${shown.size}" else "Пройти вибрані ${chosen.size}",
                onClick = { onStart(if (chosen.isEmpty()) filter else "ids:" + chosen.joinToString(",")) },
                icon = Icons.Rounded.PlayArrow,
                modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 10.dp),
            )
        }
    }
    SavedToastHost(toast, Modifier.align(Alignment.BottomCenter))
    }
}

/** Friendly placeholder: a soft bookmark badge, what the section is for and how to fill it. */
@Composable
private fun EmptySaved(tab: Int, onBack: () -> Unit) {
    val c = ZnakyTheme.colors
    val dark = c.isDark
    val tint = if (dark) Color(0xFF6C86B8) else Color(0xFF3A68C6)
    val ring = if (dark) Color(0x336C86B8) else Color(0xFFE8EFFC)
    val (title, text) = when (tab) {
        1 -> "Серед правил поки нічого" to "Збережіть питання з правил, щоб швидко повернутись до складних місць."
        2 -> "З будови авто поки нічого" to "Зберігайте питання про будову, які хочеться повторити."
        else -> "Тут житимуть ваші закладки" to "Збережіть складне питання або ситуацію в 3D, і вони з’являться тут."
    }
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(Modifier.size(112.dp).clip(CircleShape).background(ring), contentAlignment = Alignment.Center) {
            Box(Modifier.size(76.dp).clip(CircleShape).background(c.surface), contentAlignment = Alignment.Center) {
                Icon(painterResource(R.drawable.ph_bookmark_simple), contentDescription = null, tint = tint, modifier = Modifier.size(40.dp))
            }
        }
        Text(title, style = ZnakyType.title2, color = c.textPrimary, textAlign = TextAlign.Center)
        Text(text, style = ZnakyType.callout, color = c.textSecondary, textAlign = TextAlign.Center)
        Row(
            Modifier.clip(RoundedCornerShape(14.dp)).background(c.surface).padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Rounded.Bookmark, contentDescription = null, tint = c.accent, modifier = Modifier.size(20.dp))
            Text("Натисніть закладку вгорі під час тренування", style = ZnakyType.footnote, color = c.textSecondary)
        }
        ZButton("До тренування", onClick = onBack, kind = ButtonKind.Tinted, modifier = Modifier.padding(top = 6.dp))
    }
}

@Composable
private fun PageRow(item: SavedPage, onOpen: () -> Unit, onRemove: () -> Unit) {
    val c = ZnakyTheme.colors
    Row(
        Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onOpen).padding(start = 14.dp, top = 12.dp, bottom = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(c.accent.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
            Icon(painterResource(R.drawable.ph_bookmark_simple), contentDescription = null, tint = c.accent, modifier = Modifier.size(20.dp))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(item.sectionTitle.uppercase(), style = ZnakyType.caption, color = c.textTertiary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(item.title, style = ZnakyType.bodyStrong, color = c.textPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        IconButton(onClick = onRemove) {
            Icon(Icons.Rounded.Bookmark, contentDescription = "Прибрати із закладок", tint = c.accent)
        }
    }
}

@Composable
private fun SituationRow(item: SavedSituation, onOpen: () -> Unit, onRemove: () -> Unit) {
    val c = ZnakyTheme.colors
    Row(
        Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onOpen).padding(start = 14.dp, top = 12.dp, bottom = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(Color(0x33EE6B5B)), contentAlignment = Alignment.Center) {
            Icon(painterResource(R.drawable.ph_path), contentDescription = null, tint = Color(0xFFEE6B5B), modifier = Modifier.size(20.dp))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(item.topic.uppercase(), style = ZnakyType.caption, color = c.textTertiary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(item.title, style = ZnakyType.bodyStrong, color = c.textPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        IconButton(onClick = onRemove) {
            Icon(Icons.Rounded.Bookmark, contentDescription = "Прибрати із закладок", tint = c.accent)
        }
    }
}

@Composable
private fun BookmarkRow(item: BookmarkItem, selected: Boolean, onToggle: () -> Unit, onRemove: () -> Unit) {
    val c = ZnakyTheme.colors
    Row(
        Modifier.fillMaxWidth()
            .background(if (selected) c.primaryTint else Color.Transparent)
            .clickable(role = Role.Checkbox, onClickLabel = if (selected) "Зняти вибір" else "Вибрати", onClick = onToggle)
            .padding(start = 14.dp, top = 12.dp, bottom = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        val sign = item.question.imageAsset?.takeIf { it.startsWith("art:sign:") }?.removePrefix("art:sign:")
        Box(Modifier.size(38.dp), contentAlignment = Alignment.Center) {
            if (sign != null && RoadSigns.has(sign)) {
                ArtImage("Знак $sign", Modifier.size(36.dp)) { RoadSigns.draw(this, sign) }
            } else {
                Box(Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(c.primaryTint), contentAlignment = Alignment.Center) {
                    Icon(Icons.AutoMirrored.Rounded.HelpOutline, contentDescription = null, tint = c.link, modifier = Modifier.size(20.dp))
                }
            }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(item.label.uppercase(), style = ZnakyType.caption, color = c.textTertiary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(item.question.text, style = ZnakyType.bodyStrong, color = c.textPrimary, maxLines = 3, overflow = TextOverflow.Ellipsis)
        }
        if (selected) Icon(Icons.Rounded.Check, contentDescription = "Вибрано", tint = c.link, modifier = Modifier.align(Alignment.CenterVertically))
        IconButton(onClick = onRemove) {
            Icon(Icons.Rounded.Bookmark, contentDescription = "Прибрати із закладок", tint = c.accent)
        }
    }
}

