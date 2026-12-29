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
import com.znaky.core.designsystem.component.clockTime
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
    /** «Скласти план до іспиту?», after the first finished lesson, once. */
    PLAN,
    /** «Нагадувати про заняття?», after the next one, once. */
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

/** After the first lesson: a date is chosen here or later, nothing is made up. */
@Composable
internal fun PlanSheet(onDate: () -> Unit, onDismiss: () -> Unit) {
    ZSheet(onDismiss) { PlanOffer(onDate, onDismiss) }
}

@Composable
internal fun PlanOffer(onDate: () -> Unit, onDismiss: () -> Unit) {
    SheetBody("Скласти план до іспиту?", onDismiss) {
        Text("Питання буде розподілено за днями. План доступний на вкладці «Іспит»", style = ZnakyType.callout, color = ZnakyTheme.colors.textSecondary)
        ZButton("Обрати дату", onDate, Modifier.fillMaxWidth())
        ZButton("Ще не знаю", onDismiss, Modifier.fillMaxWidth(), kind = ButtonKind.Tinted)
    }
}

/** «Нагадувати про заняття?»: turned on only when the phone really lets them through. */
@Composable
internal fun ReminderSheet(onAccept: () -> Unit, onDismiss: () -> Unit) {
    val access = rememberNotificationAccess()
    var refused by rememberSaveable { mutableStateOf(false) }
    ZSheet(onDismiss) {
        ReminderOffer(
            blocked = refused && !access.allowed,
            onOpenSettings = access::openSettings,
            onAccept = { access.request { ok -> if (ok) onAccept() else refused = true } },
            onDismiss = onDismiss,
        )
    }
}

@Composable
internal fun ReminderOffer(blocked: Boolean, onOpenSettings: () -> Unit, onAccept: () -> Unit, onDismiss: () -> Unit) {
    val c = ZnakyTheme.colors
    SheetBody("Нагадувати про заняття?", onDismiss) {
        Text("Одне сповіщення на день. Час змінюється в налаштуваннях", style = ZnakyType.callout, color = c.textSecondary)
        if (blocked) NotificationsBlocked(onOpenSettings)
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(c.surfaceMuted).semantics(mergeDescendants = true) { }
                .heightIn(min = 52.dp).padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(painterResource(R.drawable.ph_bell), contentDescription = null, tint = c.link, modifier = Modifier.size(22.dp))
            Text("Щодня", style = ZnakyType.bodyStrong, color = c.textPrimary, modifier = Modifier.weight(1f))
            Text(clockTime(DEFAULT_REMINDER_AT), style = ZnakyType.bodyStrong, color = c.textPrimary)
        }
        ZButton("Увімкнути", onAccept, Modifier.fillMaxWidth())
        ZButton("Не зараз", onDismiss, Modifier.fillMaxWidth(), kind = ButtonKind.Tinted)
    }
}
