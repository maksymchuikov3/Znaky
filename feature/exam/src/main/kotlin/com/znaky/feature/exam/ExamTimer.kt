package com.znaky.feature.exam

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.znaky.core.designsystem.R
import com.znaky.core.designsystem.theme.ZnakyTheme
import com.znaky.core.designsystem.theme.ZnakyType
import com.znaky.core.domain.exam.ExamSession
import com.znaky.core.model.pluralForm

/** Amber from here on: red is kept for mistakes and for the last minute. */
private const val LOW_SECONDS = 5 * 60
private const val LAST_SECONDS = 60

/** «15:00» in the middle, the largest thing in the header, with the mistakes below it; the ticket's numbers on the right. */
@Composable
internal fun ExamHeader(session: ExamSession, remainingSeconds: Int, numbersOpen: Boolean, onClose: () -> Unit, onToggleNumbers: () -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth().padding(start = 4.dp, end = 12.dp, top = 4.dp)) {
        // On a narrow screen or with large text the time takes a line of its own.
        if (maxWidth / LocalDensity.current.fontScale < 344.dp) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    CloseExam(onClose)
                    Box(Modifier.weight(1f))
                    NumbersChip(session, numbersOpen, onToggleNumbers)
                }
                TimeLeft(session, remainingSeconds)
            }
        } else {
            CloseExam(onClose, Modifier.align(Alignment.CenterStart))
            TimeLeft(session, remainingSeconds, Modifier.align(Alignment.Center))
            NumbersChip(session, numbersOpen, onToggleNumbers, Modifier.align(Alignment.CenterEnd))
        }
    }
}

@Composable
private fun CloseExam(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val c = ZnakyTheme.colors
    // The circle is 28 dp like every close button here, the touch area 48 dp.
    Box(
        modifier.size(48.dp).clip(CircleShape).clickable(role = Role.Button, onClick = onClick).semantics { contentDescription = "Закрити" },
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.size(28.dp).background(c.surfaceMuted, CircleShape), contentAlignment = Alignment.Center) {
            Icon(painterResource(R.drawable.ph_x), contentDescription = null, tint = c.textSecondary, modifier = Modifier.size(14.dp))
        }
    }
}

@Composable
private fun NumbersChip(session: ExamSession, open: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val c = ZnakyTheme.colors
    val place = "${session.currentIndex + 1} / ${session.questions.size}"
    Text(
        "$place " + if (open) "▴" else "▾",
        style = ZnakyType.bodyStrong,
        color = c.onPrimaryTint,
        maxLines = 1,
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(c.primaryTint)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = "Питання ${session.currentIndex + 1} з ${session.questions.size}. Список питань" }
            .padding(horizontal = 10.dp, vertical = 13.dp),
    )
}

@Composable
private fun TimeLeft(session: ExamSession, seconds: Int, modifier: Modifier = Modifier) {
    val c = ZnakyTheme.colors
    val low = seconds <= LOW_SECONDS
    val last = seconds <= LAST_SECONDS
    val mistakes = "${session.mistakes} ${mistakesWord(session.mistakes)}"
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            "%d:%02d".format(seconds / 60, seconds % 60),
            // Digits of one width: nothing moves while the time runs.
            style = ZnakyType.title.copy(fontSize = 26.sp, lineHeight = 32.sp, fontFeatureSettings = "tnum"),
            color = if (!last) { if (low) c.sand else c.textPrimary } else if (c.isDark) c.background else Color.White,
            maxLines = 1,
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(if (last) c.error else if (low) c.sandTint else Color.Transparent)
                .padding(horizontal = 12.dp)
                .clearAndSetSemantics { contentDescription = timeLeftText(seconds) },
        )
        Text(
            if (last) "Остання хвилина · $mistakes" else mistakes,
            style = ZnakyType.caption.copy(letterSpacing = 0.sp),
            color = if (last || session.mistakes > 0) c.error else c.textSecondary,
            textAlign = TextAlign.Center,
            // Read aloud by itself only when it changes: at 5:00, at 1:00 and after a mistake, never every second.
            modifier = Modifier.padding(top = 2.dp).clearAndSetSemantics {
                liveRegion = LiveRegionMode.Polite
                contentDescription = (if (last) "Залишилася остання хвилина. " else if (low) "Залишилося не більше 5 хвилин. " else "") +
                    "$mistakes, допускається ${session.rules.maxMistakes}"
            },
        )
    }
}

/** For TalkBack: whole minutes at first, with seconds in the last five minutes, only seconds in the last one. */
internal fun timeLeftText(seconds: Int): String {
    val minutes = seconds / 60
    val rest = seconds % 60
    val inMinutes = "$minutes ${pluralForm(minutes, "хвилина", "хвилини", "хвилин")}"
    val inSeconds = "$rest ${pluralForm(rest, "секунда", "секунди", "секунд")}"
    val first = if (minutes > 0) minutes else rest
    return pluralForm(first, "Залишилася ", "Залишилося ", "Залишилося ") + when {
        minutes == 0 -> inSeconds
        rest == 0 || seconds > LOW_SECONDS -> inMinutes
        else -> "$inMinutes $inSeconds"
    }
}
