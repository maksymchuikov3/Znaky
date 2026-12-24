package com.znaky.feature.car

import android.annotation.SuppressLint
import android.view.ScaleGestureDetector
import android.view.ViewGroup
import android.webkit.WebView
import androidx.compose.foundation.background
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.delay

// Mirrors GROUP in web3d/src/90-rz.js. Unmapped items remain available in the numbered catalogue.
private fun sceneGroups(kind: String) = when (kind) {
    "moto" -> mapOf(
        "orange" to setOf("motoEngine", "motoRadiator", "motoTank", "motoExhaust"),
        "purple" to setOf("chain", "wetClutch", "seqBox"),
        "red" to setOf("motoBrakes", "fork", "rearShock", "motoTyres"),
        "green" to setOf("controls", "helmet", "motoMirrors"),
    )
    "boat" -> mapOf(
        "blue" to setOf("outboard", "propeller", "transom"),
        "green" to setOf("navlights", "console", "throttle", "killcord", "vests", "lifebuoy", "fueltank", "anchor", "fireext", "paddles", "bilge", "boatHorn"),
    )
    "ev" -> mapOf(
        "green" to setOf("evbattery", "port", "cooling", "hvcables"),
        "blue" to setOf("motor", "inverter", "reducer", "regen", "cv"),
    )
    "ice" -> mapOf(
        "orange" to setOf("engine", "radiator", "tank", "exhaust", "airfilter", "oil"),
        "purple" to setOf("clutch", "gearbox", "cv"),
        "blue" to setOf("suspension", "steering", "tyres"),
        "red" to setOf("brakefluid", "safety"),
        "yellow" to setOf("battery12", "electric", "lights", "horn", "wipers", "dash"),
        "green" to setOf("pedals", "kit"),
    )
    else -> emptyMap()
}

@SuppressLint("SetJavaScriptEnabled", "ClickableViewAccessibility")
@Composable
internal fun VehicleExplorer(
    kind: String, data: AnatomyData, selected: String?, onClose: () -> Unit, onPart: (String) -> Unit,
) {
    val vehicle = if (kind == "ice") "car" else kind
    var attempt by rememberSaveable { mutableIntStateOf(0) }
    val scene = remember(vehicle, attempt) { Scene() }
    val groups = remember(kind) { sceneGroups(kind) }
    val info = data.kinds.getValue(kind)
    var focus by rememberSaveable(kind) { mutableStateOf(groups.entries.find { selected != null && selected in it.value }?.key) }
    var apart by rememberSaveable(kind) { mutableStateOf(focus != null) }
    var timeout by remember(scene) { mutableStateOf(false) }
    val shown = info.parts.filter { focus == null || it in focus?.let { groups[it] }.orEmpty() }
    LaunchedEffect(scene, scene.ready) {
        if (!scene.ready) {
            delay(30000)
            timeout = true
        } else {
            scene.set("{theme:'dark'}")
            delay(600)
            scene.set("{}")
        }
    }
    LaunchedEffect(scene, scene.ready, focus, apart) {
        if (scene.ready) {
            val hue = focus
            scene.set(if (hue != null) "{focus:'$hue'}" else "{focus:null,explode:${if (apart) 1 else 0},animate:true}")
        }
    }
    Column(Modifier.fillMaxSize().background(Color(0xFF0B162A)).statusBarsPadding().navigationBarsPadding()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onClose) { Text("Назад", color = Color.White) }
            Text(info.title, color = Color.White, modifier = Modifier.weight(1f), maxLines = 1)
            if (scene.ready) TextButton(onClick = {
                focus = null
                apart = !apart
                scene.view?.let { it.scaleX = 1f; it.scaleY = 1f }
            }) { Text(if (apart) "Зібрати" else "Розібрати", color = Color(0xFFAACAFF)) }
        }
        Box(Modifier.weight(1f).fillMaxWidth().clipToBounds(), contentAlignment = Alignment.Center) {
            key(scene) {
            AndroidView(
                modifier = Modifier.fillMaxSize().semantics { contentDescription = "3D-модель. Проведіть убік для обертання, двома пальцями змінюйте масштаб." },
                factory = { ctx ->
                    WebView(ctx).apply {
                        layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                        setBackgroundColor(android.graphics.Color.TRANSPARENT)
                        settings.javaScriptEnabled = true
                        webChromeClient = android.webkit.WebChromeClient()
                        isVerticalScrollBarEnabled = false
                        isHorizontalScrollBarEnabled = false
                        addJavascriptInterface(Bridge(ready = {}, firstFrame = {
                            // rz issues onReady before its first requestAnimationFrame. Wait for the
                            // rendered frame and the WebView compositor before enabling controls.
                            scene.view?.postVisualStateCallback(1L, object : WebView.VisualStateCallback() {
                                override fun onComplete(requestId: Long) {
                                    if (scene.view != null) scene.ready = true
                                }
                            })
                        }, pick = { hue ->
                            focus = hue.takeIf { it in groups }
                            if (focus != null) apart = true
                        }), "Android")
                        val pinch = ScaleGestureDetector(ctx, object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
                            override fun onScale(detector: ScaleGestureDetector): Boolean {
                                scaleX = (scaleX * detector.scaleFactor).coerceIn(1f, 2.5f)
                                scaleY = scaleX
                                return true
                            }
                        })
                        setOnTouchListener { _, e -> pinch.onTouchEvent(e); false }
                        scene.view = this
                        loadUrl("file:///android_asset/overview3d/index.html?dark#$vehicle")
                    }
                },
                onRelease = { it.removeJavascriptInterface("Android"); it.destroy(); scene.view = null },
            )
            }
            if (!scene.ready) {
                VehiclePreview(vehicle, true, Color(0xFF0B162A))
                Column(Modifier.align(Alignment.BottomCenter).background(Color(0xFF0B162A)), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(if (timeout) "Модель завантажується довше, ніж зазвичай" else "Завантаження моделі…",
                        color = Color.White, modifier = Modifier.padding(16.dp))
                    if (timeout) TextButton(onClick = { attempt++ }) {
                        Text("Спробувати ще раз", color = Color(0xFFAACAFF))
                    }
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 12.dp)) {
            Text(if (focus == null) "Торкнися системи або вибери деталь" else "Деталі системи · ${shown.size}",
                color = Color.White, modifier = Modifier.weight(1f))
            if (focus != null) TextButton(onClick = { focus = null }) { Text("Усі деталі", color = Color(0xFFAACAFF)) }
        }
        key(focus) {
            Column(Modifier.fillMaxWidth().heightIn(max = 148.dp).verticalScroll(rememberScrollState()).padding(horizontal = 12.dp)) {
                shown.forEach { id ->
                    TextButton(onClick = { onPart(id) }, modifier = Modifier.fillMaxWidth()) {
                        Text("${info.parts.indexOf(id) + 1} · ${data.parts.getValue(id).name}",
                            modifier = Modifier.fillMaxWidth(), color = if (selected == id) Color(0xFFFFBD70) else Color(0xFFB6D2FF))
                    }
                }
            }
        }
    }
}
