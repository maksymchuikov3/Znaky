package com.znaky.feature.car

import android.provider.Settings
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.znaky.core.designsystem.R as DsR
import com.znaky.core.designsystem.theme.ZnakyTheme
import com.znaky.core.designsystem.theme.ZnakyType
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/** Plays a lesson: picture, step bars, spoken caption, and controls. A step ends when the voice has read it out, or, without voice, after the time it takes to read. */
@Composable
internal fun LessonPlayer(lesson: OverviewLesson, key: String, fullEngine: Boolean) {
    val c = ZnakyTheme.colors
    val context = LocalContext.current
    var playing by remember(lesson) { mutableStateOf(false) }
    var speed by remember { mutableIntStateOf(1) }
    var voice by remember(lesson) { mutableStateOf(false) }
    val n = lesson.steps.size
    val clock = remember(lesson) { LessonClock(lesson.steps.map { it.text }, lesson.period / n) }
    var portrait by remember(lesson, fullEngine) { mutableStateOf(true) }
    val step = clock.step
    val frac = clock.frac
    var unavailable by remember(lesson) { mutableStateOf(false) }
    var tts by remember(voice, lesson) { mutableStateOf<TextToSpeech?>(null) }
    // The step start being read out, its utterance, and the utterances the engine has finished or failed to say.
    var spokenRun by remember(lesson) { mutableIntStateOf(-1) }
    var utterance by remember(lesson) { mutableStateOf<String?>(null) }
    var finished by remember(lesson) { mutableStateOf<String?>(null) }
    var failed by remember(lesson) { mutableStateOf<String?>(null) }
    LaunchedEffect(clock, playing, speed) {
        var last = 0L
        while (playing) {
            withFrameNanos { now ->
                val speech = when {
                    !voice -> Speech.Off
                    utterance == null || spokenRun != clock.run -> Speech.Waiting
                    failed == utterance -> Speech.Off
                    finished == utterance -> Speech.Done
                    else -> Speech.Speaking
                }
                if (last != 0L) clock.tick((now - last) / 1e9f, speed, speech)
                last = now
            }
        }
    }
    val owner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    DisposableEffect(owner, lesson) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_PAUSE) {
                voice = false
                playing = false
            }
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }
    if (voice) DisposableEffect(lesson) {
        var active = true
        lateinit var engine: TextToSpeech
        engine = TextToSpeech(context) { status ->
            if (active) {
                if (status == TextToSpeech.SUCCESS && engine.setLanguage(Locale("uk", "UA")) >= 0) {
                    engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) = Unit
                        override fun onDone(utteranceId: String?) { finished = utteranceId }
                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) { failed = utteranceId }
                    })
                    tts = engine
                } else {
                    unavailable = true
                    voice = false
                }
            }
        }
        onDispose {
            active = false
            engine.stop()
            engine.shutdown()
        }
    }
    LaunchedEffect(clock.run, voice, playing, speed, tts) {
        utterance = null
        if (!voice) return@LaunchedEffect
        val engine = tts ?: return@LaunchedEffect
        if (playing && owner.lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED)) {
            val id = "step$step-${System.nanoTime()}"
            // 1× is the speech rate chosen in the phone's settings.
            engine.setSpeechRate(speed * Settings.Secure.getInt(context.contentResolver, Settings.Secure.TTS_DEFAULT_RATE, 100) / 100f)
            clock.rewind()
            spokenRun = clock.run
            utterance = id
            if (engine.speak(lesson.steps[step].text, TextToSpeech.QUEUE_FLUSH, null, id) != TextToSpeech.SUCCESS) failed = id
        } else {
            engine.stop()
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(Modifier.fillMaxWidth().aspectRatio(1.3f).clip(RoundedCornerShape(20.dp)).background(c.surface)) {
            val angle = (step + frac) / n * 720f
            if (portrait && !playing) {
                PartPortrait(if (fullEngine) "i4" else key, Modifier.fillMaxSize().clickable(role = Role.Button) { portrait = false })
            } else Canvas(Modifier.fillMaxSize().semantics { contentDescription = "Анімація: ${lesson.steps[step].label}" }) {
                when {
                    key == "ice" && fullEngine -> fourCylinders(angle + 360f, c.isDark)
                    key == "ice" -> singleCylinder(angle, c.isDark)
                    else -> mechanism(key, step, frac, c.isDark)
                }
            }
        }
        lesson.pill?.let {
            Text(if (key == "gearbox") "Синій — вхідний вал · Зелений — вихідний" else it, style = ZnakyType.caption, color = c.textSecondary)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            lesson.steps.forEachIndexed { i, s ->
                Column(Modifier.weight(1f).heightIn(min = 48.dp).clickable(role = Role.Button) { portrait = false; clock.goTo(i) }, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(Modifier.fillMaxWidth().height(5.dp).clip(CircleShape).background(c.surfaceMuted)) {
                        val w = if (i < step) 1f else if (i == step) frac else 0f
                        Box(Modifier.fillMaxWidth(w.coerceIn(0f, 1f)).height(5.dp).clip(CircleShape).background(stepColor(s.color)))
                    }
                    Text(s.label, style = ZnakyType.caption, color = if (i == step) c.textPrimary else c.textTertiary)
                }
            }
        }
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(c.surface).padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(Modifier.size(34.dp).clip(CircleShape).background(stepColor(lesson.steps[step].color).copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
                Text("${step + 1}", style = ZnakyType.headline, color = c.textPrimary)
            }
            Column(Modifier.weight(1f)) {
                Text(lesson.steps[step].label, style = ZnakyType.headline, color = c.textPrimary)
                Text(lesson.steps[step].text, style = ZnakyType.callout, color = c.textPrimary)
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
            SmallButton("${speed}×", "Швидкість") { speed = if (speed == 1) 2 else 1 }
            RoundIcon(DsR.drawable.ph_caret_left, "Попередній крок") { portrait = false; clock.goTo(step - 1) }
            Box(
                Modifier.size(60.dp).clip(CircleShape).background(c.primary).clickable(role = Role.Button, onClickLabel = if (playing) "Пауза" else "Грати") { portrait = false; playing = !playing }.semantics { contentDescription = if (playing) "Пауза" else "Грати" },
                contentAlignment = Alignment.Center,
            ) {
                if (playing) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(Modifier.size(6.dp, 20.dp).clip(CircleShape).background(c.onPrimary))
                        Box(Modifier.size(6.dp, 20.dp).clip(CircleShape).background(c.onPrimary))
                    }
                } else {
                    Icon(painterResource(DsR.drawable.ph_play), contentDescription = null, tint = c.onPrimary, modifier = Modifier.size(26.dp))
                }
            }
            RoundIcon(DsR.drawable.ph_caret_right, "Наступний крок") { portrait = false; clock.goTo(step + 1) }
            RoundIcon(if (voice) DsR.drawable.ph_speaker_high else DsR.drawable.ph_speaker_slash, if (voice) "Вимкнути озвучення" else "Увімкнути озвучення") {
                unavailable = false
                portrait = false
                voice = !voice
                if (voice) playing = true else tts?.stop()
            }
        }
        Text(
            when {
                unavailable -> "Українське озвучення недоступне"
                !voice -> "Озвучення вимкнено"
                tts == null -> "Підготовка озвучення…"
                !playing -> "Озвучення призупинено"
                else -> "Озвучення увімкнено"
            },
            style = ZnakyType.footnote,
            color = c.textSecondary,
            modifier = Modifier.align(Alignment.CenterHorizontally),
        )
    }
}

@Composable
private fun SmallButton(text: String, label: String, onClick: () -> Unit) {
    val c = ZnakyTheme.colors
    Box(
        Modifier.heightIn(min = 48.dp).clip(CircleShape).background(c.surface).clickable(role = Role.Button, onClickLabel = label, onClick = onClick).padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center,
    ) { Text(text, style = ZnakyType.footnote, color = c.textSecondary) }
}

@Composable
private fun RoundIcon(icon: Int, label: String, onClick: () -> Unit) {
    val c = ZnakyTheme.colors
    Box(Modifier.size(48.dp).clip(CircleShape).background(c.surface).clickable(role = Role.Button, onClickLabel = label, onClick = onClick), contentAlignment = Alignment.Center) {
        Icon(painterResource(icon), contentDescription = label, tint = c.textPrimary, modifier = Modifier.size(20.dp))
    }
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
