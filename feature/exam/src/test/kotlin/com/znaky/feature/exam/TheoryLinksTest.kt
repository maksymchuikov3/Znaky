package com.znaky.feature.exam

import com.znaky.core.designsystem.component.RuleQuote
import com.znaky.core.designsystem.component.RuleTarget
import com.znaky.core.designsystem.component.ruleMarks
import com.znaky.core.designsystem.component.ruleQuotes
import com.znaky.core.designsystem.component.ruleTarget
import com.znaky.core.designsystem.component.sourceUrl
import com.znaky.core.model.Answer
import com.znaky.core.model.ExamBlock
import com.znaky.core.model.Question
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class TheoryLinksTest {
    private fun q(topic: String) = Question(
        id = "o-1-1", topicId = topic, block = ExamBlock.values().first(), text = "Питання",
        answers = listOf(Answer("a", "Так"), Answer("b", "Ні")), correctAnswerId = "b",
    )

    @Test fun quoteHasItsNameTextAndPoint() {
        val rules = mapOf("9.4" to "Подавання попереджувального сигналу не дає водієві переваги.", "Знак 3.2" to "3.2 «Рух заборонено».")
        assertEquals(
            listOf(
                RuleQuote("ПДР п. 9.4", rules.getValue("9.4"), RuleTarget(9, "9.4")),
                RuleQuote("ПДР розділ 33 · Знак 3.2", rules.getValue("Знак 3.2"), RuleTarget(33, "3.2")),
            ),
            ruleQuotes(listOf("9.4", "Знак 3.2"), rules),
        )
    }

    @Test fun referenceWithoutTextIsNotShown() {
        assertTrue(ruleQuotes(listOf("8.3"), emptyMap()).isEmpty())
        assertTrue(ruleQuotes(emptyList(), mapOf("8.3" to "Сигнали регулювальника")).isEmpty())
    }

    @Test fun partsOfAPointOpenThatPoint() {
        assertEquals(RuleTarget(2, "2.10"), ruleTarget("2.10 ґ)"))
        assertEquals(RuleTarget(16, "16.12"), ruleTarget("16.12 абз. 3"))
        assertEquals(RuleTarget(12, "12.10"), ruleTarget("12.10-1"))
        assertEquals(RuleTarget(1, "1.10"), ruleTarget("1.10 «мопед»"))
        assertEquals(RuleTarget(31, "31.4.7"), ruleTarget("31.4.7 є)"))
    }

    @Test fun signsAndMarkingsOpenTheirSections() {
        assertEquals(RuleTarget(33, "5.11"), ruleTarget("Знак 5.11 абз. 2"))
        assertEquals(RuleTarget(34, "1.12"), ruleTarget("Розмітка 1.12"))
        // General paragraphs are printed under the last sign of the group.
        assertEquals(RuleTarget(33, "3.45"), ruleTarget("33.3 (бік дороги)"))
        assertEquals(RuleTarget(34, "1.40"), ruleTarget("34.1 (лінія 1.2)"))
    }

    @Test fun skipperClausesOpenTheirBooks() {
        assertEquals(RuleTarget(6, "6.4.1", "psvv"), ruleTarget("Правила судноплавства п. 6.4.1"))
        assertEquals(RuleTarget(3, "3.30.1", "psvv"), ruleTarget("Правила судноплавства п. 3.30.1 г) е)"))
        assertEquals(RuleTarget(9, "1.4.2", "psvv"), ruleTarget("Правила судноплавства Д1 п. 1.4.2"))
        assertEquals(RuleTarget(12, "А.5", "psvv"), ruleTarget("Правила судноплавства Д4 А.5"))
        assertEquals(RuleTarget(13, "03", "psvv", 19), ruleTarget("Правила судноплавства Д5 табл. 3 03"))
        assertEquals(RuleTarget(2, "8", "boat"), ruleTarget("Типова форма розд. II п. 8 абз. 1"))
    }

    /** Every clause of the skipper questions stands in its book where the link leads. */
    @Test fun everySkipperClauseHasItsPlace() {
        val json = Json { ignoreUnknownKeys = true }
        fun read(path: String) = json.parseToJsonElement(File(path).readText()).jsonObject
        val books = listOf("boat", "psvv").associateWith { read("../learn/src/main/assets/pdr/$it.json").getValue("sections").jsonArray }
        val refs = read("../../core/data/src/main/assets/content/questions.json").getValue("rules").jsonObject.keys
            .filter { it.startsWith("Правила судноплавства") || it.startsWith("Типова форма") }
        assertTrue(refs.size >= 81)
        refs.forEach { ref ->
            val target = ruleTarget(ref)!!
            val section = books.getValue(target.book).first { it.jsonObject.getValue("n").jsonPrimitive.int == target.section }
            val points = section.jsonObject.getValue("points").jsonArray.map { it.jsonObject["n"]?.jsonPrimitive?.contentOrNull }
            assertTrue("$ref: $target", if (target.index >= 0) points[target.index] == target.point else target.point in points)
        }
    }

    @Test fun otherDocumentsOpenTheirOfficialPage() {
        val ref = "КУпАП · ст. 263 ч. 1"
        assertEquals(
            listOf(RuleQuote(ref, "Текст", null, "https://zakon.rada.gov.ua/laws/show/8073-10")),
            ruleQuotes(listOf(ref), mapOf(ref to "Текст")),
        )
        assertNull(sourceUrl("2.10 ґ)"))
        // Every document quoted in the content pack has its page here.
        val documents = Regex("\"name\": \"(.+?)\".*?\"url\": \"(.+?)\"", RegexOption.DOT_MATCHES_ALL)
            .findAll(File("../../tools/content/other_docs.json").readText()).map { it.groupValues[1] to it.groupValues[2] }.toList()
        assertTrue(documents.size >= 13)
        documents.forEach { (name, url) -> assertEquals(url, sourceUrl("$name · п. 1")) }
    }

    @Test fun questionWithoutPointLinksToItsSection() {
        assertEquals(
            SectionLink("Розділ 9 · Попереджувальні сигнали", 9),
            sectionLink(q("tr-09"), mapOf("tr-09" to "Попереджувальні сигнали")),
        )
        assertEquals(33, sectionLink(q("tr-33-3"), emptyMap())?.section)
        assertNull(sectionLink(q("fa-37"), emptyMap()))
        assertNull(sectionLink(q("rs-35"), emptyMap()))
    }

    /** Bold words are a selection from the clause, never a rewording of it. */
    @Test fun markedWordsAreInTheirClausesWordForWord() {
        val json = File("../../core/data/src/main/assets/content/questions.json").readText()
        val marks = ruleMarks()
        assertTrue(marks.size >= 50)
        marks.forEach { (ref, phrases) ->
            val key = "\"$ref\":\""
            assertTrue("no clause $ref", key in json)
            val clause = json.substringAfter(key).substringBefore("\",\"")
            phrases.forEach { phrase -> assertTrue("$ref: $phrase", clause.split(" … ").any { phrase in it }) }
        }
    }

    @Test fun mistakesAreGroupedByTheClauseTheyShare() {
        val data = ReviewData(rules = mapOf("16.11" to "a", "16.12" to "b", "9.4" to "c"), topicTitles = mapOf("cat-b-45" to "Будова автомобіля"))
        val mistakes = listOf(
            q("tr-16").copy(id = "1", ruleRefs = listOf("16.12", "16.11")),
            q("tr-16").copy(id = "2", ruleRefs = listOf("16.11")),
            q("cat-b-45").copy(id = "3"),
        )
        assertEquals(listOf("ПДР п. 16.11" to 2, "Будова автомобіля" to 1), mistakeTopics(mistakes, data))
        assertEquals("Сьогодні", dueLabel(10, 10))
        assertEquals("Завтра", dueLabel(11, 10))
        assertEquals("Через 3 дні", dueLabel(13, 10))
    }
}
