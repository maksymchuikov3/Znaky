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
        assertEquals(267, captions.size)
        captions.forEach { c ->
            val parts = c.split(" · ")
            assertEquals(c, 2, parts.size)
            assertTrue(c, parts[0].startsWith("Мал. "))
            assertTrue(c, parts[1].length in 8..90)
        }
    }
}
