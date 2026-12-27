package com.znaky.core.data

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.znaky.core.data.repository.DataStoreSettingsRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.io.File

/** Reminder times are saved to the minute, and the hour saved by earlier versions stays valid. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class ReminderTimeTest {
    private val store = ApplicationProvider.getApplicationContext<Context>().let { context ->
        PreferenceDataStoreFactory.create { File(context.cacheDir, "reminder-${System.nanoTime()}.preferences_pb") }
    }
    private val settings = DataStoreSettingsRepository(store)

    @Test
    fun theHourOfAnEarlierVersionStays() = runTest {
        assertNull(settings.reminderAt.first())
        store.edit { it[intPreferencesKey("reminder_hour")] = 8 }
        assertEquals(8 * 60, settings.reminderAt.first())
        settings.setReminderAt(null)
        assertEquals(8 * 60, settings.lastReminderAt.first())
    }

    @Test
    fun theTimeComesBackAfterSwitchingOff() = runTest {
        assertEquals(19 * 60, settings.lastReminderAt.first())
        settings.setReminderAt(7 * 60 + 35)
        assertEquals(7 * 60 + 35, settings.reminderAt.first())
        settings.setReminderAt(null)
        assertNull(settings.reminderAt.first())
        assertEquals(7 * 60 + 35, settings.lastReminderAt.first())
        settings.setReminderAt(0)
        assertEquals(0, settings.reminderAt.first())
    }

    @Test
    fun theEveningHasItsOwnTime() = runTest {
        assertEquals(20 * 60, settings.eveningAt.first())
        settings.setEveningAt(21 * 60 + 47)
        assertEquals(21 * 60 + 47, settings.eveningAt.first())
        assertNull(settings.reminderAt.first())
    }
}
