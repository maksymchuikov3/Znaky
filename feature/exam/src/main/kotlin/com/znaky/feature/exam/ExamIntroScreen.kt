package com.znaky.feature.exam

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ConfirmationNumber
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.znaky.core.designsystem.component.LargeTitle
import com.znaky.core.designsystem.component.TopBar
import com.znaky.core.designsystem.component.ZButton
import com.znaky.core.designsystem.theme.ZnakyTheme
import com.znaky.core.designsystem.theme.ZnakyType
import kotlinx.coroutines.launch

/** Concept A «Екзаменаційний квиток»: the rules live on a ticket; the start button tears its stub off. */
@Composable
internal fun ExamIntroScreen(onStart: () -> Unit, onBack: () -> Unit) {
    val c = ZnakyTheme.colors
    val scope = rememberCoroutineScope()
    val tear = remember { Animatable(0f) }
    var starting by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().background(c.background).statusBarsPadding()) {
        TopBar(onBack = onBack)
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            LargeTitle("Пробний іспит", subtitle = "Усе як у сервісному центрі МВС.")
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp).clip(RoundedCornerShape(24.dp)).background(c.surface)) {
                Row(
                    Modifier.fillMaxWidth().background(c.primaryTint).padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("КВИТОК", style = ZnakyType.caption.copy(letterSpacing = 1.6.sp), color = c.onPrimaryTint.copy(alpha = 0.75f))
                        Text("Теоретичний іспит", style = ZnakyType.headline, color = c.onPrimaryTint)
                    }
                    Icon(Icons.Rounded.ConfirmationNumber, contentDescription = null, tint = c.onPrimaryTint)
                }
                Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min).padding(vertical = 18.dp, horizontal = 8.dp)) {
                    Field("20", "питань", c.link, Modifier.weight(1f))
                    DashedDivider(c.separator, Modifier.width(2.dp).fillMaxHeight())
                    Field("20", "хвилин", c.accent, Modifier.weight(1f))
                    DashedDivider(c.separator, Modifier.width(2.dp).fillMaxHeight())
                    Field("2", "помилки\nможна", c.error, Modifier.weight(1f))
                }
                Row(
                    Modifier.padding(horizontal = 18.dp).padding(bottom = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = c.success, modifier = Modifier.size(18.dp))
                    Text("Без підказок. Правильні відповіді й пояснення побачиш після іспиту.", style = ZnakyType.subhead, color = c.textSecondary)
                }
                TicketPerforation()
                Row(
                    Modifier.fillMaxWidth()
                        .graphicsLayer { translationY = tear.value * 40.dp.toPx(); alpha = 1f - tear.value }
                        .padding(horizontal = 18.dp).padding(top = 6.dp, bottom = 18.dp)
                        .semantics(mergeDescendants = true) { contentDescription = "Третя помилка завершує іспит" },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("ТРЕТЯ ПОМИЛКА", style = ZnakyType.caption.copy(letterSpacing = 1.2.sp), color = c.textTertiary)
                        Text("завершує іспит", style = ZnakyType.bodyStrong, color = c.textPrimary)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        MistakeSquare(used = false, size = 18.dp)
                        MistakeSquare(used = false, size = 18.dp)
                        MistakeSquare(used = true, size = 18.dp)
                    }
                }
            }
            Text(
                "Порада: проходь без пауз, як справжній іспит.",
                style = ZnakyType.subhead,
                color = c.textTertiary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
            )
        }
        Box(Modifier.navigationBarsPadding()) {
            ZButton(
                "Відірвати й почати",
                onClick = {
                    if (!starting) {
                        starting = true
                        scope.launch {
                            tear.animateTo(1f, tween(260))
                            onStart()
                            tear.snapTo(0f)
                            starting = false
                        }
                    }
                },
                icon = Icons.Rounded.PlayArrow,
                modifier = Modifier.fillMaxWidth().padding(16.dp),
            )
        }
    }
}

/** One field of the ticket: big coloured number with a short label. */
@Composable
private fun Field(number: String, label: String, tint: Color, modifier: Modifier) {
    val c = ZnakyTheme.colors
    Column(
        modifier.semantics(mergeDescendants = true) {},
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(number, style = ZnakyType.largeTitle.copy(fontSize = 38.sp, lineHeight = 42.sp), color = tint)
        Text(label, style = ZnakyType.footnote, color = c.textSecondary, textAlign = TextAlign.Center)
    }
}
