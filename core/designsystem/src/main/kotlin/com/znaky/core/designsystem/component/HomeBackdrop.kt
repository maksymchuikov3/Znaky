package com.znaky.core.designsystem.component

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.znaky.core.designsystem.theme.ZnakyTheme

/**
 * The soft grey home background, also behind «Мій профіль». Light theme «Туманний», dark theme «Сутінки»: a flat
 * vertical gradient with nothing drawn on top. It stays still while the content scrolls over it.
 */
object HomeBackdrop {
    private val LightStops = listOf(Color(0xFFF1F3F6), Color(0xFFEAEEF2), Color(0xFFE6EAEF))
    private val DarkStops = listOf(Color(0xFF2A2D33), Color(0xFF25282E), Color(0xFF202328))

    /** Colour at the bottom edge, used under the tab bar so the two join without a seam. */
    fun bottom(dark: Boolean): Color = if (dark) DarkStops[2] else LightStops[2]

    /** Card surface over the background: white at 94% in light, graphite at 72% (28% see-through) in dark. */
    fun surface(dark: Boolean): Color = if (dark) Color(0xB834373E) else Color(0xF0FFFFFF)

    @Composable
    fun Draw(modifier: Modifier = Modifier) {
        val stops = if (ZnakyTheme.colors.isDark) DarkStops else LightStops
        Canvas(modifier) {
            drawRect(Brush.verticalGradient(0f to stops[0], 0.45f to stops[1], 1f to stops[2]))
        }
    }
}
