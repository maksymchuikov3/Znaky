package com.znaky.feature.stats

import androidx.compose.animation.AnimatedVisibility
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
import com.znaky.core.designsystem.theme.ZnakyTheme
import com.znaky.core.designsystem.theme.ZnakyType
import com.znaky.core.domain.plan.PlanDayKind
import java.time.LocalDate

internal val MonthsGen = listOf("січня", "лютого", "березня", "квітня", "травня", "червня", "липня", "серпня", "вересня", "жовтня", "листопада", "грудня")
internal val MonthsNom = listOf("Січень", "Лютий", "Березень", "Квітень", "Травень", "Червень", "Липень", "Серпень", "Вересень", "Жовтень", "Листопад", "Грудень")
private val WeekdaysFull = listOf("понеділок", "вівторок", "середа", "четвер", "пʼятниця", "субота", "неділя")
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

/** «Мій профіль», variant F «Календар плану»: countdown banner, plan calendar, today, stat cards, sections. */
@Composable
internal fun ProfileScreen(
    onTrainTopic: (String) -> Unit,
    onOpenPlan: () -> Unit,
    onOpenSaved: () -> Unit,
    onOpenRepetition: () -> Unit,
    viewModel: StatsViewModel = hiltViewModel(),
) {
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val stats by viewModel.state.collectAsStateWithLifecycle()
    val theme by viewModel.themeMode.collectAsStateWithLifecycle()
    val p = profile ?: return LoadingBox()
    val readiness = stats?.readiness?.score ?: 0
    val c = ZnakyTheme.colors
    Box(Modifier.fillMaxSize()) {
    HomeBackdrop.Draw(Modifier.matchParentSize())
    LazyColumn(
        Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "title") {
            Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 16.dp, top = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Мій профіль", style = ZnakyType.largeTitle, color = c.textPrimary, modifier = Modifier.weight(1f).semantics { heading() })
                Box(
                    Modifier.size(44.dp).clip(CircleShape).background(c.surface).clickable(role = Role.Button, onClickLabel = "Налаштувати план", onClick = onOpenPlan),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(painterResource(DsR.drawable.ph_gear_six), contentDescription = "Налаштувати план", tint = c.textSecondary, modifier = Modifier.size(24.dp))
                }
            }
        }
        item(key = "banner") { Banner(p, readiness, onOpenPlan) }
        item(key = "calendar") { CalendarCard(p, onOpenPlan) }
        item(key = "todayTitle") {
            val today = LocalDate.now()
            Header("Сьогодні, ${today.dayOfMonth} ${MonthsGen[today.monthValue - 1]}", trailing = "~${p.plan.minutesPerDay} хв")
        }
        item(key = "today") { TodayCard(p, onOpenRepetition) }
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
        item(key = "themeTitle") { Header("Вигляд") }
        item(key = "theme") { ThemePicker(theme, viewModel::setThemeMode) }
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
private fun Banner(p: ProfileState, readiness: Int, onOpenPlan: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(if (ZnakyTheme.colors.isDark) PlanGradientDark else PlanGradient)
            .clickable(role = Role.Button, onClick = onOpenPlan)
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        val date = p.examDate
        Text(
            if (date == null) "Дата іспиту ще не вибрана" else "Іспит у ТСЦ · ${date.dayOfMonth} ${MonthsGen[date.monthValue - 1]}, ${WeekdaysFull[date.dayOfWeek.value - 1]}",
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White.copy(alpha = 0.92f),
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (p.daysLeft != null) {
                Text("${p.daysLeft}", fontSize = 46.sp, fontWeight = FontWeight.Black, color = Color.White)
                Text(
                    if (p.daysLeft == 0) "  іспит сьогодні!" else "  ${daysWord(p.daysLeft)} до іспиту",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    modifier = Modifier.weight(1f),
                )
            } else {
                Text("Обери дату, і план розкладе питання по днях", fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, color = Color.White, modifier = Modifier.weight(1f))
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("$readiness%", fontSize = 26.sp, fontWeight = FontWeight.Black, color = Color.White)
                Text("готовність", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White.copy(alpha = 0.85f))
            }
        }
        Box(Modifier.fillMaxWidth().height(7.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.3f))) {
            Box(Modifier.fillMaxWidth(readiness / 100f).height(7.dp).clip(CircleShape).background(Color.White))
        }
    }
}

@Composable
private fun CalendarCard(p: ProfileState, onOpenPlan: () -> Unit) {
    val c = ZnakyTheme.colors
    val first = LocalDate.ofEpochDay(p.weeks.first().first().epochDay)
    val last = LocalDate.ofEpochDay(p.weeks.last().last().epochDay)
    val title = if (first.monthValue == last.monthValue) MonthsNom[first.monthValue - 1] else "${MonthsNom[first.monthValue - 1]} – ${MonthsNom[last.monthValue - 1].lowercase()}"
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp).clip(RoundedCornerShape(22.dp)).background(c.surface).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title, style = ZnakyType.headline, color = c.textPrimary, modifier = Modifier.weight(1f))
            Text("Налаштувати", style = ZnakyType.footnote, color = c.link, modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(role = Role.Button, onClick = onOpenPlan).padding(6.dp))
        }
        Row {
            WeekdaysShort.forEach { Text(it, style = ZnakyType.caption, color = c.textTertiary, modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.Center) }
        }
        p.weeks.forEach { week ->
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                week.forEach { d -> DayCell(d, Modifier.weight(1f)) }
            }
        }
        Row(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Legend(c.primary, "нові питання")
            Legend(c.accent, "помилки")
            Legend(c.success, "пробні іспити")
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
private fun DayCell(d: PlanDay, modifier: Modifier) {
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
            .aspectRatio(0.86f)
            .clip(shape)
            .background(bg)
            .border(if (d.isToday) 2.dp else 0.dp, if (d.isToday) c.primary else Color.Transparent, shape)
            .semantics { contentDescription = "${d.dayOfMonth}, $label" },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text("${d.dayOfMonth}", fontSize = 15.sp, fontWeight = if (d.kind == PlanDayKind.EXAM || d.isToday) FontWeight.Black else FontWeight.Bold, color = fg)
        when {
            d.kind == PlanDayKind.EXAM -> Text("ТСЦ", fontSize = 8.sp, fontWeight = FontWeight.Black, color = fg)
            d.kind == PlanDayKind.DONE -> Icon(painterResource(DsR.drawable.ph_check), contentDescription = null, tint = c.success, modifier = Modifier.size(10.dp))
            dot != null -> Box(Modifier.padding(top = 3.dp).size(5.dp).clip(CircleShape).background(dot))
            else -> Box(Modifier.size(8.dp))
        }
    }
}

@Composable
private fun TodayCard(p: ProfileState, onOpenRepetition: () -> Unit) {
    val c = ZnakyTheme.colors
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp).clip(RoundedCornerShape(20.dp)).background(c.surface)) {
        val what = when (p.todayKind) {
            PlanDayKind.MISTAKES -> "Сьогодні за планом: повтор помилок"
            PlanDayKind.MOCK -> "Сьогодні за планом: пробні іспити"
            PlanDayKind.REST -> "Сьогодні вихідний. Можна відпочити"
            PlanDayKind.EXAM -> "Сьогодні іспит. Успіху!"
            else -> "Сьогодні за планом: нові питання"
        }
        Text(what, style = ZnakyType.subhead, color = c.textSecondary, modifier = Modifier.padding(start = 14.dp, end = 14.dp, top = 12.dp))
        ProgressRow("Нові питання", null, p.newToday, p.newTarget, c.primary)
        HorizontalDivider(Modifier.padding(start = 52.dp), color = c.separator)
        ProgressRow("Повторення", "черга на сьогодні", 0, p.dueToday, c.accent, onClick = onOpenRepetition)
    }
}

@Composable
private fun ProgressRow(title: String, subtitle: String?, done: Int, target: Int, color: Color, onClick: (() -> Unit)? = null) {
    val c = ZnakyTheme.colors
    val fraction = if (target <= 0) 1f else (done.toFloat() / target).coerceIn(0f, 1f)
    Row(
        Modifier.fillMaxWidth().then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier).padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Canvas(Modifier.size(26.dp)) {
            val stroke = 4.dp.toPx()
            drawArc(color.copy(alpha = 0.2f), 0f, 360f, false, topLeft = Offset(stroke / 2, stroke / 2), size = Size(size.width - stroke, size.height - stroke), style = Stroke(stroke))
            drawArc(color, -90f, 360f * fraction, false, topLeft = Offset(stroke / 2, stroke / 2), size = Size(size.width - stroke, size.height - stroke), style = Stroke(stroke, cap = StrokeCap.Round))
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = ZnakyType.bodyStrong, color = c.textPrimary, textDecoration = if (target > 0 && done >= target) TextDecoration.LineThrough else null)
            if (subtitle != null) Text(subtitle, style = ZnakyType.caption.copy(fontWeight = FontWeight.SemiBold), color = c.textTertiary)
        }
        Text(if (onClick != null) "$target" else "$done / $target", style = ZnakyType.bodyStrong, color = color)
    }
}

@Composable
private fun StatCards(p: ProfileState, readiness: Int) {
    val c = ZnakyTheme.colors
    val base = if (p.totalQuestions == 0) 0 else p.answered * 100 / p.totalQuestions
    val cards = listOf(
        StatCard("${p.accuracy}%", "точність", "${p.correct} з ${p.answered} правильно", c.success, c.successTint, p.accuracy / 100f),
        StatCard("$base%", "бази пройдено", "${p.answered} з ${p.totalQuestions} питань", c.link, c.primaryTint, base / 100f),
        StatCard("${p.streak}", "${daysWord(p.streak)} поспіль", "серія навчання без пропусків", c.onAccentTint, c.accentTint, (p.streak / 7f).coerceAtMost(1f)),
        StatCard("${p.examsPassed}/${p.examsTaken}", "пробних складено", "щоб скласти: 18 з 20", c.purple, c.purpleTint, if (p.examsTaken == 0) 0f else p.examsPassed.toFloat() / p.examsTaken),
        StatCard("$readiness%", "готовність", "іспити + покриття тем", c.red, c.redTint, readiness / 100f),
    )
    val cardsState = androidx.compose.foundation.lazy.rememberLazyListState()
    LazyRow(state = cardsState, contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        items(cards.size) { i -> cards[i].Draw() }
    }
    com.znaky.core.designsystem.component.ScrollTrack(cardsState)
}

private class StatCard(val value: String, val label: String, val note: String, val fg: Color, val bg: Color, val fraction: Float) {
    @Composable
    fun Draw() {
        val c = ZnakyTheme.colors
        Row(
            Modifier.width(260.dp).height(104.dp).clip(RoundedCornerShape(22.dp)).background(bg).padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Canvas(Modifier.size(64.dp)) {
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
