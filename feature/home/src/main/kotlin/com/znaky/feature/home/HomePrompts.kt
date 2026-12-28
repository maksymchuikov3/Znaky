package com.znaky.feature.home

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
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.znaky.core.designsystem.R
import com.znaky.core.designsystem.component.CloseButton
import com.znaky.core.designsystem.component.DayChips
import com.znaky.core.designsystem.component.NotificationsBlocked
import com.znaky.core.designsystem.component.ZButton
import com.znaky.core.designsystem.component.ZSheet
import com.znaky.core.designsystem.component.ButtonKind
import com.znaky.core.designsystem.component.cellText
import com.znaky.core.designsystem.component.rememberNotificationAccess
import com.znaky.core.designsystem.component.reminderTime
import com.znaky.core.designsystem.theme.ZnakyTheme
import com.znaky.core.designsystem.theme.ZnakyType
import com.znaky.core.domain.repository.DEFAULT_REMINDER_AT
import com.znaky.core.domain.repository.WEEKDAYS_MASK
import java.time.LocalDate
import java.time.YearMonth

internal val MonthsGen = listOf("січня", "лютого", "березня", "квітня", "травня", "червня", "липня", "серпня", "вересня", "жовтня", "листопада", "грудня")
private val MonthsNom = listOf("Січень", "Лютий", "Березень", "Квітень", "Травень", "Червень", "Липень", "Серпень", "Вересень", "Жовтень", "Листопад", "Грудень")
private val WeekdaysShort = listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Нд")
private val WeekdaysFull = listOf("понеділок", "вівторок", "середа", "четвер", "п’ятниця", "субота", "неділя")

/** «21 січня». */
internal fun LocalDate.dayMonth(): String = "$dayOfMonth ${MonthsGen[monthValue - 1]}"

/** How far ahead an exam can be planned. */
internal const val MONTHS_AHEAD = 24L

/** What home asks about, one thing at a time. */
enum class HomePrompt {
    /** The date from the first launch of an earlier version: the learner may never have chosen it. */
    CHECK_DATE,
    /** Installed before the first launch asked about reminders: after the first finished lesson, once. */
    REMINDER,
}

@Composable
private fun SheetBody(title: String, onClose: () -> Unit, content: @Composable () -> Unit) {
    val c = ZnakyTheme.colors
    Column(Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title, style = ZnakyType.title2, color = c.textPrimary, modifier = Modifier.weight(1f).semantics { heading() })
            CloseButton(onClose, "Закрити", c.surfaceMuted, c.textSecondary)
        }
        content()
    }
}

/** A quiet action under the main button. */
@Composable
internal fun TextAction(text: String, onClick: () -> Unit) {
    Box(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable(role = Role.Button, onClick = onClick).heightIn(min = 48.dp).padding(8.dp),
        contentAlignment = Alignment.Center,
    ) { Text(text, style = ZnakyType.bodyStrong, color = ZnakyTheme.colors.link, textAlign = TextAlign.Center) }
}

/** «Дата іспиту»: nothing is saved until the button that names the chosen day. */
@Composable
internal fun ExamDateSheet(today: LocalDate, initial: LocalDate?, onSave: (LocalDate) -> Unit, onDismiss: () -> Unit) {
    ZSheet(onDismiss) { ExamDateChoice(today, initial, onSave, onDismiss) }
}

@Composable
internal fun ExamDateChoice(today: LocalDate, initial: LocalDate?, onSave: (LocalDate) -> Unit, onDismiss: () -> Unit) {
    var picked by rememberSaveable { mutableStateOf(initial?.toEpochDay()) }
    val date = picked?.let(LocalDate::ofEpochDay)
    SheetBody("Дата іспиту", onDismiss) {
        MonthCalendar(today, date) { picked = it.toEpochDay() }
        ZButton(
            if (date == null) "Зберегти" else "Зберегти ${date.dayMonth()}",
            onClick = { date?.let(onSave) },
            enabled = date != null,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun MonthCalendar(today: LocalDate, chosen: LocalDate?, onPick: (LocalDate) -> Unit) {
    val c = ZnakyTheme.colors
    var first by rememberSaveable { mutableLongStateOf((chosen ?: today).withDayOfMonth(1).toEpochDay()) }
    val month = YearMonth.from(LocalDate.ofEpochDay(first))
    val monday = month.atDay(1).let { it.minusDays((it.dayOfWeek.value - 1).toLong()) }
    val weeks = (month.atDay(1).dayOfWeek.value - 1 + month.lengthOfMonth() + 6) / 7
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            MonthArrow(R.drawable.ph_caret_left, "Попередній місяць", month > YearMonth.from(today)) { first = month.minusMonths(1).atDay(1).toEpochDay() }
            Text(
                "${MonthsNom[month.monthValue - 1]} ${month.year}",
                style = ZnakyType.headline, color = c.textPrimary, textAlign = TextAlign.Center, modifier = Modifier.weight(1f),
            )
            MonthArrow(R.drawable.ph_caret_right, "Наступний місяць", month < YearMonth.from(today).plusMonths(MONTHS_AHEAD)) { first = month.plusMonths(1).atDay(1).toEpochDay() }
        }
        Row(Modifier.clearAndSetSemantics { }) {
            WeekdaysShort.forEach {
                Text(it, fontSize = cellText(12), fontWeight = FontWeight.SemiBold, color = c.textSecondary, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
            }
        }
        repeat(weeks) { w ->
            Row(Modifier.fillMaxWidth()) {
                repeat(7) { i ->
                    val day = monday.plusDays((w * 7 + i).toLong())
                    if (YearMonth.from(day) != month) Box(Modifier.weight(1f)) else Day(day, day == chosen, day >= today, Modifier.weight(1f)) { onPick(day) }
                }
            }
        }
    }
}

@Composable
private fun MonthArrow(icon: Int, label: String, enabled: Boolean, onClick: () -> Unit) {
    val c = ZnakyTheme.colors
    Icon(
        painterResource(icon), contentDescription = label, tint = if (enabled) c.link else c.separator,
        modifier = Modifier.size(48.dp).clickable(enabled = enabled, role = Role.Button, onClick = onClick).padding(14.dp),
    )
}

@Composable
private fun Day(date: LocalDate, chosen: Boolean, enabled: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val c = ZnakyTheme.colors
    Box(
        modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (chosen) c.primary else Color.Transparent)
            .selectable(chosen, enabled = enabled, role = Role.RadioButton, onClick = onClick)
            .heightIn(min = 46.dp)
            .semantics { contentDescription = "${date.dayMonth()}, ${WeekdaysFull[date.dayOfWeek.value - 1]}" },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            "${date.dayOfMonth}", fontSize = cellText(16), fontWeight = FontWeight.SemiBold,
            color = when {
                chosen -> c.onPrimary
                enabled -> c.textPrimary
                else -> c.textTertiary.copy(alpha = 0.55f)
            },
        )
    }
}

/** The date kept from an earlier version: leaving the sheet any way keeps it, and it is not asked again. */
@Composable
internal fun CheckDateSheet(date: LocalDate, onConfirm: () -> Unit, onChange: () -> Unit, onRemove: () -> Unit) {
    ZSheet(onConfirm) { CheckDate(date, onConfirm, onChange, onRemove) }
}

@Composable
internal fun CheckDate(date: LocalDate, onConfirm: () -> Unit, onChange: () -> Unit, onRemove: () -> Unit) {
    SheetBody("Дата іспиту", onConfirm) {
        Text("${date.dayMonth()}, ${WeekdaysFull[date.dayOfWeek.value - 1]}", style = ZnakyType.headline, color = ZnakyTheme.colors.textPrimary)
        ZButton("Підтвердити", onConfirm, Modifier.fillMaxWidth())
        ZButton("Змінити", onChange, Modifier.fillMaxWidth(), kind = ButtonKind.Tinted)
        TextAction("Без дати", onRemove)
    }
}

/** «Нагадування»: turned on only when the phone really lets them through. */
@Composable
internal fun ReminderSheet(onAccept: (minuteOfDay: Int, days: Int) -> Unit, onDismiss: () -> Unit) {
    val access = rememberNotificationAccess()
    var refused by rememberSaveable { mutableStateOf(false) }
    ZSheet(onDismiss) {
        ReminderChoice(
            blocked = refused && !access.allowed,
            onOpenSettings = access::openSettings,
            onAccept = { at, days -> access.request { ok -> if (ok) onAccept(at, days) else refused = true } },
            onDismiss = onDismiss,
        )
    }
}

@Composable
internal fun ReminderChoice(blocked: Boolean, onOpenSettings: () -> Unit, onAccept: (minuteOfDay: Int, days: Int) -> Unit, onDismiss: () -> Unit) {
    var at by rememberSaveable { mutableIntStateOf(DEFAULT_REMINDER_AT) }
    var days by rememberSaveable { mutableIntStateOf(WEEKDAYS_MASK) }
    SheetBody("Нагадування", onDismiss) {
        if (blocked) NotificationsBlocked(onOpenSettings)
        ReminderFields(at, days, { at = it }, { days = it })
        ZButton(reminderAction(days, at), { onAccept(at, days) }, Modifier.fillMaxWidth())
        TextAction("Не зараз", onDismiss)
    }
}

/** The button names when the reminder comes. «в» after a vowel: «Нагадувати в будні». */
internal fun reminderAction(days: Int, at: Int): String = "Нагадувати ${reminderTime(days, at).replace(Regex("^у "), "в ")}"

/** The time, then the days: the same in the first launch and in the sheet on home. */
@Composable
internal fun ReminderFields(at: Int, days: Int, onTime: (Int) -> Unit, onDays: (Int) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        FieldLabel("Час")
        TimeWheels(at, onTime)
        FieldLabel("Дні", Modifier.padding(top = 4.dp))
        // At least one day stays on, otherwise the reminder never comes.
        DayChips(days, { d -> (days xor (1 shl d)).let { if (it != 0) onDays(it) } }, Modifier)
    }
}
