package com.znaky.feature.exam

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.znaky.core.designsystem.component.LargeTitle
import com.znaky.core.designsystem.component.TopBar
import com.znaky.core.designsystem.component.ZButton
import com.znaky.core.designsystem.component.ZCard
import com.znaky.core.designsystem.theme.ZnakyTheme
import com.znaky.core.designsystem.theme.ZnakyType

@Composable
internal fun ExamIntroScreen(onStart: () -> Unit, onBack: () -> Unit) {
    val c = ZnakyTheme.colors
    Column(Modifier.fillMaxSize().background(c.background).statusBarsPadding()) {
        TopBar(onBack = onBack)
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            LargeTitle("Пробний іспит", subtitle = "Усе як у сервісному центрі МВС.")
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(top = 4.dp).height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                BigNumber("20", "питань", c.primaryTint, c.onPrimaryTint, Modifier.weight(1f))
                BigNumber("20", "хвилин", c.accentTint, c.onAccentTint, Modifier.weight(1f))
                BigNumber("2", "помилки\nможна", c.errorTint, c.error, Modifier.weight(1f))
            }
            ZCard(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                Column {
                    Text("Як рахується результат", style = ZnakyType.headline, color = c.textPrimary)
                    ResultExample("18 правильно, 2 помилки", correct = 18, wrong = 2, passed = true, Modifier.padding(top = 12.dp))
                    ResultExample("3 помилки", correct = 17, wrong = 3, passed = false, Modifier.padding(top = 16.dp))
                }
            }
            ZCard(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(c.successTint), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Lock, contentDescription = null, tint = c.success)
                    }
                    Column(Modifier.weight(1f)) {
                        Text("Без підказок", style = ZnakyType.headline, color = c.textPrimary)
                        Text("Правильні відповіді й пояснення побачиш після іспиту", style = ZnakyType.subhead, color = c.textSecondary)
                    }
                }
            }
        }
        ZButton("Почати іспит", onClick = onStart, icon = Icons.Rounded.Timer, modifier = Modifier.fillMaxWidth().padding(16.dp))
    }
}

/** Big number tile: «20 питань», «20 хвилин», «2 помилки можна». */
@Composable
private fun BigNumber(number: String, label: String, bg: Color, tint: Color, modifier: Modifier) {
    val c = ZnakyTheme.colors
    Column(
        modifier.fillMaxHeight().clip(RoundedCornerShape(22.dp)).background(bg).padding(vertical = 16.dp, horizontal = 6.dp)
            .semantics(mergeDescendants = true) {},
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(number, style = ZnakyType.largeTitle.copy(fontSize = 40.sp, lineHeight = 44.sp), color = tint)
        Text(
            label,
            style = ZnakyType.footnote,
            color = c.textPrimary,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}

/** One worked example: a row of 20 answer squares and a «Склав» / «Не склав» pill. */
@Composable
private fun ResultExample(caption: String, correct: Int, wrong: Int, passed: Boolean, modifier: Modifier = Modifier) {
    val c = ZnakyTheme.colors
    val verdict = if (passed) "Склав" else "Не склав"
    Column(modifier.semantics(mergeDescendants = true) { contentDescription = "$caption: $verdict" }) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(caption, style = ZnakyType.subhead, color = c.textSecondary, modifier = Modifier.weight(1f))
            Row(
                Modifier.clip(RoundedCornerShape(14.dp)).background(if (passed) c.successTint else c.errorTint)
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                val tint = if (passed) c.success else c.error
                Icon(if (passed) Icons.Rounded.Check else Icons.Rounded.Close, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
                Text(verdict, style = ZnakyType.footnote, color = tint)
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            repeat(correct + wrong) { i ->
                Box(
                    Modifier.weight(1f).aspectRatio(1f).clip(RoundedCornerShape(4.dp))
                        .background(if (i < correct) c.success else c.error),
                )
            }
        }
    }
}
