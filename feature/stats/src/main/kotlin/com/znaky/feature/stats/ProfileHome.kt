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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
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
import com.znaky.core.designsystem.component.TopBar
import com.znaky.core.designsystem.hero.HeroScene
import com.znaky.core.designsystem.theme.ZnakyTheme
import com.znaky.core.designsystem.theme.ZnakyType
import com.znaky.core.domain.repository.LessonProgress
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
    onQuickReview: () -> Unit,
    onOpenCourse: () -> Unit,
    viewModel: StatsViewModel = hiltViewModel(),
) {
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val stats by viewModel.state.collectAsStateWithLifecycle()
    val theme by viewModel.themeMode.collectAsStateWithLifecycle()
    val settings by viewModel.profileSettings.collectAsStateWithLifecycle()
    val lessons by viewModel.boatLessons.collectAsStateWithLifecycle()
    val p = profile ?: return LoadingBox()
    val s = settings ?: return LoadingBox()
    val category = s.category
    val c = ZnakyTheme.colors
    var tab by rememberSaveable { mutableIntStateOf(0) }
    androidx.activity.compose.BackHandler(enabled = tab == 1) { tab = 0 }
    Box(Modifier.fillMaxSize()) {
        HomeBackdrop.Draw(Modifier.matchParentSize())
        LazyColumn(
            Modifier.fillMaxSize().statusBarsPadding(),
            contentPadding = PaddingValues(bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "title") {
                Row(Modifier.padding(horizontal = 20.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(if (tab == 0) "Профіль" else "Налаштування", style = ZnakyType.largeTitle,
                        color = c.textPrimary, modifier = Modifier.weight(1f).semantics { heading() })
                    Icon(painterResource(if (tab == 0) DsR.drawable.ph_gear_six else DsR.drawable.ph_chart_bar),
                        if (tab == 0) "Налаштування" else "Прогрес", tint = c.link,
                        modifier = Modifier.size(48.dp).clip(CircleShape).background(c.surface)
                            .clickable(role = Role.Button) { tab = 1 - tab }.padding(12.dp))
                }
            }
            item(key = "content") {
                Crossfade(tab, label = "profileTab") { t ->
                    if (t == 0) {
                        if (category.isWater) BoatProgress(lessons, onOpenCourse)
                        else ProgressTab(p, stats, category, onTrainTopic, onOpenPlan, onOpenPlanOverview, onOpenRepetition, onOpenTopics, onQuickReview)
                    } else {
                        SettingsTab(p, theme, s, viewModel, onOpenPlan)
                    }
                }
            }
        }
    }
}

/** The profile's settings as a screen of their own, for the gear on the home screen. */
@Composable
internal fun SettingsScreen(onBack: () -> Unit, onOpenPlan: () -> Unit, viewModel: StatsViewModel = hiltViewModel()) {
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val theme by viewModel.themeMode.collectAsStateWithLifecycle()
    val settings by viewModel.profileSettings.collectAsStateWithLifecycle()
    val p = profile ?: return LoadingBox()
    val s = settings ?: return LoadingBox()
    Box(Modifier.fillMaxSize()) {
        HomeBackdrop.Draw(Modifier.matchParentSize())
        LazyColumn(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding(),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "bar") { TopBar(onBack = onBack, backLabel = "Головна") }
            item(key = "title") {
                Text("Налаштування", style = ZnakyType.largeTitle, color = ZnakyTheme.colors.textPrimary,
                    modifier = Modifier.padding(horizontal = 20.dp).semantics { heading() })
            }
            item(key = "content") { SettingsTab(p, theme, s, viewModel, onOpenPlan) }
        }
    }
}

// ---------------------------------------------------------------- Прогрес

/** The boat course is measured in lessons: it has no questions, no exam and no exam plan. */
@Composable
private fun BoatProgress(lessons: LessonProgress?, onOpenCourse: () -> Unit) {
    val c = ZnakyTheme.colors
    val l = lessons ?: return LoadingBox()
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp).clip(RoundedCornerShape(24.dp)).background(c.surface).padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        HeroScene(LicenseCategory.BOAT, c.isDark, "", Modifier.fillMaxWidth().aspectRatio(2.65f).clip(RoundedCornerShape(18.dp)).clearAndSetSemantics { })
        Column(Modifier.padding(horizontal = 6.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Курс судноводія", style = ZnakyType.headline, color = c.textPrimary)
            Text("Пройдено ${l.done} з ${l.total} уроків", style = ZnakyType.subhead, color = c.textSecondary)
            LinearBar(l.share, Modifier.fillMaxWidth(), color = c.primary)
        }
        StudyAction("Продовжити курс", onOpenCourse)
    }
}

@Composable
private fun ProgressTab(
    p: ProfileState,
    stats: StatsUiState?,
    category: LicenseCategory?,
    onTrainTopic: (String) -> Unit,
    onOpenPlan: () -> Unit,
    onOpenPlanOverview: () -> Unit,
    onOpenRepetition: () -> Unit,
    onOpenTopics: () -> Unit,
    onQuickReview: () -> Unit,
) {
    val c = ZnakyTheme.colors
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        StudySummary(p, stats, category, onOpenPlan)
        Text("Сьогодні", style = ZnakyType.headline, color = c.textPrimary, modifier = Modifier.padding(horizontal = 16.dp).semantics { heading() })
        NextStep(p, onTrainTopic, onOpenPlanOverview, onOpenRepetition, onQuickReview)
        stats?.let { state ->
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Мій тиждень", style = ZnakyType.headline, color = c.textPrimary, modifier = Modifier.weight(1f))
                Text("${state.week.count { it.active }} із 7 днів", style = ZnakyType.footnote, color = c.textSecondary)
            }
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                state.week.forEachIndexed { i, day ->
                    val name = WeekdaysShort[i]
                    Box(Modifier.weight(1f).padding(horizontal = 2.dp), contentAlignment = Alignment.Center) {
                        Box(Modifier.size(36.dp).clip(CircleShape)
                            .background(if (day.active) c.successTint else c.surfaceMuted)
                            .semantics { contentDescription = name + (if (day.active) ", було заняття" else ", без заняття") + if (day.isToday) ", сьогодні" else "" },
                            contentAlignment = Alignment.Center) {
                            Text(name, style = ZnakyType.caption, color = if (day.active) c.success else c.textPrimary,
                                fontWeight = if (day.isToday) FontWeight.Black else FontWeight.Medium)
                        }
                    }
                }
            }
        }
        var history by rememberSaveable { mutableStateOf(false) }
        Group {
            LinkRow(DsR.drawable.ph_chart_bar, c.link, c.primaryTint, "Результати іспитів",
                if (p.examsTaken > 0) "${p.examsPassed} із ${p.examsTaken}" else "") { history = !history }
            if (history) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(if (p.examsTaken == 0) "Поки немає завершених іспитів" else "Складено ${p.examsPassed} із ${p.examsTaken}",
                    style = ZnakyType.bodyStrong, color = c.textPrimary)
                stats?.recentExams?.sortedByDescending { it.finishedAtMillis }?.forEach { exam ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(java.text.SimpleDateFormat("dd.MM · HH:mm", java.util.Locale.ROOT).format(java.util.Date(exam.finishedAtMillis)),
                            style = ZnakyType.footnote, color = c.textSecondary, modifier = Modifier.weight(1f))
                        Text((if (exam.passed) "Складено" else "Не складено") + " · ${exam.correctAnswers}/${exam.totalQuestions}",
                            style = ZnakyType.footnote, color = if (exam.passed) c.success else c.textPrimary)
                    }
                }
            }
            }
            Divider()
            LinkRow(DsR.drawable.ph_calendar_blank, c.success, c.successTint, "План підготовки",
                if (p.daysLeft == null) "Обрати дату" else "", onOpenPlanOverview)
            Divider()
            LinkRow(DsR.drawable.ph_book_open_text, c.purple, c.purpleTint, "Розділи ПДР",
                "${p.strong.size + p.learning.size + p.weak.size + p.notStarted.size}", onOpenTopics)
        }
        if (p.streak > 0) Text("Серія · ${p.streak} ${daysWord(p.streak)} поспіль", style = ZnakyType.footnote,
            color = c.textSecondary, modifier = Modifier.padding(horizontal = 18.dp))
        val practice = (p.weak.sortedBy { it.completion } + p.learning.sortedBy { it.completion }).take(3)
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


    }
}

@Composable
private fun StudySummary(p: ProfileState, stats: StatsUiState?, category: LicenseCategory?, onOpenPlan: () -> Unit) {
    val c = ZnakyTheme.colors
    var explain by rememberSaveable { mutableStateOf(false) }
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp).clip(RoundedCornerShape(24.dp))
             .background(c.surface),
    ) {
        Box(Modifier.fillMaxWidth().aspectRatio(2.65f)
            .clickable(role = Role.Button, onClickLabel = "Обрати дату іспиту", onClick = onOpenPlan),
            contentAlignment = Alignment.CenterStart) {
            com.znaky.core.designsystem.hero.HeroScene(
                category = category ?: LicenseCategory.B, dark = c.isDark,
                description = "Готовність до іспиту", modifier = Modifier.matchParentSize(), forPlan = true,
            )
            Box(Modifier.matchParentSize().background(androidx.compose.ui.graphics.Brush.horizontalGradient(
                listOf(Color(0xED101633), Color(0xAD101633), Color.Transparent, Color.Transparent))))
            val score = stats?.readiness?.score
            val progress by androidx.compose.animation.core.animateFloatAsState((score ?: 0) / 100f, label = "readiness")
            val track = Color.White.copy(alpha = 0.25f)
            val active = Color(0xFFABF1CF)
            Box(Modifier.padding(start = 12.dp).size(96.dp), contentAlignment = Alignment.Center) {
                androidx.compose.foundation.Canvas(Modifier.size(86.dp)) {
                    val stroke = androidx.compose.ui.graphics.drawscope.Stroke(width = 8.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
                    drawArc(track, 140f, 260f, false, style = stroke)
                    if (progress > 0f) drawArc(active, 140f, 260f * progress, false, style = stroke)
                }
                Text(score?.let { "$it%" } ?: "—", style = ZnakyType.title2, color = Color.White)
            }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1.45f).clickable(role = Role.Button, onClick = onOpenPlan).padding(vertical = 6.dp)) {
                Text("Готовність", style = ZnakyType.headline, color = c.textPrimary)
                Text(when (val days = p.daysLeft) {
                    null -> "Обрати дату іспиту"
                    0 -> "Іспит сьогодні"
                    else -> "До іспиту $days ${daysWord(days)}"
                }, style = ZnakyType.subhead, color = c.textPrimary)
            }
            Text(if (explain) "Згорнути" else "Як рахуємо?", style = ZnakyType.footnote, color = c.link,
                modifier = Modifier.weight(1f, fill = false).heightIn(min = 48.dp)
                    .clickable(role = Role.Button) { explain = !explain }.padding(vertical = 14.dp))
        }
        if (explain) Text("60% оцінки дають результати останніх п’яти пробних іспитів або всіх, якщо їх менше. 40% — охоплення бази питань. Це орієнтир для навчання.",
            style = ZnakyType.subhead, color = c.textSecondary, modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp))
    }
}

internal fun quickLabel(due: Int): String = if (due >= 10) "Повторити 10 питань" else "Почати повторення"

/** One clear next step: what is due first, otherwise the first section not yet started. */
@Composable
private fun NextStep(p: ProfileState, onTrainTopic: (String) -> Unit, onOpenPlanOverview: () -> Unit, onOpenRepetition: () -> Unit, onQuickReview: () -> Unit) {
    val c = ZnakyTheme.colors
    val next = p.notStarted.firstOrNull() ?: p.weak.firstOrNull() ?: p.learning.firstOrNull()
    val step: Pair<String, () -> Unit> = when {
        p.todayKind == PlanDayKind.EXAM -> "Іспит сьогодні" to onOpenPlanOverview
        p.todayKind == PlanDayKind.REST -> "Сьогодні заплановано відпочинок" to onOpenPlanOverview
        p.dueToday > 0 && p.todayKind != PlanDayKind.MOCK -> "У черзі · ${p.dueToday}" to onQuickReview
        p.todayKind == PlanDayKind.MOCK -> "У плані пробний іспит" to onOpenPlanOverview
        p.newToday >= p.newTarget -> "Денну ціль виконано" to onOpenPlanOverview
        next != null -> "Розділ ${next.number} · ${next.title}" to { onTrainTopic(next.id) }
        else -> "Усі розділи пройдено. Час для пробних іспитів" to onOpenPlanOverview
    }
    val (subtitle, action) = step
    val title = when {
        action === onOpenPlanOverview -> "Відкрити план"
        action === onQuickReview -> quickLabel(p.dueToday)
        else -> "Продовжити навчання"
    }
    Group {
        LinkRow(DsR.drawable.ph_arrows_clockwise, c.sand, c.sandTint, "На повторення",
            value = "${p.dueToday}", onClick = onOpenRepetition)
        Divider()
        LinkRow(DsR.drawable.ph_check, c.success, c.successTint, "Нові питання",
            value = "${p.newToday} із ${p.newTarget}", onClick = onOpenPlanOverview)
    }
    if (action === onQuickReview) {
        StudyAction(title, onQuickReview, Modifier.padding(horizontal = 16.dp))
        return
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
private fun SettingsTab(p: ProfileState, theme: ThemeMode, s: ProfileSettings, vm: StatsViewModel, onOpenPlan: () -> Unit) {
    val c = ZnakyTheme.colors
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    val water = s.category.isWater
    var choosing by rememberSaveable { mutableStateOf(false) }
    if (choosing) VehicleSheet(s.category.vehicle, onSave = { vm.setCategory(it.category); choosing = false }, onDismiss = { choosing = false })
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Label("Навчання")
        Group {
            VehicleRow(s.category.vehicle) { choosing = true }
            if (!water) {
                Divider()
                LinkRow(
                    DsR.drawable.ph_calendar_blank, c.red, c.redTint, "Дата іспиту і план",
                    value = p.examDate?.let { "${it.dayOfMonth} ${MonthsGen[it.monthValue - 1]}" } ?: "Не вибрано",
                    onClick = onOpenPlan,
                )
            }
        }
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
            if (!water) {
                Divider()
                SwitchRow(DsR.drawable.ph_calendar_check, c.purple, c.purpleTint, "За 3 дні до іспиту", "Нагадаємо пройти пробний іспит", s.examAlert, vm::setExamAlert)
                Divider()
                SwitchRow(DsR.drawable.ph_arrows_clockwise, c.sand, c.sandTint, "Вечірнє повторення", "О 20:00, якщо є помилки", s.eveningReview) { on ->
                    if (on && Build.VERSION.SDK_INT >= 33) permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                    vm.setEveningReview(on)
                }
            }
        }

        if (!water) Text(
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
        Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(role = Role.Button, onClick = onClick).padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconBadge(icon, fg, bg)
        Spacer(Modifier.width(14.dp))
        // A large phone font leaves no room for both on one line: the value goes under the title.
        val large = LocalDensity.current.fontScale >= 1.3f
        Column(Modifier.weight(1f)) {
            Text(title, style = ZnakyType.bodyStrong, color = c.textPrimary)
            if (large) Text(value, style = ZnakyType.callout, color = c.textSecondary)
        }
        if (!large) Text(value, style = ZnakyType.callout, color = c.textSecondary, maxLines = 1)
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
