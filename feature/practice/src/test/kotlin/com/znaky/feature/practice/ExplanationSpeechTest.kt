package com.znaky.feature.practice

import com.znaky.core.model.Answer
import com.znaky.core.model.ExamBlock
import com.znaky.core.model.Question
import org.junit.Assert.assertEquals
import org.junit.Test

class ExplanationSpeechTest {
    private fun q(refs: List<String>) = Question(
        id = "o-1", topicId = "tr-08", block = ExamBlock.values().first(),
        text = "Питання", answers = listOf(Answer("a", "Так."), Answer("b", "Ні.")), correctAnswerId = "b",
        ruleRefs = refs,
    )

    @Test fun withoutClauseOnlyTheCorrectAnswerIsRead() {
        assertEquals(listOf("Правильна відповідь: Ні."), explanationSpeech(q(emptyList()), emptyMap()))
    }

    @Test fun citedClausesAreReadWordForWord() {
        val rules = mapOf("8.3" to "Сигнали регулювальника мають перевагу.", "Знак 2.1" to "Дати дорогу.")
        assertEquals(
            listOf(
                "Правильна відповідь: Ні.",
                "Правила дорожнього руху, пункт 8.3.", "Сигнали регулювальника мають перевагу.",
                "Знак 2.1.", "Дати дорогу.",
            ),
            explanationSpeech(q(listOf("8.3", "Знак 2.1")), rules),
        )
    }
}
