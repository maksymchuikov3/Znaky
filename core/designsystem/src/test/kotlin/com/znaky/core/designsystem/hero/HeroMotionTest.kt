package com.znaky.core.designsystem.hero

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/** Touches of the vehicle in the home picture. */
class HeroMotionTest {
    private val loop = 16f

    private fun HeroMotion.run(seconds: Float) = repeat((seconds * 50).toInt()) { step(0.02f, loop) }

    @Test
    fun everyTapIsAnotherActionUntilAllWereShown() {
        for (kind in HeroKind.entries) for (seed in 0..30) {
            val all = HeroAction.entries.filter { it.kind == kind }
            assertEquals(6, all.size)
            val motion = HeroMotion(kind, Random(seed))
            val shown = List(all.size * 4) {
                motion.play()
                motion.current!!.also { motion.run(5f) }
            }
            for (round in shown.chunked(all.size)) assertEquals(all.toSet(), round.toSet())
            shown.zipWithNext { a, b -> assertTrue("$a twice in a row", a != b) }
        }
    }

    @Test
    fun aTapDuringAnActionPlaysAnotherOneAfterIt() {
        val motion = HeroMotion(HeroKind.CAR, Random(1))
        motion.play()
        val first = motion.current!!
        motion.run(1f)
        motion.play()
        assertEquals(first, motion.current)
        motion.run(first.seconds - 0.9f)
        assertTrue(motion.current != null && motion.current != first)
        motion.run(5f)
        assertNull(motion.current)
    }

    @Test
    fun holdingSpeedsUpAndReleasingSlowsDown() {
        val motion = HeroMotion(HeroKind.BOAT)
        assertTrue(motion.hold())
        motion.run(2f)
        assertTrue(motion.pose().boost > 0.9f)
        motion.release()
        motion.run(3f)
        assertEquals(0f, motion.pose().boost, 0f)
        motion.play()
        assertFalse(motion.hold())
    }

    @Test
    fun theCarStandsWhileItsDoorsOrBootAreOpen() {
        for (i in 100..305) assertEquals(0f, HeroAction.DOORS.speed(i / 100f), 1e-4f)
        for (i in 75..345) assertEquals(0f, HeroAction.BOOT.speed(i / 100f), 1e-4f)
        assertTrue(HeroAction.REVERSE.speed(2f) < 0f)
    }

    @Test
    fun everyActionStartsAndEndsInTheUsualRide() {
        for (action in HeroAction.entries) {
            assertEquals("$action", 1f, action.speed(0f), 1e-4f)
            assertEquals("$action", 1f, action.speed(action.seconds), 1e-4f)
        }
        assertEquals(0f, rampFront(HeroAction.RAMP.seconds), 0f)
        assertEquals(0f, rampRear(HeroAction.RAMP.seconds), 0f)
    }

    @Test
    fun holdingForFiveSecondsLetsTheVehicleOutAndBack() {
        val motion = HeroMotion(HeroKind.MOTO).apply { travels = true }
        motion.press()
        motion.run(0.4f)
        motion.hold()
        motion.run(4.4f)
        assertFalse(motion.away)
        motion.run(0.4f)
        assertTrue(motion.away)
        motion.play()
        assertNull("no action on the way", motion.current)
        motion.run(TRIP_SECONDS + 0.2f)
        assertFalse(motion.away)
        // The finger is still down: one hold is one trip.
        motion.run(TRIP_AFTER + 1f)
        assertFalse(motion.away)
        motion.release()
        motion.play()
        assertTrue(motion.current != null)
    }

    @Test
    fun aShorterHoldOrNoScreenToDriveOverKeepsTheVehicleInThePicture() {
        for ((travels, seconds) in listOf(true to 4.8f, false to 9f)) {
            val motion = HeroMotion(HeroKind.CAR).apply { this.travels = travels }
            motion.press()
            motion.hold()
            motion.run(seconds)
            motion.release()
            motion.run(3f)
            assertFalse(motion.away)
        }
    }

    @Test
    fun theVehicleComesBackFromTheLeftToItsPlace() {
        assertEquals(1f, tripWidth(0f)!!, 1e-4f)
        assertNull(tripWidth(3f))
        assertTrue("behind the left edge", tripShift(4.76f) < -1000f)
        assertEquals(0f, tripShift(TRIP_SECONDS), 1e-3f)
        assertEquals(1f, tripSpeed(TRIP_SECONDS), 0f)
    }
}
