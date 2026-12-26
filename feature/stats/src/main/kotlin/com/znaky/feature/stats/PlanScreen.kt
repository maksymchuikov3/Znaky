package com.znaky.feature.stats

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.znaky.core.designsystem.R as DsR
import com.znaky.core.designsystem.component.CloseButton
import com.znaky.core.designsystem.component.HomeBackdrop
import com.znaky.core.designsystem.component.LoadingBox
import com.znaky.core.designsystem.component.TopBar
import com.znaky.core.designsystem.component.ZSheet
import com.znaky.core.designsystem.theme.ZnakyTheme
import com.znaky.core.designsystem.theme.ZnakyType
import com.znaky.core.domain.plan.ExamPlanner
import com.znaky.core.domain.plan.PlanDayKind
import com.znaky.core.domain.plan.ScheduleOption
import java.time.LocalDate
import java.time.YearMonth

/** «План підготовки»: one lesson for today, and the calendar of the whole plan behind «Весь план» (Maks, 2026-12-26). */
@Composable
internal fun PlanScreen(
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    onLesson: () -> Unit,
    onMistakes: () -> Unit,
    onMock: () -> Unit,
    viewModel: StatsViewModel = hiltViewModel(),
) {
    val plan by viewModel.plan.collectAsStateWithLifecycle()
    val settings by viewModel.profileSettings.collectAsStateWithLifecycle()
    val category = settings?.category ?: return LoadingBox()
    // The boat course has no exam plan.
    if (category.isWater) {
        LaunchedEffect(Unit) { onBack() }
        return
    }
    val p = plan ?: return LoadingBox()
    val c = ZnakyTheme.colors
    var calendar by rememberSaveable { mutableStateOf(false) }
    var updating by rememberSaveable { mutableStateOf(false) }
    val goBack: () -> Unit = { if (calendar) calendar = false else onBack() }
    BackHandler(enabled = calendar, onBack = goBack)
    Box(Modifier.fillMaxSize()) {
        HomeBackdrop.Draw(Modifier.matchParentSize())
        // The month and the day scroll on their own.
        key(calendar) {
            Column(
                Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().verticalScroll(rememberScrollState()).padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                TopBar(onBack = goBack) {
                    Column(Modifier.weight(1f)) {
                        Text(if (calendar) "Весь план" else "План підготовки", style = ZnakyType.title2,
                            color = c.textPrimary, modifier = Modifier.semantics { heading() })
                        Text("${category.vehicle.label} · ${category.vehicle.categories}", style = ZnakyType.footnote, color = c.textSecondary)
                    }
                }
                if (calendar) PlanCalendar(p)
                else PlanToday(p, onLesson, onMistakes, onMock, onOpenSettings, onCalendar = { calendar = true }, onUpdate = { updating = true })
            }
        }
    }
    if (updating && p.options.isNotEmpty()) ZSheet(onDismiss = { updating = false }) {
        ScheduleChoice(p, onApply = { viewModel.updateSchedule(it); updating = false }, onDismiss = { updating = false })
    }
}

/** Today's lesson, the week, the next lesson and the way to the rest of the plan. */
@Composable
internal fun PlanToday(
    p: PlanUiState,
    onLesson: () -> Unit,
    onMistakes: () -> Unit,
    onMock: () -> Unit,
    onOpenSettings: () -> Unit,
    onCalendar: () -> Unit,
    onUpdate: () -> Unit,
) {
    val c = ZnakyTheme.colors
    val exam = p.exam
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        TodayCard(p, onLesson, onMistakes, onMock)
        if (p.missed != null) Group {
            LinkRow(DsR.drawable.ph_calendar_blank, c.sand, c.sandTint, "Пропущено ${p.missed.dayMonth()}", "Оновити графік", stacked = true, onClick = onUpdate)
        }
        if (exam != null) WeekCard(p, exam)
        if (p.nextLabel != null && p.nextTitle != null) Group {
            Column(Modifier.fillMaxWidth().semantics(mergeDescendants = true) { }.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(p.nextLabel, style = ZnakyType.footnote, color = c.textSecondary)
                Text(p.nextTitle, style = ZnakyType.bodyStrong, color = c.textPrimary)
            }
        }
        Group {
            if (exam == null) {
                LinkRow(DsR.drawable.ph_calendar_blank, c.link, c.primaryTint, "Дата іспиту", "Обрати", onClick = onOpenSettings)
                Divider()
            }
            if (exam != null || p.day.activeDays.isNotEmpty()) {
                LinkRow(DsR.drawable.ph_calendar_check, c.link, c.primaryTint, "Весь план", "", onClick = onCalendar)
                Divider()
            }
            LinkRow(DsR.drawable.ph_gear_six, c.link, c.primaryTint, "Час і дні навчання", "${p.day.plan.minutesPerDay} хв", onClick = onOpenSettings)
        }
    }
}

@Composable
private fun TodayCard(p: PlanUiState, onLesson: () -> Unit, onMistakes: () -> Unit, onMock: () -> Unit) {
    val c = ZnakyTheme.colors
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp).clip(RoundedCornerShape(22.dp)).background(c.surface).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(p.eyebrow, style = ZnakyType.footnote, color = c.link)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            if (p.action == PlanAction.DONE) Box(Modifier.size(52.dp).clip(CircleShape).background(c.successTint), contentAlignment = Alignment.Center) {
                Icon(painterResource(DsR.drawable.ph_check), contentDescription = null, tint = c.success, modifier = Modifier.size(26.dp))
            }
            Text(p.title, style = ZnakyType.title, color = c.textPrimary, modifier = Modifier.weight(1f).semantics { heading() })
        }
        if (p.detail != null) Text(p.detail, style = ZnakyType.callout, color = c.textSecondary)
        val button = Modifier.padding(top = 4.dp)
        when (p.action) {
            PlanAction.LESSON -> StudyAction(if (p.started) "Продовжити навчання" else "Почати заняття", onLesson, button)
            PlanAction.MOCK -> StudyAction("Почати пробний іспит", onMock, button)
            PlanAction.EXAM -> if (p.mistakes > 0) QuietAction("Повторити помилки", onMistakes, button) else QuietAction("Додаткова практика", onLesson, button)
            PlanAction.DONE, PlanAction.REST -> QuietAction("Додаткова практика", onLesson, button)
        }
    }
}

/** The main button of a screen: one per screen. */
@Composable
internal fun StudyAction(label: String, action: () -> Unit, modifier: Modifier = Modifier) {
    val c = ZnakyTheme.colors
    val ink = if (c.isDark) Color(0xFF101329) else c.onPrimary
    Row(modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp))
        .background(if (c.isDark) Color(0xFFA9ACFF) else c.primary)
        .clickable(role = Role.Button, onClick = action).heightIn(min = 48.dp).padding(10.dp),
        horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = ZnakyType.bodyStrong, color = ink, textAlign = TextAlign.Center, modifier = Modifier.weight(1f, fill = false))
        Icon(painterResource(DsR.drawable.ph_caret_right), null, tint = ink, modifier = Modifier.padding(start = 6.dp).size(18.dp))
    }
}

/** Practice that nobody has to do. */
@Composable
private fun QuietAction(label: String, action: () -> Unit, modifier: Modifier = Modifier) {
    val c = ZnakyTheme.colors
    Box(modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp)).background(c.primaryTint)
        .clickable(role = Role.Button, onClick = action).heightIn(min = 48.dp).padding(10.dp), contentAlignment = Alignment.Center) {
        Text(label, style = ZnakyType.bodyStrong, color = c.link, textAlign = TextAlign.Center)
    }
}

/** Seven days have to fit a 320 dp screen with any phone font: their text grows by a quarter at most. */
@Composable
private fun cellText(size: Int): TextUnit {
    val density = LocalDensity.current
    return with(density) { (size * density.fontScale.coerceAtMost(1.25f)).dp.toSp() }
}

private fun spoken(kind: PlanDayKind) = when (kind) {
    PlanDayKind.EXAM -> "іспит у ТСЦ"
    PlanDayKind.DONE -> "заняття завершено"
    PlanDayKind.MISSED -> "заняття пропущено"
    PlanDayKind.REST -> "вихідний"
    PlanDayKind.STUDY -> "заняття"
    PlanDayKind.MOCK -> "пробний іспит"
}

@Composable
private fun WeekCard(p: PlanUiState, exam: LocalDate) {
    val c = ZnakyTheme.colors
    val days = ExamPlanner.daysLeft(p.day.today, exam.toEpochDay())
    val large = LocalDensity.current.fontScale >= 1.3f
    Group {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(if (days == 0) "День іспиту" else "До іспиту $days ${daysWord(days)}", style = ZnakyType.headline, color = c.textPrimary)
                    if (large) Text(exam.dayMonth(), style = ZnakyType.footnote, color = c.textSecondary)
                }
                if (!large) Text(exam.dayMonth(), style = ZnakyType.footnote, color = c.textSecondary)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                val monday = LocalDate.ofEpochDay(ExamPlanner.weekStart(p.day.today))
                repeat(7) { i -> WeekCell(p, monday.plusDays(i.toLong()), Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun WeekCell(p: PlanUiState, date: LocalDate, modifier: Modifier) {
    val c = ZnakyTheme.colors
    val finished = date == p.today && p.action == PlanAction.DONE
    val today = date == p.today && !finished
    val kind = if (finished) PlanDayKind.DONE else p.kind(date)
    val (bg, fg) = when {
        today -> (if (c.isDark) Color(0xFFA9ACFF) else c.primary) to (if (c.isDark) Color(0xFF101329) else c.onPrimary)
        kind == PlanDayKind.EXAM -> c.redTint to c.red
        kind == PlanDayKind.DONE -> c.successTint to c.success
        kind == PlanDayKind.MISSED -> c.sandTint to c.sand
        kind == PlanDayKind.REST -> Color.Transparent to c.textSecondary
        else -> c.primaryTint to c.link
    }
    val mark = when {
        today -> null
        kind == PlanDayKind.DONE -> DsR.drawable.ph_check
        kind == PlanDayKind.MISSED -> DsR.drawable.ph_x
        else -> null
    }
    Column(
        modifier.heightIn(min = 50.dp).clip(RoundedCornerShape(12.dp)).background(bg).padding(vertical = 6.dp)
            .clearAndSetSemantics { contentDescription = (if (date == p.today) "Сьогодні, " else "") + "${date.dayMonth()}, ${spoken(kind)}" },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
    ) {
        Text(WeekdaysShort[date.dayOfWeek.value - 1], fontSize = cellText(12), lineHeight = cellText(16), fontWeight = FontWeight.SemiBold, color = fg, maxLines = 1)
        if (mark != null) Icon(painterResource(mark), contentDescription = null, tint = fg, modifier = Modifier.size(16.dp).padding(1.dp))
        else Text("${date.dayOfMonth}", fontSize = cellText(15), lineHeight = cellText(18), fontWeight = FontWeight.Bold, color = fg, maxLines = 1)
    }
}

// ---------------------------------------------------------------- Весь план

/** The month with every day of the plan; the chosen day is explained below. */
@Composable
internal fun PlanCalendar(p: PlanUiState) {
    val c = ZnakyTheme.colors
    var selected by rememberSaveable(p.day.today, p.day.exam) { mutableStateOf(p.day.today) }
    val date = LocalDate.ofEpochDay(selected)
    val start = LocalDate.ofEpochDay(minOf(p.day.activeDays.minOrNull() ?: p.day.today, p.day.today))
    val end = p.exam ?: p.today.plusDays(29)
    val month = YearMonth.from(date)
    val first = month.atDay(1)
    val monday = first.minusDays((first.dayOfWeek.value - 1).toLong())
    val weeks = (month.lengthOfMonth() + first.dayOfWeek.value - 2) / 7 + 1
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Group {
            Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    val prev = month > YearMonth.from(start)
                    val next = month < YearMonth.from(end)
                    Icon(painterResource(DsR.drawable.ph_caret_left), "Попередній місяць", tint = if (prev) c.link else c.separator,
                        modifier = Modifier.size(48.dp).clickable(enabled = prev, role = Role.Button) { selected = maxOf(month.minusMonths(1).atEndOfMonth(), start).toEpochDay() }.padding(14.dp))
                    Text("${MonthsNom[month.monthValue - 1]} ${month.year}", style = ZnakyType.headline, color = c.textPrimary,
                        modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                    Icon(painterResource(DsR.drawable.ph_caret_right), "Наступний місяць", tint = if (next) c.link else c.separator,
                        modifier = Modifier.size(48.dp).clickable(enabled = next, role = Role.Button) { selected = month.plusMonths(1).atDay(1).toEpochDay() }.padding(14.dp))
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
                            when {
                                YearMonth.from(day) != month -> Box(Modifier.weight(1f))
                                day < start || day > end -> Box(Modifier.weight(1f).heightIn(min = 48.dp), contentAlignment = Alignment.Center) {
                                    Text("${day.dayOfMonth}", fontSize = cellText(13), color = c.textTertiary)
                                }
                                else -> DayCell(day, p.kind(day), day == p.today, day == date, Modifier.weight(1f)) { selected = day.toEpochDay() }
                            }
                        }
                    }
                }
                Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                    Legend(c.primary, "Заняття")
                    Legend(c.success, "Пробний іспит")
                }
            }
        }
        Group {
            val kind = p.kind(date)
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(if (date == p.today) "Сьогодні, ${date.dayMonth()}" else date.dayMonth(), style = ZnakyType.footnote, color = c.textSecondary)
                Text(spoken(kind).replaceFirstChar { it.uppercase() }, style = ZnakyType.headline, color = c.textPrimary)
                if (kind == PlanDayKind.STUDY) Text("${p.day.plan.minutesPerDay} хв", style = ZnakyType.callout, color = c.textSecondary)
            }
        }
    }
}

@Composable
private fun Legend(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(Modifier.size(7.dp).clip(CircleShape).background(color))
        Text(label, fontSize = cellText(12), fontWeight = FontWeight.SemiBold, color = ZnakyTheme.colors.textSecondary)
    }
}

@Composable
private fun DayCell(date: LocalDate, kind: PlanDayKind, today: Boolean, chosen: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val c = ZnakyTheme.colors
    val shape = RoundedCornerShape(12.dp)
    val (bg, fg) = when (kind) {
        PlanDayKind.EXAM -> c.redTint to c.red
        PlanDayKind.DONE -> c.successTint to c.success
        PlanDayKind.MISSED -> c.sandTint to c.sand
        PlanDayKind.REST -> Color.Transparent to c.textSecondary
        else -> Color.Transparent to c.textPrimary
    }
    val ink = if (chosen) c.onPrimary else fg
    Column(
        modifier
            .heightIn(min = 48.dp)
            .clip(shape)
            .background(if (chosen) c.primary else bg)
            .border(if (today) 2.dp else 0.dp, if (today) c.primary else Color.Transparent, shape)
            .selectable(chosen, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = "${date.dayMonth()}, ${spoken(kind)}" },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text("${date.dayOfMonth}", fontSize = cellText(15), lineHeight = cellText(18), fontWeight = FontWeight.Bold, color = ink, modifier = Modifier.clearAndSetSemantics { })
        when (kind) {
            PlanDayKind.EXAM -> Text("ТСЦ", fontSize = cellText(9), lineHeight = cellText(11), fontWeight = FontWeight.Bold, color = ink, modifier = Modifier.clearAndSetSemantics { })
            PlanDayKind.DONE -> Icon(painterResource(DsR.drawable.ph_check), contentDescription = null, tint = ink, modifier = Modifier.size(11.dp))
            PlanDayKind.MISSED -> Icon(painterResource(DsR.drawable.ph_x), contentDescription = null, tint = ink, modifier = Modifier.size(11.dp).padding(1.dp))
            PlanDayKind.STUDY, PlanDayKind.MOCK -> Box(Modifier.padding(top = 3.dp, bottom = 3.dp).size(5.dp).clip(CircleShape)
                .background(if (chosen) c.onPrimary else if (kind == PlanDayKind.MOCK) c.success else c.primary))
            PlanDayKind.REST -> Box(Modifier.size(11.dp))
        }
    }
}

// ---------------------------------------------------------------- Оновити графік

/** Ways to catch up after a missed day. Nothing changes before «Застосувати». */
@Composable
internal fun ScheduleChoice(p: PlanUiState, onApply: (ScheduleOption) -> Unit, onDismiss: () -> Unit) {
    val c = ZnakyTheme.colors
    var chosen by rememberSaveable { mutableIntStateOf(0) }
    val mark = if (c.isDark) c.link else c.primary
    Column(Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, bottom = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Оновити графік", style = ZnakyType.title2, color = c.textPrimary, modifier = Modifier.weight(1f).semantics { heading() })
            CloseButton(onDismiss, "Закрити без змін", c.surfaceMuted, c.textSecondary)
        }
        Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            p.options.forEachIndexed { i, option ->
                val (title, result) = optionText(option, p.day.plan, p.day.state.remaining)
                val on = i == chosen
                val shape = RoundedCornerShape(16.dp)
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 62.dp).clip(shape).background(if (on) c.primaryTint else Color.Transparent)
                        .border(1.5.dp, if (on) mark else c.separator, shape)
                        .selectable(on, role = Role.RadioButton) { chosen = i }.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(Modifier.size(22.dp).border(if (on) 7.dp else 2.dp, if (on) mark else c.textTertiary, CircleShape))
                    Column(Modifier.weight(1f)) {
                        Text(title, style = ZnakyType.bodyStrong, color = c.textPrimary)
                        Text(result, style = ZnakyType.footnote, color = c.textSecondary)
                    }
                }
            }
        }
        StudyAction("Застосувати", { p.options.getOrNull(chosen)?.let(onApply) })
    }
}
