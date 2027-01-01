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
    private val book = json.decodeFromString(OverviewBook.serializer(), File(assets, "overview/overview.json").readText())
    private val lessons = lessonsByKind(book)

    @Test
    fun everyVehicleHasItsReadyLessons() {
        assertEquals(setOf("ice", "ev", "moto", "boat"), lessons.keys)
        assertTrue(lessons.values.all { it.isNotEmpty() })
        assertEquals(listOf("brakes"), lessons.getValue("ice").mapNotNull { it.topic })
        assertEquals(listOf("brakes", "regen"), lessons.getValue("ev").mapNotNull { it.topic })
        // Lessons that used to be reached only from «Як влаштована машина».
        assertTrue(carTopics.keys.all { id -> lessons.values.any { all -> all.any { it.topic == id } } })
        lessons.values.forEach { all -> assertEquals(all.size, all.distinctBy { it.id }.size); assertEquals(all.size, all.distinctBy { it.title }.size) }
    }

    @Test
    fun continueFollowsTheProgress() {
        val all = lessons.getValue("ice")
        assertEquals(all[0], LessonShelf(lessons).next("ice"))
        assertEquals(all[2], LessonShelf(lessons, done = setOf(all[0].id), last = all[2].id).next("ice"))
        assertEquals("a finished lesson is not offered again", all[1], LessonShelf(lessons, done = setOf(all[0].id), last = all[0].id).next("ice"))
        assertEquals("the last lesson of another vehicle", lessons.getValue("moto")[0], LessonShelf(lessons, last = all[2].id).next("moto"))
        assertNull(LessonShelf(lessons, done = all.map { it.id }.toSet()).next("ice"))
    }

    @Test
    fun quotesAreTheRulesWordForWord() {
        val texts = json.parseToJsonElement(File("../learn/src/main/assets/pdr/pdr.json").readText()).jsonObject.getValue("sections").jsonArray
            .flatMap { it.jsonObject.getValue("points").jsonArray }
            .flatMap { it.jsonObject.getValue("blocks").jsonArray }
            .mapNotNull { it.jsonObject["text"]?.jsonPrimitive?.content }.toSet()
        val data = parseAnatomy(File(assets, "anatomy/parts.json").readText(), File(assets, "anatomy/rules.json").readText())
        val mark = Regex("^[а-яіїєґ]\\) ")
        data.rules.rules.forEach { (ref, text) ->
            text.split(" … ", "\n").forEach { assertTrue("$ref: $it", it in texts || it.replace(mark, "") in texts) }
        }
        data.rules.refs.forEach { (part, refs) ->
            assertTrue(part, part in data.parts && refs.all { it in data.rules.rules })
            assertTrue(part, data.quotes(part).isNotEmpty())
        }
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
    fun everyPointOfTheSchematicHasItsPartAndPicture() {
        val data = json.decodeFromString(AnatomyData.serializer(), File(assets, "anatomy/parts.json").readText())
        for (kind in data.kinds.keys) for (look in listOf("out", "xr", "sch")) {
            for (theme in listOf("light", "dark")) assertTrue(File(assets, "anatomy/schema/${kind}_${look}_$theme.webp").exists())
            for (b in parseBadges(File(assets, "anatomy/schema/${kind}_$look.json").readText())) {
                assertTrue("$kind $look ${b.id}", b.id in data.kinds.getValue(kind).parts)
                if (b.box.size == 4) assertTrue("$kind $look ${b.id}", File(assets, "anatomy/schema/parts/${kind}_${look}_${b.id}.webp").exists())
            }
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
        val blocks = parseBlocks(File(assets, "anatomy/blocks.json").readText())
        val bundle = File(assets, "glossary3d/scenes.js").readText()
        val pdr = File("../learn/src/main/assets/pdr/pdr.json").readText()
        fun picture(id: String) {
            assertTrue("$id: run web3d/glossary/build.sh", Regex("\\b$id\\b").containsMatchIn(bundle))
            assertTrue(id, listOf("L", "D").all { File(assets, "glossary/${id}_$it.webp").exists() })
        }
        assertEquals(book.vehicles.map { it.id }.toSet(), blocks.vehicles.keys)
        blocks.vehicles.forEach { (vehicle, ids) -> assertEquals(ids, blocks.of(vehicle).map { it.id }) }
        blocks.blocks.values.forEach { b ->
            picture(b.pic)
            assertTrue(b.id, b.pic in blocks.pics && b.topics.all { it in blocks.topics })
        }
        val systems = book.vehicles.flatMap { v -> v.groups.flatMap { it.systems } }.map { it.id }.toSet()
        blocks.topics.forEach { (id, t) ->
            picture(t.pic)
            assertTrue(id, t.lesson == null || t.lesson in systems)
            val quotes = blocks.quotes(t)
            assertEquals(id, t.refs.size, quotes.size)
            assertTrue(id, quotes.all { it.target != null })
        }
        // Every piece of a quoted clause stands in the Rules word for word.
        blocks.rules.forEach { (ref, text) ->
            text.split(" … ", "\n").map { it.replace(Regex("^(\\S\\)|-) "), "") }.flatMap { if (ref == "31.4.2 а)") it.split(" - ") else listOf(it) }
                .forEach { assertTrue("$ref: $it", json.encodeToString(kotlinx.serialization.serializer<String>(), it).trim('"') in pdr) }
        }
        val next = blocks.next("car", setOf(topicKey("kuzov")))
        assertEquals("kuzov" to "zony", next?.let { it.first.id to it.second })
    }
}
