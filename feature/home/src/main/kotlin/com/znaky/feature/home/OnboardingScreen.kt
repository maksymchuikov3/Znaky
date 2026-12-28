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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.znaky.core.designsystem.R as DsR
import com.znaky.core.designsystem.component.AppName
import com.znaky.core.designsystem.component.PolicySheet
import com.znaky.core.designsystem.component.ZButton
import com.znaky.core.designsystem.component.appNameAccent
import com.znaky.core.designsystem.hero.COCKPIT_MIRROR_H
import com.znaky.core.designsystem.hero.COCKPIT_W
import com.znaky.core.designsystem.hero.CockpitScene
import com.znaky.core.designsystem.theme.ZnakyTheme
import com.znaky.core.designsystem.theme.ZnakyType
import com.znaky.core.model.Vehicle
import kotlinx.serialization.Serializable
import java.time.LocalDate

/** First launch: the vehicle, then the exam date for the road. */
@Serializable
data object OnboardingRoute

fun NavGraphBuilder.onboardingScreen(onDone: (FirstLesson) -> Unit, onRestore: () -> Unit = {}) {
    composable<OnboardingRoute> {
        val viewModel: OnboardingViewModel = hiltViewModel()
        val vehicle by viewModel.vehicle.collectAsStateWithLifecycle()
        val askDate by viewModel.askDate.collectAsStateWithLifecycle()
        val finished by viewModel.finished.collectAsStateWithLifecycle()
        LaunchedEffect(finished) { finished?.let(onDone) }
        BackHandler(enabled = askDate, onBack = viewModel::back)
        OnboardingScreen(vehicle, viewModel::select, viewModel::start, onRestore, askDate, viewModel::back, viewModel::finish)
    }
}

/** The scene runs this far under the sheet, so it shows behind the sheet's round corners. */
private val SheetOverlap = 30.dp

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
    askDate: Boolean = false,
    onBack: () -> Unit = {},
    onFinish: (LocalDate?) -> Unit = {},
    today: LocalDate = LocalDate.now(),
) {
    val c = ZnakyTheme.colors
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
                if (askDate) {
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
                    .heightIn(max = sheetMax)
                    .clip(RoundedCornerShape(topStart = SheetOverlap, topEnd = SheetOverlap))
                    .background(c.surface)
                    .navigationBarsPadding()
                    .padding(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (askDate) {
                    DateStep(today, onFinish)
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

/** «Дата іспиту»: the button names the date, «Без дати» saves none. Home offers the date later. */
@Composable
private fun ColumnScope.DateStep(today: LocalDate, onFinish: (LocalDate?) -> Unit) {
    val c = ZnakyTheme.colors
    var picked by rememberSaveable { mutableStateOf(today.plusMonths(1).toEpochDay()) }
    val date = LocalDate.ofEpochDay(picked)
    Column(
        Modifier.widthIn(max = 480.dp).weight(1f, fill = false).verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text("Дата іспиту", style = ZnakyType.title, color = c.textPrimary, textAlign = TextAlign.Center, modifier = Modifier.semantics { heading() })
        DateWheels(date, today, { picked = it.toEpochDay() })
    }
    ZButton("Іспит ${date.dayMonth()}", { onFinish(date) }, Modifier.widthIn(max = 480.dp).fillMaxWidth())
    TextAction("Без дати") { onFinish(null) }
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
