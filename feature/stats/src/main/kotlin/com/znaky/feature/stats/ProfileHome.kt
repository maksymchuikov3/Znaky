package com.znaky.feature.stats

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.znaky.core.designsystem.R as DsR
import com.znaky.core.designsystem.component.HomeBackdrop
import com.znaky.core.designsystem.component.LoadingBox
import com.znaky.core.designsystem.component.TopBar
import com.znaky.core.designsystem.theme.ZnakyTheme
import com.znaky.core.designsystem.theme.ZnakyType
import com.znaky.core.domain.repository.LessonProgress
import com.znaky.core.domain.repository.ThemeMode
import com.znaky.core.model.ExamResult
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Progress of the active course, and the settings behind the gear. */
@Composable
internal fun ProfileScreen(
    onTrainTopic: (String) -> Unit,
    onOpenPlan: () -> Unit,
    onOpenPlanOverview: () -> Unit,
    onOpenRepetition: () -> Unit,
    onOpenTopics: () -> Unit,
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
                    Column(Modifier.weight(1f)) {
                        Text(if (tab == 0) "Профіль" else "Налаштування", style = ZnakyType.largeTitle,
                            color = c.textPrimary, modifier = Modifier.semantics { heading() })
                        if (tab == 0) Text("${category.vehicle.label} · ${category.vehicle.categories}", style = ZnakyType.footnote, color = c.textSecondary)
                    }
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
                        else ProgressTab(p, stats, onTrainTopic, onOpenPlanOverview, onOpenRepetition, onOpenTopics)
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

/** Sections of the ПДР. */
private const val PDR_SECTIONS = 34

internal fun quickLabel(due: Int): String = if (due >= 10) "Повторити 10 питань" else "Почати повторення"

/** Exam readiness on a speedometer, the four figures behind it, then the plan and the sections (Maks, 2026-12-26). */
@Composable
internal fun ProgressTab(
    p: ProfileState,
    stats: StatsUiState?,
    onTrainTopic: (String) -> Unit,
    onOpenPlanOverview: () -> Unit,
    onOpenRepetition: () -> Unit,
    onOpenTopics: () -> Unit,
) {
    val c = ZnakyTheme.colors
    var explain by rememberSaveable { mutableStateOf(false) }
    var history by rememberSaveable { mutableStateOf(false) }
    // Before the first mock exam the score would only repeat the share of learned questions.
    val score = stats?.readiness?.score?.takeIf { p.examsTaken > 0 }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        GaugeCard("Готовність до іспиту", score) {
            if (p.examsTaken == 0) {
                Text("Оцінка з’явиться після першого пробного іспиту", style = ZnakyType.subhead, color = c.textSecondary, textAlign = TextAlign.Center)
            } else {
                Text(if (explain) "Згорнути" else "Як рахуємо?", style = ZnakyType.footnote, color = c.link,
                    modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable(role = Role.Button) { explain = !explain }
                        .heightIn(min = 48.dp).padding(horizontal = 16.dp, vertical = 14.dp))
                if (explain) Text(
                    "60% оцінки дають результати останніх п’яти пробних іспитів або всіх, якщо їх менше. " +
                        "40% — частка питань, на які востаннє дано правильну відповідь. Це орієнтир для навчання, а не прогноз результату.",
                    style = ZnakyType.subhead, color = c.textSecondary,
                )
            }
        }
        Group {
            FigureRow("Опрацьовано питань", "${p.answered} із ${p.totalQuestions}", onOpenTopics)
            FigureDivider()
            FigureRow("Точність відповідей", if (p.answered == 0) "—" else "${p.accuracy}%")
            FigureDivider()
            FigureRow("Складено іспитів", if (p.examsTaken == 0) "0" else "${p.examsPassed} із ${p.examsTaken}",
                if (p.examsTaken == 0) null else ({ history = !history }))
            if (history) ExamHistory(stats?.recentExams.orEmpty())
            FigureDivider()
            FigureRow("На повторення", "${p.dueToday}", onOpenRepetition)
        }
        val first = p.notStarted.firstOrNull()
        if (p.answered == 0 && first != null) {
            StudyAction("Почати навчання", { onTrainTopic(first.id) }, Modifier.padding(horizontal = 16.dp))
        }
        Group {
            LinkRow(DsR.drawable.ph_calendar_blank, c.success, c.successTint, "План підготовки",
                when (val days = p.daysLeft) {
                    null -> "Обрати дату"
                    0 -> "Іспит сьогодні"
                    else -> "$days ${daysWord(days)}"
                }, onOpenPlanOverview)
            Divider()
            LinkRow(DsR.drawable.ph_book_open_text, c.purple, c.purpleTint, "Розділи ПДР",
                // 33.1, 33.2… are parts of one section; the bank also numbers a few exam topics after the last section.
                "${(p.strong + p.learning + p.weak + p.notStarted).mapNotNull { it.number.substringBefore('.').toIntOrNull() }.filter { it <= PDR_SECTIONS }.distinct().size}", onOpenTopics)
        }
    }
}

/** The boat course is measured in lessons: it has no questions, no exam and no exam plan. */
@Composable
internal fun BoatProgress(lessons: LessonProgress?, onOpenCourse: () -> Unit) {
    val l = lessons ?: return LoadingBox()
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        GaugeCard("Курс судноводія", (l.share * 100).toInt()) {
            Text("Пройдено ${l.done} із ${l.total} уроків", style = ZnakyType.headline, color = ZnakyTheme.colors.textPrimary, textAlign = TextAlign.Center)
        }
        StudyAction("Продовжити курс", onOpenCourse, Modifier.padding(horizontal = 16.dp))
    }
}

/** A half-circle speedometer; [percent] is null while there is nothing to rate yet. */
@Composable
private fun GaugeCard(title: String, percent: Int?, below: @Composable () -> Unit) {
    val c = ZnakyTheme.colors
    val fill = if (c.isDark) Color(0xFF5BBF92) else Color(0xFF4DB384)
    // The separator colour is lost on a dark card.
    val track = if (c.isDark) c.textTertiary.copy(alpha = 0.35f) else c.separator
    val share by animateFloatAsState((percent ?: 0) / 100f, label = "gauge")
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp).clip(RoundedCornerShape(24.dp)).background(c.surface).padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(title, style = ZnakyType.headline, color = c.textPrimary, textAlign = TextAlign.Center, modifier = Modifier.semantics { heading() })
        Box(
            Modifier.width(176.dp).clearAndSetSemantics { contentDescription = percent?.let { "$it%" } ?: "Оцінки ще немає" },
            contentAlignment = Alignment.BottomCenter,
        ) {
            Canvas(Modifier.fillMaxWidth().height(96.dp)) {
                val stroke = Stroke(13.dp.toPx(), cap = StrokeCap.Round)
                val inset = stroke.width / 2
                val arc = Size(size.width - stroke.width, size.width - stroke.width)
                drawArc(track, 180f, 180f, false, Offset(inset, inset), arc, style = stroke)
                if (share > 0f) drawArc(fill, 180f, 180f * share, false, Offset(inset, inset), arc, style = stroke)
            }
            // Sized in dp: the number has to stay inside the arc with any phone font.
            val size = with(LocalDensity.current) { 36.dp.toSp() }
            Text(percent?.let { "$it%" } ?: "—", style = ZnakyType.title.copy(fontSize = size, lineHeight = size), color = c.textPrimary)
        }
        below()
    }
}

/** One figure; with a large phone font the value goes under its name. */
@Composable
private fun FigureRow(title: String, value: String, onClick: (() -> Unit)? = null) {
    val c = ZnakyTheme.colors
    val large = LocalDensity.current.fontScale >= 1.3f
    Row(
        Modifier.fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier.semantics(mergeDescendants = true) { })
            .heightIn(min = 48.dp).padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = ZnakyType.callout, color = c.textPrimary)
            if (large) Text(value, style = ZnakyType.bodyStrong, color = c.link)
        }
        if (!large) Text(value, style = ZnakyType.bodyStrong, color = c.link)
    }
}

@Composable
private fun FigureDivider() {
    HorizontalDivider(Modifier.padding(horizontal = 16.dp), thickness = 1.dp, color = ZnakyTheme.colors.separator)
}

@Composable
private fun ExamHistory(exams: List<ExamResult>) {
    val c = ZnakyTheme.colors
    Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        exams.sortedByDescending { it.finishedAtMillis }.forEach { exam ->
            Column {
                Text(SimpleDateFormat("dd.MM · HH:mm", Locale.ROOT).format(Date(exam.finishedAtMillis)), style = ZnakyType.footnote, color = c.textSecondary)
                Text((if (exam.passed) "Складено" else "Не складено") + " · ${exam.correctAnswers} із ${exam.totalQuestions}",
                    style = ZnakyType.footnote, color = if (exam.passed) c.success else c.textPrimary)
            }
        }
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
            textAlign = TextAlign.Center,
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
            Text("${"%02d".format(hour)}:00", style = ZnakyType.bodyStrong, color = c.textPrimary, modifier = Modifier.width(64.dp), textAlign = TextAlign.Center)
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
