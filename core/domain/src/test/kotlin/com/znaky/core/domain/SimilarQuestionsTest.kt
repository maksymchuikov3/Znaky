package com.znaky.core.domain

import com.znaky.core.domain.review.SimilarQuestion
import com.znaky.core.domain.review.similarQuestions
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SimilarQuestionsTest {
    private fun q(id: String, vararg refs: String) = testQuestion(id).copy(ruleRefs = refs.toList())

    @Test
    fun pairCitesTheSameClauseAndIsAnotherQuestion() {
        val target = q("a", "16.11")
        val pool = listOf(target, q("b", "16.11"), q("c", "12.3"))
        assertEquals(mapOf("a" to SimilarQuestion("b", "16.11")), similarQuestions(listOf(target), pool))
    }

    @Test
    fun noPairWithoutACommonClause() {
        val pool = listOf(q("a", "16.11"), q("b", "12.3"), q("c"))
        assertTrue(similarQuestions(pool, pool).isEmpty())
    }

    @Test
    fun mostCommonClausesWin() {
        val target = q("a", "16.11", "16.12 абз. 3")
        val pool = listOf(target, q("b", "16.11"), q("c", "16.12 абз. 3", "16.11"), q("d", "16.11"))
        assertEquals("c", similarQuestions(listOf(target), pool).getValue("a").questionId)
    }

    @Test
    fun repeatedWordingIsNotANewSituation() {
        val target = q("a", "16.11")
        val copy = q("b", "16.11").copy(text = target.text)
        assertTrue(similarQuestions(listOf(target), listOf(target, copy)).isEmpty())
    }

    @Test
    fun questionsOfTheExamAreNotOfferedAgain() {
        val exam = listOf(q("a", "16.11"), q("b", "16.11"))
        val seen = exam.map { it.id }.toSet()
        assertTrue(similarQuestions(exam, exam, seen, onlyUnseen = true).isEmpty())
        // In practice the session itself may hold every question of the clause: a seen one is better than none.
        assertEquals("b", similarQuestions(exam, exam, seen).getValue("a").questionId)
        assertEquals("c", similarQuestions(exam, exam + q("c", "16.11"), seen).getValue("a").questionId)
    }

    @Test
    fun questionsOfOneClauseGetDifferentPairs() {
        val pool = (1..20).map { q("q$it", "16.11") }
        val pairs = similarQuestions(pool, pool)
        assertEquals(20, pairs.size)
        assertNotEquals(1, pairs.values.map { it.questionId }.toSet().size)
    }
}
