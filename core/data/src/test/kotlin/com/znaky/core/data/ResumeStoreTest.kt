package com.znaky.core.data

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.znaky.core.data.repository.DataStoreResumeStore
import com.znaky.core.domain.resume.ReadingPlace
import com.znaky.core.domain.resume.StoredPractice
import com.znaky.core.model.ReviewCard
import com.znaky.core.model.Vehicle
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.io.File

/** Every course keeps its own place, and the session comes back with its order and answers. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class ResumeStoreTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val file = File(context.cacheDir, "resume-${System.nanoTime()}.preferences_pb")
    private val data = PreferenceDataStoreFactory.create { file }
    private val store = DataStoreResumeStore(data, context)

    @Test
    fun placesOfTheCoursesAreSeparate() = runTest {
        val car = ReadingPlace("pdr", 16, "16.5", "16.5", 4, asBook = true, savedAtMillis = 10)
        val boat = ReadingPlace("psvv", 3, "3.3.1", "3.3.1", 5, savedAtMillis = 20)
        store.saveReading(Vehicle.CAR, car)
        store.saveReading(Vehicle.BOAT, boat)
        assertEquals(car, store.observeReading(Vehicle.CAR).first())
        assertEquals(boat, store.observeReading(Vehicle.BOAT).first())
        assertNull(store.observeReading(Vehicle.MOTO).first())
    }

    @Test
    fun aPlaceOfTheVersionsWithoutPointsOpensInPoints() = runTest {
        data.edit {
            it[stringPreferencesKey("resume_reading_${Vehicle.CAR.key}")] =
                """{"book":"pdr","section":16,"point":"16.5","label":"16.5","index":4,"asBook":true,"finished":false,"at":10}"""
        }
        assertEquals(ReadingPlace("pdr", 16, "16.5", "16.5", 4, asBook = false, savedAtMillis = 10), store.observeReading(Vehicle.CAR).first())
    }

    @Test
    fun theSessionIsRestoredAndCleared() = runTest {
        val session = StoredPractice(
            mode = "topic", topicId = "tr-16", count = 3, name = "Тест · розділ 16", questionIds = listOf("a", "b", "c", "a"),
            answerOrder = mapOf("a" to listOf("2", "1"), "b" to listOf("1"), "c" to listOf("1")), goal = 3, index = 1, selectedAnswerId = "1",
            results = listOf(false, true, null, null), cardBefore = ReviewCard("b", 2, 20_000), epochDay = 20_000, savedAtMillis = 5,
        )
        val test = session.copy(section = 16)
        store.savePractice(Vehicle.CAR, test)
        store.savePractice(Vehicle.CAR, session.copy(mode = "random"))
        assertEquals("another practice leaves the section test alone", test, store.observePractice(Vehicle.CAR, sectionTest = true).first())
        store.clearPractice(Vehicle.CAR, sectionTest = true)
        assertNull(store.observePractice(Vehicle.CAR, sectionTest = true).first())
        assertEquals("random", store.observePractice(Vehicle.CAR, sectionTest = false).first()?.mode)
    }

    @Test
    fun theFinishedTestsAreKeptByCourse() = runTest {
        store.markTested(Vehicle.CAR, 16)
        store.markTested(Vehicle.CAR, 17)
        assertEquals(setOf(16, 17), store.observeTested(Vehicle.CAR).first())
        assertEquals(emptySet<Int>(), store.observeTested(Vehicle.MOTO).first())
    }

    @Test
    fun theSectionKeptByOlderVersionsIsTheFirstPlace() = runTest {
        context.getSharedPreferences("reader", Context.MODE_PRIVATE).edit().putInt("last:moto:pdr", 8).commit()
        assertEquals(ReadingPlace("pdr", 8), store.observeReading(Vehicle.MOTO).first())
        assertNull(store.observeReading(Vehicle.CAR).first())
    }
}
