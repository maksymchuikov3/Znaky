package com.znaky.feature.exam

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.znaky.core.designsystem.component.QuestionImage
import com.znaky.core.designsystem.theme.ZnakyTheme
import com.znaky.core.designsystem.theme.ZnakyType
import com.znaky.core.model.Question

/**
 * Variant B «Компактний список»: one row per question (number, text in one line); a tap opens the
 * same structure for every question — original picture, chosen / correct answer, the cited clause of
 * the Rules word for word, and a link into the theory. Nothing of our own is added.
 */
@Composable
internal fun ReviewRow(
    number: Int,
    question: Question,
    chosenId: String?,
    review: ReviewData,
    expanded: Boolean,
    onToggle: () -> Unit,
    onOpenTheory: (TheoryLink) -> Unit,
) {
    val c = ZnakyTheme.colors
    val correct = chosenId == question.correctAnswerId
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(c.surface),
    ) {
        Row(
            Modifier.fillMaxWidth()
                .clickable(role = Role.Button, onClick = onToggle)
                .semantics { stateDescription = if (expanded) "Розгорнуто" else "Згорнуто" }
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            NumberBadge(number, if (correct) c.success else c.error, if (correct) c.successTint else c.errorTint)
            Text(
                question.text,
                style = ZnakyType.subhead.copy(fontWeight = FontWeight.SemiBold),
                color = c.textPrimary,
                maxLines = if (expanded) Int.MAX_VALUE else 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Icon(
                if (expanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                contentDescription = null,
                tint = c.textTertiary,
            )
        }
        AnimatedVisibility(expanded, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
            Column(
                Modifier.padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                question.imageAsset?.let { QuestionImage(it) }
                if (!correct) {
                    question.answers.firstOrNull { it.id == chosenId }?.let {
                        AnswerLine("ОБРАНО", it.text, Icons.Rounded.Close, c.error, c.errorTint)
                    }
                }
                AnswerLine(
                    "ПРАВИЛЬНО",
                    question.answers.first { it.id == question.correctAnswerId }.text,
                    Icons.Rounded.Check,
                    c.success,
                    c.successTint,
                )
                Explanation(question, review, onOpenTheory)
            }
        }
    }
}

@Composable
private fun NumberBadge(number: Int, color: Color, tint: Color) {
    Box(Modifier.sizeIn(minWidth = 26.dp).height(26.dp).clip(CircleShape).background(tint).padding(horizontal = 6.dp), contentAlignment = Alignment.Center) {
        Text("$number", style = ZnakyType.footnote.copy(fontWeight = FontWeight.ExtraBold), color = color)
    }
}

@Composable
private fun AnswerLine(label: String, text: String, icon: ImageVector, color: Color, tint: Color) {
    val c = ZnakyTheme.colors
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(tint).padding(horizontal = 11.dp, vertical = 9.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(Modifier.padding(top = 1.dp).size(20.dp).clip(CircleShape).background(color), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = if (c.isDark) c.background else Color.White, modifier = Modifier.size(14.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(label, style = ZnakyType.caption.copy(fontSize = 10.5.sp, letterSpacing = 0.8.sp, fontWeight = FontWeight.ExtraBold), color = color)
            Text(text, style = ZnakyType.subhead, color = c.textPrimary)
        }
    }
}

/** Verbatim clauses of the Rules (only those the question cites) and the links into the theory. */
@Composable
private fun Explanation(question: Question, review: ReviewData, onOpenTheory: (TheoryLink) -> Unit) {
    val c = ZnakyTheme.colors
    val quotes = ruleQuotes(question, review.rules)
    val links = theoryLinks(question, review.topicTitles)
    val official = question.meaningfulExplanation
    if (quotes.isEmpty() && links.isEmpty() && official == null) return
    Text(
        if (quotes.isEmpty() && official == null) "ТЕОРІЯ" else "ПОЯСНЕННЯ",
        style = ZnakyType.caption.copy(letterSpacing = 1.sp),
        color = c.textTertiary,
        modifier = Modifier.padding(top = 4.dp),
    )
    official?.let { Text(it, style = ZnakyType.subhead, color = c.textSecondary) }
    quotes.forEach { q ->
        Row(
            Modifier.fillMaxWidth().height(IntrinsicSize.Min).clip(RoundedCornerShape(10.dp)).background(c.background),
        ) {
            Box(Modifier.width(3.dp).fillMaxHeight().background(c.primary))
            Text(
                buildAnnotatedString {
                    if (quotes.size > 1) withStyle(SpanStyle(fontWeight = FontWeight.Bold, fontFamily = FontFamily.Default)) { append(q.label + "\n") }
                    append("«${q.text}»")
                },
                style = ZnakyType.subhead.copy(fontFamily = FontFamily.Serif),
                color = c.textSecondary,
                modifier = Modifier.padding(horizontal = 11.dp, vertical = 9.dp),
            )
        }
    }
    links.forEach { link ->
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(c.primaryTint)
                .clickable(role = Role.Button) { onOpenTheory(link) }
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(Icons.AutoMirrored.Rounded.MenuBook, contentDescription = null, tint = c.link, modifier = Modifier.size(18.dp))
            Text(
                buildAnnotatedString {
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(link.label) }
                    if (link.point != null) append(" · відкрити в теорії")
                },
                style = ZnakyType.subhead,
                color = c.link,
                modifier = Modifier.weight(1f),
            )
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = c.link, modifier = Modifier.size(20.dp))
        }
    }
}
