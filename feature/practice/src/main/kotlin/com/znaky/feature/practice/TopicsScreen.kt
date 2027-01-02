package com.znaky.feature.practice

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.znaky.core.designsystem.component.GroupedList
import com.znaky.core.designsystem.component.LargeTitle
import com.znaky.core.designsystem.component.TopBar
import com.znaky.core.designsystem.component.ListRow
import com.znaky.core.designsystem.component.LoadingBox
import com.znaky.core.designsystem.component.ProgressRing
import com.znaky.core.designsystem.component.SearchField
import com.znaky.core.designsystem.theme.ZnakyTheme
import com.znaky.core.designsystem.theme.ZnakyType
import com.znaky.core.domain.exam.ExamRules
import com.znaky.core.model.BOAT_TOPIC_PREFIX
import com.znaky.core.model.ExamBlock
import com.znaky.core.model.Topic
import com.znaky.core.model.isOther
import com.znaky.core.model.pluralForm
import com.znaky.core.model.questionsCount
import com.znaky.core.model.shortTitle

/** The split of the exam ticket as the service centre (ГСЦ МВС) publishes it. It does not say where law and Europrotocol belong, so neither does this line. */
private val OTHER_TOPICS_NOTE = ExamRules.Default.blockDistribution.let {
    "Не входять до 34 розділів ПДР. На іспиті: безпека руху — ${questionsCount(it.getValue(ExamBlock.ROAD_SAFETY))}, " +
        "будова — ${it.getValue(ExamBlock.VEHICLE)}, домедична допомога — ${it.getValue(ExamBlock.FIRST_AID)}."
}

/** The sections of the Rules first, then the exam topics that no section covers: they carry no section number. */
private enum class TopicGroup(val title: String) { ROAD("Розділи ПДР"), BOAT("Правила плавання"), OTHER("Інші теми іспиту") }

private val Topic.group get() = when {
    isOther -> TopicGroup.OTHER
    id.startsWith(BOAT_TOPIC_PREFIX) -> TopicGroup.BOAT
    else -> TopicGroup.ROAD
}

@Composable
internal fun TopicsScreen(onTopicClick: (String) -> Unit, onBack: () -> Unit, viewModel: TopicsViewModel = hiltViewModel()) {
    val items by viewModel.topics.collectAsStateWithLifecycle()
    TopicsList(items ?: return LoadingBox(), onTopicClick, onBack)
}

@Composable
internal fun TopicsList(list: List<TopicItem>, onTopicClick: (String) -> Unit, onBack: () -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    val c = ZnakyTheme.colors
    // Grouping is recomputed only when the data or the query changes, not on every frame.
    val groups = remember(list, query) {
        list.filter { query.isBlank() || it.topic.shortTitle.contains(query.trim(), ignoreCase = true) || !it.topic.isOther && it.topic.number == query.trim() }
            .groupBy { it.topic.group }
            .toSortedMap()
    }
    LazyColumn(
        Modifier.fillMaxSize().background(c.background).statusBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item(key = "back") { TopBar(onBack = onBack) }
        item(key = "title") {
            LargeTitle("Тести за темами", subtitle = "${list.size} ${pluralForm(list.size, "тема", "теми", "тем")} · ${questionsCount(list.sumOf { it.topic.questionCount })}")
        }
        item(key = "search") { SearchField(query, { query = it }, "Тема або номер розділу") }
        groups.forEach { (group, topics) ->
            item(key = group.name) {
                if (group == TopicGroup.OTHER) Column(Modifier.padding(start = 22.dp, end = 22.dp, top = 8.dp, bottom = 10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(group.title, style = ZnakyType.headline, color = c.textPrimary, modifier = Modifier.semantics { heading() })
                    Text(OTHER_TOPICS_NOTE, style = ZnakyType.footnote, color = c.textSecondary)
                }
                GroupedList(Modifier.padding(horizontal = 16.dp), header = group.title.takeIf { group != TopicGroup.OTHER }) {
                    topics.forEachIndexed { i, item ->
                        val p = item.progress
                        ListRow(
                            title = item.topic.shortTitle,
                            subtitle = questionsCount(item.topic.questionCount).let { if (group == TopicGroup.OTHER) it else "Розділ ${item.topic.number} · $it" },
                            showDivider = i > 0,
                            onClick = { onTopicClick(item.topic.id) },
                            leading = {
                                ProgressRing(p?.completion ?: 0f, size = 36.dp, stroke = 4.dp, color = if ((p?.completion ?: 0f) >= 0.9f) c.success else c.primary)
                            },
                        )
                    }
                }
            }
        }
        if (groups.isEmpty()) {
            item(key = "empty") {
                Text("Нічого не знайдено", style = ZnakyType.callout, color = c.textTertiary, modifier = Modifier.padding(horizontal = 24.dp))
            }
        }
        item(key = "bottom") { Spacer(Modifier.height(16.dp)) }
    }
}
