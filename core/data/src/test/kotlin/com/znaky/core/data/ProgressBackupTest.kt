package com.znaky.core.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.znaky.core.data.backup.BackupPrefs
import com.znaky.core.data.backup.FileProgressBackup
import com.znaky.core.data.repository.DataStoreExamAttemptStore
import com.znaky.core.data.repository.DataStoreSettingsRepository
import com.znaky.core.data.repository.ExamAttemptMigration
import com.znaky.core.database.ZnakyDatabase
import com.znaky.core.database.entity.AnswerLogEntity
import com.znaky.core.database.entity.BookmarkEntity
import com.znaky.core.database.entity.ExamResultEntity
import com.znaky.core.database.entity.ReviewCardEntity
import com.znaky.core.domain.backup.BackupRead
import com.znaky.core.domain.backup.BackupSummary
import com.znaky.core.domain.exam.StoredAttempt
import com.znaky.core.domain.reminder.ReminderScheduler
import com.znaky.core.domain.repository.ThemeMode
import com.znaky.core.model.LicenseCategory
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

/** The progress file: everything comes back, a bad file changes nothing, and a restore can be undone. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class ProgressBackupTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val db = Room.inMemoryDatabaseBuilder(context, ZnakyDatabase::class.java).allowMainThreadQueries().build()
    private val store = newStore()
    private val attemptStore = newStore()
    private val settings = DataStoreSettingsRepository(store)
    private val attempts = DataStoreExamAttemptStore(attemptStore)
    private val scheduled = mutableListOf<Int?>()
    private val reminders = object : ReminderScheduler {
        override fun schedule(minuteOfDay: Int?) { scheduled += minuteOfDay }
        override fun scheduleEvening(minuteOfDay: Int?) = Unit
    }
    private val backup = FileProgressBackup(context, db.backupDao(), store, attempts, settings, reminders)

    private fun newStore(): DataStore<Preferences> {
        val file = File(context.cacheDir, "backup-${System.nanoTime()}.preferences_pb")
        return PreferenceDataStoreFactory.create { file }
    }

    private fun prefs(name: String) = context.getSharedPreferences(name, Context.MODE_PRIVATE)

    @After
    fun close() = db.close()

    private suspend fun study() {
        val dao = db.progressDao()
        // The same question twice: the later answer has to stay the latest one.
        dao.insertAnswer(AnswerLogEntity(questionId = "q1", answerId = "b", isCorrect = false, answeredAtMillis = 1, course = "moto"))
        dao.insertAnswer(AnswerLogEntity(questionId = "q1", answerId = "a", isCorrect = true, answeredAtMillis = 2, course = "moto"))
        dao.insertAnswer(AnswerLogEntity(questionId = "q1", answerId = "b", isCorrect = false, answeredAtMillis = 3, course = "car"))
        dao.upsertReviewCard(ReviewCardEntity("q1", 1, 20_000, "car"))
        dao.insertExamResult(ExamResultEntity(startedAtMillis = 1, finishedAtMillis = 2, totalQuestions = 20, correctAnswers = 19, mistakes = 1, passed = true, course = "car"))
        dao.insertBookmark(BookmarkEntity("q9", 5))
        settings.setOnboardingDone(true)
        settings.setLicenseCategory(LicenseCategory.A)
        settings.setExamDate(21_000)
        settings.setReminderAt(19 * 60 + 35)
        settings.setThemeMode(ThemeMode.DARK)
        settings.setStudyPlan(settings.studyPlan.first().copy(extraDays = setOf(20_001L), minutesPerDay = 40))
        prefs("situations3d").edit().putBoolean("s-1", true).putBoolean("s-2", false).putBoolean("__sound", false).commit()
        prefs("theory_read").edit().putStringSet("read", setOf("pdr-1", "pdr-2")).commit()
        prefs("reader").edit().putFloat("size", 1.2f).putInt("last:pdr", 16).commit()
        prefs("course_progress").edit().putStringSet("boat", setOf("a", "b")).commit()
        prefs("home").edit().putString("tile_order", "exam,rep").commit()
    }

    private suspend fun file() = ByteArrayOutputStream().also { backup.write(it) }.toByteArray()

    private suspend fun wipe() {
        db.clearAllTables()
        store.edit { it.clear() }
        BackupPrefs.FILES.forEach { prefs(it).edit().clear().commit() }
    }

    private suspend fun everything() = listOf(
        db.backupDao().read().let { t -> listOf(t.answers.map { it.copy(id = 0) }, t.cards, t.exams.map { it.copy(id = 0) }, t.bookmarks) },
        store.data.first().asMap().mapKeys { it.key.name },
        BackupPrefs.FILES.associateWith { prefs(it).all.toMap() },
    )

    private suspend fun ready(bytes: ByteArray) = backup.read(ByteArrayInputStream(bytes)) as BackupRead.Ready

    @Test
    fun everythingComesBackOnAnEmptyPhone() = runTest {
        study()
        val before = everything()
        val bytes = file()
        wipe()
        val read = ready(bytes)
        assertEquals(BackupSummary(questions = 2, exams = 1, saved = 1, situations = 2, lessons = 2), read.summary)
        assertEquals(BackupSummary(0, 0, 0, 0, 0), backup.current())
        backup.restore(read)
        assertEquals(before, everything())
        assertEquals(LicenseCategory.A, settings.licenseCategory.first())
        assertEquals(21_000L, settings.examDate.first())
        // Nothing was started on this phone, so there is nothing to go back to.
        assertNull(backup.undoableSince())
    }

    @Test
    fun aRestoreCanBeUndone() = runTest {
        study()
        val bytes = file()
        db.progressDao().insertAnswer(AnswerLogEntity(questionId = "q7", answerId = "a", isCorrect = true, answeredAtMillis = 9, course = "car"))
        settings.setLicenseCategory(LicenseCategory.B)
        prefs("situations3d").edit().putBoolean("s-3", true).commit()
        val before = everything()
        backup.restore(ready(bytes))
        assertEquals(LicenseCategory.A, settings.licenseCategory.first())
        assertNotNull(backup.undoableSince())
        backup.undo()
        assertEquals(before, everything())
        assertNull(backup.undoableSince())
    }

    @Test
    fun aBadFileIsNoticedAndNothingChanges() = runTest {
        study()
        val before = everything()
        val good = file()
        fun gz(text: String) = ByteArrayOutputStream().also { out -> GZIPOutputStream(out).use { it.write(text.toByteArray()) } }.toByteArray()
        val text = GZIPInputStream(ByteArrayInputStream(good)).readBytes().decodeToString()
        val bad = listOf(
            ByteArray(0),
            "Це не той файл".toByteArray(),
            good.copyOf(good.size / 2),
            good.clone().also { it[it.size / 2] = (it[it.size / 2] + 1).toByte() },
            gz("{}"),
            gz("[1, 2]"),
            gz(text.replace("rushai-progress", "other")),
        )
        bad.forEachIndexed { i, bytes -> assertEquals("file $i", BackupRead.Damaged, backup.read(ByteArrayInputStream(bytes))) }
        assertEquals(BackupRead.Newer, backup.read(ByteArrayInputStream(gz(text.replace("\"version\":1", "\"version\":2")))))
        assertEquals(before, everything())
        // A field added later does not make the file unreadable.
        assertTrue(backup.read(ByteArrayInputStream(gz(text.replaceFirst("{", "{\"later\":1,")))) is BackupRead.Ready)
    }

    @Test
    fun aRunningExamIsNeverCopied() = runTest {
        study()
        val key = stringPreferencesKey("exam_attempt")
        // Kept among the settings up to 0.1.55; the first read after the update moves it.
        attempts.save(StoredAttempt(listOf("q1"), mapOf("q1" to "a"), 0, 1, 2, 3))
        val old = attemptStore.data.first()[key]!!
        store.edit { it[key] = old }
        assertFalse(GZIPInputStream(ByteArrayInputStream(file())).readBytes().decodeToString().contains("exam_attempt"))
        val file = File(context.cacheDir, "moved-${System.nanoTime()}.preferences_pb")
        val moved = DataStoreExamAttemptStore(PreferenceDataStoreFactory.create(migrations = listOf(ExamAttemptMigration(store))) { file })
        assertEquals(attempts.load(), moved.load())
        assertNull(store.data.first()[key])
        backup.restore(ready(file()))
        assertNull(attempts.load())
    }

    @Test
    fun homeSaysOnceThatTheProgressCameBack() = runTest {
        study()
        // The first start of this installation, and the vehicle is already chosen: Android has restored the data.
        backup.onAppStart()
        assertNotNull(backup.notice.value)
        assertEquals(listOf<Int?>(19 * 60 + 35), scheduled)
        backup.closeNotice()
        backup.onAppStart()
        assertNull(backup.notice.value)
        assertEquals(1, scheduled.size)
    }

    @Test
    fun aFirstLaunchSaysNothing() = runTest {
        backup.onAppStart()
        assertNull(backup.notice.value)
        settings.setOnboardingDone(true)
        backup.onAppStart()
        assertNull(backup.notice.value)
        assertTrue(scheduled.isEmpty())
    }

    /** One list of data for the file and for both kinds of Android copy, and no preference file is forgotten. */
    @Test
    fun androidCopiesTheSameData() {
        val root = File("../..")
        val xml = File(root, "app/src/main/res/xml")
        val include = Regex("<include domain=\"(\\w+)\" path=\"([^\"]+)\"")
        val expected = setOf("database" to "znaky.db", "database" to "znaky.db-wal", "file" to "datastore/settings.preferences_pb") +
            BackupPrefs.FILES.map { "sharedpref" to "$it.xml" }
        fun rules(text: String) = include.findAll(text).map { it.groupValues[1] to it.groupValues[2] }.toList()
        val modern = File(xml, "data_extraction_rules.xml").readText()
        listOf(
            File(xml, "backup_rules.xml").readText(),
            modern.substringAfter("<cloud-backup>").substringBefore("</cloud-backup>"),
            modern.substringAfter("<device-transfer>").substringBefore("</device-transfer>"),
        ).forEach { assertEquals(expected, rules(it).toSet()) }

        val name = Regex("getSharedPreferences\\((?:\"(\\w+)\"|FILE)|const val FILE = \"(\\w+)\"")
        val used = listOf("app", "core", "feature").flatMap { File(root, it).walk().filter { f -> f.extension == "kt" && "src/main" in f.invariantSeparatorsPath } }
            .flatMap { f -> name.findAll(f.readText()).flatMap { it.groupValues.drop(1) } }.filter { it.isNotEmpty() }.toSet()
        assertEquals("A new preference file has to be backed up or excluded on purpose", BackupPrefs.FILES.toSet() + "backup_state", used)
    }
}
