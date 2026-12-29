package com.znaky.core.domain.exam

import com.znaky.core.model.Question
import kotlin.random.Random

/**
 * Builds a random exam ticket following [ExamRules.blockDistribution].
 * If a block has too few questions (e.g. a partial content pack), the gap is filled
 * from the remaining pool so the ticket still has [ExamRules.questionCount] questions
 * whenever the pool is large enough.
 *
 * The bank has the same question under several official ids. A ticket takes only one of them, and another
 * question of the same block stands in for the other; the bank and its ids stay as they are.
 */
class TicketGenerator(
    private val rules: ExamRules = ExamRules.Default,
    private val random: Random = Random.Default,
    /** Shuffle answer order so users learn the content, not the position. */
    private val shuffleAnswers: Boolean = true,
) {
    fun generate(pool: List<Question>): List<Question> {
        val byBlock = pool.groupBy { it.block }
        val picked = LinkedHashMap<Any, Question>()
        fun pick(from: List<Question>, count: Int) {
            var left = count
            for (q in from.shuffled(random)) {
                if (left <= 0) break
                if (picked.putIfAbsent(contentKey(q), q) == null) left--
            }
        }
        rules.blockDistribution.forEach { (block, count) -> pick(byBlock[block].orEmpty(), count) }
        pick(pool, rules.questionCount - picked.size)
        return picked.values.map { q -> if (shuffleAnswers && !q.official) q.copy(answers = q.answers.shuffled(random)) else q }
    }
}

/**
 * What the learner sees of a question: its text, picture and answers in their order. The same text under
 * another picture is another question.
 */
fun contentKey(question: Question): Any =
    Triple(question.text.plain(), question.imageAsset, question.answers.map { it.text.plain() })

private fun String.plain() = trim().replace(SPACES, " ")

private val SPACES = Regex("\\s+")
