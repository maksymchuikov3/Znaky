package com.znaky.core.data

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.znaky.core.data.repository.DataStoreSettingsRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.io.File

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class ExplanationVoiceSettingTest {
    private val settings = DataStoreSettingsRepository(
        ApplicationProvider.getApplicationContext<Context>().let { context ->
            PreferenceDataStoreFactory.create { File(context.cacheDir, "voice-${System.nanoTime()}.preferences_pb") }
        },
    )

    @Test
    fun offUntilSwitchedOn() = runTest {
        assertFalse(settings.explanationVoice.first())
        settings.setExplanationVoice(true)
        assertTrue(settings.explanationVoice.first())
    }
}
