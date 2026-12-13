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
import com.znaky.core.designsystem.component.ProgressRing
import com.znaky.core.designsystem.component.SegmentedControl
import com.znaky.core.designsystem.theme.ZnakyTheme
import com.znaky.core.designsystem.theme.ZnakyType
import com.znaky.core.domain.repository.ThemeMode
import com.znaky.core.model.LicenseCategory

/**
 * «Профіль» (variant G, 2026-12-05): a segmented control switches between «Прогрес» (one readiness
 * number, the next step and three rows) and «Налаштування» (theme, reminders, category and exam date)
 * inside the profile itself. The detailed plan calendar lives one tap deeper on [PlanScreen].
 */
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
                        ProgressTab(p, stats?.readiness?.score ?: 0, onTrainTopic, onOpenPlan, onOpenPlanOverview, onOpenRepetition, onOpenTopics)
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
    readiness: Int,
    onTrainTopic: (String) -> Unit,
    onOpenPlan: () -> Unit,
    onOpenPlanOverview: () -> Unit,
    onOpenRepetition: () -> Unit,
    onOpenTopics: () -> Unit,
) {
    val c = ZnakyTheme.colors
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ReadinessCard(p, readiness, onOpenPlan)
        NextStep(p, onTrainTopic, onOpenPlanOverview, onOpenRepetition)
        Group {
            LinkRow(
                DsR.drawable.ph_calendar_blank, c.purple, c.purpleTint, "План до іспиту",
                value = p.daysLeft?.let { "$it ${daysWord(it)}" } ?: "Обрати дату",
                onClick = onOpenPlanOverview,
            )
            Divider()
            LinkRow(DsR.drawable.ph_arrows_clockwise, c.sand, c.sandTint, "Помилки на повтор", value = "${p.dueToday}", onClick = onOpenRepetition)
            Divider()
            LinkRow(
                DsR.drawable.ph_chart_bar, c.link, c.primaryTint, "Розділи ПДР",
                value = "${p.strong.size + p.learning.size + p.weak.size + p.notStarted.size}",
                onClick = onOpenTopics,
            )
        }
    }
}

/**
 * The one number that matters, in the iOS style: a ring with a big rounded figure and a small «%»,
 * a plain title with a grey subtitle beside it, a soft status capsule, and the exam date underneath.
 */
@Composable
private fun ReadinessCard(p: ProfileState, score: Int, onOpenPlan: () -> Unit) {
    val c = ZnakyTheme.colors
    val (status, fg, bg) = when {
        score >= 85 -> Triple("Готовність до іспиту", c.success, c.successTint)
        score >= 60 -> Triple("Майже готово", c.link, c.primaryTint)
        score >= 30 -> Triple("На півдорозі", c.onAccentTint, c.accentTint)
        else -> Triple("Початок шляху", c.textSecondary, c.surfaceMuted)
    }
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(c.surface),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(start = 18.dp, end = 16.dp, top = 18.dp, bottom = 16.dp)
                .semantics(mergeDescendants = true) { contentDescription = "Готовність до іспиту $score відсотків. $status" },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ProgressRing(score / 100f, size = 92.dp, stroke = 9.dp, color = c.primary) {
                Row(verticalAlignment = Alignment.Bottom, modifier = Modifier.clearAndSetSemantics { }) {
                    Text("$score", fontSize = 30.sp, fontWeight = FontWeight.Bold, color = c.textPrimary, letterSpacing = (-0.5).sp)
                    Text("%", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = c.textSecondary, modifier = Modifier.padding(bottom = 5.dp, start = 1.dp))
                }
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Готовність", fontSize = 20.sp, fontWeight = FontWeight.SemiBold, color = c.textPrimary, letterSpacing = (-0.2).sp)
                Text("до іспиту в сервісному центрі", style = ZnakyType.subhead, color = c.textSecondary)
                Row(
                    Modifier.padding(top = 8.dp).clip(CircleShape).background(bg).padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(6.dp).clip(CircleShape).background(fg))
                    Spacer(Modifier.width(6.dp))
                    Text(status, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = fg, maxLines = 1)
                }
            }
        }
        HorizontalDivider(Modifier.padding(start = 18.dp), thickness = 1.dp, color = c.separator)
        Row(
            Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button, onClickLabel = "Змінити дату іспиту", onClick = onOpenPlan)
                .padding(horizontal = 18.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(painterResource(DsR.drawable.ph_calendar_check), contentDescription = null, tint = c.textTertiary, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            val date = p.examDate
            Text(
                when {
                    date == null || p.daysLeft == null -> "Дата іспиту не вибрана"
                    p.daysLeft == 0 -> "Іспит сьогодні · ${date.dayOfMonth} ${MonthsGen[date.monthValue - 1]}"
                    else -> "Іспит через ${p.daysLeft} ${daysWord(p.daysLeft)} · ${date.dayOfMonth} ${MonthsGen[date.monthValue - 1]}"
                },
                style = ZnakyType.subhead,
                color = c.textSecondary,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(if (p.examDate == null) "Обрати" else "Змінити", style = ZnakyType.footnote, color = c.link)
        }
    }
}

/** One clear next step: what is due first, otherwise the first section not yet started. */
@Composable
private fun NextStep(p: ProfileState, onTrainTopic: (String) -> Unit, onOpenPlanOverview: () -> Unit, onOpenRepetition: () -> Unit) {
    val c = ZnakyTheme.colors
    val next = p.notStarted.firstOrNull() ?: p.weak.firstOrNull() ?: p.learning.firstOrNull()
    val step: Pair<String, () -> Unit> = when {
        p.dueToday > 0 -> "${p.dueToday} на повтор · ~${p.plan.minutesPerDay} хв" to onOpenRepetition
        next != null -> "Розділ ${next.number} · ${next.title}" to { onTrainTopic(next.id) }
        else -> "Усі розділи пройдено. Час для пробних іспитів" to onOpenPlanOverview
    }
    val (subtitle, action) = step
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
            Text("Продовжити план", fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = c.onPrimary)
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
