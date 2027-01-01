package com.znaky.feature.learn

import com.znaky.core.art.Markings
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Road markings of section 34: every marking has a picture, a card and its official text. */
class MarkingCatalogTest {
    private val json = Json { ignoreUnknownKeys = true }
    private val points = json.decodeFromString(PdrBook.serializer(), File("src/main/assets/pdr/pdr.json").readText())
        .sections.first { it.n == 34 }.points

    @Test fun catalogueHasEveryMarking() {
        assertEquals(67, Markings.numbers.size)
        assertEquals(Markings.numbers, MarkingCatalog.items.map { it.code })
    }

    @Test fun everyMarkingHasItsOfficialText() {
        Markings.numbers.forEach { assertNotNull(it, MarkingCatalog.officialPoint(points, it)) }
        listOf("1.16.2", "1.16.3").forEach { code ->
            assertTrue(code, MarkingCatalog.officialPoint(points, code)!!.blocks.first().text.contains("$code - "))
        }
        assertEquals("2.5", MarkingCatalog.officialPoint(points, "2.5.2")!!.n)
    }

    @Test fun theoryShowsEveryMarking() {
        assertEquals(Markings.numbers.toSet(), points.flatMap { it.markingCodes() }.toSet())
        assertEquals(6, points.first { it.n == "2.1.1" }.markingCodes().size)
    }
}
