package com.znaky.feature.car

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.znaky.core.designsystem.theme.ZnakyTheme
import com.znaky.core.designsystem.theme.ZnakyType
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val Looks = listOf("out", "xr", "sch")

/** Width to height of every schematic. */
private const val RATIO = 1.2f

/** The pictures have empty margins above and below, so [SchemaStage] may let them run a little past its edges. */
private const val OVERSIZE = 1.15f

/**
 * A flat schematic of the vehicle for the chosen view (Зовні: side, Розріз: side see-through, Схема: from above) on a soft card.
 * The chosen part turns blue and carries its [name]; without a choice every part has a dot to tap.
 */
@Composable
internal fun ModelView(kindKey: String, selected: String?, viewIndex: Int, name: String? = null, onSelect: ((String) -> Unit)?) {
    val screen = LocalConfiguration.current.screenHeightDp
    Box(
        Modifier
            .heightIn(max = (screen * (if (screen < 500) 0.22f else 0.35f)).dp)
            .aspectRatio(RATIO)
            .clip(RoundedCornerShape(26.dp))
            .background(SchemaArt.card(ZnakyTheme.colors.isDark)),
    ) { Schema(kindKey, selected, viewIndex, name, 0.dp, onSelect) }
}

/** The same schematic without a card, as large as the given space allows. */
@Composable
internal fun SchemaStage(kindKey: String, selected: String?, viewIndex: Int, name: String?, modifier: Modifier = Modifier, onSelect: (String) -> Unit) {
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val width = minOf(maxWidth, maxHeight * RATIO * OVERSIZE)
        val height = width / RATIO
        val hidden = ((height - maxHeight) / 2).coerceAtLeast(0.dp)
        Box(Modifier.requiredSize(width, height)) { Schema(kindKey, selected, viewIndex, name, hidden, onSelect) }
    }
}

/** [hidden] is how much of the top edge is out of sight: the name is drawn below it. */
@Composable
private fun Schema(kindKey: String, selected: String?, viewIndex: Int, name: String?, hidden: Dp, onSelect: ((String) -> Unit)?) {
    val c = ZnakyTheme.colors
    val look = if (c.isDark) DarkLook else LightLook
    val context = LocalContext.current
    val handleTap by rememberUpdatedState(onSelect)
    val view = "${kindKey}_${Looks[viewIndex.coerceIn(0, 2)]}"
    val measurer = rememberTextMeasurer()
    // Keyed so that a picture is never shown with the points of another view.
    key(view) {
        val image = rememberAssetImage("anatomy/schema/${view}_${if (c.isDark) "dark" else "light"}.webp")
        val badges by produceState<List<SchemaBadge>?>(null) {
            value = withContext(Dispatchers.IO) {
                runCatching { context.assets.open("anatomy/schema/$view.json").bufferedReader().use { parseBadges(it.readText()) } }.getOrDefault(emptyList())
            }
        }
        val badge = badges?.find { it.id == selected }
        val part = key(badge?.id) { if (badge?.box?.size == 4) rememberAssetImage("anatomy/schema/parts/${view}_${badge.id}.webp") else null }
        val missing = selected != null && badges != null && badge == null
        val description = when {
            missing -> "Схема. У цьому вигляді деталі не видно"
            selected != null -> "Схема з виділеною деталлю" + (name?.let { ": $it" } ?: "")
            onSelect == null -> "Схема"
            else -> "Схема. Дотик до точки або назва зі списку відкриває опис деталі"
        }
        Box(
            Modifier.fillMaxSize().semantics { contentDescription = description }.pointerInput(badges) {
                detectTapGestures { pos ->
                    fun far(b: SchemaBadge) = hypot(b.ax * size.width - pos.x, b.ay * size.height - pos.y)
                    badges?.minByOrNull(::far)?.takeIf { far(it) < 24.dp.toPx() }?.let { handleTap?.invoke(it.id) }
                }
            },
        ) {
            image?.let { Image(it, contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Fit) }
            Canvas(Modifier.fillMaxSize()) {
                if (selected == null) {
                    badges?.forEach { b ->
                        val at = Offset(b.ax * size.width, b.ay * size.height)
                        drawCircle(look.accent, 5.dp.toPx(), at)
                        drawCircle(look.panel, 2.5.dp.toPx(), at)
                    }
                    return@Canvas
                }
                val top = hidden.toPx() + 6.dp.toPx()
                if (badge == null) {
                    if (missing) label(measurer, "У цьому вигляді деталі не видно", size.width / 2, top, look.panel, look.muted)
                    return@Canvas
                }
                part?.let {
                    val (l, t, r, b) = badge.box
                    drawImage(
                        it,
                        dstOffset = IntOffset((l * size.width).roundToInt(), (t * size.height).roundToInt()),
                        dstSize = IntSize(((r - l) * size.width).roundToInt().coerceAtLeast(1), ((b - t) * size.height).roundToInt().coerceAtLeast(1)),
                    )
                }
                val at = Offset(badge.ax * size.width, badge.ay * size.height)
                if (name != null) drawLine(look.accent, Offset(at.x, top + 14.dp.toPx()), at, 2.dp.toPx())
                drawCircle(look.accent, 8.dp.toPx(), at)
                drawCircle(look.panel, 4.dp.toPx(), at)
                if (name != null) label(measurer, name, at.x, top, look.accent, look.onAccent)
            }
        }
    }
}

/** A pill with [text] centred on [x] but kept inside the picture. */
private fun DrawScope.label(measurer: TextMeasurer, text: String, x: Float, top: Float, back: Color, ink: Color) {
    val side = 13.dp.toPx()
    val edge = 8.dp.toPx()
    val t: TextLayoutResult = measurer.measure(
        text, ZnakyType.footnote.copy(fontWeight = FontWeight.SemiBold), overflow = TextOverflow.Ellipsis, maxLines = 1,
        constraints = Constraints(maxWidth = (size.width - 2 * (side + edge)).roundToInt().coerceAtLeast(1)),
    )
    val box = Size(t.size.width + 2 * side, t.size.height + 10.dp.toPx())
    val left = (x - box.width / 2).coerceIn(edge, (size.width - edge - box.width).coerceAtLeast(edge))
    drawRoundRect(back, Offset(left, top), box, CornerRadius(box.height / 2))
    drawText(t, color = ink, topLeft = Offset(left + side, top + 5.dp.toPx()))
}
