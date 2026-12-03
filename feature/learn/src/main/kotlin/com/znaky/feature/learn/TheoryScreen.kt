package com.znaky.feature.learn

import androidx.compose.foundation.background
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.semantics.contentDescription
import com.znaky.core.art.FirstAid
import com.znaky.core.art.Markings
import com.znaky.core.art.Officer
import com.znaky.core.designsystem.art.ArtImage
import kotlinx.coroutines.launch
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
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
 * «Теорія ПДР»: the reference books (signs, markings, traffic controller, first aid) on top, then all 34
 * sections of the Rules in order, each marked as read, «ви тут» or not started, with the size of its
 * test. A button brings the long list back to the top.
 */
@Composable
internal fun TheoryScreen(
    pdr: PdrBook,
    read: Set<String>,
    tests: Map<Int, Int>,
    onBack: () -> Unit,
    onOpen: (Int) -> Unit,
    onOpenSigns: () -> Unit,
    onOpenMarkings: () -> Unit,
    onOpenOfficer: () -> Unit,
    onOpenMedicine: () -> Unit,
) {
    val c = ZnakyTheme.colors
    val isRead: (PdrSection) -> Boolean = { "${PdrText.PDR}-${it.n}" in read }
    val here = pdr.sections.firstOrNull { !isRead(it) }?.n
    val readCount = pdr.sections.count(isRead)
    val list = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val showTop by remember { derivedStateOf { list.firstVisibleItemIndex > 3 } }
    var query by rememberSaveable { mutableStateOf("") }
    val q = query.trim().lowercase()
    Box(Modifier.fillMaxSize().background(c.background)) {
        LazyColumn(
            Modifier.fillMaxSize().statusBarsPadding(),
            state = list,
            contentPadding = PaddingValues(bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(key = "top") { TopBar(onBack = onBack) }
            item(key = "title") {
                Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Теорія ПДР", style = ZnakyType.largeTitle, color = c.textPrimary, modifier = Modifier.semantics { heading() })
                    Text("Правила дорожнього руху від першого пункту до останнього. Прочитав розділ — перевір себе тестом і впевнено йди до іспиту.", style = ZnakyType.callout, color = c.textSecondary)
                }
            }
            item(key = "refsHeader") { Header("Довідники") }
            item(key = "signs") {
                RefCard("Дорожні знаки", "${signCount(SignCatalog.signs.size)} у 7 групах: малюнки, номери і пояснення", onOpenSigns) {
                    Box(Modifier.size(width = 84.dp, height = 64.dp)) {
                        RoadSign("4.1", "", Modifier.size(48.dp))
                        RoadSign("2.1", "", Modifier.size(48.dp).align(Alignment.BottomEnd))
                    }
                }
            }
            item(key = "markings") {
                RefCard("Дорожня розмітка", "${MarkingCatalog.items.size} позицій: горизонтальна і вертикальна", onOpenMarkings) {
                    ArtImage(null, Modifier.size(width = 84.dp, height = 56.dp).clip(RoundedCornerShape(12.dp))) { Markings.draw(this, "1.11", c.isDark) }
                }
            }
            item(key = "officer") {
                RefCard("Регулювальник", "Усі сигнали з кожного боку, схеми і тест", onOpenOfficer) {
                    Box(Modifier.size(width = 84.dp, height = 64.dp).clip(RoundedCornerShape(12.dp)).background(c.primaryTint), contentAlignment = Alignment.Center) {
                        ArtImage(null, Modifier.size(width = 38.dp, height = 62.dp)) { Officer.pose(this, "sides") }
                    }
                }
            }
            item(key = "medicine") {
                RefCard("Медицина", "Домедична допомога після ДТП: кроки, малюнки і тест", onOpenMedicine) {
                    Box(Modifier.size(width = 84.dp, height = 64.dp).clip(RoundedCornerShape(12.dp)).background(c.redTint), contentAlignment = Alignment.Center) {
                        ArtImage(null, Modifier.size(56.dp)) { FirstAid.draw(this, "kit", c.isDark) }
                    }
                }
            }
            item(key = "sectionsHeader") { Header("Розділи ПДР по порядку · $readCount з ${pdr.sections.size}") }
            item(key = "search") { SectionSearch(query, onQuery = { query = it }) }
            pdrSections(pdr, q, isRead, here, tests, onOpen)
            item(key = "source") {
                Text(
                    "${pdr.source}, ${pdr.edition}.",
                    style = ZnakyType.caption,
                    color = c.textTertiary,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 6.dp),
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
}

/** The list of sections: by theme, or a flat list of matches while searching. */
internal fun LazyListScope.pdrSections(
    pdr: PdrBook,
    q: String,
    isRead: (PdrSection) -> Boolean,
    here: Int?,
    tests: Map<Int, Int>,
    onOpen: (Int) -> Unit,
) {
    val found = pdr.sections.filter { q.isEmpty() || it.title.lowercase().contains(q) || pdr.sectionNumber(it.n) == q }
    if (found.isEmpty()) {
        item(key = "none") {
            Text("Нічого не знайдено. Спробуйте слово з назви розділу або його номер.", style = ZnakyType.callout, color = ZnakyTheme.colors.textTertiary, modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp))
        }
    } else if (q.isNotEmpty()) {
        items(found, key = { "f${it.n}" }) { s ->
            SectionRow(pdr.sectionNumber(s.n), s, isRead(s), s.n == here, tests[s.n] ?: 0) { onOpen(s.n) }
        }
    } else {
        SectionGroups.forEach { g ->
            val inGroup = pdr.sections.filter { it.n in g.range }
            if (inGroup.isEmpty()) return@forEach
            item(key = "g${g.range.first}") {
                Column(Modifier.padding(start = 22.dp, end = 22.dp, top = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(g.title, style = ZnakyType.headline, color = ZnakyTheme.colors.textPrimary, modifier = Modifier.semantics { heading() })
                    Text(g.subtitle, style = ZnakyType.subhead, color = ZnakyTheme.colors.textTertiary)
                }
            }
            items(inGroup, key = { "s${it.n}" }) { s ->
                SectionRow(pdr.sectionNumber(s.n), s, isRead(s), s.n == here, tests[s.n] ?: 0) { onOpen(s.n) }
            }
        }
    }
}

/** Our own grouping of the 34 sections by what they are about; the order stays the official one. */
private class SectionGroup(val range: IntRange, val title: String, val subtitle: String)

private val SectionGroups = listOf(
    SectionGroup(1..7, "Основи й учасники руху", "Терміни, водії, пасажири, пішоходи, велосипедисти"),
    SectionGroup(8..9, "Сигнали й регулювання", "Світлофор, регулювальник, попереджувальні сигнали"),
    SectionGroup(10..15, "Маневри, швидкість і стоянка", "Поворот, смуги, швидкість, дистанція, обгін, зупинка"),
    SectionGroup(16..20, "Перехрестя, переходи й переїзди", "Хто їде першим, пішоходи, світло, залізниця"),
    SectionGroup(21..25, "Перевезення й буксирування", "Пасажири, вантаж, буксир, навчальна їзда, колони"),
    SectionGroup(26..29, "Особливі умови руху", "Житлова зона, автомагістраль, гори, міжнародний рух"),
    SectionGroup(30..32, "Номери й технічний стан", "Розпізнавальні знаки, несправності, окремі питання"),
    SectionGroup(33..34, "Знаки й розмітка", "Усі дорожні знаки і лінії розмітки"),
)

/** A soft search field over the list of sections. */
@Composable
internal fun SectionSearch(query: String, onQuery: (String) -> Unit) {
    val c = ZnakyTheme.colors
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp).clip(RoundedCornerShape(16.dp)).background(c.surface).padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(Icons.Rounded.Search, contentDescription = null, tint = c.textTertiary, modifier = Modifier.size(20.dp))
        Box(Modifier.weight(1f)) {
            if (query.isEmpty()) Text("Знайти розділ за назвою чи номером", style = ZnakyType.body, color = c.textTertiary)
            BasicTextField(
                value = query,
                onValueChange = onQuery,
                singleLine = true,
                textStyle = ZnakyType.body.copy(color = c.textPrimary),
                cursorBrush = SolidColor(c.primary),
                modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Пошук розділу" },
            )
        }
        if (query.isNotEmpty()) {
            Icon(
                Icons.Rounded.Close, contentDescription = "Очистити", tint = c.textTertiary,
                modifier = Modifier.size(20.dp).clip(CircleShape).clickable(role = Role.Button) { onQuery("") },
            )
        }
    }
}

/** Round «нагору» button over long lists. */
@Composable
internal fun ScrollTopButton(onClick: () -> Unit) {
    val c = ZnakyTheme.colors
    Box(
        Modifier
            .size(52.dp)
            .shadow(8.dp, CircleShape)
            .clip(CircleShape)
            .background(c.surface)
            .clickable(role = Role.Button, onClickLabel = "Нагору", onClick = onClick)
            .semantics { contentDescription = "Нагору" },
        contentAlignment = Alignment.Center,
    ) {
        Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = null, tint = c.primary, modifier = Modifier.size(30.dp))
    }
}

/** A reference book on the theory screen: picture, name, what is inside. Signs, markings, officer and first aid look alike. */
@Composable
private fun RefCard(title: String, subtitle: String, onClick: () -> Unit, picture: @Composable () -> Unit) {
    val c = ZnakyTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(c.surface)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        picture()
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = ZnakyType.headline, color = c.textPrimary)
            Text(subtitle, style = ZnakyType.subhead, color = c.textSecondary)
        }
        Chevron()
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
private fun SectionRow(number: String, s: PdrSection, read: Boolean, here: Boolean, questions: Int, onClick: () -> Unit) {
    val c = ZnakyTheme.colors
    val shape = RoundedCornerShape(18.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(shape)
            .background(c.surface)
            .border(if (here) 2.dp else 0.dp, if (here) c.primary.copy(alpha = 0.45f) else Color.Transparent, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 60.dp)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        val (badgeBg, badgeFg) = when {
            // Soft blue marks «ви тут»: calm, not an error colour.
            here -> c.primaryTint to c.onPrimaryTint
            read -> c.successTint to c.success
            else -> c.surfaceMuted to c.textTertiary
        }
        Box(Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(badgeBg), contentAlignment = Alignment.Center) {
            Text(number, style = ZnakyType.footnote, color = badgeFg)
        }
        Column(Modifier.weight(1f)) {
            Text(s.title, style = ZnakyType.bodyStrong, color = c.textPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
            val test = if (questions > 0) " · тест $questions" else ""
            Text(
                when {
                    read -> "Прочитано$test"
                    here -> "Ви тут · ${s.readMinutes} хв читання$test"
                    else -> "${s.readMinutes} хв читання$test"
                },
                style = ZnakyType.caption.copy(fontWeight = ZnakyType.subhead.fontWeight),
                color = if (here) c.link else c.textTertiary,
            )
        }
        if (read) Icon(painterResource(DsR.drawable.ph_check_circle), contentDescription = "Прочитано", tint = c.success, modifier = Modifier.size(22.dp))
        else Chevron()
    }
}
