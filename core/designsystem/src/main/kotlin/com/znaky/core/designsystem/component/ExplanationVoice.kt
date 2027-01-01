package com.znaky.core.designsystem.component

import android.content.Context
import android.view.accessibility.AccessibilityManager
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.znaky.core.designsystem.theme.ZnakyTheme
import com.znaky.core.designsystem.theme.ZnakyType
import com.znaky.core.model.Question

/** «Озвучення пояснень» of the settings: explanations are read aloud when they open. Off unless switched on. */
val LocalExplanationVoice = compositionLocalOf { false }

/** Short forms in the names of clauses, said in full. */
private val SPOKEN = listOf(
    "пп." to "підпункт", "п." to "пункт", "абз." to "абзац", "ст." to "стаття", "ч." to "частина",
    "розд." to "розділ", "табл." to "таблиця", "№" to "номер",
).map { (short, full) -> Regex("""(?<=^|[\s(])${Regex.escape(short)}(?=\s)""") to full }

/** «ПДР п. 9.4» → «ПДР пункт 9.4»: only the name of a clause, never its text. */
internal fun spokenLabel(label: String): String =
    SPOKEN.fold(label) { text, (short, full) -> text.replace(short, full) }.replace(" · ", ", ")

/** What the voice says: the right answer, then what the card shows, with every clause word for word. */
internal fun spokenExplanation(question: Question, quotes: List<RuleQuote>): List<String> = buildList {
    question.answers.firstOrNull { it.id == question.correctAnswerId }?.let { add("Правильна відповідь: ${it.text}") }
    question.explanation?.let { own ->
        question.reasonFor(question.correctAnswerId)?.let(::add)
        add("Правило: ${own.rule}")
    }
    if (quotes.isEmpty()) addAll(noRuleLines(question))
    quotes.forEach { quote ->
        add(spokenLabel(quote.label))
        addAll(clauseParts(quote.text))
    }
}

/**
 * The heading of an explanation. With «Озвучення пояснень» on, the explanation is read once when it opens and a button
 * stops or repeats it; with it off there is neither sound nor button, and no speech engine is started.
 * [active] is false while the card is only fading out: by then it may already hold the next question.
 */
@Composable
internal fun ExplanationHeader(title: String?, question: Question, quotes: List<RuleQuote>, active: Boolean) {
    val c = ZnakyTheme.colors
    val voice = LocalExplanationVoice.current
    if (title == null && !voice) return
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (title != null) {
            Text(title, style = ZnakyType.bodyStrong, color = c.textPrimary, modifier = Modifier.weight(1f).semantics { heading() })
        } else {
            Spacer(Modifier.weight(1f))
        }
        if (voice) VoiceButton(question, quotes, active)
    }
}

@Composable
private fun VoiceButton(question: Question, quotes: List<RuleQuote>, active: Boolean) {
    val c = ZnakyTheme.colors
    val context = LocalContext.current
    val narrator = rememberNarrator(takesFocus = true)
    // Saved, so coming back from the theory does not start the voice again.
    var started by rememberSaveable(question.id) { mutableStateOf(false) }
    fun read() { started = true; narrator.play(spokenExplanation(question, quotes).map { -1 to it }, question.id) }
    LaunchedEffect(question.id, active) {
        if (!active) { narrator.stop(); started = false }
        // A screen reader says the explanation itself: two voices at once are of no use.
        else if (!started && !context.hasScreenReader()) read()
    }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { narrator.stop() }
    val reading = narrator.current == question.id
    val (label, icon) = when {
        narrator.missing -> "Завантажити голос" to Icons.AutoMirrored.Rounded.VolumeUp
        reading -> "Зупинити" to Icons.Rounded.Stop
        started -> "Повторити" to Icons.Rounded.Replay
        else -> "Слухати" to Icons.AutoMirrored.Rounded.VolumeUp
    }
    Column(horizontalAlignment = Alignment.End) {
        Row(
            Modifier
                .clip(RoundedCornerShape(14.dp))
                .clickable(role = Role.Button) {
                    if (narrator.missing) openVoiceDownload(context) else if (reading) narrator.stop() else read()
                }
                .semantics { contentDescription = if (narrator.missing) label else "$label озвучення" }
                .heightIn(min = 48.dp)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(icon, contentDescription = null, tint = c.link, modifier = Modifier.size(20.dp))
            Text(label, style = ZnakyType.subhead.copy(fontWeight = FontWeight.SemiBold), color = c.link)
        }
        if (narrator.missing) {
            Text(
                "Український голос недоступний",
                style = ZnakyType.footnote.copy(fontWeight = FontWeight.Normal), color = c.textSecondary,
                modifier = Modifier.padding(horizontal = 8.dp),
            )
        }
    }
}

private fun Context.hasScreenReader(): Boolean =
    getSystemService(AccessibilityManager::class.java)?.isTouchExplorationEnabled == true
