package com.znaky.feature.home

import android.content.Context
import android.graphics.BitmapFactory
import android.provider.Settings
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.znaky.core.art.Situations3D
import com.znaky.core.art.Traffic3D
import com.znaky.core.designsystem.art.drawArt
import com.znaky.core.designsystem.art.rememberArtCanvas
import com.znaky.core.designsystem.theme.ZnakyTheme
import com.znaky.core.designsystem.theme.ZnakyType
import com.znaky.core.model.Vehicle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.InputStream
import kotlin.math.abs
import kotlin.math.sin
import com.znaky.core.designsystem.R as DsR

/** The size the pictures are laid out in; a smaller place shrinks the whole picture, its letters too. */
private val PictureWidth = 342.dp
private val PictureHeight = 374.dp

/** The pictures of «Огляд ТЗ» belong to feature:car, the APK has one set of assets. Tests read them from its folder. */
internal var openTourAsset: (Context, String) -> InputStream = { context, path -> context.assets.open(path) }

/** The moving picture of [scene]. The clock starts when the page opens and stands while another page is open; [bottom] is under the sheet. */
@Composable
internal fun TourPicture(scene: TourScene, vehicle: Vehicle, active: Boolean, bottom: Dp, modifier: Modifier) {
    val dark = ZnakyTheme.colors.isDark
    // On the crossing both cars are in the picture then; the other scenes are complete.
    val time = rememberSceneTime(active, moment = if (scene == TourScene.SITUATIONS) 1.4f else 3f)
    val about = when (scene) {
        TourScene.THEORY -> if (vehicle.roadRules) "Сторінка правил, кнопка «Слухати» і словник" else "Уроки курсу і словник"
        TourScene.SITUATIONS -> "Тривимірне перехрестя: синє авто проїжджає першим, потім червоне"
        TourScene.OVERVIEW -> "Тривимірна модель транспорту і його вузли"
        TourScene.EXAM -> "Приклад результату: 18 із 20, складено".takeIf { vehicle.roadRules } ?: "Приклад результату: 8 із 10, складено"
    }
    val sky = when (scene) {
        TourScene.THEORY -> if (dark) listOf(Color(0xFF3A3F6E), Color(0xFF8D6F93)) else listOf(Color(0xFFC5DCF3), Color(0xFFF6E9D3))
        TourScene.SITUATIONS -> if (dark) listOf(Color(0xFF20263A), Color(0xFF20263A)) else listOf(Color(0xFFC9DEF0), Color(0xFFC9DEF0))
        TourScene.OVERVIEW -> if (dark) listOf(Color(0xFF20263A), Color(0xFF39435F)) else listOf(Color(0xFFD9E3F8), Color(0xFFF3F5FB))
        TourScene.EXAM -> if (dark) listOf(Color(0xFF2A3157), Color(0xFF5B4D77)) else listOf(Color(0xFFD5DDF8), Color(0xFFEFE3F0))
    }
    Box(modifier.background(Brush.verticalGradient(sky)).clipToBounds().clearAndSetSemantics { contentDescription = about }) {
        if (scene == TourScene.SITUATIONS) Crossing(time, Modifier.fillMaxSize())
        else Fitted(Modifier.fillMaxSize().statusBarsPadding().padding(bottom = bottom)) {
            when (scene) {
                TourScene.THEORY -> Theory(vehicle, time)
                TourScene.OVERVIEW -> Overview(vehicle, time)
                else -> Exam(vehicle, time)
            }
        }
    }
}

/** Seconds since the page opened. With animations turned off in the phone it is one telling moment. */
@Composable
private fun rememberSceneTime(active: Boolean, moment: Float): State<Float> {
    val context = LocalContext.current
    val still = remember { Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f }
    val time = remember { mutableFloatStateOf(if (still) moment else 0f) }
    LaunchedEffect(active, still) {
        if (!active || still) return@LaunchedEffect
        val start = withFrameNanos { it }
        while (true) withFrameNanos { time.floatValue = (it - start) / 1e9f }
    }
    return time
}

private fun ease(x: Float) = x.coerceIn(0f, 1f).let { it * it * (3 - 2 * it) }

/** Lays [content] out in the size of the design and shrinks it to the place there is. The phone's font does not change it: this is a picture. */
@Composable
private fun Fitted(modifier: Modifier, content: @Composable BoxScope.() -> Unit) {
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val density = LocalDensity.current.density
        val scale = minOf(maxWidth / PictureWidth, maxHeight / PictureHeight).coerceAtMost(1.25f)
        CompositionLocalProvider(LocalDensity provides Density(density * scale, 1f)) {
            Box(Modifier.requiredWidth(PictureWidth).requiredHeight(PictureHeight), content = content)
        }
    }
}

private fun Modifier.floating(time: State<Float>, phase: Float) = graphicsLayer { translationY = 4.dp.toPx() * sin(time.value * 2.4f + phase) }

private fun Modifier.plate(color: Color, shape: Shape) =
    shadow(10.dp, shape, ambientColor = Color(0x401B2540), spotColor = Color(0x401B2540)).clip(shape).background(color)

// ---------------------------------------------------------------- theory

@Composable
private fun BoxScope.Theory(vehicle: Vehicle, time: State<Float>) {
    val c = ZnakyTheme.colors
    Column(
        Modifier.align(Alignment.TopCenter).offset(y = 62.dp).size(262.dp, 270.dp)
            .graphicsLayer { rotationZ = -3f + 0.8f * sin(time.value * 1.2f) }
            .plate(c.surface, RoundedCornerShape(20.dp)).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (vehicle.roadRules) {
            Text("1. Загальні положення", style = ZnakyType.bodyStrong, color = c.textPrimary)
            // Word for word, the first sentence of the Rules.
            Text(
                "1.1. Ці Правила відповідно до Закону України «Про дорожній рух» встановлюють єдиний порядок дорожнього руху на всій території України.",
                style = ZnakyType.subhead.copy(lineHeight = 21.sp), color = c.textPrimary,
            )
            repeat(2) { Box(Modifier.fillMaxWidth().height(7.dp).clip(CircleShape).background(c.surfaceMuted)) }
        } else {
            Text("Уроки", style = ZnakyType.bodyStrong, color = c.textPrimary)
            listOf("Судно, документи і посвідчення", "Вихід у плавання і жилети", "Розходження та обгін").forEachIndexed { i, title ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(Modifier.size(26.dp).clip(CircleShape).background(c.primaryTint), contentAlignment = Alignment.Center) {
                        Text("${i + 1}", style = ZnakyType.footnote, color = c.link)
                    }
                    Text(title, style = ZnakyType.subhead, color = c.textPrimary)
                }
            }
        }
    }
    Chip(Modifier.align(Alignment.BottomEnd).offset((-14).dp, (-44).dp).floating(time, 2f)) {
        Image(painterResource(if (c.isDark) DsR.drawable.tile_ill_dict_dark else DsR.drawable.tile_ill_dict), null, Modifier.size(40.dp))
        Text("Словник", style = ZnakyType.bodyStrong, color = c.textPrimary)
    }
    if (vehicle.roadRules) Chip(Modifier.align(Alignment.BottomStart).offset(16.dp, (-22).dp).floating(time, 0f)) {
        Icon(painterResource(DsR.drawable.ph_headphones), null, tint = c.link, modifier = Modifier.size(20.dp))
        Text("Слухати", style = ZnakyType.bodyStrong, color = c.link)
        // The voice: five bars that move while the page is read aloud.
        Canvas(Modifier.size(24.dp, 16.dp)) {
            repeat(5) { i ->
                val h = size.height * (0.3f + 0.7f * abs(sin(time.value * 5f + i * 1.3f)))
                val x = size.width * (i + 0.5f) / 5
                drawLine(c.link, Offset(x, (size.height - h) / 2), Offset(x, (size.height + h) / 2), 2.dp.toPx(), StrokeCap.Round)
            }
        }
    }
}

@Composable
private fun Chip(modifier: Modifier, content: @Composable () -> Unit) = Row(
    modifier.plate(ZnakyTheme.colors.surface, RoundedCornerShape(24.dp)).padding(horizontal = 14.dp, vertical = 8.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp),
) { content() }

// ---------------------------------------------------------------- situations

/** The first scene of «Ситуації в 3D», drawn by the same engine: the car on the right goes first. */
@Composable
private fun Crossing(time: State<Float>, modifier: Modifier) {
    val dark = ZnakyTheme.colors.isDark
    val art = rememberArtCanvas()
    // The list of all situations takes time to build: not on the thread that draws the swipe.
    val ready by produceState<CrossingScene?>(null) {
        value = withContext(Dispatchers.Default) {
            val s = Situations3D.all.first()
            CrossingScene(s, Traffic3D.camera(s.stage, Traffic3D.View.TICKET, s.right.play), Traffic3D.lastFullFrame(s.stage, s.right.play))
        }
    }
    Canvas(modifier) {
        val scene = ready ?: return@Canvas
        // A short stop on the last frame, then from the start.
        val t = time.value % (scene.end + 1.2f)
        drawArt(art) {
            Traffic3D.draw(this, scene.situation.stage, scene.situation.right.play, minOf(t, scene.end), scene.camera, dark, paths = true, blinkPhase = time.value % 1f, labels = false, pins = true)
        }
    }
}

private class CrossingScene(val situation: Situations3D.Situation, val camera: Traffic3D.Camera, val end: Float)

// ---------------------------------------------------------------- the vehicle

/** Cells of overview3d/parts.webp, four in a row: brake, gearbox, engine and the rest. */
private val Vehicle.partCells: List<Int>
    get() = when (this) {
        Vehicle.CAR -> listOf(8, 4, 0)
        Vehicle.MOTO -> listOf(8, 12, 11)
        Vehicle.BOAT -> listOf(13, 14)
    }

@Composable
private fun rememberTourImage(name: String): State<ImageBitmap?> {
    val context = LocalContext.current
    return produceState<ImageBitmap?>(null, name) {
        value = withContext(Dispatchers.IO) {
            runCatching { openTourAsset(context, "overview3d/$name.webp").use { BitmapFactory.decodeStream(it)?.asImageBitmap() } }.getOrNull()
        }
    }
}

@Composable
private fun BoxScope.Overview(vehicle: Vehicle, time: State<Float>) {
    val c = ZnakyTheme.colors
    val theme = if (c.isDark) "dark" else "light"
    val glow = if (c.isDark) Color(0x667F97D2) else Color(0xB0FFFFFF)
    Canvas(Modifier.fillMaxSize()) {
        val center = Offset(size.width / 2, size.height * 0.46f)
        drawCircle(Brush.radialGradient(listOf(glow, glow.copy(alpha = 0f)), center, size.width * 0.55f), size.width * 0.55f, center)
    }
    // The motorcycle is higher than the others: smaller, so that the parts do not cover its wheels.
    val width = if (vehicle == Vehicle.MOTO) 326.dp else 392.dp
    val model = Modifier.align(Alignment.TopCenter).offset(y = 26.dp).requiredWidth(width).requiredHeight(width * (604f / 720f))
    when (vehicle) {
        // The petrol car and the electric one take turns: the body is the same, what is under it differs.
        Vehicle.CAR -> {
            val petrol by rememberTourImage("car_$theme")
            val electric by rememberTourImage("ev_$theme")
            fun change(): Float = (time.value % 6f).let { ease((it - 2.6f) / 0.5f) * (1 - ease((it - 5.5f) / 0.5f)) }
            petrol?.let { Image(it, null, model.graphicsLayer { alpha = 1f - change() }) }
            electric?.let { Image(it, null, model.graphicsLayer { alpha = change() }) }
        }
        else -> rememberTourImage(if (vehicle == Vehicle.MOTO) "moto_$theme" else "boat_$theme").value?.let { Image(it, null, model) }
    }
    Chip(Modifier.align(Alignment.TopStart).offset(16.dp, 52.dp).floating(time, 1f)) {
        Icon(painterResource(DsR.drawable.ph_arrows_clockwise), null, tint = c.link, modifier = Modifier.size(18.dp).graphicsLayer { rotationZ = time.value * 60f })
        Text("360°", style = ZnakyType.bodyStrong, color = c.link)
    }
    val parts by rememberTourImage("parts")
    Row(Modifier.align(Alignment.BottomCenter).padding(bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(25.dp)) {
        vehicle.partCells.forEachIndexed { i, cell ->
            Box(Modifier.floating(time, i * 2f).size(84.dp).plate(c.surface, RoundedCornerShape(24.dp)), contentAlignment = Alignment.Center) {
                Canvas(Modifier.size(68.dp)) {
                    val sheet = parts ?: return@Canvas
                    val side = sheet.width / 4
                    drawImage(
                        sheet, IntOffset(cell % 4 * side + 3, cell / 4 * side + 3), IntSize(side - 6, side - 6),
                        dstSize = IntSize(size.width.toInt(), size.height.toInt()), filterQuality = FilterQuality.High,
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------- the exam

/** The clock runs down, the answers fill in, then the result: an example. */
@Composable
private fun BoxScope.Exam(vehicle: Vehicle, time: State<Float>) {
    val c = ZnakyTheme.colors
    val road = vehicle.roadRules
    val count = if (road) 20 else 10
    val wrong = if (road) setOf(5, 13) else setOf(4, 9)
    // 18:00 to 12:40 while the answers come.
    val left by remember { derivedStateOf { (1080 - 320 * ease(time.value / 1.8f)).toInt() } }
    Column(
        Modifier.align(Alignment.TopCenter).offset(y = 58.dp).size(286.dp, 268.dp).plate(c.surface, RoundedCornerShape(24.dp)).padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Box(Modifier.size(140.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val w = 10.dp.toPx()
                val box = Size(size.width - w, size.height - w)
                val at = Offset(w / 2, w / 2)
                drawArc(c.surfaceMuted, 0f, 360f, false, at, box, style = Stroke(w))
                drawArc(c.link, -90f, 360f * left / 1200f, false, at, box, style = Stroke(w, cap = StrokeCap.Round))
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("${left / 60}:${(left % 60).toString().padStart(2, '0')}", style = ZnakyType.title.copy(fontSize = 30.sp, fontFeatureSettings = "tnum"), color = c.textPrimary)
                Text("залишилося", style = ZnakyType.footnote.copy(fontWeight = FontWeight.Normal), color = c.textSecondary)
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            (1..count).chunked(10).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    row.forEach { n ->
                        val bad = n in wrong
                        Box(
                            Modifier.weight(1f).height(22.dp).graphicsLayer { alpha = 0.18f + 0.82f * ease((time.value - 0.2f - n * 1.6f / count) / 0.2f) }
                                .clip(RoundedCornerShape(7.dp)).background(if (bad) Color(0xFFD8453B) else c.successTint),
                            contentAlignment = Alignment.Center,
                        ) { Text("$n", style = ZnakyType.caption, color = if (bad) Color.White else c.success, textAlign = TextAlign.Center) }
                    }
                }
            }
        }
        Row(
            Modifier.graphicsLayer { alpha = ease((time.value - 2f) / 0.35f) },
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("${count - wrong.size} із $count", style = ZnakyType.title2, color = c.textPrimary)
            Text(
                "Складено", style = ZnakyType.footnote, color = Color.White,
                modifier = Modifier.clip(RoundedCornerShape(9.dp)).background(Color(0xFF1B6B3D)).padding(horizontal = 10.dp, vertical = 4.dp),
            )
        }
    }
}
