package com.znaky.feature.visual.situations

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

/**
 * Official ПДР text for the breakdown quote: the paragraphs of one point («16.12»), word for word,
 * from the same assets/pdr/pdr.json the reader shows.
 */
internal object PdrQuote {
    @Volatile private var points: Map<String, List<String>>? = null

    suspend fun point(context: Context, n: String): List<String> = (points ?: load(context))[n].orEmpty()

    private suspend fun load(context: Context): Map<String, List<String>> = withContext(Dispatchers.IO) {
        points ?: runCatching {
            val root = JSONObject(context.assets.open("pdr/pdr.json").bufferedReader().use { it.readText() })
            val out = HashMap<String, List<String>>()
            val sections = root.getJSONArray("sections")
            for (i in 0 until sections.length()) {
                val ps = sections.getJSONObject(i).optJSONArray("points") ?: continue
                for (j in 0 until ps.length()) {
                    val p = ps.getJSONObject(j)
                    val blocks = p.optJSONArray("blocks") ?: continue
                    out[p.getString("n")] = (0 until blocks.length()).mapNotNull { k ->
                        blocks.getJSONObject(k).optString("text").takeIf { it.isNotBlank() }
                    }
                }
            }
            out
        }.getOrDefault(emptyMap()).also { points = it }
    }
}
