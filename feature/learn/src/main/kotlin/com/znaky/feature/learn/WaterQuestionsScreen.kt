package com.znaky.feature.learn

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.znaky.core.designsystem.component.LargeTitle
import com.znaky.core.designsystem.component.LoadingBox
import com.znaky.core.designsystem.component.SearchField
import com.znaky.core.designsystem.component.SegmentedControl
import com.znaky.core.designsystem.component.TopBar
import com.znaky.core.designsystem.component.ZButton
import com.znaky.core.designsystem.theme.ZnakyTheme
import com.znaky.core.designsystem.theme.ZnakyType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable

// «Усі питання» of the skipper course: the whole list of order № 144 word for word (assets/water/questions.json,
// tools/content/boat_catalogue.py). The list has no key, so an answer is shown only where a clause proves it.

/** The topics of the questions with a proven answer, see tools/content/boat_questions.py. */
internal const val BOAT_TOPICS = "bt-rozkhodzhennia,bt-ruh,bt-vohni,bt-znaky"

@Serializable
internal data class WaterRule(val key: String, val text: String)

@Serializable
internal data class WaterQuestion(
    val id: String,
    /** As printed: 21 and 181 are there twice, 329 and 349 are missing. */
    val n: Int,
    val topic: String,
    val text: String,
    val options: List<String>,
    /** Index of the proven option; null while there is no official answer. */
    val right: Int? = null,
    val rules: List<WaterRule> = emptyList(),
    val image: String? = null,
    /** The question is about a picture that the published list does not contain. */
    val noPicture: Boolean = false,
)

@Serializable
internal data class WaterTopic(val id: String, val title: String)

@Serializable
internal data class WaterQuestionList(val topics: List<WaterTopic>, val questions: List<WaterQuestion>)

internal fun parseWaterQuestions(text: String): WaterQuestionList = waterJson.decodeFromString(WaterQuestionList.serializer(), text)

/** By the number in the list or by any words of the question. */
internal fun WaterQuestion.matches(query: String): Boolean {
    val q = query.trim()
    return q.isEmpty() || if (q.all { it.isDigit() }) n.toString() == q else text.contains(q, ignoreCase = true)
}

@Composable
internal fun WaterQuestionsScreen(onBack: () -> Unit, onPractice: () -> Unit) {
    val context = LocalContext.current
    val list by produceState<WaterQuestionList?>(null) {
        value = withContext(Dispatchers.IO) { context.assets.open("water/questions.json").bufferedReader().use { parseWaterQuestions(it.readText()) } }
    }
    WaterQuestions(list ?: return LoadingBox(), onBack, onPractice)
}

@Composable
internal fun WaterQuestions(list: WaterQuestionList, onBack: () -> Unit, onPractice: () -> Unit) {
    val c = ZnakyTheme.colors
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var query by rememberSaveable { mutableStateOf("") }
    var opened by rememberSaveable { mutableStateOf<String?>(null) }
    val groups = remember(list, tab, query) {
        val shown = list.questions.filter { (tab == 0 || it.right != null) && it.matches(query) }.groupBy { it.topic }
        list.topics.mapNotNull { t -> shown[t.id]?.let { t to it } }
    }
    LazyColumn(
        Modifier.fillMaxSize().background(c.background).statusBarsPadding(),
        contentPadding = PaddingValues(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item(key = "back") { TopBar(onBack = onBack) }
        item(key = "title") { LargeTitle("Усі питання", subtitle = "Перелік до наказу № 144 від 14.04.2023") }
        item(key = "note") {
            Text(
                "Офіційних відповідей до переліку не опубліковано. Правильний варіант показано лише там, де його підтверджує пункт правил.",
                style = ZnakyType.subhead, color = c.textSecondary, modifier = Modifier.padding(horizontal = 20.dp),
            )
        }
        item(key = "train") { ZButton("Тренування з відповідями", onClick = onPractice, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) }
        item(key = "search") { SearchField(query, { query = it }, "Слово або номер питання") }
        item(key = "tabs") {
            SegmentedControl(
                listOf("Усі ${list.questions.size}", "З відповіддю ${list.questions.count { it.right != null }}"), tab, { tab = it },
                Modifier.padding(horizontal = 16.dp),
            )
        }
        if (groups.isEmpty()) item(key = "none") {
            Text("Нічого не знайдено", style = ZnakyType.callout, color = c.textSecondary, modifier = Modifier.padding(horizontal = 24.dp))
        }
        groups.forEach { (topic, questions) ->
            item(key = "h:${topic.id}") {
                Text(
                    "${topic.title} · ${questions.size}".uppercase(), style = ZnakyType.footnote, color = c.textTertiary,
                    modifier = Modifier.padding(start = 22.dp, top = 10.dp).semantics { heading() },
                )
            }
            items(questions, key = { it.id }) { q ->
                QuestionCard(q, open = opened == q.id) { opened = if (opened == q.id) null else q.id }
            }
        }
    }
}

/** A question of the list; a tap shows its options and, if there is one, the clause that proves the answer. */
@Composable
private fun QuestionCard(q: WaterQuestion, open: Boolean, onToggle: () -> Unit) {
    val c = ZnakyTheme.colors
    Column(
        Modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(c.surface)
            .clickable(role = Role.Button, onClickLabel = if (open) "Згорнути" else "Показати варіанти", onClick = onToggle)
            .semantics { stateDescription = if (open) "Розгорнуто" else "Згорнуто" }
            .heightIn(min = 56.dp)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text("${q.n}. ${q.text}", style = ZnakyType.bodyStrong, color = c.textPrimary)
        if (q.right != null) Text(q.rules.joinToString("; ") { it.key }, style = ZnakyType.footnote, color = c.success)
        else Text("Без офіційної відповіді", style = ZnakyType.footnote, color = c.textSecondary)
        if (!open) return@Column
        q.image?.let { WaterPicture(it, "Рисунок до питання ${q.n}", Modifier.fillMaxWidth().height(170.dp)) }
        if (q.noPicture) Text("Рисунка до цього питання в опублікованому переліку немає.", style = ZnakyType.subhead, color = c.textSecondary)
        q.options.forEachIndexed { i, option ->
            val right = i == q.right
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (right) c.successTint else c.background)
                    .semantics(mergeDescendants = true) { if (right) stateDescription = "Правильно" }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("${i + 1}", style = ZnakyType.callout, color = c.textSecondary)
                Text(option, style = ZnakyType.callout, color = c.textPrimary, modifier = Modifier.weight(1f))
            }
        }
        q.rules.forEach { Text("${it.key}. ${it.text}", style = ZnakyType.subhead, color = c.textPrimary) }
    }
}
