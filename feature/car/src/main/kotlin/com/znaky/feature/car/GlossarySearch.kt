package com.znaky.feature.car

import java.text.Collator
import java.util.Locale

internal data class GlossaryTerm(
    val term: String,
    val category: TermCategory,
    val text: String,
    val source: String,
    val see: String? = null,
    val synonyms: String? = null,
    /** Own illustration in assets/glossary/<picture>_L.webp and _D.webp, or null. */
    val picture: String? = null,
) {
    /**
     * Chapters 1–2 quote the ПДР word for word, and so do the water terms taken from the ПСВВШУ or the model form
     * of boat rules; everything else is Rushai's own reference text.
     */
    val official: Boolean get() = category == TermCategory.PDR || category == TermCategory.RULES || source.startsWith("ПСВВШУ") || source.startsWith("Типова форма")

    /** Short name of the official text for the badge: «ПДР» or, for boat terms, «ПСВВШУ» / «Правила». */
    val officialBadge: String get() = when {
        source.startsWith("ПСВВШУ") -> "ПСВВШУ"
        source.startsWith("Типова форма") -> "Правила"
        else -> "ПДР"
    }
}

/** «Мал. N»: pictures are numbered in book order. */
internal val GlossaryPictureNumbers: Map<String, Int> by lazy {
    GlossaryTerms.filter { it.picture != null }.mapIndexed { i, t -> t.term to i + 1 }.toMap()
}

/** «Слово дня»: one illustrated term per calendar day, the same for everyone. */
internal fun wordOfTheDay(dayOfEpoch: Long): GlossaryTerm {
    val pool = GlossaryTerms.filter { it.picture != null }
    return pool[Math.floorMod(dayOfEpoch, pool.size.toLong()).toInt()]
}

private fun String.norm() = lowercase(Locale.ROOT).replace("’", "").replace("'", "").replace("ʼ", "")

private val ukCollator: Collator = Collator.getInstance(Locale.forLanguageTag("uk"))

/** Filters by chapter and query; name matches come first, then synonyms, then the explanation, then near misses. */
internal fun filterGlossary(terms: List<GlossaryTerm>, category: TermCategory?, query: String): List<GlossaryTerm> {
    val q = query.trim().norm()
    val inChapter = terms.filter { category == null || it.category == category }
    val found = inChapter
        .filter { q.isEmpty() || it.term.norm().contains(q) || it.text.norm().contains(q) || it.synonyms?.norm()?.contains(q) == true }
        .sortedWith(
            compareBy<GlossaryTerm> {
                val n = it.term.norm()
                when {
                    q.isEmpty() -> 0
                    n.startsWith(q) -> 0
                    n.contains(q) -> 1
                    it.synonyms?.norm()?.contains(q) == true -> 1
                    else -> 2
                }
            }.thenComparator { a, b -> ukCollator.compare(a.term, b.term) },
        )
    if (found.isNotEmpty() || q.length < 4) return found
    // Nothing found: allow one wrong, missing or extra letter in a word of the name or a synonym.
    return inChapter.filter { t -> nameWords(t).any { w -> nearPrefix(q, w) } }.sortedWith { a, b -> ukCollator.compare(a.term, b.term) }
}

/** True when the query matches the term only by a synonym, so the row shows that synonym. */
internal fun matchedBySynonym(t: GlossaryTerm, query: String): Boolean {
    val q = query.trim().norm()
    return q.isNotEmpty() && !t.term.norm().contains(q) && t.synonyms?.norm()?.contains(q) == true
}

private fun nameWords(t: GlossaryTerm): List<String> =
    (t.term + " " + (t.synonyms ?: "")).norm().split(' ', ',', '-', '(', ')', '«', '»').filter { it.length >= 3 }

/** [q] equals the start of [w] with at most one letter changed, missing or extra. */
internal fun nearPrefix(q: String, w: String): Boolean =
    (-1..1).any { d -> val n = q.length + d; n in 1..w.length && withinOneEdit(q, w.take(n)) }

private fun withinOneEdit(a: String, b: String): Boolean {
    if (kotlin.math.abs(a.length - b.length) > 1) return false
    var i = 0
    var j = 0
    var edits = 0
    while (i < a.length && j < b.length) {
        if (a[i] == b[j]) {
            i++; j++
        } else {
            if (++edits > 1) return false
            when {
                a.length > b.length -> i++
                a.length < b.length -> j++
                else -> { i++; j++ }
            }
        }
    }
    return edits + (a.length - i) + (b.length - j) <= 1
}

/** Items of «Пов’язані»: a reference like «ПДР, розділ 14» stays whole, a list of terms is split. */
internal fun relatedItems(see: String?): List<String> = when {
    see.isNullOrBlank() -> emptyList()
    see.startsWith("ПДР") -> listOf(see)
    else -> see.split(",").map { it.trim() }.filter { it.isNotEmpty() }
}

/** «Має два значення. 1) … 2) …» → the lead sentence and the numbered meanings; plain text → itself, no items. */
internal fun splitMeanings(text: String): Pair<String, List<String>> {
    val parts = text.split(Regex("""\s(?=\d\)\s)"""))
    if (parts.size < 3) return text to emptyList()
    return parts.first().trim() to parts.drop(1).map { it.substringAfter(") ").trim() }
}

internal fun termsCount(n: Int): String {
    val f = n % 10
    val h = n % 100
    val word = when {
        f == 1 && h != 11 -> "термін"
        f in 2..4 && h !in 12..14 -> "терміни"
        else -> "термінів"
    }
    return "$n $word"
}

/** «2 збіги за назвою · 1 за синонімом · 3 в поясненні» above search results (as in the variant A mockup). */
internal fun matchSummary(results: List<GlossaryTerm>, query: String): String {
    val q = query.trim().norm()
    if (results.isEmpty() || q.isEmpty()) return ""
    var name = 0
    var syn = 0
    var text = 0
    var near = 0
    for (t in results) {
        when {
            t.term.norm().contains(q) -> name++
            t.synonyms?.norm()?.contains(q) == true -> syn++
            t.text.norm().contains(q) -> text++
            else -> near++
        }
    }
    val parts = mutableListOf<String>()
    fun matches(n: Int): String {
        val f = n % 10
        val h = n % 100
        return "$n " + when {
            f == 1 && h != 11 -> "збіг"
            f in 2..4 && h !in 12..14 -> "збіги"
            else -> "збігів"
        }
    }
    if (name > 0) parts += "за назвою"
    if (syn > 0) parts += "за синонімом"
    if (text > 0) parts += "в поясненні"
    if (near > 0) parts += "схожі за написанням"
    val counts = listOf(name, syn, text, near).filter { it > 0 }
    return parts.mapIndexed { i, p -> (if (i == 0) matches(counts[i]) else counts[i].toString()) + " " + p }.joinToString(" · ")
}

/**
 * Top switch of the glossary, as on home: «Авто» holds the car and road chapters, «Мото» and «Човен» their own
 * chapter, so the few moto and boat terms are not lost among the car ones.
 */
internal enum class GlossaryShelf(val label: String, val chapter: TermCategory?) {
    CAR("Авто", null),
    MOTO("Мото", TermCategory.MOTO),
    BOAT("Човен", TermCategory.WATER),
}

internal val TermCategory.shelf: GlossaryShelf
    get() = GlossaryShelf.entries.firstOrNull { it.chapter == this } ?: GlossaryShelf.CAR

/** Chapters shown as chips under «Авто». */
internal val CarChapters: List<TermCategory> = TermCategory.entries.filter { it.shelf == GlossaryShelf.CAR }

/** Terms of a shelf, for browsing; search still looks through all of them. */
internal fun shelfTerms(terms: List<GlossaryTerm>, shelf: GlossaryShelf): List<GlossaryTerm> = terms.filter { it.category.shelf == shelf }
