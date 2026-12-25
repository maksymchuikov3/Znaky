package com.znaky.feature.car

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.znaky.core.designsystem.component.RuleTarget
import com.znaky.core.designsystem.theme.ZnakyTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Pictures of every screen of «Будова» in both themes (build/sheet-shots), taken while walking through them. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w393dp-h852dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SectionShotsTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private var dark by mutableStateOf(false)
    private var opened: SectionLesson? = null
    private val app = ApplicationProvider.getApplicationContext<Application>()

    private fun walk(content: @Composable () -> Unit, steps: () -> Unit) {
        rule.setContent { key(dark) { ZnakyTheme(darkTheme = dark) { SectionTheme(content) } } }
        for (night in listOf(false, true)) {
            dark = night
            rule.waitForIdle()
            steps()
        }
    }

    private fun settle() = repeat(6) { Thread.sleep(100); rule.mainClock.advanceTimeBy(200); rule.waitForIdle() }

    private fun tap(text: String) {
        settle()
        rule.onNodeWithText(text).performClick()
    }

    private fun shot(name: String) {
        settle()
        val view = rule.activity.window.decorView
        val bmp = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        rule.runOnUiThread { view.draw(Canvas(bmp)) }
        val out = File("build/sheet-shots").apply { mkdirs() }
        File(out, "budova-$name-${if (dark) "dark" else "light"}.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test
    fun anatomy() {
        val lessons = lessonsByKind(OverviewContent.load(app))
        walk({
            AnatomyScreen(
                "ice", shelf = LessonShelf(lessons, setOf("car-0-0", "car-1-0"), "car-0-1"), onBack = {},
                onOpenLesson = { opened = it }, onOpenCourse = {}, onOpenGlossary = {},
            )
        }) {
            shot("list")
            tap("Уроки")
            rule.onNodeWithText("Продовжити").assertIsDisplayed()
            shot("lessons")
            rule.onNodeWithText("Продовжити").performClick()
            assertEquals("car-0-1", opened?.id)
            tap("Деталі")
            tap("Двигун внутрішнього згоряння")
            shot("part")
            tap("Повний опис")
            shot("full")
        }
    }

    /** The official clause under a part, with the link to the theory. */
    @Test
    fun quote() {
        var target: RuleTarget? = null
        val shelf = LessonShelf(lessonsByKind(OverviewContent.load(app)))
        walk({ AnatomyScreen("moto", shelf = shelf, onBack = {}, onOpenLesson = {}, onOpenCourse = {}, onOpenGlossary = {}, onOpenTheory = { target = it }) }) {
            settle()
            rule.onNodeWithContentDescription("Знайти деталь").performTextInput("підніжка")
            tap("Підніжка-стоянка")
            tap("Повний опис")
            settle()
            rule.onNodeWithText("Відкрити в теорії").performScrollTo()
            shot("quote")
            rule.onNodeWithText("Відкрити в теорії").performClick()
            assertEquals(15, target?.section)
        }
    }

    @Test
    fun partLesson() {
        walk({ rememberAnatomyData()?.let { PartLesson("ice", it, "engine", {}) {} } }) { shot("mini") }
    }

    @Test
    fun topic() {
        val model = OverviewViewModel(app)
        walk({ CarTopicScreen("regen", 0, {}, {}, model) }) { shot("topic") }
    }

    @Test
    fun overview() {
        val model = OverviewViewModel(app)
        walk({ OverviewScreen("car", {}, {}, {}, {}, model) }) {
            shot("catalogue")
            tap("Схема")
            shot("catalogue-schema")
        }
    }

    @Test
    fun overviewLesson() {
        val model = OverviewViewModel(app)
        walk({ OverviewLessonScreen("car-0-0", {}, {}, model) }) { shot("lesson") }
    }
}
