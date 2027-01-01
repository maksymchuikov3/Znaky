package com.znaky.feature.car

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Step-by-step animations; drawn by LessonPlayer.kt and MechanismArt.kt. */
@Immutable @Serializable
internal data class OverviewBook(val lessons: Map<String, OverviewLesson>)

@Immutable @Serializable
internal data class OverviewLesson(
    val veh: Int = 0,
    val title: String,
    val eyebrow: String = "",
    val views: List<String> = emptyList(),
    val period: Float = 8f,
    val steps: List<OverviewStep>,
    val note: String? = null,
    val parts: List<String>? = null,
    val pill: String? = null,
)

@Immutable @Serializable
internal data class OverviewStep(val label: String, val color: String, val text: String)

private val json = Json { ignoreUnknownKeys = true }

internal object OverviewContent {
    @Volatile private var cached: OverviewBook? = null

    fun load(context: Context): OverviewBook = cached ?: context.assets.open("overview/overview.json").bufferedReader().use {
        json.decodeFromString(OverviewBook.serializer(), it.readText())
    }.also { cached = it }
}

/** Null only until the first read of the asset ends. */
@Composable
internal fun rememberLessons(): Map<String, OverviewLesson>? {
    val context = LocalContext.current
    val lessons by produceState<Map<String, OverviewLesson>?>(null) { value = withContext(Dispatchers.IO) { OverviewContent.load(context).lessons } }
    return lessons
}

internal fun stepColor(key: String): Color = when (key) {
    "s0" -> Color(0xFF4F8DF0)
    "s1" -> Color(0xFF8E7BEA)
    "s2" -> Color(0xFFF08A4B)
    else -> Color(0xFF3FB08A)
}

/** The vehicle of «Будова» that the 3D model [kind] shows. */
fun vehicleOf(kind: String): String = if (kind == "ice") "car" else kind

/** The 3D model of a vehicle of «Будова». */
internal fun anatomyKind(vehicle: String): String = if (vehicle == "car") "ice" else vehicle

@HiltViewModel
internal class OverviewViewModel @Inject constructor(@ApplicationContext context: Context) : ViewModel() {
    private val prefs = context.getSharedPreferences("overview_done", Context.MODE_PRIVATE)
    private val _done = MutableStateFlow(prefs.getStringSet("done", emptySet()).orEmpty().toSet())

    /** Topics that were read, see [topicKey], and what was learned in the earlier versions of the section. */
    val done: StateFlow<Set<String>> = _done.asStateFlow()

    private val _last = MutableStateFlow(prefs.getString("last", null))
    val last: StateFlow<String?> = _last.asStateFlow()

    // The contents, a block and a topic each have their own model; all of them follow the saved progress.
    private val listener = SharedPreferences.OnSharedPreferenceChangeListener { p, _ ->
        _done.value = p.getStringSet("done", emptySet()).orEmpty().toSet()
        _last.value = p.getString("last", null)
    }

    init {
        prefs.registerOnSharedPreferenceChangeListener(listener)
        // What was learned before the topics were merged stays learned. Runs every time: a restored backup may be old.
        viewModelScope.launch {
            val add = withContext(Dispatchers.IO) {
                val parts = context.getSharedPreferences("anatomy_steps", Context.MODE_PRIVATE).all
                    .filter { (key, value) -> key.endsWith(".done") && value == true }.keys.map { it.removeSuffix(".done") }.toSet()
                BlockContent.load(context).inherited(_done.value, parts)
            }
            if (!_done.value.containsAll(add)) save(_done.value + add)
        }
    }

    override fun onCleared() = prefs.unregisterOnSharedPreferenceChangeListener(listener)

    fun open(id: String) {
        _last.value = id
        prefs.edit().putString("last", id).apply()
    }

    fun markDone(id: String) {
        if (id in _done.value) return
        save(_done.value + id)
    }

    private fun save(done: Set<String>) {
        _done.value = done
        prefs.edit().putStringSet("done", done).apply()
    }
}
