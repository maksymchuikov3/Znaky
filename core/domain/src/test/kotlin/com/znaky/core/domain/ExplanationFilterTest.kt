package com.znaky.core.domain

import com.znaky.core.model.Answer
import com.znaky.core.model.ExamBlock
import com.znaky.core.model.Question
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExplanationFilterTest {
    private fun q(explanation: String?, refs: List<String> = emptyList()) = Question(
        id = "o-8-1", topicId = "tr-08", block = ExamBlock.values().first(),
        text = "Сигнал світлофора відрізняється від сигналу регулювальника. Ви будете користуватись сигналом світлофора:",
        answers = listOf(Answer("a", "Так"), Answer("b", "Ні")), correctAnswerId = "b",
        ruleRefs = refs, explanation = explanation,
    )

    @Test fun answerOnlyIsHidden() {
        assertNull(q("Ні").meaningfulExplanation)
        assertNull(q(" ні. ").meaningfulExplanation)
        assertFalse(q("Ні").hasExplanation)
        assertFalse(q(null).hasExplanation)
    }

    @Test fun repeatedQuestionIsHidden() {
        assertNull(q("Сигнал світлофора відрізняється від сигналу регулювальника. Ви будете користуватись сигналом світлофора").meaningfulExplanation)
    }

    @Test fun realClauseStays() {
        val text = "Сигнали регулювальника мають перевагу перед сигналами світлофора і вимогами дорожніх знаків."
        assertEquals(text, q(text).meaningfulExplanation)
        assertFalse(q(text).hasExplanation)
        assertTrue(q(null, listOf("8.8")).hasExplanation)
    }
}
