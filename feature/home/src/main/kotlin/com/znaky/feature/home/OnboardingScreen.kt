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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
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
import androidx.compose.ui.unit.min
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
import com.znaky.core.designsystem.component.atTime
import com.znaky.core.designsystem.component.rememberNotificationAccess
import com.znaky.core.designsystem.hero.COCKPIT_MIRROR_H
import com.znaky.core.designsystem.hero.COCKPIT_W
import com.znaky.core.designsystem.hero.CockpitScene
import com.znaky.core.designsystem.theme.ZnakyTheme
import com.znaky.core.designsystem.theme.ZnakyType
import com.znaky.core.domain.repository.DEFAULT_REMINDER_AT
import com.znaky.core.model.Vehicle
import kotlinx.serialization.Serializable
import java.time.LocalDate

/** First launch: the vehicle, the exam date for the road, the reminder. */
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
        OnboardingScreen(vehicle, viewModel::select, viewModel::start, onRestore, step, viewModel::back, viewModel::date, viewModel::finish)
    }
}

/** The scene runs this far under the sheet, so it shows behind the sheet's round corners. */
private val SheetOverlap = 30.dp

/** The sheet without the navigation bar, and how much of it is text that grows with the phone's font. */
private val SheetHeight = 404.dp
private val SheetTextHeight = 250.dp

/** The three rows of the wheels: the vehicles take the same place. */
private val FieldsHeight = 138.dp

/** Everything under the main button, so the button is in one place on every step. */
private val FooterHeight = 96.dp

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
    onDate: (LocalDate?) -> Unit = {},
    onFinish: (reminderAt: Int?) -> Unit = {},
    today: LocalDate = LocalDate.now(),
) {
    val c = ZnakyTheme.colors
    // Here and not in the steps: going back keeps them.
    var picked by rememberSaveable { mutableLongStateOf(today.plusMonths(1).toEpochDay()) }
    var at by rememberSaveable { mutableIntStateOf(DEFAULT_REMINDER_AT) }
    var showPolicy by rememberSaveable { mutableStateOf(false) }
    BoxWithConstraints(Modifier.fillMaxSize().background(c.surface)) {
        // One height on every step (Maks, 2026-12-28): room for the tallest one, and the fields scroll when it is not enough.
        val navigation = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        val letters = (LocalDensity.current.fontScale - 1f).coerceAtLeast(0f)
        val sheetHeight = min(maxHeight * 0.78f, SheetHeight + SheetTextHeight * letters + navigation)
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
                    .height(sheetHeight)
                    .testTag("onboarding-sheet")
                    .clip(RoundedCornerShape(topStart = SheetOverlap, topEnd = SheetOverlap))
                    .background(c.surface)
                    .navigationBarsPadding()
                    .padding(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                StepMarks(vehicle.steps.indexOf(step), vehicle.steps.size)
                when (step) {
                    OnboardingStep.VEHICLE -> {
                        StepFields("Тип транспорту") { Choice(vehicle, onSelect) }
                        MainButton("Далі", onStart)
                        Footer {
                            RestoreLink(onRestore)
                            PolicyLine { showPolicy = true }
                        }
                    }
                    OnboardingStep.DATE -> {
                        val date = LocalDate.ofEpochDay(picked)
                        // The button names the date, «Без дати» saves none: home offers it later.
                        StepFields("Дата іспиту") { DateWheels(date, today, { picked = it.toEpochDay() }) }
                        MainButton("Обрати ${date.dayMonth()}") { onDate(date) }
                        Footer { TextAction("Без дати") { onDate(null) } }
                    }
                    OnboardingStep.REMINDER -> ReminderStep(at, { at = it }, onFinish)
                }
            }
        }
    }
    if (showPolicy) PolicySheet(onDismiss = { showPolicy = false })
}

/** «Нагадування»: the system is asked for its permission only by the button that turns the reminder on. */
@Composable
private fun ColumnScope.ReminderStep(at: Int, onTime: (Int) -> Unit, onFinish: (Int?) -> Unit) {
    val access = rememberNotificationAccess()
    var refused by rememberSaveable { mutableStateOf(false) }
    StepFields("Нагадування") {
        // In place of the wheels: the sheet keeps its height, and the chosen time stays in the button.
        if (refused && !access.allowed) NotificationsBlocked(access::openSettings) else TimeWheels(at, onTime)
    }
    MainButton("Нагадувати ${atTime(at)}") { access.request { ok -> if (ok) onFinish(at) else refused = true } }
    Footer { TextAction("Не зараз") { onFinish(null) } }
}

/** The title and the one choice of a step; they scroll when the sheet is too low for them. */
@Composable
private fun ColumnScope.StepFields(title: String, content: @Composable () -> Unit) {
    Column(
        Modifier.widthIn(max = 480.dp).weight(1f).verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(title, style = ZnakyType.title, color = ZnakyTheme.colors.textPrimary, textAlign = TextAlign.Center, modifier = Modifier.semantics { heading() })
        Column(Modifier.fillMaxWidth().heightIn(min = FieldsHeight), Arrangement.Center, Alignment.CenterHorizontally) { content() }
    }
}

@Composable
private fun MainButton(text: String, onClick: () -> Unit) = ZButton(text, onClick, Modifier.widthIn(max = 480.dp).fillMaxWidth())

@Composable
private fun Footer(content: @Composable () -> Unit) {
    Column(
        Modifier.widthIn(max = 480.dp).fillMaxWidth().heightIn(min = FooterHeight),
        Arrangement.spacedBy(8.dp, Alignment.CenterVertically), Alignment.CenterHorizontally,
    ) { content() }
}

/** Where the first launch is: the current step is the long mark. */
@Composable
internal fun StepMarks(step: Int, count: Int) {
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
