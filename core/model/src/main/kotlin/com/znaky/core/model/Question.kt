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
    /** Official explanation only (verbatim Rules). Shown through [meaningfulExplanation]. */
    val explanation: String? = null,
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

    /**
     * The explanation text worth showing, or null. Text that only repeats the correct answer,
     * the question or another option, «Так»/«Ні», or anything shorter than
     * [MIN_EXPLANATION_WORDS] words is never shown: only official clauses add something.
     */
    val meaningfulExplanation: String?
        get() {
            val e = explanation?.trim()?.takeIf { it.isNotEmpty() } ?: return null
            val n = normalize(e)
            if (n.split(' ').size < MIN_EXPLANATION_WORDS) return null
            if (n == normalize(text) || answers.any { normalize(it.text) == n }) return null
            return e
        }

    /** True when the explanation card has anything to say beyond the answer the test already marks. */
    val hasExplanation: Boolean get() = ruleRefs.isNotEmpty() || meaningfulExplanation != null
}

/** Shorter explanations («Так», «Ні», «Відповідь 2») say nothing the marked answer does not. */
const val MIN_EXPLANATION_WORDS = 6

private fun normalize(s: String): String =
    s.lowercase().replace(Regex("[^\\p{L}\\p{N}]+"), " ").trim()

/** Ids of questions from the official ГСЦ МВС bank: «o-<section>-<number>». */
const val OFFICIAL_QUESTION_PREFIX = "o-"


data class Answer(
    val id: String,
    val text: String,
)
