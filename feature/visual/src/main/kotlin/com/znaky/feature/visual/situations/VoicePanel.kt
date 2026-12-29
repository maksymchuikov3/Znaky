package com.znaky.feature.visual.situations

import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.znaky.core.art.Situations3D
import com.znaky.core.designsystem.R
import com.znaky.core.designsystem.component.ButtonKind
import com.znaky.core.designsystem.component.IosSwitch
import com.znaky.core.designsystem.component.ZButton
import com.znaky.core.designsystem.theme.ZnakyTheme
import com.znaky.core.designsystem.theme.ZnakyType

/** What the voice row of the panel offers. */
internal enum class VoiceAction { START, MUTE, RESUME, NO_VOICE, FAILED }

/** [midway]: the breakdown stands between its beginning and its end. */
internal fun voiceAction(noVoice: Boolean, failed: Boolean, voice: Boolean, playing: Boolean, midway: Boolean): VoiceAction = when {
    noVoice -> VoiceAction.NO_VOICE
    !voice -> if (failed) VoiceAction.FAILED else VoiceAction.START
    playing -> VoiceAction.MUTE
    midway -> VoiceAction.RESUME
    else -> VoiceAction.START
}

/** Start and end of every step in seconds: a step lasts from its line to the next one. */
internal fun stepSpans(cues: List<Situations3D.Cue>, duration: Float): List<ClosedFloatingPointRange<Float>> =
    cues.indices.map { i ->
        val from = if (i == 0) 0f else cues[i].t
        from..maxOf(from, cues.getOrNull(i + 1)?.t ?: duration)
    }

/**
 * The breakdown, the same under the scene and in full screen. Without the voice it goes by taps (Maks, 2026-12-29):
 * the steps as parts of the line, the text of the step, «Повторити» and «Далі». With the voice it plays through:
 * play or pause, the clock, the text of the step and «Озвучувати наступні ситуації». The voice never starts without a tap here.
 */
@Composable
internal fun VoicePanel(
    cues: List<Situations3D.Cue>,
    playback: VoicedPlayback,
    playing: Boolean,
    voice: Boolean,
    voiceNext: Boolean,
    narrator: Narrator,
    /** The step shown while the voice is off. */
    step: Int,
    onToggle: () -> Unit,
    onStep: (Int) -> Unit,
    onVoice: () -> Unit,
    onMute: () -> Unit,
    onVoiceNext: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = ZnakyTheme.colors
    // Derived, so the panel is not composed again on every frame of the animation.
    val midway by remember(playback) { derivedStateOf { playback.time.value > 0f && !playback.ended } }
    val action = voiceAction(narrator.ready && !narrator.available, narrator.failed, voice, playing, midway)
    Column(
        modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(c.surface).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        val large = LocalDensity.current.fontScale > 1.3f
        val voiced = voice && action != VoiceAction.NO_VOICE
        if (voiced) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(
                Modifier.size(48.dp).clip(CircleShape).background(c.primaryTint)
                    .clickable(role = Role.Button, onClick = onToggle)
                    .semantics { contentDescription = if (playing) "Пауза" else "Відтворити" },
                contentAlignment = Alignment.Center,
            ) { Icon(painterResource(if (playing) R.drawable.ph_pause else R.drawable.ph_play), contentDescription = null, tint = c.link, modifier = Modifier.size(20.dp)) }
            if (!large) Steps(cues, playback, playback.step, onStep, Modifier.weight(1f))
            Clock(playback.time, playback.duration)
        }
        val shown = if (voiced) playback.step else step
        if (large || !voiced) Steps(cues, playback, shown, onStep, Modifier.fillMaxWidth())

        cues.getOrNull(shown)?.let { cue ->
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(c.surfaceMuted).padding(horizontal = 12.dp, vertical = 10.dp)
                    // The voice reads the line itself.
                    .semantics(mergeDescendants = true) { if (!voiced) liveRegion = LiveRegionMode.Polite },
            ) {
                Text(listOfNotNull("Крок ${shown + 1} із ${cues.size}", stepName(shown)).joinToString(" · "), style = ZnakyType.caption, color = c.textSecondary)
                Text(cue.text, style = ZnakyType.callout.copy(fontWeight = FontWeight.SemiBold), color = c.textPrimary, modifier = Modifier.padding(top = 2.dp))
            }
        }
        if (!voiced) {
            val again = @Composable { m: Modifier -> ZButton("Повторити", { onStep(shown) }, m, ButtonKind.Tinted, ImageVector.vectorResource(R.drawable.ph_arrow_counter_clockwise)) }
            val on = @Composable { m: Modifier -> ZButton("Далі", { onStep(shown + 1) }, m) }
            val more = shown < cues.lastIndex
            // The first step stands still: there is nothing to play again.
            if (LocalDensity.current.fontScale > 1.15f) Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (more) on(Modifier.fillMaxWidth())
                if (shown > 0) again(Modifier.fillMaxWidth())
            } else Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                // As wide as its word: half of a narrow phone broke it in two.
                if (shown > 0) again(if (more) Modifier else Modifier.weight(1f))
                if (more) on(Modifier.weight(1f))
            }
        }
        val wide = Modifier.fillMaxWidth()
        when (action) {
            VoiceAction.START -> ZButton("Озвучити", onVoice, wide, ButtonKind.Plain, icon = ImageVector.vectorResource(R.drawable.ph_speaker_high))
            VoiceAction.MUTE -> ZButton("Вимкнути голос", onMute, wide, ButtonKind.Tinted, ImageVector.vectorResource(R.drawable.ph_speaker_slash))
            VoiceAction.RESUME -> ZButton("Продовжити", onToggle, wide, icon = ImageVector.vectorResource(R.drawable.ph_play))
            VoiceAction.NO_VOICE -> VoiceNotice("Український голос недоступний", "Завантажити голос", narrator::downloadVoice)
            VoiceAction.FAILED -> VoiceNotice("Озвучення перервано", "Озвучити ще раз", onVoice)
        }
        if (voice && action != VoiceAction.NO_VOICE) {
            Row(
                Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(12.dp))
                    .toggleable(voiceNext, role = Role.Switch, onValueChange = onVoiceNext)
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("Озвучувати наступні ситуації", style = ZnakyType.subhead, color = c.textPrimary, modifier = Modifier.weight(1f))
                IosSwitch(voiceNext)
            }
        }
    }
}

/** The line of the player, cut into the steps of the breakdown; each part fills as its step is shown. */
@Composable
private fun Steps(cues: List<Situations3D.Cue>, playback: VoicedPlayback, current: Int, onStep: (Int) -> Unit, modifier: Modifier) {
    val c = ZnakyTheme.colors
    val spans = remember(cues, playback) { stepSpans(cues, playback.duration) }
    val track = if (c.isDark) c.surfaceMuted else c.separator
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        spans.forEachIndexed { i, span ->
            val length = span.endInclusive - span.start
            Column(
                Modifier
                    // Short steps get a little more than their share, so that they can be tapped.
                    .weight(maxOf(length, playback.duration / (spans.size * 1.5f), 0.01f))
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onStep(i) }
                    .clearAndSetSemantics {
                        contentDescription = "Крок ${i + 1} із ${spans.size}: ${cues[i].text}"
                        role = Role.Button
                        selected = current == i
                        onClick { onStep(i); true }
                    },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
            ) {
                Box(
                    Modifier.fillMaxWidth().height(6.dp).clip(CircleShape).background(track).drawBehind {
                        // A step opened by tap counts as gone through, though the first one never moves.
                        val done = if (i < current || i == 0 && current == 0 && playback.time.value == 0f) 1f else if (length > 0f) (playback.time.value - span.start) / length else if (playback.time.value > span.start) 1f else 0f
                        drawRect(c.primary, size = Size(size.width * done.coerceIn(0f, 1f), size.height))
                    },
                )
                Text("${i + 1}", style = ZnakyType.caption, color = c.textSecondary)
            }
        }
    }
}

/** Composed again once a second, not on every frame. */
@Composable
private fun Clock(time: State<Float>, duration: Float) {
    val seconds by remember(time) { derivedStateOf { time.value.toInt() } }
    Text("${clock(seconds)} / ${clock(duration.toInt())}", style = ZnakyType.footnote, color = ZnakyTheme.colors.textSecondary, maxLines = 1)
}

private fun clock(seconds: Int): String = "${seconds / 60}:${(seconds % 60).toString().padStart(2, '0')}"

/** Why there is no voice and what can be done; the text and the scene work as before. */
@Composable
private fun VoiceNotice(title: String, action: String, onAction: () -> Unit) {
    val c = ZnakyTheme.colors
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(c.surfaceMuted).padding(start = 12.dp, end = 12.dp, top = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(painterResource(R.drawable.ph_speaker_slash), contentDescription = null, tint = c.textSecondary, modifier = Modifier.padding(top = 1.dp).size(20.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = ZnakyType.bodyStrong, color = c.textPrimary)
            Text("Текст і анімація працюють без звуку", style = ZnakyType.footnote.copy(fontWeight = FontWeight.Normal), color = c.textSecondary)
            Box(Modifier.heightIn(min = 48.dp).clip(RoundedCornerShape(10.dp)).clickable(role = Role.Button, onClick = onAction), contentAlignment = Alignment.CenterStart) {
                Text(action, style = ZnakyType.bodyStrong, color = c.link)
            }
        }
    }
}

/** «Правильний проїзд | Приклад ДТП». */
@Composable
internal fun VersionSwitch(right: Boolean, onSelect: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    val c = ZnakyTheme.colors
    Row(modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp)).background(c.surfaceMuted).padding(3.dp).selectableGroup()) {
        for ((value, label) in listOf(true to "Правильний проїзд", false to "Приклад ДТП")) {
            val on = value == right
            Box(
                Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .then(if (on) Modifier.shadow(1.dp, RoundedCornerShape(12.dp)) else Modifier)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (!on) Color.Transparent else if (c.isDark) c.primaryTint else c.surface)
                    .selectable(selected = on, role = Role.Tab, onClick = { onSelect(value) })
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label, style = ZnakyType.footnote.copy(fontWeight = FontWeight.SemiBold), textAlign = TextAlign.Center,
                    color = if (on) c.textPrimary else c.textSecondary,
                )
            }
        }
    }
}
