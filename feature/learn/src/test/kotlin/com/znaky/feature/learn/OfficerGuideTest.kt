package com.znaky.feature.learn

import java.io.File
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The officer's cards: every one quotes the ПДР and every group has cards. */
class OfficerGuideTest {
    private val book = Json { ignoreUnknownKeys = true }
        .decodeFromString(PdrBook.serializer(), File("src/main/assets/pdr/pdr.json").readText())

    @Test fun everyCardHasItsOfficialText() {
        OfficerGuide.signals.forEach { s ->
            assertTrue(s.id, s.clauses.isNotEmpty())
            s.clauses.forEach { c -> assertEquals("${s.id} ${c.n}", c.starts.size, c.find(book).size) }
        }
    }

    @Test fun everyParagraphOfPoint88IsShown() {
        val shown = OfficerGuide.signals.flatMap { it.clauses }.filter { it.n == "8.8" }.flatMap { it.find(book) }.toSet()
        val all = book.sections.first { it.n == 8 }.points.first { it.n == "8.8" }.blocks.drop(1)
        assertEquals(all.toSet(), shown)
    }

    @Test fun idsAreUniqueAndGroupsAreFilled() {
        assertEquals(OfficerGuide.signals.size, OfficerGuide.signals.map { it.id }.toSet().size)
        OfficerGuide.groups.forEach { assertTrue(it.id, OfficerGuide.inGroup(it.id).size >= 2) }
        assertEquals(OfficerGuide.signals.size, OfficerGuide.groups.sumOf { OfficerGuide.inGroup(it.id).size })
    }
}
