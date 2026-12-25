package com.znaky.feature.car

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import com.znaky.core.designsystem.R as DsR
import com.znaky.core.designsystem.component.RuleQuote
import com.znaky.core.designsystem.component.RuleQuoteBlock
import com.znaky.core.designsystem.component.RuleTarget
import com.znaky.core.designsystem.theme.ZnakyType
import kotlin.math.abs
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** Colours of the full-screen 3D viewer; [stage] matches the edge of the page's background gradient. */
@Immutable
internal data class ExplorerLook(
    val stage: Color,
    val panel: Color,
    val ink: Color,
    val muted: Color,
    val accent: Color,
    val onAccent: Color,
    val tint: Color,
    val onTint: Color,
    val line: Color,
) {
    /** The 3D stage as a card on the page: the page of the model fades to its own edge colour, so the card is one step off [stage]. */
    val stageCard: Color get() = if (stage.luminance() < 0.5f) Color(0xFF1B2130) else Color(0xFFEFF2F8)
}

internal val LightLook = ExplorerLook(
    stage = Color(0xFFE3E8F1), panel = Color.White, ink = Color(0xFF2B2F38), muted = Color(0xFF5C6373),
    accent = Color(0xFF5966BD), onAccent = Color.White, tint = Color(0xFFE9ECFA), onTint = Color(0xFF434F9F), line = Color(0xFFE3E6EE),
)
internal val DarkLook = ExplorerLook(
    stage = Color(0xFF10141E), panel = Color(0xFF25282F), ink = Color(0xFFF0F1F4), muted = Color(0xFFB6BAC6),
    accent = Color(0xFFB3BFF5), onAccent = Color(0xFF1E2440), tint = Color(0xFF343A54), onTint = Color(0xFFD3DAFB), line = Color(0xFF3A3E48),
)

/** Resting positions of the sheet over the 3D model. */
internal enum class SheetStop { Peek, Half, Full }

/**
 * Sheet over the 3D model with three stops: [SheetStop.Peek] — the name and the arrows, [SheetStop.Half] — the whole short
 * description with the key figures, [SheetStop.Full] — everything about the part, scrollable. It is dragged by any point;
 * every stop is also reachable with a tap. [quotes] are the official clauses about the part, shown in the full description;
 * [lessonFirst] puts the lesson button above the others in the half-open sheet. [onRest] reports how much of the stage the sheet covers while the model is in view.
 */
@Composable
internal fun BoxWithConstraintsScope.PartSheet(
    part: AnatomyPart, index: Int, count: Int, look: ExplorerLook, stop: SheetStop, onStop: (SheetStop) -> Unit,
    onStep: (Int) -> Unit, onList: () -> Unit, onLesson: () -> Unit, onRest: (Dp) -> Unit,
    quotes: List<RuleQuote> = emptyList(), onOpenTheory: (RuleTarget) -> Unit = {}, lessonFirst: Boolean = false,
) {
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val scroll = rememberScrollState()
    val full = with(density) { (maxHeight - 8.dp).toPx() }
    var header by remember { mutableIntStateOf(0) }
    var hint by remember { mutableIntStateOf(with(density) { 44.dp.roundToPx() }) }
    var summary by remember { mutableIntStateOf(0) }
    var bar by remember { mutableIntStateOf(with(density) { 76.dp.roundToPx() }) }
    val peek = (header + hint).toFloat().coerceAtMost(full)
    val half = (header + summary + bar).toFloat().coerceAtMost(maxOf(full * 0.68f, peek))
    fun heightOf(s: SheetStop) = when (s) { SheetStop.Peek -> peek; SheetStop.Half -> half; SheetStop.Full -> full }

    // Laid out at full height until the pieces are measured, then placed without animation.
    val measured = header > 0 && summary > 0
    var height by remember { mutableFloatStateOf(-1f) }
    var motion by remember { mutableStateOf<Job?>(null) }
    // Set while a finger moves the sheet: the release must pick a stop even when the drag ended exactly at one.
    var dragged by remember { mutableStateOf(false) }
    fun glide(to: Float) {
        motion?.cancel()
        if (height < 0f) height = to
        else motion = scope.launch { animate(height, to, animationSpec = tween(320, easing = FastOutSlowInEasing)) { v, _ -> height = v } }
    }
    val current by rememberUpdatedState(Triple(peek, half, full))
    val report by rememberUpdatedState(onStop)
    fun move(dy: Float): Float {
        motion?.cancel()
        dragged = true
        val old = height
        height = (height - dy).coerceIn(current.first, current.third)
        return old - height
    }
    fun settle(velocity: Float) {
        dragged = false
        val (p, h, f) = current
        val next = when {
            velocity < -FLING -> if (height < h) SheetStop.Half else SheetStop.Full
            velocity > FLING -> if (height > h) SheetStop.Half else SheetStop.Peek
            else -> listOf(SheetStop.Peek to p, SheetStop.Half to h, SheetStop.Full to f).minBy { abs(it.second - height) }.first
        }
        report(next)
        glide(when (next) { SheetStop.Peek -> p; SheetStop.Half -> h; SheetStop.Full -> f })
    }
    val nested = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset =
                if (source == NestedScrollSource.UserInput && available.y < 0f && height < current.third) Offset(0f, move(available.y)) else Offset.Zero

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset =
                if (source == NestedScrollSource.UserInput && available.y > 0f && height > current.first) Offset(0f, move(available.y)) else Offset.Zero

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (!dragged) return Velocity.Zero
                settle(available.y)
                return available
            }
        }
    }
    LaunchedEffect(measured, stop, peek, half, full) {
        if (measured) {
            glide(heightOf(stop))
            onRest(with(density) { minOf(heightOf(stop), half).toDp() })
        }
    }
    LaunchedEffect(part, stop) { if (stop != SheetStop.Full) scroll.animateScrollTo(0) }
    LaunchedEffect(part) { scroll.scrollTo(0) }

    val shown = if (height < 0f) full else height
    val open = shown >= header + bar
    val wide = shown > (half + full) / 2
    Column(
        Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(with(density) { shown.toDp() }).alpha(if (height < 0f) 0f else 1f)
            .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)).background(look.panel)
            .pointerInput(Unit) {} // Taps between the buttons must not reach the model underneath.
            .draggable(rememberDraggableState { move(it) }, Orientation.Vertical, onDragStopped = { settle(it) })
            .nestedScroll(nested),
    ) {
        Column(Modifier.fillMaxWidth().onSizeChanged { header = it.height }.padding(horizontal = 18.dp)) {
            Box(Modifier.padding(top = 8.dp, bottom = 8.dp).align(Alignment.CenterHorizontally).size(36.dp, 4.dp).background(look.line, CircleShape))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(
                    Modifier.weight(1f).clickable(
                        remember { MutableInteractionSource() }, indication = null,
                        onClickLabel = if (stop == SheetStop.Half) "Згорнути опис" else "Відкрити короткий опис",
                    ) { onStop(if (stop == SheetStop.Half) SheetStop.Peek else SheetStop.Half) },
                ) {
                    Text("Деталь ${index + 1} із $count", style = ZnakyType.footnote, color = look.muted)
                    Text(part.name, style = ZnakyType.title2, color = look.ink, modifier = Modifier.semantics { heading() })
                }
                if (wide) {
                    RoundButton(DsR.drawable.ph_caret_down, "Згорнути опис", true, look) { onStop(SheetStop.Half) }
                } else {
                    RoundButton(DsR.drawable.ph_caret_left, "Попередня деталь", index > 0, look) { onStep(-1) }
                    RoundButton(DsR.drawable.ph_caret_right, "Наступна деталь", index < count - 1, look) { onStep(1) }
                }
            }
        }
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(scroll).padding(horizontal = 18.dp)) {
            Column(Modifier.onSizeChanged { summary = it.height }.padding(top = 8.dp, bottom = 12.dp)) {
                // Three lines are reserved so that the model does not jump between short and long descriptions.
                Text(part.kid.ifBlank { part.tag }, style = ZnakyType.callout, color = look.ink, minLines = 3)
                Facts(part.facts, look)
            }
            Details(part, look, quotes, onOpenTheory, onLesson)
        }
        if (open) {
            // The half-open height depends on its own buttons only.
            Column(
                Modifier.fillMaxWidth().onSizeChanged { if (!wide) bar = it.height }.padding(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val lessonOnTop = lessonFirst && !wide
                if (lessonOnTop) BarButton("Мініурок «Як це працює»", look, Modifier.fillMaxWidth(), primary = true, before = DsR.drawable.ph_play, onClick = onLesson)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (wide) {
                        BarButton("Попередня", look, Modifier.weight(1f), enabled = index > 0, before = DsR.drawable.ph_caret_left) { onStep(-1) }
                        BarButton("Наступна", look, Modifier.weight(1f), primary = true, enabled = index < count - 1, after = DsR.drawable.ph_caret_right) { onStep(1) }
                    } else {
                        BarButton("Повний опис", look, Modifier.weight(1f), primary = !lessonOnTop) { onStop(SheetStop.Full) }
                        BarButton("Усі деталі", look, Modifier.weight(1f), before = DsR.drawable.ph_list, onClick = onList)
                    }
                }
            }
        } else {
            Text(
                "Опис деталі", style = ZnakyType.footnote, color = look.onTint, textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().onSizeChanged { hint = it.height }.clickable { onStop(SheetStop.Half) }.padding(top = 10.dp, bottom = 16.dp),
            )
        }
    }
}

/** A drag faster than this (px/s) goes to the next stop in its direction. */
private const val FLING = 900f

@Composable
private fun Facts(facts: List<List<String>>, look: ExplorerLook) {
    facts.chunked(2).forEach { row ->
        Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            row.forEach { fact ->
                Column(Modifier.weight(1f)) {
                    Box(Modifier.fillMaxWidth().height(1.dp).background(look.line))
                    Text(fact.getOrElse(0) { "" }, style = ZnakyType.bodyStrong, color = look.ink, modifier = Modifier.padding(top = 6.dp))
                    Text(fact.getOrElse(1) { "" }, style = ZnakyType.footnote, fontWeight = FontWeight.Normal, color = look.muted)
                }
            }
            if (row.size == 1) Spacer(Modifier.weight(1f))
        }
    }
}

@Composable
private fun Details(part: AnatomyPart, look: ExplorerLook, quotes: List<RuleQuote>, onOpenTheory: (RuleTarget) -> Unit, onLesson: () -> Unit) {
    if (part.how.isNotEmpty()) {
        SectionTitle("Як працює", look)
        part.how.forEachIndexed { i, step -> ListLine("${i + 1}.", step, look) }
    }
    if (part.check.isNotEmpty()) {
        SectionTitle("Що перевірити", look)
        part.check.forEach { ListLine("•", it, look) }
    }
    if (part.exam.isNotBlank()) {
        SectionTitle("На іспиті", look)
        Text(part.exam, style = ZnakyType.callout, color = look.ink)
    }
    quotes.forEach { RuleQuoteBlock(it, Modifier.padding(top = 10.dp), onOpen = onOpenTheory) }
    BarButton("Мініурок", look, Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 12.dp), before = DsR.drawable.ph_play, onClick = onLesson)
}

@Composable
private fun SectionTitle(text: String, look: ExplorerLook) {
    Text(text, style = ZnakyType.headline, color = look.ink, modifier = Modifier.padding(top = 10.dp, bottom = 4.dp).semantics { heading() })
}

@Composable
private fun ListLine(mark: String, text: String, look: ExplorerLook) {
    Row(Modifier.padding(bottom = 4.dp)) {
        Text(mark, style = ZnakyType.callout, fontWeight = FontWeight.Bold, color = look.onTint, modifier = Modifier.width(22.dp))
        Text(text, style = ZnakyType.callout, color = look.ink)
    }
}

@Composable
private fun RoundButton(icon: Int, label: String, enabled: Boolean, look: ExplorerLook, onClick: () -> Unit) {
    Surface(onClick = onClick, enabled = enabled, shape = CircleShape, color = look.tint, contentColor = look.onTint, modifier = Modifier.size(48.dp).alpha(if (enabled) 1f else 0.45f)) {
        Box(contentAlignment = Alignment.Center) { Icon(painterResource(icon), label, Modifier.size(20.dp)) }
    }
}

@Composable
private fun BarButton(
    text: String, look: ExplorerLook, modifier: Modifier, primary: Boolean = false, enabled: Boolean = true,
    before: Int? = null, after: Int? = null, onClick: () -> Unit,
) {
    Surface(
        onClick = onClick, enabled = enabled, shape = CircleShape, modifier = modifier.alpha(if (enabled) 1f else 0.45f),
        color = if (primary) look.accent else look.tint, contentColor = if (primary) look.onAccent else look.onTint,
    ) {
        Row(
            Modifier.heightIn(min = 48.dp).padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(7.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically,
        ) {
            before?.let { Icon(painterResource(it), null, Modifier.size(18.dp)) }
            Text(text, style = ZnakyType.callout, fontWeight = FontWeight.SemiBold)
            after?.let { Icon(painterResource(it), null, Modifier.size(18.dp)) }
        }
    }
}

/** All parts by name in two columns, numbered top to bottom. */
@Composable
internal fun PartList(names: List<String>, current: Int, look: ExplorerLook, onClose: () -> Unit, onSelect: (Int) -> Unit) {
    Box(
        Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.32f))
            .clickable(remember { MutableInteractionSource() }, indication = null, onClickLabel = "Закрити список", onClick = onClose),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Column(
            Modifier.fillMaxWidth().fillMaxHeight(0.82f).background(look.panel, RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                .clickable(remember { MutableInteractionSource() }, indication = null) {}
                .navigationBarsPadding().padding(start = 18.dp, end = 18.dp, top = 12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Усі деталі", style = ZnakyType.title2, color = look.ink, modifier = Modifier.weight(1f).semantics { heading() })
                IconButton(onClick = onClose) {
                    Box(Modifier.size(40.dp).background(look.tint, CircleShape), contentAlignment = Alignment.Center) {
                        Icon(painterResource(DsR.drawable.ph_x), "Закрити список", tint = look.onTint, modifier = Modifier.size(18.dp))
                    }
                }
            }
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(top = 8.dp, bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                val half = (names.size + 1) / 2
                repeat(half) { row ->
                    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (i in listOf(row, row + half)) {
                            if (i < names.size) PartCell(i + 1, names[i], i == current, look) { onSelect(i) } else Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RowScope.PartCell(number: Int, name: String, active: Boolean, look: ExplorerLook, onClick: () -> Unit) {
    Row(
        Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(14.dp))
            .background(if (active) look.accent else look.tint.copy(alpha = 0.45f))
            .clickable(onClick = onClick).semantics { selected = active }
            .heightIn(min = 50.dp).padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("$number", style = ZnakyType.caption, color = if (active) look.onAccent else look.onTint, modifier = Modifier.width(26.dp))
        Text(name, style = ZnakyType.footnote, fontWeight = FontWeight.Medium, color = if (active) look.onAccent else look.ink)
    }
}
