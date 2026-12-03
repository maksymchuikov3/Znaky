package com.znaky.feature.home

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.znaky.core.art.ArtCanvas
import com.znaky.core.art.RoadSigns
import com.znaky.core.art.layer
import com.znaky.core.designsystem.R as DsR
import com.znaky.core.designsystem.art.drawArt
import com.znaky.core.designsystem.art.rememberArtCanvas
import com.znaky.core.designsystem.theme.ZnakyTheme
import com.znaky.core.domain.repository.ExamHorizon
import com.znaky.core.model.LicenseCategory
import java.time.LocalDate
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.serialization.Serializable

/** First launch: welcome, licence category, exam date, daily reminder. */
@Serializable
data object OnboardingRoute

fun NavGraphBuilder.onboardingScreen(onDone: () -> Unit, onRequestNotifications: () -> Unit) {
    composable<OnboardingRoute> {
        OnboardingScreen(onDone, onRequestNotifications)
    }
}

/**
 * Colours of onboarding variant B «Біла картка»: a full-bleed animated picture on top and a white
 * rounded sheet flush with the bottom edge, with a coral → lilac gradient button.
 */
private class OnbPalette(dark: Boolean) {
    val page = if (dark) Color(0xFF1C1B24) else Color(0xFFFBF3EE)
    val sheet = if (dark) Color(0xFF24222E) else Color.White
    val ink = if (dark) Color(0xFFF1EEF6) else Color(0xFF3A2F4A)
    val ink2 = if (dark) Color(0xFFA79FB8) else Color(0xFF7F7390)
    val chip = if (dark) Color(0xFF2F2C3B) else Color(0xFFF6F1F7)
    val chipOn = if (dark) Color(0xFF3B3550) else Color(0xFFFDECE8)
    val coral = Color(0xFFEE6B5B)
    val dot = Color(0xFFE0707E)
    val off = if (dark) Color(0xFF4A4658) else Color(0xFFDCD4E2)
    val glass = if (dark) Color(0xD9282634) else Color(0xD9FFFFFF)
    val button = Brush.horizontalGradient(listOf(Color(0xFFF2877A), Color(0xFFC690D8)))
}

@Composable
private fun onbPalette() = OnbPalette(ZnakyTheme.colors.isDark)

@Composable
internal fun OnboardingScreen(onDone: () -> Unit, onRequestNotifications: () -> Unit, viewModel: OnboardingViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.finished) { if (state.finished) onDone() }
    BackHandler(enabled = state.step > 0) { viewModel.back() }
    val p = onbPalette()
    var showPolicy by rememberSaveable { mutableStateOf(false) }
    Box(Modifier.fillMaxSize().background(p.page)) {
        AnimatedContent(state.step, transitionSpec = { fadeIn(tween(260)) togetherWith fadeOut(tween(200)) }, label = "onboarding") { step ->
            when (step) {
                0 -> SheetPage(
                    step = 0,
                    scene = { WelcomeScene(it) },
                    button = "Далі",
                    onButton = viewModel::next,
                    footer = { PolicyLine(onOpen = { showPolicy = true }) },
                ) {
                    Text("ПРАВА З ПЕРШОЇ СПРОБИ", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.5.sp, color = p.ink2)
                    Text(
                        "Rushai",
                        fontSize = 40.sp,
                        fontWeight = FontWeight.Black,
                        color = p.ink,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(
                        "Уся офіційна програма теорії, питання ГСЦ МВС, пояснення простими словами і 3D-тренажери.",
                        fontSize = 15.sp,
                        lineHeight = 21.sp,
                        color = p.ink2,
                        textAlign = TextAlign.Center,
                    )
                    ReorderTip()
                }
                1 -> SheetPage(
                    step = 1,
                    scene = { VehiclesScene(state.category, it) },
                    onBack = viewModel::back,
                    onSkip = { viewModel.finish(remind = false) },
                    button = "Далі",
                    onButton = viewModel::next,
                ) {
                    SheetTitle("Що будеш водити?", "Покажемо теорію і питання саме для тебе")
                    CategoryStep(state.category, viewModel::selectCategory)
                }
                2 -> SheetPage(
                    step = 2,
                    scene = { DateScene(state.horizon, it) },
                    onBack = viewModel::back,
                    onSkip = { viewModel.finish(remind = false) },
                    button = "Далі",
                    onButton = viewModel::next,
                ) {
                    SheetTitle("Коли іспит?", "Складемо план так, щоб ти встиг усе")
                    DateStep(state.horizon, viewModel::selectHorizon)
                }
                else -> SheetPage(
                    step = 3,
                    scene = { ReminderScene(state.reminderHour, it) },
                    onBack = viewModel::back,
                    onSkip = { viewModel.finish(remind = false) },
                    button = "Нагадувати о ${"%02d".format(state.reminderHour)}:00",
                    onButton = {
                        onRequestNotifications()
                        viewModel.finish(remind = true)
                    },
                    secondary = "Не зараз",
                    onSecondary = { viewModel.finish(remind = false) },
                ) {
                    SheetTitle("Нагадувати щодня?", "Коротке нагадування в зручний час. Без спаму.")
                    ReminderStep(state, viewModel::selectHour, viewModel::toggleDay, viewModel::setExamAlert, viewModel::setEveningReview)
                }
            }
        }
    }
    if (showPolicy) PolicySheet(onDismiss = { showPolicy = false })
}

/**
 * One onboarding page: the picture fills everything above the sheet; the sheet hugs its content and
 * sits flush with the bottom edge, so there is never a gap under it.
 */
@Composable
private fun SheetPage(
    step: Int,
    scene: @Composable (Modifier) -> Unit,
    button: String,
    onButton: () -> Unit,
    onBack: (() -> Unit)? = null,
    onSkip: (() -> Unit)? = null,
    secondary: String? = null,
    onSecondary: () -> Unit = {},
    footer: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val p = onbPalette()
    Column(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxWidth().weight(1f)) {
            // The picture runs a little under the sheet's rounded corners.
            scene(Modifier.fillMaxWidth().fillMaxHeight().padding(bottom = 0.dp))
            if (onBack != null || onSkip != null) {
                Row(
                    Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (onBack != null) {
                        Box(
                            Modifier.size(40.dp).clip(RoundedCornerShape(14.dp)).background(p.glass).clickable(role = Role.Button, onClickLabel = "Назад", onClick = onBack),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(painterResource(DsR.drawable.ph_caret_left), contentDescription = "Назад", tint = p.ink, modifier = Modifier.size(20.dp))
                        }
                    }
                    Box(Modifier.weight(1f))
                    if (onSkip != null) {
                        Text(
                            "Пропустити",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = p.ink2,
                            modifier = Modifier.clip(RoundedCornerShape(12.dp)).background(p.glass).clickable(role = Role.Button, onClick = onSkip).padding(horizontal = 12.dp, vertical = 8.dp),
                        )
                    }
                }
            }
        }
        Column(
            Modifier
                .fillMaxWidth()
                .offset(y = 0.dp)
                .clip(RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp))
                .background(p.sheet)
                .navigationBarsPadding()
                .heightIn(max = 520.dp)
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            content()
            PageDots(step)
            GradientButton(button, onButton)
            if (secondary != null) {
                Text(
                    secondary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = p.ink2,
                    modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable(role = Role.Button, onClick = onSecondary).padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }
            footer?.invoke()
        }
    }
}

/** «Продовжуючи, ви погоджуєтесь…» with both documents as links that open [PolicySheet]. */
@Composable
private fun PolicyLine(onOpen: () -> Unit) {
    val p = onbPalette()
    val link = TextLinkStyles(SpanStyle(color = p.coral, fontWeight = FontWeight.ExtraBold))
    val text = buildAnnotatedString {
        append("Продовжуючи, ви погоджуєтесь з ")
        withLink(LinkAnnotation.Clickable("privacy", link) { onOpen() }) { append("Політикою конфіденційності") }
        append(" та ")
        withLink(LinkAnnotation.Clickable("terms", link) { onOpen() }) { append("Умовами користування") }
    }
    Text(text, fontSize = 11.sp, lineHeight = 15.sp, color = p.ink2, textAlign = TextAlign.Center)
}

/** Short privacy policy and terms, in plain words. The app keeps everything on the phone. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PolicySheet(onDismiss: () -> Unit) {
    val p = onbPalette()
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheet, containerColor = p.sheet) {
        Column(
            Modifier.fillMaxWidth().navigationBarsPadding().heightIn(max = 600.dp).verticalScroll(rememberScrollState()).padding(start = 22.dp, end = 22.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("Політика конфіденційності", fontSize = 22.sp, fontWeight = FontWeight.Black, color = p.ink, modifier = Modifier.semantics { heading() })
            PolicyText("Rushai працює без облікового запису і без реклами.")
            PolicyText("Що зберігається: твій прогрес, відповіді, закладки, дата іспиту і налаштування нагадувань. Усе це лежить лише на твоєму телефоні.")
            PolicyText("Що ми не збираємо: ім'я, телефон, пошту, геолокацію, контакти. Застосунок не надсилає твої дані на сервери.")
            PolicyText("Нагадування: це звичайні сповіщення на телефоні. Їх можна вимкнути в налаштуваннях застосунку або телефона.")
            PolicyText("Резервна копія: якщо в телефоні ввімкнене резервне копіювання Google, Android може зберегти туди й дані застосунку.")
            PolicyText("Видалення: видали застосунок або очисти його дані в налаштуваннях телефона, і все зникне.")
            Text("Умови користування", fontSize = 22.sp, fontWeight = FontWeight.Black, color = p.ink, modifier = Modifier.padding(top = 8.dp).semantics { heading() })
            PolicyText("Rushai допомагає готуватися до теоретичного іспиту, але не замінює автошколу, офіційний текст ПДР і рішення сервісного центру МВС.")
            PolicyText("Питання і пояснення ми звіряємо з чинними Правилами. Якщо щось розходиться, правильним є офіційне джерело.")
            GradientButton("Зрозуміло", onDismiss)
        }
    }
}

@Composable
private fun PolicyText(text: String) {
    Text(text, fontSize = 15.sp, lineHeight = 21.sp, color = onbPalette().ink2)
}

/** Tells new users that the home tiles can be rearranged with a long press. */
@Composable
private fun ReorderTip() {
    val p = onbPalette()
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(p.chip).padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(painterResource(DsR.drawable.ph_hand_palm), contentDescription = null, tint = p.coral, modifier = Modifier.size(22.dp))
        Text(
            "Порада: утримуй плитку на головній, щоб переставити розділи так, як тобі зручно.",
            fontSize = 13.sp,
            lineHeight = 18.sp,
            fontWeight = FontWeight.Bold,
            color = p.ink2,
        )
    }
}

@Composable
private fun SheetTitle(title: String, subtitle: String) {
    val p = onbPalette()
    Text(title, fontSize = 26.sp, lineHeight = 31.sp, fontWeight = FontWeight.Black, color = p.ink, textAlign = TextAlign.Center, modifier = Modifier.semantics { heading() })
    Text(subtitle, fontSize = 14.sp, lineHeight = 20.sp, color = p.ink2, textAlign = TextAlign.Center)
}

@Composable
private fun GradientButton(text: String, onClick: () -> Unit) {
    val p = onbPalette()
    Box(
        Modifier
            .fillMaxWidth()
            .padding(top = 2.dp)
            .heightIn(min = 54.dp)
            .clip(CircleShape)
            .background(p.button)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
    }
}

@Composable
private fun PageDots(active: Int) {
    val p = onbPalette()
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 4.dp)) {
        repeat(4) { i ->
            Box(Modifier.size(width = if (i == active) 22.dp else 7.dp, height = 7.dp).clip(CircleShape).background(if (i == active) p.dot else p.dot.copy(alpha = 0.3f)))
        }
    }
}

/** A soft chip that can be selected: coral outline and warm tint when on. */
@Composable
private fun Chip(selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, shape: RoundedCornerShape = CircleShape, role: Role = Role.RadioButton, content: @Composable () -> Unit) {
    val p = onbPalette()
    val bg by animateColorAsState(if (selected) p.chipOn else p.chip, label = "chip")
    Box(
        modifier
            .clip(shape)
            .background(bg)
            .border(2.dp, if (selected) p.coral else Color.Transparent, shape)
            .selectable(selected = selected, role = role, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { content() }
}

private class CategoryOption(val category: LicenseCategory, val code: String, val label: String, val icon: Int, val tint: Color)

private val CategoryOptions = listOf(
    CategoryOption(LicenseCategory.B, "Авто", "Категорія B", DsR.drawable.ph_car_profile, Color(0xFFEE6B5B)),
    CategoryOption(LicenseCategory.A, "Мото", "A і A1, мопед", DsR.drawable.ph_motorcycle, Color(0xFF4F7FD6)),
    CategoryOption(LicenseCategory.BOAT, "Човен", "Катер, гідроцикл", DsR.drawable.ph_boat, Color(0xFFE5793D)),
)

@Composable
private fun CategoryStep(selected: LicenseCategory, onSelect: (LicenseCategory) -> Unit) {
    val p = onbPalette()
    // Three choices only: the moped and scooter (A1) study together with the motorcycle under «Мото».
    Row(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        CategoryOptions.forEach { o ->
            val on = o.category == selected || (o.category.isMoto && selected.isMoto)
            Chip(on, { onSelect(o.category) }, Modifier.weight(1f).heightIn(min = 92.dp), RoundedCornerShape(18.dp)) {
                Column(
                    Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Icon(painterResource(o.icon), contentDescription = null, tint = o.tint, modifier = Modifier.size(30.dp))
                    Text(o.code, fontSize = 16.sp, fontWeight = FontWeight.Black, color = p.ink, maxLines = 1)
                    Text(o.label, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = p.ink2, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
                }
            }
        }
    }
    Text(
        if (selected.isWater) "Іспит на судноводія: кваліфікаційна комісія, з 18 років" else "Іспит у ТСЦ: 20 питань, 20 хвилин, до 2 помилок",
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        color = p.ink2,
        textAlign = TextAlign.Center,
    )
}

@Composable
private fun DateStep(horizon: ExamHorizon, onSelect: (ExamHorizon) -> Unit) {
    val p = onbPalette()
    Column(Modifier.padding(top = 6.dp), verticalArrangement = Arrangement.spacedBy(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        ExamHorizon.entries.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { h ->
                    Chip(h == horizon, { onSelect(h) }, Modifier.weight(1f).heightIn(min = 44.dp)) {
                        Text(h.label, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = p.ink)
                    }
                }
            }
        }
    }
    val (minutes, days) = horizon.plan()
    Text("Твій план: $minutes хв на день · $days днів на тиждень", fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = p.ink2, textAlign = TextAlign.Center)
}

private val ReminderHours = listOf(7, 9, 12, 18, 19, 21)
private val WeekDays = listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Нд")

@Composable
private fun ReminderStep(
    state: OnboardingState,
    onHour: (Int) -> Unit,
    onDay: (Int) -> Unit,
    onExamAlert: (Boolean) -> Unit,
    onEvening: (Boolean) -> Unit,
) {
    val p = onbPalette()
    Column(Modifier.padding(top = 4.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ReminderHours.chunked(3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { h ->
                    Chip(h == state.reminderHour, { onHour(h) }, Modifier.weight(1f).heightIn(min = 40.dp)) {
                        Text("%02d:00".format(h), fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = p.ink)
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            WeekDays.forEachIndexed { i, d ->
                Chip(i in state.reminderDays, { onDay(i) }, Modifier.weight(1f).height(36.dp), role = Role.Checkbox) {
                    Text(d, fontSize = 12.sp, fontWeight = FontWeight.Black, color = p.ink)
                }
            }
        }
        ToggleRow("Нагадати про іспит за 3 дні", state.examAlert, onExamAlert)
        ToggleRow("Повтор помилок увечері", state.eveningReview, onEvening)
    }
}

@Composable
private fun ToggleRow(label: String, on: Boolean, onChange: (Boolean) -> Unit) {
    val p = onbPalette()
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(p.chip).toggleable(on, role = Role.Switch, onValueChange = onChange).padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = p.ink, modifier = Modifier.weight(1f))
        val track by animateColorAsState(if (on) p.coral else p.off, label = "track")
        Box(Modifier.size(width = 40.dp, height = 24.dp).clip(CircleShape).background(track).padding(3.dp), contentAlignment = if (on) Alignment.CenterEnd else Alignment.CenterStart) {
            Box(Modifier.size(18.dp).clip(CircleShape).background(Color.White))
        }
    }
}

/** Lilac → peach sunset sky used behind every onboarding picture. */
private fun DrawScope.sunsetSky(dark: Boolean) {
    drawRect(
        Brush.verticalGradient(
            if (dark) listOf(Color(0xFF2A2440), Color(0xFF4A3550), Color(0xFF5C3F4E))
            else listOf(Color(0xFFEEDCF2), Color(0xFFF7DDE0), Color(0xFFFCE6D6)),
        ),
    )
}

/**
 * Welcome: sunset over hills, a «give way» sign and a red car driving to the right. The camera
 * follows the car: lane dashes and the sign slide left, the wheels turn forward. Loops seamlessly.
 */
@Composable
private fun WelcomeScene(modifier: Modifier) {
    val dark = ZnakyTheme.colors.isDark
    val transition = rememberInfiniteTransition(label = "welcome")
    val drive by transition.animateFloat(0f, 1f, infiniteRepeatable(tween(6000, easing = LinearEasing)), label = "drive")
    val glow by transition.animateFloat(0.9f, 1.08f, infiniteRepeatable(tween(1800), RepeatMode.Reverse), label = "sun")
    val art = rememberArtCanvas()
    Box(modifier.semantics { contentDescription = "Червоне авто їде дорогою на заході сонця повз знак «Головна дорога»" }) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            sunsetSky(dark)
            val sun = Offset(w * 0.74f, h * 0.42f)
            drawCircle((if (dark) Color(0xFFF6C99A) else Color(0xFFFFC98A)).copy(alpha = 0.3f), 70.dp.toPx() * glow, sun)
            drawCircle(if (dark) Color(0xFFF6C99A) else Color(0xFFFFC07A), 52.dp.toPx(), sun)
            val base = h * 0.66f
            val far = Path().apply {
                moveTo(0f, base)
                cubicTo(w * 0.25f, base - h * 0.08f, w * 0.45f, base - h * 0.01f, w * 0.6f, base - h * 0.05f)
                cubicTo(w * 0.78f, base - h * 0.1f, w * 0.9f, base - h * 0.03f, w, base - h * 0.04f)
                lineTo(w, h); lineTo(0f, h); close()
            }
            drawPath(far, if (dark) Color(0xFF5A4060) else Color(0xFFE7C3D3))
            val near = Path().apply {
                moveTo(0f, base + h * 0.03f)
                cubicTo(w * 0.3f, base - h * 0.02f, w * 0.6f, base + h * 0.04f, w, base)
                lineTo(w, h); lineTo(0f, h); close()
            }
            drawPath(near, if (dark) Color(0xFF6B4A66) else Color(0xFFD9AFC6))
            val roadTop = h * 0.76f
            drawRect(if (dark) Color(0xFF3B3346) else Color(0xFFA796AE), Offset(0f, roadTop), Size(w, h - roadTop))
            drawRect(if (dark) Color(0xFF4C4258) else Color(0xFFCDBFD3), Offset(0f, roadTop - 5.dp.toPx()), Size(w, 5.dp.toPx()))
            val laneY = roadTop + (h - roadTop) * 0.5f
            val travel = w + 120.dp.toPx()
            val dashes = maxOf(1, (travel / 34.dp.toPx()).roundToInt())
            val period = travel / dashes
            val shift = travel * drive
            drawLine(
                Color.White.copy(alpha = 0.9f),
                Offset(0f, laneY),
                Offset(w, laneY),
                4.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(period * 0.55f, period * 0.45f), shift % period),
            )
            // «Головна дорога» on a pole passes behind the car.
            val signSize = 66.dp.toPx()
            val sx = w + 60.dp.toPx() - travel * drive
            drawLine(Color(0xFFB9AFC2), Offset(sx, roadTop - 4.dp.toPx()), Offset(sx, roadTop - 100.dp.toPx()), 4.dp.toPx())
            drawArt(art) {
                val canvas = this
                canvas.layer {
                    translate(sx - signSize / 2, roadTop - 100.dp.toPx() - signSize * 0.94f)
                    scale(signSize / 100f)
                    RoadSigns.draw(object : ArtCanvas by canvas {
                        override val width = 100f
                        override val height = 100f
                    }, "2.3")
                }
            }
            val carW = minOf(230.dp.toPx(), w * 0.6f)
            val v = carW / 240f
            val carX = w * 0.4f - carW / 2
            val bounce = sin(drive * 2 * PI.toFloat() * 12) * 1.dp.toPx()
            val carY = laneY + 14.dp.toPx() - 91 * v + bounce
            val turns = (travel / (2 * PI.toFloat() * 17 * v) * 5).roundToInt() / 5f
            translate(carX, carY) { sideCar(carW, wheelAngle = drive * turns * 360f, groundOffset = -bounce, beam = dark) }
        }
    }
}

private class VehicleSpot(val category: LicenseCategory, val icon: Int, val tint: Color, val x: Float, val y: Float, val phase: Float)

/** Car, motorcycle and boat on soft round pads; they bob gently, the chosen one sits on a coral ring. */
@Composable
private fun VehiclesScene(selected: LicenseCategory, modifier: Modifier) {
    val p = onbPalette()
    val dark = ZnakyTheme.colors.isDark
    val transition = rememberInfiniteTransition(label = "vehicles")
    val t by transition.animateFloat(0f, 1f, infiniteRepeatable(tween(2400, easing = LinearEasing)), label = "bob")
    val spots = listOf(
        VehicleSpot(LicenseCategory.B, DsR.drawable.ph_car_profile, Color(0xFFEE6B5B), 0.27f, 0.38f, 0f),
        VehicleSpot(LicenseCategory.A, DsR.drawable.ph_motorcycle, Color(0xFF4F7FD6), 0.73f, 0.34f, 0.33f),
        VehicleSpot(LicenseCategory.BOAT, DsR.drawable.ph_boat, Color(0xFFE5793D), 0.5f, 0.72f, 0.66f),
    )
    BoxWithConstraints(modifier.background(if (dark) Color(0xFF26222F) else Color(0xFFFBEFEA))) {
        val w = maxWidth
        val h = maxHeight
        Canvas(Modifier.fillMaxSize()) {
            drawCircle(if (dark) Color(0xFF3A3346) else Color(0xFFF8D9D2), size.minDimension * 0.24f, Offset(size.width * 0.2f, size.height * 0.22f))
            drawCircle(if (dark) Color(0xFF332D44) else Color(0xFFEADCF4), size.minDimension * 0.3f, Offset(size.width * 0.95f, size.height * 0.8f))
            spots.forEach { s ->
                val on = s.category == selected || (s.category.isMoto && selected.isMoto)
                val centre = Offset(size.width * s.x, size.height * s.y + 28.dp.toPx())
                drawOval(
                    if (on) p.coral.copy(alpha = 0.22f) else Color.Black.copy(alpha = if (dark) 0.25f else 0.06f),
                    Offset(centre.x - 52.dp.toPx(), centre.y - 10.dp.toPx()),
                    Size(104.dp.toPx(), 20.dp.toPx()),
                )
                if (on) {
                    drawOval(p.coral, Offset(centre.x - 52.dp.toPx(), centre.y - 10.dp.toPx()), Size(104.dp.toPx(), 20.dp.toPx()), style = Stroke(2.dp.toPx()))
                }
            }
        }
        spots.forEach { s ->
            val on = s.category == selected || (s.category.isMoto && selected.isMoto)
            val bob = sin((t + s.phase) * 2 * PI.toFloat()) * 4f
            val size = if (on) 76.dp else 64.dp
            Icon(
                painterResource(s.icon),
                contentDescription = null,
                tint = s.tint,
                modifier = Modifier
                    .offset(x = w * s.x - size / 2, y = h * s.y - size / 2 + bob.dp)
                    .size(size)
                    .rotate(if (s.category == LicenseCategory.BOAT) bob else 0f),
            )
        }
    }
}

private val MonthNames = listOf("СІЧЕНЬ", "ЛЮТИЙ", "БЕРЕЗЕНЬ", "КВІТЕНЬ", "ТРАВЕНЬ", "ЧЕРВЕНЬ", "ЛИПЕНЬ", "СЕРПЕНЬ", "ВЕРЕСЕНЬ", "ЖОВТЕНЬ", "ЛИСТОПАД", "ГРУДЕНЬ")

/** Road signs and a calendar on an easel; the day counts up to the exam date and a flag waves. */
@Composable
private fun DateScene(horizon: ExamHorizon, modifier: Modifier) {
    val dark = ZnakyTheme.colors.isDark
    val day = LocalDate.now().plusDays((horizon.days ?: 45).toLong())
    val transition = rememberInfiniteTransition(label = "date")
    val t by transition.animateFloat(0f, 1f, infiniteRepeatable(tween(3200, easing = FastOutSlowInEasing), RepeatMode.Restart), label = "count")
    val wave by transition.animateFloat(-1f, 1f, infiniteRepeatable(tween(700), RepeatMode.Reverse), label = "flag")
    val art = rememberArtCanvas()
    val shown = if (horizon.days == null) null else (1 + ((day.dayOfMonth - 1) * minOf(1f, t * 1.6f)).roundToInt())
    BoxWithConstraints(modifier.background(if (dark) Color(0xFF26222F) else Color(0xFFFBEFEA))) {
        val w = maxWidth
        val h = maxHeight
        Canvas(Modifier.fillMaxSize()) {
            drawCircle(if (dark) Color(0xFF3A3346) else Color(0xFFF8D9D2), size.minDimension * 0.34f, Offset(size.width * 0.82f, size.height * 0.4f))
            drawOval(if (dark) Color(0xFF332D44) else Color(0xFFEADCF4), Offset(size.width * 0.35f, size.height * 0.78f), Size(size.width * 0.6f, size.height * 0.14f))
            // Three signs on poles at the left.
            listOf(Triple("3.29", 0.13f, 0.5f), Triple("4.1", 0.3f, 0.43f), Triple("5.38", 0.46f, 0.55f)).forEach { (id, x, top) ->
                val px = size.width * x
                val py = size.height * top
                val s = 40.dp.toPx()
                drawLine(Color(0xFFB9AFC2), Offset(px, py), Offset(px, size.height * 0.84f), 3.dp.toPx())
                drawArt(art) {
                    val canvas = this
                    canvas.layer {
                        translate(px - s / 2, py - s)
                        scale(s / 100f)
                        RoadSigns.draw(object : ArtCanvas by canvas {
                            override val width = 100f
                            override val height = 100f
                        }, id)
                    }
                }
            }
            // Easel legs and a waving green flag.
            val ex = size.width * 0.72f
            drawLine(Color(0xFF6E6478), Offset(ex - 30.dp.toPx(), size.height * 0.55f), Offset(ex - 44.dp.toPx(), size.height * 0.86f), 3.dp.toPx())
            drawLine(Color(0xFF6E6478), Offset(ex + 30.dp.toPx(), size.height * 0.55f), Offset(ex + 44.dp.toPx(), size.height * 0.86f), 3.dp.toPx())
            drawLine(Color(0xFF6E6478), Offset(ex, size.height * 0.55f), Offset(ex, size.height * 0.88f), 3.dp.toPx())
            val fx = ex + 66.dp.toPx()
            val fy = size.height * 0.52f
            drawLine(Color(0xFF6E6478), Offset(fx, fy), Offset(fx, fy + 70.dp.toPx()), 2.dp.toPx())
            drawPath(
                Path().apply {
                    moveTo(fx, fy); quadraticTo(fx + 14.dp.toPx(), fy + 2.dp.toPx() + wave * 4.dp.toPx(), fx + 26.dp.toPx(), fy + 6.dp.toPx())
                    lineTo(fx + 26.dp.toPx(), fy + 6.dp.toPx()); quadraticTo(fx + 14.dp.toPx(), fy + 14.dp.toPx() - wave * 3.dp.toPx(), fx, fy + 20.dp.toPx()); close()
                },
                Color(0xFF3FB08A),
            )
        }
        Column(
            Modifier.offset(x = w * 0.72f - 52.dp, y = h * 0.55f - 112.dp).width(104.dp).clip(RoundedCornerShape(14.dp)).background(if (dark) Color(0xFF34303F) else Color.White),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(Modifier.fillMaxWidth().background(Color(0xFFEE6B5B)).padding(vertical = 4.dp), contentAlignment = Alignment.Center) {
                Text(MonthNames[day.monthValue - 1], fontSize = 11.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp, color = Color.White, maxLines = 1)
            }
            Text(shown?.toString() ?: "?", fontSize = 38.sp, fontWeight = FontWeight.Black, color = if (dark) Color(0xFFF1EEF6) else Color(0xFF3A2F4A))
            Text("іспит у ТСЦ", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF8E819E), modifier = Modifier.padding(bottom = 8.dp))
        }
    }
}

/** A phone at the chosen hour; the notification slides in, the bell rings, the clock ticks. */
@Composable
private fun ReminderScene(hour: Int, modifier: Modifier) {
    val dark = ZnakyTheme.colors.isDark
    val transition = rememberInfiniteTransition(label = "reminder")
    val t by transition.animateFloat(0f, 1f, infiniteRepeatable(tween(3000, easing = LinearEasing)), label = "t")
    val ring = if (t in 0.3f..0.6f) sin(t * 60f) * 14f else 0f
    val slide = ((t - 0.15f) / 0.2f).coerceIn(0f, 1f)
    BoxWithConstraints(modifier.background(Brush.verticalGradient(if (dark) listOf(Color(0xFF2A2440), Color(0xFF3B2E44)) else listOf(Color(0xFFF7E3EC), Color(0xFFFCEBDE))))) {
        val w = maxWidth
        val h = maxHeight
        Canvas(Modifier.fillMaxSize()) {
            drawCircle(if (dark) Color(0xFF3A3346) else Color(0xFFEADCF4), size.minDimension * 0.28f, Offset(size.width * 0.95f, size.height * 0.15f))
            // Alarm clock at the left with a ticking hand.
            val c = Offset(size.width * 0.16f, size.height * 0.55f)
            val r = 30.dp.toPx()
            drawCircle(Color(0xFFEE6B5B), r + 4.dp.toPx(), c)
            drawCircle(if (dark) Color(0xFF34303F) else Color.White, r, c)
            val a = t * 2 * PI.toFloat() - PI.toFloat() / 2
            drawLine(Color(0xFF3A2F4A), c, Offset(c.x + cos(a) * r * 0.7f, c.y + sin(a) * r * 0.7f), 3.dp.toPx(), StrokeCap.Round)
            drawLine(Color(0xFF3A2F4A), c, Offset(c.x + r * 0.45f, c.y), 3.dp.toPx(), StrokeCap.Round)
            drawCircle(Color(0xFFEE6B5B), 8.dp.toPx(), Offset(c.x - r * 0.8f, c.y - r * 0.85f))
            drawCircle(Color(0xFFEE6B5B), 8.dp.toPx(), Offset(c.x + r * 0.8f, c.y - r * 0.85f))
        }
        // Bell at the right.
        Icon(
            painterResource(DsR.drawable.ph_bell),
            contentDescription = null,
            tint = Color(0xFFF5B83D),
            modifier = Modifier.offset(x = w * 0.84f - 30.dp, y = h * 0.5f - 30.dp).size(60.dp).rotate(ring),
        )
        // Phone in the middle.
        Column(
            Modifier
                .offset(x = w / 2 - 70.dp, y = h - minOf(h * 0.9f, 260.dp))
                .width(140.dp)
                .height(minOf(h * 0.9f, 260.dp) + 30.dp)
                .clip(RoundedCornerShape(26.dp))
                .background(Color(0xFF2E2840))
                .padding(6.dp)
                .clip(RoundedCornerShape(21.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFFB9A2E6), Color(0xFFD5B6E6)))),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("%02d:00".format(hour), fontSize = 34.sp, fontWeight = FontWeight.Light, color = Color.White, modifier = Modifier.padding(top = 12.dp))
            Column(
                Modifier
                    .padding(horizontal = 8.dp, vertical = 6.dp)
                    .offset(y = ((1f - slide) * -24f).dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.White.copy(alpha = 0.94f * slide))
                    .padding(8.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(7.dp).clip(CircleShape).background(Color(0xFFEE6B5B)))
                    Text(" Rushai · зараз", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color(0xFF8E819E).copy(alpha = slide))
                }
                Text("Зелене світло для 10 хв", fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF3A2F4A).copy(alpha = slide))
                Text("Помилки чекають на повтор", fontSize = 9.sp, color = Color(0xFF8E819E).copy(alpha = slide))
            }
        }
    }
}

private val CoralBody = listOf(Color(0xFFFF8F7E), Color(0xFFEE5E4E), Color(0xFFC2423A))

/**
 * A friendly side view of a sedan, [width] wide and about 0.4 × [width] tall, nose to the right:
 * boot and red tail light on the left, raked windscreen, mirror, long bonnet and headlight on the right.
 * [wheelAngle] turns the wheels clockwise (forward when driving right); [groundOffset] keeps the
 * shadow on the road while the body bounces; [beam] lights the road ahead at night.
 * Drawn in a 240 × 100 box, the same car as in the design mockup.
 */
private fun DrawScope.sideCar(width: Float, wheelAngle: Float = 0f, groundOffset: Float = 0f, beam: Boolean = false, body: List<Color> = CoralBody) {
    val v = width / 240f
    fun o(x: Float, y: Float) = Offset(x * v, y * v)
    if (beam) {
        drawPath(
            Path().apply { moveTo(224 * v, 55 * v); lineTo(340 * v, 34 * v); lineTo(340 * v, 84 * v); close() },
            Brush.horizontalGradient(listOf(Color(0xFFFFE7A0).copy(alpha = 0.6f), Color.Transparent), startX = 224 * v, endX = 340 * v),
        )
    }
    drawOval(Color.Black.copy(alpha = 0.2f), o(14f, 88f + groundOffset / v), Size(216 * v, 12 * v))
    val shell = Path().apply {
        moveTo(16 * v, 72 * v)
        lineTo(14 * v, 58 * v)
        quadraticTo(14 * v, 50 * v, 24 * v, 48 * v)
        lineTo(56 * v, 45 * v)
        lineTo(80 * v, 24 * v)
        quadraticTo(86 * v, 19 * v, 96 * v, 19 * v)
        lineTo(134 * v, 19 * v)
        quadraticTo(144 * v, 19 * v, 152 * v, 26 * v)
        lineTo(172 * v, 44 * v)
        lineTo(208 * v, 48 * v)
        quadraticTo(224 * v, 50 * v, 226 * v, 60 * v)
        lineTo(226 * v, 70 * v)
        quadraticTo(226 * v, 74 * v, 222 * v, 74 * v)
        lineTo(205 * v, 74 * v)
        arcTo(Rect(163 * v, 53 * v, 205 * v, 95 * v), 0f, -180f, false)
        lineTo(83 * v, 74 * v)
        arcTo(Rect(41 * v, 53 * v, 83 * v, 95 * v), 0f, -180f, false)
        lineTo(20 * v, 74 * v)
        close()
    }
    drawPath(shell, Brush.verticalGradient(0f to body[0], 0.55f to body[1], 1f to body[2], startY = 19 * v, endY = 74 * v))
    val trim = body[2]
    drawLine(trim.copy(alpha = 0.5f), o(20f, 62f), o(226f, 62f), 1.5f * v)
    drawLine(Color.White.copy(alpha = 0.35f), o(26f, 50f), o(58f, 47f), 2 * v, cap = StrokeCap.Round)
    drawLine(Color.White.copy(alpha = 0.35f), o(174f, 46f), o(208f, 50f), 2 * v, cap = StrokeCap.Round)
    // Windows.
    val glass = Brush.linearGradient(listOf(Color(0xFFE3EEFF), Color(0xFF9DB8E8)), o(66f, 23f), o(164f, 43f))
    drawPath(Path().apply { moveTo(88 * v, 26 * v); quadraticTo(92 * v, 23 * v, 98 * v, 23 * v); lineTo(110 * v, 23 * v); lineTo(110 * v, 43 * v); lineTo(66 * v, 43 * v); close() }, glass)
    drawPath(Path().apply { moveTo(116 * v, 23 * v); lineTo(134 * v, 23 * v); quadraticTo(142 * v, 23 * v, 148 * v, 29 * v); lineTo(164 * v, 43 * v); lineTo(116 * v, 43 * v); close() }, glass)
    drawLine(Color.White.copy(alpha = 0.8f), o(122f, 26f), o(132f, 26f), 2.5f * v, cap = StrokeCap.Round)
    // Door seams, handles and the side mirror.
    drawLine(trim, o(112f, 46f), o(112f, 70f), 1.6f * v)
    drawLine(trim, o(164f, 46f), o(164f, 70f), 1.6f * v)
    drawRoundRect(Color(0xFFFFE3DE), o(148f, 52f), Size(9 * v, 2.5f * v), CornerRadius(1.2f * v))
    drawRoundRect(Color(0xFFFFE3DE), o(96f, 52f), Size(9 * v, 2.5f * v), CornerRadius(1.2f * v))
    drawPath(Path().apply { moveTo(160 * v, 40 * v); lineTo(168 * v, 39 * v); lineTo(169 * v, 44 * v); lineTo(161 * v, 45 * v); close() }, trim)
    // Headlight at the front (right), tail light at the back (left).
    drawPath(Path().apply { moveTo(212 * v, 53 * v); quadraticTo(222 * v, 53 * v, 224 * v, 58 * v); lineTo(214 * v, 59 * v); close() }, Color(0xFFFFF6D0))
    drawRoundRect(Color(0xFFFF5A5F), o(14f, 54f), Size(7 * v, 7 * v), CornerRadius(2 * v))
    drawRoundRect(body[2].copy(alpha = 0.6f), o(20f, 70f), Size(206 * v, 4 * v), CornerRadius(2 * v))
    // Wheels with spokes that turn as the car rolls.
    for (x in floatArrayOf(62f, 184f)) {
        val centre = o(x, 74f)
        drawCircle(Color(0xFF1B1F27), 17 * v, centre)
        drawCircle(Color(0xFFD5DCE4), 10 * v, centre)
        rotate(wheelAngle, centre) {
            repeat(5) { i ->
                val a = i * 72f * PI.toFloat() / 180f
                drawLine(Color(0xFF7B8494), centre, Offset(centre.x + cos(a) * 9 * v, centre.y + sin(a) * 9 * v), 2.6f * v, cap = StrokeCap.Round)
            }
        }
        drawCircle(Color(0xFF7B8494), 3 * v, centre)
    }
}
