package com.znaky.core.domain.review

import com.znaky.core.domain.repository.QuestionRepository
import com.znaky.core.domain.repository.SettingsRepository
import com.znaky.core.model.Question
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

/** Another official question on the same clause: its id and the [ref] both cite. */
data class SimilarQuestion(val questionId: String, val ref: String)

/**
 * For each of [targets] another question of the [pool] that cites the same clause, so the rule is checked in
 * a new situation. The pair with the most clauses in common wins, then the one with the fewest others.
 * Questions that only repeat the wording and the answers are not a new situation. A question in [seen] is
 * taken only when there is no other, or never with [onlyUnseen].
 */
fun similarQuestions(
    targets: List<Question>,
    pool: List<Question>,
    seen: Set<String> = emptySet(),
    onlyUnseen: Boolean = false,
): Map<String, SimilarQuestion> {
    val byRef = HashMap<String, MutableList<Question>>()
    pool.forEach { q -> q.ruleRefs.forEach { byRef.getOrPut(it) { mutableListOf() } += q } }
    return targets.mapNotNull { target ->
        val best = target.ruleRefs.flatMap { byRef[it].orEmpty() }.distinctBy { it.id }
            .filter { it.id != target.id && !it.sameAs(target) && !(onlyUnseen && it.id in seen) }
            .minWithOrNull(
                compareBy<Question>(
                    { it.id in seen },
                    { -it.ruleRefs.count(target.ruleRefs::contains) },
                    { it.ruleRefs.size },
                    // Spreads the questions of one clause over its pairs instead of always taking the first one.
                    { (target.id + it.id).hashCode() },
                ),
            ) ?: return@mapNotNull null
        target.id to SimilarQuestion(best.id, target.ruleRefs.first { it in best.ruleRefs })
    }.toMap()
}

private fun Question.sameAs(other: Question): Boolean =
    text == other.text && imageAsset == other.imageAsset && answers.map { it.text }.toSet() == other.answers.map { it.text }.toSet()

/** [similarQuestions] among the questions of the chosen course. */
class SimilarQuestionsUseCase(
    private val questions: QuestionRepository,
    private val settings: SettingsRepository,
) {
    suspend operator fun invoke(targets: List<Question>, onlyUnseen: Boolean = false): Map<String, SimilarQuestion> {
        if (targets.all { it.ruleRefs.isEmpty() }) return emptyMap()
        val pool = questions.getQuestionPool(settings.licenseCategory.first())
        return withContext(Dispatchers.Default) { similarQuestions(targets, pool, targets.mapTo(HashSet()) { it.id }, onlyUnseen) }
    }
}
