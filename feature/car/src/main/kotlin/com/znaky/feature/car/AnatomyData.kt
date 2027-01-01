package com.znaky.feature.car

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** A part of the 3D model: its name and a sentence about it; the rest is on the page of its topic. */
@Serializable
internal data class AnatomyPart(val name: String, val about: String)

@Serializable
internal data class AnatomyKind(val title: String, val parts: List<String>)

/** What the 3D viewer shows; [kinds] are ice, ev, moto and boat. */
@Serializable
internal data class AnatomyData(val kinds: Map<String, AnatomyKind>, val parts: Map<String, AnatomyPart>)

private val json = Json { ignoreUnknownKeys = true }

internal fun parseAnatomy(text: String): AnatomyData = json.decodeFromString(AnatomyData.serializer(), text)

/** Null while the asset loads. */
@Composable
internal fun rememberAnatomyData(): AnatomyData? {
    val context = LocalContext.current
    val data by produceState<AnatomyData?>(null) {
        value = withContext(Dispatchers.IO) { parseAnatomy(context.assets.open("anatomy/parts.json").bufferedReader().use { it.readText() }) }
    }
    return data
}
