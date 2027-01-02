package com.znaky.feature.learn

import java.io.File
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** «Основи керування ТЗ» and «Основи судноводіння»: our own text, so everything that looks like the rules must be the rules word for word. */
class GuideTest {
    private val json = Json { ignoreUnknownKeys = true }
    private fun load(key: String) = json.decodeFromString(PdrBook.serializer(), File("src/main/assets/pdr/$key.json").readText())
    private val guide = load(PdrText.GUIDE)
    private val boat = load(PdrText.BOAT_GUIDE)
    private val PdrBook.blocks get() = sections.flatMap { s -> s.intro + s.points.flatMap { it.blocks } }

    @Test
    fun chaptersWithNumberedThemes() {
        assertEquals((1..9).toList(), guide.sections.map { it.n })
        assertEquals((1..10).toList(), boat.sections.map { it.n })
        (guide.sections + boat.sections).forEach { s ->
            assertTrue(s.title, s.summary.isNotBlank())
            assertEquals((1..s.points.size).map { "${s.n}.$it" }, s.points.map { it.n })
            assertTrue(s.title, s.points.all { it.heading != null && it.isRead() })
        }
    }

    @Test
    fun quotesAreTheRulesWordForWord() {
        val rules = load(PdrText.PDR).sections.filter { it.n < 33 }.flatMap { it.points }.associateBy { it.n }
        val quotes = guide.blocks.filter { it.t == "law" }
        assertTrue(quotes.isNotEmpty())
        quotes.forEach { q ->
            val point = rules.getValue(q.mark!!.removePrefix("ПДР п. "))
            val lines = point.blocks.map { listOfNotNull(it.mark, it.text).joinToString(" ") }
            q.text.lines().forEach { part -> assertTrue("${q.mark}: $part", lines.any { part.removePrefix("… ").removeSuffix(" …") in it }) }
        }
    }

    /** The skipper's guide quotes two documents; the mark names the document, the section of the «Типова форма» and the point. */
    @Test
    fun theSkipperQuotesAreTheRulesWordForWord() {
        fun lines(p: PdrPoint) = p.blocks.map { listOfNotNull(it.mark, it.text).joinToString(" ") }
        val roman = listOf("I", "II", "III", "IV", "V", "VI", "VII")
        val rules = load(PdrText.PSVV).sections.filter { it.n <= 8 }.flatMap { it.points }.associate { "ПСВВШУ п. ${it.n}" to lines(it) } +
            load(PdrText.BOAT).sections.flatMap { s -> s.points.map { "Типова форма, розділ ${roman[s.n - 1]} п. ${it.n}" to lines(it) } }
        val quotes = boat.blocks.filter { it.t == "law" }
        assertTrue(quotes.size > 20)
        quotes.forEach { q ->
            val lines = rules.getValue(q.mark!!)
            q.text.lines().forEach { part -> assertTrue("${q.mark}: $part", lines.any { part.removePrefix("… ").removeSuffix(" …") in it }) }
        }
    }

    @Test
    fun everySceneIsInTheBundleAndHasStillPictures() = listOf(guide, boat).forEach { book ->
        val assets = File("../car/src/main/assets")
        val bundle = File(assets, "glossary3d/scenes.js").readText()
        val scenes = book.blocks.filter { it.t == "live" }
        assertEquals(scenes.indices.map { "Мал. ${it + 1}" }, scenes.map { it.mark!!.substringBefore(" ·") })
        scenes.forEach { b ->
            assertTrue("${b.src}: run web3d/glossary/build.sh", Regex("\\b${b.src}\\b").containsMatchIn(bundle))
            assertTrue("${b.src}", listOf("L", "D").all { File(assets, "glossary/${b.src}_$it.webp").exists() } && b.text.isNotBlank())
        }
    }
}
