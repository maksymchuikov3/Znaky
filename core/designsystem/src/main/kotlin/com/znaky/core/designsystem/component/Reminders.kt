package com.znaky.core.designsystem.component

import android.Manifest
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.znaky.core.designsystem.theme.ZnakyTheme
import com.znaky.core.designsystem.theme.ZnakyType

private val DaysShort = listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Нд")
private val DaysFull = listOf("Понеділок", "Вівторок", "Середа", "Четвер", "П’ятниця", "Субота", "Неділя")

/** «у будні о 19:00»: when the reminder with these [days] (bit 0 = Monday) and [hour] comes. */
fun reminderTime(days: Int, hour: Int): String {
    val at = "о ${"%02d".format(hour)}:00"
    return when (days and 0b1111111) {
        0b1111111 -> "щодня $at"
        0b0011111 -> "у будні $at"
        0b1100000 -> "у вихідні $at"
        else -> DaysShort.filterIndexed { i, _ -> days and (1 shl i) != 0 }.joinToString(", ") + " $at"
    }
}

/** Whether the phone lets the app show notifications, and the way to ask for it. */
@Stable
class NotificationAccess internal constructor(private val context: Context) {
    var allowed by mutableStateOf(check())
        internal set
    internal var ask: () -> Unit = {}
    private var onResult: (Boolean) -> Unit = {}

    internal fun check() = NotificationManagerCompat.from(context).areNotificationsEnabled()

    /** Asks the system when it has to be asked; [onResult] tells whether notifications will really come. */
    fun request(onResult: (Boolean) -> Unit) {
        allowed = check()
        if (allowed || Build.VERSION.SDK_INT < 33) {
            onResult(allowed)
        } else {
            this.onResult = onResult
            ask()
        }
    }

    internal fun answered() {
        allowed = check()
        onResult(allowed)
        onResult = {}
    }

    fun openSettings() {
        context.startActivity(
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName),
        )
    }
}

/** Checked again every time the screen comes back, for example from the phone's settings. */
@Composable
fun rememberNotificationAccess(): NotificationAccess {
    val context = LocalContext.current
    val access = remember(context) { NotificationAccess(context) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { access.answered() }
    access.ask = { if (Build.VERSION.SDK_INT >= 33) launcher.launch(Manifest.permission.POST_NOTIFICATIONS) }
    LifecycleResumeEffect(access) {
        access.allowed = access.check()
        onPauseOrDispose { }
    }
    return access
}

/** Reminders cannot come: the phone blocks them. «Відкрити» leads to the phone's settings. */
@Composable
fun NotificationsBlocked(onOpen: () -> Unit, modifier: Modifier = Modifier) {
    val c = ZnakyTheme.colors
    Row(
        modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(c.sandTint).padding(start = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(vertical = 12.dp)) {
            Text("Сповіщення заблоковано", style = ZnakyType.bodyStrong, color = c.textPrimary)
            Text("Дозвіл надається в налаштуваннях телефона", style = ZnakyType.footnote, color = c.textSecondary)
        }
        Box(
            Modifier.clip(RoundedCornerShape(14.dp)).clickable(role = Role.Button, onClick = onOpen).heightIn(min = 48.dp).padding(horizontal = 14.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text("Відкрити", style = ZnakyType.bodyStrong, color = c.link)
        }
    }
}

@Composable
fun HourStepper(hour: Int, onChange: (Int) -> Unit) {
    val c = ZnakyTheme.colors
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("Час", style = ZnakyType.bodyStrong, color = c.textPrimary, modifier = Modifier.weight(1f))
        Row(Modifier.clip(RoundedCornerShape(12.dp)).background(c.surfaceMuted), verticalAlignment = Alignment.CenterVertically) {
            StepButton("−", "Раніше", enabled = hour > 6) { onChange(hour - 1) }
            Text("${"%02d".format(hour)}:00", style = ZnakyType.bodyStrong, color = c.textPrimary, modifier = Modifier.widthIn(min = 64.dp), textAlign = TextAlign.Center)
            StepButton("+", "Пізніше", enabled = hour < 22) { onChange(hour + 1) }
        }
    }
}

@Composable
private fun StepButton(text: String, label: String, enabled: Boolean, onClick: () -> Unit) {
    val c = ZnakyTheme.colors
    Box(
        Modifier.size(48.dp).clickable(enabled = enabled, role = Role.Button, onClick = onClick).semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Text(text, fontSize = 20.sp, fontWeight = FontWeight.Medium, color = if (enabled) c.link else c.textTertiary)
    }
}

/** The days of the week as switches; bit 0 of [mask] = Monday. */
@Composable
fun DayChips(mask: Int, onToggle: (Int) -> Unit) {
    val c = ZnakyTheme.colors
    Row(Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        DaysShort.forEachIndexed { i, d ->
            val on = (mask and (1 shl i)) != 0
            Box(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (on) c.primaryTint else c.surfaceMuted)
                    .toggleable(on, role = Role.Checkbox) { onToggle(i) }
                    .heightIn(min = 48.dp)
                    .semantics { contentDescription = DaysFull[i] },
                contentAlignment = Alignment.Center,
            ) {
                Text(d, style = ZnakyType.footnote, fontSize = cellText(13), color = if (on) c.link else c.textTertiary, maxLines = 1)
            }
        }
    }
}
