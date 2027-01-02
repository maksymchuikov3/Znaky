package com.znaky.feature.learn

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.znaky.core.designsystem.component.CourseButton
import com.znaky.core.designsystem.component.GoOnColors
import com.znaky.core.designsystem.component.SegmentedControl
import com.znaky.core.designsystem.component.ZCard
import com.znaky.core.designsystem.theme.ZnakyTheme
import com.znaky.core.designsystem.theme.ZnakyType
import com.znaky.core.domain.resume.QUICK_TEST
import com.znaky.core.domain.resume.SHORT_TEST
import com.znaky.core.model.questionsCount
import com.znaky.core.designsystem.R as DsR

internal const val END_COUNT = "Скільки питань"
internal const val END_COUNT_NOTE = "Лише з цього розділу"
internal const val END_TEST = "Закріпити тему"

/** How many questions a section test may take: 5, 10 or the whole section, which comes last; a short one is always taken whole. */
internal fun testSizes(questions: Int): List<Int> = listOf(QUICK_TEST, SHORT_TEST).filter { it < questions } + questions

/**
 * The end of a section on the page with its last text (Maks, 2027-01-02: no page of its own): a quiet line, the section
 * test and the next section, in the colours of the reader. Every row is as tall as [PageMetrics] measures it.
 */
@Composable
internal fun SectionEnd(end: Piece.End, styles: ReaderStyles, colors: ReaderColors, onTest: (count: Int?) -> Unit, onNext: () -> Unit, modifier: Modifier = Modifier) {
    val sizes = testSizes(end.questions)
    var picked by rememberSaveable { mutableStateOf(0) }
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(PageMetrics.GAP)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(PageMetrics.RULE_GAP)) {
            val line = colors.muted.copy(alpha = 0.3f)
            Box(Modifier.weight(1f).height(1.dp).background(line))
            BasicText(end.done, style = styles.caption.copy(color = colors.muted))
            Box(Modifier.weight(1f).height(1.dp).background(line))
        }
        if (end.questions > 0) {
            if (sizes.size > 1) {
                Row(
                    Modifier.fillMaxWidth().heightIn(min = PageMetrics.END_ROW),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(PageMetrics.END_GAP),
                ) {
                    Column(Modifier.weight(1f)) {
                        BasicText(END_COUNT, style = styles.endTitle.copy(color = colors.text))
                        BasicText(END_COUNT_NOTE, style = styles.endNote.copy(color = colors.muted))
                    }
                    Row(
                        Modifier.clip(RoundedCornerShape(14.dp)).background(colors.panel).padding(PageMetrics.END_SIZES_PAD)
                            .semantics { contentDescription = END_COUNT }.selectableGroup(),
                    ) {
                        sizes.forEachIndexed { i, size ->
                            val on = i == picked.coerceIn(sizes.indices)
                            Box(
                                Modifier.size(PageMetrics.END_SIZE, PageMetrics.END_ROW - PageMetrics.END_SIZES_PAD * 2).clip(RoundedCornerShape(11.dp))
                                    .background(if (!on) Color.Transparent else if (colors == Night) NightPicked else colors.bg)
                                    .selectable(selected = on, role = Role.RadioButton, onClick = { picked = i }),
                                contentAlignment = Alignment.Center,
                            ) {
                                BasicText("$size", style = styles.endTitle.copy(color = if (on) colors.text else colors.muted), maxLines = 1, softWrap = false)
                            }
                        }
                    }
                }
            }
            val size = sizes[picked.coerceIn(sizes.indices)]
            Row(
                Modifier.fillMaxWidth().heightIn(min = PageMetrics.END_BUTTON).clip(RoundedCornerShape(18.dp)).background(GoOnColors.fill)
                    .clickable(role = Role.Button, onClickLabel = questionsCount(size)) { onTest(size.takeIf { it < end.questions }) },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
            ) {
                Icon(painterResource(DsR.drawable.ph_play), contentDescription = null, tint = GoOnColors.ink, modifier = Modifier.size(20.dp))
                BasicText(END_TEST, style = styles.endButton.copy(color = GoOnColors.ink))
            }
        }
        end.next?.let { (_, title) ->
            Row(
                Modifier.fillMaxWidth().heightIn(min = PageMetrics.END_ROW).clip(RoundedCornerShape(12.dp)).clickable(role = Role.Button, onClick = onNext),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(PageMetrics.END_GAP),
            ) {
                Column(Modifier.weight(1f)) {
                    BasicText(end.nextLabel, style = styles.endNote.copy(color = colors.muted))
                    BasicText(title, style = styles.endTitle.copy(color = colors.text))
                }
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = colors.accent, modifier = Modifier.size(PageMetrics.END_ARROW))
            }
        }
    }
}

/** The chosen number in the night theme: lighter than the frame around it. */
private val NightPicked = Color(0xFF3B372D)

/**
 * End of a section in the view «Пункти» (variant A «Картка завершення»): a ring with the section number, «Розділ прочитано»,
 * then how many questions to take (5, 10 or all) and «Закріпити тему». Mistakes still go to «Повторення».
 */
@Composable
internal fun SectionDoneCard(number: String, questions: Int, onTest: (count: Int?) -> Unit, modifier: Modifier = Modifier, unit: String = "Розділ") {
    val c = ZnakyTheme.colors
    val sizes = testSizes(questions)
    val done = "${if (unit == "Глава") "Главу" else unit} %sпрочитано"
    var picked by rememberSaveable { mutableStateOf(0) }
    ZCard(modifier.fillMaxWidth(), radius = 22.dp) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(76.dp).semantics { contentDescription = done.format("$number ") }, contentAlignment = Alignment.Center) {
                val track = c.primaryTint
                val ring = c.primary
                Canvas(Modifier.fillMaxSize()) {
                    val w = 6.dp.toPx()
                    val inset = w / 2
                    val arc = Size(size.width - w, size.height - w)
                    drawArc(track, 0f, 360f, false, Offset(inset, inset), arc, style = Stroke(w))
                    drawArc(ring, -90f, 360f, false, Offset(inset, inset), arc, style = Stroke(w, cap = StrokeCap.Round))
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(number, style = ZnakyType.title2, color = c.textPrimary)
                    Text(unit.lowercase(), style = ZnakyType.caption, color = c.textTertiary)
                }
            }
            Spacer(Modifier.height(12.dp))
            Text(done.format(""), style = ZnakyType.headline, color = c.textPrimary)
            if (questions > 0) {
                Text(
                    "Закріплення: ${questionsCount(questions)} лише з цього розділу",
                    style = ZnakyType.footnote,
                    color = c.textSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 2.dp),
                )
                Spacer(Modifier.height(14.dp))
                if (sizes.size > 1) {
                    Text("СКІЛЬКИ ПИТАНЬ", style = ZnakyType.footnote, color = c.textTertiary, modifier = Modifier.fillMaxWidth().padding(start = 6.dp, bottom = 6.dp))
                    SegmentedControl(sizes.map { "$it" }, picked, { picked = it }, Modifier.semantics { contentDescription = "Скільки питань" })
                    Spacer(Modifier.height(10.dp))
                }
                val size = sizes[picked.coerceIn(sizes.indices)]
                CourseButton("Закріпити тему", questionsCount(size), { onTest(size.takeIf { it < questions }) })
                Row(
                    Modifier.padding(top = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(Icons.Rounded.Sync, contentDescription = null, tint = c.textTertiary, modifier = Modifier.size(14.dp))
                    Text("Помилки потраплять у «Повторення»", style = ZnakyType.footnote, color = c.textTertiary)
                }
            }
        }
    }
}

/** «Далі · розділ N»: the next section as a card with its title and a round arrow. */
@Composable
internal fun NextSectionCard(number: String, title: String, onClick: () -> Unit, unit: String = "Розділ") {
    val c = ZnakyTheme.colors
    ZCard(Modifier.fillMaxWidth(), radius = 22.dp, onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f)) {
                Text("Далі · ${unit.lowercase()} $number", style = ZnakyType.footnote, color = c.textSecondary)
                Text(title, style = ZnakyType.subhead.copy(fontWeight = FontWeight.SemiBold), color = c.textPrimary)
            }
            Box(Modifier.size(52.dp).clip(CircleShape).background(c.primary), contentAlignment = Alignment.Center) {
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = c.onPrimary, modifier = Modifier.size(22.dp))
            }
        }
    }
}
