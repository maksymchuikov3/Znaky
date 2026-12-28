package com.znaky.core.designsystem.hero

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
 * shadow on the road while the body bounces, without [shadow] the caller draws it; [beam] lights the road ahead at night.
 * Drawn in a 240 × 100 box, the same car as in the design mockup.
 */
fun DrawScope.sideCar(
    width: Float,
    wheelAngle: Float = 0f,
    groundOffset: Float = 0f,
    beam: Boolean = false,
    body: List<Color> = CoralBody,
    shadow: Boolean = true,
) {
    val v = width / 240f
    fun o(x: Float, y: Float) = Offset(x * v, y * v)
    if (beam) {
        drawPath(
            Path().apply { moveTo(224 * v, 55 * v); lineTo(340 * v, 34 * v); lineTo(340 * v, 84 * v); close() },
            Brush.horizontalGradient(listOf(Color(0xFFFFE7A0).copy(alpha = 0.6f), Color.Transparent), startX = 224 * v, endX = 340 * v),
        )
    }
    if (shadow) drawOval(Color.Black.copy(alpha = 0.2f), o(14f, 88f + groundOffset / v), Size(216 * v, 12 * v))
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

