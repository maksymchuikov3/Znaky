package com.znaky.feature.car

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.znaky.core.designsystem.R as DsR
import com.znaky.core.designsystem.component.ButtonKind
import com.znaky.core.designsystem.component.LinearBar
import com.znaky.core.designsystem.component.MovingPicture
import com.znaky.core.designsystem.component.RuleQuoteBlock
import com.znaky.core.designsystem.component.RuleTarget
import com.znaky.core.designsystem.component.SCENE_RATIO
import com.znaky.core.designsystem.component.ScenePicture
import com.znaky.core.designsystem.component.SegmentedControl
import com.znaky.core.designsystem.component.TopBar
import com.znaky.core.designsystem.component.ZButton
import com.znaky.core.designsystem.theme.ZnakyTheme
import com.znaky.core.designsystem.theme.ZnakyType
import com.znaky.core.model.pluralForm

private fun questions(n: Int) = "$n ${pluralForm(n, "питання", "питання", "питань")}"

private fun topicCount(n: Int) = "$n ${pluralForm(n, "тема", "теми", "тем")}"

/** The topic to go on with, and how much is learned. */
@Composable
internal fun ContinueCard(title: String, learned: Int, count: Int, modifier: Modifier, onClick: () -> Unit) {
    val c = ZnakyTheme.colors
    LeadCard(DsR.drawable.ph_play, onClick = onClick, modifier = modifier, back = c.surface) {
        Column(Modifier.weight(1f)) {
            Text("${if (learned == 0) "Почати" else "Продовжити"} · $learned із $count", style = ZnakyType.footnote, color = c.textSecondary)
            Text(title, style = ZnakyType.bodyStrong, color = c.textPrimary)
            LinearBar(if (count == 0) 0f else learned / count.toFloat(), Modifier.padding(top = 8.dp), color = c.primary)
        }
    }
}

@Composable
internal fun BlockTile(block: PartBlock, learned: Int, modifier: Modifier, onClick: () -> Unit) {
    val c = ZnakyTheme.colors
    Column(modifier.clip(RoundedCornerShape(22.dp)).background(c.surface).clickable(role = Role.Button, onClick = onClick).padding(6.dp)) {
        // The name below says what it is.
        ScenePicture(block.pic, c.isDark, "", sample = 2)
        Row(Modifier.padding(start = 8.dp, end = 8.dp, top = 8.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(block.title, style = ZnakyType.bodyStrong, color = c.textPrimary)
                val note = when {
                    block.topics.size == 1 && block.test != null -> "${questions(block.test.count)} іспиту"
                    learned == 0 -> topicCount(block.topics.size)
                    else -> "$learned із ${block.topics.size}"
                }
                Text(note, style = ZnakyType.footnote, color = c.textSecondary)
            }
            if (learned == block.topics.size) Icon(painterResource(DsR.drawable.ph_check_circle), "Вивчено", tint = c.onPrimaryTint, modifier = Modifier.size(21.dp))
        }
    }
}

@Composable
private fun Header(title: String, count: String?, spoken: String, onBack: () -> Unit) {
    val c = ZnakyTheme.colors
    TopBar(onBack = onBack) {
        Text(title, style = ZnakyType.title2, color = c.textPrimary, modifier = Modifier.weight(1f).semantics { heading() })
        if (count != null) Text(count, style = ZnakyType.callout, fontWeight = FontWeight.SemiBold, color = c.onPrimaryTint,
            modifier = Modifier.padding(end = 8.dp).clip(CircleShape).background(c.primaryTint).padding(horizontal = 14.dp, vertical = 8.dp).semantics { contentDescription = spoken })
    }
}

@Composable
private fun Panel(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) = Column(
    modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(ZnakyTheme.colors.surface).padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp), content = content,
)

/** One block: a sentence about it, the topics and the questions of the bank, if it has any. */
@Composable
internal fun BlockScreen(book: BlockBook, block: PartBlock, done: Set<String>, onBack: () -> Unit, onTopic: (String) -> Unit, onTest: (BlockTest) -> Unit) {
    val c = ZnakyTheme.colors
    val learned = block.topics.count { topicKey(it) in done }
    Column(Modifier.fillMaxSize().background(c.background).statusBarsPadding()) {
        Header(block.title, "$learned / ${block.topics.size}", "Вивчено $learned із ${block.topics.size}", onBack)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp).navigationBarsPadding(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(block.lead, style = ZnakyType.body, color = c.textPrimary, modifier = Modifier.padding(horizontal = 4.dp))
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(c.surface)) {
                block.topics.forEachIndexed { i, id ->
                    if (i > 0) HorizontalDivider(Modifier.padding(start = 110.dp), color = c.separator)
                    val topic = book.topics.getValue(id)
                    TopicRow(topic, topic.note, topicKey(id) in done) { onTopic(id) }
                }
            }
            block.test?.let { test ->
                ZButton("Тест: ${questions(test.count)}", onClick = { onTest(test) }, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
internal fun TopicRow(topic: PartTopic, note: String, done: Boolean, onClick: () -> Unit) {
    val c = ZnakyTheme.colors
    Row(
        Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick).padding(10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically,
    ) {
        ScenePicture(topic.pic, c.isDark, "", Modifier.width(88.dp), corner = 12, ratio = SCENE_RATIO, sample = 4)
        Column(Modifier.weight(1f)) {
            Text(topic.title, style = ZnakyType.bodyStrong, color = c.textPrimary)
            Text(note, style = ZnakyType.footnote, color = c.textSecondary)
        }
        if (done) Icon(painterResource(DsR.drawable.ph_check), "Вивчено", tint = c.onPrimaryTint, modifier = Modifier.size(17.dp))
        Icon(painterResource(DsR.drawable.ph_caret_right), null, tint = c.textTertiary, modifier = Modifier.size(16.dp))
    }
}

/** One subject: its scenes with explanations, useful facts, a question to check oneself and the way to the next topic. */
@Composable
internal fun TopicScreen(
    book: BlockBook,
    block: PartBlock,
    id: String,
    /** Step-by-step animations; null while they load. */
    lessons: Map<String, OverviewLesson>?,
    onBack: () -> Unit,
    /** Marks the topic as read and opens another one of the block, or leaves it when null. */
    onNext: (String?) -> Unit,
    onPrevious: (String) -> Unit,
    onTest: (BlockTest) -> Unit,
    onOpenTheory: (RuleTarget) -> Unit,
) {
    val c = ZnakyTheme.colors
    val topic = book.topics.getValue(id)
    val at = block.topics.indexOf(id)
    val next = block.topics.getOrNull(at + 1)
    val alone = block.topics.size == 1
    var open by rememberSaveable(id) { mutableIntStateOf(0) }
    val page = topic.pages[open.coerceIn(topic.pages.indices)]
    Column(Modifier.fillMaxSize().background(c.background).statusBarsPadding()) {
        Header(topic.title, if (alone) null else "${at + 1} / ${block.topics.size}", "Тема ${at + 1} із ${block.topics.size}", onBack)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            // Above the scene: the chips stay in place whatever the page shows.
            if (topic.pages.size > 1) PageChips(topic.pages.map { it.label }, open) { open = it }
            if (page.lesson == null) MovingPicture(page.pic, c.isDark, page.about)
            if (page.lesson != null) lessons?.let { StepPage(it, page.lesson) }
            else {
                Panel {
                    Text(page.top, style = ZnakyType.bodyStrong, color = c.textPrimary, modifier = Modifier.semantics { heading() })
                    page.how.forEachIndexed { i, text -> Step(i + 1, text) }
                }
                Panel {
                    Text(page.head, style = ZnakyType.bodyStrong, color = c.textPrimary, modifier = Modifier.semantics { heading() })
                    page.signs.forEach { Sign(it) }
                }
                val quotes = book.quotes(page)
                if (quotes.isNotEmpty()) Panel { quotes.forEach { RuleQuoteBlock(it, onOpen = onOpenTheory) } }
            }
            if (topic.more.isNotEmpty()) Panel {
                Text("Корисно знати", style = ZnakyType.bodyStrong, color = c.textPrimary, modifier = Modifier.semantics { heading() })
                topic.more.forEach { Sign(it, c.primary) }
            }
            topic.quiz?.let { Quiz(it) }
            if (alone) block.test?.let { test -> ZButton("Тест: ${questions(test.count)}", onClick = { onTest(test) }, kind = ButtonKind.Tinted, modifier = Modifier.fillMaxWidth()) }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp).navigationBarsPadding(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (at > 0) ZButton("Попередня", onClick = { onPrevious(block.topics[at - 1]) }, kind = ButtonKind.Tinted)
            ZButton(next?.let { "Далі: ${book.topics.getValue(it).title}" } ?: if (alone) "Готово" else "Завершити блок", onClick = { onNext(next) }, modifier = Modifier.weight(1f))
        }
    }
}

/** Scenes of the topic; the chosen one is filled. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PageChips(labels: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    val c = ZnakyTheme.colors
    FlowRow(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        labels.forEachIndexed { i, label ->
            val on = i == selected
            Box(
                Modifier.clip(CircleShape).background(if (on) c.primary else c.surface).selectable(on, role = Role.Tab) { onSelect(i) }.heightIn(min = 44.dp).padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center,
            ) { Text(label, style = ZnakyType.callout, fontWeight = FontWeight.SemiBold, color = if (on) c.onPrimary else c.textPrimary) }
        }
    }
}

/** «По кроках»: the animation with controls; the engine is shown by one cylinder or whole. */
@Composable
private fun StepPage(lessons: Map<String, OverviewLesson>, key: String) {
    val c = ZnakyTheme.colors
    var whole by rememberSaveable(key) { mutableStateOf(false) }
    val lesson = lessons[if (whole) "i4" else key] ?: return
    if (key == "ice") SegmentedControl(listOf("Один циліндр", "Чотири циліндри"), if (whole) 1 else 0, { whole = it == 1 })
    LessonPlayer(lesson, key, whole)
    lesson.note?.let { Panel { Sign(it, c.primary) } }
}

/** One question about the topic. The first tap shows whether the answer is right; it is not counted anywhere. */
@Composable
private fun Quiz(quiz: TopicQuiz) {
    val c = ZnakyTheme.colors
    var picked by rememberSaveable(quiz.q) { mutableStateOf<String?>(null) }
    Panel {
        Text("Перевірка", style = ZnakyType.footnote, color = c.textSecondary)
        Text(quiz.q, style = ZnakyType.bodyStrong, color = c.textPrimary, modifier = Modifier.semantics { heading() })
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            quiz.shuffled.forEach { option ->
                val mark = when {
                    picked == null -> null
                    option == quiz.right -> true
                    option == picked -> false
                    else -> null
                }
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                        .background(when (mark) { true -> c.successTint; false -> c.errorTint; null -> c.background })
                        .clickable(enabled = picked == null, role = Role.Button) { picked = option }.heightIn(min = 48.dp).padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(option, style = ZnakyType.callout, color = c.textPrimary, modifier = Modifier.weight(1f))
                    when (mark) {
                        true -> Icon(painterResource(DsR.drawable.ph_check), "Правильно", tint = c.success, modifier = Modifier.size(18.dp))
                        false -> Icon(painterResource(DsR.drawable.ph_x), "Неправильно", tint = c.error, modifier = Modifier.size(18.dp))
                        null -> Unit
                    }
                }
            }
        }
    }
}

@Composable
private fun Step(n: Int, text: String) {
    val c = ZnakyTheme.colors
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.size(26.dp).background(c.primaryTint, CircleShape), contentAlignment = Alignment.Center) {
            Text("$n", style = ZnakyType.footnote, fontWeight = FontWeight.Bold, color = c.onPrimaryTint)
        }
        Text(text, style = ZnakyType.body, color = c.textPrimary, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun Sign(text: String, dot: Color = if (ZnakyTheme.colors.isDark) Color(0xFFF2A673) else Color(0xFFE0703A)) {
    val c = ZnakyTheme.colors
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.padding(top = 8.dp).size(7.dp).background(dot, CircleShape))
        Text(text, style = ZnakyType.body, color = c.textPrimary, modifier = Modifier.weight(1f))
    }
}
