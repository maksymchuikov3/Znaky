package com.znaky.feature.exam

import com.znaky.core.domain.review.SimilarQuestion
import com.znaky.core.model.Question

/** Clauses of the Rules and topic titles used by the mistakes review. */
data class ReviewData(
    val rules: Map<String, String> = emptyMap(),
    val topicTitles: Map<String, String> = emptyMap(),
    /** Exam question id to another official question on the same clause. */
    val similar: Map<String, SimilarQuestion> = emptyMap(),
    /** Question id to the local epoch day of its next repetition. */
    val dueDays: Map<String, Long> = emptyMap(),
)

/** A link from the review to a whole section of the Rules, for a question that cites no point. */
internal data class SectionLink(val label: String, val section: Int)

/**
 * ПДР section of an official topic: «tr-09» → 9, the sign groups «tr-33-1»…«tr-33-7» → 33,
 * «tr-34» (markings) → 34. Topics outside the Rules (safety, first aid, categories, law) → null.
 */
internal fun pdrSection(topicId: String): Int? {
    if (!topicId.startsWith("tr-")) return null
    val n = topicId.removePrefix("tr-").substringBefore('-').toIntOrNull() ?: return null
    return n.takeIf { it in 1..34 }
}

/**
 * The section a question belongs to (the official bank is grouped by the sections of the Rules):
 * shown only when the question cites no point, so there is always a way into the theory.
 */
internal fun sectionLink(question: Question, topicTitles: Map<String, String>): SectionLink? {
    val section = pdrSection(question.topicId) ?: return null
    val title = topicTitles[question.topicId]
    val name = when (section) {
        33 -> "Розділ 33 · Дорожні знаки"
        34 -> "Розділ 34 · Дорожня розмітка"
        else -> "Розділ $section" + (title?.let { " · $it" } ?: "")
    }
    return SectionLink(name, section)
}
