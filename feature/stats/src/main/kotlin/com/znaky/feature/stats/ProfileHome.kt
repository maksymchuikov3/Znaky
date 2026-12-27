package com.znaky.feature.stats

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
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
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.znaky.core.designsystem.R as DsR
import com.znaky.core.designsystem.component.CloseButton
import com.znaky.core.designsystem.component.Divider
import com.znaky.core.designsystem.component.DayChips
import com.znaky.core.designsystem.component.Group
import com.znaky.core.designsystem.component.HourStepper
import com.znaky.core.designsystem.component.NotificationsBlocked
import com.znaky.core.designsystem.component.rememberNotificationAccess
import com.znaky.core.designsystem.component.reminderTime
import com.znaky.core.designsystem.component.HomeBackdrop
import com.znaky.core.designsystem.component.IconBadge
import com.znaky.core.designsystem.component.IosSwitch
import com.znaky.core.designsystem.component.LinkRow
import com.znaky.core.designsystem.component.LoadingBox
import com.znaky.core.designsystem.component.QuietAction
import com.znaky.core.designsystem.component.StudyAction
import com.znaky.core.designsystem.component.TopBar
import com.znaky.core.designsystem.component.ZSheet
import com.znaky.core.designsystem.hero.HeroScene
import com.znaky.core.designsystem.theme.ZnakyTheme
import com.znaky.core.designsystem.theme.ZnakyType
import com.znaky.core.domain.readiness.ReadinessCalculator
import com.znaky.core.domain.repository.LessonProgress
import com.znaky.core.domain.repository.ThemeMode
import com.znaky.core.model.ExamResult
import com.znaky.core.model.LicenseCategory
import com.znaky.core.model.pluralForm
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

/** Progress of the active course, and the settings behind the gear. */
@Composable
internal fun ProfileScreen(
    onTrainTopic: (String) -> Unit,
    onOpenPlan: () -> Unit,
    onOpenPlanOverview: () -> Unit,
    onOpenRepetition: () -> Unit,
    onOpenTopics: () -> Unit,
    onOpenCourse: () -> Unit,
    onOpenBackup: () -> Unit,
    onMock: () -> Unit,
    onMistakes: () -> Unit,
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
                        else ProgressTab(p, stats, category, onTrainTopic, onOpenPlanOverview, onOpenRepetition, onOpenTopics, onMock, onMistakes)
                    } else {
                        SettingsTab(p, theme, s, viewModel, onOpenPlan, onOpenBackup)
                    }
                }
            }
        }
    }
}

/** The profile's settings as a screen of their own, for the gear on the home screen. */
@Composable
internal fun SettingsScreen(onBack: () -> Unit, onOpenPlan: () -> Unit, onOpenBackup: () -> Unit, viewModel: StatsViewModel = hiltViewModel()) {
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
            item(key = "content") { SettingsTab(p, theme, s, viewModel, onOpenPlan, onOpenBackup) }
        }
    }
}

// ---------------------------------------------------------------- Прогрес

/** Sections of the ПДР. */
private const val PDR_SECTIONS = 34

/** Exam readiness in a ring on the vehicle's scene (Maks, 2026-12-27), the four figures behind it, then the plan and the sections. */
@Composable
internal fun ProgressTab(
    p: ProfileState,
    stats: StatsUiState?,
    category: LicenseCategory,
    onTrainTopic: (String) -> Unit,
    onOpenPlanOverview: () -> Unit,
    onOpenRepetition: () -> Unit,
    onOpenTopics: () -> Unit,
    onMock: () -> Unit,
    onMistakes: () -> Unit,
) {
    val c = ZnakyTheme.colors
    var explain by rememberSaveable { mutableStateOf(false) }
    var history by rememberSaveable { mutableStateOf(false) }
    val readiness = stats?.readiness
    val exams = stats?.recentExams.orEmpty()
    if (explain && readiness?.percent != null) ReadinessSheet(readiness) { explain = false }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        val rated = readiness?.percent != null
        RingCard(
            category, "Готовність до іспиту", readiness?.percent, readiness?.label ?: "—",
            preliminary = readiness?.isPreliminary == true,
            note = if (rated) null else "Після першого пробного іспиту",
            action = if (rated) "Як рахуємо?" else null,
            onAction = { explain = true },
        )
        if (stats != null) NextStep(stats.readiness, stats.mistakes, onMock, onMistakes)
        Group {
            FigureRow("Опрацьовано питань", "${p.answered} із ${p.totalQuestions}", onOpenTopics)
            FigureDivider()
            FigureRow("Точність відповідей", if (p.answered == 0) "—" else "${p.accuracy}%")
            FigureDivider()
            FigureRow("Складено іспитів", readiness?.takeIf { it.examsTaken > 0 }?.let { "${it.examsPassed} із ${it.examsTaken}" } ?: "0",
                if (exams.isEmpty()) null else ({ history = !history }))
            if (history) ExamHistory(exams, stats?.interruptedExams.orEmpty())
            FigureDivider()
            FigureRow("На повторення", "${p.dueToday}", onOpenRepetition)
        }
        val first = p.notStarted.firstOrNull()
        if (p.answered == 0 && first != null) {
            QuietAction("Почати навчання", { onTrainTopic(first.id) }, Modifier.padding(horizontal = 16.dp))
        }
        Group {
            LinkRow(DsR.drawable.ph_calendar_blank, c.success, c.successTint, "План підготовки",
                when (val days = p.daysLeft) {
                    null -> "Обрати дату"
                    0 -> "Іспит сьогодні"
                    else -> "$days ${daysWord(days)}"
                }, onClick = onOpenPlanOverview)
            Divider()
            LinkRow(DsR.drawable.ph_book_open_text, c.purple, c.purpleTint, "Розділи ПДР",
                // 33.1, 33.2… are parts of one section; the bank also numbers a few exam topics after the last section.
                "${(p.strong + p.learning + p.weak + p.notStarted).mapNotNull { it.number.substringBefore('.').toIntOrNull() }.filter { it <= PDR_SECTIONS }.distinct().size}", onClick = onOpenTopics)
        }
    }
}

/** The one thing to do next: mock exams until the rating is no longer preliminary, then the mistakes. */
@Composable
private fun NextStep(r: ReadinessCalculator.Readiness, mistakes: Int, onMock: () -> Unit, onMistakes: () -> Unit) {
    val at = Modifier.padding(horizontal = 16.dp)
    when {
        r.examsTaken < r.examsNeeded -> StudyAction("Пройти пробний іспит · ${r.examsTaken + 1} із ${r.examsNeeded}", onMock, at)
        mistakes > 0 -> StudyAction("Опрацювати $mistakes ${pluralForm(mistakes, "помилку", "помилки", "помилок")}", onMistakes, at)
        else -> StudyAction("Пройти пробний іспит", onMock, at)
    }
}

/** «Як рахуємо?»: what the rating is made of, with the learner's own numbers. */
@Composable
private fun ReadinessSheet(r: ReadinessCalculator.Readiness, onDismiss: () -> Unit) {
    val c = ZnakyTheme.colors
    ZSheet(onDismiss) {
        Column(Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, bottom = 20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Готовність ${r.label}", style = ZnakyType.title2, color = c.textPrimary, modifier = Modifier.weight(1f).semantics { heading() })
                CloseButton(onDismiss, "Закрити", c.surfaceMuted, c.textSecondary)
            }
            ReadinessPart("Пробні іспити", "+${r.examPoints}%", "Середній результат ${(r.examAverage * 100).roundToInt()}% · вага 60%")
            Divider()
            ReadinessPart(
                "Правильні відповіді", "+${r.coveragePoints}%",
                "${r.correctQuestions} із ${r.totalQuestions} питань, ${(r.topicCoverage * 100).roundToInt()}% · вага 40%",
            )
            Divider()
            if (r.isPreliminary) ReadinessPart("Враховано іспитів", "${r.examsTaken} із ${r.examsNeeded}", "Оцінка попередня, доки враховано менше трьох іспитів")
            else ReadinessPart("Враховано іспитів", "${r.examsInAverage}", "До п’яти останніх іспитів")
            Text(
                "Перервані іспити не враховуються. Оцінка є орієнтиром для навчання, а не прогнозом результату іспиту.",
                style = ZnakyType.footnote, color = c.textSecondary, modifier = Modifier.padding(top = 10.dp),
            )
        }
    }
}

@Composable
private fun ReadinessPart(title: String, value: String, note: String) {
    val c = ZnakyTheme.colors
    Column(Modifier.fillMaxWidth().semantics(mergeDescendants = true) { }.padding(vertical = 10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, style = ZnakyType.bodyStrong, color = c.textPrimary, modifier = Modifier.weight(1f))
            Text(value, style = ZnakyType.bodyStrong, color = c.textPrimary)
        }
        Text(note, style = ZnakyType.footnote, color = c.textSecondary)
    }
}

/** The boat course is measured in lessons: it has no questions, no exam and no exam plan. */
@Composable
internal fun BoatProgress(lessons: LessonProgress?, onOpenCourse: () -> Unit) {
    val l = lessons ?: return LoadingBox()
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        val done = (l.share * 100).toInt()
        RingCard(LicenseCategory.BOAT, "Пройдено уроків", done, "$done%", note = "${l.done} із ${l.total}")
        StudyAction("Продовжити курс", onOpenCourse, Modifier.padding(horizontal = 16.dp))
    }
}

/** Text and ring on the darkened part of the picture: the same in both themes. */
private val OnScene = Color.White
private val OnSceneNote = Color(0xFFDFE4F2)
private val OnSceneLink = Color(0xFFC9D6FF)
private val RingFill = Color(0xFFABF1CF)
private val SceneShade = Color(0xFF101633)

/**
 * A ring with [percent] on the scene of the chosen vehicle; null while there is nothing to rate yet. The ring of a
 * [preliminary] rating is dotted.
 * The words stand next to the ring; on a narrow screen or with a large phone font they go under the picture.
 */
@Composable
private fun RingCard(
    category: LicenseCategory,
    title: String,
    percent: Int?,
    label: String,
    preliminary: Boolean = false,
    note: String? = null,
    action: String? = null,
    onAction: () -> Unit = {},
) {
    val c = ZnakyTheme.colors
    val largeFont = LocalDensity.current.fontScale >= 1.3f
    BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal = 16.dp).clip(RoundedCornerShape(24.dp)).background(c.surface)) {
        val under = largeFont || maxWidth < 320.dp
        Column(Modifier.fillMaxWidth()) {
            Box(Modifier.fillMaxWidth().heightIn(min = 158.dp), contentAlignment = Alignment.CenterStart) {
                Box(Modifier.matchParentSize().clearAndSetSemantics { }) {
                    HeroScene(category, c.isDark, description = "", modifier = Modifier.fillMaxSize(), aside = true)
                    Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(
                        (if (under) 0.2f else 0.35f) to SceneShade.copy(alpha = 0.93f),
                        (if (under) 0.4f else 0.62f) to SceneShade.copy(alpha = 0.7f),
                        (if (under) 0.65f else 0.88f) to Color.Transparent,
                    )))
                }
                Row(Modifier.padding(start = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                    ReadinessRing(percent, label, preliminary)
                    if (!under) Column(Modifier.padding(start = 14.dp).width(116.dp)) {
                        RingWords(title, note, action, onAction, OnScene, OnSceneNote, OnSceneLink)
                    }
                }
            }
            if (under) Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = if (action == null) 14.dp else 0.dp)) {
                RingWords(title, note, action, onAction, c.textPrimary, c.textSecondary, c.link)
            }
        }
    }
}

@Composable
private fun RingWords(title: String, note: String?, action: String?, onAction: () -> Unit, main: Color, second: Color, link: Color) {
    Text(title, style = ZnakyType.headline, color = main, modifier = Modifier.semantics { heading() })
    if (note != null) Text(note, style = ZnakyType.footnote, color = second, modifier = Modifier.padding(top = 2.dp))
    if (action != null) Box(
        Modifier.clip(RoundedCornerShape(12.dp)).clickable(role = Role.Button, onClick = onAction).heightIn(min = 48.dp),
        contentAlignment = Alignment.CenterStart,
    ) { Text(action, style = ZnakyType.footnote, color = link) }
}

@Composable
private fun ReadinessRing(percent: Int?, label: String, preliminary: Boolean) {
    val share by animateFloatAsState((percent ?: 0) / 100f, label = "ring")
    Box(
        Modifier.size(92.dp).clearAndSetSemantics {
            contentDescription = when {
                percent == null -> "Оцінки ще немає"
                preliminary -> "Попередньо $percent%"
                else -> "$percent%"
            }
        },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = Stroke(9.dp.toPx(), cap = StrokeCap.Round)
            val dotted = Stroke(stroke.width, cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(0.1f, stroke.width * 1.6f)))
            val at = Offset(stroke.width / 2, stroke.width / 2)
            val arc = Size(size.width - stroke.width, size.height - stroke.width)
            drawArc(OnScene.copy(alpha = 0.25f), 0f, 360f, false, at, arc, style = stroke)
            if (share > 0f) drawArc(RingFill, -90f, 360f * share, false, at, arc, style = if (preliminary) dotted else stroke)
        }
        // Sized in dp: the number has to stay inside the ring with any phone font.
        val size = with(LocalDensity.current) { (if (label.length > 4) 18.dp else if (label.length > 3) 20.dp else 23.dp).toSp() }
        Text(label, style = ZnakyType.title.copy(fontSize = size, lineHeight = size), color = OnScene)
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
            if (large && value.isNotEmpty()) Text(value, style = ZnakyType.bodyStrong, color = c.link)
        }
        if (!large) Text(value, style = ZnakyType.bodyStrong, color = c.link)
    }
}

@Composable
private fun FigureDivider() {
    HorizontalDivider(Modifier.padding(horizontal = 16.dp), thickness = 1.dp, color = ZnakyTheme.colors.separator)
}

@Composable
private fun ExamHistory(exams: List<ExamResult>, interrupted: Set<Long>) {
    val c = ZnakyTheme.colors
    Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        exams.sortedByDescending { it.finishedAtMillis }.forEach { exam ->
            Column {
                Text(SimpleDateFormat("dd.MM · HH:mm", Locale.ROOT).format(Date(exam.finishedAtMillis)), style = ZnakyType.footnote, color = c.textSecondary)
                Text((if (exam.startedAtMillis in interrupted) "Перервано, не враховано" else if (exam.passed) "Складено" else "Не складено") + " · ${exam.correctAnswers} із ${exam.totalQuestions}",
                    style = ZnakyType.footnote, color = if (exam.passed) c.success else c.textPrimary)
            }
        }
    }
}

// ---------------------------------------------------------------- Налаштування

@Composable
private fun SettingsTab(p: ProfileState, theme: ThemeMode, s: ProfileSettings, vm: StatsViewModel, onOpenPlan: () -> Unit, onOpenBackup: () -> Unit) {
    val c = ZnakyTheme.colors
    val access = rememberNotificationAccess()
    // Refused just now: nothing is switched on, but the way to the phone's settings has to be there.
    var refused by rememberSaveable { mutableStateOf(false) }
    val blocked = !access.allowed
    fun switch(on: Boolean, save: () -> Unit) {
        if (!on) save() else access.request { ok -> refused = !ok; if (ok) save() }
    }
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
        if (blocked && (refused || s.reminderHour != null || s.eveningReview)) {
            NotificationsBlocked(access::openSettings, Modifier.padding(horizontal = 16.dp))
        }
        Group {
            val hour = s.reminderHour?.takeIf { !blocked }
            SwitchRow(
                DsR.drawable.ph_bell, c.link, c.primaryTint, "Нагадування",
                if (hour == null) "Вимкнено" else reminderTime(s.reminderDays, hour).replaceFirstChar { it.uppercase() },
                checked = hour != null,
            ) { on -> switch(on) { vm.setReminderHour(if (on) s.reminderHour ?: 19 else null) } }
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
                SwitchRow(DsR.drawable.ph_arrows_clockwise, c.sand, c.sandTint, "Вечірнє повторення", "О 20:00, якщо є помилки", s.eveningReview && !blocked) { on -> switch(on) { vm.setEveningReview(on) } }
            }
        }
        DataSettings(onOpenBackup)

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

// ---------------------------------------------------------------- shared bits

@Composable
internal fun Label(text: String) {
    Text(
        text.uppercase(),
        style = ZnakyType.footnote,
        color = ZnakyTheme.colors.textTertiary,
        modifier = Modifier.padding(start = 22.dp, end = 22.dp, top = 10.dp).semantics { heading() },
    )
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
