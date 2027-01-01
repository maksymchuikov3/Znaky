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
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.znaky.core.designsystem.component.RuleTarget
import com.znaky.core.designsystem.theme.ZnakyTheme
import com.znaky.core.domain.repository.BoatCourse
import com.znaky.core.domain.repository.BoatLesson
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

    /** The lessons of the skipper course: the list, a card and the way to the clause. */
    @Test
    fun boatCourse() {
        val course = parseWaterCourse(app.assets.open("courses/boat.json").bufferedReader().use { it.readText() })
        val progress = BoatCourse(course.lessons.mapIndexed { i, l -> BoatLesson(l.id, l.title, l.cards.size, done = i < 2) }, course.lessons[2].id, 1)
        var lesson by mutableStateOf<Pair<String, Int>?>(null)
        var target: RuleTarget? = null
        var seen = -1
        var finished = 0
        walk({
            val open = lesson
            if (open == null) BoatLessons(course, progress, onBack = {}) { id, card -> lesson = id to card }
            else BoatLessonCards(3, course.lessons[2], open.second, onBack = {}, onCard = { seen = it }, onFinish = { finished++; lesson = null }, onOpenTheory = { target = it })
        }) {
            shot("boat-course")
            rule.onNodeWithText("Картка 2 з ${course.lessons[2].cards.size}").assertIsDisplayed()
            tap(course.lessons[2].title)
            assertEquals("the lesson opens on the card it was left at", course.lessons[2].id to 1, lesson)
            settle()
            rule.onNodeWithText(course.lessons[2].cards[1].title).assertIsDisplayed()
            shot("boat-lesson")
            rule.onAllNodesWithText("Відкрити пункт").onFirst().performScrollTo().performClick()
            assertEquals(course.lessons[2].cards[1].quotes[0].point, target?.point)
            repeat(course.lessons[2].cards.size - 2) { tap("Далі") }
            settle()
            assertEquals(course.lessons[2].cards.lastIndex, seen)
            tap("Завершити урок")
            settle()
            rule.onNodeWithText("Уроки").assertIsDisplayed()
        }
        assertEquals(2, finished)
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
        walk({ OverviewScreen("car", {}, {}, {}, {}, viewModel = model) }) {
            shot("blocks")
            tap("Деталі")
            shot("catalogue")
            tap("Схема")
            shot("catalogue-schema")
        }
    }

    /** From a block to a part, through its topics to the end. */
    @Test
    fun blocks() {
        val book = BlockContent.load(app)
        val block = book.blocks.getValue("halma")
        var topic by mutableStateOf<String?>(null)
        var done by mutableStateOf(emptySet<String>())
        var target: RuleTarget? = null
        walk({
            val open = topic
            if (open == null) BlockScreen(book, block, done, onBack = {}, onTopic = { topic = it }, onTest = {})
            else TopicScreen(book, block, open, onBack = { topic = null }, onNext = { done = done + topicKey(open); topic = it }, onPrevious = { topic = it }, onLesson = {}, onOpenTheory = { target = it })
        }) {
            done = emptySet()
            shot("block")
            tap("Дискові гальма")
            shot("block-topic")
            rule.onNodeWithText("Відкрити в теорії").performScrollTo()
            shot("block-topic-end")
            rule.onNodeWithText("Відкрити в теорії").performClick()
            assertEquals(31, target?.section)
            block.topics.drop(1).forEach { tap("Далі: ${book.topics.getValue(it).title}") }
            tap("Завершити блок")
            settle()
            assertEquals(block.topics.map(::topicKey).toSet(), done)
            rule.onNodeWithText("7 / 7").assertExists()
        }
    }

    @Test
    fun overviewLesson() {
        val model = OverviewViewModel(app)
        walk({ OverviewLessonScreen("car-0-0", {}, {}, model) }) { shot("lesson") }
    }
}
