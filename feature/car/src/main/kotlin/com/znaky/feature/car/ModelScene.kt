package com.znaky.feature.car

import android.graphics.BitmapFactory
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.webkit.JavascriptInterface
import android.webkit.WebView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.znaky.core.designsystem.theme.ZnakyTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val TAG = "StartPdr3D"

/** Calls from the page; they arrive on a background thread and are passed to the main one. */
internal class Bridge(
    private val ready: () -> Unit,
    private val pick: (String) -> Unit,
    private val firstFrame: (() -> Unit)? = null,
    private val part: (String) -> Unit = {},
    private val turned: (Boolean) -> Unit = {},
) {
    private val main = Handler(Looper.getMainLooper())

    @JavascriptInterface
    fun onReady() {
        main.post(ready)
    }

    /** Diagnostics from the page (first frame size, WebGL renderer, errors) go to logcat. */
    @JavascriptInterface
    fun log(message: String) {
        Log.i(TAG, message)
        if (message.startsWith("first frame ")) firstFrame?.let { callback -> main.post { callback() } }
    }

    @JavascriptInterface
    fun onPick(hue: String) {
        main.post { pick(hue) }
    }

    /** A tap on one part in the step-by-step viewer; empty when the tap missed the model. */
    @JavascriptInterface
    fun onPart(id: String) {
        main.post { part(id) }
    }

    /** The view differs from the opening one (turned or zoomed by finger), or is back to it. */
    @JavascriptInterface
    fun onTurned(away: Boolean) {
        main.post { turned(away) }
    }
}

/** Holds the scene's WebView and forwards state to it once the page is ready. */
internal class Scene {
    var view: WebView? = null
    var ready by mutableStateOf(false)
    fun set(js: String) {
        if (ready) view?.evaluateJavascript("window.rz&&rz.set($js)", null)
    }
}

/** The opening pose of the 3D model as a picture, seen until the scene is ready. */
@Composable
internal fun VehiclePreview(vehicle: String, scale: ContentScale = ContentScale.Fit) {
    val image = rememberAssetImage("overview3d/${vehicle}_${if (ZnakyTheme.colors.isDark) "dark" else "light"}.webp")
    if (image != null) Image(image, contentDescription = null, contentScale = scale, modifier = Modifier.fillMaxSize())
}

private val portraits = listOf("ice", "oil", "cool", "clutch", "gearbox", "diff", "steer", "susp",
    "brake", "charge", "ev", "moto", "chain", "boat", "nav", "i4")

@Composable
internal fun PartPortrait(key: String, modifier: Modifier) {
    val cell = portraits.indexOf(key)
    if (cell >= 0) StudioImage(rememberAssetImage("overview3d/parts.webp"), cell, 4, modifier)
}

@Composable
private fun StudioImage(art: ImageBitmap?, cell: Int, grid: Int, modifier: Modifier) {
    Canvas(modifier) {
        if (art == null || cell !in 0 until grid * grid) return@Canvas
        val w = art.width / grid
        val h = art.height / grid
        val scale = minOf(size.width / w, size.height / h)
        val dw = (w * scale).toInt()
        val dh = (h * scale).toInt()
        if (dw < 1 || dh < 1) return@Canvas
        drawImage(art, srcOffset = IntOffset(cell % grid * w + 3, cell / grid * h + 3),
            srcSize = IntSize(w - 6, h - 6),
            dstOffset = IntOffset((size.width.toInt() - dw) / 2, (size.height.toInt() - dh) / 2),
            dstSize = IntSize(dw, dh), filterQuality = FilterQuality.High)
    }
}

/** Decodes a picture from assets off the main thread; null while loading or when it is missing. */
@Composable
internal fun rememberAssetImage(path: String): ImageBitmap? {
    val context = LocalContext.current
    val image by produceState<ImageBitmap?>(null, path) {
        value = withContext(Dispatchers.IO) {
            runCatching { context.assets.open(path).use { BitmapFactory.decodeStream(it)?.asImageBitmap() } }.getOrNull()
        }
    }
    return image
}
