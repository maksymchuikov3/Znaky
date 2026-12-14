package com.znaky.core.data

import com.znaky.core.data.content.ContentPack
import com.znaky.core.data.content.ContentPackValidator
import com.znaky.core.domain.exam.ExamRules
import kotlinx.serialization.json.Json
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
    fun `answers have no full stop at the end`() {
        val kept = listOf(" ін.", " д.", "т.д.", "т.п.", "...")
        val bad = pack.questions.flatMap { q -> q.answers.filter { it.text.endsWith(".") && kept.none { k -> it.text.endsWith(k) } }.map { q.id } }
        assertEquals(emptyList<String>(), bad)
    }

    @Test
    fun `quotes are closed as in the official text`() {
        // Dropping the final full stop must not take the closing » with it («Головна дорога» → «Головна дорога).
        val bad = pack.questions.filter { q ->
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
        val official = pack.questions.filter { it.id.startsWith("o-") }
        assertEquals(2332, official.size)
        val pictures = official.mapNotNull { it.image }
        assertEquals(1166, pictures.size)
        pictures.forEach { assertTrue("missing $it", File("src/main/assets/$it").exists()) }
    }

    @Test
    fun `category B gets every block of the exam from the official bank`() {
        val topics = pack.topics.associateBy { it.id }
        val blocks = pack.questions.filter { it.id.startsWith("o-") && "B" in it.categories }.groupingBy { topics.getValue(it.topicId).block }.eachCount()
        ExamRules.Default.blockDistribution.forEach { (block, n) -> assertTrue("$block: ${blocks[block.name]}", (blocks[block.name] ?: 0) >= n) }
    }
}
