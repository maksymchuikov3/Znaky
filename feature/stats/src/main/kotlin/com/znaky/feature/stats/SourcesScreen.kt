package com.znaky.feature.stats

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.znaky.core.designsystem.R as DsR
import com.znaky.core.designsystem.component.Divider
import com.znaky.core.designsystem.component.Group
import com.znaky.core.designsystem.component.HomeBackdrop
import com.znaky.core.designsystem.component.IconBadge
import com.znaky.core.designsystem.component.LinkRow
import com.znaky.core.designsystem.component.LoadingBox
import com.znaky.core.designsystem.component.TopBar
import com.znaky.core.designsystem.theme.ZnakyTheme
import com.znaky.core.designsystem.theme.ZnakyType
import com.znaky.core.model.ContentSources
import com.znaky.core.model.LicenseCategory
import com.znaky.core.model.OfficialSource
import com.znaky.core.model.dotted
import com.znaky.core.model.questionsCount
import java.time.LocalDate

/** The way to «Про базу питань» and to the tour of the first launch, at the end of the settings. */
@Composable
internal fun AboutSettings(sources: ContentSources?, water: Boolean, onOpen: () -> Unit, onOpenTour: () -> Unit) {
    val c = ZnakyTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Label("Про застосунок")
        Group {
            LinkRow(
                DsR.drawable.ph_info, c.link, c.primaryTint, if (water) "Джерела курсу" else "Про базу питань",
                if (water) "" else sources?.bank?.checked?.let { "Звірено ${it.dotted()}" }.orEmpty(),
                stacked = true, onClick = onOpen,
            )
            Divider()
            LinkRow(DsR.drawable.ph_play, c.purple, c.purpleTint, "Можливості застосунку", value = "", onClick = onOpenTour)
        }
    }
}

@Composable
internal fun SourcesScreen(onBack: () -> Unit, onOpenDocuments: () -> Unit, viewModel: StatsViewModel = hiltViewModel()) {
    val sources by viewModel.sources.collectAsStateWithLifecycle()
    val settings by viewModel.profileSettings.collectAsStateWithLifecycle()
    val s = sources ?: return LoadingBox()
    val category = settings?.category ?: return LoadingBox()
    Sources(s, category, LocalDate.now(), onBack, onOpenDocuments)
}

/** «Про базу питань» (variant 2, Maks 2026-12-27): dates only, the word «актуально» is never used. */
@Composable
internal fun Sources(s: ContentSources, category: LicenseCategory, today: LocalDate, onBack: () -> Unit, onOpenDocuments: () -> Unit) {
    val c = ZnakyTheme.colors
    if (category.isWater) {
        SourcesPage("Джерела курсу", onBack) {
            s.boat.forEachIndexed { i, act ->
                item(key = "boat$i") { Section(BOAT_TITLES[i]) { ActRows(act); SiteRow(act) } }
            }
            item(key = "note") {
                Note(
                    "У тесті — ${questionsCount(s.questionsByCategory[category] ?: 0)} з офіційного переліку для судноводіїв. Відповідь на кожне підтверджує пункт правил.\n$INDEPENDENT",
                )
            }
        }
        return
    }
    SourcesPage("Про базу питань", onBack) {
        if (s.bank.isStale(today) || s.rules.isStale(today)) item(key = "stale") { StaleNote() }
        item(key = "bank") {
            Section("Питання") {
                ActRows(s.bank)
                CheckedRow(s.bank)
                FactRow("Категорія ${category.name}", "${thousands(s.questionsByCategory[category] ?: 0)} із ${thousands(s.questions)}")
                RowLine()
                FactRow("Версія бази", s.version.toString())
                RowLine()
                SiteRow(s.bank)
            }
        }
        item(key = "rules") {
            Section("Правила дорожнього руху") {
                ActRows(s.rules)
                CheckedRow(s.rules)
                SiteRow(s.rules)
            }
        }
        item(key = "documents") {
            Group {
                LinkRow(
                    DsR.drawable.ph_file_text, c.link, c.primaryTint, "Інші документи",
                    "МОЗ № 441, КУпАП та ще ${s.documents.size - 2}", stacked = true, onClick = onOpenDocuments,
                )
            }
        }
        item(key = "note") { Note("Звіряння — це перевірка, чи немає на офіційному сайті новіших наказів або змін.\n$INDEPENDENT") }
    }
}

@Composable
internal fun SourceDocumentsScreen(onBack: () -> Unit, viewModel: StatsViewModel = hiltViewModel()) {
    val sources by viewModel.sources.collectAsStateWithLifecycle()
    SourceDocuments((sources ?: return LoadingBox()).documents, onBack)
}

@Composable
internal fun SourceDocuments(documents: List<OfficialSource>, onBack: () -> Unit) {
    val c = ZnakyTheme.colors
    val uri = LocalUriHandler.current
    SourcesPage("Інші документи", onBack) {
        item(key = "intro") { Note("Наведені дослівно там, де в ПДР норми немає") }
        item(key = "list") {
            Group {
                documents.forEachIndexed { i, d ->
                    if (i > 0) Divider()
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 56.dp)
                            .clickable(role = Role.Button, onClickLabel = "Відкрити офіційний текст") { runCatching { uri.openUri(d.url) } }
                            .padding(horizontal = 14.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        IconBadge(DsR.drawable.ph_file_text, c.link, c.primaryTint)
                        Column(Modifier.weight(1f)) {
                            Text(d.title.replace("№ ", "№\u00A0"), style = ZnakyType.bodyStrong, color = c.textPrimary)
                            Text("Редакція від ${d.date.dotted()}", style = ZnakyType.callout, color = c.textSecondary)
                        }
                        Icon(painterResource(DsR.drawable.ph_arrow_square_out), contentDescription = null, tint = c.textTertiary, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

private val BOAT_TITLES = listOf("Правила судноплавства", "Малі судна")
private const val INDEPENDENT = "«Старт ПДР» — незалежний застосунок. Офіційним є текст на сайтах ГСЦ МВС і Верховної Ради."

/** 1762 → «1 762»; the space does not break. */
private fun thousands(n: Int) = if (n < 1000) "$n" else "${n / 1000}\u00A0${(n % 1000).toString().padStart(3, '0')}"

@Composable
private fun SourcesPage(title: String, onBack: () -> Unit, content: LazyListScope.() -> Unit) {
    Box(Modifier.fillMaxSize()) {
        HomeBackdrop.Draw(Modifier.matchParentSize())
        LazyColumn(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding(),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(key = "bar") { TopBar(onBack = onBack) }
            item(key = "title") {
                Text(title, style = ZnakyType.largeTitle, color = ZnakyTheme.colors.textPrimary, modifier = Modifier.padding(horizontal = 20.dp).semantics { heading() })
            }
            content()
        }
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Label(title)
        Group { content() }
    }
}

/** The document and its latest change, each with its own date. */
@Composable
private fun ActRows(act: OfficialSource) {
    FactRow(act.title.replace("№ ", "№\u00A0"), act.date.dotted())
    RowLine()
    act.change?.let { change ->
        FactRow("Зміни ${change.replace(" ", "\u00A0")}", act.changeDate?.dotted().orEmpty())
        RowLine()
    }
}

@Composable
private fun CheckedRow(act: OfficialSource) {
    FactRow("Останнє звіряння", act.checked?.dotted() ?: "Дату не вказано")
    RowLine()
}

/** One fact; with a large phone font the value goes under its name. */
@Composable
private fun FactRow(title: String, value: String) {
    val c = ZnakyTheme.colors
    val large = LocalDensity.current.fontScale >= 1.3f
    Row(
        Modifier.fillMaxWidth().semantics(mergeDescendants = true) { }.heightIn(min = 46.dp).padding(horizontal = 16.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = ZnakyType.callout, color = c.textSecondary)
            if (large) Text(value, style = ZnakyType.bodyStrong, color = c.textPrimary)
        }
        if (!large) Text(value, style = ZnakyType.bodyStrong, color = c.textPrimary, textAlign = TextAlign.End)
    }
}

/** Opens the official page in the browser. */
@Composable
private fun SiteRow(act: OfficialSource) {
    val c = ZnakyTheme.colors
    val uri = LocalUriHandler.current
    Row(
        Modifier.fillMaxWidth().clickable(role = Role.Button) { runCatching { uri.openUri(act.url) } }
            .heightIn(min = 48.dp).padding(horizontal = 16.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Відкрити на ${act.url.substringAfter("://").substringBefore('/')}", style = ZnakyType.bodyStrong, color = c.link, modifier = Modifier.weight(1f))
        Icon(painterResource(DsR.drawable.ph_arrow_square_out), contentDescription = null, tint = c.link, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun RowLine() {
    HorizontalDivider(Modifier.padding(horizontal = 16.dp), thickness = 1.dp, color = ZnakyTheme.colors.separator)
}

@Composable
private fun Note(text: String) {
    Text(text, style = ZnakyType.footnote, color = ZnakyTheme.colors.textSecondary, modifier = Modifier.padding(horizontal = 22.dp))
}

/** The app is offline and cannot look for changes itself, so it says when the check is old. */
@Composable
private fun StaleNote() {
    val c = ZnakyTheme.colors
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp).clip(RoundedCornerShape(20.dp)).background(c.sandTint)
            .padding(horizontal = 16.dp, vertical = 14.dp).semantics(mergeDescendants = true) {},
    ) {
        Text("Звірено понад 3 місяці тому", style = ZnakyType.bodyStrong, color = c.sand)
        Text("Перед іспитом варто перевірити новіші накази й зміни на офіційних сайтах", style = ZnakyType.subhead, color = c.sand)
    }
}
