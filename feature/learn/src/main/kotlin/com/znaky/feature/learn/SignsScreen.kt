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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Style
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
import com.znaky.core.designsystem.component.Pill
import com.znaky.core.designsystem.component.TopBar
import com.znaky.core.designsystem.component.ZButton
import com.znaky.core.designsystem.theme.ZnakyTheme
import com.znaky.core.designsystem.theme.ZnakyType

/**
 * Road-sign catalogue (variant A «Сітка карток»): a strip of the 7 groups on top and a two-column
 * grid of sign cards below. Tapping a sign opens its card from the bottom.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SignsScreen(onBack: () -> Unit, onOpenCards: (group: String, code: String?) -> Unit, onPlay: () -> Unit) {
    val c = ZnakyTheme.colors
    var selectedGroup by rememberSaveable { mutableStateOf("1") }
    var opened by rememberSaveable { mutableStateOf<String?>(null) }
    val group = SignCatalog.groups.first { it.number == selectedGroup }
    val shown = SignCatalog.inGroup(selectedGroup)
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = Modifier.fillMaxSize().background(c.background).statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item(key = "top", span = { GridItemSpan(maxLineSpan) }) {
            TopBar(onBack = onBack) {
                Pill("Гра", icon = Icons.Rounded.Bolt, onClick = onPlay)
                Pill("Картки", icon = Icons.Rounded.Style, onClick = { onOpenCards(selectedGroup, null) })
            }
        }
        item(key = "title", span = { GridItemSpan(maxLineSpan) }) {
            Column(Modifier.padding(horizontal = 4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Дорожні знаки", style = ZnakyType.largeTitle, color = c.textPrimary, modifier = Modifier.semantics { heading() })
                Text("${signCount(SignCatalog.signs.size)} у ${SignCatalog.groups.size} групах, як у розділі 33 ПДР", style = ZnakyType.callout, color = c.textSecondary)
            }
        }
        item(key = "groups", span = { GridItemSpan(maxLineSpan) }) {
            val stripState = rememberLazyListState()
            Column {
            LazyRow(state = stripState, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(SignCatalog.groups, key = { it.number }) { g ->
                    val on = g.number == selectedGroup
                    val bg by animateColorAsState(if (on) g.color.copy(alpha = 0.16f) else c.surface, label = "group")
                    Row(
                        Modifier
                            .clip(CircleShape)
                            .background(bg)
                            .border(if (on) 2.dp else 0.dp, if (on) g.color else c.surface, CircleShape)
                            .clickable(role = Role.Tab) { selectedGroup = g.number }
                            .semantics { selected = on }
                            .heightIn(min = 44.dp)
                            .padding(start = 6.dp, end = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        RoadSign(g.sample, "", Modifier.size(30.dp))
                        Text("${g.number} · ${g.name}", style = ZnakyType.footnote, color = if (on) c.textPrimary else c.textSecondary, maxLines = 1)
                    }
                }
            }
                ScrollTrack(stripState, Modifier.padding(horizontal = 0.dp))
            }
        }
        item(key = "note:$selectedGroup", span = { GridItemSpan(maxLineSpan) }) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("${group.name.uppercase()} · ${signCount(shown.size).uppercase()}", style = ZnakyType.footnote, color = group.color)
                Text(group.note, style = ZnakyType.subhead, color = c.textSecondary)
            }
        }
        items(shown, key = { it.code }) { sign ->
            Column(
                Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(c.surface)
                    .clickable(role = Role.Button, onClickLabel = "Відкрити знак ${sign.code}") { opened = sign.code }
                    .padding(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                RoadSign(sign.code, "Знак ${sign.code}", Modifier.fillMaxWidth(0.62f).aspectRatio(1f))
                Text(sign.code, style = ZnakyType.caption, color = c.textTertiary)
                Text(
                    sign.name,
                    style = ZnakyType.footnote,
                    color = c.textPrimary,
                    textAlign = TextAlign.Center,
                    minLines = 2,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        item(key = "footer", span = { GridItemSpan(maxLineSpan) }) {
            Text(
                "Усі знаки розділу 33 ПДР, включно з табличками. Зображення відповідають формам і кольорам ДСТУ 4100, але намальовані спрощено; написи й числа на знаках наведено як приклад.",
                style = ZnakyType.footnote.copy(fontWeight = ZnakyType.subhead.fontWeight),
                color = c.textTertiary,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            )
        }
    }
    val sign = opened?.let(SignCatalog::byCode)
    if (sign != null) {
        val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val g = SignCatalog.groups.first { it.number == sign.group }
        ModalBottomSheet(onDismissRequest = { opened = null }, sheetState = sheet, containerColor = c.surface) {
            Column(
                Modifier.fillMaxWidth().navigationBarsPadding().padding(start = 20.dp, end = 20.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("${sign.code} · ${sign.name}", style = ZnakyType.title2, color = c.textPrimary)
                Box(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(c.sandTint).padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    RoadSign(sign.code, "Знак ${sign.code}", Modifier.size(150.dp))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Pill(g.name, background = g.color.copy(alpha = 0.16f), contentColor = g.color)
                    Pill("п. ${sign.ruleRef} ПДР", background = c.surfaceMuted, contentColor = c.textSecondary)
                }
                Text(sign.description, style = ZnakyType.body, color = c.textPrimary)
                ZButton("Гортати картки групи", onClick = {
                    opened = null
                    onOpenCards(sign.group, sign.code)
                }, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

/** «1 знак», «3 знаки», «12 знаків». */
internal fun signCount(n: Int): String {
    val word = when {
        n % 100 in 11..14 -> "знаків"
        n % 10 == 1 -> "знак"
        n % 10 in 2..4 -> "знаки"
        else -> "знаків"
    }
    return "$n $word"
}

/** Search by number («3.29», «3,29», «329») or by any word of the name or explanation. */
private fun RoadSignInfo.matches(query: String): Boolean {
    val q = query.trim().lowercase()
    if (q.isEmpty()) return true
    if (q.none { it.isLetter() }) {
        val num = q.replace(',', '.').replace(' ', '.')
        return code.startsWith(num) || code.replace(".", "").startsWith(num.replace(".", ""))
    }
    return name.lowercase().contains(q) || description.lowercase().contains(q)
}
