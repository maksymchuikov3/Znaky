package com.znaky.feature.car

import android.annotation.SuppressLint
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.znaky.core.designsystem.R as DsR

/** Pictures that move in the term's card → what happens in them. Sources: feature/car/web3d/glossary. */
internal val GlossaryScenes = mapOf(
    "obgin" to "Обгін. Синій автомобіль пропускає зустрічний, вмикає лівий покажчик повороту, виїжджає на смугу зустрічного руху, " +
        "випереджає помаранчевий автомобіль і повертається на свою смугу.",
)

private const val TAG = "StartPdr3D"

/** Calls from the page arrive on a background thread and are passed to the main one. */
internal class GlossarySceneBridge(private val ready: () -> Unit, private val fail: () -> Unit) {
    private val main = Handler(Looper.getMainLooper())

    @JavascriptInterface
    fun onReady() {
        Log.i(TAG, "glossary scene: first frame")
        main.post(ready)
    }

    @JavascriptInterface
    fun onFail(reason: String) {
        Log.w(TAG, "glossary scene stopped: $reason")
        main.post(fail)
    }
}

/**
 * The term's picture as a live 3D scene. The still picture lies underneath: it is shown until the first frame, and stays when
 * animations are switched off in the system, WebGL is missing or the phone is too slow. A tap pauses and resumes.
 */
@Composable
internal fun GlossaryMovingPicture(id: String, dark: Boolean, description: String) {
    val context = LocalContext.current
    val still = remember(context) { Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f }
    key(id, dark) {
        var failed by remember { mutableStateOf(false) }
        Box(Modifier.fillMaxWidth().aspectRatio(GLOSSARY_PICTURE_RATIO).clip(RoundedCornerShape(16.dp))) {
            GlossaryPicture(id, dark, GlossaryScenes[id] ?: description)
            if (!still && !failed) LiveScene(id, dark) { failed = true }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun LiveScene(id: String, dark: Boolean, onFail: () -> Unit) {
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
                addJavascriptInterface(GlossarySceneBridge({ ready = true }, onFail), "Android")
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
        Modifier.fillMaxSize().clickable(enabled = ready, role = Role.Button, onClickLabel = if (paused) "Продовжити анімацію" else "Зупинити анімацію") { paused = !paused },
        contentAlignment = Alignment.BottomEnd,
    ) {
        if (paused) {
            Box(Modifier.padding(8.dp).size(32.dp).clip(CircleShape).background(Color(0x99222428)), contentAlignment = Alignment.Center) {
                Icon(painterResource(DsR.drawable.ph_play), contentDescription = "Анімацію зупинено", tint = Color.White, modifier = Modifier.size(16.dp))
            }
        }
    }
}
