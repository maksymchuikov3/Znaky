package com.znaky.feature.car

import android.annotation.SuppressLint
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.MotionEvent
import android.view.ViewGroup
import android.webkit.ConsoleMessage
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebView
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.znaky.core.designsystem.R as DsR
import com.znaky.core.designsystem.theme.ZnakyTheme
import com.znaky.core.designsystem.theme.ZnakyType
import kotlin.math.abs

/** Vehicles that have the detailed exploded model; any other keeps the simple 3D entry. */
internal fun hasExplodedModel(vehicle: String) = vehicle in setOf("car", "ev", "moto", "boat")

/** Pastel colour of an overview group on the model, the same as the scene uses. */
internal fun groupPastel(hue: String, dark: Boolean): Color = when (hue) {
    "orange" -> if (dark) Color(0xFFE79A68) else Color(0xFFF2A673)
    "purple" -> if (dark) Color(0xFF9D8BE0) else Color(0xFFA894E6)
    "blue" -> if (dark) Color(0xFF7499E0) else Color(0xFF7FA4EA)
    "red" -> if (dark) Color(0xFFE2848E) else Color(0xFFEE8F98)
    "yellow" -> if (dark) Color(0xFFDDBB5C) else Color(0xFFEAC766)
    else -> if (dark) Color(0xFF78C196) else Color(0xFF84CDA2)
}

private const val TAG = "Rushai3D"

/** Calls from the page; they arrive on a background thread and are passed to the main one. */
internal class Bridge(private val ready: () -> Unit, private val pick: (String) -> Unit) {
    private val main = Handler(Looper.getMainLooper())

    @JavascriptInterface
    fun onReady() {
        main.post(ready)
    }

    /** Diagnostics from the page (first frame size, WebGL renderer, errors) go to logcat. */
    @JavascriptInterface
    fun log(message: String) {
        Log.i(TAG, message)
    }

    @JavascriptInterface
    fun onPick(hue: String) {
        main.post { pick(hue) }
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

/**
 * The top of «Огляд ТЗ»: the 3D model of the car, EV, motorcycle or boat in x-ray with every system in its group colour,
 * a slider that takes the car apart into numbered nodes, group chips that bring one group forward,
 * and a card with that group's systems.
 */
internal fun androidx.compose.foundation.lazy.LazyListScope.explodedStage(
    vehicle: OverviewVehicle,
    onOpenSystem: (String) -> Unit,
    onOpen3D: () -> Unit,
) {
    item(key = "exploded:${vehicle.id}") { ExplodedStage(vehicle, onOpenSystem, onOpen3D) }
}

@SuppressLint("SetJavaScriptEnabled", "ClickableViewAccessibility")
@Composable
private fun ExplodedStage(vehicle: OverviewVehicle, onOpenSystem: (String) -> Unit, onOpen3D: () -> Unit) {
    val c = ZnakyTheme.colors
    val dark = c.isDark
    val scene = remember(vehicle.id) { Scene() }
    var explode by rememberSaveable(vehicle.id) { mutableFloatStateOf(0f) }
    var focus by rememberSaveable(vehicle.id) { mutableStateOf<String?>(null) }
    val groups = vehicle.groups
    val hues = remember(groups) { groups.map { it.hue }.toSet() }

    // Bring a newly loaded (or re-themed) page to the current state.
    LaunchedEffect(scene.ready, dark) {
        if (!scene.ready) return@LaunchedEffect
        scene.set("{theme:'${if (dark) "dark" else "light"}'}")
        if (focus != null) scene.set("{focus:'$focus'}") else scene.set("{explode:$explode}")
    }
    fun setFocus(hue: String?) {
        val h = hue?.takeIf { it in hues }
        focus = h
        if (h != null) explode = 1f
        scene.set(if (h != null) "{focus:'$h'}" else "{focus:null}")
    }
    fun animateTo(e: Float) {
        focus = null
        explode = e
        scene.set("{focus:null,explode:$e,animate:true}")
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        var lastY by remember { mutableFloatStateOf(Float.NaN) }
        Box(
            Modifier.fillMaxWidth().height(360.dp)
                // Redraw when the page scrolls the model into view: the WebView may have dropped its last frame.
                .onGloballyPositioned {
                    val y = it.positionInWindow().y
                    if (abs(y - lastY) > 24f || lastY.isNaN()) {
                        lastY = y
                        scene.set("{}")
                    }
                }
                .semantics { contentDescription = "Тривимірна модель: ${vehicle.name}. Системи підсвічено кольором групи; повзунок нижче розбирає модель на вузли." },
        ) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    WebView(ctx).apply {
                        // MATCH_PARENT, not the default WRAP_CONTENT: with wrap the page's viewport takes the
                        // content height, and this page's content is all absolutely placed, so it would be 0.
                        layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                        setBackgroundColor(android.graphics.Color.TRANSPARENT)
                        settings.javaScriptEnabled = true
                        webChromeClient = object : WebChromeClient() {
                            override fun onConsoleMessage(m: ConsoleMessage): Boolean {
                                Log.i(TAG, "${m.message()} (${m.sourceId().substringAfterLast('/')}:${m.lineNumber()})")
                                return true
                            }
                        }
                        isVerticalScrollBarEnabled = false
                        isHorizontalScrollBarEnabled = false
                        addJavascriptInterface(Bridge(ready = { scene.ready = true }, pick = { setFocus(it.ifEmpty { null }) }), "Android")
                        // A sideways drag turns the car; an upright one scrolls the page.
                        var x0 = 0f
                        var y0 = 0f
                        setOnTouchListener { v, e ->
                            when (e.actionMasked) {
                                MotionEvent.ACTION_DOWN -> { x0 = e.x; y0 = e.y }
                                MotionEvent.ACTION_MOVE -> if (abs(e.x - x0) > abs(e.y - y0)) v.parent?.requestDisallowInterceptTouchEvent(true)
                            }
                            false
                        }
                        scene.view = this
                        loadUrl("file:///android_asset/overview3d/index.html#${vehicle.id}")
                    }
                },
                onRelease = { it.destroy(); scene.view = null },
            )
            if (!scene.ready) {
                Text("Завантаження моделі…", style = ZnakyType.footnote, color = c.textTertiary, modifier = Modifier.align(Alignment.Center))
            }
            Box(
                Modifier.align(Alignment.TopEnd).padding(end = 16.dp, top = 4.dp).clip(CircleShape).background(c.surface)
                    .clickable(role = Role.Button, onClick = onOpen3D).padding(horizontal = 12.dp, vertical = 7.dp),
            ) { Text("Будова в 3D", style = ZnakyType.caption, color = c.textSecondary) }
        }

        // Slider: assembled ↔ apart. The middle label is also a button that does the whole move.
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp).clip(RoundedCornerShape(20.dp)).background(c.surface)
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 4.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Зібрано", style = ZnakyType.caption, color = c.textTertiary)
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Text(
                        if (explode > 0.5f) "Зібрати" else "Розібрати на вузли",
                        style = ZnakyType.footnote.copy(fontWeight = FontWeight.SemiBold),
                        color = c.textPrimary,
                        modifier = Modifier.clip(CircleShape).clickable(role = Role.Button) { animateTo(if (explode > 0.5f) 0f else 1f) }
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
                Text("Розібрано", style = ZnakyType.caption, color = c.textTertiary)
            }
            Slider(
                value = explode,
                onValueChange = {
                    explode = it
                    focus = null
                    scene.set("{focus:null,explode:$it}")
                },
                colors = SliderDefaults.colors(thumbColor = c.surface, activeTrackColor = c.primary, inactiveTrackColor = c.separator),
                modifier = Modifier.semantics { contentDescription = "Розібрати модель на вузли" },
            )
        }

        // Group chips: «Усе» and one per group, in the group's colour.
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Chip("Усе", null, focus == null) { setFocus(null) }
            groups.forEach { g -> Chip(g.name, groupPastel(g.hue, dark), focus == g.hue) { setFocus(if (focus == g.hue) null else g.hue) } }
        }

        val g = groups.firstOrNull { it.hue == focus }
        if (g != null) GroupCard(g, dark, onOpenSystem, onAll = { setFocus(null) }, onAssemble = { animateTo(0f) })
    }
}

@Composable
private fun Chip(label: String, dot: Color?, on: Boolean, onClick: () -> Unit) {
    val c = ZnakyTheme.colors
    Row(
        Modifier.heightIn(min = 36.dp).clip(CircleShape).background(if (on) c.textPrimary else c.surface)
            .clickable(role = Role.Tab, onClick = onClick).padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (dot != null) Box(Modifier.size(9.dp).clip(CircleShape).background(dot))
        Text(label, fontSize = 13.sp, fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal, color = if (on) c.surface else c.textSecondary, maxLines = 1)
    }
}

@Composable
private fun GroupCard(g: OverviewGroup, dark: Boolean, onOpenSystem: (String) -> Unit, onAll: () -> Unit, onAssemble: () -> Unit) {
    val c = ZnakyTheme.colors
    val (_, ink) = hueColors(g.hue, dark)
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp).clip(RoundedCornerShape(24.dp)).background(c.surface).padding(18.dp),
    ) {
        Text("${g.systems.size} ${systemsWord(g.systems.size)}".uppercase(), fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp, color = ink)
        Text(g.name, style = ZnakyType.title2, color = c.textPrimary, modifier = Modifier.padding(top = 2.dp, bottom = 6.dp))
        g.systems.forEachIndexed { i, s ->
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable(role = Role.Button) { onOpenSystem(s.id) }.padding(vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(22.dp).clip(CircleShape).background(groupPastel(g.hue, dark)), contentAlignment = Alignment.Center) {
                    Text("${i + 1}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
                Text(s.title, style = ZnakyType.bodyStrong, color = c.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(start = 10.dp))
                Text(if (s.lesson != null) "анімація" else "картка", style = ZnakyType.caption, color = c.textTertiary)
                Icon(painterResource(DsR.drawable.ph_caret_right), contentDescription = null, tint = c.textTertiary, modifier = Modifier.padding(start = 6.dp).size(16.dp))
            }
        }
        Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(
                Modifier.weight(1f).heightIn(min = 46.dp).clip(RoundedCornerShape(16.dp)).background(c.primaryTint).clickable(role = Role.Button, onClick = onAll),
                contentAlignment = Alignment.Center,
            ) { Text("Усі вузли", style = ZnakyType.bodyStrong, color = c.onPrimaryTint) }
            Box(
                Modifier.weight(1f).heightIn(min = 46.dp).clip(RoundedCornerShape(16.dp)).background(c.primary).clickable(role = Role.Button, onClick = onAssemble),
                contentAlignment = Alignment.Center,
            ) { Text("Зібрати", style = ZnakyType.bodyStrong, color = c.onPrimary) }
        }
    }
}

private fun systemsWord(n: Int) = when {
    n % 100 in 11..14 -> "систем"
    n % 10 == 1 -> "система"
    n % 10 in 2..4 -> "системи"
    else -> "систем"
}
