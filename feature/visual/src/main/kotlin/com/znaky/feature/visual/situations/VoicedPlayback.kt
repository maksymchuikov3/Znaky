package com.znaky.feature.visual.situations

import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import com.znaky.core.art.Situations3D

/** Characters per second said by a typical Ukrainian voice. */
internal const val CHARS_SPOKEN = 13f

/**
 * Keeps the animation of a breakdown and its voice together: the scene slows down while a long line
 * is read and never passes the moment of the next line before the previous one has been said.
 */
internal class VoicedPlayback(private val cues: List<Situations3D.Cue>, val duration: Float) {
    private val clock = mutableFloatStateOf(0f)

    /** Seconds of the animation shown now. */
    val time: State<Float> get() = clock

    /** The scene and the voice have both reached the end. */
    val ended: Boolean get() = clock.floatValue >= duration && next >= cues.size

    private var next by mutableIntStateOf(0)

    /** The line of the step shown now, from 0; the scene before the first line belongs to the first step. */
    val step: Int get() = (next - 1).coerceAtLeast(0)

    private var waited = 0f

    fun restart() {
        clock.floatValue = 0f
        next = 0
        waited = 0f
    }

    /** Goes to the moment of line [index]; [tick] returns that line next. */
    fun seek(index: Int) {
        val cue = cues.getOrNull(index) ?: return
        clock.floatValue = if (index == 0) 0f else cue.t
        next = index
        waited = 0f
    }

    /**
     * For the steps shown by tap, without the voice: the first one stands still, the second starts from the very
     * beginning, so nothing of the movement is skipped.
     */
    fun show(step: Int) {
        val first = if (step <= 1) 0 else step
        clock.floatValue = if (first == 0) 0f else cues.getOrNull(first)?.t ?: 0f
        next = first
        waited = 0f
    }

    /** Where [step] ends. */
    fun endOf(step: Int): Float = cues.getOrNull(step + 1)?.t ?: duration

    /** Stops in place; a line cut off in the middle ([reading]) is read again after the pause. */
    fun pause(reading: Boolean) {
        if (reading && next > 0) next--
        waited = 0f
    }

    /** Moves on by [seconds]; returns the line to say now, if any. [reading]: the previous line is still being said. */
    fun tick(seconds: Float, reading: Boolean): String? {
        val said = cues.getOrNull(next - 1)
        val expected = said?.let { it.text.length / CHARS_SPOKEN + 0.3f } ?: 0f
        waited = if (reading) waited + seconds else 0f
        // A voice that never reports the end must not freeze the scene.
        val hold = reading && said != null && waited < expected * 3 + 5f
        val now = clock.floatValue
        val until = cues.getOrNull(next)?.t ?: duration
        val pace = if (hold) ((until - said!!.t) / expected).coerceIn(0.1f, 1f) else 1f
        val t = (now + seconds * pace).coerceAtMost(maxOf(now, until))
        clock.floatValue = t
        if (hold || next >= cues.size || t < until) return null
        waited = 0f
        return cues[next++].text
    }
}
