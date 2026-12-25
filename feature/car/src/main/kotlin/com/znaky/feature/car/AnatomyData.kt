package com.znaky.feature.car

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.platform.LocalContext
import com.znaky.core.designsystem.component.RuleQuote
import com.znaky.core.designsystem.component.ruleQuotes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

@Serializable
internal data class AnatomyPart(
    val name: String,
    val color: Long,
    val tag: String = "",
    val kid: String = "",
    val how: List<String> = emptyList(),
    val facts: List<List<String>> = emptyList(),
    val check: List<String> = emptyList(),
    val exam: String = "",
) {
    /** The colour as ARGB (the asset stores 0xRRGGBB). */
    val argb: Long get() = 0xFF000000 or color
}

@Serializable
internal data class AnatomyKind(val title: String, val lead: String, val parts: List<String>)

/** Clauses of the Rules that speak of a part ([refs]) and their official text ([rules]); made by tools/content/anatomy_rules.py. */
@Serializable
internal data class AnatomyRules(val refs: Map<String, List<String>> = emptyMap(), val rules: Map<String, String> = emptyMap())

@Serializable
internal data class AnatomyData(val kinds: Map<String, AnatomyKind>, val parts: Map<String, AnatomyPart>, val rules: AnatomyRules = AnatomyRules()) {
    /** Official clauses quoted under the part; empty when the Rules say nothing of it. */
    fun quotes(id: String): List<RuleQuote> = ruleQuotes(rules.refs[id].orEmpty(), rules.rules)
}

/**
 * One part in a view of the schematic: its point ([ax], [ay]) and the [box] (left, top, right, bottom) of its blue picture,
 * in 0…1 of the whole picture.
 */
@Serializable
internal data class SchemaBadge(val id: String, val n: Int, val ax: Float, val ay: Float, val box: List<Float> = emptyList())

private val json = Json { ignoreUnknownKeys = true }

internal fun parseAnatomy(parts: String, rules: String): AnatomyData =
    json.decodeFromString(AnatomyData.serializer(), parts).copy(rules = json.decodeFromString(AnatomyRules.serializer(), rules))

internal fun parseBadges(text: String): List<SchemaBadge> = json.decodeFromString(ListSerializer(SchemaBadge.serializer()), text)

/** Vehicle parts from the assets; null while they load. */
@Composable
internal fun rememberAnatomyData(): AnatomyData? {
    val context = LocalContext.current
    val data by produceState<AnatomyData?>(null) {
        value = withContext(Dispatchers.IO) {
            fun read(name: String) = context.assets.open("anatomy/$name").bufferedReader().use { it.readText() }
            runCatching { parseAnatomy(read("parts.json"), read("rules.json")) }.getOrNull()
        }
    }
    return data
}
