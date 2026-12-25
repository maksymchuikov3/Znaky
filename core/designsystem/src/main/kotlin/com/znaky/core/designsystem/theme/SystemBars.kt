package com.znaky.core.designsystem.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat

/**
 * The colour behind the system bars. Screens with a background of their own announce it with [SystemBarIcons]; the last
 * one shown wins, and when it leaves, the previous one counts again. Without any, the theme's background is used.
 */
@Stable
class SystemBarsState {
    private val screens = mutableStateListOf<Pair<Any, Color>>()

    fun background(theme: Color): Color = screens.lastOrNull()?.second ?: theme

    fun show(screen: Any, color: Color) {
        val at = screens.indexOfFirst { it.first === screen }
        if (at < 0) screens.add(screen to color) else if (screens[at].second != color) screens[at] = screen to color
    }

    fun leave(screen: Any) {
        screens.removeAll { it.first === screen }
    }
}

val LocalSystemBars = staticCompositionLocalOf<SystemBarsState?> { null }

/** White time, network and battery icons on a dark background, dark ones on a light background. */
fun Color.needsLightIcons(): Boolean = luminance() < 0.4f

/** Matches the icons of the status and navigation bars to the [background] of this screen or full-screen dialog, whatever the app theme is. */
@Composable
fun SystemBarIcons(background: Color) {
    val view = LocalView.current
    val dialog = (view.parent as? DialogWindowProvider)?.window
    if (dialog != null) {
        SideEffect {
            WindowCompat.getInsetsController(dialog, view).run {
                isAppearanceLightStatusBars = !background.needsLightIcons()
                isAppearanceLightNavigationBars = !background.needsLightIcons()
            }
        }
        return
    }
    val bars = LocalSystemBars.current ?: return
    val screen = remember { Any() }
    SideEffect { bars.show(screen, background) }
    DisposableEffect(bars) { onDispose { bars.leave(screen) } }
}
