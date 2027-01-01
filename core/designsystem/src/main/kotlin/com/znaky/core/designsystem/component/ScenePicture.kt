package com.znaky.core.designsystem.component

import android.annotation.SuppressLint
import android.graphics.BitmapFactory
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.Log
import android.view.View
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.znaky.core.designsystem.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// The pictures and the page with the 3D scenes are assets of feature:car (web3d/glossary), shared by «Словник водія»
// and the guide «Основи керування ТЗ».

const val SCENE_RATIO = 312f / 170f

private const val TAG = "StartPdr3D"

/**
 * Own illustration from assets glossary/<id>_L|D.webp. [ratio] null fills [modifier]'s box (thumbnails);
 * [sample] decodes a smaller bitmap (4 → a quarter of each side) for list rows.
 */
@Composable
fun ScenePicture(
    id: String,
    dark: Boolean,
    description: String,
    modifier: Modifier = Modifier.fillMaxWidth(),
    corner: Int = 16,
    ratio: Float? = SCENE_RATIO,
    sample: Int = 1,
) {
    val context = LocalContext.current
    val path = "glossary/${id}_${if (dark) "D" else "L"}.webp"
    var bitmap by remember(path, sample) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(path, sample) {
        bitmap = withContext(Dispatchers.IO) {
            runCatching {
                val opts = BitmapFactory.Options().apply { inSampleSize = sample }
                context.assets.open(path).use { BitmapFactory.decodeStream(it, null, opts)?.asImageBitmap() }
            }.getOrNull()
        }
    }
    val box = (if (ratio != null) modifier.aspectRatio(ratio) else modifier).clip(RoundedCornerShape(corner.dp))
    val b = bitmap
    if (b == null) {
        Box(box.background(Color(0x14808080)))
    } else {
        Image(b, contentDescription = description, modifier = box, contentScale = ContentScale.Crop)
    }
}

/** Calls from the page arrive on a background thread and are passed to the main one. */
internal class SceneBridge(private val id: String, private val ready: () -> Unit, private val fail: () -> Unit) {
    private val main = Handler(Looper.getMainLooper())

    @JavascriptInterface
    fun onReady() {
        Log.i(TAG, "glossary scene: first frame, $id")
        main.post(ready)
    }

    @JavascriptInterface
    fun onFail(reason: String) {
        Log.w(TAG, "glossary scene stopped: $reason")
        main.post(fail)
    }
}

/**
 * A picture as a live 3D scene. The still picture lies underneath: it is shown until the first frame, and stays when
 * animations are switched off in the system, WebGL is missing or the phone is too slow. A tap pauses and resumes;
 * [edge] leaves the sides of the picture to taps of the screen around it. [live] false keeps the still picture.
 */
@Composable
fun MovingPicture(
    id: String,
    dark: Boolean,
    description: String,
    modifier: Modifier = Modifier.fillMaxWidth(),
    live: Boolean = true,
    edge: Dp = 0.dp,
) {
    val context = LocalContext.current
    val still = remember(context) { Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f }
    key(id, dark) {
        var failed by remember { mutableStateOf(false) }
        Box(modifier.aspectRatio(SCENE_RATIO).clip(RoundedCornerShape(16.dp))) {
            ScenePicture(id, dark, description)
            if (live && !still && !failed) LiveScene(id, dark, edge) { failed = true }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun LiveScene(id: String, dark: Boolean, edge: Dp, onFail: () -> Unit) {
    var view by remember { mutableStateOf<WebView?>(null) }
    var ready by remember { mutableStateOf(false) }
    var paused by remember { mutableStateOf(false) }
    LaunchedEffect(view, ready, paused) { if (ready) view?.evaluateJavascript("gl.play(${!paused})", null) }
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { view?.onPause() }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { view?.onResume() }
    AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { ctx ->
            WebView(ctx).apply {
                layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                setBackgroundColor(android.graphics.Color.TRANSPARENT)
                importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
                settings.javaScriptEnabled = true
                settings.blockNetworkLoads = true
                isVerticalScrollBarEnabled = false
                isHorizontalScrollBarEnabled = false
                // Without this a crash of the page's own process (e.g. low memory) would close the whole app.
                webViewClient = object : WebViewClient() {
                    override fun onRenderProcessGone(gone: WebView, detail: RenderProcessGoneDetail): Boolean {
                        Log.w(TAG, "glossary scene: page process gone")
                        onFail()
                        return true
                    }
                }
                addJavascriptInterface(SceneBridge(id, { ready = true }, onFail), "Android")
                loadUrl("file:///android_asset/glossary3d/index.html${if (dark) "?dark" else ""}#$id")
                view = this
            }
        },
        onRelease = {
            view = null
            it.removeJavascriptInterface("Android")
            it.destroy()
        },
    )
    // On top of the page, so that a drag still scrolls the card.
    Box(
        Modifier.fillMaxSize().padding(horizontal = edge).clickable(enabled = ready, role = Role.Button, onClickLabel = if (paused) "Продовжити анімацію" else "Зупинити анімацію") { paused = !paused },
        contentAlignment = Alignment.BottomEnd,
    ) {
        if (paused) {
            Box(Modifier.padding(8.dp).size(32.dp).clip(CircleShape).background(Color(0x99222428)), contentAlignment = Alignment.Center) {
                Icon(painterResource(R.drawable.ph_play), contentDescription = "Анімацію зупинено", tint = Color.White, modifier = Modifier.size(16.dp))
            }
        }
    }
}
