package com.znaky.core.designsystem.hero

import android.provider.Settings
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.withInfiniteAnimationFrameNanos
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.znaky.core.designsystem.R
import com.znaky.core.model.LicenseCategory
import com.znaky.core.model.Vehicle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/*
 * The home hero picture in layers, so it can move gently: the far landscape sways a little
 * (parallax), clouds drift, and trees, guard-rail posts and road dashes run past. The vehicle always
 * stays in the middle of the picture with its wheels rolling; on water the waves run and the boat bobs
 * (Maks, 2026-12-24: vehicles must not leave the picture, the background moves).
 * On the home screen the vehicle also answers to touch, see HeroActions.kt.
 *
 * All coordinates are in the 1200×520 pixel space of the original scene (the SVG at 2×). The
 * background images are the original scenes with the vehicle, clouds, trees and moving road marks
 * taken out (see tools/hero/).
 */

private const val SCENE_W = 1200f
private const val SCENE_H = 520f

/**
 * Width of the drawn car in scene units: 2.025 × its 240-unit box. The vehicles are the near
 * foreground, so they are drawn large next to the far lighthouse and trees (Maks, 2026-12-14).
 */
private const val CAR_W = 486f

/**
 * The motorcycle and the boat pictures are scaled by these around the point they touch the ground or
 * water. The motorcycle is about half the car's length and a bit lower, like a real one (Maks, 2026-12-14).
 */
private const val MOTO_SCALE = 0.8f
private val MotoGround = Offset(600f, 424f)
private const val BOAT_SCALE = 1.15f
private val BoatWater = Offset(560f, 440f)

/**
 * How far things run to the left in one loop. The road is 52 dash steps = 88 post steps, the trees and
 * the waves one whole pattern each, so the loop is seamless. Trees are farther, so they run slower.
 */
private const val ROAD_RUN = 4576f
private const val TREES_SPAN = 1560f
private const val WAVES_SPAN = 1240f

/**
 * Wheel turn per loop in degrees: [ROAD_RUN] rolled on the car's and the motorcycle's wheels,
 * rounded to whole spoke steps (72°) so the loop is seamless.
 */
private const val CAR_SPIN = 72f * 106
private const val MOTO_SPIN = 72f * 114

/** The tall scene shows at most this many scene units across, so the vehicle fills most of a phone's width. */
private const val TALL_W = 542f

/** Rows of the scene that always stay visible in the tall scene: from above the rider's helmet and the flag to the bottom. */
private const val TALL_H = 340f

/** The sky above the tall scene fades into the picture down to this row. */
private const val SKY_FADE = 110f

/** One loop of the animation. Every motion repeats a whole number of times in it. */
private const val LOOP_MS = 16_000

/** The middle of the vehicle in an aside scene, as a share of the visible width right of the centre. */
private const val ASIDE_AT = 0.315f

/**
 * [ground]: where the vehicle touches the road or the water; [aside]: its size in an aside scene.
 * [top] and [bottom]: the rows the drawn vehicle takes, with its shadow, the rider and the rocking of the boat.
 */
internal enum class HeroKind(val ground: Offset, val aside: Float, val top: Float, val bottom: Float) {
    CAR(Offset(596f, 424f), 0.65f, 245f, 432f), MOTO(Offset(600f, 424f), 0.95f, 208f, 432f), BOAT(Offset(570f, 440f), 0.54f, 182f, 463f),
}

/** Rows kept under the vehicle in a low frame: the frame ends on the road, before the grass that starts at row 434. */
private const val UNDER = 2f

/** A low picture shows at least this many rows of the scene, so that the tallest vehicle, the boat, fits. */
private const val BANNER_ROWS = 300f

/** Height of a [width] wide low picture with the whole vehicle in it; a wider screen gets a higher one. */
fun heroBannerHeight(width: Dp): Dp = max(88f, width.value * BANNER_ROWS / SCENE_W).dp

/** First visible row when only [rows] of the scene fit: the middle of the scene, moved down until the vehicle is whole. */
internal fun heroTopRow(kind: HeroKind, rows: Float): Float =
    max((SCENE_H - rows) / 2f, min(kind.bottom + UNDER, SCENE_H) - rows)

/** Moves the vehicle to [x] and makes it smaller; null leaves it where it is. */
private inline fun DrawScope.placed(kind: HeroKind, x: Float?, crossinline draw: DrawScope.() -> Unit) {
    withTransform({
        if (x != null) {
            translate(x - kind.ground.x, 0f)
            scale(kind.aside, kind.aside, pivot = kind.ground)
        }
    }) { draw() }
}

private class HeroSpec(
    val kind: HeroKind,
    @DrawableRes val day: Int,
    @DrawableRes val night: Int,
    /** Cropped vehicle picture; null when the vehicle is drawn in code (the car). */
    @DrawableRes val vehicle: Int?,
    /** Where the cropped vehicle picture sits in the scene. */
    val vehicleAt: Offset,
    /** First row of the near layer: everything above it is the far landscape. */
    val horizon: Float,
    /** Night picture of the vehicle (e.g. with headlights on), if it differs from the day one. */
    @DrawableRes val vehicleNight: Int? = vehicle,
)

private val CarSpec = HeroSpec(HeroKind.CAR, R.drawable.hero_bg_car_day, R.drawable.hero_bg_car_night, null, Offset(353f, 246.7f), 348f)
private val MotoSpec = HeroSpec(HeroKind.MOTO, R.drawable.hero_bg_moto_day, R.drawable.hero_bg_moto_night, R.drawable.hero_veh_moto, Offset(446f, 252f), 348f)
private val BoatSpec = HeroSpec(HeroKind.BOAT, R.drawable.hero_bg_boat_day, R.drawable.hero_bg_boat_night, R.drawable.hero_veh_boat, Offset(293f, 219f), 352f)

private fun heroSpec(category: LicenseCategory) = when (category.vehicle) {
    Vehicle.BOAT -> BoatSpec
    Vehicle.MOTO -> MotoSpec
    Vehicle.CAR -> CarSpec
}

/** Colours of the parts drawn in code; the night ones are the SVG's, the day ones match the sunny repaint. */
private class HeroInk(dark: Boolean) {
    val cloud = if (dark) Color(0xFFFFE6D8).copy(alpha = 0.55f) else Color(0xFFA3D4F6)
    val post = if (dark) Color(0xFFE9C9C0) else Color(0xFF99A0AC)
    val dash = if (dark) Color(0xFFF6D7C4) else Color(0xFF9DA4AF)
    val wave = if (dark) Color(0xFFFFE7D6).copy(alpha = 0.55f) else Color(0xFF80CDE8)
    val tree = if (dark) Color(0xFF8A6186) else Color(0xFF6F9B5C)
    val treeLight = if (dark) Color(0xFF9B7496) else Color(0xFF82AC68)
    val trunk = if (dark) Color(0xFF7A5578) else Color(0xFF8A7560)
}

private val Shore = Color(0xFFA9C98A)
private val Tyre = Color(0xFF2B2F3A)
private val MotoRim = Color(0xFFC9CED6)

/** Wave crests of the original boat scene, in SVG units (half the scene pixels). */
private val Waves = listOf(
    0 to 186, 97 to 209, 194 to 232, 291 to 255, 388 to 208, 485 to 231, 582 to 254,
    79 to 207, 176 to 230, 273 to 253, 370 to 206, 467 to 229, 564 to 252, 61 to 205,
)

/**
 * The animated vehicle scene of the home hero. Fills [modifier] like ContentScale.Crop would, but a low
 * frame moves down to keep the wheels in it; a [tall] one
 * (the first launch) keeps the vehicle near the bottom and continues the sky upwards.
 * [aside] draws a smaller vehicle on the right, so that figures fit on the left.
 * With animations turned off in the phone's settings, or when [frozen] (small previews), it stays still.
 * A [playful] vehicle answers to touch: a tap plays a random action, holding speeds it up,
 * holding for five seconds lets it out over the screen when there is a [HeroStage]. This is only
 * for fun, so TalkBack does not need to know about it.
 */
@Composable
fun HeroScene(category: LicenseCategory, dark: Boolean, description: String, modifier: Modifier = Modifier, aside: Boolean = false, frozen: Boolean = false, tall: Boolean = false, playful: Boolean = false) {
    val spec = heroSpec(category)
    val background = ImageBitmap.imageResource(if (dark) spec.night else spec.day)
    val vehicle = (if (dark) spec.vehicleNight else spec.vehicle)?.let { ImageBitmap.imageResource(it) }
    val ink = remember(dark) { HeroInk(dark) }
    val sky = remember(background) { background.toPixelMap(startX = 2, startY = 2, width = 1, height = 1)[0, 0] }
    val context = LocalContext.current
    val still = frozen || remember {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
    val clock: State<Float> = if (still) {
        remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
    } else {
        rememberInfiniteTransition(label = "hero").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(LOOP_MS, easing = LinearEasing)),
            label = "heroClock",
        )
    }
    val motion = if (playful && !still) motions.getValue(spec.kind) else null
    Canvas(modifier.semantics { contentDescription = description }.then(if (motion != null) Modifier.touchable(motion, spec.kind, dark) else Modifier)) {
        // Read in the draw phase only: the scene moves without recomposing the home screen.
        val t = clock.value
        val pose = motion?.pose() ?: HeroPose(t)
        if (tall) {
            val k = max(min(size.width / TALL_W, size.height / TALL_H), size.width / SCENE_W)
            val top = size.height - SCENE_H * k
            clipRect {
                withTransform({
                    translate((size.width - SCENE_W * k) / 2f, top)
                    scale(k, k, pivot = Offset.Zero)
                }) {
                    drawScene(spec, background, vehicle, ink, dark, t, pose, null)
                }
                if (top > 0f) {
                    drawRect(Brush.verticalGradient(0f to sky, top / (top + SKY_FADE * k) to sky, 1f to sky.copy(alpha = 0f), endY = top + SKY_FADE * k), size = Size(size.width, top + SKY_FADE * k))
                }
            }
            return@Canvas
        }
        val s = max(size.width / SCENE_W, size.height / SCENE_H)
        withTransform({
            translate((size.width - SCENE_W * s) / 2f, -heroTopRow(spec.kind, size.height / s) * s)
            scale(s, s, pivot = Offset.Zero)
        }) {
            drawScene(spec, background, vehicle, ink, dark, t, pose, if (aside) SCENE_W / 2f + size.width / s * ASIDE_AT else null)
        }
    }
}

/** One for the whole run of the app, so that the actions do not start over when the home screen opens again. */
private val motions = HeroKind.entries.associateWith { HeroMotion(it) }

/** The vehicle plays an action by itself only once after the app starts, to show that the picture is alive. */
private var greeted = false

private const val GREETING_AFTER_MS = 1_200L

/** A gap between frames longer than this (the app was in the background) does not count. */
private const val MAX_STEP_NS = 50_000_000L

/** Also the part that is scrolled out of the screen, unlike boundsInRoot. */
private fun LayoutCoordinates.boundsInRootUnclipped() = Rect(positionInRoot(), size.toSize())

/** Runs [motion] and passes touches to it. A vertical drag still scrolls the screen. */
@Composable
private fun Modifier.touchable(motion: HeroMotion, kind: HeroKind, dark: Boolean): Modifier {
    val haptics = LocalHapticFeedback.current
    val stage = LocalHeroStage.current
    val trip = remember(motion, dark) { HeroTrip(motion, kind, dark) }
    DisposableEffect(stage, trip) {
        stage?.trip = trip
        motion.travels = stage != null
        onDispose {
            if (stage?.trip === trip) stage.trip = null
        }
    }
    DisposableEffect(motion) { onDispose { motion.endTrip() } }
    LaunchedEffect(motion) {
        var last = 0L
        while (true) withInfiniteAnimationFrameNanos { now ->
            val wasHere = !motion.away
            if (last != 0L) motion.step(min(now - last, MAX_STEP_NS) / 1e9f, LOOP_MS / 1000f)
            if (wasHere && motion.away) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            last = now
        }
    }
    LaunchedEffect(motion) {
        if (greeted) return@LaunchedEffect
        delay(GREETING_AFTER_MS)
        greeted = true
        if (motion.current == null) motion.play()
    }
    return onGloballyPositioned { trip.frame = it.boundsInRootUnclipped() }.pointerInput(motion) {
        detectTapGestures(
            onPress = {
                motion.press()
                try {
                    tryAwaitRelease()
                } finally {
                    motion.release()
                }
            },
            onLongPress = { if (motion.hold()) haptics.performHapticFeedback(HapticFeedbackType.LongPress) },
            onTap = { motion.play() },
        )
    }
}

private fun DrawScope.drawScene(spec: HeroSpec, background: ImageBitmap, vehicle: ImageBitmap?, ink: HeroInk, dark: Boolean, t: Float, pose: HeroPose, asideX: Float?) {
    val wave = 2f * PI.toFloat() * t
    // Far landscape: a touch larger than the frame, swaying once per loop. Scaling around the
    // horizon keeps its bottom row where the near layer starts, so the seam never shows.
    clipRect(0f, 0f, SCENE_W, spec.horizon) {
        withTransform({
            translate(sin(wave) * 7f, 0f)
            scale(1.025f, 1.025f, pivot = Offset(SCENE_W / 2f, spec.horizon))
        }) {
            drawImage(background)
            drawClouds(ink.cloud, t)
        }
    }
    clipRect(0f, spec.horizon, SCENE_W, SCENE_H) { drawImage(background) }

    // The shore of the sunny boat scene the trees stand on; at sunset it is already in the background.
    if (spec.kind == HeroKind.BOAT && !dark) drawRect(Shore, Offset(0f, 324f), Size(SCENE_W, spec.horizon - 324f))
    drawTrees(ink, pose.phase, spec.horizon)
    if (spec.kind == HeroKind.BOAT) {
        drawBoat(spec, vehicle!!, ink, dark, t, pose, asideX)
        return
    }
    val run = pose.phase * ROAD_RUN
    for (k in 0..24) drawRect(ink.post, Offset(k * 52f - run % 52f, 354f), Size(6f, 18f))
    for (k in 0..14) drawRoundRect(ink.dash, Offset(k * 88f + 20f - run % 88f, 404f), Size(44f, 6f), CornerRadius(3f))
    val light = if (pose.on(HeroAction.CAR_BEAM) || pose.on(HeroAction.MOTO_BEAM)) beamLight(pose.at) else 0f
    dusk(light, dark)
    speedLines(pose.phase, pose.boost)
    val bump = wave(pose.phase * 56f) * 1.2f * pose.speed.coerceIn(0f, 1f)
    placed(spec.kind, asideX) {
        travelling(spec.kind, pose) {
            if (spec.kind == HeroKind.CAR) drawCar(spec, dark, pose, light, bump) else drawMoto(spec, vehicle!!, dark, pose, light, bump)
        }
    }
}

/** The side view of a vehicle where it is now: ahead at speed, turning away or coming back on a trip. */
private inline fun DrawScope.travelling(kind: HeroKind, pose: HeroPose, crossinline draw: DrawScope.() -> Unit) {
    val width = pose.trip?.let { tripWidth(it) ?: return } ?: 1f
    withTransform({
        translate(pose.boost * BOOST_AHEAD + (pose.trip?.let(::tripShift) ?: 0f), 0f)
        scale(width, 1f, pivot = kind.ground)
        rotate(sin(pose.seconds * 38f) * 0.7f * pose.tremble, pivot = kind.ground)
    }) { draw() }
}

/** How far ahead in the picture a vehicle gets at full speed. */
private const val BOOST_AHEAD = 34f

/** The onboarding sedan (Maks, 2026-12-06). */
private fun DrawScope.drawCar(spec: HeroSpec, dark: Boolean, pose: HeroPose, light: Float, bump: Float) {
    val v = CAR_W / 240f
    val a = pose.at
    val hop = if (pose.on(HeroAction.HOP)) pulse(a, 0.2f, 0.35f, 2.2f, 2.6f) else 0f
    val beat = wave((a - 0.2f) / 0.8f)
    val tilt = when {
        hop > 0f -> -beat * 4.2f * hop
        // The nose dips when the car brakes to a stop.
        pose.on(HeroAction.DOORS) -> pulse(a, 0.35f, 0.75f, 0.9f, 1.15f) * 1.1f
        else -> -pose.boost * 1.3f
    }
    translate(spec.vehicleAt.x, spec.vehicleAt.y) {
        drawOval(Color.Black.copy(alpha = 0.2f), Offset(14f * v, 88f * v), Size(216f * v, 12f * v))
        puffs(Offset(22f, 150f), pose.seconds, pose.boost)
        withTransform({
            translate(0f, -bump - abs(beat) * 15f * hop)
            rotate(tilt, Offset(249f, 150f))
        }) {
            sideCar(width = CAR_W, wheelAngle = pose.phase * CAR_SPIN, beam = dark && light == 0f, shadow = false)
            when (pose.action) {
                HeroAction.DOORS -> pulse(a, 1f, 1.55f, 3.05f, 3.55f).let { if (it > 0.004f) carDoors(v, it, pose.seconds) }
                HeroAction.BOOT -> {
                    pulse(a, 0.75f, 1.1f, 3.1f, 3.45f).let { if (it > 0.004f) carBoot(v, it) }
                    balloons(a)
                }
                HeroAction.REVERSE -> if (pose.speed < 0.35f) reverseLamp(v)
                HeroAction.HAZARD -> if (a < 2.7f && a % 0.68f < 0.38f) hazardLamps(v)
                else -> Unit
            }
            highBeam(Offset(219f * v, 56f * v), 470f, light)
        }
    }
}

private val RearWheel = Offset(496.2f, 383.9f)
private val FrontWheel = Offset(708.6f, 383.9f)

private fun DrawScope.drawMoto(spec: HeroSpec, vehicle: ImageBitmap, dark: Boolean, pose: HeroPose, light: Float, bump: Float) {
    val a = pose.at
    fun during(action: HeroAction, in0: Float, in1: Float, out0: Float, out1: Float) = if (pose.on(action)) pulse(a, in0, in1, out0, out1) else 0f
    val wheelie = during(HeroAction.WHEELIE, 0.15f, 0.75f, 1.75f, 2.4f)
    val stoppie = during(HeroAction.STOPPIE, 0.35f, 0.8f, 1.6f, 2.1f)
    val stand = during(HeroAction.STAND, 0.2f, 0.7f, 2f, 2.5f)
    val wave = during(HeroAction.WAVE, 0.1f, 0.5f, 2.1f, 2.6f)
    val jumps = pose.on(HeroAction.RAMP)
    val rear = if (jumps) rampRear(a) else 0f
    val base = (FrontWheel.x - RearWheel.x) * MOTO_SCALE
    val pitch = if (jumps) atan((rampFront(a) - rear) / base) * 180f / PI.toFloat() else 0f
    val angle = stoppie * 17f - wheelie * (29f + sin(pose.seconds * 7f) * 1.5f) - pose.boost * 2f - pitch
    if (jumps) ramp(a, dark)
    scale(MOTO_SCALE, MOTO_SCALE, pivot = MotoGround) {
        // Shadow on the road under the wheels that touch it.
        val shadow = 160f - wheelie * 72f - stoppie * 60f
        drawOval(Color.Black.copy(alpha = 0.2f), Offset(600f - wheelie * 62f + stoppie * 62f - shadow, 416f), Size(shadow * 2f, 16f))
        puffs(Offset(446f, 372f), pose.seconds, pose.boost)
        withTransform({
            translate(0f, -bump - rear / MOTO_SCALE)
            rotate(angle, Offset(if (stoppie > 0f) FrontWheel.x else RearWheel.x, MotoGround.y))
        }) {
            drawMotoWheel(RearWheel, pose.phase * MOTO_SPIN)
            drawMotoWheel(FrontWheel, pose.phase * MOTO_SPIN)
            wavingArm(wave, pose.seconds)
            drawImage(vehicle, spec.vehicleAt)
            motoRider(lean = pose.boost * 5f - wheelie * 3f, stand = stand, nod = -wave * 5f)
            highBeam(Offset(691f, 292f), 640f, light)
        }
    }
}

private fun DrawScope.drawBoat(spec: HeroSpec, vehicle: ImageBitmap, ink: HeroInk, dark: Boolean, t: Float, pose: HeroPose, asideX: Float?) {
    val a = pose.at
    val foam = if (dark) Color(0xFFFFF0E4) else Color.White
    // Crests run to the left; one loop moves them two whole pattern widths.
    val run = pose.phase * WAVES_SPAN * 2f
    Waves.forEachIndexed { i, (x0, y0) ->
        val x = wrap(x0 * 2f - run, WAVES_SPAN) - 40f
        val lift = sin(2f * PI.toFloat() * t * 4f + i) * 1.2f
        drawWave(ink.wave, Offset(x, y0 * 2f + lift))
    }
    if (pose.on(HeroAction.SEARCHLIGHT)) dusk(searchLight(a), dark)
    speedLines(pose.phase, pose.boost)
    val jumps = pose.on(HeroAction.JUMP)
    if (jumps) bigWave(a, dark, foam)
    val lift = if (jumps) sin(PI.toFloat() * ((a - 0.55f) / 0.85f).coerceIn(0f, 1f)) * 13f else 0f
    val bow = if (jumps) pulse(a, 0.1f, 0.6f, 0.75f, 1.15f) * 9f - pulse(a, 0.95f, 1.25f, 1.4f, 1.9f) * 5f else 0f
    val bob = wave(t * 8f) * 3f
    val tilt = sin(2f * PI.toFloat() * t * 8f + 0.9f) * 1.3f * (1f - pose.boost)
    placed(spec.kind, asideX) { travelling(spec.kind, pose) {
        withTransform({
            scale(BOAT_SCALE, BOAT_SCALE, pivot = BoatWater)
            rotate(tilt, pivot = Offset(580f, 400f))
            // The bow rises on a wave and at speed.
            rotate(-bow - pose.boost * 5f, pivot = Offset(480f, 390f))
            translate(0f, bob - lift)
        }) {
            if (pose.on(HeroAction.ANCHOR)) boatAnchor(a, pose.seconds, foam)
            drawImage(vehicle, spec.vehicleAt)
            when (pose.action) {
                HeroAction.HORN -> boatHorn(a)
                HeroAction.SEARCHLIGHT -> boatSearchlight(a)
                HeroAction.GULL -> gull(a)
                else -> Unit
            }
            motorFoam(pose.seconds, pose.boost, foam)
        }
    } }
    if (jumps) {
        splash(Offset(800f, 430f), (a - 1.25f) / 1.1f, 11, 95f, foam)
        splash(Offset(420f, 436f), (a - 1.3f) / 1.1f, 8, 60f, foam)
    }
    if (pose.on(HeroAction.DOLPHINS)) dolphins(a, foam)
}

/** [x] brought into 0 until [span]. */
private fun wrap(x: Float, span: Float) = (x % span + span) % span

/** Fir and round trees along the shore, running left behind everything near; cut at the [horizon] row. */
private fun DrawScope.drawTrees(ink: HeroInk, t: Float, horizon: Float) {
    fun at(x: Float) = wrap(x + 100f - t * TREES_SPAN, TREES_SPAN) - 100f
    fun fir(x0: Float, k: Float) {
        val x = at(x0)
        for ((top, half, bottom) in listOf(Triple(64f, 20f, 20f), Triple(36f, 24f, 0f))) {
            drawPath(
                Path().apply {
                    moveTo(x, horizon - top * k)
                    lineTo(x + half * k, horizon - bottom * k)
                    lineTo(x - half * k, horizon - bottom * k)
                    close()
                },
                ink.tree,
            )
        }
    }
    fun round(x0: Float, k: Float) {
        val x = at(x0)
        drawRect(ink.trunk, Offset(x - 5f * k, horizon - 30f * k), Size(10f * k, 30f * k))
        drawCircle(ink.tree, 29f * k, Offset(x, horizon - 45f * k))
        drawCircle(ink.treeLight, 12f * k, Offset(x - 10f * k, horizon - 53f * k))
    }
    clipRect(0f, 0f, SCENE_W, horizon) {
        fir(120f, 1f)
        fir(172f, 0.72f)
        round(470f, 0.75f)
        fir(720f, 0.85f)
        round(1080f, 1f)
        round(1148f, 0.74f)
        fir(1370f, 0.8f)
        fir(1415f, 1.05f)
    }
}

/** The two soft clouds of the scene, drifting right and coming back from the left edge. */
private fun DrawScope.drawClouds(color: Color, t: Float) {
    fun cloud(cx: Float, cy: Float, k: Float) {
        drawOval(color, Offset((cx - 22f * k) * 2f, (cy - 9f * k) * 2f), Size(44f * k * 2f, 18f * k * 2f))
        drawCircle(color, 9f * k * 2f, Offset((cx - 7f * k) * 2f, (cy - 6f * k) * 2f))
        drawCircle(color, 11f * k * 2f, Offset((cx + 7f * k) * 2f, (cy - 9f * k) * 2f))
    }
    val span = 680f
    fun wrap(x: Float) = ((x + 40f) % span + span) % span - 40f
    cloud(wrap(130f + t * span), 60f, 1f)
    cloud(wrap(480f + t * span), 45f, 0.8f)
}

/** Motorcycle wheel: tyre, rim ring and spokes. */
private fun DrawScope.drawMotoWheel(c: Offset, degrees: Float) {
    drawCircle(Tyre, 40.1f, c)
    drawCircle(MotoRim, 24.8f, c, style = Stroke(5.9f))
    rotate(degrees, pivot = c) {
        for (i in 0 until 5) {
            val a = i * 2f * PI.toFloat() / 5f
            drawLine(MotoRim, Offset(c.x + cos(a) * 6f, c.y + sin(a) * 6f), Offset(c.x + cos(a) * 23f, c.y + sin(a) * 23f), 2.6f, StrokeCap.Round)
        }
    }
    drawCircle(MotoRim, 8.3f, c)
}

private fun DrawScope.drawWave(color: Color, at: Offset) {
    val p = Path().apply {
        moveTo(at.x, at.y)
        quadraticTo(at.x + 16f, at.y - 8f, at.x + 32f, at.y)
    }
    drawPath(p, color, style = Stroke(4f, cap = StrokeCap.Round))
}
