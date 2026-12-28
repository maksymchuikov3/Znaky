package com.znaky.core.designsystem.hero

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.setValue
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/*
 * What the vehicle of the home picture does when it is touched (Maks, 2026-12-28): a tap plays a
 * random action, another one every time, holding speeds the vehicle up. This file is the timing, HeroActionArt.kt is the drawing.
 */

/** An action of the vehicle and how many [seconds] it takes. Every action ends in the usual ride. */
internal enum class HeroAction(val kind: HeroKind, val seconds: Float) {
    CAR_BEAM(HeroKind.CAR, 2.8f),
    /** The car stops first: doors are never opened on the move. */
    DOORS(HeroKind.CAR, 4.6f),
    HAZARD(HeroKind.CAR, 2.9f),
    BOOT(HeroKind.CAR, 4.4f),
    HOP(HeroKind.CAR, 2.8f),
    REVERSE(HeroKind.CAR, 3.6f),

    WAVE(HeroKind.MOTO, 2.8f),
    WHEELIE(HeroKind.MOTO, 2.8f),
    MOTO_BEAM(HeroKind.MOTO, 2.8f),
    STAND(HeroKind.MOTO, 2.8f),
    STOPPIE(HeroKind.MOTO, 2.8f),
    RAMP(HeroKind.MOTO, 2.8f),

    HORN(HeroKind.BOAT, 2.6f),
    JUMP(HeroKind.BOAT, 2.6f),
    DOLPHINS(HeroKind.BOAT, 2.6f),
    SEARCHLIGHT(HeroKind.BOAT, 3.2f),
    ANCHOR(HeroKind.BOAT, 4.2f),
    GULL(HeroKind.BOAT, 4f),
    ;

    /** Speed of the ride [a] seconds into the action: 1 is the usual one, 0 stands, below 0 goes back. */
    fun speed(a: Float): Float = when (this) {
        DOORS -> 1f - pulse(a, 0f, 0.9f, 3.7f, 4.5f)
        BOOT -> 1f - pulse(a, 0f, 0.7f, 3.5f, 4.3f)
        ANCHOR -> 1f - pulse(a, 0f, 0.7f, 3.3f, 4.1f)
        REVERSE -> 1f - 1.9f * pulse(a, 0f, 0.8f, 2.6f, 3.5f)
        RAMP -> 1f + 0.96f * pulse(a, 0f, 0.1f, 2.4f, 2.8f)
        STOPPIE -> 1f - 0.75f * pulse(a, 0.1f, 0.6f, 1.7f, 2.4f)
        else -> 1f
    }
}

/** 0 → 1 → 0, eased: rises from [in0] to [in1], falls from [out0] to [out1] seconds. */
internal fun pulse(a: Float, in0: Float, in1: Float, out0: Float, out1: Float): Float =
    ease((a - in0) / (in1 - in0)) * (1f - ease((a - out0) / (out1 - out0)))

internal fun ease(v: Float): Float = v.coerceIn(0f, 1f).let { it * it * (3f - 2f * it) }

/** Two short flashes, then a long one. */
internal fun beamLight(a: Float): Float =
    max(pulse(a, 0f, 0.08f, 0.2f, 0.3f), max(pulse(a, 0.4f, 0.48f, 0.6f, 0.7f), pulse(a, 0.85f, 1f, 2.3f, 2.7f)))

/** The ramp comes from the right edge; its left end is at this x, [a] seconds into [HeroAction.RAMP]. */
internal fun rampX(a: Float): Float = 1240f - 560f * a

internal const val RAMP_LENGTH = 171f
internal const val RAMP_HEIGHT = 40f

/** Seconds a wheel rolls on the ramp. */
private const val RAMP_ROLL = 0.305f

/** Height of a wheel that meets the ramp at [from] seconds and flies for [air] seconds after it. */
private fun wheelHeight(a: Float, from: Float, air: Float): Float {
    if (a < from) return 0f
    val up = RAMP_HEIGHT / RAMP_ROLL
    if (a < from + RAMP_ROLL) return up * (a - from)
    val t = a - from - RAMP_ROLL
    if (t > air) return 0f
    return max(0f, RAMP_HEIGHT + up * t - (RAMP_HEIGHT + up * air) / (air * air) * t * t)
}

internal fun rampFront(a: Float): Float = wheelHeight(a, 0.995f, 0.8f)
internal fun rampRear(a: Float): Float = wheelHeight(a, 1.29f, 0.62f)

/** What a frame of the scene draws. [phase] is the distance ridden and [action] is [at] seconds old. */
internal class HeroPose(
    val phase: Float,
    val action: HeroAction? = null,
    val at: Float = 0f,
    val boost: Float = 0f,
    val seconds: Float = 0f,
) {
    /** [HeroAction.speed] of the moment. */
    val speed: Float get() = action?.speed(at) ?: 1f

    fun on(a: HeroAction) = action == a
}

/** Extra speed of a vehicle at full [HeroPose.boost]. */
private const val BOOST_SPEED = 3.2f

/** The ride of a touchable vehicle: how far it has gone, what it is doing now and what comes next. */
internal class HeroMotion(private val kind: HeroKind, private val random: Random = Random.Default) {
    /** Changes with every step, so that a canvas that reads [pose] is drawn again. */
    private var frame by mutableLongStateOf(0L)
    private var phase = 0f
    private var action: HeroAction? = null
    private var at = 0f
    private var boost = 0f
    private var seconds = 0f
    private var held = false
    private var queued = false
    private val bag = ArrayDeque<HeroAction>()
    private var last: HeroAction? = null

    val current: HeroAction? get() = action

    fun pose(): HeroPose {
        frame
        return HeroPose(phase, action, at, if (boost < 0.01f) 0f else boost, seconds)
    }

    /** Starts a random action. A running one plays to its end first, then the next one comes. */
    fun play() {
        if (action == null) start(draw()) else queued = true
    }

    private fun start(next: HeroAction) {
        action = next
        at = 0f
        last = next
    }

    /** A random action: none comes again until all have been shown, and never the same twice in a row. */
    private fun draw(): HeroAction {
        if (bag.isEmpty()) {
            bag += HeroAction.entries.filter { it.kind == kind }.shuffled(random)
            if (bag.first() == last) bag.addLast(bag.removeFirst())
        }
        return bag.removeFirst()
    }

    /** Speeds up until [release]; not during an action. Returns whether it did. */
    fun hold(): Boolean {
        held = action == null
        return held
    }

    fun release() {
        held = false
    }

    /** [dt] seconds pass; [loop] is how many seconds one loop of the road takes at the usual speed. */
    fun step(dt: Float, loop: Float) {
        seconds = (seconds + dt) % 3600f
        action?.let {
            at += dt
            if (at >= it.seconds) {
                action = null
                if (queued) start(draw())
                queued = false
            }
        }
        boost += ((if (held) 1f else 0f) - boost) * min(1f, dt * if (held) 5f else 3f)
        val run = dt / loop * (action?.speed(at) ?: 1f) * (1f + BOOST_SPEED * boost)
        phase = ((phase + run) % 1f + 1f) % 1f
        frame++
    }
}

/** sin of [turns] whole turns. */
internal fun wave(turns: Float): Float = sin(turns * 2f * PI.toFloat())
