package com.znaky.feature.learn

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Theory illustrations (assets/pdr/ill/index.json): every caption says what the picture shows. */
class IllustrationCaptionsTest {
    private val index = Json.parseToJsonElement(File("src/main/assets/pdr/ill/index.json").readText()).jsonObject

    @Test fun everyPictureHasNumberAndDescription() {
        val captions = index.values.flatMap { it.jsonArray }.map { it.jsonObject.getValue("caption").jsonPrimitive.content }
        assertEquals(282, captions.size)
        assertEquals("two pictures share a number", captions.size, captions.map { it.substringBefore(" · ") }.toSet().size)
        captions.forEach { c ->
            val parts = c.split(" · ")
            assertEquals(c, 2, parts.size)
            assertTrue(c, parts[0].startsWith("Мал. "))
            assertTrue(c, parts[1].length in 8..90)
        }
    }

    @Test fun everyPictureIsInTheAppAndFollowsABlockOfItsPoint() {
        val json = Json { ignoreUnknownKeys = true }
        val index = json.decodeFromString<Map<String, List<PointIllustration>>>(File("src/main/assets/pdr/ill/index.json").readText())
        index.values.flatten().forEach { ill ->
            listOf("L", "D").forEach { t ->
                assertTrue(ill.file, File("src/main/assets/pdr/ill/${ill.file}_$t.webp").exists())
                if (ill.blink) assertTrue(ill.file, File("src/main/assets/pdr/ill/${ill.file}_${t}_off.webp").exists())
            }
        }
        // The signals of 8.7.3 stand under their own letters: the text is whole and in its order, every picture is shown once.
        val lights = index.getValue("8.7.3")
        val blocks = List(16) { PdrBlock(t = "p", text = "$it") }
        val parts = textWithPictures(blocks, lights)
        assertEquals(blocks, parts.flatMap { it.first })
        assertEquals(lights, parts.flatMap { it.second })
        assertEquals(listOf(blocks to emptyList<PointIllustration>()), textWithPictures(blocks, emptyList()))
    }
}
