package com.znaky.feature.learn

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.znaky.core.designsystem.component.CourseButton
import com.znaky.core.designsystem.component.SegmentedControl
import com.znaky.core.designsystem.component.ZCard
import com.znaky.core.designsystem.theme.ZnakyTheme
import com.znaky.core.designsystem.theme.ZnakyType
import com.znaky.core.domain.resume.QUICK_TEST
import com.znaky.core.domain.resume.SHORT_TEST
import com.znaky.core.model.questionsCount

/**
 * The last page of a section, after its text: the section test and the next section. The text pages before it
 * hold nothing but the rules.
 */
@Composable
internal fun SectionEnd(
    number: String,
    questions: Int,
    onTest: (count: Int?) -> Unit,
    /** Number and title of the next section; null after the last one. */
    next: Pair<String, String>?,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
    unit: String = "Розділ",
) {
    // Scrolls only when a large system font does not fit.
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically)) {
        SectionDoneCard(number, questions, onTest, unit = unit)
        if (next != null) NextSectionCard(next.first, next.second, onNext, unit)
    }
}

/**
 * End of a section (variant A «Картка завершення»): a ring with the section number, «Розділ прочитано»,
 * then how many questions to take (5, 10 or all) and «Закріпити тему». Mistakes still go to «Повторення».
 */
@Composable
internal fun SectionDoneCard(number: String, questions: Int, onTest: (count: Int?) -> Unit, modifier: Modifier = Modifier, unit: String = "Розділ") {
    val c = ZnakyTheme.colors
    // The whole section last; a short one is always taken as a whole.
    val sizes = listOf(QUICK_TEST, SHORT_TEST).filter { it < questions } + questions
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
