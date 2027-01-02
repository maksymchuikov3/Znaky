package com.znaky.feature.practice

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.znaky.core.designsystem.component.KeyDetailBlock
import com.znaky.core.designsystem.component.QuestionPhoto
import com.znaky.core.designsystem.theme.ZnakyTheme
import com.znaky.core.domain.repository.Lesson
import com.znaky.core.domain.resume.AfterTest
import com.znaky.core.domain.resume.ResumeTarget
import com.znaky.core.model.Answer
import com.znaky.core.model.ExamBlock
import com.znaky.core.model.KeyDetails
import com.znaky.core.model.Question
import com.znaky.core.model.Topic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** The end of a test, the list of topics and the mark on a photo, 320 dp wide. CI prints the pictures from build/vehicle-shots. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w320dp-h690dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class FinishedTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private var dark by mutableStateOf(false)
    private var fontScale by mutableStateOf(1f)
    private val opened = mutableListOf<String>()

    private fun show(content: @Composable () -> Unit) {
        Settings.Global.putFloat(rule.activity.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
        rule.setContent {
            ZnakyTheme(darkTheme = dark) {
                CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale)) {
                    Box(Modifier.fillMaxSize().background(ZnakyTheme.colors.background)) { content() }
                }
            }
        }
    }

    private fun save(name: String) {
        for (night in listOf(false, true)) for (scale in listOf(1f, 2f)) {
            dark = night
            fontScale = scale
            repeat(3) { Thread.sleep(100); rule.waitForIdle() }
            val view = rule.activity.window.decorView
            val bmp = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
            rule.runOnUiThread { view.draw(Canvas(bmp)) }
            File("build/vehicle-shots").apply { mkdirs() }.let { File(it, "$name-${if (night) "dark" else "light"}-${(scale * 100).toInt()}.png") }.outputStream()
                .use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
        dark = false
        fontScale = 1f
        rule.waitForIdle()
    }

    private val next = ResumeTarget.NextLesson(Lesson("pdr", 17, "Переваги маршрутних транспортних засобів"))
    private val questions = List(10) { Question("q$it", "tr-16", ExamBlock.TRAFFIC_RULES, "Питання $it", listOf(Answer("a", "Так"), Answer("b", "Ні")), "a") }

    /** Mistakes in questions 3 and 7. */
    private fun state(mistakes: Set<Int> = setOf(2, 6), course: Boolean = true) = PracticeUiState(
        title = "Проїзд перехресть", isLoading = false, questions = questions, goal = 10, isFinished = true,
        results = List(10) { it !in mistakes }, given = questions.indices.associate { "q$it" to if (it in mistakes) "b" else "a" } - "q6",
        inCourse = course, after = if (course) AfterTest("Розділ 16. Проїзд перехресть", next) else null,
    )

    private var state by mutableStateOf(state())
    private var reviewed by mutableStateOf(false)

    private fun showEnd() = show {
        Finished(state, reviewed, { opened += "review" }, { opened += "next $it".substringBefore('(') }, { opened += "home" }, { opened += "back" })
    }

    @Test
    fun theMistakesComeFirstThenTheNextTopic() {
        showEnd()
        rule.onNodeWithText("8/10").assertIsDisplayed()
        rule.onNodeWithText("Розділ 16. Проїзд перехресть").assertIsDisplayed()
        rule.onNodeWithText("Розібрати 2 помилки").assertHeightIsAtLeast(48.dp).performClick()
        rule.onNodeWithText("Розділ 17. Переваги маршрутних транспортних засобів").assertExists()
        rule.onNodeWithText("Наступна тема").performClick()
        rule.onNodeWithText("На головну").assertHeightIsAtLeast(48.dp).performClick()
        assertEquals("review", opened.first())
        assertEquals("home", opened.last())
        assertEquals(3, opened.size)
        save("finished")
        reviewed = true
        save("finished-reviewed")
    }

    @Test
    fun withoutMistakesThereIsNothingToGoOver() {
        state = state(emptySet())
        showEnd()
        rule.onNodeWithText("10/10").assertIsDisplayed()
        rule.onNodeWithText("Розібрати", substring = true).assertDoesNotExist()
        rule.onNodeWithText("Наступна тема").assertIsDisplayed()
        save("finished-clean")
    }

    @Test
    fun otherSessionsClose() {
        state = state(course = false)
        showEnd()
        rule.onNodeWithText("Наступна тема").assertDoesNotExist()
        rule.onNodeWithText("Готово").performClick()
        assertEquals(listOf("back"), opened)
        save("finished-other")
    }

    /** The mistakes of this session only, with the answers that were given; an answer that was not kept is not made up. */
    @Test
    fun theReviewHasOnlyTheMistakes() {
        assertEquals(listOf("q2", "q6"), state.mistakes.map { it.id })
        val first = state.reviewOf(0)
        assertEquals("q2", first.current?.id)
        assertEquals("b", first.selectedAnswerId)
        assertEquals("", state.reviewOf(1).selectedAnswerId)
        assertEquals(false, first.isFinished)
    }

    /** The topics without a section of the Rules open the test at once; the note under their name has only published facts. */
    @Test
    fun theOtherTopicsAreNamedAndOpenAtOnce() {
        fun topic(id: String, number: String, title: String, block: ExamBlock, count: Int) = TopicItem(Topic(id, number, title, block, count), null)
        val topics = listOf(
            topic("tr-34", "34", "Дорожня розмітка", ExamBlock.TRAFFIC_RULES, 35),
            topic("rs-35", "35", "Основи безпечного водіння", ExamBlock.ROAD_SAFETY, 171),
            topic("fa-37", "37", "Надання домедичної допомоги", ExamBlock.FIRST_AID, 60),
        )
        show { TopicsList(topics, { opened += it }, {}) }
        rule.onNodeWithText("Інші теми іспиту").assertIsDisplayed()
        rule.onNodeWithText("Не входять до 34 розділів ПДР. На іспиті: безпека руху — 4 питання, будова — 4, домедична допомога — 2.").assertIsDisplayed()
        rule.onNodeWithText("Основи безпечного водіння").performClick()
        assertEquals(listOf("rs-35"), opened)
        save("topics-other")
    }

    @Test
    fun aTopicGoesOnWithWhatWasNotShown() {
        assertEquals(listOf("q8", "q9"), notShown(questions, List(8) { "q$it" }.toSet()).map { it.id })
        assertEquals(questions, notShown(questions, questions.map { it.id }.toSet()))
    }

    @Test
    fun theDetailIsShownOnlyWhenAskedFor() {
        val detail = KeyDetails.all.first()
        // An instructor has not confirmed it yet, so no question shows it.
        assertNull(KeyDetails.of(detail.questionId))
        val photo = BitmapFactory.decodeFile("../../core/data/src/main/assets/content/img/o_14_52.jpeg").asImageBitmap()
        var marked by mutableStateOf(false)
        var zoomed = 0
        show {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                QuestionPhoto(photo, null, detail.takeIf { marked }, { zoomed++ })
                KeyDetailBlock(detail, marked, { marked = !marked })
            }
        }
        rule.onNodeWithContentDescription("Фото до питання").performClick()
        assertEquals(1, zoomed)
        rule.onNodeWithContentDescription("Збільшений фрагмент фото").assertDoesNotExist()
        save("detail-off")
        rule.onNodeWithText("Показати важливу деталь").performClick()
        rule.onNodeWithText("Важлива деталь: суцільна лінія").performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("ПДР п. 34.1").assertExists()
        save("detail-on")
        rule.onNodeWithText("Прибрати позначку").performScrollTo().performClick()
        rule.onNodeWithText("Показати важливу деталь").assertExists()
    }
}
