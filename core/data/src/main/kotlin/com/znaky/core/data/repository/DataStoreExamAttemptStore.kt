package com.znaky.core.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.znaky.core.domain.exam.ExamAttemptStore
import com.znaky.core.domain.exam.StoredAttempt
import kotlinx.coroutines.flow.first
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

/** The running exam as one JSON value next to the settings. */
@Singleton
class DataStoreExamAttemptStore @Inject constructor(private val dataStore: DataStore<Preferences>) : ExamAttemptStore {
    private val key = stringPreferencesKey("exam_attempt")
    private val json = Json { ignoreUnknownKeys = true }

    @Serializable
    private data class Saved(
        val questions: List<String>,
        val answers: Map<String, String>,
        val index: Int,
        val started: Long,
        val startedWall: Long,
        val boot: Int,
    )

    override suspend fun load(): StoredAttempt? = dataStore.data.first()[key]
        ?.let { runCatching { json.decodeFromString<Saved>(it) }.getOrNull() }
        ?.let { StoredAttempt(it.questions, it.answers, it.index, it.started, it.startedWall, it.boot) }

    override suspend fun save(attempt: StoredAttempt) {
        val saved = with(attempt) { Saved(questionIds, answers, currentIndex, startedAtMillis, startedAtWallMillis, bootId) }
        dataStore.edit { it[key] = json.encodeToString(saved) }
    }

    override suspend fun clear() {
        dataStore.edit { it.remove(key) }
    }
}
