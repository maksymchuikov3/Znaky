package com.znaky.feature.exam

import com.znaky.core.model.Answer
import com.znaky.core.model.ExamBlock
import com.znaky.core.model.Question
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TheoryLinksTest {
    private fun q(topic: String, refs: List<String> = emptyList()) = Question(
        id = "o-1-1", topicId = topic, block = ExamBlock.values().first(), text = "Питання",
        answers = listOf(Answer("a", "Так"), Answer("b", "Ні")), correctAnswerId = "b", ruleRefs = refs,
    )

    private val rules = mapOf(
        "9.4" to "Подавання попереджувального сигналу не дає водієві переваги.",
        // Same key for ПДР 3.2 and sign 3.2: the map holds the sign.
        "3.2" to "3.2 «Рух механічних транспортних засобів заборонено».",
        "5.16" to "5.16 «Напрямки руху по смугах». Показує кількість смуг.",
        "1.10" to "Мопед — двоколісний транспортний засіб.",
    )

    @Test fun pointOpensInReader() {
        assertEquals(listOf(TheoryLink("ПДР п. 9.4", 9, "9.4")), theoryLinks(q("tr-09", listOf("9.4")), emptyMap()))
        assertEquals(listOf(RuleQuote("ПДР п. 9.4", rules.getValue("9.4"))), ruleQuotes(q("tr-09", listOf("9.4")), rules))
    }

    @Test fun subPointLinksToItsPoint() {
        assertEquals(TheoryLink("ПДР п. 2.10 ґ)", 2, "2.10"), theoryLinks(q("tr-02", listOf("2.10 ґ)")), emptyMap()).single())
    }

    @Test fun noRefLinksToTopicSection() {
        assertEquals(
            listOf(TheoryLink("Розділ 9 · Попереджувальні сигнали", 9, null)),
            theoryLinks(q("tr-09"), mapOf("tr-09" to "Попереджувальні сигнали")),
        )
        assertEquals(33, theoryLinks(q("tr-33-3"), emptyMap()).single().section)
    }

    @Test fun nonRulesTopicWithoutRefHasNoLink() {
        assertTrue(theoryLinks(q("fa-37"), emptyMap()).isEmpty())
        assertTrue(theoryLinks(q("rs-35"), emptyMap()).isEmpty())
    }

    @Test fun signCodesGoToSignsSection() {
        assertEquals(TheoryLink("Знак 5.16", 33, "5.16"), theoryLinks(q("tr-33-5", listOf("5.16")), emptyMap()).single())
        assertEquals("Знак 5.16", ruleQuotes(q("tr-33-5", listOf("5.16")), rules).single().label)
    }

    @Test fun prefixedSignAndMarkingKeys() {
        val r = mapOf("Знак 5.16" to "5.16 «Напрямки руху по смугах».", "Розмітка 1.12" to "1.12 (стоп-лінія) - позначає місце.")
        assertEquals(TheoryLink("Знак 5.16", 33, "5.16"), theoryLinks(q("tr-33-5", listOf("Знак 5.16")), emptyMap()).single())
        assertEquals(TheoryLink("Розмітка 1.12", 34, "1.12"), theoryLinks(q("tr-34", listOf("Розмітка 1.12")), emptyMap()).single())
        assertEquals("Знак 5.16", ruleQuotes(q("cat-c-48", listOf("Знак 5.16")), r).single().label)
        // A definition of point 1.10 keyed by its term.
        assertEquals(TheoryLink("ПДР п. 1.10 «мопед»", 1, "1.10"), theoryLinks(q("tr-01", listOf("1.10 «мопед»")), emptyMap()).single())
    }

    @Test fun clauseOfTheWrongKindIsNotQuoted() {
        // ПДР 3.2 question must not quote sign 3.2, and a sign question must not quote ПДР 1.10.
        assertTrue(ruleQuotes(q("tr-03", listOf("3.2")), rules).isEmpty())
        assertTrue(ruleQuotes(q("tr-33-1", listOf("1.10")), rules).isEmpty())
        // The link to the point stays.
        assertEquals(TheoryLink("ПДР п. 3.2", 3, "3.2"), theoryLinks(q("tr-03", listOf("3.2")), emptyMap()).single())
    }
}
