package com.znaky.feature.car

import androidx.compose.ui.graphics.Color
import com.znaky.core.designsystem.theme.SystemBarsState
import com.znaky.core.designsystem.theme.needsLightIcons
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class SectionContentTest {
    private val json = Json { ignoreUnknownKeys = true }
    private val assets = File("src/main/assets")
    private val lessons = json.decodeFromString(OverviewBook.serializer(), File(assets, "overview/overview.json").readText()).lessons
    private val blocks = parseBlocks(File(assets, "anatomy/blocks.json").readText())
    private val viewer = parseAnatomy(File(assets, "anatomy/parts.json").readText())

    @Test
    fun everyPartOfTheModelLeadsToItsPage() {
        assertEquals(blocks.vehicles.keys, viewer.kinds.keys.map(::vehicleOf).toSet())
        viewer.kinds.forEach { (kind, k) ->
            assertEquals(kind, anatomyKind(vehicleOf(kind)))
            k.parts.forEach { part ->
                assertTrue(part, viewer.parts.getValue(part).about.isNotBlank())
                assertTrue("$kind $part", blocks.topicOf(kind, part) != null)
            }
        }
    }

    /** Nothing learned in the earlier versions of the section is lost: systems, step-by-step topics, parts and merged topics. */
    @Test
    fun oldProgressCountsInTheNewTopics() {
        val also = blocks.topics.values.flatMap { it.also }.toSet()
        val systems = (
            "car-0-0 car-1-0 car-2-0 car-3-0 car-4-0 car-5-0 car-6-0 car-7-0 car-0-1 car-1-1 car-2-1 car-3-1 car-4-1 " +
            "car-0-2 car-1-2 car-2-2 car-3-2 car-0-3 car-1-3 car-2-3 car-3-3 car-0-4 car-1-4 car-2-4 car-3-4 car-4-4 " +
            "car-0-5 car-1-5 car-2-5 car-3-5 ev-0-0 ev-1-0 ev-2-0 ev-3-0 ev-0-1 ev-1-1 ev-2-1 ev-3-1 moto-0-0 moto-1-0 " +
            "moto-2-0 moto-0-1 moto-1-1 moto-2-1 moto-0-2 moto-1-2 moto-2-2 moto-0-3 moto-1-3 boat-0-0 boat-1-0 boat-2-0 " +
            "boat-0-1 boat-1-1 boat-2-1 boat-3-1 boat-4-1"
            ).split(" ")
        assertEquals(emptyList<String>(), (systems + "topic:brakes" + "topic:regen").filter { it !in also })
        assertEquals(setOf(topicKey("dyskovi"), topicKey("abs")), blocks.inherited(setOf("topic:brakes"), emptySet()))
        assertEquals(setOf(topicKey("mkpp")), blocks.inherited(emptySet(), setOf("ice.gearbox", "ice.unknown")))
        assertEquals(setOf(topicKey("dvyhun")), blocks.inherited(setOf("topic:kolinval"), emptySet()))
        assertTrue(blocks.inherited(emptySet(), emptySet()).isEmpty())
    }

    @Test
    fun continueFollowsTheProgress() {
        val first = blocks.topicsOf("car")
        assertEquals(first[0], blocks.next("car", emptySet())?.second)
        assertEquals("halma" to "esp", blocks.next("car", emptySet(), topicKey("esp"))?.let { it.first.id to it.second })
        assertEquals("a finished topic is not offered again", first[0], blocks.next("car", setOf(topicKey("esp")), topicKey("esp"))?.second)
        assertEquals("a topic of another vehicle", blocks.topicsOf("moto")[0], blocks.next("moto", emptySet(), topicKey("esp"))?.second)
        assertNull(blocks.next("car", first.map(::topicKey).toSet()))
    }

    @Test
    fun searchStartsWithTheNames() {
        assertEquals("esp", blocks.search("car", " esp ").first().second)
        assertEquals("khodova", blocks.search("car", "амортизатор").first().second)
        assertTrue(blocks.search("car", "гальм").size > 7)
        assertTrue(blocks.search("car", "  ").isEmpty() && blocks.search("car", "ґґґ").isEmpty())
    }

    /** The cards of the skipper lessons are clauses of the two books, and every link leads to its point. */
    @Test
    fun boatLessonsAreTheRulesWordForWord() {
        fun norm(s: String) = s.replace(Regex("""\s+"""), " ").trim()
        val course = parseWaterCourse(File(assets, "courses/boat.json").readText())
        assertEquals(8, course.lessons.size)
        assertEquals(41, course.lessons.sumOf { it.cards.size })
        assertEquals(8, course.lessons.distinctBy { it.id }.size)
        val books = listOf("boat", "psvv").associateWith { id ->
            json.parseToJsonElement(File("../learn/src/main/assets/pdr/$id.json").readText()).jsonObject.getValue("sections").jsonArray.map { it.jsonObject }
        }
        course.lessons.flatMap { it.cards }.flatMap { it.quotes }.forEach { quote ->
            val section = books.getValue(quote.book).first { it.getValue("n").jsonPrimitive.content == "${quote.section}" }
            val points = section.getValue("points").jsonArray.map { it.jsonObject }.filter { it["n"]?.jsonPrimitive?.content == quote.point }
            assertTrue(quote.label, points.isNotEmpty())
            val official = norm(
                points.flatMap { it.getValue("blocks").jsonArray }
                    .joinToString(" ") { b -> listOf("mark", "text").mapNotNull { b.jsonObject[it]?.jsonPrimitive?.content }.joinToString(" ") },
            )
            quote.text.filter { it != "…" }.forEach { assertTrue("${quote.label}: $it", norm(it) in official) }
        }
    }

    @Test
    fun barIconsFollowTheScreenOnTop() {
        assertTrue(DarkLook.stage.needsLightIcons())
        assertFalse(LightLook.stage.needsLightIcons())
        val bars = SystemBarsState()
        val theme = Color.White
        val viewer = Any()
        val next = Any()
        bars.show(viewer, DarkLook.stage)
        assertTrue(bars.background(theme).needsLightIcons())
        // The next screen appears before the previous one is gone.
        bars.show(next, LightLook.stage)
        bars.leave(viewer)
        assertEquals(LightLook.stage, bars.background(theme))
        bars.leave(next)
        assertEquals(theme, bars.background(theme))
    }

    @Test
    fun everyBlockLeadsToTopicsWithALiveSceneAndOfficialClauses() {
        val bundle = File(assets, "glossary3d/scenes.js").readText()
        val pdr = File("../learn/src/main/assets/pdr/pdr.json").readText()
        fun picture(id: String) {
            assertTrue("$id: run web3d/glossary/build.sh", Regex("\\b$id\\b").containsMatchIn(bundle))
            assertTrue(id, listOf("L", "D").all { File(assets, "glossary/${id}_$it.webp").exists() })
        }
        blocks.vehicles.forEach { (vehicle, ids) -> assertEquals(ids, blocks.of(vehicle).map { it.id }) }
        blocks.blocks.values.forEach { b ->
            picture(b.pic)
            assertTrue(b.id, b.topics.isNotEmpty() && b.topics.all { it in blocks.topics })
        }
        blocks.topics.forEach { (id, t) ->
            assertTrue(id, t.pages.first().lesson == null)
            assertTrue(id, t.pages.size == 1 || t.pages.all { it.label.isNotBlank() } && t.pages.distinctBy { it.label }.size == t.pages.size)
            t.quiz?.let { q -> assertTrue(id, q.options.size == 3 && q.options.distinct().size == 3 && q.shuffled.toSet() == q.options.toSet()) }
            t.pages.forEach { p ->
                if (p.lesson != null) assertTrue(id, p.lesson in lessons)
                else {
                    picture(p.pic)
                    assertTrue(id, p.about.isNotBlank() && p.how.isNotEmpty() && p.signs.isNotEmpty())
                }
                val quotes = blocks.quotes(p)
                assertEquals(id, p.refs.size, quotes.size)
                assertTrue(id, quotes.all { it.target != null })
            }
        }
        assertEquals("no animation is lost", lessons.keys - "i4", blocks.topics.values.flatMap { it.pages }.mapNotNull { it.lesson }.toSet())
        // Every piece of a quoted clause stands in the Rules word for word.
        blocks.rules.forEach { (ref, text) ->
            text.split(" … ", "\n").map { it.replace(Regex("^(\\S\\)|-) "), "") }.flatMap { if (ref == "31.4.2 а)") it.split(" - ") else listOf(it) }
                .forEach { assertTrue("$ref: $it", json.encodeToString(kotlinx.serialization.serializer<String>(), it).trim('"') in pdr) }
        }
    }
}
