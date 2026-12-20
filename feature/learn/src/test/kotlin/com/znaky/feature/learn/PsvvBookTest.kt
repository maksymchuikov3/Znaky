package com.znaky.feature.learn

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** The ПСВВШУ book (assets/pdr/psvv.json, made by tools/content/psvv_parse.py and psvv_figs.py). */
class PsvvBookTest {
    private val assets = File("src/main/assets")
    private val book = Json { ignoreUnknownKeys = true }.decodeFromString(PdrBook.serializer(), File(assets, "pdr/psvv.json").readText())

    @Test fun eightSectionsAndFiveAppendices() {
        assertEquals((1..13).toList(), book.sections.map { it.n })
        assertEquals("8", book.sectionNumber(8))
        assertEquals(listOf("Д1", "Д2", "Д3", "Д4", "Д5"), (9..13).map { book.sectionNumber(it) })
        assertEquals("Правила судноплавства", book.sections[5].title)
    }

    @Test fun definitionsComeFirstWordForWord() {
        val p = book.sections[0].points[0]
        assertEquals("1.1", p.n)
        assertEquals("Визначення термінів", p.heading)
        assertTrue(p.blocks.any { it.text.startsWith("мале судно - будь-яке судно, крім судна риболовного") })
    }

    @Test fun everyPictureIsShippedWithItsSize() {
        val pics = book.sections.flatMap { s -> s.points.flatMap { it.blocks } }.filter { it.t == "img" }
        assertTrue(pics.size > 100)
        pics.forEach { b ->
            assertTrue(b.src.orEmpty(), File(assets, b.src.orEmpty()).isFile)
            assertTrue(b.src.orEmpty(), b.w > 0 && b.h > 0)
        }
        // Signal figures of appendix 1 are numbered as printed.
        assertTrue(book.sections[8].points.any { it.n == "Рис. 73" })
    }
}
