package com.znaky.core.designsystem.hero

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.PathParser

/** One flat shape of the rider: filled, or a round-ended line when [line] is its width. */
private class RiderPart(val color: Color, val line: Float, data: String) {
    val path: Path = PathParser().parsePathString(data).toPath()
}

/**
 * The motorcyclist of the home hero, sitting on hero_veh_moto: helmet, coral jacket, gloves on the
 * handlebar, boot on the footpeg. Own drawing, in the scene's 1200×520 space before the motorcycle's scale.
 */
private val Rider by lazy(LazyThreadSafetyMode.NONE) {
    listOf(
        // Trousers, knee guard and boot.
        RiderPart(Color(0xFF3F4A66), 27f, "M546 301 L608 318"),
        RiderPart(Color(0xFF3F4A66), 22f, "M608 318 L584 364"),
        RiderPart(Color(0xFF5A678A), 9f, "M611 314 L603 332"),
        RiderPart(Color(0xFF232833), 0f, "M572 350 L595 358 L592 370 Q606 373 609 383 L569 383 Q565 383 566 377 Z"),
        // Neck and jacket.
        RiderPart(Color(0xFF232833), 16f, "M584 226 L590 214"),
        RiderPart(Color(0xFFEE5E4E), 0f, "M531 308 C526 278 536 240 562 224 Q580 214 598 224 Q607 232 602 248 C596 272 586 288 580 310 Q554 317 531 308 Z"),
        RiderPart(Color(0xFFC2423A), 0f, "M531 308 C526 278 536 240 562 224 C548 250 543 280 548 312 Q539 311 531 308 Z"),
        RiderPart(Color(0xFFFFE3DE), 5f, "M553 262 L592 268"),
        // Arm and glove.
        RiderPart(Color(0xFFC2423A), 24f, "M580 241 L612 275 L650 268"),
        RiderPart(Color(0xFFFF7F6E), 18f, "M580 241 L612 275 L650 268"),
        RiderPart(Color(0xFF232833), 19f, "M656 267 L665 265"),
        // Helmet: shell, stripe, visor with a glint.
        RiderPart(Color(0xFFF7F4EE), 0f, "M572 196 C570 170 586 157 604 157 C624 157 636 171 635 190 L634 210 Q633 219 624 219 L592 219 C579 219 573 209 572 196 Z"),
        RiderPart(Color(0xFFD9D6D2), 0f, "M572 196 C573 209 579 219 592 219 L624 219 Q633 219 634 210 L612 209 C592 209 579 204 572 196 Z"),
        RiderPart(Color(0xFF4F80D8), 6f, "M578 180 C586 167 598 163 614 164"),
        RiderPart(Color(0xFF2B3448), 0f, "M609 178 L633 178 Q636 187 635 199 L612 199 Q602 197 602 188 Q602 180 609 178 Z"),
        RiderPart(Color(0xFF9DB8E8), 3.5f, "M613 184 L626 184"),
    )
}

internal fun DrawScope.motoRider() {
    for (part in Rider) {
        val style = if (part.line > 0f) Stroke(part.line, cap = StrokeCap.Round, join = StrokeJoin.Round) else Fill
        drawPath(part.path, part.color, style = style)
    }
}
