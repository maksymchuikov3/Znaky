package com.znaky.core.data.backup

import android.app.NotificationManager
import android.content.Context
import android.content.SharedPreferences
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.znaky.core.data.repository.EXAM_ATTEMPT_KEY
import com.znaky.core.database.dao.BackupDao
import com.znaky.core.domain.backup.BackupRead
import com.znaky.core.domain.backup.BackupSummary
import com.znaky.core.domain.backup.ProgressBackup
import com.znaky.core.domain.backup.RestoreNotice
import com.znaky.core.domain.exam.ExamAttemptStore
import com.znaky.core.domain.reminder.ReminderScheduler
import com.znaky.core.domain.repository.SettingsRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream
import javax.inject.Inject
import javax.inject.Singleton

/** A gzipped JSON: gzip carries a checksum, so a cut or changed file is noticed before anything is replaced. */
@Singleton
class FileProgressBackup @Inject constructor(
    @ApplicationContext private val context: Context,
    private val dao: BackupDao,
    private val dataStore: DataStore<Preferences>,
    private val attempts: ExamAttemptStore,
    private val settings: SettingsRepository,
    private val reminders: ReminderScheduler,
) : ProgressBackup {
    private val json = Json { ignoreUnknownKeys = true }

    /** About this phone only: never copied anywhere. */
    private val state: SharedPreferences = context.getSharedPreferences("backup_state", Context.MODE_PRIVATE)

    /** The data from before the last restore. */
    // Kept from the earlier name of the app: an undo made before the update has to be found after it.
    private val undoFile = File(context.noBackupFilesDir, "before-restore.rushai")

    private fun prefs(name: String): SharedPreferences = context.getSharedPreferences(name, Context.MODE_PRIVATE)

    private suspend fun snapshot(): BackupDocument {
        val tables = dao.read()
        return BackupDocument(
            format = BackupDocument.FORMAT,
            version = BackupDocument.VERSION,
            app = runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull().orEmpty(),
            createdAt = System.currentTimeMillis(),
            answers = BackupDocument.answers(tables.answers),
            cards = BackupDocument.cards(tables.cards),
            exams = BackupDocument.exams(tables.exams),
            saved = BackupDocument.saved(tables.bookmarks),
            settings = dataStore.data.first().asMap().entries
                .filter { it.key != EXAM_ATTEMPT_KEY }
                .mapNotNull { (key, v) -> BackupDocument.value(v)?.let { key.name to it } }.toMap(),
            prefs = BackupPrefs.FILES.associateWith { name ->
                prefs(name).all.mapNotNull { (key, v) -> BackupDocument.value(v)?.let { key to it } }.toMap()
            },
        )
    }

    private fun encode(doc: BackupDocument): ByteArray =
        ByteArrayOutputStream().also { out -> GZIPOutputStream(out).use { it.write(json.encodeToString(doc).toByteArray()) } }.toByteArray()

    private fun decode(input: InputStream): BackupDocument {
        val text = ByteArrayOutputStream()
        GZIPInputStream(input).use { gz ->
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val n = gz.read(buffer)
                if (n < 0) break
                text.write(buffer, 0, n)
                if (text.size() > MAX_BYTES) throw IOException("The file is too large")
            }
        }
        return json.decodeFromString(text.toString("UTF-8"))
    }

    override suspend fun write(out: OutputStream) = withContext(Dispatchers.IO) { out.write(encode(snapshot())) }

    override suspend fun read(input: InputStream): BackupRead = withContext(Dispatchers.IO) {
        try {
            val doc = decode(input)
            when {
                doc.format != BackupDocument.FORMAT || doc.version < 1 -> BackupRead.Damaged
                doc.version > BackupDocument.VERSION -> BackupRead.Newer
                else -> BackupRead.Ready(doc.createdAt, doc.summary(), doc)
            }
        } catch (e: IOException) {
            BackupRead.Damaged
        } catch (e: IllegalArgumentException) {
            // SerializationException is one of these: not a JSON, or fields of another type.
            BackupRead.Damaged
        }
    }

    override suspend fun current(): BackupSummary = withContext(Dispatchers.IO) { snapshot().summary() }

    override suspend fun restore(file: BackupRead.Ready) = withContext(Dispatchers.IO + NonCancellable) {
        val doc = file.content as BackupDocument
        val before = snapshot()
        // A phone where nothing was started yet has nothing to go back to.
        if (before.settings[ONBOARDING]?.b == true) undoFile.writeBytes(encode(before)) else undoFile.delete()
        replace(doc.copy(settings = doc.settings + (ONBOARDING to BackupDocument.Value(b = true))), before)
        flag(NOTICE to true, REMINDERS to true)
    }

    override suspend fun undoableSince(): Long? = withContext(Dispatchers.IO) {
        val at = undoFile.lastModified()
        when {
            at == 0L -> null
            System.currentTimeMillis() - at > UNDO_DAYS * 86_400_000L -> null.also { undoFile.delete() }
            else -> at
        }
    }

    override suspend fun undo() = withContext(Dispatchers.IO + NonCancellable) {
        replace(undoFile.inputStream().use(::decode), snapshot())
        undoFile.delete()
        flag(NOTICE to false, REMINDERS to true)
    }

    /** Writes [doc]; when any part fails, [before] is written back. */
    private suspend fun replace(doc: BackupDocument, before: BackupDocument) {
        try {
            apply(doc)
        } catch (e: Exception) {
            apply(before)
            throw e
        }
        attempts.clear()
    }

    private suspend fun apply(doc: BackupDocument) {
        dao.replace(doc.tables())
        dataStore.edit { stored ->
            stored.clear()
            doc.settings.forEach { (name, value) -> stored.put(name, value) }
        }
        BackupPrefs.FILES.forEach { name -> prefs(name).replaceAll(doc.prefs[name].orEmpty()) }
    }

    private fun MutablePreferences.put(name: String, value: BackupDocument.Value) {
        when (val v = value.any) {
            is Boolean -> this[booleanPreferencesKey(name)] = v
            is Int -> this[intPreferencesKey(name)] = v
            is Long -> this[longPreferencesKey(name)] = v
            is Float -> this[floatPreferencesKey(name)] = v
            is String -> this[stringPreferencesKey(name)] = v
            is Set<*> -> this[stringSetPreferencesKey(name)] = v.filterIsInstance<String>().toSet()
        }
    }

    override fun lastSavedAt(): Long? = state.getLong(SAVED_AT, 0).takeIf { it > 0 }

    override fun markSaved(atMillis: Long) = state.edit().putLong(SAVED_AT, atMillis).apply()

    private val _notice = MutableStateFlow<RestoreNotice?>(null)
    override val notice: StateFlow<RestoreNotice?> = _notice.asStateFlow()

    override fun closeNotice() {
        flag(NOTICE to false)
        _notice.value = null
    }

    override suspend fun onAppStart() = withContext(Dispatchers.IO) {
        try {
            if (!state.getBoolean(SEEN, false)) {
                // The first start of this installation. When the vehicle is already chosen although the app was never
                // updated here, Android has brought the data from another phone or an earlier installation.
                val restored = settings.onboardingDone.first() && !wasUpdated()
                flag(SEEN to true, NOTICE to restored, REMINDERS to restored)
            }
            if (state.getBoolean(REMINDERS, false)) {
                reminders.schedule(settings.reminderHour.first())
                reminders.scheduleEvening(settings.eveningReview.first())
                flag(REMINDERS to false)
            }
            if (state.getBoolean(NOTICE, false)) {
                val wanted = settings.reminderHour.first() != null || settings.eveningReview.first()
                val allowed = context.getSystemService(NotificationManager::class.java)?.areNotificationsEnabled() != false
                _notice.value = if (wanted && !allowed) RestoreNotice.REMINDERS_BLOCKED else RestoreNotice.DONE
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: IOException) {
            // The settings could not be read: the next start tries again.
        }
    }

    private fun wasUpdated(): Boolean =
        context.packageManager.getPackageInfo(context.packageName, 0).let { it.firstInstallTime != it.lastUpdateTime }

    private fun flag(vararg values: Pair<String, Boolean>) {
        state.edit().apply { values.forEach { (key, on) -> putBoolean(key, on) } }.commit()
    }

    private companion object {
        const val ONBOARDING = "onboarding_done"
        const val SAVED_AT = "saved_at"
        const val SEEN = "seen"
        const val NOTICE = "restored_notice"
        const val REMINDERS = "restored_reminders"
        const val UNDO_DAYS = 7
        const val MAX_BYTES = 64 * 1024 * 1024
    }
}
