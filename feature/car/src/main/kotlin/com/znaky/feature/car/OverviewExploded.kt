package com.znaky.feature.car

import android.annotation.SuppressLint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.graphics.FilterQuality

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.znaky.core.designsystem.R as DsR
import com.znaky.core.designsystem.component.SegmentedControl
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
internal class Bridge(
    private val ready: () -> Unit,
    private val pick: (String) -> Unit,
    private val firstFrame: (() -> Unit)? = null,
    private val part: (String) -> Unit = {},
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
}

/** Holds the scene's WebView and forwards state to it once the page is ready. */
internal class Scene {
    var view: WebView? = null
    var ready by mutableStateOf(false)
    fun firstFrame() {
        val current = view ?: return
        current.postVisualStateCallback(1L, object : WebView.VisualStateCallback() {
            override fun onComplete(requestId: Long) {
                if (view === current) ready = true
            }
        })
    }

    fun set(js: String) {
        if (ready) view?.evaluateJavascript("window.rz&&rz.set($js)", null)
    }
}

/**
 * The top of «Огляд ТЗ» is one of two views, picked by the switch «Каталог | Схема».
 * «Каталог»: the 3D model of the car, EV, motorcycle or boat in x-ray with every system in its group colour,
 * a slider that takes the car apart into numbered nodes, group chips that bring one group forward,
 * a card with that group's systems, and a search over all of them. «Схема»: the flat picture with a dot on every part.
 */
internal fun androidx.compose.foundation.lazy.LazyListScope.explodedStage(
    vehicle: OverviewVehicle,
    schema: Boolean,
    onSchema: (Boolean) -> Unit,
    onOpenSystem: (String) -> Unit,
    onFullscreen: () -> Unit,
    onAnatomy: () -> Unit,
) {
    item(key = "exploded:${vehicle.id}") {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SegmentedControl(
                listOf("Каталог", "Схема"),
                selectedIndex = if (schema) 1 else 0,
                onSelect = { onSchema(it == 1) },
                modifier = Modifier.padding(horizontal = 16.dp),
            )
            if (schema) SchemaPane(anatomyKind(vehicle.id), onAnatomy) else ExplodedStage(vehicle, onOpenSystem, onFullscreen)
        }
    }
}

@SuppressLint("SetJavaScriptEnabled", "ClickableViewAccessibility")
@Composable
private fun ExplodedStage(vehicle: OverviewVehicle, onOpenSystem: (String) -> Unit, onFullscreen: () -> Unit) {
    val c = ZnakyTheme.colors
    val dark = c.isDark
    val scene = remember(vehicle.id) { Scene() }
    var explode by rememberSaveable(vehicle.id) { mutableFloatStateOf(0f) }
    var focus by rememberSaveable(vehicle.id) { mutableStateOf<String?>(null) }
    var live by rememberSaveable(vehicle.id) { mutableStateOf(false) }
    var query by rememberSaveable(vehicle.id) { mutableStateOf("") }
    val groups = vehicle.groups
    val hues = remember(groups) { groups.map { it.hue }.toSet() }

    // Bring a newly loaded (or re-themed) page to the current state.
    LaunchedEffect(scene.ready, dark) {
        if (!scene.ready) return@LaunchedEffect
        scene.set("{theme:'dark'}")
        if (focus != null) scene.set("{focus:'$focus'}") else scene.set("{explode:$explode}")
    }
    fun setFocus(hue: String?) {
        val h = hue?.takeIf { it in hues }
        live = true
        focus = h
        if (h != null) explode = 1f
        scene.set(if (h != null) "{focus:'$h'}" else "{focus:null}")
    }
    fun animateTo(e: Float) {
        focus = null
        live = e > 0f
        explode = e
        scene.set("{focus:null,explode:$e,animate:true}")
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        var lastY by remember { mutableFloatStateOf(Float.NaN) }
        Box(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp).clip(RoundedCornerShape(22.dp))
                .background(Color(0xFF10141E)).heightIn(max = 440.dp).aspectRatio(1.19f)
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
                        addJavascriptInterface(Bridge(ready = scene::firstFrame, pick = { if (live) setFocus(it.ifEmpty { null }) else live = true }), "Android")
                        // A sideways drag turns the car; an upright one scrolls the page.
                        var x0 = 0f
                        var y0 = 0f
                        setOnTouchListener { v, e ->
                            when (e.actionMasked) {
                                MotionEvent.ACTION_DOWN -> { x0 = e.x; y0 = e.y }
                                MotionEvent.ACTION_MOVE -> if (abs(e.x - x0) > abs(e.y - y0)) { live = true; v.parent?.requestDisallowInterceptTouchEvent(true) }
                            }
                            false
                        }
                        scene.view = this
                        loadUrl("file:///android_asset/overview3d/index.html?dark#${vehicle.id}")
                    }
                },
                onRelease = { scene.view = null; it.removeJavascriptInterface("Android"); it.destroy() },
            )
            if (!scene.ready || !live) Box(Modifier.fillMaxSize().background(Color(0xFF10141E)).padding(bottom = 42.dp)) {
                VehiclePreview(vehicle.id)
            }
            val glass = Color(0xE6212531)
            Box(Modifier.align(Alignment.BottomStart).padding(8.dp).clip(CircleShape).background(glass)
                .clickable(role = Role.Button) { live = !live; if (!live) { focus = null; explode = 0f; scene.set("{focus:null,explode:0}") } }
                .heightIn(min = 48.dp).padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
                Text(if (!live) "3D · 360°" else if (scene.ready) "Студія" else "Запуск 3D…", color = Color.White, style = ZnakyType.footnote)
            }
            Box(Modifier.align(Alignment.BottomEnd).padding(8.dp).size(48.dp).clip(CircleShape)
                .background(glass).clickable(role = Role.Button, onClick = onFullscreen), contentAlignment = Alignment.Center) {
                Icon(painterResource(DsR.drawable.ph_arrows_out_simple), "На весь екран · 3D", tint = Color.White, modifier = Modifier.size(22.dp))
            }
        }

        // Slider: assembled ↔ apart. The middle label is also a button that does the whole move.
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp).clip(RoundedCornerShape(20.dp)).background(c.surface)
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 4.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("0%", style = ZnakyType.caption, color = c.textTertiary)
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Text(
                        if (explode > 0.5f) "Зібрати" else "Розібрати на вузли",
                        style = ZnakyType.footnote.copy(fontWeight = FontWeight.SemiBold),
                        color = c.textPrimary,
                        modifier = Modifier.clip(CircleShape).clickable(role = Role.Button) { animateTo(if (explode > 0.5f) 0f else 1f) }
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
                Text("100%", style = ZnakyType.caption, color = c.textTertiary)
            }
            Slider(
                value = explode,
                onValueChange = {
                    live = it > 0f
                    explode = it
                    focus = null
                    scene.set("{focus:null,explode:$it}")
                },
                colors = SliderDefaults.colors(thumbColor = c.primary, activeTrackColor = c.primary, inactiveTrackColor = c.separator),
                modifier = Modifier.semantics { contentDescription = "Розібрати модель на вузли" },
            )
        }

        SystemSearch(query) { query = it }
        if (query.isNotBlank()) {
            SearchResults(vehicle, query.trim(), onOpenSystem)
        } else {
            for (g in groups) {
                val active = focus == g.hue
                val (tint, _) = hueColors(g.hue, dark)
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp).clip(RoundedCornerShape(16.dp))
                    .background(if (active) tint else c.surface).clickable(role = Role.Button) {
                        if (active) animateTo(0f) else setFocus(g.hue)
                    }.heightIn(min = 52.dp).padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    GroupDot(g.hue)
                    Text(g.name, style = ZnakyType.bodyStrong, color = c.textPrimary, modifier = Modifier.weight(1f))
                    Text(g.systems.size.toString(), style = ZnakyType.footnote, color = c.textSecondary)
                    Icon(painterResource(if (active) DsR.drawable.ph_caret_down else DsR.drawable.ph_caret_right), null, tint = c.textSecondary, modifier = Modifier.size(16.dp))
                }
                if (active) GroupCard(g, dark, onOpenSystem, onAll = { setFocus(null) }, onAssemble = { animateTo(0f) })
            }
        }
    }
}

/** The colour a group has on the 3D model; the only mark of a group in the lists. */
@Composable
internal fun GroupDot(hue: String) {
    Box(Modifier.size(12.dp).clip(CircleShape).background(groupPastel(hue, ZnakyTheme.colors.isDark)))
}

@Composable
private fun SystemSearch(query: String, onChange: (String) -> Unit) {
    val c = ZnakyTheme.colors
    OutlinedTextField(
        value = query, onValueChange = onChange, singleLine = true,
        placeholder = { Text("Знайти деталь", color = c.textSecondary) },
        textStyle = ZnakyType.bodyStrong.copy(color = c.textPrimary),
        leadingIcon = { Icon(painterResource(DsR.drawable.ph_magnifying_glass), null, tint = c.textSecondary) },
        trailingIcon = if (query.isEmpty()) null else { { TextButton(onClick = { onChange("") }) { Text("Стерти") } } },
        shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
    )
}

/** Systems whose own or group name contains [query]: plain text rows, the group's name under the title. */
@Composable
private fun SearchResults(vehicle: OverviewVehicle, query: String, open: (String) -> Unit) {
    val c = ZnakyTheme.colors
    val results = vehicle.groups.flatMap { group ->
        group.systems.filter { it.title.contains(query, true) || group.name.contains(query, true) }.map { group to it }
    }
    if (results.isEmpty()) {
        Text("Нічого не знайдено", color = c.textSecondary, modifier = Modifier.padding(horizontal = 20.dp))
        return
    }
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp).clip(RoundedCornerShape(20.dp)).background(c.surface)) {
        results.forEach { (group, system) ->
            Row(
                Modifier.fillMaxWidth().clickable(role = Role.Button) { open(system.id) }.padding(horizontal = 16.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                GroupDot(group.hue)
                Column(Modifier.weight(1f)) {
                    Text(system.title, style = ZnakyType.bodyStrong, color = c.textPrimary)
                    Text(group.name, style = ZnakyType.caption, color = c.textSecondary)
                }
                Icon(painterResource(DsR.drawable.ph_caret_right), null, tint = c.textTertiary, modifier = Modifier.size(16.dp))
            }
        }
    }
}

/** «Схема»: the cut-away picture; a tap on a dot names the part. The full list of parts opens on its own screen. */
@Composable
private fun SchemaPane(kind: String, onAllParts: () -> Unit) {
    val c = ZnakyTheme.colors
    val data = rememberAnatomyData()
    var selected by rememberSaveable(kind) { mutableStateOf<String?>(null) }
    val ids = data?.kinds?.get(kind)?.parts.orEmpty().filter { it in data?.parts.orEmpty() }
    val part = selected?.let { data?.parts?.get(it) }
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            ModelView(kind, selected, viewIndex = 1, name = part?.name, onSelect = { selected = if (selected == it) null else it })
        }
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(c.surface).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (part == null) {
                Text("Дотик до точки на схемі показує назву деталі", style = ZnakyType.subhead, color = c.textSecondary)
            } else {
                Text("${ids.indexOf(selected) + 1}. ${part.name}", style = ZnakyType.bodyStrong, color = c.textPrimary)
                if (part.kid.isNotEmpty()) Text(part.kid, style = ZnakyType.subhead, color = c.textSecondary)
            }
        }
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(c.primaryTint)
                .clickable(role = Role.Button, onClick = onAllParts).heightIn(min = 52.dp).padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Список усіх деталей", style = ZnakyType.bodyStrong, color = c.onPrimaryTint, modifier = Modifier.weight(1f))
            Icon(painterResource(DsR.drawable.ph_caret_right), null, tint = c.onPrimaryTint, modifier = Modifier.size(16.dp))
        }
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
                    Text("${i + 1}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF172139))
                }
                Text(s.title, style = ZnakyType.bodyStrong, color = c.textPrimary, modifier = Modifier.weight(1f).padding(start = 10.dp))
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

@Composable
internal fun VehiclePreview(vehicle: String) {
    val cell = when (vehicle) { "ev" -> 1; "moto" -> 2; "boat" -> 3; else -> 0 }
    StudioImage(rememberAssetImage("overview3d/vehicles.webp"), cell, 2, Modifier.fillMaxSize())
}

private val portraits = listOf("ice", "oil", "cool", "clutch", "gearbox", "diff", "steer", "susp",
    "brake", "charge", "ev", "moto", "chain", "boat", "nav", "i4")

@Composable
internal fun PartPortrait(key: String, modifier: Modifier) {
    val cell = portraits.indexOf(key)
    if (cell >= 0) StudioImage(rememberAssetImage("overview3d/parts.webp"), cell, 4, modifier.clip(RoundedCornerShape(12.dp)))
}

@Composable
private fun StudioImage(art: androidx.compose.ui.graphics.ImageBitmap?, cell: Int, grid: Int, modifier: Modifier) {
    Canvas(modifier.background(Color(0xFF10141E))) {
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
