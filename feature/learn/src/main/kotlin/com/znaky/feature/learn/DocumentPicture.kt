package com.znaky.feature.learn

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.znaky.core.designsystem.R as DsR
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * A picture of the official document (a table of signals, signs or buoys from the ПСВВШУ appendices),
 * shown as printed: on a white card in both themes, full width. Its small print needs a closer look,
 * so a tap opens it full screen with pinch to zoom.
 */
@Composable
internal fun DocumentPicture(src: String, w: Int, h: Int, description: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var bitmap by remember(src) { mutableStateOf<ImageBitmap?>(null) }
    var zoomed by remember { mutableStateOf(false) }
    LaunchedEffect(src) {
        bitmap = withContext(Dispatchers.IO) {
            runCatching { context.assets.open(src).use { BitmapFactory.decodeStream(it)?.asImageBitmap() } }.getOrNull()
        }
    }
    val ratio = if (w > 0 && h > 0) w.toFloat() / h else 1.6f
    Box(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White)
            .clickable(enabled = bitmap != null) { zoomed = true }
            .padding(6.dp)
            .semantics { if (description.isNotBlank()) contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        val b = bitmap
        if (b == null) {
            Box(Modifier.fillMaxWidth().aspectRatio(ratio))
        } else {
            Image(b, contentDescription = null, contentScale = ContentScale.Fit, filterQuality = FilterQuality.High, modifier = Modifier.fillMaxWidth().aspectRatio(ratio))
        }
    }
    val b = bitmap
    if (zoomed && b != null) DocumentZoom(b) { zoomed = false }
}

/** Full-screen view of a document picture: pinch to zoom up to 6×, drag to move, tap to close. */
@Composable
private fun DocumentZoom(bitmap: ImageBitmap, onClose: () -> Unit) {
    var scale by remember { mutableStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        com.znaky.core.designsystem.theme.SystemBarIcons(Color.White)
        Box(
            Modifier.fillMaxSize().background(Color.White).clickable(onClick = onClose),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                bitmap = bitmap,
                contentDescription = "Збільшене зображення",
                contentScale = ContentScale.Fit,
                filterQuality = FilterQuality.High,
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            scale = (scale * zoom).coerceIn(1f, 6f)
                            offset = if (scale == 1f) Offset.Zero else offset + pan
                        }
                    }
                    .graphicsLayer(scaleX = scale, scaleY = scale, translationX = offset.x, translationY = offset.y),
            )
            // The app's close button: a 28 dp circle with a 14 dp ×, 8 dp from the top and right edge.
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(8.dp)
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(Color(0x1F000000))
                    .clickable(role = Role.Button, onClick = onClose)
                    .semantics { contentDescription = "Закрити" },
                contentAlignment = Alignment.Center,
            ) {
                Icon(painterResource(DsR.drawable.ph_x), contentDescription = null, tint = Color(0xFF2B2722), modifier = Modifier.size(14.dp))
            }
        }
    }
}
