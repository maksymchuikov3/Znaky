package com.znaky.feature.exam

import com.znaky.core.model.Question

/** Clauses of the Rules and topic titles used by the mistakes review. */
data class ReviewData(
    val rules: Map<String, String> = emptyMap(),
    val topicTitles: Map<String, String> = emptyMap(),
)

/** A link from the review into the Rules: a point ([point] = «9.4») or, when null, the whole section. */
internal data class TheoryLink(val label: String, val section: Int, val point: String?)

/** One verbatim clause of the Rules cited by the question, with its label («ПДР п. 9.4»). */
internal data class RuleQuote(val label: String, val text: String)

private val POINT = Regex("""^(\d+)\.\d+(?:\.\d+)*""")

/**
 * ПДР section of an official topic: «tr-09» → 9, the sign groups «tr-33-1»…«tr-33-7» → 33,
 * «tr-34» (markings) → 34. Topics outside the Rules (safety, first aid, categories, law) → null.
 */
internal fun pdrSection(topicId: String): Int? {
    if (!topicId.startsWith("tr-")) return null
    val n = topicId.removePrefix("tr-").substringBefore('-').toIntOrNull() ?: return null
    return n.takeIf { it in 1..34 }
}

/** How a cited point is named: signs and markings by their code, other points as «ПДР п.». */
private fun refLabel(ref: String, topicSection: Int?) = when {
    !ref.first().isDigit() -> ref
    topicSection == 33 -> "Знак $ref"
    topicSection == 34 -> "Розмітка $ref"
    else -> "ПДР п. $ref"
}

/**
 * Verbatim clauses the question cites; nothing of our own is ever added. The clause map shares keys
 * between points of the Rules and sign / marking codes (ПДР 3.2 and sign 3.2 are both «3.2»), and a
 * sign entry starts with its own code («3.2 «Рух … заборонено».»). A quote is shown only when its kind
 * matches the question: sign and marking texts for questions on signs and markings, points of the
 * Rules for every other question. Otherwise only the link to the point is shown.
 */
internal fun ruleQuotes(question: Question, rules: Map<String, String>): List<RuleQuote> {
    val section = pdrSection(question.topicId)
    val codeTopic = section == 33 || section == 34
    return question.ruleRefs.mapNotNull { ref ->
        val text = rules[ref] ?: return@mapNotNull null
        val isCodeEntry = text.startsWith(ref) && text.getOrNull(ref.length)?.isDigit() != true
        if (ref.first().isDigit() && isCodeEntry != codeTopic) return@mapNotNull null
        RuleQuote(refLabel(ref, section), text)
    }
}

/**
 * Where the review sends the learner to read more. Each cited point opens in the reader; without a
 * cited point, questions of a ПДР topic link to that whole section (the official bank is grouped
 * by the sections of the Rules, so this is always the right chapter).
 */
internal fun theoryLinks(question: Question, topicTitles: Map<String, String>): List<TheoryLink> {
    val topicSection = pdrSection(question.topicId)
    val points = question.ruleRefs.mapNotNull { ref ->
        val point = POINT.find(ref)?.value ?: return@mapNotNull null
        val section = if (topicSection == 33 || topicSection == 34) topicSection else point.substringBefore('.').toInt()
        TheoryLink(refLabel(ref, topicSection), section, point)
    }.distinctBy { it.section to it.point }
    if (points.isNotEmpty()) return points
    val section = topicSection ?: return emptyList()
    val title = topicTitles[question.topicId]
    val name = when (section) {
        33 -> "Розділ 33 · Дорожні знаки"
        34 -> "Розділ 34 · Дорожня розмітка"
        else -> "Розділ $section" + (title?.let { " · $it" } ?: "")
    }
    return listOf(TheoryLink(name, section, null))
}
