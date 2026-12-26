package com.znaky.feature.practice

import android.graphics.Bitmap
import android.graphics.Canvas
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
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
import com.znaky.core.designsystem.theme.ZnakyTheme
import com.znaky.core.domain.repository.LessonProgress
import com.znaky.core.model.Answer
import com.znaky.core.model.ExamBlock
import com.znaky.core.model.LicenseCategory
import com.znaky.core.model.Question
import com.znaky.core.model.ReviewCard
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.LocalDate

/** «Повторення» on a 320 dp screen, up to the largest phone font. CI prints the pictures from build/vehicle-shots. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w320dp-h820dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class RepetitionScreenTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private enum class Case { QUEUE, FEW, DONE, FIRST, BOAT, TOPICS, RIGHT, DOUBT, WRONG, FINISHED }

    private var dark by mutableStateOf(false)
    private var fontScale by mutableStateOf(1f)
    private var case by mutableStateOf(Case.QUEUE)
    private val opened = mutableListOf<String>()

    private val monday = LocalDate.of(2026, 12, 28)
    private val day = monday.toEpochDay()
    private val now = LocalDate.now().toEpochDay()

    private val actions = RepetitionActions(
        onStart = { count, topic -> opened += "start $count $topic" }, onExtra = { opened += "extra" }, onLesson = { opened += "lesson" },
        onCourse = { opened += "course" }, onMistakes = { opened += "mistakes" }, onTopics = { opened += "topics" },
    )

    private fun cards(box: Int, due: Long, count: Int) = List(count) { ReviewCard("$box-$due-$it", box, due) }

    private val later = listOf(9, 4, 11, 6, 3, 7).flatMapIndexed { i, n -> cards(3, day + 1 + i, n) }

    private fun state(case: Case): RepetitionState {
        val today = when (case) {
            Case.QUEUE, Case.TOPICS -> cards(1, day - 1, 8) + cards(3, day - 2, 12) + cards(6, day, 3)
            Case.FEW -> cards(1, day, 2) + cards(2, day, 1)
            else -> emptyList()
        }
        val boat = case == Case.BOAT
        return repetitionState(
            today = monday,
            category = if (boat) LicenseCategory.entries.first { it.isWater } else LicenseCategory.B,
            cards = if (case == Case.FIRST || boat) emptyList() else today + later,
            dueTopics = today.mapIndexed { i, _ -> if (i % 3 == 0) "15" to "Розділ 15 · Зупинка і стоянка" else "16" to "Розділ 16 · Проїзд перехресть" },
            mistakes = today.count { it.box == 1 },
            secondsPerQuestion = 60,
            lessons = if (boat) LessonProgress(2, 14) else null,
        )
    }

    private val question = Question(
        id = "q", topicId = "12", block = ExamBlock.TRAFFIC_RULES,
        text = "З якою максимальною швидкістю дозволено рух водієві зі стажем менш ніж два роки?",
        answers = listOf(Answer("a", "60 км/год"), Answer("b", "70 км/год"), Answer("c", "80 км/год")),
        correctAnswerId = "b", ruleRefs = listOf("12.6 б)"),
    )

    private fun session(case: Case): PracticeUiState {
        val wrong = case == Case.WRONG
        return PracticeUiState(
            mode = PracticeMode.REVIEW, isLoading = false, goal = 5,
            questions = List(5) { question } + if (wrong) listOf(question) else emptyList(),
            results = listOf(!wrong, null, null, null, null) + if (wrong) listOf(null) else emptyList(),
            selectedAnswerId = if (wrong) "a" else "b",
            rules = mapOf("12.6 б)" to "Поза населеними пунктами дозволяється рух із швидкістю: … б) транспортним засобам, якими керують водії із стажем до 2 років, - не більше 70 км/год;"),
            cards = mapOf("q" to ReviewCard("q", 3, now)),
            cardAfter = when (case) {
                Case.DOUBT -> ReviewCard("q", 3, now + 1)
                Case.WRONG -> ReviewCard("q", 1, now)
                else -> ReviewCard("q", 4, now + 7)
            },
            doubtful = case == Case.DOUBT,
        )
    }

    @Before
    fun show() {
        Settings.Global.putFloat(rule.activity.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
        rule.setContent {
            ZnakyTheme(darkTheme = dark) {
                CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale)) {
                    key(dark, fontScale, case) {
                        Box(Modifier.fillMaxSize().background(ZnakyTheme.colors.background)) {
                            when (case) {
                                Case.RIGHT, Case.DOUBT, Case.WRONG -> QuestionPage(
                                    session(case), question, bookmarked = false, onAnswer = {}, onNext = { opened += "next" }, onOpenTheory = {},
                                    onDoubtful = { opened += "doubt $it" }, modifier = Modifier.fillMaxSize(),
                                )
                                Case.FINISHED -> ReviewFinished(
                                    PracticeUiState(goal = 5, results = listOf(true, true, false, true, true, true), isFinished = true, dueLeft = 18, nextDueDay = now + 1),
                                    now, onMore = { opened += "more" }, onDone = { opened += "done" },
                                )
                                else -> Box(Modifier.verticalScroll(rememberScrollState()).padding(vertical = 16.dp)) {
                                    if (case == Case.TOPICS) RepetitionTopics(state(case), actions)
                                    else RepetitionContent(state(case), actions, onByTopic = { opened += "by topic" })
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private fun save(name: String) {
        repeat(3) { Thread.sleep(100); rule.waitForIdle() }
        val view = rule.activity.window.decorView
        val bmp = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        rule.runOnUiThread { view.draw(Canvas(bmp)) }
        File("build/vehicle-shots").apply { mkdirs() }.let { File(it, "$name.png") }.outputStream()
            .use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test
    fun oneSessionForToday() {
        rule.onNodeWithText("23 питання").assertIsDisplayed()
        rule.onNodeWithText("Спершу 8 помилок · ≈ 23 хв").assertIsDisplayed()
        rule.onNodeWithText("40 питань").assertIsDisplayed()
        rule.onNodeWithContentDescription("Завтра, 9 питань").assertExists()
        rule.onNodeWithText("Почати повторення").assertHeightIsAtLeast(48.dp).performClick()
        rule.onNodeWithText("Лише 5 питань").assertHeightIsAtLeast(48.dp).performClick()
        rule.onNodeWithText("Помилки").performScrollTo().performClick()
        rule.onNodeWithText("За темою").performScrollTo().performClick()
        case = Case.TOPICS
        rule.onNodeWithText("Розділ 15 · Зупинка і стоянка").performClick()
        assertEquals(listOf("start null null", "start 5 null", "mistakes", "by topic", "start null 15"), opened)
    }

    @Test
    fun otherStatesHaveOneActionToo() {
        case = Case.FEW
        rule.onNodeWithText("3 питання").assertIsDisplayed()
        rule.onNodeWithText("Лише 5 питань").assertDoesNotExist()
        case = Case.DONE
        rule.onNodeWithText("Наступне повторення — завтра, 9 питань").assertIsDisplayed()
        rule.onNodeWithText("Додаткова практика").performClick()
        case = Case.FIRST
        rule.onNodeWithText("Почати заняття").performClick()
        case = Case.BOAT
        rule.onNodeWithText("Продовжити курс").performClick()
        assertEquals(listOf("extra", "lesson", "course"), opened)
    }

    @Test
    fun answerShowsTheNextDateAndTakesDoubt() {
        case = Case.RIGHT
        rule.onNodeWithText("Планове повторення").assertExists()
        rule.onNodeWithText("Через 7 днів").assertExists()
        rule.onNodeWithText("80 км/год").assertDoesNotExist()
        rule.onNodeWithText("Є сумнів у відповіді").performScrollTo().assertHeightIsAtLeast(48.dp).performClick()
        case = Case.DOUBT
        rule.onNodeWithText("Завтра").assertExists()
        case = Case.WRONG
        rule.onNodeWithText("Наприкінці заняття").assertExists()
        rule.onNodeWithText("Є сумнів у відповіді").assertDoesNotExist()
        case = Case.FINISHED
        rule.onNodeWithText("4 із 5 правильно").assertIsDisplayed()
        rule.onNodeWithText("Ще 5 питань").performClick()
        assertEquals(listOf("doubt true", "more"), opened)
    }

    @Test
    fun doubtIsAskedOnlyWhenItChangesTheDate() {
        val s = session(Case.RIGHT)
        assertTrue(s.canDoubt(now))
        assertFalse(s.copy(cardAfter = ReviewCard("q", 2, now + 1)).canDoubt(now))
        assertTrue(session(Case.DOUBT).canDoubt(now))
    }

    @Test
    fun saveShots() {
        for (night in listOf(false, true)) for (scale in listOf(1f, 2f)) for (what in Case.entries) {
            dark = night
            fontScale = scale
            case = what
            rule.waitForIdle()
            save("repeat-${what.name.lowercase()}-${if (night) "dark" else "light"}-${(scale * 100).toInt()}")
        }
    }
}
