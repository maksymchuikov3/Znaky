package com.znaky.feature.home

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.znaky.core.designsystem.R as DsR
import com.znaky.core.designsystem.component.ZButton
import com.znaky.core.designsystem.component.ZSheet
import com.znaky.core.designsystem.hero.HeroScene
import com.znaky.core.designsystem.theme.ZnakyTheme
import com.znaky.core.designsystem.theme.ZnakyType
import com.znaky.core.model.Vehicle
import kotlinx.serialization.Serializable

/** First launch: one screen with the choice of the vehicle. */
@Serializable
data object OnboardingRoute

fun NavGraphBuilder.onboardingScreen(onDone: () -> Unit) {
    composable<OnboardingRoute> {
        val viewModel: OnboardingViewModel = hiltViewModel()
        val vehicle by viewModel.vehicle.collectAsStateWithLifecycle()
        val finished by viewModel.finished.collectAsStateWithLifecycle()
        LaunchedEffect(finished) { if (finished) onDone() }
        OnboardingScreen(vehicle, viewModel::select, viewModel::start)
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
 * «Жива сцена» (Maks, 2026-12-26): the moving home scene of the chosen vehicle on top, the three vehicles and
 * the button in a sheet below. The button and the documents stay in place, the choice scrolls when it has to.
 */
@Composable
internal fun OnboardingScreen(vehicle: Vehicle, onSelect: (Vehicle) -> Unit, onStart: () -> Unit) {
    val c = ZnakyTheme.colors
    var showPolicy by rememberSaveable { mutableStateOf(false) }
    BoxWithConstraints(Modifier.fillMaxSize().background(c.surface)) {
        val sheetMax = maxHeight * 0.78f
        // Negative spacing: the sheet covers the bottom of the scene.
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(-SheetOverlap)) {
            Box(Modifier.fillMaxWidth().weight(1f)) {
                Crossfade(vehicle, animationSpec = tween(350), label = "scene") { v ->
                    HeroScene(v.category, c.isDark, description = "", modifier = Modifier.fillMaxSize(), tall = true)
                }
                Text(
                    "Rushai",
                    style = ZnakyType.largeTitle,
                    color = if (c.isDark) Color.White else Color(0xFF24344F),
                    modifier = Modifier.statusBarsPadding().padding(horizontal = 22.dp, vertical = 12.dp).semantics { heading() },
                )
            }
            Column(
                Modifier
                    .fillMaxWidth()
                    .heightIn(max = sheetMax)
                    .clip(RoundedCornerShape(topStart = SheetOverlap, topEnd = SheetOverlap))
                    .background(c.surface)
                    .navigationBarsPadding()
                    .padding(start = 18.dp, end = 18.dp, top = 20.dp, bottom = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(
                    Modifier.widthIn(max = 480.dp).weight(1f, fill = false).verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) { Choice(vehicle, onSelect) }
                ZButton(vehicle.start, onStart, Modifier.widthIn(max = 480.dp).fillMaxWidth())
                PolicyLine { showPolicy = true }
            }
        }
    }
    if (showPolicy) PolicySheet(onDismiss = { showPolicy = false })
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
        Text(vehicle.title, style = ZnakyType.title, color = c.textPrimary, textAlign = TextAlign.Center)
        Text(vehicle.meta, style = ZnakyType.subhead, color = c.textSecondary, textAlign = TextAlign.Center)
        Row(Modifier.fillMaxWidth().padding(top = 14.dp).selectableGroup(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            Vehicle.entries.forEach { v ->
                Option(v, v == vehicle, { onSelect(v) }, Modifier.weight(1f)) { tint ->
                    Column(
                        Modifier.fillMaxWidth().heightIn(min = 86.dp).padding(horizontal = 2.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
                    ) {
                        Icon(painterResource(v.icon), contentDescription = null, tint = tint, modifier = Modifier.size(30.dp))
                        Text(if (v == Vehicle.CAR) v.label else v.title, style = ZnakyType.footnote, color = c.textPrimary, maxLines = 1)
                    }
                }
            }
        }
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

/** Short privacy policy and terms, in plain words. The app keeps everything on the phone. */
@Composable
private fun PolicySheet(onDismiss: () -> Unit) {
    val c = ZnakyTheme.colors
    ZSheet(onDismiss = onDismiss) {
        Column(
            Modifier.fillMaxWidth().padding(start = 22.dp, end = 22.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("Політика конфіденційності", style = ZnakyType.title, color = c.textPrimary, modifier = Modifier.semantics { heading() })
            PolicyText("Rushai працює без облікового запису і без реклами.")
            PolicyText("Що зберігається: прогрес, відповіді, закладки, дата іспиту і налаштування нагадувань. Усе це зберігається лише на телефоні.")
            PolicyText("Що ми не збираємо: ім’я, телефон, пошту, геолокацію, контакти. Застосунок не надсилає дані на сервери.")
            PolicyText("Нагадування: це звичайні сповіщення на телефоні. Їх можна вимкнути в налаштуваннях застосунку або телефона.")
            PolicyText("Резервна копія: якщо в телефоні ввімкнене резервне копіювання Google, Android може зберегти туди й дані застосунку.")
            PolicyText("Видалення: після видалення застосунку або очищення його даних у налаштуваннях телефона все зникне.")
            Text("Умови користування", style = ZnakyType.title, color = c.textPrimary, modifier = Modifier.padding(top = 8.dp).semantics { heading() })
            PolicyText("Rushai — незалежний застосунок. Він допомагає готуватися до теоретичного іспиту, але не замінює автошколу, офіційний текст ПДР і рішення сервісного центру МВС.")
            PolicyText("Джерела питань і Правил та дати останнього звіряння вказано в налаштуваннях, на сторінці «Про базу питань». Якщо щось розходиться, правильним є офіційне джерело.")
            ZButton("Зрозуміло", onDismiss, Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun PolicyText(text: String) {
    Text(text, style = ZnakyType.callout, color = ZnakyTheme.colors.textSecondary)
}
