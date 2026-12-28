package com.znaky.core.designsystem.hero

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/* Drawings of the vehicle's actions. Own art, in the 1200×520 space of the hero scene. */

private val Warm = Color(0xFFFFF0BE)
private val Ink = Color(0xFF232833)
private val Navy = Color(0xFF2B3148)
private val Steel = Color(0xFF3B4456)
private val Dusk = Color(0xFF181C42)
private val CoralDark = Color(0xFFC2423A)

private fun art(data: String): Lazy<Path> = lazy(LazyThreadSafetyMode.NONE) { PathParser().parsePathString(data).toPath() }

private fun shape(p: List<Offset>) = Path().apply {
    p.forEachIndexed { i, o -> if (i == 0) moveTo(o.x, o.y) else lineTo(o.x, o.y) }
    close()
}

/** A round-ended line from [a] to [b], and on to [c]. */
private fun DrawScope.limb(color: Color, width: Float, a: Offset, b: Offset, c: Offset? = null) {
    val path = Path().apply {
        moveTo(a.x, a.y)
        lineTo(b.x, b.y)
        if (c != null) lineTo(c.x, c.y)
    }
    drawPath(path, color, style = Stroke(width, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

/** Evening falls over the landscape for a moment, so that the light is seen in the day too. */
internal fun DrawScope.dusk(light: Float, dark: Boolean) {
    if (light > 0f) drawRect(Dusk.copy(alpha = (if (dark) 0.26f else 0.36f) * light), Offset.Zero, Size(1200f, 520f))
}

/** A strong beam to the right from a lamp at [from]. */
internal fun DrawScope.highBeam(from: Offset, length: Float, light: Float) {
    if (light <= 0f) return
    for ((spread, alpha) in listOf(1f to 0.5f, 0.55f to 0.75f)) {
        drawPath(
            shape(listOf(from + Offset(0f, -6f), from + Offset(length, -85f * spread), from + Offset(length, 100f * spread), from + Offset(0f, 6f))),
            Brush.horizontalGradient(listOf(Warm.copy(alpha = alpha * light), Warm.copy(alpha = 0f)), from.x, from.x + length),
            blendMode = BlendMode.Screen,
        )
    }
    drawCircle(
        Brush.radialGradient(0f to Color(0xFFFFFDF0).copy(alpha = light), 0.25f to Color(0xFFFFF4CD).copy(alpha = 0.75f * light), 1f to Warm.copy(alpha = 0f), center = from, radius = 58f),
        58f, from, blendMode = BlendMode.Screen,
    )
}

/** Streaks of air past a vehicle that speeds up. */
internal fun DrawScope.speedLines(phase: Float, boost: Float) {
    if (boost <= 0f) return
    StreakRows.forEachIndexed { i, y ->
        // A whole number of pattern widths in a loop keeps the streaks seamless.
        val x = ((i * 287f - phase * 1500f * 5f) % 1500f + 1500f) % 1500f - 200f
        drawLine(Color.White.copy(alpha = boost * (0.35f + 0.12f * (i % 3))), Offset(x, y), Offset(x + 70f + i % 4 * 45f, y), 3f + i % 2 * 2f, StrokeCap.Round)
    }
}

private val StreakRows = floatArrayOf(196f, 262f, 226f, 300f, 178f, 330f, 244f, 282f, 210f, 316f, 372f)

/** Exhaust puffs behind a pipe at [from]. */
internal fun DrawScope.puffs(from: Offset, seconds: Float, boost: Float) {
    if (boost <= 0f) return
    repeat(4) { i ->
        val q = (seconds * 1.7f + i / 4f) % 1f
        drawCircle(Color.White.copy(alpha = 0.6f * boost * (1f - q)), 6f + q * 17f, from + Offset(-q * 120f, -q * 16f))
    }
}

// ---- Car: everything below is in the 240-wide box of sideCar, [v] scene units each. ----

private val FrontDoor = listOf(114f to 21f, 134f to 21f, 143f to 23f, 150f to 28f, 165f to 44f, 165f to 71f, 114f to 71f).map { Offset(it.first, it.second) }
private val RearDoor = listOf(110f to 21f, 98f to 21f, 90f to 22f, 86f to 25f, 66f to 44f, 71f to 50f, 77f to 57f, 82f to 64f, 84f to 71f, 110f to 71f).map { Offset(it.first, it.second) }
private val FrontGlass = listOf(117f to 24f, 134f to 24f, 142f to 26f, 148f to 31f, 161f to 43f, 117f to 43f).map { Offset(it.first, it.second) }
private val RearGlass = listOf(107f to 24f, 98f to 24f, 92f to 25f, 88f to 28f, 71f to 43f, 107f to 43f).map { Offset(it.first, it.second) }

/** Both doors [open] from 0 to 1, the seats behind them and the driver, who waves. */
internal fun DrawScope.carDoors(v: Float, open: Float, seconds: Float) = scale(v, v, Offset.Zero) {
    for (front in listOf(false, true)) clipPath(shape(if (front) FrontDoor else RearDoor)) {
        drawRect(Color(0xFF39405A), Offset(60f, 18f), Size(110f, 56f))
        drawRect(Navy, Offset(60f, 64f), Size(110f, 10f))
        val seat = Color(0xFFEBD9C6)
        val back = Color(0xFFF4E7D8)
        if (!front) {
            limb(seat, 8f, Offset(84f, 63f), Offset(100f, 63f))
            limb(back, 8f, Offset(82f, 62f), Offset(77f, 42f))
        } else {
            limb(seat, 8f, Offset(121f, 64f), Offset(138f, 64f))
            limb(back, 8f, Offset(120f, 62f), Offset(116f, 38f))
            limb(Color(0xFF4F80D8), 11f, Offset(125f, 58f), Offset(126f, 45f))
            limb(Color(0xFF3F4A66), 7f, Offset(127f, 63f), Offset(142f, 63f), Offset(149f, 70f))
            limb(Color(0xFF1B1F27), 2.4f, Offset(149f, 46f), Offset(145f, 56f))
            val w = sin(seconds * 9f) * 2.5f
            val skin = Color(0xFFF2C3A2)
            val hair = Color(0xFF5A3B30)
            limb(Color(0xFF6E9AE6), 5f, Offset(127f, 46f), Offset(136f, 49f), Offset(139f + w * 0.5f, 40f))
            drawCircle(skin, 3f, Offset(139.5f + w, 36f))
            drawCircle(skin, 6.4f, Offset(126f, 33f))
            drawArc(hair, 153f, 198f, false, Offset(118.6f, 24.8f), Size(13.6f, 13.6f))
            limb(hair, 1f, Offset(130f, 32.4f), Offset(130f, 33.2f))
            limb(Color(0xFFB5654F), 1f, Offset(128.4f, 36.4f), Offset(130.6f, 35.8f))
        }
    }
    val angle = open * 66f * PI.toFloat() / 180f
    val narrow = cos(angle)
    val near = sin(angle)
    // Seen from the side a door turns around its front edge: it gets narrow and its free edge comes nearer.
    fun door(p: List<Offset>, glass: List<Offset>, hinge: Float, width: Float) {
        fun turn(o: Offset): Offset {
            val d = (hinge - o.x) / width
            return Offset(hinge + (o.x - hinge) * narrow, 48f + (o.y - 48f) * (1f + 0.17f * near * d) + 2.5f * near * d)
        }
        val panel = shape(p.map(::turn))
        drawPath(panel, Color(0xFFD9534A))
        drawPath(shape(glass.map(::turn)), Color(0xFFC9DCF8))
        val trim = listOf(Offset(hinge - width * 0.78f, 51f), Offset(hinge - 4f, 51f), Offset(hinge - 4f, 66f), Offset(hinge - width * 0.6f, 66f))
        drawPath(shape(trim.map(::turn)), Color(0xFFF1C9B8))
        drawPath(panel, Color(0xFFB23A33), style = Stroke(1.2f, join = StrokeJoin.Round))
    }
    door(RearDoor, RearGlass, 110f, 44f)
    door(FrontDoor, FrontGlass, 165f, 51f)
}

private val BootLid by art("M58 44.5 L24 47.6 Q15 49 14.5 56 L20 56 Q21 51 27 50.4 L57 48.5 Z")
private val BootHole = shape(listOf(Offset(20f, 50f), Offset(57f, 45f), Offset(55f, 57f), Offset(20f, 57f)))

internal fun DrawScope.carBoot(v: Float, open: Float) = scale(v, v, Offset.Zero) {
    drawPath(BootHole, Navy)
    rotate(open * 62f, Offset(57f, 45f)) {
        drawPath(BootLid, Color(0xFFF2705F))
        drawPath(BootLid, CoralDark, style = Stroke(1f))
    }
}

private val BalloonInks = listOf(0xFF4F80D8, 0xFFF2B441, 0xFF5FB98A, 0xFFEE8FA6, 0xFF8E7CD6, 0xFFF2B441).map { Color(it) }
private val BalloonFan = floatArrayOf(-26f, 14f, -6f, 24f, -34f, 6f)

/** Balloons that leave the boot one after another, [a] seconds into the action. */
internal fun DrawScope.balloons(a: Float) = clipRect(-300f, -400f, 700f, 108f) {
    BalloonInks.forEachIndexed { i, ink ->
        val q = a - 1.15f - i * 0.26f
        if (q <= 0f) return@forEachIndexed
        val c = Offset(76f + BalloonFan[i] * min(1f, q * 1.6f) - q * 22f + sin(q * 3f + i) * 7f, 92f - q * 135f)
        val string = Path().apply {
            moveTo(c.x, c.y + 20f)
            quadraticTo(c.x - 7f * sin((q + i) * 6f), c.y + 36f, c.x, c.y + 56f)
        }
        drawPath(string, Color.White.copy(alpha = 0.8f), style = Stroke(2f))
        drawOval(ink, c - Offset(16f, 20f), Size(32f, 40f))
        drawPath(shape(listOf(c + Offset(-5f, 25f), c + Offset(5f, 25f), c + Offset(0f, 18f))), ink)
        drawOval(Color.White.copy(alpha = 0.5f), c - Offset(9.5f, 13f), Size(7f, 12f))
    }
}

/** The blinking orange lamps at both ends and on the wing. */
internal fun DrawScope.hazardLamps(v: Float) {
    fun lamp(x: Float, y: Float, r: Float) {
        val c = Offset(x * v, y * v)
        drawCircle(Brush.radialGradient(0f to Color(0xFFFFBE46), 0.3f to Color(0xFFFFA028).copy(alpha = 0.7f), 1f to Color(0xFFFFA028).copy(alpha = 0f), center = c, radius = r), r, c)
    }
    lamp(219f, 57f, 44f)
    lamp(17f, 58f, 44f)
    lamp(168f, 52f, 20f)
}

/** The white reversing lamp. */
internal fun DrawScope.reverseLamp(v: Float) {
    drawPath(
        shape(listOf(Offset(15f * v, 64f * v), Offset(-90f, 52f * v), Offset(-90f, 86f * v), Offset(15f * v, 68f * v))),
        Brush.horizontalGradient(listOf(Color.White.copy(alpha = 0f), Color.White.copy(alpha = 0.75f)), -90f, 17f * v),
    )
    drawRoundRect(Color.White, Offset(14f * v, 62f * v), Size(7f * v, 5f * v), CornerRadius(1.5f * v))
}

// ---- Motorcycle, before its scale. ----

internal fun DrawScope.ramp(a: Float, dark: Boolean) {
    val x = rampX(a)
    drawPath(shape(listOf(Offset(x, 424f), Offset(x + RAMP_LENGTH, 424f - RAMP_HEIGHT), Offset(x + RAMP_LENGTH, 424f))), Color(if (dark) 0xFFB98291 else 0xFFC98F5A))
    drawLine(Color(if (dark) 0xFFF6D7C4 else 0xFFF4E2C8), Offset(x, 423f), Offset(x + RAMP_LENGTH, 424f - RAMP_HEIGHT), 5f, StrokeCap.Round)
}

/** The rider's far, left arm [up] from the handlebar, waving; the right hand stays on the throttle. */
internal fun DrawScope.wavingArm(up: Float, seconds: Float) {
    if (up <= 0f) return
    val q = sin(seconds * 11f) * 9f * up
    val hand = Offset(656f + up * (8f + q), 267f - up * 92f)
    limb(Color(0xFFA93A33), 22f, Offset(590f, 244f), Offset(620f + up * 24f, 275f - up * 40f), hand)
    limb(Ink, 17f, hand, hand + Offset(q * 0.3f, -9f))
    for (d in listOf(-9f, -3f, 3f, 9f)) limb(Ink, 6f, hand + Offset(d * 0.6f, -10f), hand + Offset(d + q * 0.4f, -25f + abs(d) * 0.4f))
}

// ---- Boat. ----

private val Horn by art("M-8 -4 L8 -4 L20 -11 L20 11 L8 4 L-8 4 Z")

/** The horn on the cabin with two calls, in the boat's space. */
internal fun DrawScope.boatHorn(a: Float) {
    for (from in listOf(0.15f, 1.05f)) repeat(3) { i ->
        val q = (a - from - i * 0.16f) / 0.75f
        if (q > 0f && q < 1f) {
            val r = 26f + q * 92f
            drawArc(Color(0xFFEE6B3F).copy(alpha = 0.95f * (1f - q)), -35.5f, 59.6f, false, Offset(606f - r, 284f - r), Size(r * 2f, r * 2f), style = Stroke(6f, cap = StrokeCap.Round))
        }
    }
    val g = 1f + 0.18f * (pulse(a, 0.1f, 0.18f, 0.7f, 0.85f) + pulse(a, 1f, 1.08f, 1.6f, 1.8f))
    withTransform({ translate(580f, 283f); scale(g, g, Offset.Zero) }) { drawPath(Horn, Color(0xFFF2B441)) }
}

/** The searchlight on the cabin, sweeping, in the boat's space. */
internal fun DrawScope.boatSearchlight(a: Float) {
    drawRect(Steel, Offset(574f, 276f), Size(9f, 11f))
    withTransform({ translate(582f, 274f); rotate(-9f + sin(a * 2.6f) * 15f, Offset.Zero) }) {
        drawRect(Steel, Offset(-12f, -9f), Size(16f, 18f))
        highBeam(Offset(5f, 0f), 620f, searchLight(a))
    }
}

internal fun searchLight(a: Float) = pulse(a, 0.05f, 0.35f, 2.6f, 3.1f)

/** The anchor goes down from the bow and comes back, in the boat's space. */
internal fun DrawScope.boatAnchor(a: Float, seconds: Float, foam: Color) {
    val q = pulse(a, 0.75f, 1.35f, 2.6f, 3.2f)
    if (q <= 0.01f) return
    val x = 752f
    val y = 336f + q * 96f
    clipRect(0f, 0f, 1200f, 412f) {
        drawLine(Steel, Offset(x, 338f), Offset(x, y), 3f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 4f)))
        drawCircle(Steel, 5f, Offset(x, y + 4f), style = Stroke(5f))
        drawLine(Steel, Offset(x, y + 9f), Offset(x, y + 38f), 5f, StrokeCap.Round)
        drawLine(Steel, Offset(x - 9f, y + 16f), Offset(x + 9f, y + 16f), 5f, StrokeCap.Round)
        val flukes = Path().apply {
            moveTo(x - 17f, y + 26f)
            quadraticTo(x - 13f, y + 39f, x, y + 39f)
            quadraticTo(x + 13f, y + 39f, x + 17f, y + 26f)
        }
        drawPath(flukes, Steel, style = Stroke(5f, cap = StrokeCap.Round))
    }
    if (q > 0.45f) for (shift in listOf(0f, 0.5f)) {
        val z = (seconds * 0.9f + shift) % 1f
        val r = Size(20f + z * 84f, 6f + z * 18f)
        drawOval(foam.copy(alpha = 1f - z), Offset(x - r.width / 2f, 412f - r.height / 2f), r, style = Stroke(3f))
    }
}

/** Drops thrown up at [at], [q] from 0 to 0.9. */
internal fun DrawScope.splash(at: Offset, q: Float, drops: Int, power: Float, color: Color) {
    if (q <= 0f || q >= 0.9f) return
    repeat(drops) { i ->
        val u = (i / (drops - 1f) - 0.5f) * 2f
        val y = -(power * 1.5f * (1f - u * u * 0.5f) * q - power * 2.4f * q * q)
        if (y < 6f) drawCircle(color.copy(alpha = 1f - q / 0.9f), 5f - i % 3, at + Offset(u * power * q * 1.6f, y))
    }
}

/** The wave that lifts the boat, [a] seconds into [HeroAction.JUMP]. */
internal fun DrawScope.bigWave(a: Float, dark: Boolean, foam: Color) {
    val grown = pulse(a, 0f, 0.3f, 1.1f, 1.6f)
    if (grown <= 0f) return
    val x = 1240f - a * 900f
    val h = 30f * grown
    val swell = Path().apply {
        moveTo(x - 190f, 424f)
        quadraticTo(x - 50f, 424f - h * 1.9f, x + 30f, 424f - h * 0.5f)
        quadraticTo(x + 100f, 424f, x + 190f, 424f)
        close()
    }
    drawPath(swell, Color(if (dark) 0xFFD793A4 else 0xFF6CC3E2))
    val crest = Path().apply {
        moveTo(x - 110f, 424f - h * 0.75f)
        quadraticTo(x - 40f, 424f - h * 1.35f, x + 20f, 424f - h * 0.7f)
    }
    drawPath(crest, foam.copy(alpha = grown), style = Stroke(5f, cap = StrokeCap.Round))
}

/** Foam behind the motor of a boat that speeds up, in the boat's space. */
internal fun DrawScope.motorFoam(seconds: Float, boost: Float, foam: Color) {
    if (boost <= 0f) return
    repeat(9) { i ->
        val q = (seconds * 2.2f + i / 9f) % 1f
        drawCircle(foam.copy(alpha = 0.9f * boost * (1f - q)), 7f - q * 3f, Offset(404f - q * 110f, 366f - sin(q * PI.toFloat()) * (26f + i % 3 * 14f)))
    }
}

private val DolphinBody by art("M-58 6 C-40 -16 -6 -26 24 -16 C34 -12 40 -7 44 -3 L60 1 Q63 5 58 6 L42 8 C20 18 -18 14 -46 12 Z")
private val DolphinFin by art("M-6 -20 Q-12 -36 -26 -39 Q-20 -26 -22 -15 Z")
private val DolphinTail by art("M-52 9 Q-70 -8 -84 -8 Q-76 4 -72 9 Q-80 16 -80 26 Q-64 22 -52 9 Z")
private val DolphinBelly by art("M46 7 C24 16 -8 14 -28 10 C-4 9 22 4 42 5 Z")
private val DolphinFlipper by art("M10 6 Q2 22 -10 26 Q-8 14 -4 7 Z")

/** Two dolphins jump out of the water ahead of the boat. */
internal fun DrawScope.dolphins(a: Float, foam: Color) {
    for ((from, x0, size) in listOf(Triple(0.15f, 870f, 1f), Triple(0.7f, 1050f, 0.72f))) {
        val q = (a - from) / 1.35f
        if (q > 0f && q < 1f) clipRect(0f, 0f, 1200f, 442f) {
            withTransform({
                translate(x0, 460f)
                scale(size, size, Offset.Zero)
                translate(q * 200f - 60f, 8f - sin(q * PI.toFloat()) * 128f)
                rotate((q - 0.5f) * 120f, Offset.Zero)
                scale(1.15f, 1.15f, Offset.Zero)
            }) {
                val back = Color(0xFF5F7FA8)
                drawPath(DolphinBody, back)
                drawPath(DolphinFin, back)
                drawPath(DolphinTail, back)
                drawPath(DolphinBelly, Color(0xFFDCE8F4))
                drawPath(DolphinFlipper, Color(0xFF4C6A92))
                drawCircle(Color(0xFF22304A), 2.6f, Offset(31f, -4f))
            }
        }
        splash(Offset(x0 - 50f * size, 442f), (a - from - 0.1f) / 0.9f, 7, 38f * size, foam)
        splash(Offset(x0 + 140f * size, 442f), (a - from - 1.15f) / 0.9f, 9, 46f * size, foam)
    }
}

private val GullBody by art("M-20 0 C-10 -9 6 -10 12 -12 C15 -18 25 -17 25 -10 C24 -2 10 7 -4 5 Z")
private val GullBeak by art("M25 -12 L34 -9 L25 -7 Z")
private val GullFolded by art("M-24 1 C-12 -8 2 -7 8 -2 C0 4 -10 4 -24 1 Z")

/** A gull comes, sits on the cabin, looks around and flies on; in the boat's space. */
internal fun DrawScope.gull(a: Float) {
    val sits = a in 1.1f..2.7f
    val at = when {
        a < 1.1f -> ease(a / 1.1f).let { Offset(1180f - it * 615f, 200f + it * 74f - sin(it * PI.toFloat()) * 24f) }
        sits -> Offset(565f, 274f - abs(wave(((a - 1.6f) / 0.6f).coerceIn(0f, 1f))) * 9f)
        else -> ease((a - 2.7f) / 1.2f).let { Offset(565f + it * 640f, 274f - it * 92f) }
    }
    val facing = if (a < 1.1f || sits && a <= 2.2f) -1f else 1f
    withTransform({ translate(at.x, at.y); scale(facing * 1.25f, 1.25f, Offset.Zero) }) {
        val wing = Color(0xFFA9B4C4)
        val beak = Color(0xFFF2A33C)
        drawPath(GullBody, Color.White)
        drawPath(GullBody, Color(0xFF8A93A3), style = Stroke(0.8f))
        drawPath(GullBeak, beak)
        drawCircle(Color(0xFF2B3448), 1.6f, Offset(20.5f, -12f))
        if (sits) {
            drawPath(GullFolded, wing)
            drawLine(beak, Offset(-1f, 5f), Offset(-1f, 12f), 2f)
            drawLine(beak, Offset(5f, 4f), Offset(5f, 12f), 2f)
        } else {
            val u = sin(a * 17f) * 26f
            val flap = Path().apply {
                moveTo(-6f, -5f)
                quadraticTo(-12f, -8f - u * 0.8f, -24f, -6f - u * 1.3f)
                quadraticTo(-2f, -6f - u * 0.6f, 7f, -5f)
                close()
            }
            drawPath(flap, wing)
        }
    }
}
