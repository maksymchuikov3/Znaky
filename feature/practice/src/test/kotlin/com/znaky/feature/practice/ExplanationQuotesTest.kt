package com.znaky.feature.practice

import com.znaky.core.model.Answer
import com.znaky.core.model.ExamBlock
import com.znaky.core.model.Question
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExplanationQuotesTest {
    private fun q(refs: List<String>) = Question(
        id = "o-1", topicId = "tr-08", block = ExamBlock.values().first(),
        text = "Питання", answers = listOf(Answer("a", "Так."), Answer("b", "Ні.")), correctAnswerId = "b",
        ruleRefs = refs,
    )

    @Test fun withoutClauseThereIsNothingToShow() {
        assertTrue(explanationQuotes(q(emptyList()), emptyMap()).isEmpty())
        // A reference whose clause is missing from the pack is not shown either.
        assertTrue(explanationQuotes(q(listOf("8.3")), emptyMap()).isEmpty())
    }

    @Test fun citedClausesAreQuotedWordForWord() {
        val rules = mapOf("8.3" to "Сигнали регулювальника мають перевагу.", "Знак 2.1" to "Дати дорогу.")
        assertEquals(
            listOf("ПДР 8.3" to "Сигнали регулювальника мають перевагу.", "Знак 2.1" to "Дати дорогу."),
            explanationQuotes(q(listOf("8.3", "Знак 2.1")), rules),
        )
    }
}
