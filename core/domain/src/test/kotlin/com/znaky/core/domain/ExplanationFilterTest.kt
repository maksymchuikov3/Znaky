package com.znaky.core.domain

import com.znaky.core.model.Answer
import com.znaky.core.model.ExamBlock
import com.znaky.core.model.Explanation
import com.znaky.core.model.Question
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExplanationFilterTest {
    private fun q(explanation: Explanation?, refs: List<String> = emptyList()) = Question(
        id = "o-35-26", topicId = "rs-35", block = ExamBlock.values().first(), text = "Що мається на увазі під зупинним шляхом?",
        answers = listOf(Answer("a", "Від виявлення небезпеки"), Answer("b", "Від спрацьовування гальм"), Answer("c", "За характеристикою")),
        correctAnswerId = "a", ruleRefs = refs, explanation = explanation,
    )

    @Test fun nothingToExplainWithoutClauseAndText() {
        assertFalse(q(null).hasExplanation)
        assertNull(q(null).reasonFor("a"))
        assertTrue(q(null, listOf("8.8")).hasExplanation)
    }

    @Test fun everyAnswerHasItsOwnReason() {
        val q = q(Explanation("Містить час реакції.", mapOf("b" to "Це гальмівний шлях.", "c" to " "), "Реакція + гальмування."))
        assertTrue(q.hasExplanation)
        assertEquals("Містить час реакції.", q.reasonFor("a"))
        assertEquals("Це гальмівний шлях.", q.reasonFor("b"))
        assertNull(q.reasonFor("c"))
        assertNull(q.reasonFor("d"))
    }
}
