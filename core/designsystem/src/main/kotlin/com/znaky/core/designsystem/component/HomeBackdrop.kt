package com.znaky.core.designsystem.component

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.unit.dp
import com.znaky.core.designsystem.theme.ZnakyTheme

/**
 * The soft home background «B», also behind «Мій профіль»: warm sand at the top fading into pale sky, a few warm specks
 * and a faint ridge of hills. It stays still while the content scrolls over it.
 */
object HomeBackdrop {
    private val LightStops = listOf(Color(0xFFF8EDCB), Color(0xFFD7EAF7), Color(0xFFEEF5FA))
    private val DarkStops = listOf(Color(0xFF27231F), Color(0xFF1F2C40), Color(0xFF1A2738))

    /** Colour at the bottom edge, used under the tab bar so the two join without a seam. */
    fun bottom(dark: Boolean): Color = if (dark) DarkStops[2] else LightStops[2]

    /** Translucent card surface that lets the background show through a little. */
    fun surface(dark: Boolean): Color = if (dark) Color(0xE0222428) else Color(0xE6FFFDF7)

    // Ridge points on a 360-wide canvas: x, offset from the ridge line.
    private val Ridge = listOf(
        0 to 12, 20 to 2, 38 to 6, 56 to -10, 74 to -4, 94 to -20, 116 to -12, 134 to -24, 156 to -16, 174 to -28,
        196 to -18, 212 to -26, 234 to -14, 256 to -22, 278 to -10, 298 to -18, 320 to -8, 340 to -14, 360 to -12,
    )

    // Fixed specks (x share, y share of the top band, radius in dp, opacity share).
    private val Specks = java.util.Random(3).let { r -> List(45) { floatArrayOf(r.nextFloat(), r.nextFloat(), 0.6f + r.nextFloat() * 1.4f, 0.4f + r.nextFloat() * 0.6f) } }

    @Composable
    fun Draw(modifier: Modifier = Modifier) {
        val dark = ZnakyTheme.colors.isDark
        Canvas(modifier) {
            val stops = if (dark) DarkStops else LightStops
            drawRect(Brush.verticalGradient(0f to stops[0], 0.4f to stops[1], 1f to stops[2]))
            val speck = if (dark) Color(0xFFE9D9A8) else Color(0xFFC98A3A)
            val alpha = if (dark) 0.18f else 0.28f
            val band = size.height * 0.3f
            Specks.forEach { (x, y, r, a) ->
                drawCircle(speck.copy(alpha = alpha * a), radius = r.dp.toPx(), center = Offset(x * size.width, y * band))
            }
            val sx = size.width / 360f
            val line = size.height * 0.33f
            val path = Path().apply {
                Ridge.forEachIndexed { i, (x, dy) -> if (i == 0) moveTo(x * sx, line + dy.dp.toPx()) else lineTo(x * sx, line + dy.dp.toPx()) }
                lineTo(size.width, size.height)
                lineTo(0f, size.height)
                close()
            }
            drawPath(path, if (dark) Color(0xFF2A3D58) else Color(0xFFBBDCF3), alpha = 0.55f)
        }
    }
}
