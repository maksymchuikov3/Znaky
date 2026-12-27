package com.znaky.app

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import com.znaky.core.designsystem.component.APP_NAME
import com.znaky.core.designsystem.component.AppName
import com.znaky.core.designsystem.component.appNameAccent
import com.znaky.core.designsystem.R as DsR

/** Soft splash colours: peach to lilac by day, plum dusk at night. Match values(-night)/colors.xml. */
private class SplashPalette(dark: Boolean) {
    val top = if (dark) Color(0xFF1C1B24) else Color(0xFFFBF3EE)
    val bottom = if (dark) Color(0xFF26222F) else Color(0xFFF1E9F7)
    val blobA = if (dark) Color(0xFF3A3346) else Color(0xFFF8D9D2)
    val blobB = if (dark) Color(0xFF332D44) else Color(0xFFE4DAF6)
    val ink = if (dark) Color(0xFFF1EEF6) else Color(0xFF3A2F4A)
    val ink2 = if (dark) Color(0xFFA79FB8) else Color(0xFF7F7390)
    val road = if (dark) Color(0xFF3A3548) else Color(0xFFEADFEA)
    val dash = if (dark) Color(0xFF5C5570) else Color(0xFFFFFFFF)
    val coral = Color(0xFFEE6B5B)
}

/**
 * Opening screen of the app, drawn over the app while it starts: the icon pops in, the name and the
 * slogan rise, and a little car drives along the road under them. Then everything fades into the
 * app and [onFinished] removes the overlay.
 */
@Composable
fun SplashOverlay(dark: Boolean, onFinished: () -> Unit) {
    val p = remember(dark) { SplashPalette(dark) }
    val icon = remember { Animatable(0f) }
    val text = remember { Animatable(0f) }
    val drive = remember { Animatable(0f) }
    val fade = remember { Animatable(1f) }
    LaunchedEffect(Unit) {
        coroutineScope {
            async { icon.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessLow)) }
            async {
                delay(180)
                text.animateTo(1f, tween(420, easing = FastOutSlowInEasing))
            }
            async { drive.animateTo(1f, tween(1500, easing = LinearEasing)) }
        }
        fade.animateTo(0f, tween(320))
        onFinished()
    }
    Box(
        Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = fade.value }
            .background(Brush.verticalGradient(listOf(p.top, p.bottom)))
            .semantics { contentDescription = APP_NAME },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            drawCircle(p.blobA, size.minDimension * 0.42f, Offset(size.width * 0.08f, size.height * 0.16f))
            drawCircle(p.blobB, size.minDimension * 0.5f, Offset(size.width * 1.02f, size.height * 0.86f))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(
                Modifier
                    .size(116.dp)
                    .graphicsLayer {
                        val k = icon.value
                        scaleX = 0.6f + 0.4f * k
                        scaleY = 0.6f + 0.4f * k
                        alpha = k.coerceIn(0f, 1f)
                    }
                    .shadow(18.dp, CircleShape, ambientColor = p.coral.copy(alpha = 0.35f), spotColor = p.coral.copy(alpha = 0.35f))
                    .clip(CircleShape),
            ) {
                // The launcher icon's own layers; the adaptive icon's safe zone is the middle 72 of 108 dp.
                Image(painterResource(R.drawable.ic_launcher_background), contentDescription = null, modifier = Modifier.fillMaxSize().graphicsLayer { scaleX = 1.42f; scaleY = 1.42f })
                Image(painterResource(R.drawable.ic_launcher_foreground), contentDescription = null, modifier = Modifier.fillMaxSize().graphicsLayer { scaleX = 1.42f; scaleY = 1.42f })
            }
            Column(
                Modifier.padding(top = 8.dp).graphicsLayer {
                    alpha = text.value
                    translationY = (1f - text.value) * 18.dp.toPx()
                },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                AppName(TextStyle(fontSize = 40.sp, fontWeight = FontWeight.Black, letterSpacing = (-0.5).sp), p.ink, Modifier.padding(horizontal = 20.dp), accent = appNameAccent(dark))
                Text("ПРАВА З ПЕРШОЇ СПРОБИ", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.6.sp, color = p.ink2, textAlign = TextAlign.Center)
            }
        }
        // A short road at the bottom with the car driving across it.
        BoxWithConstraints(Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 56.dp).fillMaxWidth(0.62f).height(34.dp)) {
            val travel = maxWidth - 30.dp
            Canvas(Modifier.fillMaxSize()) {
                val roadH = 8.dp.toPx()
                val y = size.height - roadH
                drawRoundRect(p.road, Offset(0f, y), Size(size.width, roadH), CornerRadius(roadH / 2))
                val dashW = 10.dp.toPx()
                var x = dashW - (drive.value * 12f * dashW) % (dashW * 2f)
                while (x < size.width - dashW) {
                    if (x > 0f) drawRoundRect(p.dash, Offset(x, y + roadH / 2 - 1.dp.toPx()), Size(dashW, 2.dp.toPx()), CornerRadius(1.dp.toPx()))
                    x += dashW * 2f
                }
            }
            Image(
                painterResource(DsR.drawable.ph_car_profile),
                contentDescription = null,
                colorFilter = ColorFilter.tint(p.coral),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(bottom = 5.dp)
                    .size(30.dp)
                    .graphicsLayer { translationX = drive.value * travel.toPx() },
            )
        }
    }
}
