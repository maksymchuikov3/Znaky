package com.znaky.feature.car

import android.speech.tts.TextToSpeech
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.IntOffset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.znaky.core.designsystem.R as DsR
import com.znaky.core.designsystem.component.ZButton
import com.znaky.core.designsystem.component.LoadingBox
import com.znaky.core.designsystem.component.TopBar
import com.znaky.core.designsystem.theme.ZnakyTheme
import com.znaky.core.designsystem.theme.ZnakyType
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/** One system of «Огляд ТЗ»: an animated lesson with captions and voice, or a card; both end with a mini-test. */
@Composable
internal fun OverviewLessonScreen(
    systemId: String,
    onBack: () -> Unit,
    onOpenAnatomy: (String) -> Unit,
    viewModel: OverviewViewModel = hiltViewModel(),
) {
    val found = viewModel.system(systemId) ?: return LoadingBox()
    val (vehicle, system) = found
    val done by viewModel.done.collectAsStateWithLifecycle()
    LaunchedEffect(systemId) { viewModel.open(systemId) }
    val c = ZnakyTheme.colors
    val group = vehicle.groups.first { g -> g.systems.any { it.id == systemId } }
    val (tint, ink) = hueColors(group.hue, c.isDark)
    var fullEngine by rememberSaveable { mutableStateOf(false) }
    val lesson = system.lesson?.let { key -> viewModel.book.lessons[if (key == "ice" && fullEngine) "i4" else key] }
    LazyColumn(
        Modifier.fillMaxSize().background(c.background).statusBarsPadding(),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "top") { TopBar(onBack = onBack) }
        item(key = "title") {
            Column(Modifier.padding(horizontal = 20.dp)) {
                Text("Огляд ТЗ · ${vehicle.name} · ${group.name}", style = ZnakyType.footnote, color = c.textTertiary)
                Text(system.title, style = ZnakyType.largeTitle, color = c.textPrimary, modifier = Modifier.semantics { heading() })
            }
        }
        item(key = "views") {
            val viewsState = androidx.compose.foundation.lazy.rememberLazyListState()
            Column {
            LazyRow(state = viewsState, contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val views = buildList<ViewChip> {
                    if (system.lesson == "ice") {
                        add(ViewChip("Один циліндр", !fullEngine) { fullEngine = false })
                        add(ViewChip("Весь двигун", fullEngine) { fullEngine = true })
                    } else {
                        add(ViewChip(lesson?.views?.firstOrNull() ?: "Картка", true) {})
                    }
                    add(ViewChip("Схема", false) { onOpenAnatomy(anatomyKind(vehicle.id)) })
                }
                items(views, key = { it.label }) { (label, on, action) ->
                    Text(
                        label,
                        style = ZnakyType.footnote,
                        color = if (on) c.success else c.textSecondary,
                        modifier = Modifier.clip(CircleShape).background(if (on) c.successTint else c.surface)
                            .border(if (on) 1.5.dp else 0.dp, if (on) c.success else Color.Transparent, CircleShape)
                            .clickable(role = Role.Tab, onClick = action).padding(horizontal = 14.dp, vertical = 8.dp),
                    )
                }
            }
                com.znaky.core.designsystem.component.ScrollTrack(viewsState)
            }
        }
        if (lesson != null) {
            item(key = "player:${lesson.title}:$fullEngine") { LessonPlayer(lesson, system.lesson!!, fullEngine, group.icon, tint) }
            lesson.parts?.let { parts ->
                item(key = "parts") {
                    Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("ДЕТАЛІ", style = ZnakyType.footnote, color = c.textTertiary, modifier = Modifier.padding(start = 6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            parts.take(5).forEach { p ->
                                Text(p, style = ZnakyType.caption, color = c.textPrimary, maxLines = 1, textAlign = TextAlign.Center,
                                    modifier = Modifier.weight(1f).clip(RoundedCornerShape(10.dp)).background(c.surface).padding(vertical = 8.dp, horizontal = 2.dp))
                            }
                        }
                    }
                }
            }
            lesson.note?.let { note -> item(key = "note") { Note(note) } }
        } else {
            val card = system.card
            if (card != null) {
                item(key = "art") { CardArt(systemId, group.icon, tint, ink) }
                item(key = "text") { Text(card.text, style = ZnakyType.body, color = c.textPrimary, modifier = Modifier.padding(horizontal = 20.dp)) }
                item(key = "facts") {
                    Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        card.facts.forEach { Note(it, padded = false) }
                    }
                }
            }
        }
        item(key = "quiz:${lesson?.title}") {
            val quiz = remember(systemId, lesson) { makeQuiz(system, lesson) }
            if (quiz != null) QuizCard(quiz, systemId in done) { viewModel.markDone(systemId) }
        }
    }
}

private data class ViewChip(val label: String, val on: Boolean, val action: () -> Unit)

@Composable
private fun Note(text: String, padded: Boolean = true) {
    val c = ZnakyTheme.colors
    Row(
        Modifier.fillMaxWidth().padding(horizontal = if (padded) 16.dp else 0.dp).clip(RoundedCornerShape(16.dp)).background(c.primaryTint).padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(painterResource(DsR.drawable.ph_sparkle), contentDescription = null, tint = c.link, modifier = Modifier.size(18.dp))
        Text(text, style = ZnakyType.subhead, color = c.textPrimary)
    }
}

/**
 * A close-up of the system in the «схема» style, moving as it does in life (8 frames in a 4×2 sheet,
 * rendered by tools/art/anatomy-schema/cards.js). The group icon only while it loads or if it is missing.
 */
@Composable
private fun CardArt(systemId: String, icon: String, tint: Color, ink: Color) {
    val dark = ZnakyTheme.colors.isDark
    val sheet = rememberAssetImage("overview/art/${systemId}_${if (dark) "dark" else "light"}.webp")
    if (sheet != null) {
        val frame by rememberInfiniteTransition(label = "art").animateFloat(0f, 8f, infiniteRepeatable(tween(8 * 140, easing = LinearEasing)), label = "frame")
        Canvas(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp).aspectRatio(360f / 220f).clip(RoundedCornerShape(24.dp)).background(SchemaArt.card(dark)),
        ) {
            val i = frame.toInt().coerceIn(0, 7)
            val w = sheet.width / 4
            val h = sheet.height / 2
            drawImage(
                sheet,
                srcOffset = IntOffset((i % 4) * w, (i / 4) * h),
                srcSize = IntSize(w, h),
                dstSize = IntSize(size.width.toInt(), size.height.toInt()),
                filterQuality = FilterQuality.High,
            )
        }
        return
    }
    val t by rememberInfiniteTransition(label = "card").animateFloat(0f, 1f, infiniteRepeatable(tween(3000, easing = LinearEasing)), label = "t")
    Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp).height(170.dp).clip(RoundedCornerShape(24.dp)).background(tint), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2, size.height / 2)
            drawCircle(ink.copy(alpha = 0.08f), size.minDimension * (0.36f + 0.04f * sin(t * 2 * PI.toFloat())), center)
            drawCircle(ink.copy(alpha = 0.35f), size.minDimension * 0.42f, center, style = Stroke(2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 12f), t * 44f)))
        }
        Icon(painterResource(groupIcon(icon)), contentDescription = null, tint = ink, modifier = Modifier.size(72.dp))
    }
}

/** Plays a lesson: picture, step bars, spoken caption, and controls. Steps advance on a timer. */
@Composable
private fun LessonPlayer(lesson: OverviewLesson, key: String, fullEngine: Boolean, icon: String, tint: Color) {
    val c = ZnakyTheme.colors
    val context = LocalContext.current
    var time by remember { mutableFloatStateOf(0f) }
    var playing by remember { mutableStateOf(true) }
    var speed by remember { mutableIntStateOf(1) }
    var voice by rememberSaveable { mutableStateOf(true) }
    val n = lesson.steps.size
    val stepLen = lesson.period / n
    LaunchedEffect(playing, speed) {
        var last = 0L
        while (playing) {
            withFrameNanos { now ->
                if (last != 0L) time = (time + (now - last) / 1e9f * speed * if (voice) 0.6f else 1f) % (lesson.period * 100)
                last = now
            }
        }
    }
    val local = time % lesson.period
    val step = (local / stepLen).toInt().coerceIn(0, n - 1)
    val frac = (local - step * stepLen) / stepLen
    var tts by remember { mutableStateOf<TextToSpeech?>(null) }
    DisposableEffect(Unit) {
        lateinit var engine: TextToSpeech
        engine = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                engine.language = Locale("uk", "UA")
                tts = engine
            }
        }
        onDispose {
            engine.stop()
            engine.shutdown()
        }
    }
    LaunchedEffect(step, voice, playing, tts) {
        val engine = tts ?: return@LaunchedEffect
        if (voice && playing) engine.speak(lesson.steps[step].text, TextToSpeech.QUEUE_FLUSH, null, "step$step") else engine.stop()
    }
    Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(Modifier.fillMaxWidth().aspectRatio(1.3f).clip(RoundedCornerShape(24.dp)).background(c.surface)) {
            val angle = local / lesson.period * 720f
            Canvas(Modifier.fillMaxSize().semantics { contentDescription = "Анімація: ${lesson.steps[step].label}" }) {
                when {
                    key == "ice" && fullEngine -> fourCylinders(angle + 360f, c.isDark)
                    key == "ice" -> singleCylinder(angle, c.isDark)
                    else -> genericStage(step, n, frac, stepColor(lesson.steps[step].color), local)
                }
            }
            if (key != "ice") {
                Icon(
                    painterResource(groupIcon(icon)),
                    contentDescription = null,
                    tint = stepColor(lesson.steps[step].color),
                    modifier = Modifier.align(Alignment.Center).size(84.dp).rotate(sin(local * 2f) * 6f),
                )
                Text(
                    lesson.steps[step].label,
                    style = ZnakyType.headline,
                    color = stepColor(lesson.steps[step].color),
                    modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 18.dp),
                )
            }
            lesson.pill?.let {
                Text(it, style = ZnakyType.caption, color = c.textSecondary, modifier = Modifier.align(Alignment.BottomStart).padding(10.dp).clip(CircleShape).background(c.surfaceMuted).padding(horizontal = 10.dp, vertical = 4.dp))
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            lesson.steps.forEachIndexed { i, s ->
                Column(Modifier.weight(1f).clickable(role = Role.Button) { time = i * stepLen + 0.01f }, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(Modifier.fillMaxWidth().height(5.dp).clip(CircleShape).background(c.surfaceMuted)) {
                        val w = if (i < step) 1f else if (i == step) frac else 0f
                        Box(Modifier.fillMaxWidth(w.coerceIn(0f, 1f)).height(5.dp).clip(CircleShape).background(stepColor(s.color)))
                    }
                    Text(s.label, style = ZnakyType.caption, color = if (i == step) c.textPrimary else c.textTertiary, maxLines = 1)
                }
            }
        }
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(c.surface).padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(stepColor(lesson.steps[step].color).copy(alpha = 0.18f)), contentAlignment = Alignment.Center) {
                Icon(painterResource(if (voice) DsR.drawable.ph_bell else DsR.drawable.ph_x), contentDescription = null, tint = stepColor(lesson.steps[step].color), modifier = Modifier.size(18.dp))
            }
            Column(Modifier.weight(1f)) {
                Text("${step + 1}. ${lesson.steps[step].label}", style = ZnakyType.footnote, color = c.textTertiary)
                Text(lesson.steps[step].text, style = ZnakyType.callout, color = c.textPrimary)
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
            SmallButton("${speed}×", "Швидкість") { speed = if (speed == 1) 2 else 1 }
            RoundIcon(DsR.drawable.ph_caret_left, "Попередній крок") { time = ((step - 1 + n) % n) * stepLen + 0.01f }
            Box(
                Modifier.size(60.dp).clip(CircleShape).background(c.success).clickable(role = Role.Button, onClickLabel = if (playing) "Пауза" else "Грати") { playing = !playing },
                contentAlignment = Alignment.Center,
            ) {
                if (playing) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(Modifier.size(6.dp, 20.dp).clip(CircleShape).background(Color.White))
                        Box(Modifier.size(6.dp, 20.dp).clip(CircleShape).background(Color.White))
                    }
                } else {
                    Icon(painterResource(DsR.drawable.ph_play), contentDescription = null, tint = Color.White, modifier = Modifier.size(26.dp))
                }
            }
            RoundIcon(DsR.drawable.ph_caret_right, "Наступний крок") { time = ((step + 1) % n) * stepLen + 0.01f }
            RoundIcon(if (voice) DsR.drawable.ph_speaker_high else DsR.drawable.ph_speaker_slash, if (voice) "Озвучка увімкнена" else "Озвучка вимкнена") { voice = !voice }
        }
    }
}

@Composable
private fun SmallButton(text: String, label: String, onClick: () -> Unit) {
    val c = ZnakyTheme.colors
    Box(
        Modifier.heightIn(min = 40.dp).clip(RoundedCornerShape(12.dp)).background(c.surface).clickable(role = Role.Button, onClickLabel = label, onClick = onClick).padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center,
    ) { Text(text, style = ZnakyType.footnote, color = c.textSecondary) }
}

@Composable
private fun RoundIcon(icon: Int, label: String, onClick: () -> Unit) {
    val c = ZnakyTheme.colors
    Box(Modifier.size(44.dp).clip(CircleShape).background(c.surface).clickable(role = Role.Button, onClickLabel = label, onClick = onClick), contentAlignment = Alignment.Center) {
        Icon(painterResource(icon), contentDescription = label, tint = c.textSecondary, modifier = Modifier.size(20.dp))
    }
}

/** Ring of step dots with a moving highlight, for lessons without a drawn mechanism. */
private fun DrawScope.genericStage(step: Int, n: Int, frac: Float, color: Color, time: Float) {
    val center = Offset(size.width / 2, size.height / 2 - 8.dp.toPx())
    val r = size.minDimension * 0.34f
    drawCircle(color.copy(alpha = 0.08f), r * (1.05f + 0.05f * sin(time * 3f)), center)
    drawCircle(color.copy(alpha = 0.35f), r, center, style = Stroke(3.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), -time * 40f)))
    repeat(n) { i ->
        val a = (-90f + 360f * i / n) * PI.toFloat() / 180f
        val p = Offset(center.x + cos(a) * r, center.y + sin(a) * r)
        drawCircle(if (i <= step) color else Color.Gray.copy(alpha = 0.3f), if (i == step) 9.dp.toPx() else 6.dp.toPx(), p)
    }
    val a0 = (-90f + 360f * (step + frac) / n) * PI.toFloat() / 180f
    drawCircle(color, 4.dp.toPx(), Offset(center.x + cos(a0) * r, center.y + sin(a0) * r))
}

/** Piston height from top dead centre for crank angle [deg]: 0 at TDC, 1 at BDC (rod = 1.8 × stroke). */
private fun pistonDrop(deg: Float): Float {
    val a = deg * PI.toFloat() / 180f
    val r = 0.5f
    val l = 1.8f
    return r * (1 - cos(a)) + l - sqrt(l * l - r * r * sin(a) * sin(a))
}

/** A four-stroke cylinder in section: valves, spark, piston, rod and crank turning with [angle] (0..720). */
private fun DrawScope.singleCylinder(angle: Float, dark: Boolean) {
    val w = size.width
    val h = size.height
    val metal = if (dark) Color(0xFF5B6270) else Color(0xFFB8C0CC)
    val line = if (dark) Color(0xFFD5DAE2) else Color(0xFF3B4352)
    val bore = w * 0.34f
    val x0 = w / 2 - bore / 2
    val top = h * 0.16f
    val stroke = h * 0.26f
    val cyl = h * 0.5f
    val phase = ((angle % 720f) + 720f) % 720f
    val gas = when {
        phase < 180f -> Color(0xFF4F8DF0).copy(alpha = 0.25f)
        phase < 360f -> Color(0xFF8E7BEA).copy(alpha = 0.25f + 0.35f * (phase - 180f) / 180f)
        phase < 540f -> Color(0xFFF08A4B).copy(alpha = 0.75f - 0.4f * (phase - 360f) / 180f)
        else -> Color(0xFF9AA3AF).copy(alpha = 0.4f)
    }
    val pistonY = top + pistonDrop(phase) * stroke + 10.dp.toPx()
    // Head and walls.
    drawRect(metal, Offset(x0 - 14.dp.toPx(), top - 26.dp.toPx()), Size(bore + 28.dp.toPx(), 26.dp.toPx()))
    drawRect(metal, Offset(x0 - 14.dp.toPx(), top), Size(14.dp.toPx(), cyl))
    drawRect(metal, Offset(x0 + bore, top), Size(14.dp.toPx(), cyl))
    // Gas between head and piston.
    drawRect(gas, Offset(x0, top), Size(bore, pistonY - top))
    // Valves: intake (left) opens during intake, exhaust (right) during exhaust.
    fun lift(open: Boolean, from: Float) = if (open) sin(((phase - from) / 180f) * PI.toFloat()) * 9.dp.toPx() else 0f
    val inLift = lift(phase < 180f, 0f)
    val exLift = lift(phase >= 540f, 540f)
    listOf(Triple(x0 + bore * 0.26f, inLift, Color(0xFF4F8DF0)), Triple(x0 + bore * 0.74f, exLift, Color(0xFF9AA3AF))).forEach { (vx, l, col) ->
        drawLine(line, Offset(vx, top - 40.dp.toPx() + l), Offset(vx, top + l - 2.dp.toPx()), 3.dp.toPx())
        drawLine(col, Offset(vx - 12.dp.toPx(), top + l), Offset(vx + 12.dp.toPx(), top + l), 5.dp.toPx(), StrokeCap.Round)
    }
    // Spark plug with a flash at the start of the power stroke.
    val sx = w / 2
    drawRect(line, Offset(sx - 4.dp.toPx(), top - 44.dp.toPx()), Size(8.dp.toPx(), 22.dp.toPx()))
    if (phase in 355f..400f) {
        drawCircle(Color(0xFFFFC53D), 14.dp.toPx(), Offset(sx, top + 6.dp.toPx()))
        drawCircle(Color.White, 6.dp.toPx(), Offset(sx, top + 6.dp.toPx()))
    }
    // Piston, rod, crank.
    drawRoundRect(if (dark) Color(0xFF8B93A1) else Color(0xFF7B8494), Offset(x0 + 2.dp.toPx(), pistonY), Size(bore - 4.dp.toPx(), h * 0.09f), CornerRadius(4.dp.toPx()))
    val pin = Offset(w / 2, pistonY + h * 0.045f)
    val crank = Offset(w / 2, top + cyl + h * 0.14f)
    val a = phase * PI.toFloat() / 180f
    val cr = stroke / 2
    val crankPin = Offset(crank.x + sin(a) * cr, crank.y - cos(a) * cr)
    drawCircle(metal, cr + 16.dp.toPx(), crank)
    drawLine(line, pin, crankPin, 7.dp.toPx(), StrokeCap.Round)
    drawCircle(line, 6.dp.toPx(), crankPin)
    drawCircle(line, 5.dp.toPx(), crank)
}

/** An inline four in a row: same crank, firing order 1-3-4-2. */
private fun DrawScope.fourCylinders(angle: Float, dark: Boolean) {
    val offsets = listOf(0f, 540f, 180f, 360f) // cylinders 1..4 relative to cylinder 1 (1-3-4-2)
    val metal = if (dark) Color(0xFF5B6270) else Color(0xFFB8C0CC)
    val w = size.width
    val h = size.height
    val bore = w * 0.17f
    val gap = w * 0.04f
    val start = (w - 4 * bore - 3 * gap) / 2
    val top = h * 0.22f
    val stroke = h * 0.22f
    drawRect(metal, Offset(start - 8.dp.toPx(), top - 18.dp.toPx()), Size(4 * bore + 3 * gap + 16.dp.toPx(), 18.dp.toPx()))
    offsets.forEachIndexed { i, off ->
        val phase = (((angle - off) % 720f) + 720f) % 720f
        val x = start + i * (bore + gap)
        val py = top + pistonDrop(phase) * stroke
        val gas = when {
            phase < 180f -> Color(0xFF4F8DF0).copy(alpha = 0.3f)
            phase < 360f -> Color(0xFF8E7BEA).copy(alpha = 0.45f)
            phase < 540f -> Color(0xFFF08A4B).copy(alpha = 0.8f)
            else -> Color(0xFF9AA3AF).copy(alpha = 0.45f)
        }
        drawRect(gas, Offset(x, top), Size(bore, py - top))
        drawRect(metal.copy(alpha = 0.5f), Offset(x, top), Size(bore, h * 0.5f), style = Stroke(2.dp.toPx()))
        drawRoundRect(Color(0xFF7B8494), Offset(x + 2.dp.toPx(), py), Size(bore - 4.dp.toPx(), h * 0.07f), CornerRadius(3.dp.toPx()))
        if (phase in 355f..410f) drawCircle(Color(0xFFFFC53D), 9.dp.toPx(), Offset(x + bore / 2, top + 6.dp.toPx()))
    }
    drawLine(metal, Offset(start, h * 0.86f), Offset(start + 4 * bore + 3 * gap, h * 0.86f), 8.dp.toPx(), StrokeCap.Round)
}

private class Quiz(val question: String, val quote: String?, val options: List<String>, val answer: String, val explain: String)

private fun makeQuiz(system: OverviewSystem, lesson: OverviewLesson?): Quiz? {
    if (lesson != null && lesson.steps.size >= 2) {
        val s = lesson.steps.random()
        val opts = lesson.steps.map { it.label }.distinct().shuffled().take(4).let { if (s.label in it) it else it.dropLast(1) + s.label }.shuffled()
        return Quiz("Про який етап ідеться?", s.text, opts, s.label, "Так, це «${s.label}».")
    }
    val card = system.card ?: return null
    return Quiz(card.q, null, card.options.shuffled(), card.options.first(), card.text)
}

@Composable
private fun QuizCard(quiz: Quiz, alreadyDone: Boolean, onPassed: () -> Unit) {
    val c = ZnakyTheme.colors
    var picked by remember(quiz) { mutableStateOf<String?>(null) }
    var open by remember(quiz) { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (!open) {
            ZButton(if (alreadyDone) "Міні-тест ще раз" else "Міні-тест", onClick = { open = true }, modifier = Modifier.fillMaxWidth())
        }
        AnimatedVisibility(open) {
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(c.surface).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("Міні-тест", style = ZnakyType.footnote, color = c.textTertiary)
                Text(quiz.question, style = ZnakyType.headline, color = c.textPrimary)
                if (quiz.quote != null) Text("«${quiz.quote}»", style = ZnakyType.callout, color = c.textSecondary)
                quiz.options.forEachIndexed { i, o ->
                    val isPicked = picked == o
                    val right = o == quiz.answer
                    val (bg, fg) = when {
                        picked != null && right -> c.successTint to c.success
                        isPicked -> c.errorTint to c.error
                        else -> c.surfaceMuted to c.textPrimary
                    }
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(14.dp)).background(bg)
                            .clickable(enabled = picked == null || !(picked == quiz.answer), role = Role.Button) {
                                picked = o
                                if (right) onPassed()
                            }.padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("${"АБВГ"[i]}  ", style = ZnakyType.footnote, color = c.textTertiary)
                        Text(o, style = ZnakyType.bodyStrong, color = fg, modifier = Modifier.weight(1f))
                        if (picked != null && right) Icon(painterResource(DsR.drawable.ph_check_circle), contentDescription = "Правильно", tint = c.success, modifier = Modifier.size(20.dp))
                    }
                }
                when {
                    picked == quiz.answer -> Text(if (quiz.quote != null) quiz.explain else "Так! Систему вивчено.", style = ZnakyType.subhead, color = c.success)
                    picked != null -> Text("Не зовсім. Ще одна спроба", style = ZnakyType.subhead, color = c.error)
                }
            }
        }
    }
}
