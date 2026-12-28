package com.znaky.core.designsystem.hero

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

/*
 * Holding the picture for five seconds lets the vehicle out of it (Maks, 2026-12-28): it turns to face
 * the person, drives over the whole screen to the bottom, then comes back into the picture from the
 * left and rides on. The screen under it stays as it is and can be used.
 */

/** Seconds of holding after which the vehicle leaves the picture. */
internal const val TRIP_AFTER = 5f

/** Seconds from the start of the trip: it faces the person, it is below the screen, it is in its place again. */
private const val TURNED = 1.1f
private const val GONE = 4.6f
private const val COMES_BACK = 4.75f
internal const val TRIP_SECONDS = 6.9f

/** Seconds in which the trail on the screen disappears, from a bit before the vehicle is gone. */
private const val TRAIL_FADE = 0.9f

/** The side view in the picture [d] seconds into the trip: its width from 0 to 1, or null when it is not there. */
internal fun tripWidth(d: Float): Float? = when {
    d < TURNED / 2f -> cos(d / TURNED * PI.toFloat())
    d < COMES_BACK -> null
    else -> 1f
}

/** How far left of its place the vehicle is when it comes back, in scene units. */
internal fun tripShift(d: Float): Float =
    if (d < COMES_BACK) 0f else -1150f * (1f - min(1f, (d - COMES_BACK) / (TRIP_SECONDS - COMES_BACK))).pow(2.2f)

/** Speed of the road during the trip: it stops while the vehicle turns and runs again when it is back. */
internal fun tripSpeed(d: Float): Float = when {
    d < TURNED -> 1f - d / TURNED
    d < GONE -> 0f
    else -> 1f
}

/** What is needed to draw a vehicle outside its picture. */
internal class HeroTrip(val motion: HeroMotion, val kind: HeroKind, val dark: Boolean) {
    /** The picture on the screen; it moves when the screen is scrolled. */
    var frame by mutableStateOf(Rect.Zero)
}

internal class HeroStageState {
    var trip by mutableStateOf<HeroTrip?>(null)

    /** Where the layer starts on the screen. */
    var origin = Offset.Zero
}

/** The layer over the whole screen, if there is one. Without it the vehicle never leaves its picture. */
internal val LocalHeroStage = staticCompositionLocalOf<HeroStageState?> { null }

/** Lets the vehicles of [HeroScene] drive over [content]. Touches go through them. */
@Composable
fun HeroStage(content: @Composable BoxScope.() -> Unit) {
    val stage = remember { HeroStageState() }
    Box(Modifier.fillMaxSize().onGloballyPositioned { stage.origin = it.boundsInRoot().topLeft }) {
        CompositionLocalProvider(LocalHeroStage provides stage) { content() }
        Canvas(Modifier.matchParentSize()) {
            val trip = stage.trip ?: return@Canvas
            if (!trip.motion.away) return@Canvas
            val pose = trip.motion.pose()
            val d = pose.trip ?: return@Canvas
            if (trip.frame.width > 0f) drawTrip(trip.kind, trip.dark, d, pose.seconds, trip.frame.translate(-stage.origin))
        }
    }
}

/** Where a vehicle is on its way down the screen; [y] is the ground under it. */
private class TripPoint(val x: Float, val y: Float, val scale: Float, val tilt: Float)

/** Width of the front view in scene units and its share of the screen's width at the bottom. */
private fun frontWidth(kind: HeroKind) = when (kind) {
    HeroKind.CAR -> 180f to 0.6f
    HeroKind.MOTO -> 100f to 0.46f
    HeroKind.BOAT -> 200f to 0.62f
}

/** The way at [q] from 0, the place in the picture, to 1, below the screen: nearer means larger. */
private fun DrawScope.tripPoint(kind: HeroKind, q: Float, frame: Rect): TripPoint {
    val unit = frame.width / 1200f
    val rows = frame.height / unit
    val startY = frame.top + (kind.ground.y - heroTopRow(kind, rows) - if (kind == HeroKind.BOAT) 8f else 0f) * unit
    val start = unit * if (kind == HeroKind.MOTO) 0.8f else 1f
    val (width, share) = frontWidth(kind)
    // On a tablet the vehicle does not fill the screen.
    val across = min(size.width, 480.dp.toPx())
    val end = across * share / width
    val e = q * q * (1.6f - 0.6f * q)
    return TripPoint(
        x = frame.center.x + wave(q) * across * 0.1f * q,
        y = startY + (size.height + end * 210f - startY) * e,
        scale = start + (end - start) * e.pow(0.8f),
        tilt = cos(q * 2f * PI.toFloat()) * q * if (kind == HeroKind.MOTO) 5f else 2.2f,
    )
}

internal fun DrawScope.drawTrip(kind: HeroKind, dark: Boolean, d: Float, seconds: Float, frame: Rect) {
    if (d < TURNED / 2f) return
    val q = ((d - TURNED) / (GONE - TURNED)).coerceIn(0f, 1f)
    if (q > 0f) drawTrail(kind, dark, q, 1f - ((d - GONE + 0.2f) / TRAIL_FADE).coerceIn(0f, 1f), frame)
    if (d >= GONE) return
    val at = tripPoint(kind, q, frame)
    val rock = if (kind == HeroKind.BOAT) sin(seconds * 6f) * 2.5f else -abs(sin(seconds * 16f)) * 1.2f
    val turned = if (q > 0f) 1f else sin(((d / TURNED - 0.5f) * 2f).coerceIn(0f, 1f) * PI.toFloat() / 2f)
    withTransform({
        translate(at.x, at.y + rock * at.scale)
        rotate(at.tilt, Offset.Zero)
        scale(at.scale * turned.coerceAtLeast(0.05f), at.scale, Offset.Zero)
    }) { frontView(kind, seconds, greets = q > 0.18f && q < 0.85f) }
}

/** Tyre marks or a wake behind the vehicle, wider where it is nearer. */
private fun DrawScope.drawTrail(kind: HeroKind, dark: Boolean, q: Float, alpha: Float, frame: Rect) {
    if (alpha <= 0f) return
    val steps = (40 * q).toInt()
    val way = List(steps + 2) { tripPoint(kind, if (it > steps) q else it / 40f, frame) }
    val ink = when {
        kind == HeroKind.BOAT -> Color(if (dark) 0xFF96CDEB else 0xFF78C4E2).copy(alpha = 0.34f * alpha)
        dark -> Color.White.copy(alpha = 0.16f * alpha)
        else -> Color(0xFF282E3C).copy(alpha = 0.15f * alpha)
    }
    fun track(from: Float, to: Float) = drawPath(
        Path().apply {
            way.forEachIndexed { i, p -> if (i == 0) moveTo(p.x + from * p.scale, p.y) else lineTo(p.x + from * p.scale, p.y) }
            for (p in way.asReversed()) lineTo(p.x + to * p.scale, p.y)
            close()
        },
        ink,
    )
    when (kind) {
        HeroKind.CAR -> {
            track(-82f, -60f)
            track(60f, 82f)
        }
        HeroKind.MOTO -> track(-8f, 8f)
        HeroKind.BOAT -> {
            track(-88f, -58f)
            track(-14f, 14f)
            track(58f, 88f)
        }
    }
}
