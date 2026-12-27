package com.znaky.core.data

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.znaky.core.data.repository.CourseMigration
import com.znaky.core.data.repository.DataStoreSettingsRepository
import com.znaky.core.data.repository.OfflineProgressRepository
import com.znaky.core.database.ZnakyDatabase
import com.znaky.core.domain.repository.StudyPlan
import com.znaky.core.domain.review.LeitnerScheduler
import com.znaky.core.model.AnswerRecord
import com.znaky.core.model.ExamResult
import com.znaky.core.model.LicenseCategory
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.io.File
import java.time.LocalDate
import java.time.ZoneId

/** B → A → B: every course keeps its own mistakes, exams, exam date and plan, and never shows more than 100%. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class CourseSwitchTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val db = Room.inMemoryDatabaseBuilder(context, ZnakyDatabase::class.java).allowMainThreadQueries().build()
    private val file = File(context.cacheDir, "settings-${System.nanoTime()}.preferences_pb")
    private val store = PreferenceDataStoreFactory.create(migrations = listOf(CourseMigration(context))) { file }
    private val settings = DataStoreSettingsRepository(store)
    private val progress = OfflineProgressRepository(db.progressDao(), LeitnerScheduler(), settings)

    @After
    fun close() = db.close()

    private fun addQuestions() {
        val sql = db.openHelper.writableDatabase
        // A shared topic, one only for cars and two only for motorcycles, as in the official bank.
        listOf("8" to 2, "cat-b-46" to 1, "cat-a-44" to 2, "mo-1" to 1).forEach { (topic, count) ->
            sql.execSQL("INSERT INTO topics VALUES ('$topic', '$topic', 'Тема', 'TRAFFIC_RULES', 1)")
            repeat(count) {
                sql.execSQL("INSERT INTO questions VALUES ('$topic-$it', '$topic', 'TRAFFIC_RULES', 'Питання', '[]', 'a', NULL, '', NULL, 'B')")
            }
        }
    }

    private suspend fun answer(id: String, correct: Boolean) =
        progress.recordAnswer(AnswerRecord(questionId = id, answerId = if (correct) "a" else "b", isCorrect = correct, answeredAtMillis = 1_000))

    private suspend fun totals() = progress.observeTopicProgress().first().let { rows -> rows.sumOf { it.answeredQuestions } to rows.sumOf { it.totalQuestions } }

    @Test
    fun everyCourseKeepsItsOwnProgress() = runTest {
        addQuestions()
        settings.setLicenseCategory(LicenseCategory.B)
        settings.setExamDate(20_000)
        settings.setStudyPlan(StudyPlan(weekdays = 0b1010100, minutesPerDay = 40, extraDays = setOf(19_990L), keptAfterMissed = 19_980L))
        answer("8-0", correct = false)
        progress.saveExamResult(ExamResult(startedAtMillis = 1, finishedAtMillis = 2, totalQuestions = 20, correctAnswers = 19, mistakes = 1, passed = true))

        settings.setLicenseCategory(LicenseCategory.A)
        assertEquals(0 to 5, totals())
        assertTrue(progress.observeMistakes().first().isEmpty())
        assertTrue(progress.observeExamResults().first().isEmpty())
        assertNull(settings.examDate.first())
        settings.setExamDate(30_000)
        listOf("8-0", "8-1", "cat-a-44-0", "cat-a-44-1", "mo-1-0").forEach { answer(it, correct = true) }
        assertEquals(5 to 5, totals())

        settings.setLicenseCategory(LicenseCategory.B)
        assertEquals(1 to 3, totals())
        assertEquals(setOf("8-0"), progress.observeMistakes().first().keys)
        assertEquals(1, progress.observeExamResults().first().size)
        assertEquals(20_000L, settings.examDate.first())
        assertEquals(StudyPlan(weekdays = 0b1010100, minutesPerDay = 40, extraDays = setOf(19_990L), keptAfterMissed = 19_980L), settings.studyPlan.first())
    }

    @Test
    fun aDateFromAnEarlierVersionIsCheckedOnce() = runTest {
        store.edit { it[longPreferencesKey("exam_date_car")] = 20_000L }
        assertTrue(settings.examDateUnchecked.first())
        settings.confirmExamDate()
        assertEquals(false, settings.examDateUnchecked.first())
        assertEquals(20_000L, settings.examDate.first())
        // Another course without a date has nothing to check, and a chosen date is never questioned.
        settings.setLicenseCategory(LicenseCategory.A)
        assertEquals(false, settings.examDateUnchecked.first())
        settings.setExamDate(20_010)
        assertEquals(false, settings.examDateUnchecked.first())
    }

    @Test
    fun questionsOfAnotherCategoryAreNotCounted() = runTest {
        addQuestions()
        settings.setLicenseCategory(LicenseCategory.B)
        // Kept from before the courses were separate: all of the motorcycle bank answered.
        listOf("8-0", "8-1", "cat-a-44-0", "cat-a-44-1", "mo-1-0").forEach { answer(it, correct = false) }
        assertEquals(2 to 3, totals())
        assertEquals(setOf("8-0", "8-1"), progress.observeMistakes().first().keys)
    }

    @Test
    fun everyQuestionOfTheDayCountsOnce() = runTest {
        addQuestions()
        settings.setLicenseCategory(LicenseCategory.B)
        val today = LocalDate.now()
        val start = today.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        suspend fun at(id: String, millis: Long) = progress.recordAnswer(AnswerRecord(questionId = id, answerId = "a", isCorrect = true, answeredAtMillis = millis))
        at("8-0", start - 1)
        repeat(3) { at("8-0", start + it) }
        repeat(10) { at("8-1", start + 10 + it) }
        val studied = progress.observeStudiedToday(today.toEpochDay()).first()
        assertEquals(setOf("8-1"), studied.new)
        assertEquals(setOf("8-0"), studied.repeated)
        assertEquals(listOf(start - 1), progress.observeAnswerTimesBefore(today.toEpochDay()).first())
    }

    @Test
    fun savedNumberOfDaysBecomesWeekdaysFromMonday() = runTest {
        settings.setLicenseCategory(LicenseCategory.B)
        store.edit { it[intPreferencesKey("plan_days_${LicenseCategory.B.vehicle.key}")] = 5 }
        assertEquals(StudyPlan(weekdays = 0b0011111), settings.studyPlan.first())
    }

    @Test
    fun repetitionQueueStartsWithFrequentMistakes() = runTest {
        addQuestions()
        settings.setLicenseCategory(LicenseCategory.B)
        val today = LocalDate.now().toEpochDay()
        answer("8-0", correct = false)
        answer("8-1", correct = false)
        answer("8-1", correct = true)
        answer("8-1", correct = false)
        assertEquals(listOf("8-1", "8-0"), progress.observeDueForReview().first())

        val before = progress.getReviewCard("8-0")
        answer("8-0", correct = true)
        assertEquals(today + 1, progress.setDoubtful("8-0", before, doubtful = true).dueEpochDay)
        assertEquals(listOf("8-1"), progress.observeDueForReview().first())
        assertEquals(setOf("8-0", "8-1"), progress.observeReviewCards().first().map { it.questionId }.toSet())
    }
}
