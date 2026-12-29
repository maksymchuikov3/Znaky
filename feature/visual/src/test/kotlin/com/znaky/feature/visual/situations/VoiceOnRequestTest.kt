package com.znaky.feature.visual.situations

import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.assertCountEquals
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.media.AudioManager
import android.os.Looper
import android.speech.tts.TextToSpeech
import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.znaky.core.art.Situations3D
import com.znaky.core.designsystem.theme.ZnakyTheme
import com.znaky.core.domain.repository.ProgressRepository
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowTextToSpeech
import org.robolectric.util.ReflectionHelpers
import java.io.File
import java.lang.reflect.Proxy
import java.util.Locale

/** «Ситуації в 3D» on the whole screen: the voice sounds only after a tap and never comes back by itself. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w393dp-h852dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class VoiceOnRequestTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val prefs = context.getSharedPreferences("situations3d", Context.MODE_PRIVATE)
    private val s = Situations3D.byId("right-hand")!!
    private var dark by mutableStateOf(false)
    private var font by mutableFloatStateOf(1f)
    private val tts get() = shadowOf(ShadowTextToSpeech.getLastTextToSpeechInstance())
    private val said: List<String> get() = ReflectionHelpers.getField<List<String>>(tts, "spokenTextList").toList()

    private fun open(ukrainian: Boolean = true, tour: Boolean = false) {
        if (!tour) prefs.edit().putBoolean("__tour_seen", true).commit()
        if (ukrainian) ShadowTextToSpeech.addLanguageAvailability(Locale.forLanguageTag("uk-UA"))
        val repository = Proxy.newProxyInstance(javaClass.classLoader, arrayOf(ProgressRepository::class.java)) { _, method, _ ->
            if (method.name == "observeBookmarks") flowOf(emptyList<String>()) else error(method.name)
        } as ProgressRepository
        val viewModel = SituationsViewModel(context, repository)
        rule.mainClock.autoAdvance = false
        rule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, font)) {
                ZnakyTheme(darkTheme = dark) {
                    SituationScreen(startId = s.id, set = "", onBack = {}, onOpenRule = { _, _ -> }, viewModel = viewModel)
                }
            }
        }
        wait(100)
        rule.runOnUiThread { tts.onInitListener.onInit(TextToSpeech.SUCCESS) }
        wait(100)
    }

    /** Lets [ms] pass on the screen, with the speech engine answering in between. */
    private fun wait(ms: Int) = repeat(ms / 50) {
        rule.mainClock.advanceTimeBy(50)
        shadowOf(Looper.getMainLooper()).idle()
    }

    private fun tap(text: String) { rule.onNodeWithText(text).performScrollTo(); wait(300); rule.onNodeWithText(text).performClick(); wait(200) }
    private fun answer(to: Situations3D.Situation = s) = tap(to.answers[to.correct])

    @Test fun firstLaunchStaysSilent() {
        open(tour = true)
        rule.onNodeWithText("Далі").performClick(); wait(6000)
        rule.onNodeWithText("Далі").performClick(); wait(1000)
        rule.onNodeWithText("Почати").performClick(); wait(200)
        answer()
        wait(4000)
        tap("Приклад ДТП")
        wait(3000)
        assertEquals(emptyList<String>(), said)
    }

    @Test fun tourReadsAloudOnlyWhenAsked() {
        open(tour = true)
        rule.onNodeWithText("Озвучити").performClick(); wait(600)
        assertEquals(listOf(tourSteps(Situations3D.all.size)[0].voice), said)
    }

    @Test fun voiceStartsFromTheFirstLineAndStaysOffWhenMuted() {
        open()
        answer()
        wait(2000)
        tap("Озвучити")
        assertEquals(s.right.cues[0].text, said.single())
        rule.onNodeWithText("Озвучувати наступні ситуації").assertIsOff()
        tap("Вимкнути голос")
        val count = said.size
        wait(12000)
        tap("Приклад ДТП")
        wait(5000)
        assertEquals(count, said.size)
        assertFalse(prefs.getBoolean("__sound", true))
    }

    @Test fun nextSituationIsVoicedOnlyWithTheSwitch() {
        open()
        answer()
        tap("Озвучити")
        assertFalse(prefs.getBoolean("__sound", false))
        tap("Озвучувати наступні ситуації")
        assertTrue(prefs.getBoolean("__sound", false))
        val before = said.size
        rule.onNodeWithText("Наступна ситуація").performClick(); wait(1000)
        assertEquals("a question is never read by itself", before, said.size)
        answer(Situations3D.all[Situations3D.all.indexOf(s) + 1])
        wait(500)
        assertTrue(said.size > before)
    }

    @Test fun interruptedVoiceWaitsForATap() {
        open()
        answer()
        tap("Озвучити")
        // A call takes the audio: the next line is refused, and the breakdown stops.
        val audio = context.getSystemService(AudioManager::class.java)
        shadowOf(audio).setNextFocusRequestResponse(AudioManager.AUDIOFOCUS_REQUEST_FAILED)
        val before = said.size
        wait(8000)
        assertEquals(before, said.size)
        rule.onNodeWithText("Продовжити").performScrollTo().assertIsDisplayed()
        shadowOf(audio).setNextFocusRequestResponse(AudioManager.AUDIOFOCUS_REQUEST_GRANTED)
        wait(3000)
        assertEquals(before, said.size)
        tap("Продовжити")
        wait(500)
        assertTrue(said.size > before)
    }

    @Test fun stepsCanBeOpenedWithoutVoice() {
        open()
        answer()
        rule.onNode(hasContentDescription("Крок 2 із ${s.right.cues.size}", substring = true)).performScrollTo().performClick()
        wait(300)
        assertEquals(emptyList<String>(), said)
    }

    /** Maks, 2026-12-29: without the voice each next step waits for a tap. */
    @Test fun stepsWaitForATap() {
        open()
        answer()
        val steps = s.right.cues.size
        rule.onNodeWithText("Крок 1 із $steps · Важлива деталь").performScrollTo().assertIsDisplayed()
        wait(6000)
        rule.onNodeWithText("Крок 1 із $steps · Важлива деталь").assertIsDisplayed()
        shot("krok-1")
        tap("Далі")
        wait(6000)
        rule.onNodeWithText("Крок 2 із $steps · Траєкторія").performScrollTo().assertIsDisplayed()
        shot("krok-2")
        tap("Повторити")
        tap("Далі")
        wait(6000)
        rule.onNodeWithText("Крок 3 із $steps").assertIsDisplayed()
        rule.onAllNodesWithText("Далі").assertCountEquals(0)
        assertEquals(emptyList<String>(), said)
    }

    @Test fun missingVoiceIsExplained() {
        open(ukrainian = false)
        answer()
        rule.onNodeWithText("Український голос недоступний").performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("Завантажити голос").assertIsDisplayed()
        shot("bez-holosu")
    }

    @Test fun saveShots() {
        open()
        shot("pytannia")
        answer()
        wait(800)
        shot("tykho")
        tap("Озвучити")
        wait(1200)
        shot("holos")
        rule.onNodeWithContentDescription("На весь екран").performClick(); wait(900)
        shot("ekran")
        rule.onNodeWithText("Згорнути").performClick(); wait(300)
        font = 2f
        wait(300)
        rule.mainClock.advanceTimeBy(100)
        shot("shryft200")
    }

    private fun shot(name: String) {
        val out = File("build/situation-shots").apply { mkdirs() }
        for (night in listOf(false, true)) {
            dark = night
            wait(100)
            val view = rule.activity.window.decorView
            val bmp = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
            rule.runOnUiThread { view.draw(Canvas(bmp)) }
            File(out, "holos-$name-${if (night) "dark" else "light"}.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }
}
