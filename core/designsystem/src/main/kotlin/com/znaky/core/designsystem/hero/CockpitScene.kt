package com.znaky.core.designsystem.hero

import android.provider.Settings
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalContext
import com.znaky.core.model.Vehicle
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sin

/*
 * «За кермом» (Maks, 2026-12-28): the first launch seen from the driver's seat. The road or the water runs
 * towards the viewer and bends, and the steering wheel, the handlebar or the ship's wheel turns with it.
 * Own drawing, in units of a picture [COCKPIT_W] wide and [COCKPIT_H] high.
 */

/** Width of the picture in its own units: it always fills the width of the screen. */
const val COCKPIT_W = 390f
private const val COCKPIT_H = 546f

/** A lower picture hides the dashboard first, but never more than this: the road and the sky have to stay. */
private const val MAX_CUT = 130f

/** Rows from the horizon to where the road reaches the viewer. */
private const val NEAR_Y = 520f
private const val HORIZON_Y = 255f
private const val HALF_ROAD = 250f

/** One loop. Every motion repeats a whole number of times in it, so the end is not visible. */
private const val LOOP_S = 28f

/** Trees and buoys stand this far apart in depth, dashes 1 apart, waves [WAVE_STEP]. */
private const val ITEMS = 14
private const val ITEM_STEP = 0.9f
private const val WAVES = 22
private const val WAVE_STEP = 0.62f

/** A moment with the road slightly bent, for phones with animations turned off. */
private const val STILL_T = 0.55f

private const val TAU = 2f * PI.toFloat()

/** Colours of the landscape: a clear morning in the light theme, sunset in the dark one. */
private class CockpitInk(val dark: Boolean) {
    private fun of(light: Long, night: Long) = Color(if (dark) night else light)

    val skyTop = of(0xFF8FBDEB, 0xFF3A3F6E)
    val skyMiddle = of(0xFFC9DEF0, 0xFF8272A8)
    val sky = Brush.verticalGradient(listOf(skyTop, skyMiddle, of(0xFFFBE6C6, 0xFFF0A99A)), 0f, HORIZON_Y)
    val sun = of(0xFFFFE39A, 0xFFFFD59A)
    private val glowColor = of(0xFFFFF1C9, 0xFFFFC59A)
    val glow = Brush.radialGradient(listOf(glowColor.copy(alpha = 0.95f), glowColor.copy(alpha = 0f)), SunAt, 150f)
    val hillFar = of(0xFFB9CDBF, 0xFF7C6C9C).copy(alpha = 0.8f)
    val hill = of(0xFF93B79D, 0xFF574F80)
    val ground = Brush.verticalGradient(listOf(of(0xFFA9CB98, 0xFF5A5583), of(0xFF7FB07A, 0xFF3C3C62)), HORIZON_Y, NEAR_Y)
    val water = Brush.verticalGradient(listOf(of(0xFFA5D8E6, 0xFFB98AA6), of(0xFF4FA9C9, 0xFF41507F)), HORIZON_Y, NEAR_Y)
    val asphalt = of(0xFF747E93, 0xFF3B3B57)
    val road = Brush.verticalGradient(listOf(of(0xFF9AA3B5, 0xFF5C5A7C), asphalt), HORIZON_Y, NEAR_Y)
    val roadEdge = of(0xFFEEF1F5, 0xFFA79FC0)
    val dash = of(0xFFFFFFFF, 0xFFF4E6D8)
    val tree = of(0xFF5E9B72, 0xFF474874)
    val treeDeep = of(0xFF4C8763, 0xFF36385F)
    val trunk = of(0xFF8B6B55, 0xFF2E2C4A)
    val cloud = of(0xFFFFFFFF, 0xFFB9A3CC)

    /** The light roof lining keeps the dark icons of the status bar readable. */
    val roof = of(0xFFE3E7EE, 0xFF1B1F2E)
    val roofShade = of(0xFFC3CAD7, 0xFF2C3147)
    val frame = of(0xFF333C52, 0xFF1B1F2E)
    val panel = Brush.verticalGradient(listOf(of(0xFF66718C, 0xFF3B4059), of(0xFF454F68, 0xFF23273A)), 340f, COCKPIT_H)
    val rim = of(0xFF2B3347, 0xFF1C2032)
    val spokes = of(0xFF46516B, 0xFF3A4060)
    val hub = of(0xFF6C7893, 0xFF565D80)
    val screen = of(0xFFDCE9FB, 0xFF34406A)
    val metal = of(0xFFAEB8CB, 0xFF8A8FB0)
    val tank = Brush.verticalGradient(listOf(of(0xFF6F9BEF, 0xFF6A86D6), of(0xFF3E68C4, 0xFF3E55A0)), 452f, COCKPIT_H)
    val hull = Brush.verticalGradient(listOf(of(0xFFFFFFFF, 0xFFC7C2DA), of(0xFFD5DEE8, 0xFF8580A6)), 306f, 520f)
    val deck = of(0xFFE9C79E, 0xFF8E7FA8)
    val rail = of(0xFF8FA0B8, 0xFFDAD5EA)

    companion object {
        val SunAt = Offset(255f, HORIZON_Y - 34f)
    }
}

private val Blue = Color(0xFF5E8DEB)
private val Coral = Color(0xFFEC6A5E)
private val Glass = Color(0xFFDDEBFF)
private val Wood = Color(0xFFB87443)
private val WoodLight = Color(0xFFC98552)

private fun svg(data: String): Path = PathParser().parsePathString(data).toPath()

private fun line(width: Float) = Stroke(width, cap = StrokeCap.Round)

/** Shapes that never change; [work] is refilled on every frame instead of making new paths. */
private class CockpitShapes {
    val hillFar = svg("M-20 257V225Q40 191 100 221T215 225T320 211T410 227V257Z")
    val hill = svg("M-20 257V243Q50 219 120 242T260 243T410 235V257Z")
    val fir = listOf(svg("M0 -150L30 -84H-30Z"), svg("M0 -118L38 -48H-38Z"), svg("M0 -82L46 -12H-46Z"))
    val buoy = svg("M-20 0L-11 -52H11L20 0Z")
    val buoyBand = svg("M-15 -30L-12 -44H12L15 -30Z")
    val wave = svg("M-1 0Q-0.5 -0.13 0 0T1 0")

    /** One outline: the cloud is translucent, separate circles would show through each other. */
    val cloud = Path().apply {
        addRoundRect(RoundRect(-46f, -9f, 46f, 11f, CornerRadius(10f)))
        addOval(Rect(Offset(-14f, -10f), 17f))
        addOval(Rect(Offset(12f, -14f), 22f))
    }

    // Car
    val roof = svg("M0 0H390V26Q195 40 0 26Z")
    val dashboard = svg("M0 384Q60 366 130 366Q195 344 262 366Q330 366 390 384V600H0Z")
    val dashboardEdge = svg("M0 386Q60 368 130 368Q195 346 262 368Q330 368 390 386")
    val route = svg("M310 450Q312 424 332 424T352 402")
    val vents = svg("M20 410H70M20 417H70M20 424H70")
    val wheelSpokes = svg("M100 474Q195 440 290 474L286 496Q236 494 222 560H168Q154 494 104 496Z")
    val wheelTop = svg("M181 373.9A105 105 0 0 1 209 373.9")
    val smile = svg("M181 484Q195 497 209 484")
    val mirror = Path().apply { addRoundRect(RoundRect(186f, 54f, 302f, 84f, CornerRadius(12f))) }
    val mirrorHill = svg("M186 84V72Q215 62 245 72T302 70V84Z")
    val mirrorRoad = svg("M238 72H250L268 84H220Z")

    // Motorcycle
    val sideMirror = Path().apply { addOval(Rect(-36f, -23f, 36f, 23f)) }
    val sideMirrorHill = svg("M-40 5Q0 -12 40 4V30H-40Z")
    val sideMirrorRoad = svg("M-5 2H5L22 26H-22Z")
    val visor = svg("M138 420Q142 330 195 322Q248 330 252 420Z")
    val visorShine = svg("M146 408Q152 342 195 334")
    val bar = svg("M10 440Q90 412 140 428H250Q300 412 380 440")
    val gripLeft = svg("M-6 446Q34 431 74 424")
    val gripRight = svg("M396 446Q356 431 316 424")
    val levers = svg("M84 402Q50 398 20 414M306 402Q340 398 370 414")
    val tank = svg("M112 520Q112 456 195 452Q278 456 278 520V600H112Z")
    val tankShine = svg("M134 500Q140 470 180 464")

    // Boat
    val hull = svg("M195 306Q262 350 330 430L346 600H44L60 430Q128 350 195 306Z")
    val deck = svg("M195 332Q248 368 298 432H92Q142 368 195 332Z")
    val planks = svg("M195 332V432M160 360V432M230 360V432M126 392V432M264 392V432")
    val rail = svg("M60 424Q128 338 195 296Q262 338 330 424")
    val railPosts = svg("M195 296V310M128 352V368M262 352V368")
    val board = svg("M0 430Q195 396 390 430V600H0Z")
    val boardEdge = svg("M0 432Q195 398 390 432")
    val needleNorth = svg("M334 446L340 464H328Z")
    val needleSouth = svg("M334 482L340 464H328Z")

    val work = Path()
}

/**
 * The view from the driver's seat of [vehicle], for the upper part of the first launch. It fills the width and is
 * anchored to the bottom, where the sheet covers its edge. With animations turned off in the phone's settings it stays still.
 */
@Composable
fun CockpitScene(vehicle: Vehicle, dark: Boolean, modifier: Modifier = Modifier) {
    val ink = remember(dark) { CockpitInk(dark) }
    val shapes = remember { CockpitShapes() }
    val context = LocalContext.current
    val statusBar = WindowInsets.statusBars
    val still = remember { Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f }
    val clock: State<Float> = if (still) {
        remember { mutableFloatStateOf(STILL_T) }
    } else {
        rememberInfiniteTransition(label = "cockpit").animateFloat(
            initialValue = 0f,
            targetValue = LOOP_S,
            animationSpec = infiniteRepeatable(tween((LOOP_S * 1000).toInt(), easing = LinearEasing)),
            label = "cockpitClock",
        )
    }
    Canvas(modifier) {
        // Read in the draw phase only: the scene moves without recomposing the screen.
        val t = clock.value
        val k = size.width / COCKPIT_W
        val height = size.height / k
        val down = max(height - COCKPIT_H, -MAX_CUT)
        val roofDown = statusBar.getTop(this) / k
        // The road bends right and left, seven times in a loop.
        val bend = 70f * sin(t * TAU / 4f)
        clipRect {
            withTransform({ scale(k, k, pivot = Offset.Zero) }) {
                withTransform({ translate(0f, down) }) {
                    val lean = when (vehicle) {
                        Vehicle.CAR -> 0f
                        Vehicle.MOTO -> -bend * 0.05f
                        Vehicle.BOAT -> 1.4f * sin(t * TAU / 2f)
                    }
                    withTransform({
                        rotate(lean, Offset(195f, 300f))
                        scale(1.07f, 1.07f, Offset(195f, 260f))
                    }) { landscape(ink, shapes, vehicle == Vehicle.BOAT, t, bend, top = -down.coerceAtLeast(0f)) }
                }
                if (vehicle == Vehicle.CAR) {
                    // Side posts stretch between the roof and the dashboard.
                    val foot = 384f + down
                    shapes.work.run {
                        rewind()
                        moveTo(0f, 0f); lineTo(26f, roofDown + 28f); quadraticTo(12f, foot * 0.55f, 0f, foot); close()
                        moveTo(390f, 0f); lineTo(364f, roofDown + 28f); quadraticTo(378f, foot * 0.55f, 390f, foot); close()
                    }
                    drawPath(shapes.work, ink.roof)
                    withTransform({ translate(0f, roofDown) }) {
                        drawRect(ink.roof, Offset(0f, -roofDown), Size(COCKPIT_W, roofDown + 1f))
                        drawPath(shapes.roof, ink.roof)
                        // Too low a picture has no room for the mirror above the name.
                        if (height >= COCKPIT_MIRROR_H) rearMirror(ink, shapes)
                    }
                }
                withTransform({ translate(0f, down) }) {
                    when (vehicle) {
                        Vehicle.CAR -> car(ink, shapes, t, bend * 0.17f)
                        Vehicle.MOTO -> motorcycle(ink, shapes, t, bend * 0.0935f)
                        Vehicle.BOAT -> boat(ink, shapes, t, bend * 0.272f)
                    }
                }
            }
        }
    }
}

/** From this height in units of the picture the car has its mirror, above the name. */
const val COCKPIT_MIRROR_H = 430f

private fun roadX(p: Float, bend: Float, side: Float) = 195f + bend * (1f - p) * (1f - p) + side * HALF_ROAD * p

private fun roadY(p: Float) = HORIZON_Y + (NEAR_Y - HORIZON_Y) * p

/** [x] brought into 0 until [span]. */
private fun wrapped(x: Float, span: Float) = (x % span + span) % span

/** Sky, hills and the road or the water; [top] is where the picture begins: below zero on a tall screen. */
private fun DrawScope.landscape(ink: CockpitInk, shapes: CockpitShapes, water: Boolean, t: Float, bend: Float, top: Float) {
    val above = top - 80f
    drawRect(ink.skyTop, Offset(-40f, above), Size(470f, 1f - above))
    drawRect(ink.sky, Offset(-40f, 0f), Size(470f, HORIZON_Y + 2f))
    if (ink.dark) {
        for (i in 0 until 16) {
            drawCircle(
                Color.White.copy(alpha = 0.45f + 0.35f * sin(t * TAU * 9f / LOOP_S + i)),
                if (i % 3 == 0) 1.7f else 1f,
                Offset(((i * 83 + 31) % 390).toFloat(), top + (i * 47) % 150),
            )
        }
    }
    drawCircle(ink.glow, 150f, CockpitInk.SunAt)
    drawCircle(ink.sun, 30f, CockpitInk.SunAt)
    val drift = sin(t * TAU / LOOP_S)
    cloud(shapes.cloud, ink.cloud.copy(alpha = if (ink.dark) 0.3f else 0.85f), 62f + 26f * drift, 143f, 0.75f)
    cloud(shapes.cloud, ink.cloud.copy(alpha = if (ink.dark) 0.22f else 0.7f), 312f + 18f * drift, 105f, 0.55f)
    drawPath(shapes.hillFar, ink.hillFar)
    drawPath(shapes.hill, ink.hill)
    drawRect(if (water) ink.water else ink.ground, Offset(-40f, HORIZON_Y), Size(470f, 380f))
    if (water) waves(ink, shapes, t, bend) else road(ink, shapes, t, bend)
    roadside(ink, shapes, water, t, bend)
}

private fun DrawScope.cloud(shape: Path, color: Color, x: Float, y: Float, k: Float) {
    withTransform({ translate(x, y); scale(k, k, Offset.Zero) }) {
        drawPath(shape, color)
    }
}

private fun DrawScope.road(ink: CockpitInk, shapes: CockpitShapes, t: Float, bend: Float) {
    fun strip(half: Float): Path = shapes.work.apply {
        rewind()
        for (i in 0..24) {
            val p = (i / 24f).pow(1.6f) * 1.3f
            if (i == 0) moveTo(roadX(p, bend, -half), roadY(p)) else lineTo(roadX(p, bend, -half), roadY(p))
        }
        for (i in 24 downTo 0) {
            val p = (i / 24f).pow(1.6f) * 1.3f
            lineTo(roadX(p, bend, half), roadY(p))
        }
        close()
    }
    drawPath(strip(1.1f), ink.roadEdge)
    drawPath(strip(1f), ink.road)
    val run = t * 2f % 1f
    shapes.work.rewind()
    for (i in 14 downTo 0) {
        val z = i + 0.6f - run
        val far = 1f / (z + 0.45f)
        if (z + 0.45f < 0.75f) continue
        val near = 1f / z.coerceAtLeast(0.75f)
        shapes.work.run {
            moveTo(roadX(near, bend, -0.022f), roadY(near))
            lineTo(roadX(far, bend, -0.022f), roadY(far))
            lineTo(roadX(far, bend, 0.022f), roadY(far))
            lineTo(roadX(near, bend, 0.022f), roadY(near))
            close()
        }
    }
    drawPath(shapes.work, ink.dash)
}

private fun DrawScope.waves(ink: CockpitInk, shapes: CockpitShapes, t: Float, bend: Float) {
    // The path of the sun on the water.
    shapes.work.run {
        rewind()
        moveTo(221f, HORIZON_Y); lineTo(289f, HORIZON_Y); lineTo(330f, NEAR_Y); lineTo(150f, NEAR_Y); close()
    }
    drawPath(shapes.work, ink.sun.copy(alpha = 0.22f))
    val span = WAVES * WAVE_STEP
    for (i in 0 until WAVES) {
        val p = 1f / (wrapped(i * WAVE_STEP - t * 2f * span / LOOP_S, span) + 1f)
        val half = 70f * p + 6f
        withTransform({
            translate(roadX(p, bend, ((i * 37) % 23 - 11) / 8f), roadY(p))
            scale(half, half, Offset.Zero)
        }) { drawPath(shapes.wave, Color.White.copy(alpha = 0.3f + 0.4f * p), style = line((1f + 4f * p) / half)) }
    }
}

/** Trees with one road sign along the road, or buoys on the water: from the farthest to the nearest. */
private fun DrawScope.roadside(ink: CockpitInk, shapes: CockpitShapes, water: Boolean, t: Float, bend: Float) {
    val span = ITEMS * ITEM_STEP
    // Whole turns in a loop: the road passes twice as fast as the water.
    val run = t * (if (water) 2f else 4f) * span / LOOP_S
    fun depth(i: Int) = wrapped(i * ITEM_STEP - run, span) + 0.75f
    var farthest = 0
    for (i in 1 until ITEMS) if (depth(i) > depth(farthest)) farthest = i
    for (step in 0 until ITEMS) {
        val i = (farthest - step + ITEMS) % ITEMS
        val z = depth(i)
        val p = 1f / z
        val side = (if (i % 2 == 0) -1f else 1f) * if (water) (if (i % 4 > 1) 1.55f else 1.05f) else 1.5f + i % 3 * 0.42f
        // Far things come out of the haze instead of popping up.
        val a = ((span + 0.75f - z) / 2f).coerceIn(0f, 1f)
        withTransform({
            translate(roadX(p, bend, side), roadY(p))
            scale(p * 1.5f, p * 1.5f, Offset.Zero)
        }) {
            when {
                water -> if (i % 3 == 0) buoy(shapes, i % 2 == 0, a)
                i == 5 -> mainRoadSign(a)
                i % 3 == 1 -> {
                    drawOval(Color.Black.copy(alpha = 0.14f * a), Offset(-36f, -5f), Size(72f, 14f))
                    drawRect(ink.trunk.copy(alpha = a), Offset(-5f, -34f), Size(10f, 36f))
                    drawCircle(ink.tree.copy(alpha = a), 42f, Offset(0f, -70f))
                    drawCircle(Color.White.copy(alpha = 0.12f * a), 22f, Offset(-12f, -82f))
                }
                else -> {
                    drawOval(Color.Black.copy(alpha = 0.14f * a), Offset(-34f, -5f), Size(68f, 14f))
                    drawRect(ink.trunk.copy(alpha = a), Offset(-5f, -18f), Size(10f, 20f))
                    shapes.fir.forEachIndexed { n, part -> drawPath(part, (if (n == 1) ink.treeDeep else ink.tree).copy(alpha = a)) }
                }
            }
        }
    }
}

private fun DrawScope.mainRoadSign(a: Float) {
    drawRect(Color(0xFFC9CFDA).copy(alpha = a), Offset(-4f, -120f), Size(8f, 122f))
    rotate(45f, Offset(0f, -142f)) {
        drawRoundRect(Color.White.copy(alpha = a), Offset(-30f, -172f), Size(60f, 60f), CornerRadius(7f))
        drawRoundRect(Color(0xFFFFC93C).copy(alpha = a), Offset(-21f, -163f), Size(42f, 42f), CornerRadius(4f))
    }
}

private fun DrawScope.buoy(shapes: CockpitShapes, red: Boolean, a: Float) {
    val color = (if (red) Color(0xFFE0605A) else Color(0xFF4FAE86)).copy(alpha = a)
    drawOval(Color.White.copy(alpha = 0.5f * a), Offset(-34f, -5f), Size(68f, 14f))
    drawPath(shapes.buoy, color)
    drawPath(shapes.buoyBand, Color.White.copy(alpha = 0.85f * a))
    drawRect(color, Offset(-3f, -72f), Size(6f, 22f))
    drawCircle(Color(0xFFFFE39A).copy(alpha = a), 8f, Offset(0f, -76f))
}

/** A round gauge with its needle at [value] from 0 to 1. */
private fun DrawScope.gauge(center: Offset, r: Float, value: Float, needle: Color) {
    fun at(share: Float, k: Float): Offset {
        val a = PI.toFloat() * (0.8f + 1.4f * share)
        return center + Offset(cos(a) * r * k, sin(a) * r * k)
    }
    drawCircle(Color(0xFF5B667E), r + 4f, center)
    drawCircle(Color(0xFF1E2738), r, center)
    for (i in 0..8) drawLine(Color.White.copy(alpha = 0.75f), at(i / 8f, 0.72f), at(i / 8f, 0.86f), 1.8f)
    drawLine(needle, center, at(value, 0.7f), 3f, StrokeCap.Round)
    drawCircle(Color.White, 4f, center)
}

private val NeedleWarm = Color(0xFFFF8A7A)
private val NeedleCool = Color(0xFF8FD0FF)

private fun DrawScope.rearMirror(ink: CockpitInk, shapes: CockpitShapes) {
    drawRect(ink.frame, Offset(240f, 30f), Size(7f, 22f))
    drawRoundRect(ink.frame, Offset(180f, 48f), Size(128f, 42f), CornerRadius(17f))
    clipPath(shapes.mirror) {
        drawRect(ink.skyMiddle, Offset(186f, 54f), Size(116f, 30f))
        drawPath(shapes.mirrorHill, ink.hill)
        drawPath(shapes.mirrorRoad, ink.asphalt)
    }
}

private fun DrawScope.car(ink: CockpitInk, shapes: CockpitShapes, t: Float, turn: Float) {
    drawPath(shapes.dashboard, ink.panel)
    drawPath(shapes.dashboardEdge, Color.White.copy(alpha = 0.28f), style = Stroke(2f))
    drawRoundRect(ink.frame, Offset(286f, 392f), Size(92f, 66f), CornerRadius(13f))
    drawRoundRect(ink.screen, Offset(292f, 398f), Size(80f, 54f), CornerRadius(8f))
    drawPath(shapes.route, Blue, style = line(6f))
    drawCircle(Coral, 6f, Offset(352f, 408f))
    drawRoundRect(ink.frame, Offset(12f, 400f), Size(66f, 34f), CornerRadius(11f))
    drawPath(shapes.vents, Color.White.copy(alpha = 0.25f), style = Stroke(2f))
    gauge(Offset(160f, 410f), 25f, 0.35f + 0.12f * sin(t * TAU * 13f / LOOP_S), NeedleWarm)
    gauge(Offset(230f, 410f), 25f, 0.5f + 0.1f * sin(t * TAU * 9f / LOOP_S), NeedleCool)
    val hub = Offset(195f, 478f)
    rotate(turn, hub) {
        drawPath(shapes.wheelSpokes, ink.spokes)
        drawCircle(ink.rim, 104f, hub, style = Stroke(22f))
        drawCircle(Color.White.copy(alpha = 0.22f), 109f, hub, style = Stroke(3f))
        drawPath(shapes.wheelTop, Blue, style = Stroke(22f))
        drawCircle(ink.hub, 30f, Offset(195f, 482f))
        drawPath(shapes.smile, Color.White, style = line(4f))
        drawCircle(Color.White, 3.6f, Offset(185f, 474f))
        drawCircle(Color.White, 3.6f, Offset(205f, 474f))
    }
}

private fun DrawScope.motorcycle(ink: CockpitInk, shapes: CockpitShapes, t: Float, turn: Float) {
    rotate(turn, Offset(195f, 440f)) {
        for ((x, side) in SideMirrors) {
            drawLine(ink.frame, Offset(x, 356f), Offset(x + side * 34f, 420f), 7f, StrokeCap.Round)
            withTransform({ translate(x, 330f) }) {
                drawOval(ink.frame, Offset(-42f, -29f), Size(84f, 58f))
                clipPath(shapes.sideMirror) {
                    drawRect(ink.skyMiddle, Offset(-40f, -30f), Size(80f, 60f))
                    drawPath(shapes.sideMirrorHill, ink.hill)
                    drawPath(shapes.sideMirrorRoad, ink.asphalt)
                }
            }
        }
        drawPath(shapes.visor, Glass.copy(alpha = 0.38f))
        drawPath(shapes.visorShine, Color.White.copy(alpha = 0.7f), style = line(3f))
        drawPath(shapes.bar, ink.metal, style = line(13f))
        drawPath(shapes.gripLeft, ink.frame, style = line(27f))
        drawPath(shapes.gripRight, ink.frame, style = line(27f))
        drawPath(shapes.levers, Color(0xFFC6CEDC), style = line(6f))
        drawRoundRect(ink.panel, Offset(124f, 380f), Size(142f, 66f), CornerRadius(31f))
        gauge(Offset(162f, 411f), 26f, 0.42f + 0.12f * sin(t * TAU * 13f / LOOP_S), NeedleWarm)
        gauge(Offset(228f, 411f), 26f, 0.3f + 0.1f * sin(t * TAU * 9f / LOOP_S), NeedleCool)
        drawCircle(Color(0xFF5FD39A), 4f, Offset(195f, 392f))
    }
    drawPath(shapes.tank, ink.tank)
    drawPath(shapes.tankShine, Color.White.copy(alpha = 0.5f), style = line(5f))
    drawCircle(Color(0xFFD5DCE8), 15f, Offset(195f, 484f))
    drawCircle(Color(0xFF8C97AC), 9f, Offset(195f, 484f))
}

/** Where a mirror is and to which side its stem goes. */
private val SideMirrors = listOf(58f to 1f, 332f to -1f)

private fun DrawScope.boat(ink: CockpitInk, shapes: CockpitShapes, t: Float, turn: Float) {
    drawPath(shapes.hull, ink.hull)
    drawPath(shapes.deck, ink.deck)
    drawPath(shapes.planks, Color(0xFF8A5E3C).copy(alpha = 0.3f), style = Stroke(2f))
    drawPath(shapes.rail, ink.rail, style = Stroke(4f))
    drawPath(shapes.railPosts, ink.rail, style = Stroke(4f))
    drawLine(Color(0xFF8FA0B8), Offset(195f, 296f), Offset(195f, 262f), 3f)
    val flutter = 3f * sin(t * TAU * 27f / LOOP_S)
    shapes.work.run {
        rewind()
        moveTo(195f, 262f); quadraticTo(212f + flutter, 266f, 226f, 268f + flutter); lineTo(195f, 280f); close()
    }
    drawPath(shapes.work, Color(0xFFF08A4B))
    drawPath(shapes.board, ink.panel)
    drawPath(shapes.boardEdge, Color.White.copy(alpha = 0.3f), style = Stroke(2f))
    gauge(Offset(56f, 464f), 24f, 0.4f + 0.1f * sin(t * TAU * 9f / LOOP_S), NeedleCool)
    val compass = Offset(334f, 464f)
    drawCircle(Color(0xFFD9A15F), 28f, compass)
    drawCircle(Color(0xFFF7F3E8), 22f, compass)
    rotate(turn + 20f, compass) {
        drawPath(shapes.needleNorth, Color(0xFFE0605A))
        drawPath(shapes.needleSouth, Color(0xFF6C7893))
    }
    val hub = Offset(195f, 470f)
    rotate(turn, hub) {
        for (i in 0 until 8) rotate(i * 45f, hub) {
            drawLine(Wood, hub, Offset(195f, 385f), 9f)
            drawRoundRect(Wood, Offset(188f, 358f), Size(14f, 32f), CornerRadius(7f))
        }
        drawCircle(WoodLight, 70f, hub, style = Stroke(17f))
        drawCircle(Color.White.copy(alpha = 0.35f), 75f, hub, style = Stroke(2f))
        drawCircle(Color(0xFFE3B878), 20f, hub)
        drawCircle(Color(0xFFA9683C), 9f, hub)
    }
}
