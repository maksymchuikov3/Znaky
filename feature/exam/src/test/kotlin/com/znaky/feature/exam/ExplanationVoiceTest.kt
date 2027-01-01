package com.znaky.feature.exam

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.speech.tts.TextToSpeech
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.znaky.core.designsystem.component.ExplanationContent
import com.znaky.core.designsystem.component.LocalExplanationVoice
import com.znaky.core.designsystem.theme.ZnakyTheme
import com.znaky.core.model.Answer
import com.znaky.core.model.ExamBlock
import com.znaky.core.model.Question
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowTextToSpeech
import org.robolectric.util.ReflectionHelpers
import java.io.File
import java.util.Locale

/** «Озвучення пояснень»: silent while off; when on, an explanation is read once as it opens. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w393dp-h851dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ExplanationVoiceTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private val tts get() = shadowOf(ShadowTextToSpeech.getLastTextToSpeechInstance())
    private val said: List<String> get() = ReflectionHelpers.getField<List<String>>(tts, "spokenTextList").toList()

    private fun q(id: String, ref: String) = Question(
        id = id, topicId = "t", block = ExamBlock.TRAFFIC_RULES, text = "Питання",
        answers = listOf(Answer("a", "Заборонено"), Answer("b", "Дозволено")), correctAnswerId = "b", ruleRefs = listOf(ref),
    )

    private val rules = mapOf("15.9 е)" to "Зупинка забороняється: … е) ближче 30 м від посадкових майданчиків;", "9.4" to "Дозволяється.")
    private var question by mutableStateOf(q("o-1", "15.9 е)"))
    private var active by mutableStateOf(true)

    private fun open(voice: Boolean, ukrainian: Boolean = true) {
        if (ukrainian) ShadowTextToSpeech.addLanguageAvailability(Locale.forLanguageTag("uk-UA"))
        rule.setContent {
            ZnakyTheme(darkTheme = false) {
                CompositionLocalProvider(LocalExplanationVoice provides voice) {
                    Box(Modifier.fillMaxSize().background(ZnakyTheme.colors.background).padding(16.dp)) {
                        ExplanationContent(question, rules, active = active, onOpenTheory = {})
                    }
                }
            }
        }
        rule.waitForIdle()
        if (voice) {
            rule.runOnUiThread { tts.onInitListener.onInit(TextToSpeech.SUCCESS) }
            idle()
        }
    }

    private fun idle() { shadowOf(Looper.getMainLooper()).idle(); rule.waitForIdle() }

    private val first = listOf(
        "Правильна відповідь: Дозволено", "ПДР пункт 15.9 е)", "Зупинка забороняється:", "е) ближче 30 м від посадкових майданчиків;",
    )

    @Test
    fun offMeansNoVoiceAtAll() {
        open(voice = false)
        rule.onNodeWithText("Чому так?").assertIsDisplayed()
        rule.onNodeWithText("Слухати").assertDoesNotExist()
        assertNull(ShadowTextToSpeech.getLastTextToSpeechInstance())
    }

    @Test
    fun readOnceAndRepeatedOnRequest() {
        open(voice = true)
        assertEquals(first, said)
        rule.onNodeWithText("Повторити").assertIsDisplayed()
        save("voice-on")
        rule.onNodeWithText("Повторити").performClick()
        idle()
        assertEquals(first + first, said)
    }

    /** The card that fades out already holds the next question: its answer must not be said. */
    @Test
    fun theNextAnswerIsNotGivenAway() {
        open(voice = true)
        rule.runOnUiThread { active = false; question = q("o-2", "9.4") }
        idle()
        assertEquals(first, said)
        rule.runOnUiThread { active = true }
        idle()
        assertEquals(first + listOf("Правильна відповідь: Дозволено", "ПДР пункт 9.4", "Дозволяється."), said)
    }

    @Test
    fun withoutAUkrainianVoiceTheCardSaysSo() {
        open(voice = true, ukrainian = false)
        rule.onNodeWithText("Український голос недоступний").assertIsDisplayed()
        rule.onNodeWithText("Завантажити голос").assertIsDisplayed()
        save("voice-missing")
    }

    private fun save(name: String) {
        rule.waitForIdle()
        val view = rule.activity.window.decorView
        val bmp = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        rule.runOnUiThread { view.draw(Canvas(bmp)) }
        File("build/review-shots").apply { mkdirs() }.resolve("$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
