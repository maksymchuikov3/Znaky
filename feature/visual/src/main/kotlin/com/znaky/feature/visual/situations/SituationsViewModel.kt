package com.znaky.feature.visual.situations

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.znaky.core.art.Situations3D
import com.znaky.core.domain.repository.ProgressRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Answers in «Ситуації в 3D» (kept on the device) and saves into «Збережене» through the
 * shared bookmarks table, with ids prefixed by [Situations3D.BOOKMARK_PREFIX].
 */
@HiltViewModel
internal class SituationsViewModel @Inject constructor(
    @ApplicationContext context: Context,
    private val progress: ProgressRepository,
) : ViewModel() {
    private val prefs = context.getSharedPreferences("situations3d", Context.MODE_PRIVATE)

    private val _results = MutableStateFlow(load())
    /** Situation id → whether the latest answer was right. */
    val results: StateFlow<Map<String, Boolean>> = _results.asStateFlow()

    val saved: StateFlow<Set<String>> = progress.observeBookmarks()
        .map { ids -> ids.filter { it.startsWith(Situations3D.BOOKMARK_PREFIX) }.map { it.removePrefix(Situations3D.BOOKMARK_PREFIX) }.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    /**
     * «Озвучувати наступні ситуації»: off until switched on by hand, remembered between launches. The key is the one of the
     * former sound button, written only on a tap, so a stored «on» was chosen knowingly.
     */
    private val _voiceNext = MutableStateFlow(prefs.getBoolean(KEY_SOUND, false))
    val voiceNext: StateFlow<Boolean> = _voiceNext.asStateFlow()

    private fun load(): Map<String, Boolean> =
        Situations3D.all.mapNotNull { s -> if (prefs.contains(s.id)) s.id to prefs.getBoolean(s.id, false) else null }.toMap()

    fun record(id: String, correct: Boolean) {
        prefs.edit().putBoolean(id, correct).apply()
        _results.value = _results.value + (id to correct)
    }

    fun setVoiceNext(on: Boolean) {
        prefs.edit().putBoolean(KEY_SOUND, on).apply()
        _voiceNext.value = on
    }

    /** The guided tour over the question screen has not been shown yet (or was asked for again from the hub). */
    val tourPending: Boolean get() = !prefs.getBoolean(KEY_TOUR, false)

    fun setTourSeen(seen: Boolean = true) {
        prefs.edit().putBoolean(KEY_TOUR, seen).apply()
    }

    fun setSaved(id: String, saved: Boolean) {
        viewModelScope.launch { progress.setBookmarked(Situations3D.BOOKMARK_PREFIX + id, saved) }
    }

    private companion object {
        const val KEY_SOUND = "__sound"
        const val KEY_TOUR = "__tour_seen"
    }
}
