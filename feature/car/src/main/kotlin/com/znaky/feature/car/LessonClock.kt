package com.znaky.feature.car

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import kotlin.math.exp

/** What the voice is doing with the current step. */
internal enum class Speech {
    /** No voice (or it failed on this step): the step lasts as long as its text takes to read. */
    Off,

    /** The engine is getting ready: the step waits. */
    Waiting,
    Speaking,
    Done,
}

/**
 * Position inside a lesson of «Огляд ТЗ»: the current [step] and how far it has played ([frac], 0..1).
 * With voice a step never ends before the voice has finished it; without voice it lasts long enough to read the text.
 */
internal class LessonClock(private val texts: List<String>, private val minStep: Float) {
    var step by mutableIntStateOf(0)
        private set
    var frac by mutableFloatStateOf(0f)
        private set

    /** Grows every time a step starts, so that the voice knows to read it (again). */
    var run by mutableIntStateOf(0)
        private set

    private var spoken = 0f
    private var tail = 0f
    private var tailFrom = 0f

    /** How much slower than [CHARS_SPOKEN] this phone's voice reads; learned from every finished step. */
    private var tempo = 1f

    fun goTo(index: Int) {
        step = index.mod(texts.size)
        run++
        rewind()
    }

    /** Back to the start of the current step (the voice reads it from the first word). */
    fun rewind() {
        frac = 0f
        spoken = 0f
        tail = 0f
    }

    fun tick(seconds: Float, speed: Int, speech: Speech) {
        val length = texts[step].length
        when (speech) {
            Speech.Waiting -> return
            Speech.Off -> frac += seconds * speed / maxOf(minStep, 1f + length / CHARS_READ)
            Speech.Speaking, Speech.Done -> {
                val base = maxOf(1f, length / CHARS_SPOKEN) / speed
                val expected = base * tempo
                // An engine that never reports the end must not freeze the lesson.
                val finished = speech == Speech.Done || spoken > expected * 4 + 8f
                if (!finished) {
                    spoken += seconds
                    frac = maxOf(frac, eased(spoken / expected))
                } else {
                    if (tail == 0f) {
                        tailFrom = frac
                        if (speech == Speech.Done) tempo = (spoken / base).coerceIn(0.5f, 3f)
                    }
                    tail += seconds
                    frac = tailFrom + (1f - tailFrom) * (tail / PAUSE)
                }
            }
        }
        if (frac >= 1f) goTo(step + 1)
    }

    /** Even up to 80%, then slower and slower: the picture keeps moving but never gets ahead of the voice. */
    private fun eased(t: Float) = if (t < 0.8f) t else 0.8f + 0.17f * (1f - exp(-(t - 0.8f) / 0.17f))

    companion object {
        /** Characters per second: read silently and said by a typical Ukrainian voice at 1×. */
        const val CHARS_READ = 15f
        const val CHARS_SPOKEN = 13f

        /** Seconds between the last word of a step and the next step. */
        const val PAUSE = 0.6f
    }
}
