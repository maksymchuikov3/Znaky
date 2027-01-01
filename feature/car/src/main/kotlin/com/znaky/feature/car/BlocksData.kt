package com.znaky.feature.car

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.platform.LocalContext
import com.znaky.core.designsystem.component.RuleQuote
import com.znaky.core.designsystem.component.ruleQuotes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Blocks of «Будова» for every vehicle; written by tools/content/budova.py. */
@Immutable @Serializable
internal data class BlockBook(
    val vehicles: Map<String, List<String>>,
    val blocks: Map<String, PartBlock>,
    val topics: Map<String, PartTopic>,
    /** Words for the picture of a block. */
    val pics: Map<String, String>,
    val rules: Map<String, String>,
) {
    fun of(vehicle: String): List<PartBlock> = vehicles[vehicle].orEmpty().mapNotNull { blocks[it] }
    fun quotes(topic: PartTopic): List<RuleQuote> = ruleQuotes(topic.refs, rules)

    /** Topics of a vehicle; one that several blocks share counts once. */
    fun topicsOf(vehicle: String): List<String> = of(vehicle).flatMap { it.topics }.distinct()

    /** The first topic not read yet, with its block. */
    fun next(vehicle: String, done: Set<String>): Pair<PartBlock, String>? =
        of(vehicle).firstNotNullOfOrNull { b -> b.topics.firstOrNull { topicKey(it) !in done }?.let { b to it } }
}

@Immutable @Serializable
internal data class PartBlock(val id: String, val title: String, val pic: String, val lead: String, val topics: List<String>, val test: BlockTest? = null)

/** Questions of the bank that belong to a block: a topic, narrowed by a word in the question. */
@Immutable @Serializable
internal data class BlockTest(val topic: String, val filter: String? = null, val count: Int, val title: String)

@Immutable @Serializable
internal data class PartTopic(
    val title: String,
    val note: String,
    val pic: String,
    val about: String,
    val top: String,
    val how: List<String>,
    val head: String,
    val signs: List<String>,
    val refs: List<String> = emptyList(),
    /** The animated lesson on the same subject, if there is one. */
    val lesson: String? = null,
)

/** Name of a read topic among the learned systems of [OverviewViewModel]. */
internal fun topicKey(id: String) = "topic:$id"

private val json = Json { ignoreUnknownKeys = true }

internal fun parseBlocks(text: String): BlockBook = json.decodeFromString(BlockBook.serializer(), text)

internal object BlockContent {
    @Volatile private var cached: BlockBook? = null
    fun ready(): BlockBook? = cached
    fun load(context: Context): BlockBook = cached ?: parseBlocks(context.assets.open("anatomy/blocks.json").bufferedReader().use { it.readText() }).also { cached = it }
}

/** Null only until the first read of the asset ends. */
@Composable
internal fun rememberBlocks(): BlockBook? {
    val context = LocalContext.current
    val book by produceState(BlockContent.ready()) { if (value == null) value = withContext(Dispatchers.IO) { BlockContent.load(context) } }
    return book
}
