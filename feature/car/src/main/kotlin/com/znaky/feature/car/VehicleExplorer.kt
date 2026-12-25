package com.znaky.feature.car

import android.annotation.SuppressLint
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import com.znaky.core.designsystem.R as DsR
import com.znaky.core.designsystem.theme.ZnakyType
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
            scene.set("{theme:'dark',studio:true}")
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
    Column(Modifier.fillMaxSize().background(Color(0xFF10141E)).statusBarsPadding().navigationBarsPadding()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onClose) {
                Box(Modifier.size(40.dp).background(Color(0xFF222838), CircleShape), contentAlignment = Alignment.Center) {
                    Icon(painterResource(DsR.drawable.ph_caret_left), "Назад", tint = Color.White, modifier = Modifier.size(21.dp))
                }
            }
            Text(info.title, color = Color.White, style = ZnakyType.headline, modifier = Modifier.weight(1f),
                maxLines = 2, overflow = TextOverflow.Ellipsis)
            TextButton(
                enabled = scene.ready,
                onClick = {
                    focus = null
                    apart = !apart
                },
                colors = ButtonDefaults.textButtonColors(containerColor = Color(0xFF293354), contentColor = Color(0xFFD5DEFF)),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            ) { Text(if (apart) "Зібрати" else "Розібрати", style = ZnakyType.footnote) }
        }
        Box(Modifier.weight(1f).fillMaxWidth().clipToBounds(), contentAlignment = Alignment.Center) {
            key(scene) {
            AndroidView(
                modifier = Modifier.fillMaxSize().semantics { contentDescription = "3D-модель. Рух пальцем убік обертає її, двома пальцями змінюється масштаб." },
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
                        scene.view = this
                        loadUrl("file:///android_asset/overview3d/index.html?dark#$vehicle")
                    }
                },
                onRelease = { it.removeJavascriptInterface("Android"); it.destroy(); scene.view = null },
            )
            }
            if (!scene.ready) {
                VehiclePreview(vehicle)
                Column(Modifier.align(Alignment.BottomCenter).background(Color(0xFF10141E)), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(if (timeout) "Модель завантажується довше, ніж зазвичай" else "Завантаження моделі…",
                        color = Color.White, modifier = Modifier.padding(16.dp))
                    if (timeout) TextButton(onClick = { attempt++ }) {
                        Text("Спробувати ще раз", color = Color(0xFFAACAFF))
                    }
                }
            }
        }
        var all by rememberSaveable(kind, focus) { mutableStateOf(false) }
        var cursor by rememberSaveable(kind, focus) { mutableIntStateOf(0) }
        val options = shown.ifEmpty { info.parts }
        val index = cursor.coerceIn(0, options.lastIndex.coerceAtLeast(0))
        val id = options.getOrNull(index)
        val part = id?.let { data.parts[it] }
        Column(Modifier.fillMaxWidth().heightIn(max = 216.dp)
            .background(Color(0xFF21232D), androidx.compose.foundation.shape.RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
            .verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(if (all) "Усі деталі" else part?.name.orEmpty(), color = Color.White,
                    modifier = Modifier.weight(1f), fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                if (!all && options.isNotEmpty()) Text("${index + 1} із ${options.size}", color = Color(0xFFBBBBCC))
                TextButton(onClick = { all = !all }) {
                    Text(if (all) "Назад" else "Список", color = Color(0xFFB9BCFF))
                }
            }
            if (all) {
                info.parts.forEachIndexed { n, key ->
                    TextButton(onClick = { onPart(key) }, modifier = Modifier.fillMaxWidth()) {
                        Text("${n + 1} · ${data.parts.getValue(key).name}", modifier = Modifier.fillMaxWidth(), color = Color.White)
                    }
                }
            } else if (id != null && part != null) {
                Text(part.kid.ifBlank { part.tag }, color = Color(0xFFD4D5DF), maxLines = 2,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    androidx.compose.material3.Button(onClick = { onPart(id) }, modifier = Modifier.weight(1f),
                        colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = Color(0xFF6565CE))) {
                        Text("Як працює", color = Color.White)
                    }
                    for (direction in listOf(-1, 1)) {
                        val back = direction < 0
                        androidx.compose.material3.IconButton(onClick = {
                            cursor = (index + direction + options.size) % options.size
                        }, enabled = options.size > 1) {
                            androidx.compose.material3.Icon(androidx.compose.ui.res.painterResource(
                                if (back) com.znaky.core.designsystem.R.drawable.ph_caret_left else com.znaky.core.designsystem.R.drawable.ph_caret_right),
                                if (back) "Попередня деталь" else "Наступна деталь", tint = Color.White)
                        }
                    }
                }
            }
        }
    }
}
