package com.znaky.core.designsystem.hero

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/*
 * The vehicles of the home picture seen from the front, for the trip over the screen. Own art in the
 * units of the hero scene: x = 0 is the middle of the vehicle, y = 0 is the ground or the waterline.
 */

private val Paths = HashMap<String, Path>()

/** Parsed once: the drawing is repeated on every frame. */
private fun path(data: String): Path = Paths.getOrPut(data) { PathParser().parsePathString(data).toPath() }

private fun DrawScope.fill(data: String, color: Color) = drawPath(path(data), color)
private fun DrawScope.fill(data: String, brush: Brush) = drawPath(path(data), brush)
private fun DrawScope.line(data: String, color: Color, width: Float) = line(path(data), color, width)
private fun DrawScope.line(path: Path, color: Color, width: Float) =
    drawPath(path, color, style = Stroke(width, cap = StrokeCap.Round, join = StrokeJoin.Round))

private fun DrawScope.oval(x: Float, y: Float, rx: Float, ry: Float, color: Color) =
    drawOval(color, Offset(x - rx, y - ry), Size(rx * 2f, ry * 2f))

private fun DrawScope.box(x: Float, y: Float, w: Float, h: Float, r: Float, color: Color) =
    drawRoundRect(color, Offset(x, y), Size(w, h), CornerRadius(r))

private fun down(from: Float, to: Float, vararg colors: Long) = Brush.verticalGradient(colors.map { Color(it) }, from, to)

/** Draws [part] and its mirror image. */
private fun DrawScope.bothSides(part: DrawScope.() -> Unit) {
    part()
    scale(-1f, 1f, Offset.Zero) { part() }
}

private fun DrawScope.glow(x: Float, y: Float, r: Float) {
    val c = Offset(x, y)
    drawCircle(
        Brush.radialGradient(0f to Color(0xF2FFFAE1), 0.3f to Color(0x8CFFF0BE), 1f to Color(0x00FFECAA), center = c, radius = r),
        r, c,
    )
}

private val Tyre = Color(0xFF2A303C)
private val Glove = Color(0xFF465068)
private val Skin = Color(0xFFF2C3A2)
private val Hair = Color(0xFF5A3B30)
private val Coral = Color(0xFFEE5E4E)
private val CoralDark = Color(0xFFC2423A)
private val Blue = Color(0xFF4F80D8)
private val Lamp = Color(0xFFFFF6D0)
private val Bar = Color(0xFF465068)
private val Shadow = Color(0x3D000000)

/** The vehicle from the front; [greets]: the driver or the rider waves. */
internal fun DrawScope.frontView(kind: HeroKind, seconds: Float, greets: Boolean) = when (kind) {
    HeroKind.CAR -> carFront(seconds, greets)
    HeroKind.MOTO -> motoFront(seconds, greets)
    HeroKind.BOAT -> boatFront(seconds)
}

private fun DrawScope.carFront(seconds: Float, greets: Boolean) {
    oval(0f, -2f, 108f, 11f, Shadow)
    for (x in floatArrayOf(-84f, 56f)) {
        box(x, -38f, 28f, 38f, 7f, Tyre)
        repeat(3) { i ->
            val y = -34f + (i * 12f + seconds * 90f) % 34f
            drawLine(Color(0xFF4C5566), Offset(x + 5f, y), Offset(x + 23f, y), 2f)
        }
    }
    fill("M-62 -92 C-58 -118 -50 -138 -42 -143 Q0 -151 42 -143 C50 -138 58 -118 62 -92 Z", down(-150f, -92f, 0xFFFF8F7E, 0xFFEE5E4E))
    fill("M-54 -92 C-50 -114 -44 -130 -37 -135 Q0 -141 37 -135 C44 -130 50 -114 54 -92 Z", Color(0xFF33405C))
    // The driver behind the glass, on the left seat of the car.
    fill("M4 -92 Q6 -108 24 -109 Q42 -108 45 -92 Z", Blue)
    oval(25f, -117f, 10.5f, 11.5f, Skin)
    fill("M13.5 -117 Q13 -131 25 -131 Q37 -131 36.5 -117 Q33 -124 25 -124 Q17 -124 13.5 -117 Z", Hair)
    oval(21.5f, -116f, 1.3f, 1.6f, Color(0xFF33241E))
    oval(28.5f, -116f, 1.3f, 1.6f, Color(0xFF33241E))
    line("M21 -111 Q25 -108 29 -111", Color(0xFFB5654F), 1.6f)
    drawArc(Tyre, 180f, 180f, false, Offset(10f, -101f), Size(30f, 16f), style = Stroke(4f))
    if (greets) {
        val w = sin(seconds * 11f) * 7f
        val arm = Path().apply {
            moveTo(10f, -98f)
            lineTo(-2f + w * 0.4f, -106f)
            lineTo(-4f + w, -120f)
        }
        line(arm, Color(0xFF6E9AE6), 6f)
        oval(-4f + w * 1.1f, -125f, 5f, 5.5f, Skin)
    }
    fill("M-50 -98 L-37 -133 L-20 -136 L-34 -98 Z", Color(0x33FFFFFF))
    bothSides { fill("M62 -96 L82 -101 Q88 -100 87 -91 L70 -88 Z", CoralDark) }
    fill("M-88 -60 Q-86 -88 -64 -94 Q0 -101 64 -94 Q86 -88 88 -60 L90 -28 Q90 -16 78 -16 L-78 -16 Q-90 -16 -90 -28 Z", down(-98f, -16f, 0xFFFF8F7E, 0xFFEE5E4E, 0xFFC2423A))
    line("M-52 -92 Q-46 -76 -44 -66 M52 -92 Q46 -76 44 -66", CoralDark.copy(alpha = 0.55f), 2.4f)
    line("M-60 -89 Q0 -96 60 -89", Color(0x66FFFFFF), 3f)
    fill("M-36 -62 L36 -62 Q40 -62 38 -56 L34 -46 Q33 -43 28 -43 L-28 -43 Q-33 -43 -34 -46 L-38 -56 Q-40 -62 -36 -62 Z", Color(0xFF2B3148))
    line("M-32 -56 L32 -56 M-30 -50 L30 -50", Color(0xFF56607A), 1.8f)
    bothSides {
        fill("M46 -64 Q66 -70 82 -66 Q85 -52 80 -48 Q62 -45 48 -50 Z", Lamp)
        glow(65f, -57f, 40f)
        fill("M52 -34 L80 -36 L78 -27 L54 -26 Z", Color(0xFFFFB55A))
    }
    // The number plate says «СТАРТ».
    box(-29f, -37f, 58f, 14f, 2.5f, Color.White)
    drawRoundRect(Color(0xFF59616F), Offset(-29f, -37f), Size(58f, 14f), CornerRadius(2.5f), style = Stroke(1.4f))
    fill("M-28 -36 L-22 -36 L-22 -24 L-28 -24 Z", Color(0xFF3A68C6))
    line(
        "M-11.5 -32.6 Q-13 -34.2 -15 -34 Q-18 -33.4 -18 -30 Q-18 -26.8 -15 -26.2 Q-13 -26 -11.5 -27.6 " +
            "M-8.5 -34 L-2 -34 M-5.25 -34 L-5.25 -26.2 M0 -26.2 L3.3 -34 L6.6 -26.2 M1.2 -28.8 L5.4 -28.8 " +
            "M9.5 -26.2 L9.5 -34 L12 -34 Q15 -33.8 15 -31.8 Q15 -29.8 12 -29.6 L9.5 -29.6 M17.5 -34 L24 -34 M20.75 -34 L20.75 -26.2",
        Color(0xFF23262E), 1.8f,
    )
}

private fun DrawScope.motoFront(seconds: Float, greets: Boolean) {
    oval(0f, -1f, 44f, 7f, Shadow)
    box(-11f, -66f, 22f, 66f, 10f, Tyre)
    repeat(4) { i ->
        val y = -58f + (i * 14f + seconds * 90f) % 54f
        val tread = Path().apply {
            moveTo(-6f, y)
            lineTo(0f, y + 4f)
            lineTo(6f, y)
        }
        line(tread, Color(0xFF596274), 2.4f)
    }
    bothSides {
        line("M22 -98 L32 -64 L27 -30", Color(0xFF3F4A66), 15f)
        fill("M18 -34 L36 -34 L39 -22 L18 -22 Z", Glove)
        line("M16 -30 L40 -30", Color(0xFF7B8494), 4f)
        line("M13.5 -34 L16 -100", Color(0xFFA9ADB5), 5.5f)
    }
    fill("M-15 -46 Q-16 -76 0 -77 Q16 -76 15 -46 Q8 -58 0 -58 Q-8 -58 -15 -46 Z", Blue)
    fill("M-32 -146 Q0 -160 32 -146 Q35 -120 26 -92 L-26 -92 Q-35 -120 -32 -146 Z", down(-155f, -92f, 0xFFFF7F6E, 0xFFEE5E4E, 0xFFC2423A))
    line("M-24 -124 L-8 -120 M24 -124 L8 -120", Color(0xFFFFE3DE), 4f)
    line("M0 -148 L0 -98", CoralDark, 2f)
    val w = sin(seconds * 11f) * 7f
    line("M32 -140 L46 -118 L42 -106", Coral, 13f)
    if (greets) {
        val arm = Path().apply {
            moveTo(-32f, -140f)
            lineTo(-52f, -146f)
            lineTo(-54f + w, -168f)
        }
        line(arm, Coral, 13f)
    } else {
        line("M-32 -140 L-46 -118 L-42 -106", Coral, 13f)
    }
    fill("M-20 -108 Q0 -116 20 -108 L16 -92 L-16 -92 Z", Blue)
    line("M-50 -104 L-22 -108 L22 -108 L50 -104", Bar, 5.5f)
    oval(47f, -105f, 7f, 6f, Glove)
    if (greets) {
        val x = -54f + w * 1.1f
        oval(x, -176f, 6.5f, 8f, Glove)
        for (d in floatArrayOf(-5f, -1.7f, 1.7f, 5f)) {
            drawLine(Glove, Offset(x + d * 0.8f, -181f), Offset(-54f + w * 1.3f + d * 1.5f, -190f + abs(d) * 0.5f), 3.4f, StrokeCap.Round)
        }
    } else {
        oval(-47f, -105f, 7f, 6f, Glove)
    }
    bothSides {
        line("M30 -107 L40 -122", Bar, 2.6f)
        oval(43f, -125f, 7f, 5f, Bar)
    }
    oval(0f, -94f, 14f, 14f, Color(0xFF59616F))
    oval(0f, -94f, 11.5f, 11.5f, Lamp)
    glow(0f, -94f, 42f)
    fill(HELMET, down(-207f, -151f, 0xFFFFFFFF, 0xFFDCD9D4))
    fill("M-19 -178 Q0 -187 19 -178 L18 -167 Q0 -160 -18 -167 Z", Color(0xFF2B3448))
    line("M-12 -178 L-3 -181", Color(0xFF9DB8E8), 3f)
    fill("M-9 -206 Q0 -208 9 -206 L7 -184 Q0 -186 -7 -184 Z", Blue)
    line(HELMET, Color(0xFFA9ADB8), 1.6f)
    line("M-9 -157 L9 -157", Color(0xFFC9C6C0), 3f)
}

private const val HELMET = "M-23 -170 C-25 -197 -13 -207 0 -207 C13 -207 25 -197 23 -170 C23 -157 13 -151 0 -151 C-13 -151 -23 -157 -23 -170 Z"

private fun DrawScope.boatFront(seconds: Float) {
    val swell = sin(seconds * 14f) * 3f
    val water = Path().apply {
        moveTo(-104f, 6f)
        quadraticTo(-84f, -26f - swell, -44f, -16f)
        lineTo(-30f, 4f)
        quadraticTo(0f, 14f, 30f, 4f)
        lineTo(44f, -16f)
        quadraticTo(84f, -26f + swell, 104f, 6f)
        quadraticTo(60f, 20f, 0f, 18f)
        quadraticTo(-60f, 20f, -104f, 6f)
        close()
    }
    drawPath(water, Color(0xFFBFE6F3).copy(alpha = 0.85f))
    fill("M-46 -76 L46 -76 L46 -112 Q46 -124 34 -124 L-34 -124 Q-46 -124 -46 -112 Z", down(-124f, -76f, 0xFFFFFFFF, 0xFFEDE9E2))
    for (x in floatArrayOf(-37f, 3f)) box(x, -114f, 34f, 22f, 5f, Color(0xFFFFDCC4))
    fill("M-33 -92 L-24 -112 L-16 -112 L-25 -92 Z", Color(0x80FFFFFF))
    line("M0 -124 L0 -176", Color(0xFF9AA1AD), 4.5f)
    val flag = Path().apply {
        moveTo(2f, -176f)
        quadraticTo(18f, -176f + swell, 38f, -165f)
        quadraticTo(18f, -160f + swell, 2f, -154f)
        close()
    }
    val orange = Color(0xFFE8793A)
    drawPath(flag, orange)
    fill("M-80 -80 Q0 -92 80 -80 Q70 -36 14 -2 Q0 6 -14 -2 Q-70 -36 -80 -80 Z", down(-88f, 0f, 0xFFFFFFFF, 0xFFF1EDE6))
    fill("M-74 -54 Q-52 -26 -14 -2 Q0 6 14 -2 Q52 -26 74 -54 Q40 -34 0 -28 Q-40 -34 -74 -54 Z", orange)
    line("M-80 -80 Q0 -92 80 -80", Color(0xFFD9D3C9), 3f)
    line("M0 -84 L0 -2", Color(0x47785A46), 2.5f)
    // A thin outline keeps the white hull visible on a white card.
    line("M-46 -80 L-46 -112 Q-46 -124 -34 -124 L34 -124 Q46 -124 46 -112 L46 -80 M-80 -80 Q-70 -36 -14 -2 Q0 6 14 -2 Q70 -36 80 -80", Color(0xFFC9C3B8), 1.4f)
    bothSides {
        oval(50f, -66f, 6f, 6f, Lamp)
        glow(50f, -66f, 28f)
        val foam = Path().apply {
            moveTo(10f, 4f)
            quadraticTo(36f, -34f - swell, 70f, -20f + swell)
            quadraticTo(98f, -10f, 112f, 10f)
            quadraticTo(60f, -2f, 10f, 12f)
            close()
        }
        drawPath(foam, Color.White.copy(alpha = 0.95f))
        repeat(5) { i ->
            val u = (seconds * 1.8f + i / 5f) % 1f
            drawCircle(Color.White.copy(alpha = 1f - u), 4.5f - u * 2f, Offset(46f + u * 70f, -20f - sin(u * PI.toFloat()) * 34f + i * 2f))
        }
    }
}
