package com.znaky.feature.exam

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import com.znaky.core.designsystem.component.KeyDetailBlock
import com.znaky.core.model.KeyDetails
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.znaky.core.designsystem.component.AnswerReason
import com.znaky.core.designsystem.component.ButtonKind
import com.znaky.core.designsystem.component.ExplanationContent
import com.znaky.core.designsystem.component.NumberBadge
import com.znaky.core.designsystem.component.QuestionImage
import com.znaky.core.designsystem.component.RuleTarget
import com.znaky.core.designsystem.component.ZButton
import com.znaky.core.designsystem.component.ruleLabel
import com.znaky.core.designsystem.component.ruleQuotes
import com.znaky.core.designsystem.theme.ZnakyTheme
import com.znaky.core.designsystem.theme.ZnakyType
import com.znaky.core.domain.exam.ExamSession
import com.znaky.core.domain.review.SimilarQuestion
import com.znaky.core.model.Question
import com.znaky.core.model.pluralForm
import com.znaky.core.model.questionsCount

/** Which questions of the finished exam are looked through. A question without an answer is not a mistake. */
internal enum class ReviewGroup(val label: String, val title: String) {
    MISTAKES("Помилки", "Розбір помилок"),
    SKIPPED("Без відповіді", "Без відповіді"),
    ALL("Усі", "Усі питання"),
}

/** What the review can open and change outside itself. */
internal data class ReviewActions(
    val onSimilar: (SimilarQuestion) -> Unit = {},
    val onOpenVehicle: (kind: String) -> Unit = {},
    val bookmarks: Set<String> = emptySet(),
    val onBookmark: (String) -> Unit = {},
    /** Similar questions answered from this review: id to right or wrong. */
    val similarResults: Map<String, Boolean> = emptyMap(),
)

internal fun ExamSession.inGroup(group: ReviewGroup): List<IndexedValue<Question>> = questions.withIndex().filter { (_, q) ->
    val answer = answers[q.id]
    when (group) {
        ReviewGroup.MISTAKES -> answer != null && !q.isCorrect(answer)
        ReviewGroup.SKIPPED -> answer == null
        ReviewGroup.ALL -> true
    }
}

/** Chips that wrap to the next line, so a large phone font cuts none of them. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ReviewTabs(groups: List<ReviewGroup>, counts: (ReviewGroup) -> Int, selected: ReviewGroup, onSelect: (ReviewGroup) -> Unit) {
    val c = ZnakyTheme.colors
    FlowRow(
        Modifier.fillMaxWidth().selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        groups.forEach { group ->
            val on = group == selected
            Box(
                Modifier.clip(RoundedCornerShape(14.dp)).background(if (on) c.primaryTint else c.surface)
                    .selectable(on, role = Role.Tab) { onSelect(group) }
                    .heightIn(min = 48.dp).padding(horizontal = 12.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    "${group.label} · ${counts(group)}",
                    style = ZnakyType.subhead.copy(fontWeight = FontWeight.SemiBold),
                    color = if (on) c.link else c.textSecondary,
                )
            }
        }
    }
}

/** One question of the result list; a tap opens its review. */
@Composable
internal fun ReviewRow(number: Int, question: Question, chosenId: String?, onOpen: () -> Unit) {
    val c = ZnakyTheme.colors
    val correct = chosenId == question.correctAnswerId
    val status = if (chosenId == null) "без відповіді" else if (correct) "правильно" else "помилка"
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(c.surface)
            .clickable(role = Role.Button, onClickLabel = "Відкрити розбір", onClick = onOpen)
            .semantics { contentDescription = "Питання $number, $status. ${question.text}" }
            .heightIn(min = 52.dp).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Solid round badge, same colour as the ticket strip cell.
        NumberBadge(
            "$number",
            if (chosenId == null) c.surfaceMuted else if (correct) c.success else c.error,
            if (chosenId == null) c.textSecondary else if (c.isDark) c.background else Color.White,
            Modifier.size(28.dp),
        )
        Text(
            question.text,
            style = ZnakyType.subhead.copy(fontWeight = FontWeight.SemiBold),
            color = c.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = c.textTertiary)
    }
}

/**
 * Variant 3 «Розбір і практика»: one question per screen — the picture, the chosen and the right answer, the
 * cited clause word for word — and then an official question on the same clause. A reason of our own stands in the
 * card of its answer, only once an expert has checked it.
 * [position] equal to the number of the questions is the end page.
 */
@Composable
internal fun ExamReview(
    session: ExamSession,
    group: ReviewGroup,
    position: Int,
    review: ReviewData,
    actions: ReviewActions,
    today: Long,
    onPosition: (Int) -> Unit,
    onClose: () -> Unit,
    onOpenTheory: (RuleTarget) -> Unit,
) {
    BackHandler(onBack = onClose)
    val items = session.inGroup(group)
    val item = items.getOrNull(position)
    Column(Modifier.fillMaxSize().semantics { paneTitle = group.title }) {
        ReviewHeader(
            title = group.title,
            subtitle = item?.let { "${position + 1} із ${items.size}" },
            bookmarked = item?.let { it.value.id in actions.bookmarks },
            onBookmark = { item?.let { actions.onBookmark(it.value.id) } },
            onClose = onClose,
        )
        if (item == null) {
            ReviewEnd(items.map { it.value }, review, actions.similarResults, today, repeated = !session.rules.partial, onClose)
        } else {
            ReviewProgress(position, items.size)
            key(item.value.id) {
                ReviewPage(item.value, session.answers[item.value.id], review, actions, onOpenTheory, Modifier.weight(1f))
            }
            val last = position + 1 >= items.size
            val similar = review.similar[item.value.id]
            ReviewButtons(
                next = when {
                    !last -> "Наступне"
                    group == ReviewGroup.MISTAKES -> "Завершити"
                    else -> "До результату"
                },
                onNext = { if (last && group != ReviewGroup.MISTAKES) onClose() else onPosition(position + 1) },
                onSimilar = similar?.let { pair -> { actions.onSimilar(pair) } },
            )
        }
    }
}

@Composable
internal fun ReviewHeader(title: String, subtitle: String?, bookmarked: Boolean?, onBookmark: () -> Unit, onClose: () -> Unit) {
    val c = ZnakyTheme.colors
    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onClose) { Icon(Icons.Rounded.Close, contentDescription = "Закрити розбір", tint = c.link) }
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(title, style = ZnakyType.headline, color = c.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.semantics { heading() })
            if (subtitle != null) Text(subtitle, style = ZnakyType.footnote.copy(fontWeight = FontWeight.Normal), color = c.textSecondary)
        }
        if (bookmarked == null) Spacer(Modifier.size(48.dp))
        else IconButton(onClick = onBookmark) {
            Icon(
                if (bookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                contentDescription = if (bookmarked) "Прибрати зі збереженого" else "Зберегти питання",
                tint = if (bookmarked) c.accent else c.textTertiary,
            )
        }
    }
}

@Composable
private fun ReviewProgress(position: Int, count: Int) {
    val c = ZnakyTheme.colors
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        repeat(count) {
            Box(Modifier.weight(1f).height(5.dp).clip(CircleShape).background(if (it <= position) c.primary else c.separator))
        }
    }
}

@Composable
private fun ReviewPage(
    question: Question,
    chosenId: String?,
    review: ReviewData,
    actions: ReviewActions,
    onOpenTheory: (RuleTarget) -> Unit,
    modifier: Modifier,
) {
    val c = ZnakyTheme.colors
    val scroll = rememberScrollState()
    val detail = remember(question.id) { KeyDetails.of(question.id) }
    var marked by rememberSaveable(question.id) { mutableStateOf(false) }
    LaunchedEffect(marked) { if (marked) scroll.animateScrollTo(0) }
    Column(
        modifier.verticalScroll(scroll).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        question.imageAsset?.let { QuestionImage(it, detail = detail.takeIf { marked }) }
        Text(question.text, style = ZnakyType.headline.copy(lineHeight = ZnakyType.body.lineHeight), color = c.textPrimary)
        when (chosenId) {
            null -> AnswerLine("Без відповіді", null, Icons.Rounded.Remove, c.textSecondary, c.surfaceMuted)
            question.correctAnswerId -> Unit
            else -> AnswerLine("Обрано", question.answerText(chosenId), Icons.Rounded.Close, c.error, c.errorTint, question.reasonFor(chosenId))
        }
        AnswerLine("Правильно", question.answerText(question.correctAnswerId), Icons.Rounded.Check, c.success, c.successTint, question.reasonFor(question.correctAnswerId))
        detail?.let { KeyDetailBlock(it, marked, { marked = !marked }) }
        ExplanationContent(question, review.rules, onOpenVehicle = actions.onOpenVehicle, onOpenTheory = onOpenTheory)
        // No clause, but the topic is a section of the Rules: there is still a way into the theory.
        if (ruleQuotes(question.ruleRefs, review.rules).isEmpty()) {
            sectionLink(question, review.topicTitles)?.let { SectionRow(it) { onOpenTheory(RuleTarget(it.section, null)) } }
        }
    }
}

private fun Question.answerText(id: String): String = answers.firstOrNull { it.id == id }?.text.orEmpty()

@Composable
private fun AnswerLine(label: String, text: String?, icon: ImageVector, color: Color, tint: Color, reason: String? = null) {
    val c = ZnakyTheme.colors
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(tint).semantics(mergeDescendants = true) {}
            .padding(horizontal = 11.dp, vertical = 9.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(Modifier.padding(top = 1.dp).size(20.dp).clip(CircleShape).background(color), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = if (c.isDark) c.background else Color.White, modifier = Modifier.size(14.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(label, style = ZnakyType.footnote.copy(fontWeight = FontWeight.Bold), color = color)
            if (text != null) Text(text, style = ZnakyType.callout.copy(fontWeight = if (reason == null) ZnakyType.callout.fontWeight else FontWeight.SemiBold), color = c.textPrimary)
            reason?.let { AnswerReason(it) }
        }
    }
}

@Composable
private fun SectionRow(link: SectionLink, onOpen: () -> Unit) {
    val c = ZnakyTheme.colors
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(c.primaryTint).clickable(role = Role.Button, onClick = onOpen)
            .heightIn(min = 48.dp).padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(Icons.AutoMirrored.Rounded.MenuBook, contentDescription = null, tint = c.link, modifier = Modifier.size(18.dp))
        Text(link.label, style = ZnakyType.subhead.copy(fontWeight = FontWeight.Bold), color = c.link, modifier = Modifier.weight(1f))
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = c.link, modifier = Modifier.size(20.dp))
    }
}

/** «Схоже питання» beside the way on; one under the other when a large phone font leaves no room. */
@Composable
private fun ReviewButtons(next: String, onNext: () -> Unit, onSimilar: (() -> Unit)?) {
    val bar = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 10.dp)
    if (LocalDensity.current.fontScale >= 1.3f) {
        Column(bar, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            onSimilar?.let { ZButton("Схоже питання", onClick = it, kind = ButtonKind.Tinted, modifier = Modifier.fillMaxWidth()) }
            ZButton(next, onClick = onNext, modifier = Modifier.fillMaxWidth())
        }
    } else {
        Row(bar, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            onSimilar?.let { ZButton("Схоже питання", onClick = it, kind = ButtonKind.Tinted, modifier = Modifier.weight(1f)) }
            ZButton(next, onClick = onNext, modifier = Modifier.weight(1f))
        }
    }
}

/** The end of the review: what was looked through, when it comes back and which clauses the mistakes are about. */
@Composable
private fun ReviewEnd(mistakes: List<Question>, review: ReviewData, similar: Map<String, Boolean>, today: Long, repeated: Boolean, onDone: () -> Unit) {
    val c = ZnakyTheme.colors
    // The boat course has no repetition to promise.
    val due = if (repeated) mistakes.mapNotNull { review.dueDays[it.id] } else emptyList()
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        EndCard {
            Text("Розбір завершено", style = ZnakyType.footnote, color = c.link)
            Text("Розібрано ${mistakesCount(mistakes.size)}", style = ZnakyType.title, color = c.textPrimary)
            if (similar.isNotEmpty()) {
                Text("Схожі питання: ${similar.count { it.value }} із ${similar.size} правильно", style = ZnakyType.callout, color = c.textSecondary)
            }
            ZButton("Готово", onClick = onDone, modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
        }
        if (due.isNotEmpty()) EndCard {
            EndRow("Наступне повторення", dueLabel(due.min(), today))
            EndRow("У повторенні", questionsCount(due.size))
        }
        EndCard {
            Text("Теми помилок", style = ZnakyType.bodyStrong, color = c.textPrimary, modifier = Modifier.semantics { heading() })
            mistakeTopics(mistakes, review).forEach { (name, count) -> EndRow(name, "$count ${pluralForm(count, "помилка", "помилки", "помилок")}") }
        }
    }
}

@Composable
private fun EndCard(content: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(ZnakyTheme.colors.surface).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) { content() }
}

@Composable
private fun EndRow(label: String, value: String) {
    val c = ZnakyTheme.colors
    if (LocalDensity.current.fontScale >= 1.3f) {
        Column(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}.padding(vertical = 6.dp)) {
            Text(label, style = ZnakyType.callout, color = c.textPrimary)
            Text(value, style = ZnakyType.bodyStrong, color = c.link)
        }
    } else {
        Row(
            Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}.padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(label, style = ZnakyType.callout, color = c.textPrimary, modifier = Modifier.weight(1f))
            Text(value, style = ZnakyType.bodyStrong, color = c.link)
        }
    }
}

internal fun mistakesCount(n: Int): String = "$n ${pluralForm(n, "помилку", "помилки", "помилок")}"

internal fun dueLabel(dueEpochDay: Long, today: Long): String = when (val days = (dueEpochDay - today).toInt()) {
    in Int.MIN_VALUE..0 -> "Сьогодні"
    1 -> "Завтра"
    else -> "Через $days ${pluralForm(days, "день", "дні", "днів")}"
}

/**
 * The mistakes by clause, the most frequent first. A mistake counts once, under the clause it shares with
 * the others if there is one; a question without a clause counts under its topic.
 */
internal fun mistakeTopics(mistakes: List<Question>, review: ReviewData): List<Pair<String, Int>> {
    val refs = mistakes.associateWith { q -> q.ruleRefs.filter { !review.rules[it].isNullOrBlank() } }
    val uses = refs.values.flatten().groupingBy { it }.eachCount()
    return mistakes.map { q ->
        refs.getValue(q).maxByOrNull { uses.getValue(it) }?.let(::ruleLabel) ?: review.topicTitles[q.topicId] ?: "Інші питання"
    }.groupingBy { it }.eachCount().toList().sortedByDescending { it.second }
}
