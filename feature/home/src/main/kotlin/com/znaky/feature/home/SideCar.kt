package com.znaky.feature.home

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val CoralBody = listOf(Color(0xFFFF8F7E), Color(0xFFEE5E4E), Color(0xFFC2423A))

/**
 * A friendly side view of a sedan, [width] wide and about 0.4 × [width] tall, nose to the right:
 * boot and red tail light on the left, raked windscreen, mirror, long bonnet and headlight on the right.
 * [wheelAngle] turns the wheels clockwise (forward when driving right); [groundOffset] keeps the
 * shadow on the road while the body bounces; [beam] lights the road ahead at night.
 * Drawn in a 240 × 100 box, the same car as in the design mockup. With [tree] a Christmas tree
 * lies on the roof, strapped down, its tip over the bonnet (it rises about 16 units above the box).
 */
internal fun DrawScope.sideCar(
    width: Float,
    wheelAngle: Float = 0f,
    groundOffset: Float = 0f,
    beam: Boolean = false,
    body: List<Color> = CoralBody,
    tree: TreeLook? = null,
) {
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
    tree?.let { roofTree(v, it) }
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

/** Colours of the roof tree; [twinkle] (radians) makes the fairy lights breathe. */
internal class TreeLook(dark: Boolean, val twinkle: Float = 0f) {
    val needles = if (dark) listOf(Color(0xFF3E8A66), Color(0xFF2C6B4F)) else listOf(Color(0xFF6DBB8C), Color(0xFF43936A))
    val snow = if (dark) Color(0xFFE6EDF8) else Color.White
    val trunk = Color(0xFF8C5A43)
    val strap = if (dark) Color(0xFF6E3B33) else Color(0xFF9B4A3E)
    val bulb = Color(0xFFFFD47A)
    val glow = if (dark) 0.55f else 0.35f
}

/** Tiers of the lying tree: base x, half height, tip x (centre line y = 4, tip pointing forward). */
private val TreeTiers = listOf(
    Triple(60f, 16f, 118f),
    Triple(92f, 13.5f, 148f),
    Triple(122f, 10.5f, 172f),
    Triple(148f, 7.5f, 190f),
)

/** Fairy lights along the tree, in car units. */
private val TreeBulbs = listOf(
    72f to -1f, 82f to 11f, 96f to -6f, 106f to 12f, 116f to 2f, 130f to 9f,
    138f to -3f, 152f to 7f, 162f to 0f, 176f to 5f, 86f to -8f, 124f to -5f,
)

private fun DrawScope.roofTree(v: Float, look: TreeLook) {
    val cy = 4f
    // Stump sticking out behind the roof.
    drawRoundRect(look.trunk, Offset(50 * v, (cy - 3f) * v), Size(16 * v, 6 * v), CornerRadius(2 * v))
    drawOval(Color(0xFFD9B08C), Offset(48.5f * v, (cy - 3f) * v), Size(4 * v, 6 * v))
    for ((x0, h, tip) in TreeTiers) {
        val tier = Path().apply {
            moveTo(x0 * v, (cy - h) * v)
            quadraticTo((x0 + 4) * v, cy * v, x0 * v, (cy + h) * v)
            lineTo(tip * v, (cy + 0.8f) * v)
            close()
        }
        drawPath(tier, Brush.verticalGradient(listOf(look.needles[0], look.needles[1]), startY = (cy - h) * v, endY = (cy + h) * v))
        // A cap of snow along the upper edge.
        val len = (tip - x0) * 0.72f
        val snow = Path().apply {
            moveTo(x0 * v, (cy - h) * v)
            lineTo((x0 + len) * v, (cy - h + h * 0.72f) * v)
            lineTo((x0 + len - 6) * v, (cy - h + h * 0.72f + 1.6f) * v)
            quadraticTo((x0 + len * 0.5f) * v, (cy - h * 0.55f + 2.2f) * v, (x0 + 1.5f) * v, (cy - h + 3.4f) * v)
            close()
        }
        drawPath(snow, look.snow)
    }
    // Two straps over the tree down to the door frames.
    for (x in floatArrayOf(98f, 138f)) {
        drawLine(look.strap, Offset(x * v, (cy - 16f) * v), Offset((x + 1) * v, 24 * v), 2.6f * v, StrokeCap.Round)
    }
    TreeBulbs.forEachIndexed { i, (x, y) ->
        val k = 0.6f + 0.4f * sin(look.twinkle + i * 1.7f)
        drawCircle(look.bulb.copy(alpha = look.glow * k), 4.4f * v, Offset(x * v, y * v))
        drawCircle(look.bulb, 1.8f * v, Offset(x * v, y * v))
    }
}
