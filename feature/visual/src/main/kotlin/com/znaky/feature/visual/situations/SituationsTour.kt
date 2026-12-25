package com.znaky.feature.visual.situations

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateRectAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.znaky.core.designsystem.R
import com.znaky.core.designsystem.component.ZButton
import com.znaky.core.designsystem.theme.ZnakyTheme
import com.znaky.core.designsystem.theme.ZnakyType
import com.znaky.core.model.pluralForm
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.sin

/** Parts of the question screen the tour points at, in the order of the steps: from the top of the screen down. */
internal enum class TourTarget { SOUND, SCENE, VIEWS, ANSWERS }

internal class TourStep(val target: TourTarget, val title: String, val text: String) {
    /** Read aloud exactly as written on the card. */
    val voice: String get() = "$title. $text"
}

/** The four voiced steps; impersonal wording, see the copy rules of the app. */
internal fun tourSteps(total: Int): List<TourStep> = listOf(
    TourStep(
        TourTarget.SOUND, "Голосовий супровід",
        "Підказки й розбір ситуацій озвучуються. Звук вимикається цією кнопкою.",
    ),
    TourStep(
        TourTarget.SCENE, "Розбір складних ситуацій",
        "У розділі $total ${pluralForm(total, "дорожня ситуація", "дорожні ситуації", "дорожніх ситуацій")}: " +
            "перехрестя, трамвай, світлофор, регулювальник. Сцена повертається свайпом.",
    ),
    TourStep(
        TourTarget.VIEWS, "Три ракурси",
        "Білет — як на картинці в іспиті, місто — панорама вулиці, схема — вид зверху.",
    ),
    TourStep(
        TourTarget.ANSWERS, "Спершу відповідь",
        "Потім анімація показує правильний проїзд і приклад ДТП, а розбір містить посилання на пункт Правил дорожнього руху.",
    ),
)

/** The button of [Views] named last in the first [chars] characters of [line]; the first one before any is named. */
internal fun viewNamedAt(line: String, chars: Int): Int =
    Views.indices.filter { i -> line.indexOf(Views[i].second, ignoreCase = true).let { it in 0..chars } }
        .maxByOrNull { line.indexOf(Views[it].second, ignoreCase = true) } ?: 0

/**
 * Guided tour over the question screen: the screen dims, the part the [step] talks about stays lit
 * with a soft pulsing outline, and a card with the text sits on the free half of the screen. The
 * text is read aloud by [narrator] while [soundOn]; without a Ukrainian voice a short notice says
 * that the text stays on the screen.
 */
@Composable
internal fun SituationsTour(
    step: Int,
    steps: List<TourStep>,
    targets: Map<TourTarget, Rect>,
    narrator: Narrator,
    soundOn: Boolean,
    onNext: () -> Unit,
    onSkip: () -> Unit,
) {
    val c = ZnakyTheme.colors
    val s = steps[step]
    val last = step == steps.lastIndex
    var origin by remember { mutableStateOf(Offset.Zero) }
    val hole = targets[s.target]?.translate(-origin) ?: Rect.Zero
    val spot by animateRectAsState(hole, tween(450, easing = FastOutSlowInEasing), label = "spot")
    val pulse by rememberInfiniteTransition(label = "pulse").animateFloat(
        0f, 1f, infiniteRepeatable(tween(1400, easing = LinearEasing), RepeatMode.Restart), label = "pulse",
    )
    var noVoice by remember { mutableStateOf(false) }

    BackHandler(onBack = onSkip)

    LaunchedEffect(step, soundOn, narrator.ready) {
        narrator.stop() // the previous step falls silent at once
        if (!soundOn || !narrator.ready) return@LaunchedEffect
        if (narrator.available) {
            delay(350) // let the spotlight settle first
            narrator.say(s.voice)
        } else if (step == 0) {
            noVoice = true
            delay(3500)
            noVoice = false
        }
    }

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .onGloballyPositioned { origin = it.boundsInRoot().topLeft }
            // Taps outside the card do nothing: the screen below waits for the tour.
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {},
    ) {
        val dim = if (c.isDark) Color(0xA8050608) else Color(0x8C2B2622)
        Canvas(Modifier.fillMaxSize().graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }) {
            drawRect(dim)
            if (spot.width > 0f) {
                val pad = 6.dp.toPx()
                val r = CornerRadius(22.dp.toPx())
                val tl = Offset(spot.left - pad, spot.top - pad)
                val sz = androidx.compose.ui.geometry.Size(spot.width + 2 * pad, spot.height + 2 * pad)
                drawRoundRect(Color.Black, tl, sz, r, blendMode = BlendMode.Clear)
                val grow = 2.dp.toPx() + 8.dp.toPx() * pulse
                drawRoundRect(
                    Color.White.copy(alpha = 0.75f * (1f - pulse)),
                    Offset(tl.x - grow, tl.y - grow),
                    androidx.compose.ui.geometry.Size(sz.width + 2 * grow, sz.height + 2 * grow),
                    CornerRadius(r.x + grow), style = Stroke(2.dp.toPx()),
                )
            }
        }
        // The card goes to the half of the screen the lit part leaves free.
        val litBelow = spot.center.y > constraints.maxHeight * 0.45f
        Column(
            Modifier
                .align(if (litBelow) Alignment.TopCenter else Alignment.BottomCenter)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = if (litBelow) 76.dp else 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (!litBelow) Notice(noVoice)
            TourCard(s, step, steps.size, last, narrator, soundOn, onNext, onSkip)
            if (litBelow) Notice(noVoice)
        }
    }
}

@Composable
private fun TourCard(
    s: TourStep,
    step: Int,
    count: Int,
    last: Boolean,
    narrator: Narrator,
    soundOn: Boolean,
    onNext: () -> Unit,
    onSkip: () -> Unit,
) {
    val c = ZnakyTheme.colors
    Column(
        Modifier
            .fillMaxWidth()
            .shadow(16.dp, RoundedCornerShape(24.dp))
            .clip(RoundedCornerShape(24.dp))
            .background(c.surface)
            .padding(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 14.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("${step + 1} з $count", style = ZnakyType.footnote, color = c.textTertiary, modifier = Modifier.weight(1f))
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                repeat(count) { i ->
                    val w by animateFloatAsState(if (i == step) 18f else 6f, tween(300), label = "dot")
                    Box(Modifier.size(w.dp, 6.dp).clip(CircleShape).background(if (i <= step) c.primary else c.separator))
                }
            }
        }
        Text(s.title, style = ZnakyType.title2, color = c.textPrimary, modifier = Modifier.padding(top = 8.dp))
        Text(s.text, style = ZnakyType.subhead, color = c.textSecondary, modifier = Modifier.padding(top = 4.dp))
        Row(Modifier.fillMaxWidth().padding(top = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            VoiceChip(speaking = narrator.speaking, enabled = soundOn && narrator.available) {
                narrator.say(s.voice)
            }
            Spacer(Modifier.weight(1f))
            Text(
                "Пропустити",
                style = ZnakyType.footnote, color = c.textSecondary,
                modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable(role = Role.Button, onClick = onSkip).padding(horizontal = 10.dp, vertical = 10.dp),
            )
            Spacer(Modifier.width(4.dp))
            ZButton(if (last) "Почати" else "Далі", onClick = onNext)
        }
    }
}

/** Speaker with a small live waveform; a tap repeats the line. */
@Composable
private fun VoiceChip(speaking: Boolean, enabled: Boolean, onRepeat: () -> Unit) {
    val c = ZnakyTheme.colors
    val phase by rememberInfiniteTransition(label = "wave").animateFloat(
        0f, 6.2832f, infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Restart), label = "phase",
    )
    Row(
        Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(c.primaryTint)
            .clickable(enabled = enabled, role = Role.Button, onClick = onRepeat)
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .semantics { contentDescription = if (enabled) "Повторити озвучення" else "Озвучення вимкнено" },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(Modifier.size(26.dp).clip(CircleShape).background(if (enabled) c.primary else c.textTertiary), contentAlignment = Alignment.Center) {
            Icon(
                painterResource(if (enabled) R.drawable.ph_speaker_high else R.drawable.ph_speaker_slash),
                contentDescription = null, tint = c.onPrimary, modifier = Modifier.size(15.dp),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
            repeat(7) { i ->
                val h = if (speaking) 4f + 12f * abs(sin(phase + i * 1.3f) * sin(phase * 0.5f + i * 0.7f)) else 4f
                Box(Modifier.size(3.dp, h.dp).clip(CircleShape).background(c.onPrimaryTint))
            }
        }
    }
}

@Composable
private fun Notice(visible: Boolean) {
    val c = ZnakyTheme.colors
    AnimatedVisibility(visible, enter = fadeIn(tween(200)), exit = fadeOut(tween(300))) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(c.textPrimary)
                .padding(horizontal = 14.dp, vertical = 11.dp)
                .semantics { liveRegion = LiveRegionMode.Polite },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(painterResource(R.drawable.ph_speaker_slash), contentDescription = null, tint = c.background, modifier = Modifier.size(18.dp))
            Text("Український голос недоступний. Текст показано на екрані", style = ZnakyType.footnote, color = c.background)
        }
    }
}

/** Remembers where each part of the screen is, for the spotlight. */
internal fun Modifier.tourTarget(target: TourTarget, into: MutableMap<TourTarget, Rect>): Modifier =
    onGloballyPositioned { into[target] = it.boundsInRoot() }
