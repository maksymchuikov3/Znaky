package com.znaky.core.data

import com.znaky.core.data.content.ContentPack
import com.znaky.core.data.content.ContentPackValidator
import com.znaky.core.data.content.toSources
import com.znaky.core.domain.exam.ExamRules
import com.znaky.core.model.LicenseCategory
import com.znaky.core.model.dotted
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Guards the bundled content: CI fails if questions.json is broken. */
class BundledContentTest {
    private val pack: ContentPack = Json.decodeFromString(
        ContentPack.serializer(),
        File("src/main/assets/content/questions.json").readText(),
    )

    @Test
    fun `bundled content is valid`() {
        assertEquals(emptyList<String>(), ContentPackValidator.validate(pack))
    }

    @Test
    fun `every cited clause has its text and a key without a comma`() {
        // The explanation card quotes the clause word for word; a question without one shows no card.
        val bad = pack.questions.flatMap { q -> q.ruleRefs.filter { ',' in it || pack.rules[it].isNullOrBlank() }.map { "${q.id}: $it" } }
        assertEquals(emptyList<String>(), bad)
    }

    @Test
    fun `every question of the ПДР sections cites a clause`() {
        // Maks: an explanation with a reference everywhere. The exception waits for his decision (doubtful picture).
        val doubtful = setOf("o-14-52")
        val bad = pack.questions
            .filter { q -> Regex("""tr-(\d+).*""").matchEntire(q.topicId)?.groupValues?.get(1)?.toInt()?.let { it <= 34 } == true }
            .filter { it.ruleRefs.isEmpty() && it.id !in doubtful }
        assertEquals(emptyList<String>(), bad.map { it.id })
    }

    @Test
    fun `cited clauses are word for word from the official texts`() {
        fun norm(s: String) = s.replace(Regex("""\s+"""), " ").trim()
        // The Rules of the road and the two books of the skipper course.
        val sections = listOf("pdr", "boat", "psvv").flatMap {
            Json.parseToJsonElement(File("../../feature/learn/src/main/assets/pdr/$it.json").readText()).jsonObject.getValue("sections").jsonArray
        }
        val official = norm(
            sections.flatMap { it.jsonObject.getValue("points").jsonArray }.flatMap { it.jsonObject.getValue("blocks").jsonArray }
                .joinToString(" ") { b ->
                    listOf("mark", "text").mapNotNull { b.jsonObject[it]?.jsonPrimitive?.contentOrNull }.joinToString(" ")
                },
        )
        // Clauses of the other official documents (first aid, КУпАП…): tools/content/other_docs.json.
        val other = Json.parseToJsonElement(File("../../tools/content/other_docs.json").readText()).jsonObject.getValue("rules").jsonObject
        val (fromOther, cited) = pack.questions.flatMapTo(HashSet()) { it.ruleRefs }.partition { it in other }
        assertEquals(emptyList<String>(), fromOther.filter { pack.rules[it] != other.getValue(it).jsonPrimitive.content })
        // Rows of the size table (22.5 а)) are checked by tools/content/manual_refs.py.
        val bad = cited.filterNot { it.startsWith("22.5 а) (") }
            .filter { key -> pack.rules.getValue(key).split(" … ").any { norm(it) !in official } }
        assertEquals(emptyList<String>(), bad)
    }

    @Test
    fun `first aid questions cite a clause`() {
        // Order № 441 has no clause for these answers, so they show no explanation.
        val noClause = listOf(2, 10, 20, 22, 23, 26, 28, 29, 31, 32, 33).map { "o-37-$it" }
        val bad = pack.questions.filter { it.id.startsWith("o-37-") && it.ruleRefs.isEmpty() }.map { it.id }
        assertEquals(noClause, bad)
    }

    @Test
    fun `only expert-checked explanations are bundled`() {
        val checked = File("../../tools/content/explanations.txt").readLines()
            .mapNotNull { Regex("""@ (\S+) перевірено: .+""").matchEntire(it)?.groupValues?.get(1) }
        assertEquals(checked.sorted(), pack.questions.filter { it.explanation != null }.map { it.id }.sorted())
    }

    @Test
    fun `sources name the documents the app ships`() {
        val s = pack.toSources()!!
        assertEquals("Наказ ГСЦ МВС № 225", s.bank.title)
        assertEquals(2332, s.questions)
        assertEquals(1762, s.questionsByCategory[LicenseCategory.B])
        assertEquals(92, s.questionsByCategory[LicenseCategory.BOAT])
        // The dates of the texts are not typed by hand: they have to be the ones in the texts themselves.
        val pdr = Json.parseToJsonElement(File("../../feature/learn/src/main/assets/pdr/pdr.json").readText()).jsonObject
        assertTrue(s.rules.date.dotted() in pdr.getValue("source").jsonPrimitive.content)
        assertTrue("${s.rules.change} від ${s.rules.changeDate!!.dotted()}" in pdr.getValue("edition").jsonPrimitive.content)
        // Every other document quoted in explanations is listed.
        val quoted = pack.rules.keys.filter { " · " in it }.map { it.substringBefore(" · ") }.toSet()
        assertEquals(emptySet<String>(), quoted - s.documents.map { it.name }.toSet())
        // No check can be dated before the document it is about.
        assertTrue(s.bank.checked!! >= s.bank.date && s.rules.checked!! >= s.rules.changeDate!!)
    }

    @Test
    fun `no question id ever disappears`() {
        // Progress is kept by id: a renumbered or lost question loses its answers. New ids go to question-ids.txt.
        val known = javaClass.getResource("/question-ids.txt")!!.readText().trim().lines().flatMap { line ->
            val (section, ranges) = line.split(" ", limit = 2)
            ranges.split(" ").flatMap { r -> r.substringBefore("-").toInt().rangeTo(r.substringAfter("-").toInt()).map { "o-$section-$it" } }
        }
        assertEquals(2332 + 92, known.size)
        assertEquals(emptySet<String>(), known.toSet() - pack.questions.map { it.id }.toSet())
    }

    @Test
    fun `answers have no full stop at the end`() {
        val kept = listOf(" ін.", " д.", "т.д.", "т.п.", "...")
        val bad = pack.questions.flatMap { q -> q.answers.filter { it.text.endsWith(".") && kept.none { k -> it.text.endsWith(k) } }.map { q.id } }
        assertEquals(emptyList<String>(), bad)
    }

    @Test
    fun `quotes are closed as in the official text`() {
        // Dropping the final full stop must not take the closing » with it («Головна дорога» → «Головна дорога).
        // Printed so in the list of questions for skippers: «Класифікаційне товариство «Регістр судноплавства України».
        val nested = setOf("o-w-60", "o-w-62")
        val bad = pack.questions.filter { q ->
            q.id !in nested &&
            (listOf(q.text) + q.answers.map { it.text }).any { t -> t.count { it == '«' } != t.count { it == '»' } }
        }.map { it.id }
        assertEquals(emptyList<String>(), bad)
    }

    @Test
    fun `category B has enough questions for a full ticket`() {
        val forB = pack.questions.count { "B" in it.categories }
        assertTrue("Only $forB questions for B", forB >= ExamRules.Default.questionCount)
    }

    @Test
    fun `only official questions are bundled`() {
        pack.questions.forEach { assertTrue("${it.id} is not official", it.id.startsWith("o-")) }
    }

    @Test
    fun `moto learners have enough official questions for a full ticket`() {
        for (category in listOf("A", "A1")) {
            val n = pack.questions.count { category in it.categories }
            assertTrue("Only $n questions for $category", n >= ExamRules.Default.questionCount)
        }
    }

    @Test
    fun `the whole official bank is bundled with its pictures`() {
        val official = pack.questions.filter { !it.id.startsWith("o-w-") }
        assertEquals(2332, official.size)
        val pictures = official.mapNotNull { it.image }
        assertEquals(1166, pictures.size)
        pictures.forEach { assertTrue("missing $it", File("src/main/assets/$it").exists()) }
    }

    @Test
    fun `skippers get only questions proven by a clause`() {
        val boat = pack.questions.filter { "BOAT" in it.categories }
        assertEquals(92, boat.size)
        assertEquals(boat.map { it.id }, pack.questions.filter { it.id.startsWith("o-w-") }.map { it.id })
        assertTrue(boat.all { it.ruleRefs.isNotEmpty() && it.answers.size == 3 && it.categories == listOf("BOAT") && it.topicId.startsWith("bt-") })
        assertTrue(boat.size >= ExamRules.Boat.questionCount)
        val pictures = boat.mapNotNull { it.image }
        assertEquals(13, pictures.size)
        pictures.forEach { assertTrue("missing $it", File("src/main/assets/$it").exists()) }
    }

    @Test
    fun `category B gets every block of the exam from the official bank`() {
        val topics = pack.topics.associateBy { it.id }
        val blocks = pack.questions.filter { it.id.startsWith("o-") && "B" in it.categories }.groupingBy { topics.getValue(it.topicId).block }.eachCount()
        ExamRules.Default.blockDistribution.forEach { (block, n) -> assertTrue("$block: ${blocks[block.name]}", (blocks[block.name] ?: 0) >= n) }
    }
}
