package com.znaky.feature.car

import android.annotation.SuppressLint
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import com.znaky.core.designsystem.R as DsR
import com.znaky.core.designsystem.component.RuleTarget
import com.znaky.core.designsystem.theme.ZnakyTheme
import com.znaky.core.designsystem.theme.ZnakyType
import android.view.ViewGroup
import android.webkit.WebView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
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
    kind: String, data: AnatomyData, selected: String?, onClose: () -> Unit, onOpenTheory: (RuleTarget) -> Unit = {}, onLesson: (String) -> Unit,
) {
    val vehicle = if (kind == "ice") "car" else kind
    var attempt by rememberSaveable { mutableIntStateOf(0) }
    val scene = remember(vehicle, attempt) { Scene() }
    val groups = remember(kind) { sceneGroups(kind) }
    val info = data.kinds.getValue(kind)
    val ids = remember(kind) { info.parts.filter { it in data.parts } }
    var index by rememberSaveable(kind) { mutableIntStateOf(ids.indexOf(selected).coerceAtLeast(0)) }
    var apart by rememberSaveable(kind) { mutableStateOf(false) }
    // Close-up of the chosen part's group; only in the exploded view, after a tap on the model.
    var near by rememberSaveable(kind) { mutableStateOf(false) }
    var list by rememberSaveable(kind) { mutableStateOf(false) }
    var timeout by remember(scene) { mutableStateOf(false) }
    // The model was turned or zoomed by finger: the way back is offered.
    var turned by remember(scene) { mutableStateOf(false) }
    val context = LocalContext.current
    val hints = remember(context) { context.getSharedPreferences("overview_done", Context.MODE_PRIVATE) }
    // Shown until the first turn ever.
    var hint by remember { mutableStateOf(!hints.getBoolean(TURN_KNOWN, false)) }
    val id = ids[index.coerceIn(0, ids.lastIndex)]
    val part = data.parts.getValue(id)
    val dark = ZnakyTheme.colors.isDark
    val look = if (dark) DarkLook else LightLook
    var stop by rememberSaveable { mutableStateOf(SheetStop.Half) }
    var covered by remember { mutableStateOf(0.dp) }
    BackHandler(enabled = stop == SheetStop.Full) { stop = SheetStop.Half }
    BackHandler(enabled = list) { list = false }
    LaunchedEffect(scene, scene.ready) {
        if (!scene.ready) {
            delay(30000)
            timeout = true
        } else {
            scene.set("{studio:true}")
            delay(600)
            scene.set(if (hint) "{sway:true}" else "{}")
        }
    }
    LaunchedEffect(scene, scene.ready, dark) {
        scene.set("{theme:'${if (dark) "dark" else "light"}'}")
    }
    LaunchedEffect(scene, scene.ready, id) {
        scene.set("{part:'$id',name:${org.json.JSONObject.quote(part.name)}}")
    }
    val focus = if (apart && near) groups.entries.find { id in it.value }?.key else null
    LaunchedEffect(scene, scene.ready, focus, apart) {
        scene.set(if (focus != null) "{focus:'$focus'}" else "{focus:null,explode:${if (apart) 1 else 0},animate:true}")
    }
    Box(Modifier.fillMaxSize().background(look.stage)) {
    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onClose) {
                Box(Modifier.size(40.dp).background(look.panel, CircleShape), contentAlignment = Alignment.Center) {
                    Icon(painterResource(DsR.drawable.ph_caret_left), "Назад", tint = look.ink, modifier = Modifier.size(21.dp))
                }
            }
            Text(info.title, color = look.ink, style = ZnakyType.headline, modifier = Modifier.weight(1f),
                maxLines = 2, overflow = TextOverflow.Ellipsis)
            TextButton(
                enabled = scene.ready,
                onClick = {
                    near = false
                    apart = !apart
                },
                colors = ButtonDefaults.textButtonColors(containerColor = look.tint, contentColor = look.onTint),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            ) { Text(if (apart) "Зібрати" else "Розібрати", style = ZnakyType.footnote) }
        }
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().clipToBounds()) {
        // The model keeps the space above the sheet; the page's background runs under the sheet's rounded corners.
        Box(Modifier.fillMaxSize().padding(bottom = (covered - 24.dp).coerceAtLeast(0.dp)), contentAlignment = Alignment.Center) {
            key(scene) {
            AndroidView(
                modifier = Modifier.fillMaxSize().semantics { contentDescription = "3D-модель. Рух пальцем обертає її в будь-який бік, двома пальцями змінюється масштаб." },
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
                        }, pick = {}, part = { tapped ->
                            val i = ids.indexOf(tapped)
                            if (i >= 0) index = i
                            near = i >= 0
                        }, turned = { away ->
                            turned = away
                            if (away && hint) {
                                hint = false
                                hints.edit().putBoolean(TURN_KNOWN, true).apply()
                            }
                        }), "Android")
                        scene.view = this
                        loadUrl("file:///android_asset/overview3d/index.html${if (dark) "?dark" else ""}#$vehicle")
                    }
                },
                onRelease = { it.removeJavascriptInterface("Android"); it.destroy(); scene.view = null },
            )
            }
            if (scene.ready) StageControls(hint, turned, look) { scene.set("{reset:true}") }
            if (!scene.ready) {
                Box(Modifier.fillMaxSize().background(look.stage)) { VehiclePreview(vehicle) }
                Column(Modifier.align(Alignment.BottomCenter), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(if (timeout) "Модель завантажується довше, ніж зазвичай" else "Завантаження моделі…",
                        color = look.ink, modifier = Modifier.padding(16.dp))
                    if (timeout) TextButton(onClick = { attempt++ }) {
                        Text("Спробувати ще раз", color = look.onTint)
                    }
                }
            }
        }
        PartSheet(
            part = part, index = index, count = ids.size, look = look, stop = stop, onStop = { stop = it },
            onStep = { index = (index + it).coerceIn(0, ids.lastIndex) },
            onList = { list = true },
            onLesson = { onLesson(id) },
            onRest = { covered = it },
            quotes = data.quotes(id), onOpenTheory = onOpenTheory,
        )
        }
    }
    // The system bar area continues the sheet.
    Spacer(Modifier.align(Alignment.BottomCenter).fillMaxWidth().windowInsetsBottomHeight(WindowInsets.navigationBars).background(look.panel))
    if (list) PartList(ids.map { data.parts.getValue(it).name }, index, look, onClose = { list = false }) {
        index = it
        list = false
    }
    }
}

private const val TURN_KNOWN = "model_turned"

/** Over the lower edge of the model: a hint until the first turn, then the way back to the opening view. */
@Composable
internal fun BoxScope.StageControls(hint: Boolean, turned: Boolean, look: ExplorerLook, onReset: () -> Unit) {
    AnimatedVisibility(hint, Modifier.align(Alignment.BottomCenter).padding(bottom = 36.dp), enter = fadeIn(), exit = fadeOut()) {
        Row(
            Modifier.background(look.panel, CircleShape).padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(painterResource(DsR.drawable.ph_arrows_clockwise), null, tint = look.onTint, modifier = Modifier.size(18.dp))
            Text("Модель обертається пальцем", style = ZnakyType.footnote, color = look.ink)
        }
    }
    AnimatedVisibility(turned, Modifier.align(Alignment.BottomEnd).padding(end = 16.dp, bottom = 36.dp), enter = fadeIn(), exit = fadeOut()) {
        Surface(onClick = onReset, shape = CircleShape, color = look.tint, contentColor = look.onTint, modifier = Modifier.size(48.dp)) {
            Box(contentAlignment = Alignment.Center) {
                Icon(painterResource(DsR.drawable.ph_arrow_counter_clockwise), "Початковий вигляд", Modifier.size(22.dp))
            }
        }
    }
}
