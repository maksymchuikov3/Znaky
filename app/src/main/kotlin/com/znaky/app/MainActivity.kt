package com.znaky.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.znaky.app.navigation.ZnakyApp
import com.znaky.core.designsystem.component.LocalExplanationVoice
import com.znaky.core.designsystem.hero.HeroStage
import com.znaky.core.designsystem.theme.DarkZnakyColors
import com.znaky.core.designsystem.theme.LightZnakyColors
import com.znaky.core.designsystem.theme.LocalSystemBars
import com.znaky.core.designsystem.theme.SystemBarsState
import com.znaky.core.designsystem.theme.ZnakyTheme
import com.znaky.core.designsystem.theme.needsLightIcons
import com.znaky.core.domain.repository.ThemeMode
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private val appViewModel: AppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val mode by appViewModel.themeMode.collectAsStateWithLifecycle()
            val dark = when (mode) {
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
            }
            // Status bar icons follow the background of the screen on show, neither the phone's theme nor the app's alone.
            val screens = remember { SystemBarsState() }
            val lightIcons = screens.background((if (dark) DarkZnakyColors else LightZnakyColors).background).needsLightIcons()
            DisposableEffect(lightIcons) {
                val bars = if (lightIcons) {
                    SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
                }
                enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
                onDispose {}
            }
            // The opening screen plays once per start of the app, not after a rotation.
            var splash by rememberSaveable { mutableStateOf(true) }
            val voice by appViewModel.explanationVoice.collectAsStateWithLifecycle()
            CompositionLocalProvider(LocalSystemBars provides screens, LocalExplanationVoice provides voice) {
                ZnakyTheme(darkTheme = dark) {
                    Box(Modifier.fillMaxSize()) {
                        // The vehicle of the home picture can drive over the whole app, the tab bar too.
                        HeroStage { ZnakyApp() }
                        if (splash) SplashOverlay(dark = dark, onFinished = { splash = false })
                    }
                }
            }
        }
    }
}
