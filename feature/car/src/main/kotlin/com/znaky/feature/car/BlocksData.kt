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
    /** The topic of every part of the 3D model: kind (ice, ev, moto, boat) → part → topic. */
    val parts: Map<String, Map<String, String>>,
    val rules: Map<String, String>,
) {
    fun of(vehicle: String): List<PartBlock> = vehicles[vehicle].orEmpty().mapNotNull { blocks[it] }
    fun quotes(page: TopicPage): List<RuleQuote> = ruleQuotes(page.refs, rules)

    /** Topics of a vehicle; one that several blocks share counts once. */
    fun topicsOf(vehicle: String): List<String> = of(vehicle).flatMap { it.topics }.distinct()

    /** The topic left unfinished, or the first one not read yet, with its block. */
    fun next(vehicle: String, done: Set<String>, last: String? = null): Pair<PartBlock, String>? {
        val open = of(vehicle).flatMap { b -> b.topics.filter { topicKey(it) !in done }.map { b to it } }
        return open.firstOrNull { topicKey(it.second) == last } ?: open.firstOrNull()
    }

    /** The page about a [part] of the 3D model. */
    fun topicOf(kind: String, part: String): Pair<PartBlock, String>? =
        parts[kind]?.get(part)?.let { id -> of(vehicleOf(kind)).firstOrNull { id in it.topics }?.let { it to id } }

    /** Topics with [query] in the name come before those that only mention it. */
    fun search(vehicle: String, query: String): List<Pair<PartBlock, String>> {
        val q = query.trim()
        if (q.isEmpty()) return emptyList()
        val all = of(vehicle).flatMap { b -> b.topics.map { b to it } }.distinctBy { it.second }
        val (named, rest) = all.partition { (_, id) -> topics.getValue(id).let { t -> t.title.contains(q, true) || t.note.contains(q, true) || t.pages.any { it.label.contains(q, true) } } }
        return named + rest.filter { (_, id) -> topics.getValue(id).let { t -> (t.more + t.pages.flatMap { it.how + it.signs }).any { it.contains(q, true) } } }
    }

    /** Topics that count as read because of what was learned before topics were merged: [done] systems and [parts], «kind.part». */
    fun inherited(done: Set<String>, parts: Set<String>): Set<String> =
        topics.filterValues { t -> t.also.any { it in done } }.keys.map(::topicKey).toSet() +
            parts.mapNotNull { p -> this.parts[p.substringBefore('.')]?.get(p.substringAfter('.')) }.map(::topicKey)
}

@Immutable @Serializable
internal data class PartBlock(val id: String, val title: String, val pic: String, val lead: String, val topics: List<String>, val test: BlockTest? = null)

/** Questions of the bank that belong to a block: a topic, narrowed by a word in the question. */
@Immutable @Serializable
internal data class BlockTest(val topic: String, val filter: String? = null, val count: Int, val title: String)

/** One subject: its scenes with explanations ([pages]), facts ([more]) and a question to check oneself. */
@Immutable @Serializable
internal data class PartTopic(
    val title: String,
    val note: String,
    val pages: List<TopicPage>,
    val more: List<String> = emptyList(),
    val quiz: TopicQuiz? = null,
    /** Former names of what this topic covers in the saved progress. */
    val also: List<String> = emptyList(),
) {
    val pic: String get() = pages.first().pic
}

/** A scene with its explanation, or the step-by-step animation when [lesson] is set. */
@Immutable @Serializable
internal data class TopicPage(
    val label: String = "",
    val pic: String = "",
    val about: String = "",
    val top: String = "",
    val how: List<String> = emptyList(),
    val head: String = "",
    val signs: List<String> = emptyList(),
    val refs: List<String> = emptyList(),
    val lesson: String? = null,
)

/** The first of [options] is the right one; [shuffled] is the order on the screen, always the same for a question. */
@Immutable @Serializable
internal data class TopicQuiz(val q: String, val options: List<String>) {
    val right: String get() = options.first()
    val shuffled: List<String> get() = options.shuffled(kotlin.random.Random(q.hashCode()))
}

/** Name of a read topic in the progress kept by [OverviewViewModel]. */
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
