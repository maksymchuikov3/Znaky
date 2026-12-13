package com.znaky.feature.visual.situations

import com.znaky.core.art.Situations3D
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BreakdownTextTest {
    @Test fun stepsKeepTheTextWordForWord() {
        for (s in Situations3D.all) {
            val steps = explanationSteps(s.explanation)
            assertTrue(s.id, steps.isNotEmpty())
            assertEquals(s.id, s.explanation.replace(Regex("\\s+"), " "), steps.joinToString(" "))
        }
    }

    @Test fun rightHandHasThreeSteps() {
        val s = Situations3D.byId("right-hand")!!
        assertEquals(3, explanationSteps(s.explanation).size)
    }

    @Test fun pointNumbersAreNotSplit() {
        assertEquals(1, explanationSteps("Діє п. 16.12 ПДР для всіх.").size)
    }

    @Test fun tramParagraphIsPickedForTram() {
        val p = listOf(
            "На перехресті рівнозначних доріг водій нерейкового транспортного засобу зобов'язаний дати дорогу транспортним засобам, що наближаються праворуч.",
            "Цим правилом повинні керуватися між собою і водії трамваїв.",
            "На будь-якому нерегульованому перехресті трамвай, незалежно від напрямку його подальшого руху, має перевагу перед нерейковими транспортними засобами.",
        )
        assertEquals(2, bestParagraph(p, "Трамвай має перевагу на нерегульованому перехресті незалежно від напрямку руху."))
    }
}
