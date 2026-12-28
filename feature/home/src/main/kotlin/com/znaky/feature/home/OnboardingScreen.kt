package com.znaky.feature.home

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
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
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.znaky.core.designsystem.R as DsR
import com.znaky.core.designsystem.component.AppName
import com.znaky.core.designsystem.component.NotificationsBlocked
import com.znaky.core.designsystem.component.PolicySheet
import com.znaky.core.designsystem.component.ZButton
import com.znaky.core.designsystem.component.appNameAccent
import com.znaky.core.designsystem.component.cellText
import com.znaky.core.designsystem.component.clockTime
import com.znaky.core.designsystem.component.rememberNotificationAccess
import com.znaky.core.designsystem.hero.COCKPIT_MIRROR_H
import com.znaky.core.designsystem.hero.COCKPIT_W
import com.znaky.core.designsystem.hero.CockpitScene
import com.znaky.core.designsystem.theme.ZnakyTheme
import com.znaky.core.designsystem.theme.ZnakyType
import com.znaky.core.domain.reminder.studyReminder
import com.znaky.core.domain.repository.DEFAULT_REMINDER_AT
import com.znaky.core.domain.repository.StudyPlan
import com.znaky.core.domain.repository.WEEKDAYS_MASK
import com.znaky.core.model.Vehicle
import com.znaky.core.model.pluralForm
import kotlinx.serialization.Serializable
import java.time.LocalDate

/** First launch: the vehicle, the plan for the road, the reminder. */
@Serializable
data object OnboardingRoute

fun NavGraphBuilder.onboardingScreen(onDone: () -> Unit, onRestore: () -> Unit = {}) {
    composable<OnboardingRoute> {
        val viewModel: OnboardingViewModel = hiltViewModel()
        val vehicle by viewModel.vehicle.collectAsStateWithLifecycle()
        val step by viewModel.step.collectAsStateWithLifecycle()
        val finished by viewModel.finished.collectAsStateWithLifecycle()
        LaunchedEffect(finished) { if (finished) onDone() }
        BackHandler(enabled = step != OnboardingStep.VEHICLE, onBack = viewModel::back)
        OnboardingScreen(vehicle, viewModel::select, viewModel::start, onRestore, step, viewModel::back, viewModel::plan, viewModel::finish)
    }
}

/** The scene runs this far under the sheet, so it shows behind the sheet's round corners. */
private val SheetOverlap = 30.dp

/** Minutes a day; any other number is in the settings of the plan. */
private val MinuteChoices = listOf(15, 25, 30, 45)

/** The button names what it confirms. */
private val Vehicle.start: String
    get() = when (this) {
        Vehicle.CAR -> "Почати з категорії\u00A0B"
        Vehicle.MOTO -> "Почати з категорії\u00A0A"
        Vehicle.BOAT -> "Почати курс для човна"
    }

private val Vehicle.icon: Int
    get() = when (this) {
        Vehicle.CAR -> DsR.drawable.ph_car_profile
        Vehicle.MOTO -> DsR.drawable.ph_motorcycle
        Vehicle.BOAT -> DsR.drawable.ph_boat
    }

/**
 * «За кермом» (Maks, 2026-12-28): the road from the driver's seat of the chosen vehicle on top, a sheet with the
 * step below. The buttons stay in place, the rest of the sheet scrolls when it has to.
 */
@Composable
internal fun OnboardingScreen(
    vehicle: Vehicle,
    onSelect: (Vehicle) -> Unit,
    onStart: () -> Unit,
    onRestore: () -> Unit = {},
    step: OnboardingStep = OnboardingStep.VEHICLE,
    onBack: () -> Unit = {},
    onPlan: (LocalDate?, Int) -> Unit = { _, _ -> },
    onFinish: (reminderAt: Int?, days: Int) -> Unit = { _, _ -> },
    today: LocalDate = LocalDate.now(),
) {
    val c = ZnakyTheme.colors
    // Here and not in the steps: the card in the scene shows them too, and going back keeps them.
    var picked by rememberSaveable { mutableLongStateOf(today.plusMonths(1).toEpochDay()) }
    var minutes by rememberSaveable { mutableIntStateOf(StudyPlan().minutesPerDay) }
    var at by rememberSaveable { mutableIntStateOf(DEFAULT_REMINDER_AT) }
    var days by rememberSaveable { mutableIntStateOf(WEEKDAYS_MASK) }
    var showPolicy by rememberSaveable { mutableStateOf(false) }
    BoxWithConstraints(Modifier.fillMaxSize().background(c.surface)) {
        val sheetMax = maxHeight * 0.78f
        // Negative spacing: the sheet covers the bottom of the scene.
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(-SheetOverlap)) {
            BoxWithConstraints(Modifier.fillMaxWidth().weight(1f)) {
                val unit = maxWidth / COCKPIT_W
                // The name goes under the car's mirror when the picture is high enough for both.
                val nameTop = if (maxHeight / unit >= COCKPIT_MIRROR_H) unit * 94f else 10.dp
                Crossfade(vehicle, animationSpec = tween(350), label = "scene") { v ->
                    CockpitScene(v, c.isDark, Modifier.fillMaxSize())
                }
                if (step != OnboardingStep.VEHICLE) {
                    BackCircle(onBack)
                    // Under the back button and the car's mirror; a low picture or large letters leave no room for it.
                    val cardTop = if (maxHeight / unit >= COCKPIT_MIRROR_H) max(unit * 94f, 72.dp) else 72.dp
                    if (maxHeight >= 200.dp && LocalDensity.current.fontScale < 1.3f) {
                        val place = Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = cardTop, start = 18.dp, end = 18.dp)
                        if (step == OnboardingStep.PLAN) {
                            SceneCard(DsR.drawable.ph_calendar_check, daysLeft((picked - today.toEpochDay()).toInt()), "Заняття по $minutes хв на день", place)
                        } else {
                            val words = studyReminder(water = !vehicle.roadRules)
                            // Without the closing emoji: next to the time it would wrap to a line of its own.
                            SceneCard(DsR.drawable.ph_bell, words.title.removeSuffix(" 🚦"), words.text, place, note = clockTime(at))
                        }
                    }
                } else {
                    AppName(
                        style = ZnakyType.largeTitle.copy(fontSize = 40.sp, lineHeight = 46.sp, textAlign = TextAlign.Center),
                        color = if (c.isDark) Color.White else Color(0xFF24344F),
                        accent = appNameAccent(c.isDark),
                        modifier = Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = nameTop, start = 30.dp, end = 30.dp).semantics { heading() },
                    )
                }
            }
            Column(
                Modifier
                    .fillMaxWidth()
                    .heightIn(max = sheetMax)
                    .clip(RoundedCornerShape(topStart = SheetOverlap, topEnd = SheetOverlap))
                    .background(c.surface)
                    .navigationBarsPadding()
                    .padding(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                StepMarks(vehicle.steps.indexOf(step), vehicle.steps.size)
                if (step == OnboardingStep.PLAN) {
                    PlanStep(today, LocalDate.ofEpochDay(picked), minutes, { picked = it.toEpochDay() }, { minutes = it }) { onPlan(it, minutes) }
                } else if (step == OnboardingStep.REMINDER) {
                    ReminderStep(at, days, { at = it }, { days = it }, onFinish)
                } else {
                    Column(
                        Modifier.widthIn(max = 480.dp).weight(1f, fill = false).verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) { Choice(vehicle, onSelect) }
                    ZButton(vehicle.start, onStart, Modifier.widthIn(max = 480.dp).fillMaxWidth())
                    RestoreLink(onRestore)
                    PolicyLine { showPolicy = true }
                }
            }
        }
    }
    if (showPolicy) PolicySheet(onDismiss = { showPolicy = false })
}

/** «План підготовки»: the button names the date, «Без дати» saves none. Home offers the date later. */
@Composable
private fun ColumnScope.PlanStep(today: LocalDate, date: LocalDate, minutes: Int, onDate: (LocalDate) -> Unit, onMinutes: (Int) -> Unit, onPlan: (LocalDate?) -> Unit) {
    StepFields("План підготовки") {
        FieldLabel("Дата іспиту")
        DateWheels(date, today, onDate)
        FieldLabel("Час на день", Modifier.padding(top = 4.dp))
        Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            MinuteChoices.forEach { m -> MinutesChip(m, m == minutes, Modifier.weight(1f)) { onMinutes(m) } }
        }
    }
    ZButton("Обрати ${date.dayMonth()}", { onPlan(date) }, Modifier.widthIn(max = 480.dp).fillMaxWidth())
    TextAction("Без дати") { onPlan(null) }
}

/** «Нагадування»: the system is asked for its permission only by the button that turns the reminder on. */
@Composable
private fun ColumnScope.ReminderStep(at: Int, days: Int, onTime: (Int) -> Unit, onDays: (Int) -> Unit, onFinish: (Int?, Int) -> Unit) {
    val access = rememberNotificationAccess()
    var refused by rememberSaveable { mutableStateOf(false) }
    StepFields("Нагадування") {
        if (refused && !access.allowed) NotificationsBlocked(access::openSettings)
        ReminderFields(at, days, onTime, onDays)
    }
    ZButton(
        reminderAction(days, at),
        { access.request { ok -> if (ok) onFinish(at, days) else refused = true } },
        Modifier.widthIn(max = 480.dp).fillMaxWidth(),
    )
    TextAction("Не зараз") { onFinish(null, days) }
}

/** The title and the fields of a step; they scroll when the sheet is too low for them. */
@Composable
private fun ColumnScope.StepFields(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.widthIn(max = 480.dp).weight(1f, fill = false).verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            title, style = ZnakyType.title, color = ZnakyTheme.colors.textPrimary, textAlign = TextAlign.Center,
            modifier = Modifier.padding(bottom = 4.dp).semantics { heading() },
        )
        content()
        Spacer(Modifier.height(4.dp))
    }
}

@Composable
private fun FieldLabel(text: String, modifier: Modifier = Modifier) {
    Text(text, style = ZnakyType.subhead, color = ZnakyTheme.colors.textSecondary, modifier = modifier.fillMaxWidth())
}

@Composable
private fun MinutesChip(minutes: Int, on: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val c = ZnakyTheme.colors
    val mark = if (c.isDark) c.link else c.primary
    val shape = RoundedCornerShape(15.dp)
    Box(
        modifier
            .clip(shape)
            .background(if (on) c.primaryTint else c.surfaceMuted)
            .border(2.dp, if (on) mark else Color.Transparent, shape)
            .selectable(on, role = Role.RadioButton, onClick = onClick)
            .heightIn(min = 48.dp)
            .semantics { contentDescription = "$minutes хвилин на день" },
        contentAlignment = Alignment.Center,
    ) { Text("$minutes хв", style = ZnakyType.bodyStrong, fontSize = cellText(15), color = if (on) mark else c.textSecondary, maxLines = 1) }
}

/** Where the first launch is: the current step is the long mark. */
@Composable
private fun StepMarks(step: Int, count: Int) {
    val c = ZnakyTheme.colors
    Row(
        Modifier.padding(bottom = 4.dp).clearAndSetSemantics { contentDescription = "Крок ${step + 1} з $count" },
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        repeat(count) { i ->
            val on = i == step
            Box(Modifier.size(if (on) 24.dp else 6.dp, 6.dp).clip(CircleShape).background(if (!on) c.textTertiary.copy(alpha = 0.45f) else if (c.isDark) c.link else c.primary))
        }
    }
}

/** A card in the sky with what the step comes to: the days left, or the notification itself. */
@Composable
private fun SceneCard(icon: Int, title: String, text: String, modifier: Modifier = Modifier, note: String? = null) {
    val c = ZnakyTheme.colors
    Row(
        modifier
            .widthIn(max = 420.dp)
            .fillMaxWidth()
            .shadow(8.dp, RoundedCornerShape(20.dp), ambientColor = Color(0x33000000), spotColor = Color(0x33000000))
            .clip(RoundedCornerShape(20.dp))
            .background(c.surface)
            .padding(12.dp)
            .semantics(mergeDescendants = true) { },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(c.primaryTint), contentAlignment = Alignment.Center) {
            Icon(painterResource(icon), contentDescription = null, tint = c.link, modifier = Modifier.size(22.dp))
        }
        Column(Modifier.weight(1f)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(title, style = ZnakyType.bodyStrong, color = c.textPrimary, modifier = Modifier.weight(1f))
                if (note != null) Text(note, style = ZnakyType.footnote, color = c.textSecondary)
            }
            Text(text, style = ZnakyType.footnote, color = c.textSecondary)
        }
    }
}

private fun daysLeft(days: Int): String =
    if (days == 0) "Іспит сьогодні" else "$days ${pluralForm(days, "день", "дні", "днів")} до іспиту"

@Composable
private fun BackCircle(onClick: () -> Unit) {
    val c = ZnakyTheme.colors
    Box(
        Modifier
            .statusBarsPadding()
            .padding(start = 14.dp, top = 12.dp)
            .size(48.dp)
            .clip(CircleShape)
            .background(c.surface)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(painterResource(DsR.drawable.ph_caret_left), contentDescription = "Назад", tint = c.textPrimary, modifier = Modifier.size(22.dp)) }
}

@Composable
private fun Choice(vehicle: Vehicle, onSelect: (Vehicle) -> Unit) {
    val c = ZnakyTheme.colors
    // Three names do not fit one line with a large phone font: they go one under another.
    if (LocalDensity.current.fontScale >= 1.2f) {
        Column(Modifier.fillMaxWidth().selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Vehicle.entries.forEach { v ->
                Option(v, v == vehicle, { onSelect(v) }) { tint ->
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(painterResource(v.icon), contentDescription = null, tint = tint, modifier = Modifier.size(28.dp))
                        Text(v.title, style = ZnakyType.bodyStrong, color = c.textPrimary, modifier = Modifier.weight(1f))
                        if (v == vehicle) Box(Modifier.size(24.dp).clip(CircleShape).background(tint), contentAlignment = Alignment.Center) {
                            Icon(painterResource(DsR.drawable.ph_check), contentDescription = null, tint = if (c.isDark) c.background else c.onPrimary, modifier = Modifier.size(14.dp))
                        }
                    }
                }
            }
        }
    } else {
        Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            Vehicle.entries.forEach { v ->
                Option(v, v == vehicle, { onSelect(v) }, Modifier.weight(1f)) { tint ->
                    Column(
                        Modifier.fillMaxWidth().heightIn(min = 78.dp).padding(horizontal = 2.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
                    ) {
                        Icon(painterResource(v.icon), contentDescription = null, tint = tint, modifier = Modifier.size(30.dp))
                        Text(if (v == Vehicle.CAR) v.label else v.title, style = ZnakyType.footnote, color = c.textPrimary, maxLines = 1)
                    }
                }
            }
        }
        Text(vehicle.meta, style = ZnakyType.subhead, color = c.textSecondary, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 10.dp))
    }
}

@Composable
private fun Option(vehicle: Vehicle, selected: Boolean, onSelect: () -> Unit, modifier: Modifier = Modifier, content: @Composable (Color) -> Unit) {
    val c = ZnakyTheme.colors
    val mark = if (c.isDark) c.link else c.primary
    val shape = RoundedCornerShape(20.dp)
    Box(
        modifier
            .clip(shape)
            .background(if (selected) c.primaryTint else c.surfaceMuted)
            .border(2.dp, if (selected) mark else Color.Transparent, shape)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onSelect)
            .semantics { contentDescription = "${vehicle.title}. ${vehicle.categories}" },
        contentAlignment = Alignment.Center,
    ) { content(if (selected) mark else c.textSecondary) }
}

/** For a new phone: the progress comes from a file saved on the old one. */
@Composable
private fun RestoreLink(onClick: () -> Unit) {
    val c = ZnakyTheme.colors
    Row(
        Modifier.clip(RoundedCornerShape(14.dp)).clickable(role = Role.Button, onClick = onClick).heightIn(min = 48.dp).padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(painterResource(DsR.drawable.ph_download_simple), contentDescription = null, tint = c.link, modifier = Modifier.size(20.dp))
        Text("Відновити з файлу", style = ZnakyType.bodyStrong, color = c.link)
    }
}

/** Both documents as links that open [PolicySheet]. */
@Composable
private fun PolicyLine(onOpen: () -> Unit) {
    val c = ZnakyTheme.colors
    val link = TextLinkStyles(SpanStyle(color = c.link, textDecoration = TextDecoration.Underline))
    val text = buildAnnotatedString {
        append("Продовження означає згоду з ")
        withLink(LinkAnnotation.Clickable("terms", link) { onOpen() }) { append("Умовами користування") }
        append(" та ")
        withLink(LinkAnnotation.Clickable("privacy", link) { onOpen() }) { append("Політикою конфіденційності") }
    }
    Text(text, style = ZnakyType.caption.copy(fontWeight = FontWeight.Medium), color = c.textSecondary, textAlign = TextAlign.Center)
}
