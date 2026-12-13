package com.znaky.core.art

import com.znaky.core.art.Crossroads.Arm
import com.znaky.core.art.Crossroads.Case
import com.znaky.core.art.Crossroads.Control
import com.znaky.core.art.Crossroads.Move
import com.znaky.core.art.Crossroads.Mover
import com.znaky.core.art.Crossroads.Who
import com.znaky.core.art.Traffic3D.Colors
import com.znaky.core.art.Traffic3D.Kind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The solver against textbook answers from the exam tickets. */
class CrossroadsTest {
    private val me = Who(Kind.CAR, Colors.ME, "Червоний", "червоний", "червоний", "червоному", "червоного")
    private val car = Who(Kind.CAR, Colors.CAR, "Легковий", "легковий", "легковий", "легковому", "легкового")
    private val bus = Who(Kind.BUS, Colors.BUS, "Автобус", "автобус", "автобус", "автобусу", "автобуса")
    private val tram = Who(Kind.TRAM, Colors.TRAM, "Трамвай", "трамвай", "трамвай", "трамваю", "трамвая")

    private fun order(c: Case) = Crossroads.orderText(c, Crossroads.solve(c)!!.order)
    private fun case(control: Control, vararg m: Mover, tee: Boolean = false) = Case(control, m.toList(), tee)
    private val equal = Control.Signs(null)

    @Test fun rightHandRule() {
        assertEquals("Легковий, потім червоний", order(case(equal, Mover(me, Arm.S, Move.STRAIGHT), Mover(car, Arm.E, Move.STRAIGHT))))
        assertEquals("Червоний, потім легковий", order(case(equal, Mover(me, Arm.S, Move.STRAIGHT), Mover(car, Arm.W, Move.STRAIGHT))))
    }

    @Test fun leftTurnGivesWayToOncoming() {
        assertEquals("Легковий, потім червоний", order(case(equal, Mover(me, Arm.S, Move.LEFT), Mover(car, Arm.N, Move.STRAIGHT))))
        assertEquals("Легковий, потім червоний", order(case(equal, Mover(me, Arm.S, Move.LEFT), Mover(car, Arm.N, Move.RIGHT))))
        // Two left turns towards each other don't meet.
        assertFalse(Crossroads.conflict(Mover(me, Arm.S, Move.LEFT), Mover(car, Arm.N, Move.LEFT)))
    }

    @Test fun secondaryGivesWayWhateverTheDirection() {
        val signs = Control.Signs(setOf(Arm.E, Arm.W))
        assertEquals("Легковий, потім червоний", order(case(signs, Mover(me, Arm.S, Move.STRAIGHT), Mover(car, Arm.W, Move.STRAIGHT))))
        assertEquals("Легковий, потім червоний", order(case(signs, Mover(me, Arm.S, Move.RIGHT), Mover(car, Arm.W, Move.STRAIGHT))))
    }

    @Test fun mainRoadChangesDirection() {
        // Main road from you to the left: you turn left along it, the oncoming car is on a secondary road.
        val bend = Control.Signs(setOf(Arm.S, Arm.W))
        assertEquals("Червоний, потім легковий", order(case(bend, Mover(me, Arm.S, Move.LEFT), Mover(car, Arm.N, Move.STRAIGHT))))
        // You on a secondary road: first the main road (left → north), then the secondary on your right, then you.
        val bend2 = Control.Signs(setOf(Arm.W, Arm.N))
        assertEquals(
            "Легковий, потім автобус, потім червоний",
            order(case(bend2, Mover(me, Arm.S, Move.STRAIGHT), Mover(car, Arm.W, Move.LEFT), Mover(bus, Arm.E, Move.STRAIGHT))),
        )
    }

    @Test fun tramFirstOnEqualRoads() {
        assertEquals("Трамвай, потім червоний", order(case(equal, Mover(me, Arm.S, Move.STRAIGHT), Mover(tram, Arm.W, Move.STRAIGHT))))
    }

    @Test fun fourCarsStraightOnEqualRoadsLock() {
        val c = case(equal, Mover(me, Arm.S, Move.STRAIGHT), Mover(car, Arm.E, Move.STRAIGHT), Mover(bus, Arm.N, Move.STRAIGHT), Mover(Who(Kind.TRUCK, Colors.TRUCK, "Вантажівка", "вантажівка", "вантажівку", "вантажівці", "вантажівки"), Arm.W, Move.STRAIGHT))
        assertNull(Crossroads.solve(c))
    }

    @Test fun officerSignals() {
        val sides = Control.Officer(Arm.E, Kind.OFFICER_SIDES)
        assertTrue(Crossroads.officerAllows(sides, Arm.S, Move.STRAIGHT))
        assertTrue(Crossroads.officerAllows(sides, Arm.S, Move.RIGHT))
        assertFalse(Crossroads.officerAllows(sides, Arm.S, Move.LEFT))
        assertFalse(Crossroads.officerAllows(sides, Arm.E, Move.STRAIGHT))
        // Right arm forward, you see his left side: any direction; his chest: only right.
        assertTrue(Move.entries.all { Crossroads.officerAllows(Control.Officer(Arm.W, Kind.OFFICER_FORWARD), Arm.S, it) })
        val chest = Control.Officer(Arm.S, Kind.OFFICER_FORWARD)
        assertEquals(listOf(Move.RIGHT), Move.entries.filter { Crossroads.officerAllows(chest, Arm.S, it) })
        assertTrue(Move.entries.none { Crossroads.officerAllows(Control.Officer(Arm.E, Kind.OFFICER_FORWARD), Arm.S, it) })
        assertTrue(Move.entries.none { Crossroads.officerAllows(Control.Officer(Arm.N, Kind.OFFICER_UP), Arm.S, it) })
    }

    @Test fun greenArrowGivesWayToGreen() {
        val lights = Control.Lights(setOf(Arm.E, Arm.W), arrow = setOf(Arm.S))
        assertEquals("Легковий, потім червоний", order(case(lights, Mover(me, Arm.S, Move.RIGHT), Mover(car, Arm.W, Move.STRAIGHT))))
    }

    @Test fun leftOnGreenGivesWayToOncoming() {
        val lights = Control.Lights(setOf(Arm.N, Arm.S))
        assertEquals("Легковий, потім червоний", order(case(lights, Mover(me, Arm.S, Move.LEFT), Mover(car, Arm.N, Move.STRAIGHT))))
    }

    @Test fun generatedSituationsAreConsistent() {
        val gen = Crossroads.generated
        assertTrue(gen.size >= 200)
        gen.forEach { s ->
            assertTrue(s.id, s.answers.size >= 2 && s.answers.toSet().size == s.answers.size)
            assertTrue(s.id, s.explanation.contains("**"))
        }
    }
}
