package com.znaky.feature.car

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.znaky.core.designsystem.component.TopBar
import com.znaky.core.designsystem.component.ZButton
import com.znaky.core.designsystem.theme.ZnakyTheme
import com.znaky.core.designsystem.theme.ZnakyType
import com.znaky.core.model.pluralForm

private fun topicCount(n: Int) = "$n ${pluralForm(n, "тема", "теми", "тем")}"

/** «Блоки»: progress, the next topic and a tile with a picture for every block. */
internal fun LazyListScope.blockTiles(vehicle: String, book: BlockBook, done: Set<String>, columns: Int, onBlock: (String) -> Unit, onTopic: (block: String, topic: String) -> Unit) {
    val topics = book.topicsOf(vehicle)
    val learned = topics.count { topicKey(it) in done }
    item(key = "blocks:progress:$vehicle") {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp).clip(RoundedCornerShape(20.dp)).background(ZnakyTheme.colors.surface).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("Вивчено $learned із ${topics.size}", style = ZnakyType.headline, color = ZnakyTheme.colors.textPrimary)
            LinearBar(if (topics.isEmpty()) 0f else learned / topics.size.toFloat(), color = ZnakyTheme.colors.primary)
        }
    }
    val next = book.next(vehicle, done)
    if (next != null) item(key = "blocks:next:$vehicle") {
        val (block, id) = next
        LeadCard(DsR.drawable.ph_play, onClick = { onTopic(block.id, id) }, modifier = Modifier.padding(horizontal = 16.dp), back = ZnakyTheme.colors.surface) {
            Column(Modifier.weight(1f)) {
                Text(if (learned == 0) "Почати" else "Продовжити", style = ZnakyType.footnote, color = ZnakyTheme.colors.textSecondary)
                Text(book.topics.getValue(id).title, style = ZnakyType.bodyStrong, color = ZnakyTheme.colors.textPrimary)
            }
        }
    }
    book.of(vehicle).chunked(columns).forEachIndexed { i, row ->
        item(key = "blocks:$vehicle:$i") {
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp).height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { b -> BlockTile(b, b.topics.count { topicKey(it) in done }, Modifier.weight(1f).fillMaxHeight()) { onBlock(b.id) } }
                repeat(columns - row.size) { Box(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun BlockTile(block: PartBlock, learned: Int, modifier: Modifier, onClick: () -> Unit) {
    val c = ZnakyTheme.colors
    Column(modifier.clip(RoundedCornerShape(22.dp)).background(c.surface).clickable(role = Role.Button, onClick = onClick).padding(6.dp)) {
        // The name below says what it is.
        ScenePicture(block.pic, c.isDark, "", sample = 2)
        Row(Modifier.padding(start = 8.dp, end = 8.dp, top = 8.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(block.title, style = ZnakyType.bodyStrong, color = c.textPrimary)
                Text(if (learned == 0) topicCount(block.topics.size) else "$learned із ${block.topics.size}", style = ZnakyType.footnote, color = c.textSecondary)
            }
            if (learned == block.topics.size) Icon(painterResource(DsR.drawable.ph_check_circle), "Вивчено", tint = c.onPrimaryTint, modifier = Modifier.size(21.dp))
        }
    }
}

@Composable
private fun Header(title: String, count: String, spoken: String, onBack: () -> Unit) {
    val c = ZnakyTheme.colors
    TopBar(onBack = onBack) {
        Text(title, style = ZnakyType.title2, color = c.textPrimary, modifier = Modifier.weight(1f).semantics { heading() })
        Text(count, style = ZnakyType.callout, fontWeight = FontWeight.SemiBold, color = c.onPrimaryTint,
            modifier = Modifier.padding(end = 8.dp).clip(CircleShape).background(c.primaryTint).padding(horizontal = 14.dp, vertical = 8.dp).semantics { contentDescription = spoken })
    }
}

@Composable
private fun Panel(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) = Column(
    modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(ZnakyTheme.colors.surface).padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp), content = content,
)

/** One block: its scene, a sentence about it, the topics and the questions of the bank, if it has any. */
@Composable
internal fun BlockScreen(book: BlockBook, block: PartBlock, done: Set<String>, onBack: () -> Unit, onTopic: (String) -> Unit, onTest: (BlockTest) -> Unit) {
    val c = ZnakyTheme.colors
    val learned = block.topics.count { topicKey(it) in done }
    Column(Modifier.fillMaxSize().background(c.background).statusBarsPadding()) {
        Header(block.title, "$learned / ${block.topics.size}", "Вивчено $learned із ${block.topics.size}", onBack)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp).navigationBarsPadding(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            MovingPicture(block.pic, c.isDark, book.pics[block.pic].orEmpty())
            Text(block.lead, style = ZnakyType.body, color = c.textPrimary, modifier = Modifier.padding(horizontal = 4.dp))
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(c.surface)) {
                block.topics.forEachIndexed { i, id ->
                    if (i > 0) HorizontalDivider(Modifier.padding(start = 110.dp), color = c.separator)
                    TopicRow(book.topics.getValue(id), topicKey(id) in done) { onTopic(id) }
                }
            }
            block.test?.let { test ->
                ZButton("Тест: ${test.count} ${pluralForm(test.count, "питання", "питання", "питань")}", onClick = { onTest(test) }, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun TopicRow(topic: PartTopic, done: Boolean, onClick: () -> Unit) {
    val c = ZnakyTheme.colors
    Row(
        Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick).padding(10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically,
    ) {
        ScenePicture(topic.pic, c.isDark, "", Modifier.width(88.dp), corner = 12, ratio = SCENE_RATIO, sample = 4)
        Column(Modifier.weight(1f)) {
            Text(topic.title, style = ZnakyType.bodyStrong, color = c.textPrimary)
            Text(topic.note, style = ZnakyType.footnote, color = c.textSecondary)
        }
        if (done) Icon(painterResource(DsR.drawable.ph_check), "Вивчено", tint = c.onPrimaryTint, modifier = Modifier.size(17.dp))
        Icon(painterResource(DsR.drawable.ph_caret_right), null, tint = c.textTertiary, modifier = Modifier.size(16.dp))
    }
}

/** One part: the live scene, how it works, what to watch for, the clauses of the Rules and the way to the next topic. */
@Composable
internal fun TopicScreen(
    book: BlockBook,
    block: PartBlock,
    id: String,
    onBack: () -> Unit,
    /** Marks the topic as read and opens another one of the block, or the block itself when null. */
    onNext: (String?) -> Unit,
    onPrevious: (String) -> Unit,
    onLesson: (String) -> Unit,
    onOpenTheory: (RuleTarget) -> Unit,
) {
    val c = ZnakyTheme.colors
    val topic = book.topics.getValue(id)
    val at = block.topics.indexOf(id)
    val next = block.topics.getOrNull(at + 1)
    Column(Modifier.fillMaxSize().background(c.background).statusBarsPadding()) {
        Header(topic.title, "${at + 1} / ${block.topics.size}", "Тема ${at + 1} із ${block.topics.size}", onBack)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            MovingPicture(topic.pic, c.isDark, topic.about)
            Text(topic.top, style = ZnakyType.headline, color = c.textPrimary, modifier = Modifier.padding(horizontal = 4.dp).semantics { heading() })
            Panel { topic.how.forEachIndexed { i, text -> Step(i + 1, text) } }
            Panel {
                Text(topic.head, style = ZnakyType.bodyStrong, color = c.textPrimary, modifier = Modifier.semantics { heading() })
                topic.signs.forEach { Sign(it) }
            }
            val quotes = book.quotes(topic)
            if (quotes.isNotEmpty()) Panel { quotes.forEach { RuleQuoteBlock(it, onOpen = onOpenTheory) } }
            if (topic.lesson != null) LeadCard(DsR.drawable.ph_play, onClick = { onLesson(topic.lesson) }, back = c.surface) {
                Column(Modifier.weight(1f)) {
                    Text("Урок з анімацією", style = ZnakyType.bodyStrong, color = c.textPrimary)
                    Text("Крок за кроком і міні-тест", style = ZnakyType.footnote, color = c.textSecondary)
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp).navigationBarsPadding(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (at > 0) ZButton("Попередня", onClick = { onPrevious(block.topics[at - 1]) }, kind = ButtonKind.Tinted)
            ZButton(next?.let { "Далі: ${book.topics.getValue(it).title}" } ?: "Завершити блок", onClick = { onNext(next) }, modifier = Modifier.weight(1f))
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
private fun Sign(text: String) {
    val c = ZnakyTheme.colors
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.padding(top = 8.dp).size(7.dp).background(hueColors("orange", c.isDark).second, CircleShape))
        Text(text, style = ZnakyType.body, color = c.textPrimary, modifier = Modifier.weight(1f))
    }
}
