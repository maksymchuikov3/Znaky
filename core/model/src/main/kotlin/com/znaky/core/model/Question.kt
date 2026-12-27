package com.znaky.core.model

data class Question(
    val id: String,
    val topicId: String,
    val block: ExamBlock,
    val text: String,
    val answers: List<Answer>,
    val correctAnswerId: String,
    /** Asset path of the illustration, if the question has one. */
    val imageAsset: String? = null,
    /** Road rules points this question is based on, e.g. "12.4". */
    val ruleRefs: List<String> = emptyList(),
    /** Our own short explanation, only once an expert has checked it. */
    val explanation: Explanation? = null,
    val categories: Set<LicenseCategory> = emptySet(),
) {
    init {
        require(answers.size >= 2) { "Question $id must have at least two answers" }
        require(answers.any { it.id == correctAnswerId }) {
            "Question $id: correct answer $correctAnswerId is not among its answers"
        }
    }

    fun isCorrect(answerId: String): Boolean = answerId == correctAnswerId

    /**
     * Official ГСЦ questions keep the order of their answers, as at the exam: options such as
     * «Відповіді, зазначені в пунктах 1 та 2» refer to the others by number.
     */
    val official: Boolean get() = id.startsWith(OFFICIAL_QUESTION_PREFIX)

    /** Why [answerId] is right or wrong, for the card of that answer; null while no checked text exists. */
    fun reasonFor(answerId: String): String? =
        explanation?.let { if (isCorrect(answerId)) it.why else it.wrong[answerId] }?.takeIf { it.isNotBlank() }

    /** There is something to say about the answer: a clause to quote or a checked text of our own; never the answer alone. */
    val hasExplanation: Boolean get() = ruleRefs.isNotEmpty() || explanation != null
}

/**
 * A short explanation of our own, checked by an expert (tools/content/explanations.txt; drafts never get here).
 * It stands apart from the clauses, which are always quoted word for word.
 */
data class Explanation(
    /** Why the right answer is right. */
    val why: String,
    /** Why each other answer is wrong, by answer id. */
    val wrong: Map<String, String>,
    /** The rule to remember. */
    val rule: String,
)

/** Ids of questions from the official ГСЦ МВС bank: «o-<section>-<number>». */
const val OFFICIAL_QUESTION_PREFIX = "o-"


data class Answer(
    val id: String,
    val text: String,
)
