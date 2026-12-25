package com.znaky.feature.car

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import com.znaky.core.designsystem.R as DsR
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import javax.inject.Inject

/** «Огляд ТЗ»: systems of each vehicle, grouped; each is an animated lesson or a card, both with a mini-test. */
@Immutable @Serializable
internal data class OverviewBook(val vehicles: List<OverviewVehicle>, val lessons: Map<String, OverviewLesson>)

@Immutable @Serializable
internal data class OverviewVehicle(val id: String, val name: String, val groups: List<OverviewGroup>)

@Immutable @Serializable
internal data class OverviewGroup(val name: String, val icon: String, val hue: String, val systems: List<OverviewSystem>)

@Immutable @Serializable
internal data class OverviewSystem(val id: String, val title: String, val lesson: String? = null, val card: OverviewCard? = null)

@Immutable @Serializable
internal data class OverviewCard(val text: String, val facts: List<String>, val q: String, val options: List<String>)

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

internal fun stepColor(key: String): Color = when (key) {
    "s0" -> Color(0xFF4F8DF0)
    "s1" -> Color(0xFF8E7BEA)
    "s2" -> Color(0xFFF08A4B)
    else -> Color(0xFF3FB08A)
}

/** Light pastel tile colour and its ink for a group hue. */
internal fun hueColors(hue: String, dark: Boolean): Pair<Color, Color> {
    val ink = when (hue) {
        "orange" -> Color(0xFFE0703A)
        "purple" -> Color(0xFF7B66D9)
        "blue" -> Color(0xFF3D8BD9)
        "red" -> Color(0xFFE0566A)
        "yellow" -> Color(0xFFC9940F)
        else -> Color(0xFF2FA66F)
    }
    return (if (dark) ink.copy(alpha = 0.18f) else ink.copy(alpha = 0.12f)) to ink
}

internal fun groupIcon(name: String): Int = when (name) {
    "engine" -> DsR.drawable.ph_engine
    "gear_six" -> DsR.drawable.ph_gear_six
    "road_horizon" -> DsR.drawable.ph_road_horizon
    "warning" -> DsR.drawable.ph_warning
    "sparkle" -> DsR.drawable.ph_sparkle
    "motorcycle" -> DsR.drawable.ph_motorcycle
    "boat" -> DsR.drawable.ph_boat
    else -> DsR.drawable.ph_car_profile
}

internal fun vehicleIcon(id: String): Int = when (id) {
    "ev" -> DsR.drawable.ph_sparkle
    "moto" -> DsR.drawable.ph_motorcycle
    "boat" -> DsR.drawable.ph_boat
    else -> DsR.drawable.ph_car_profile
}

/** Which 3D model of «Будова авто» belongs to a vehicle tab. */
internal fun anatomyKind(vehicle: String): String = when (vehicle) {
    "ev" -> "ev"
    "moto" -> "moto"
    "boat" -> "boat"
    else -> "ice"
}

@HiltViewModel
internal class OverviewViewModel @Inject constructor(@ApplicationContext context: Context) : ViewModel() {
    val book: OverviewBook = OverviewContent.load(context)
    private val prefs = context.getSharedPreferences("overview_done", Context.MODE_PRIVATE)
    private val _done = MutableStateFlow(prefs.getStringSet("done", emptySet()).orEmpty().toSet())

    /** Systems whose mini-test was passed. */
    val done: StateFlow<Set<String>> = _done.asStateFlow()

    private val _last = MutableStateFlow(prefs.getString("last", null))
    val last: StateFlow<String?> = _last.asStateFlow()

    // The catalogue, «Будова» and a lesson each have their own model; all of them follow the saved progress.
    private val listener = SharedPreferences.OnSharedPreferenceChangeListener { p, _ ->
        _done.value = p.getStringSet("done", emptySet()).orEmpty().toSet()
        _last.value = p.getString("last", null)
    }

    init {
        prefs.registerOnSharedPreferenceChangeListener(listener)
    }

    override fun onCleared() = prefs.unregisterOnSharedPreferenceChangeListener(listener)

    fun system(id: String): Pair<OverviewVehicle, OverviewSystem>? = book.vehicles.firstNotNullOfOrNull { v ->
        v.groups.flatMap { it.systems }.firstOrNull { it.id == id }?.let { v to it }
    }

    fun open(id: String) {
        _last.value = id
        prefs.edit().putString("last", id).apply()
    }

    fun markDone(id: String) {
        if (id in _done.value) return
        _done.value = _done.value + id
        prefs.edit().putStringSet("done", _done.value).apply()
    }
}
