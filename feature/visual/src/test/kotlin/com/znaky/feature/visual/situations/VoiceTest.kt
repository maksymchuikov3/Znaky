package com.znaky.feature.visual.situations

import com.znaky.core.art.Situations3D
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VoiceTest {
    private val frame = 1f / 60f

    @Test fun tourGoesDownTheScreenAndReadsTheCard() {
        val steps = tourSteps(249)
        assertEquals(TourTarget.entries.toList(), steps.map { it.target })
        steps.forEach { assertEquals("${it.title}. ${it.text}", it.voice) }
        assertTrue(steps[1].text.startsWith("У розділі 249 дорожніх ситуацій"))
    }

    @Test fun viewsAreNamedInTheOrderOfTheButtons() {
        val line = tourSteps(249).first { it.target == TourTarget.VIEWS }.voice
        val seen = line.indices.map { viewNamedAt(line, it) }.distinct()
        assertEquals(Views.indices.toList(), seen)
        assertEquals(1, viewNamedAt(line, line.indexOf("місто")))
    }

    /** Every line of every situation starts only after the previous one is over, at its moment of the scene. */
    @Test fun linesNeverOverlapAndStayWithTheScene() {
        for (s in Situations3D.all) for (v in listOf(s.right, s.crash)) {
            val p = VoicedPlayback(v.cues, v.play.duration)
            val said = ArrayList<String>()
            var left = 0f
            var frames = 0
            while (!(p.ended && left <= 0f)) {
                assertTrue(s.id, frames++ < 60 * 120)
                val line = p.tick(frame, left > 0f)
                left -= frame
                if (line != null) {
                    assertTrue(s.id, left <= 0f)
                    assertEquals(s.id, v.cues[said.size].t, p.time.value, 0.05f)
                    said += line
                    left = line.length / 9f // a slow voice
                }
            }
            assertEquals(s.id, v.cues.map { it.text }, said)
        }
    }

    @Test fun lineCutByPauseIsReadAgain() {
        val v = Situations3D.byId("right-hand")!!.right
        val p = VoicedPlayback(v.cues, v.play.duration)
        assertEquals(v.cues[0].text, p.tick(frame, false))
        assertNull(p.tick(frame, true))
        p.pause(reading = true)
        assertEquals(v.cues[0].text, p.tick(frame, false))
    }

    @Test fun silentPlaybackKeepsItsOwnPace() {
        val v = Situations3D.byId("right-hand")!!.right
        val p = VoicedPlayback(v.cues, v.play.duration)
        repeat(60) { p.tick(frame, false) }
        assertEquals(1f, p.time.value, 0.05f)
    }
}
