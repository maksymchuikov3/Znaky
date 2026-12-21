package com.znaky.feature.stats

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.znaky.core.designsystem.R as DsR
import com.znaky.core.designsystem.component.HomeBackdrop
import com.znaky.core.designsystem.component.LoadingBox
import com.znaky.core.designsystem.component.LinearBar
import com.znaky.core.domain.plan.PlanDayKind
import androidx.compose.runtime.mutableStateOf
import com.znaky.core.designsystem.component.SegmentedControl
import com.znaky.core.designsystem.theme.ZnakyTheme
import com.znaky.core.designsystem.theme.ZnakyType
import com.znaky.core.domain.repository.ThemeMode
import com.znaky.core.model.LicenseCategory

/** Study plan, weekly activity, topic practice and settings. */
@Composable
internal fun ProfileScreen(
    onTrainTopic: (String) -> Unit,
    onOpenPlan: () -> Unit,
    onOpenPlanOverview: () -> Unit,
    onOpenRepetition: () -> Unit,
    onOpenTopics: () -> Unit,
    viewModel: StatsViewModel = hiltViewModel(),
) {
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val stats by viewModel.state.collectAsStateWithLifecycle()
    val theme by viewModel.themeMode.collectAsStateWithLifecycle()
    val settings by viewModel.profileSettings.collectAsStateWithLifecycle()
    val p = profile ?: return LoadingBox()
    val c = ZnakyTheme.colors
    var tab by rememberSaveable { mutableIntStateOf(0) }
    Box(Modifier.fillMaxSize()) {
        HomeBackdrop.Draw(Modifier.matchParentSize())
        LazyColumn(
            Modifier.fillMaxSize().statusBarsPadding(),
            contentPadding = PaddingValues(bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "title") {
                Text(
                    "Профіль",
                    style = ZnakyType.largeTitle,
                    color = c.textPrimary,
                    modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp).semantics { heading() },
                )
            }
            item(key = "tabs") {
                SegmentedControl(listOf("Прогрес", "Налаштування"), tab, { tab = it }, Modifier.padding(horizontal = 16.dp))
            }
            item(key = "content") {
                Crossfade(tab, label = "profileTab") { t ->
                    if (t == 0) {
                        ProgressTab(p, stats, onTrainTopic, onOpenPlan, onOpenPlanOverview, onOpenRepetition, onOpenTopics)
                    } else {
                        SettingsTab(p, theme, settings, viewModel, onOpenPlan)
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- Прогрес

@Composable
private fun ProgressTab(
    p: ProfileState,
    stats: StatsUiState?,
    onTrainTopic: (String) -> Unit,
    onOpenPlan: () -> Unit,
    onOpenPlanOverview: () -> Unit,
    onOpenRepetition: () -> Unit,
    onOpenTopics: () -> Unit,
) {
    val c = ZnakyTheme.colors
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        StudySummary(p, stats, onOpenPlan)
        Label("Сьогодні")
        NextStep(p, onTrainTopic, onOpenPlanOverview, onOpenRepetition)
        val practice = (p.weak + p.learning).sortedBy { it.completion }.take(3)
        if (practice.isNotEmpty()) {
            Label("Варто повторити")
            Group {
                practice.forEachIndexed { index, topic ->
                    if (index > 0) Divider()
                    Column(
                        Modifier.fillMaxWidth().clickable(role = Role.Button) { onTrainTopic(topic.id) }.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text("${topic.number}. ${topic.title}", style = ZnakyType.bodyStrong, color = c.textPrimary)
                        LinearBar(topic.completion.coerceIn(0f, 1f), Modifier.fillMaxWidth(), color = c.primary)
                        Text("Опрацьовано ${(topic.completion * 100).toInt()}% · Тренуватися →", style = ZnakyType.footnote, color = c.link)
                    }
                }
            }
        }
        Label("Мій прогрес")
        Group {
            LinkRow(
                DsR.drawable.ph_calendar_blank, c.purple, c.purpleTint, "План до іспиту",
                value = p.daysLeft?.let { "$it ${daysWord(it)}" } ?: "Обрати дату",
                onClick = onOpenPlanOverview,
            )
            Divider()
            LinkRow(
                DsR.drawable.ph_chart_bar, c.link, c.primaryTint, "Розділи ПДР",
                value = "${p.strong.size + p.learning.size + p.weak.size + p.notStarted.size}",
                onClick = onOpenTopics,
            )
        }
    }
}

@Composable
private fun StudySummary(p: ProfileState, stats: StatsUiState?, onOpenPlan: () -> Unit) {
    val c = ZnakyTheme.colors
    var explain by rememberSaveable { mutableStateOf(false) }
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp).clip(RoundedCornerShape(24.dp))
            .background(c.primaryTint).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onOpenPlan).padding(vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically) {
            val days = p.daysLeft
            Text(when (days) {
                null -> "Обрати дату іспиту"
                0 -> "Іспит сьогодні"
                else -> "До іспиту $days ${daysWord(days)}"
            }, style = ZnakyType.title2, color = c.textPrimary, modifier = Modifier.weight(1f))
            Icon(painterResource(DsR.drawable.ph_calendar_check), "Змінити дату", tint = c.link, modifier = Modifier.size(30.dp))
        }
        stats?.let { state ->
            val score = state.readiness.score
            Row(Modifier.fillMaxWidth().clickable(role = Role.Button) { explain = !explain }.padding(vertical = 6.dp)) {
                Text("Готовність · $score%", style = ZnakyType.bodyStrong, color = c.textPrimary, modifier = Modifier.weight(1f))
                Text(if (explain) "Згорнути" else "Як рахуємо?", style = ZnakyType.footnote, color = c.link)
            }
            LinearBar(score / 100f, Modifier.fillMaxWidth(), color = c.primary)
            if (explain) {
                Text("60% оцінки дає середній результат останніх п’яти пробних іспитів або всіх, якщо їх менше. Ще 40% — частка правильно опрацьованих питань з усієї бази. Це орієнтир для навчання.",
                    style = ZnakyType.subhead, color = c.textPrimary)
            }
            Text("Активність за тиждень · ${state.week.count { it.active }} із 7 днів",
                style = ZnakyType.subhead, color = c.textPrimary)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                state.week.forEach { day ->
                    Box(Modifier.weight(1f).height(32.dp).clip(RoundedCornerShape(10.dp))
                        .background(if (day.active) c.primary else c.surface)
                        .semantics { contentDescription = day.label + if (day.active) ", було заняття" else ", без заняття" },
                        contentAlignment = Alignment.Center) {
                        Text(day.label, style = ZnakyType.footnote, color = if (day.active) c.onPrimary else c.textPrimary,
                            fontWeight = if (day.isToday) FontWeight.Bold else FontWeight.Normal)
                    }
                }
            }
        }
    }
}

/** One clear next step: what is due first, otherwise the first section not yet started. */
@Composable
private fun NextStep(p: ProfileState, onTrainTopic: (String) -> Unit, onOpenPlanOverview: () -> Unit, onOpenRepetition: () -> Unit) {
    val c = ZnakyTheme.colors
    val next = p.notStarted.firstOrNull() ?: p.weak.firstOrNull() ?: p.learning.firstOrNull()
    val step: Pair<String, () -> Unit> = when {
        p.todayKind == PlanDayKind.EXAM -> "Іспит сьогодні" to onOpenPlanOverview
        p.todayKind == PlanDayKind.REST -> "Сьогодні заплановано відпочинок" to onOpenPlanOverview
        p.dueToday > 0 -> "${p.dueToday} на повтор · ~${p.plan.minutesPerDay} хв" to onOpenRepetition
        p.todayKind == PlanDayKind.MOCK -> "У плані пробний іспит" to onOpenPlanOverview
        p.newToday >= p.newTarget -> "Денну ціль виконано" to onOpenPlanOverview
        next != null -> "Розділ ${next.number} · ${next.title}" to { onTrainTopic(next.id) }
        else -> "Усі розділи пройдено. Час для пробних іспитів" to onOpenPlanOverview
    }
    val (subtitle, action) = step
    val title = when {
        action === onOpenPlanOverview -> "Відкрити план"
        action === onOpenRepetition -> "Повторити помилки"
        else -> "Продовжити навчання"
    }
    Group {
        LinkRow(DsR.drawable.ph_check, c.success, c.successTint, "Питання за сьогодні",
            value = "${p.newToday} із ${p.newTarget}", onClick = onOpenPlanOverview)
        if (p.dueToday > 0) {
            Divider()
            LinkRow(DsR.drawable.ph_arrows_clockwise, c.sand, c.sandTint, "На повтор",
                value = "${p.dueToday}", onClick = onOpenRepetition)
        }
    }
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .heightIn(min = 64.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(c.primary)
            .clickable(role = Role.Button, onClick = action)
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = c.onPrimary)
            Text(subtitle, fontSize = 13.sp, color = c.onPrimary.copy(alpha = 0.82f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Icon(painterResource(DsR.drawable.ph_caret_right), contentDescription = null, tint = c.onPrimary, modifier = Modifier.size(20.dp))
    }
}

// ---------------------------------------------------------------- Налаштування

@Composable
private fun SettingsTab(p: ProfileState, theme: ThemeMode, s: ProfileSettings?, vm: StatsViewModel, onOpenPlan: () -> Unit) {
    val c = ZnakyTheme.colors
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Label("Тема")
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ThemeMode.entries.forEach { mode ->
                val icon = when (mode) {
                    ThemeMode.LIGHT -> DsR.drawable.ph_sun
                    ThemeMode.DARK -> DsR.drawable.ph_moon
                    ThemeMode.SYSTEM -> DsR.drawable.ph_device_mobile
                }
                ThemeCard(mode.label, icon, mode == theme, Modifier.weight(1f)) { vm.setThemeMode(mode) }
            }
        }
        if (s == null) return@Column

        Label("Сповіщення")
        Group {
            val hour = s.reminderHour
            SwitchRow(
                DsR.drawable.ph_bell, c.link, c.primaryTint, "Нагадування",
                if (hour == null) "Вимкнено" else "Щодня о ${"%02d".format(hour)}:00",
                checked = hour != null,
            ) { on ->
                if (on && Build.VERSION.SDK_INT >= 33) permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                vm.setReminderHour(if (on) 19 else null)
            }
            AnimatedVisibility(hour != null) {
                Column {
                    Divider()
                    HourStepper(hour ?: 19) { vm.setReminderHour(it) }
                    DayChips(s.reminderDays, vm::toggleReminderDay)
                }
            }
            Divider()
            SwitchRow(DsR.drawable.ph_calendar_check, c.purple, c.purpleTint, "За 3 дні до іспиту", "Нагадаємо пройти пробний іспит", s.examAlert, vm::setExamAlert)
            Divider()
            SwitchRow(DsR.drawable.ph_arrows_clockwise, c.sand, c.sandTint, "Вечірнє повторення", "О 20:00, якщо є помилки", s.eveningReview) { on ->
                if (on && Build.VERSION.SDK_INT >= 33) permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                vm.setEveningReview(on)
            }
        }

        Label("Іспит")
        Group {
            Text("Категорія", style = ZnakyType.subhead, color = c.textSecondary, modifier = Modifier.padding(start = 16.dp, top = 12.dp))
            SegmentedControl(
                listOf("Авто", "Мото", "Човен"),
                when {
                    s.category == LicenseCategory.BOAT -> 2
                    s.category.isMoto -> 1
                    else -> 0
                },
                { i -> vm.setCategory(listOf(LicenseCategory.B, LicenseCategory.A, LicenseCategory.BOAT)[i]) },
                Modifier.padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 12.dp),
            )
            Divider()
            LinkRow(
                DsR.drawable.ph_calendar_blank, c.red, c.redTint, "Дата іспиту і план",
                value = p.examDate?.let { "${it.dayOfMonth} ${MonthsGen[it.monthValue - 1]}" } ?: "Не вибрано",
                onClick = onOpenPlan,
            )
        }
        Text(
            "Питання з офіційної бази ГСЦ МВС",
            style = ZnakyType.caption.copy(fontWeight = FontWeight.Medium),
            color = c.textTertiary,
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
    }
}

@Composable
private fun ThemeCard(label: String, icon: Int, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val c = ZnakyTheme.colors
    val border by animateColorAsState(if (selected) c.primary else Color.Transparent, label = "themeBorder")
    Column(
        modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (selected) c.primaryTint else c.surface)
            .border(2.dp, border, RoundedCornerShape(16.dp))
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(painterResource(icon), contentDescription = null, tint = if (selected) c.link else c.textSecondary, modifier = Modifier.size(24.dp))
        Text(label, style = ZnakyType.footnote, color = if (selected) c.textPrimary else c.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun HourStepper(hour: Int, onChange: (Int) -> Unit) {
    val c = ZnakyTheme.colors
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("Час", style = ZnakyType.bodyStrong, color = c.textPrimary, modifier = Modifier.weight(1f))
        Row(Modifier.clip(RoundedCornerShape(10.dp)).background(c.surfaceMuted), verticalAlignment = Alignment.CenterVertically) {
            StepButton("−", "Раніше", enabled = hour > 6) { onChange(hour - 1) }
            Text("${"%02d".format(hour)}:00", style = ZnakyType.bodyStrong, color = c.textPrimary, modifier = Modifier.width(64.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            StepButton("+", "Пізніше", enabled = hour < 22) { onChange(hour + 1) }
        }
    }
}

@Composable
private fun StepButton(text: String, label: String, enabled: Boolean, onClick: () -> Unit) {
    val c = ZnakyTheme.colors
    Box(
        Modifier.size(40.dp).clickable(enabled = enabled, role = Role.Button, onClickLabel = label, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, fontSize = 20.sp, fontWeight = FontWeight.Medium, color = if (enabled) c.link else c.textTertiary)
    }
}

private val DayShort = listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Нд")

@Composable
private fun DayChips(mask: Int, onToggle: (Int) -> Unit) {
    val c = ZnakyTheme.colors
    Row(Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        DayShort.forEachIndexed { i, d ->
            val on = (mask and (1 shl i)) != 0
            Box(
                Modifier
                    .weight(1f)
                    .height(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (on) c.primaryTint else c.surfaceMuted)
                    .toggleable(on, role = Role.Checkbox) { onToggle(i) },
                contentAlignment = Alignment.Center,
            ) {
                Text(d, style = ZnakyType.footnote, color = if (on) c.link else c.textTertiary)
            }
        }
    }
}

// ---------------------------------------------------------------- shared bits

@Composable
private fun Label(text: String) {
    Text(
        text.uppercase(),
        style = ZnakyType.footnote,
        color = ZnakyTheme.colors.textTertiary,
        modifier = Modifier.padding(start = 22.dp, end = 22.dp, top = 10.dp).semantics { heading() },
    )
}

@Composable
private fun Group(content: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp).clip(RoundedCornerShape(20.dp)).background(ZnakyTheme.colors.surface)) {
        content()
    }
}

@Composable
private fun Divider() {
    HorizontalDivider(Modifier.padding(start = 58.dp), thickness = 1.dp, color = ZnakyTheme.colors.separator)
}

@Composable
private fun IconBadge(icon: Int, fg: Color, bg: Color) {
    Box(Modifier.size(30.dp).clip(RoundedCornerShape(9.dp)).background(bg), contentAlignment = Alignment.Center) {
        Icon(painterResource(icon), contentDescription = null, tint = fg, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun LinkRow(icon: Int, fg: Color, bg: Color, title: String, value: String, onClick: () -> Unit) {
    val c = ZnakyTheme.colors
    Row(
        Modifier.fillMaxWidth().heightIn(min = 52.dp).clickable(role = Role.Button, onClick = onClick).padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconBadge(icon, fg, bg)
        Spacer(Modifier.width(14.dp))
        Text(title, style = ZnakyType.bodyStrong, color = c.textPrimary, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(value, style = ZnakyType.callout, color = c.textSecondary, maxLines = 1)
        Icon(painterResource(DsR.drawable.ph_caret_right), contentDescription = null, tint = c.textTertiary, modifier = Modifier.padding(start = 4.dp).size(16.dp))
    }
}

@Composable
private fun SwitchRow(icon: Int, fg: Color, bg: Color, title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    val c = ZnakyTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .toggleable(checked, role = Role.Switch, onValueChange = onChange)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconBadge(icon, fg, bg)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(title, style = ZnakyType.bodyStrong, color = c.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, style = ZnakyType.footnote.copy(fontWeight = FontWeight.Normal), color = c.textTertiary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        IosSwitch(checked)
    }
}

/** iOS-style switch, drawn only: the whole row is the toggle target. */
@Composable
private fun IosSwitch(checked: Boolean) {
    val c = ZnakyTheme.colors
    val track by animateColorAsState(if (checked) c.primary else c.surfaceMuted, label = "switchTrack")
    val x by animateDpAsState(if (checked) 20.dp else 0.dp, label = "switchThumb")
    Box(Modifier.size(width = 51.dp, height = 31.dp).clip(CircleShape).background(track).padding(2.dp)) {
        Box(Modifier.offset(x = x).size(27.dp).shadow(2.dp, CircleShape).clip(CircleShape).background(Color.White))
    }
}
