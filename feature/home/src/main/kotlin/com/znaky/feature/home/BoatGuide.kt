package com.znaky.feature.home

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.znaky.core.designsystem.component.GroupedList
import com.znaky.core.designsystem.component.LargeTitle
import com.znaky.core.designsystem.component.LinearBar
import com.znaky.core.designsystem.component.ListRow
import com.znaky.core.designsystem.component.TopBar
import com.znaky.core.designsystem.theme.ZnakyTheme
import com.znaky.core.designsystem.theme.ZnakyType
import org.json.JSONObject

/** A book of rules for skippers, shipped by feature:learn (assets/pdr/<id>.json); [sections] with text. */
internal class BoatBook(val id: String, val title: String, val about: String, val sections: List<Int>, val url: String)

private fun loadBook(context: Context, id: String): BoatBook {
    val root = JSONObject(context.assets.open("pdr/$id.json").bufferedReader().use { it.readText() })
    val sections = root.getJSONArray("sections").let { all -> (0 until all.length()).map { all.getJSONObject(it) } }
        .filter { it.getJSONArray("points").length() > 0 }
    val annexes = root.optJSONObject("sectionLabels")?.length() ?: 0
    val about = if (id == "boat") {
        val points = sections.sumOf { it.getJSONArray("points").length() }
        "Наказ № 493 · $points ${pointsWord(points)}"
    } else "Наказ № 91 · ${sections.size - annexes} розділів і $annexes додатків"
    return BoatBook(id, root.getString("title"), about, sections.map { it.getInt("n") }, root.getString("sourceUrl"))
}

private fun readSections(context: Context): Set<String> =
    context.getSharedPreferences("theory_read", Context.MODE_PRIVATE).getStringSet("read", emptySet()).orEmpty().toSet()

/**
 * «Довідник правил» of the boat course: the two official books in full. Reading them does not count as lessons.
 */
@Composable
internal fun BoatGuide(onBack: () -> Unit, onOpenBook: (String) -> Unit) {
    val c = ZnakyTheme.colors
    val context = LocalContext.current
    val uri = LocalUriHandler.current
    val books = remember { listOf("boat", "psvv").map { loadBook(context, it) } }
    var read by remember { mutableStateOf(readSections(context)) }
    LifecycleResumeEffect(Unit) {
        read = readSections(context)
        onPauseOrDispose { }
    }
    LazyColumn(
        Modifier.fillMaxSize().background(c.background).statusBarsPadding(),
        contentPadding = PaddingValues(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item(key = "top") { TopBar(onBack = onBack) }
        item(key = "title") { LargeTitle("Довідник правил", subtitle = "Повні офіційні тексти") }
        books.forEach { book ->
            item(key = book.id) {
                val done = book.sections.count { "${book.id}-$it" in read }
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp).clip(RoundedCornerShape(20.dp)).background(c.surface)
                        .clickable(role = Role.Button) { onOpenBook(book.id) }.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(book.title, style = ZnakyType.headline, color = c.textPrimary, modifier = Modifier.semantics { heading() })
                        Text(book.about, style = ZnakyType.footnote, color = c.textSecondary)
                        LinearBar(done.toFloat() / book.sections.size, Modifier.fillMaxWidth().padding(top = 6.dp))
                        Text("Прочитано $done із ${book.sections.size} розділів", style = ZnakyType.footnote, color = c.textSecondary)
                    }
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = c.textTertiary, modifier = Modifier.size(22.dp))
                }
            }
        }
        item(key = "local") {
            // Section VII of the model form is empty: each region writes its own.
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp).clip(RoundedCornerShape(18.dp)).background(c.sandTint).padding(horizontal = 16.dp, vertical = 12.dp),
            ) {
                Text("Розділ VII складає область", style = ZnakyType.bodyStrong, color = c.sand)
                Text("Місцеві обмеження в застосунку не показано. Їх варто перевірити перед виходом", style = ZnakyType.subhead, color = c.sand)
            }
        }
        item(key = "sources") {
            GroupedList(Modifier.padding(horizontal = 16.dp), header = "Офіційні джерела") {
                books.forEachIndexed { i, book ->
                    ListRow(
                        title = if (book.id == "boat") "Наказ Мінінфраструктури № 493" else "Наказ Мінтрансу № 91",
                        subtitle = "zakon.rada.gov.ua", showDivider = i > 0,
                        onClick = { runCatching { uri.openUri(book.url) } },
                    )
                }
            }
        }
    }
}
