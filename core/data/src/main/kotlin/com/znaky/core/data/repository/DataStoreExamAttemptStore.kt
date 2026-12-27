package com.znaky.core.data.repository

import androidx.datastore.core.DataMigration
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
import javax.inject.Named
import javax.inject.Singleton

/** The running exam as one JSON value in a file of its own. */
@Singleton
class DataStoreExamAttemptStore @Inject constructor(@Named(EXAM_ATTEMPT_STORE) private val dataStore: DataStore<Preferences>) : ExamAttemptStore {
    private val key = EXAM_ATTEMPT_KEY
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

internal val EXAM_ATTEMPT_KEY = stringPreferencesKey("exam_attempt")
internal const val EXAM_ATTEMPT_STORE = "exam_attempt"

/** Up to 0.1.55 the attempt was kept among the settings; now it has a file of its own, because the settings are backed up and it is not. */
internal class ExamAttemptMigration(private val settings: DataStore<Preferences>) : DataMigration<Preferences> {
    override suspend fun shouldMigrate(currentData: Preferences) = settings.data.first()[EXAM_ATTEMPT_KEY] != null

    override suspend fun migrate(currentData: Preferences): Preferences {
        val old = settings.data.first()[EXAM_ATTEMPT_KEY] ?: return currentData
        return currentData.toMutablePreferences().apply { if (this[EXAM_ATTEMPT_KEY] == null) this[EXAM_ATTEMPT_KEY] = old }.toPreferences()
    }

    override suspend fun cleanUp() {
        settings.edit { it.remove(EXAM_ATTEMPT_KEY) }
    }
}
