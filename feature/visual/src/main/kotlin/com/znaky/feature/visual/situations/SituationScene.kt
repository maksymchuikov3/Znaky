package com.znaky.feature.visual.situations

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.znaky.core.art.Situations3D
import com.znaky.core.art.Traffic3D
import com.znaky.core.designsystem.art.drawArt
import com.znaky.core.designsystem.art.rememberArtCanvas
import com.znaky.core.designsystem.theme.ZnakyTheme
import com.znaky.core.designsystem.theme.ZnakyType

// «Білет» first: index 0 is the default view every situation opens with.
internal val Views = listOf(Traffic3D.View.TICKET to "Білет", Traffic3D.View.CITY to "Місто", Traffic3D.View.SCHEME to "Схема")
internal fun isScheme(view: Int) = Views[view].first == Traffic3D.View.SCHEME

internal val Coral = Color(0xFFEE6B5B)

/**
 * The 3D scene card: the street from the chosen [view] with the cars of [version] at [time]
 * seconds. Swipe sideways to turn the camera; switching views flies the camera over.
 */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
internal fun SituationScene(
    situation: Situations3D.Situation,
    version: Situations3D.Version,
    time: State<Float>,
    view: Int,
    onView: (Int) -> Unit,
    badge: String,
    showPaths: Boolean,
    modifier: Modifier = Modifier,
    switchModifier: Modifier = Modifier,
) {
    val c = ZnakyTheme.colors
    val dark = c.isDark
    val art = rememberArtCanvas()
    val blink = rememberInfiniteTransition(label = "blink").animateFloat(
        0f, 1f, infiniteRepeatable(tween(1000, easing = LinearEasing), RepeatMode.Restart), label = "phase",
    )
    val stage = situation.stage
    // Cars that drive out of the picture would leave an empty street at the end: hold the last full frame.
    val hold = remember(situation.id, version) { Traffic3D.lastFullFrame(stage, version.play) }
    val target = Traffic3D.camera(stage, Views[view].first, version.play)
    var from by remember(situation.id) { mutableStateOf(target) }
    var to by remember(situation.id) { mutableStateOf(target) }
    val fly = remember(situation.id) { Animatable(1f) }
    var turn by remember(situation.id) { mutableFloatStateOf(0f) }
    LaunchedEffect(situation.id, view) {
        if (to !== target) {
            from = from.mix(to, fly.value)
            to = target
            turn = 0f
            fly.snapTo(0f)
            fly.animateTo(1f, tween(700))
        }
    }
    Box(
        modifier
            .fillMaxWidth()
            .height(250.dp)
            .clip(RoundedCornerShape(26.dp))
            .semantics { contentDescription = "3D-сцена: ${situation.title}. ${situation.question}" },
    ) {
        Canvas(
            Modifier
                .fillMaxSize()
                .pointerInput(situation.id) {
                    detectHorizontalDragGestures { change, dx ->
                        change.consume()
                        turn = (turn + dx * 0.25f).coerceIn(-70f, 70f)
                    }
                },
        ) {
            val cam0 = from.mix(to, fly.value)
            val cam = Traffic3D.Camera(cam0.tx, cam0.ty, cam0.tz, cam0.yaw + turn, cam0.pitch, cam0.dist)
            drawArt(art) {
                Traffic3D.draw(
                    this, stage, version.play, minOf(time.value, hold), cam, dark,
                    paths = showPaths || isScheme(view),
                    blinkPhase = blink.value,
                )
            }
        }
        // Badge and the view switch on top.
        Row(Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.Top) {
            Chip(badge, Coral, Modifier.padding(top = 4.dp))
            Box(Modifier.weight(1f))
            ViewSwitch(view, onView, switchModifier)
        }
        FlowRow(
            Modifier.align(Alignment.BottomStart).padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            situation.legend.forEach { (label, color) -> Chip(label, Color(if (color == Traffic3D.Colors.AMBULANCE) 0xFFE15B5B else color)) }
        }
    }
}

@Composable
internal fun Chip(text: String, dot: Color, modifier: Modifier = Modifier) {
    val c = ZnakyTheme.colors
    Row(
        modifier
            .shadow(2.dp, CircleShape)
            .clip(CircleShape)
            .background(c.surface)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(Modifier.size(7.dp).clip(CircleShape).background(dot))
        Text(text, style = ZnakyType.caption, color = c.textPrimary, maxLines = 1)
    }
}

@Composable
private fun ViewSwitch(selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val c = ZnakyTheme.colors
    Row(
        modifier
            .shadow(3.dp, CircleShape)
            .clip(CircleShape)
            .background(c.surface)
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Views.forEachIndexed { i, (_, label) ->
            val on = i == selected
            Box(
                Modifier
                    .heightIn(min = 32.dp)
                    .clip(CircleShape)
                    .background(if (on) c.textPrimary else Color.Transparent)
                    .selectable(selected = on, role = Role.Tab, onClick = { onSelect(i) })
                    .padding(horizontal = 11.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(label, style = ZnakyType.footnote, color = if (on) c.background else c.textSecondary, maxLines = 1)
            }
        }
    }
}
