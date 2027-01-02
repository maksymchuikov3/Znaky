package com.znaky.feature.learn

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

// ---- Full official ПДР text, point by point -------------------------------------------------
// Data: assets/pdr/pdr.json, generated from the official text (zakon.rada.gov.ua, постанова КМУ
// № 1306) by tools/content/pdr_parse.py. Sections 1–34 in order; every numbered point kept,
// including the ones the rules mark as deleted, so the numbering reads exactly like the book.

@Serializable
internal data class PdrBook(
    /** Shown as the screen title; the ПДР file leaves it out. */
    val title: String = "Правила дорожнього руху",
    val subtitle: String = "Повний текст ПДР по розділах і пунктах",
    val source: String,
    val sourceUrl: String,
    val edition: String,
    /** Sections are numbered I, II, III … in the official text. */
    val romanSections: Boolean = false,
    /** Printed labels of sections that are not plain numbers: appendices «Д1» … «Д5» of the ПСВВШУ. */
    val sectionLabels: Map<String, String> = emptyMap(),
    /** What a part of the book is called: «Розділ», in our own guide «Глава». */
    val unit: String = "Розділ",
    /** Our own guide, not a text of the rules: no point numbers «§», no view «Пункти», no part in the course. */
    val guide: Boolean = false,
    val sections: List<PdrSection>,
) {
    fun sectionNumber(n: Int): String = sectionLabels[n.toString()] ?: if (romanSections) roman(n) else n.toString()
}

private fun roman(n: Int): String {
    val values = listOf(10 to "X", 9 to "IX", 5 to "V", 4 to "IV", 1 to "I")
    var rest = n
    return buildString { values.forEach { (v, s) -> while (rest >= v) { append(s); rest -= v } } }
}

@Serializable
internal data class PdrSection(
    val n: Int,
    val title: String,
    /** What is inside, for the contents of the guide. */
    val summary: String = "",
    val intro: List<PdrBlock> = emptyList(),
    val footnote: List<PdrBlock> = emptyList(),
    val points: List<PdrPoint>,
) {
    /** Real points (not group notes), for counters such as «16 пунктів». */
    val pointCount: Int get() = points.count { !it.note }
}

@Serializable
internal data class PdrPoint(
    /** Point number as printed: «16.11», «31.4.2»; in sections 33/34 the sign or marking code. */
    val n: String,
    /** Sub-heading printed before this point («Регульовані перехрестя», «3. Заборонні знаки»). */
    val heading: String? = null,
    val headingIntro: List<PdrBlock> = emptyList(),
    /** Sections 33/34: all codes the item covers, e.g. «1.4.1-1.4.7». */
    val codes: String? = null,
    /** A general note of a sign group («3.1-3.8, 3.11 не поширюються …»), not a new item. */
    val note: Boolean = false,
    /** The rules mark this point as deleted («виключено»). */
    val excluded: Boolean = false,
    /** The point names motorcycles or mopeds: highlighted in the motorcyclist's view. */
    val moto: Boolean = false,
    val blocks: List<PdrBlock>,
) {
    val label: String get() = codes ?: n
}

/**
 * t = "p" paragraph, "li" lettered/numbered sub-item, "note" примітка, "table" rows of cells,
 * "img" a picture of the official document ([src] asset path, [w]×[h] px, [text] its words for TalkBack).
 * Only in the guide: "step" an item with the number [mark] of the picture and a bold [head], "warn" a warning, "tip" practical advice, "law" a
 * quote of the rules ([mark] is the point), "live" a 3D scene ([src] its id, [mark] the caption, [text] what it shows),
 * "grid" a table whose first row is the header.
 */
@Serializable
internal data class PdrBlock(
    val t: String,
    val text: String = "",
    val mark: String? = null,
    val head: String = "",
    val rows: List<List<String>> = emptyList(),
    val src: String? = null,
    val w: Int = 0,
    val h: Int = 0,
) {
    val length: Int get() = text.length + rows.sumOf { r -> r.sumOf { it.length } }
}

internal object PdrText {
    /**
     * Book keys: «pdr» — ПДР (assets/pdr/pdr.json), «boat» — rules for small vessels (assets/pdr/boat.json),
     * «psvv» — Правила судноплавства на внутрішніх водних шляхах України (assets/pdr/psvv.json),
     * «osnovy» — our own guide «Основи керування ТЗ» (assets/pdr/osnovy.json, from tools/content/osnovy.py),
     * «sudno» — its counterpart for skippers «Основи судноводіння» (assets/pdr/sudno.json, from tools/content/sudno.py).
     */
    const val PDR = "pdr"
    const val BOAT = "boat"
    const val PSVV = "psvv"
    const val GUIDE = "osnovy"
    const val BOAT_GUIDE = "sudno"

    /** Our own text, not a book of the rules. */
    fun isGuide(key: String) = key == GUIDE || key == BOAT_GUIDE

    private val json = Json { ignoreUnknownKeys = true }

    private val cache = java.util.concurrent.ConcurrentHashMap<String, PdrBook>()

    suspend fun load(context: Context, key: String = PDR): PdrBook = cache[key] ?: withContext(Dispatchers.IO) {
        context.assets.open("pdr/$key.json").bufferedReader().use { json.decodeFromString(PdrBook.serializer(), it.readText()) }
            .also { cache[key] = it }
    }
}

// ---- Links from section 33 to the sign catalogue -------------------------------------------

private val CODE = Regex("""\d{1,2}\.\d{1,2}(?:\.\d{1,2})?""")
private val RANGE = Regex("""^(\d{1,2}\.\d{1,2}(?:\.\d{1,2})?)\s*[-–]\s*(\d{1,2}\.\d{1,2}(?:\.\d{1,2})?)$""")

/** «1.4.1-1.4.7» → 1.4.1 … 1.4.7; «5.82.1 і 5.83.1» → both; «3.1, 3.2» → both. */
internal fun expandCodes(codes: String): List<String> = codes.split(',', 'і').map { it.trim() }.filter { it.isNotEmpty() }.flatMap { part ->
    val m = RANGE.matchEntire(part)
    if (m == null) {
        CODE.findAll(part).map { it.value }.toList()
    } else {
        val (a, b) = m.destructured
        val pa = a.split('.')
        val pb = b.split('.')
        if (pa.dropLast(1) == pb.dropLast(1)) {
            (pa.last().toInt()..pb.last().toInt()).map { (pa.dropLast(1) + it.toString()).joinToString(".") }
        } else {
            listOf(a, b)
        }
    }
}

/** The sign name the rules print in quotes: «Небезпечний поворот праворуч». */
internal val PdrPoint.officialName: String?
    get() = blocks.firstOrNull()?.text?.let { Regex("«([^»]+)»").find(it)?.groupValues?.get(1) }

private fun String.key() = lowercase().replace(Regex("[^а-яіїєґ]"), "").take(8)

/**
 * Catalogue signs drawn for a section-33 item. A sign is linked only when the catalogue
 * name agrees with the official one, so a stale number never opens the wrong sign.
 */
internal fun PdrPoint.linkedSigns(): List<RoadSignInfo> {
    if (note) return emptyList()
    val name = officialName?.key()
    return expandCodes(codes ?: n).mapNotNull { SignCatalog.byCode(it) }
        .filter { name == null || it.name.key() == name }
}

/** Markings drawn for a section-34 item: all the codes it covers («2.1.1-2.1.6» → six pictures). */
internal fun PdrPoint.markingCodes(): List<String> =
    if (note || excluded) emptyList() else expandCodes(codes ?: n).flatMap { com.znaky.core.art.Markings.variants(it) }
