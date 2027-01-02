package com.znaky.core.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.znaky.core.domain.resume.ReadingPlace
import com.znaky.core.domain.resume.ResumeStore
import com.znaky.core.domain.resume.StoredPractice
import com.znaky.core.model.PDR_BOOK
import com.znaky.core.model.ReviewCard
import com.znaky.core.model.Vehicle
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

/** The place in every course as JSON values next to the settings. */
@Singleton
class DataStoreResumeStore @Inject constructor(
    private val dataStore: DataStore<Preferences>,
    @ApplicationContext private val context: Context,
) : ResumeStore {
    private val json = Json { ignoreUnknownKeys = true }

    private fun readingKey(v: Vehicle) = stringPreferencesKey("resume_reading_${v.key}")
    private fun practiceKey(v: Vehicle, sectionTest: Boolean) = stringPreferencesKey((if (sectionTest) "resume_test_" else "resume_practice_") + v.key)
    private fun testedKey(v: Vehicle) = stringSetPreferencesKey("resume_tested_${v.key}")

    @Serializable
    private data class SavedPlace(
        val book: String, val section: Int, val point: String, val label: String, val index: Int,
        val finished: Boolean, val at: Long,
        /** «asBook» of 0.1.60–0.1.62 is ignored: sections opened as a book there without being asked to. */
        val bookView: Boolean = false,
    )

    @Serializable
    private data class SavedPractice(
        val mode: String, val topicId: String?, val filter: String?, val count: Int?, val title: String?, val name: String,
        val questions: List<String>, val answers: Map<String, List<String>>, val goal: Int, val index: Int, val selected: String?,
        val results: List<Boolean?>, val boxBefore: Int?, val dueBefore: Long?, val doubtful: Boolean, val daily: Boolean, val day: Long, val at: Long,
        val section: Int? = null, val given: Map<String, String> = emptyMap(),
    )

    override fun observeReading(vehicle: Vehicle): Flow<ReadingPlace?> = dataStore.data
        .map { it[readingKey(vehicle)] }
        .distinctUntilChanged()
        .map { text ->
            text?.let { runCatching { json.decodeFromString<SavedPlace>(it) }.getOrNull() }
                ?.let { ReadingPlace(it.book, it.section, it.point, it.label, it.index, it.bookView, it.finished, it.at) }
                ?: lastSection(vehicle)
        }
        .flowOn(Dispatchers.IO)

    /** Versions up to 0.1.54 kept only the section opened last. */
    private fun lastSection(vehicle: Vehicle): ReadingPlace? {
        val reader = context.getSharedPreferences("reader", Context.MODE_PRIVATE)
        val read = context.getSharedPreferences("theory_read", Context.MODE_PRIVATE).getStringSet("read", emptySet()).orEmpty()
        return (if (vehicle.roadRules) listOf(PDR_BOOK) else listOf("boat", "psvv")).firstNotNullOfOrNull { book ->
            val key = vehicle.readingKey(book)
            reader.getInt("last:$key", -1).takeIf { it > 0 }?.let { ReadingPlace(book, it, finished = "$key-$it" in read) }
        }
    }

    override fun observePractice(vehicle: Vehicle, sectionTest: Boolean): Flow<StoredPractice?> = dataStore.data
        .map { it[practiceKey(vehicle, sectionTest)] }
        .distinctUntilChanged()
        .map { text ->
            text?.let { runCatching { json.decodeFromString<SavedPractice>(it) }.getOrNull() }?.run {
                val current = questions.getOrNull(index)
                val before = if (current != null && boxBefore != null && dueBefore != null) ReviewCard(current, boxBefore, dueBefore) else null
                StoredPractice(mode, topicId, filter, count, title, name, questions, answers, goal, index, selected, results, before, doubtful, daily, day, at, given, section)
            }
        }
        .flowOn(Dispatchers.IO)

    override fun observeTested(vehicle: Vehicle): Flow<Set<Int>> = dataStore.data
        .map { it[testedKey(vehicle)].orEmpty().mapNotNullTo(HashSet()) { n -> n.toIntOrNull() } }
        .distinctUntilChanged()

    override suspend fun markTested(vehicle: Vehicle, section: Int) {
        dataStore.edit { it[testedKey(vehicle)] = it[testedKey(vehicle)].orEmpty() + section.toString() }
    }

    override suspend fun saveReading(vehicle: Vehicle, place: ReadingPlace) {
        val saved = with(place) { SavedPlace(book, section, point, label, index, finished, savedAtMillis, asBook) }
        dataStore.edit { it[readingKey(vehicle)] = json.encodeToString(saved) }
    }

    override suspend fun savePractice(vehicle: Vehicle, practice: StoredPractice) {
        val saved = with(practice) {
            SavedPractice(
                mode, topicId, filter, count, title, name, questionIds, answerOrder, goal, index, selectedAnswerId, results,
                cardBefore?.box, cardBefore?.dueEpochDay, doubtful, daily, epochDay, savedAtMillis, section, given,
            )
        }
        dataStore.edit { it[practiceKey(vehicle, practice.section != null)] = json.encodeToString(saved) }
    }

    override suspend fun clearPractice(vehicle: Vehicle, sectionTest: Boolean) {
        dataStore.edit { it.remove(practiceKey(vehicle, sectionTest)) }
    }
}
