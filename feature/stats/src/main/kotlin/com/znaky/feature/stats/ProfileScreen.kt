package com.znaky.feature.stats

import androidx.compose.animation.AnimatedVisibility
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.remember
import androidx.compose.ui.layout.ContentScale
import com.znaky.core.designsystem.component.ZButton
import com.znaky.core.designsystem.component.LinearBar
import com.znaky.core.domain.plan.ExamPlanner
import com.znaky.core.model.LicenseCategory
import java.time.YearMonth
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import com.znaky.core.designsystem.component.HomeBackdrop
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.znaky.core.designsystem.R as DsR
import com.znaky.core.designsystem.component.LoadingBox
import com.znaky.core.designsystem.component.TopBar
import com.znaky.core.designsystem.theme.ZnakyTheme
import com.znaky.core.designsystem.theme.ZnakyType
import com.znaky.core.domain.plan.PlanDayKind
import java.time.LocalDate

internal val MonthsGen = listOf("січня", "лютого", "березня", "квітня", "травня", "червня", "липня", "серпня", "вересня", "жовтня", "листопада", "грудня")
internal val MonthsNom = listOf("Січень", "Лютий", "Березень", "Квітень", "Травень", "Червень", "Липень", "Серпень", "Вересень", "Жовтень", "Листопад", "Грудень")
private val WeekdaysShort = listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Нд")

internal val PlanGradient = Brush.linearGradient(listOf(Color(0xFFF2877A), Color(0xFFE79AAE), Color(0xFFB593DA)))

/** The same plan gradient, muted for the dark theme so it does not glare at night. */
internal val PlanGradientDark = Brush.linearGradient(listOf(Color(0xFF6E4446), Color(0xFF664A5E), Color(0xFF544C6E)))

internal fun daysWord(n: Int): String = when {
    n % 100 in 11..14 -> "днів"
    n % 10 == 1 -> "день"
    n % 10 in 2..4 -> "дні"
    else -> "днів"
}

/** Today's tasks and a pageable calendar share the same plan state. */
@Composable
internal fun PlanScreen(
    onBack: () -> Unit,
    onTrainTopic: (String) -> Unit,
    onOpenPlan: () -> Unit,
    onOpenSaved: () -> Unit,
    onOpenRepetition: () -> Unit,
    onMock: () -> Unit,
    onQuickReview: () -> Unit,
    viewModel: StatsViewModel = hiltViewModel(),
) {
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val stats by viewModel.state.collectAsStateWithLifecycle()
    val p = profile ?: return LoadingBox()
    val readiness = stats?.readiness?.score ?: 0
    val c = ZnakyTheme.colors
    val settings by viewModel.profileSettings.collectAsStateWithLifecycle()
    val today = LocalDate.ofEpochDay(p.weeks.flatten().first { it.isToday }.epochDay)
    var calendar by rememberSaveable { mutableStateOf(false) }
    var selected by rememberSaveable(today.toEpochDay(), p.examDate) { mutableStateOf(today.toEpochDay()) }
    val date = LocalDate.ofEpochDay(selected)
    val end = p.examDate ?: today.plusDays(29)
    val homeList = rememberLazyListState()
    val calendarList = rememberLazyListState()
    val goBack: () -> Unit = { if (calendar) { calendar = false; selected = today.toEpochDay() } else onBack() }
    BackHandler(enabled = calendar, onBack = goBack)
    val next = p.notStarted.firstOrNull() ?: p.weak.minByOrNull { it.completion } ?: p.learning.firstOrNull()
    val practice: () -> Unit = { if (next != null) onTrainTopic(next.id) else onMock() }
    Box(Modifier.fillMaxSize()) {
    HomeBackdrop.Draw(Modifier.matchParentSize())
    // Keep a separate list composition for the month and the daily view. In particular
    // do not attach a new scroll state to a list that is handling back navigation.
    androidx.compose.runtime.key(calendar) {
        LazyColumn(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding(),
            state = if (calendar) calendarList else homeList,
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "bar") {
                TopBar(onBack = goBack) {
                    Text(if (calendar) "Весь план" else "План до іспиту", style = ZnakyType.title2,
                        color = c.textPrimary, modifier = Modifier.weight(1f).semantics { heading() })
                    Icon(painterResource(DsR.drawable.ph_gear_six), "Налаштування плану", tint = c.link,
                        modifier = Modifier.size(48.dp).clip(CircleShape).clickable(role = Role.Button, onClick = onOpenPlan).padding(12.dp))
                }
            }
            item(key = "countdown") { Countdown(p, settings?.category, calendar, onOpenPlan) }
            item(key = if (calendar) "month" else "week") {
                PlanDates(p, today, end, date, calendar) { selected = it.toEpochDay() }
            }
            item(key = "daily") {
                if (date == today) {
                    Header("План на сьогодні", trailing = if (p.todayKind in listOf(PlanDayKind.REST, PlanDayKind.EXAM)) null else "${p.plan.minutesPerDay} хв за планом")
                    TodayTasks(p, next != null, practice, onOpenRepetition, onMock, onQuickReview)
                    if (p.todayKind == PlanDayKind.NEW && p.newTarget * 1.2f > p.plan.minutesPerDay) {
                        Text("На нові питання потрібно більше часу. Переглянути план →", color = c.sand, style = ZnakyType.subhead,
                            modifier = Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onOpenPlan).padding(16.dp))
                    }
                } else {
                    val kind = planKind(p, today, date)
                    Column(Modifier.padding(horizontal = 16.dp).fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(c.surface).padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("${date.dayOfMonth} ${MonthsGen[date.monthValue - 1]}", style = ZnakyType.headline, color = c.textPrimary)
                        Text(dayTitle(kind), style = ZnakyType.bodyStrong, color = c.link)
                        if (kind == PlanDayKind.MISSED) Text("Невиконані питання враховано в наступних навчальних днях.", style = ZnakyType.subhead, color = c.textSecondary)
                        ZButton("До сьогодні", onClick = { selected = today.toEpochDay() }, modifier = Modifier.fillMaxWidth())
                    }
                }
            }
            item(key = "actions") {
                Column(Modifier.padding(horizontal = 16.dp).clip(RoundedCornerShape(18.dp)).background(c.surface)) {
                    PlanLink(if (calendar) "План на сьогодні" else "Весь план", DsR.drawable.ph_calendar_blank) {
                        if (calendar) goBack() else calendar = true
                    }
                    HorizontalDivider(color = c.separator)
                    PlanLink("Змінити навантаження", DsR.drawable.ph_gear_six, onOpenPlan)
                }
            }
            item(key = "statsTitle") { Header("Статистика") }
            item(key = "stats") { StatCards(p, readiness) }
            item(key = "sectionsTitle") { Header("Розділи ПДР") }
            item(key = "sections") { SectionsCard(p, onTrainTopic) }
            item(key = "savedTitle") { Header("Збережене і помилки") }
            item(key = "saved") {
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SavedTile(p.bookmarks, "збережених", DsR.drawable.ph_bookmark_simple, c.purple, c.purpleTint, Modifier.weight(1f), onOpenSaved)
                    SavedTile(p.dueToday, "на повтор", DsR.drawable.ph_arrows_clockwise, c.sand, c.sandTint, Modifier.weight(1f), onOpenRepetition)
                }
            }
        }
    }
    }
}

@Composable
private fun Header(text: String, trailing: String? = null) {
    val c = ZnakyTheme.colors
    Row(Modifier.fillMaxWidth().padding(start = 22.dp, end = 22.dp, top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(text.uppercase(), style = ZnakyType.footnote, color = c.textTertiary, modifier = Modifier.weight(1f).semantics { heading() })
        if (trailing != null) Text(trailing, style = ZnakyType.footnote, color = c.link)
    }
}

@Composable
private fun PlanLink(title: String, icon: Int, action: () -> Unit) {
    val c = ZnakyTheme.colors
    Row(Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = action).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Icon(painterResource(icon), null, tint = c.link, modifier = Modifier.size(22.dp))
        Text(title, style = ZnakyType.bodyStrong, color = c.textPrimary, modifier = Modifier.weight(1f))
        Icon(painterResource(DsR.drawable.ph_caret_right), null, tint = c.textTertiary, modifier = Modifier.size(16.dp))
    }
}

@Composable
private fun Countdown(p: ProfileState, category: LicenseCategory?, compact: Boolean, onClick: () -> Unit) {
    val c = ZnakyTheme.colors
    val image = when {
        category == LicenseCategory.BOAT -> if (c.isDark) DsR.drawable.scene_boat else DsR.drawable.scene_boat_day
        category?.isMoto == true -> if (c.isDark) DsR.drawable.scene_moto else DsR.drawable.scene_moto_day
        else -> if (c.isDark) DsR.drawable.scene_car else DsR.drawable.scene_car_day
    }
    val remaining = p.daysLeft
    val date = p.examDate
    Box(Modifier.padding(horizontal = 16.dp).fillMaxWidth().clip(RoundedCornerShape(22.dp))
        .background(c.primaryTint).clickable(role = Role.Button, onClick = onClick)) {
        if (!compact) {
            Image(painterResource(image), null, contentScale = ContentScale.Crop, modifier = Modifier.matchParentSize())
            Box(Modifier.matchParentSize().background(Brush.verticalGradient(listOf(c.primaryTint, c.primaryTint.copy(alpha = 0.88f), Color.Transparent, Color.Transparent))))
        }
        Column(Modifier.padding(start = 18.dp, end = 18.dp, top = 14.dp, bottom = if (compact) 14.dp else 98.dp)) {
            Text(when (remaining) {
                null -> "Обрати дату іспиту"
                0 -> "Іспит сьогодні"
                else -> "До іспиту $remaining ${daysWord(remaining)}"
            }, style = ZnakyType.title2, color = c.textPrimary)
            Text(if (date != null) "${date.dayOfMonth} ${MonthsGen[date.monthValue - 1]} ${date.year} · Змінити" else "Поки що план на 30 днів",
                style = ZnakyType.subhead, color = c.onPrimaryTint)
        }
    }
}

private fun planKind(p: ProfileState, today: LocalDate, date: LocalDate): PlanDayKind {
    val epoch = date.toEpochDay()
    val existing = p.weeks.firstOrNull { week -> epoch in week.first().epochDay..week.last().epochDay }
        ?.firstOrNull { it.epochDay == epoch }
    if (existing != null) return existing.kind
    return ExamPlanner.kind(epoch, today.toEpochDay(), p.examDate?.toEpochDay(), p.plan, emptySet())
}

private fun dayTitle(kind: PlanDayKind) = when (kind) {
    PlanDayKind.EXAM -> "День іспиту"
    PlanDayKind.DONE -> "Виконано"
    PlanDayKind.MISSED -> "Заняття пропущено"
    PlanDayKind.REST -> "Вихідний"
    PlanDayKind.NEW -> "Нові питання"
    PlanDayKind.MISTAKES -> "Повторення помилок"
    PlanDayKind.MOCK -> "Пробний іспит"
}

@Composable
private fun PlanDates(p: ProfileState, today: LocalDate, end: LocalDate, selected: LocalDate, calendar: Boolean, choose: (LocalDate) -> Unit) {
    val c = ZnakyTheme.colors
    val month = YearMonth.from(selected)
    val first = if (calendar) month.atDay(1) else today
    val monday = first.minusDays((first.dayOfWeek.value - 1).toLong())
    val start = LocalDate.ofEpochDay(p.weeks.first().first().epochDay)
    val weeks = if (calendar) (month.lengthOfMonth() + first.dayOfWeek.value - 2) / 7 + 1 else 1
    Column(Modifier.padding(horizontal = 16.dp).clip(RoundedCornerShape(20.dp)).background(c.surface).padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (calendar) Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            val prev = month > YearMonth.from(start)
            val next = month < YearMonth.from(end)
            Icon(painterResource(DsR.drawable.ph_caret_left), "Попередній місяць", tint = if (prev) c.link else c.separator,
                modifier = Modifier.size(48.dp).clickable(enabled = prev) { choose(month.minusMonths(1).atEndOfMonth()) }.padding(14.dp))
            Text("${MonthsNom[month.monthValue - 1]} ${month.year}", style = ZnakyType.headline, color = c.textPrimary,
                modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            Icon(painterResource(DsR.drawable.ph_caret_right), "Наступний місяць", tint = if (next) c.link else c.separator,
                modifier = Modifier.size(48.dp).clickable(enabled = next) { choose(month.plusMonths(1).atDay(1)) }.padding(14.dp))
        }
        Row { WeekdaysShort.forEach { Text(it, style = ZnakyType.caption, color = c.textSecondary,
            modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.Center) } }
        repeat(weeks) { w ->
            Row(Modifier.fillMaxWidth()) {
                repeat(7) { i ->
                    val date = monday.plusDays((w * 7 + i).toLong())
                    if (calendar && YearMonth.from(date) != month) Box(Modifier.weight(1f))
                    else if (date < start || date > end) Box(Modifier.weight(1f).height(48.dp), contentAlignment = Alignment.Center) {
                        Text("${date.dayOfMonth}", style = ZnakyType.footnote, color = c.textTertiary)
                    } else {
                        val kind = remember(p, date) { planKind(p, today, date) }
                        DayCell(PlanDay(date.toEpochDay(), date.dayOfMonth, kind, date == today),
                            Modifier.weight(1f).clickable(role = Role.Button) { choose(date) }, date == selected)
                    }
                }
            }
        }
        if (calendar) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                Legend(c.primary, "Питання")
                Legend(c.accent, "Повтор")
                Legend(c.success, "Пробний")
            }
        }
    }
}

@Composable
private fun Legend(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(Modifier.size(7.dp).clip(CircleShape).background(color))
        Text(label, style = ZnakyType.caption.copy(fontWeight = FontWeight.SemiBold), color = ZnakyTheme.colors.textSecondary)
    }
}

@Composable
private fun DayCell(d: PlanDay, modifier: Modifier, chosen: Boolean) {
    val c = ZnakyTheme.colors
    val shape = RoundedCornerShape(12.dp)
    val (bg, fg) = when (d.kind) {
        PlanDayKind.EXAM -> c.red to Color.White
        PlanDayKind.DONE -> c.successTint to c.success
        PlanDayKind.MISSED -> Color.Transparent to c.textTertiary.copy(alpha = 0.6f)
        PlanDayKind.REST -> Color.Transparent to c.textTertiary
        else -> Color.Transparent to c.textPrimary
    }
    val dot = when (d.kind) {
        PlanDayKind.NEW -> c.primary
        PlanDayKind.MISTAKES -> c.accent
        PlanDayKind.MOCK -> c.success
        else -> null
    }
    val label = when (d.kind) {
        PlanDayKind.EXAM -> "іспит"
        PlanDayKind.DONE -> "виконано"
        PlanDayKind.MISSED -> "пропущено"
        PlanDayKind.REST -> "вихідний"
        PlanDayKind.NEW -> "нові питання"
        PlanDayKind.MISTAKES -> "помилки"
        PlanDayKind.MOCK -> "пробні іспити"
    }
    Column(
        modifier
            .heightIn(min = 48.dp)
            .clip(shape)
            .background(if (chosen) c.primary else bg)
            .border(if (d.isToday) 2.dp else 0.dp, if (d.isToday) c.primary else Color.Transparent, shape)
            .semantics { contentDescription = "${d.dayOfMonth}, $label" + if (chosen) ", вибрано" else "" },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text("${d.dayOfMonth}", fontSize = 15.sp, fontWeight = if (d.kind == PlanDayKind.EXAM || d.isToday) FontWeight.Black else FontWeight.Bold, color = if (chosen) c.onPrimary else fg)
        when {
            d.kind == PlanDayKind.EXAM -> Text("ТСЦ", fontSize = 8.sp, fontWeight = FontWeight.Black, color = if (chosen) c.onPrimary else fg)
            d.kind == PlanDayKind.DONE -> Icon(painterResource(DsR.drawable.ph_check), contentDescription = null, tint = c.success, modifier = Modifier.size(10.dp))
            dot != null -> Box(Modifier.padding(top = 3.dp).size(5.dp).clip(CircleShape).background(if (chosen) c.onPrimary else dot))
            else -> Box(Modifier.size(8.dp))
        }
    }
}

@Composable
private fun TodayTasks(p: ProfileState, hasTopic: Boolean, practice: () -> Unit, review: () -> Unit, mock: () -> Unit, quickReview: () -> Unit) {
    val c = ZnakyTheme.colors
    val isMock = p.todayKind == PlanDayKind.MOCK
    val rest = p.todayKind == PlanDayKind.REST || p.todayKind == PlanDayKind.EXAM
    val repeatDue = p.dueToday > 0 && !isMock && !rest
    val goalReached = p.newToday >= p.newTarget
    val label = when {
        isMock -> "Почати пробний іспит"
        rest -> "Практика за бажанням"
        repeatDue -> quickLabel(p.dueToday)
        !hasTopic -> "Перейти до пробного іспиту"
        goalReached -> "Додаткова практика"
        else -> "Продовжити навчання"
    }
    Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(c.surface)) {
            when {
                rest -> Text(if (p.todayKind == PlanDayKind.EXAM) "Сьогодні іспит. Успіху!" else "Сьогодні заплановано відпочинок.",
                    style = ZnakyType.bodyStrong, color = c.textPrimary, modifier = Modifier.padding(16.dp))
                isMock -> PlanLink("Пробний іспит", DsR.drawable.ph_calendar_check, mock)
                else -> Column(Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = practice).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(painterResource(DsR.drawable.ph_book_open_text), null, tint = c.link, modifier = Modifier.size(22.dp))
                        Text(if (goalReached) "Ціль виконано" else "Питання за день", style = ZnakyType.bodyStrong,
                            color = c.textPrimary, modifier = Modifier.weight(1f))
                        Text("${p.newToday} із ${p.newTarget}", style = ZnakyType.footnote, color = c.textSecondary)
                    }
                    LinearBar((p.newToday.toFloat() / p.newTarget.coerceAtLeast(1)).coerceIn(0f, 1f),
                        Modifier.fillMaxWidth(), color = if (goalReached) c.success else c.primary)
                }
            }
            if (p.dueToday > 0) {
                HorizontalDivider(color = c.separator)
                PlanLink("Уся черга повторення · ${p.dueToday}", DsR.drawable.ph_arrows_clockwise, review)
            }
        }
        ZButton(label, onClick = when {
            isMock -> mock
            repeatDue -> quickReview
            else -> practice
        }, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun StatCards(p: ProfileState, readiness: Int) {
    val c = ZnakyTheme.colors
    val base = if (p.totalQuestions == 0) 0 else p.answered * 100 / p.totalQuestions
    val cards = listOf(
        StatCard("${p.accuracy}%", "точність", "правильних відповідей", c.success, c.successTint, p.accuracy / 100f),
        StatCard("$base%", "бази пройдено", "${p.totalQuestions} питань у базі", c.link, c.primaryTint, base / 100f),
        StatCard("${p.streak}", "${daysWord(p.streak)} поспіль", "серія навчання без пропусків", c.onAccentTint, c.accentTint, (p.streak / 7f).coerceAtMost(1f)),
        StatCard("${p.examsPassed}/${p.examsTaken}", "пробних складено", "щоб скласти: до 2 помилок", c.purple, c.purpleTint, if (p.examsTaken == 0) 0f else p.examsPassed.toFloat() / p.examsTaken),
        StatCard("$readiness%", "готовність", "іспити + покриття тем", c.red, c.redTint, readiness / 100f),
    )
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        cards.forEach { it.Draw() }
    }
}

private class StatCard(val value: String, val label: String, val note: String, val fg: Color, val bg: Color, val fraction: Float) {
    @Composable
    fun Draw() {
        val c = ZnakyTheme.colors
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(bg).padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Canvas(Modifier.size(44.dp)) {
                val stroke = 8.dp.toPx()
                val tl = Offset(stroke / 2, stroke / 2)
                val sz = Size(size.width - stroke, size.height - stroke)
                drawArc(fg.copy(alpha = 0.18f), 0f, 360f, false, topLeft = tl, size = sz, style = Stroke(stroke))
                drawArc(fg, -90f, 360f * fraction.coerceIn(0f, 1f), false, topLeft = tl, size = sz, style = Stroke(stroke, cap = StrokeCap.Round))
            }
            Column(Modifier.weight(1f)) {
                Text(value, fontSize = 28.sp, fontWeight = FontWeight.Black, color = fg, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(label, style = ZnakyType.bodyStrong, color = c.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(note, style = ZnakyType.caption.copy(fontWeight = FontWeight.SemiBold), color = c.textSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun SectionsCard(p: ProfileState, onTrainTopic: (String) -> Unit) {
    val c = ZnakyTheme.colors
    var open by rememberSaveable { mutableStateOf<Int?>(null) }
    val groups = listOf(
        Triple("Добре знаю", "85% і більше", p.strong) to (c.success to c.successTint),
        Triple("Вчу", "70–84%", p.learning) to (c.sand to c.sandTint),
        Triple("Слабкі", "до 70%", p.weak) to (c.red to c.redTint),
        Triple("Ще не почато", "без відповідей", p.notStarted) to (c.textTertiary to c.surfaceMuted),
    )
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp).clip(RoundedCornerShape(20.dp)).background(c.surface)) {
        groups.forEachIndexed { i, (g, colors) ->
            val (title, range, rows) = g
            val (fg, bg) = colors
            if (i > 0) HorizontalDivider(Modifier.padding(start = 60.dp), color = c.separator)
            Row(
                Modifier.fillMaxWidth().clickable(role = Role.Button) { open = if (open == i) null else i }.heightIn(min = 56.dp).padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(bg), contentAlignment = Alignment.Center) {
                    Icon(
                        painterResource(
                            when (i) {
                                0 -> DsR.drawable.ph_check_circle
                                1 -> DsR.drawable.ph_book_open_text
                                2 -> DsR.drawable.ph_warning
                                else -> DsR.drawable.ph_lock_simple
                            },
                        ),
                        contentDescription = null,
                        tint = fg,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Column(Modifier.weight(1f)) {
                    Text(title, style = ZnakyType.bodyStrong, color = c.textPrimary)
                    Text(
                        if (i == 3 && rows.isNotEmpty() && rows.size <= 6) rows.joinToString(", ") { it.number } else range,
                        style = ZnakyType.caption.copy(fontWeight = FontWeight.SemiBold),
                        color = c.textTertiary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text("${rows.size}", style = ZnakyType.headline, color = fg)
                Icon(painterResource(if (open == i) DsR.drawable.ph_caret_down else DsR.drawable.ph_caret_right), contentDescription = null, tint = c.textTertiary, modifier = Modifier.size(16.dp))
            }
            AnimatedVisibility(open == i && rows.isNotEmpty()) {
                Column(Modifier.padding(start = 46.dp, bottom = 6.dp)) {
                    rows.sortedBy { it.number.toIntOrNull() ?: 99 }.forEach { t ->
                        TopicLevelRow(t, onClick = { onTrainTopic(t.id) })
                    }
                }
            }
        }
    }
}

@Composable
private fun SavedTile(count: Int, label: String, icon: Int, fg: Color, bg: Color, modifier: Modifier, onClick: () -> Unit) {
    Row(
        modifier.height(76.dp).clip(RoundedCornerShape(20.dp)).background(bg).clickable(role = Role.Button, onClick = onClick).padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(painterResource(icon), contentDescription = null, tint = fg, modifier = Modifier.size(28.dp))
        Column(Modifier.weight(1f)) {
            Text("$count", fontSize = 24.sp, fontWeight = FontWeight.Black, color = fg, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(label, style = ZnakyType.footnote, color = ZnakyTheme.colors.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
