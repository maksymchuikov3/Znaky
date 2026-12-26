package com.znaky.feature.exam

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.unit.Density
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.znaky.core.designsystem.theme.ZnakyTheme
import com.znaky.core.domain.exam.ExamRules
import com.znaky.core.domain.exam.ExamSession
import com.znaky.core.model.Answer
import com.znaky.core.model.ExamBlock
import com.znaky.core.model.Question
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** What TalkBack says about the time, and pictures of the exam header and the result in build/review-shots. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w360dp-h740dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ExamTimerTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private var dark by mutableStateOf(false)
    private var fontScale by mutableStateOf(1f)
    private var seconds by mutableStateOf(900)
    private var result by mutableStateOf(false)
    private var note by mutableStateOf(false)

    private val session = ExamSession(
        rules = ExamRules.Default,
        questions = List(20) {
            Question(
                id = "q$it", topicId = "t", block = ExamBlock.TRAFFIC_RULES, text = "Кому дозволено рух у даній ситуації?",
                answers = listOf(Answer("a", "Тільки трамваю"), Answer("b", "Тільки автомобілю"), Answer("c", "Обом транспортним засобам")),
                correctAnswerId = "a",
            )
        },
        startedAtMillis = 0,
        answers = (0..17).filter { it != 11 }.associate { "q$it" to if (it == 3) "b" else "a" },
        currentIndex = 18,
    )

    @Test
    fun timeIsSpokenInWords() {
        assertEquals("Залишилося 20 хвилин", timeLeftText(1200))
        assertEquals("Залишилося 14 хвилин", timeLeftText(899))
        assertEquals("Залишилося 5 хвилин", timeLeftText(300))
        assertEquals("Залишилося 4 хвилини 48 секунд", timeLeftText(288))
        assertEquals("Залишилася 1 хвилина", timeLeftText(60))
        assertEquals("Залишилося 45 секунд", timeLeftText(45))
        assertEquals("Залишилася 1 секунда", timeLeftText(1))
    }

    @Test
    fun saveShots() {
        rule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale)) {
                ZnakyTheme(darkTheme = dark) {
                    Box(Modifier.fillMaxSize().background(ZnakyTheme.colors.background)) {
                        when {
                            note -> InterruptedNote()
                            result -> ExamResultContent(session.tick(1_300_000), ReviewData(), {}, {}, {})
                            else -> RunningExam(session, seconds, {}, {}, {})
                        }
                    }
                }
            }
        }
        shot("timer-1500-light")
        seconds = 288
        shot("timer-0448-light")
        seconds = 45
        shot("timer-0045-light")
        rule.onNodeWithContentDescription("Залишилося 45 секунд").assertIsDisplayed()
        rule.onNodeWithContentDescription("Залишилася остання хвилина. 1 помилка, допускається 2").assertIsDisplayed()
        dark = true
        shot("timer-0045-dark")
        fontScale = 2f
        shot("timer-0045-dark-200")
        fontScale = 1f
        result = true
        shot("timer-result-dark")
        dark = false
        shot("timer-result-light")
        note = true
        shot("timer-interrupted-light")
    }

    private fun shot(name: String) {
        repeat(3) { Thread.sleep(100); rule.waitForIdle() }
        val view = rule.activity.window.decorView
        val bmp = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        rule.runOnUiThread { view.draw(Canvas(bmp)) }
        File("build/review-shots").apply { mkdirs() }.resolve("$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
