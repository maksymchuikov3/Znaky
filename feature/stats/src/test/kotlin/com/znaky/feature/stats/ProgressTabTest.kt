package com.znaky.feature.stats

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
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.znaky.core.designsystem.theme.ZnakyTheme
import com.znaky.core.domain.readiness.ReadinessCalculator
import com.znaky.core.domain.repository.Lesson
import com.znaky.core.domain.repository.LessonProgress
import com.znaky.core.domain.resume.ResumeTarget
import com.znaky.core.model.ExamResult
import com.znaky.core.model.LicenseCategory
import com.znaky.core.model.TopicProgress
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** The progress of a course on a 320 dp screen, up to the largest phone font. CI prints the pictures from build/vehicle-shots. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w320dp-h820dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ProgressTabTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private enum class Case { STUDYING, FIRST_LAUNCH, ONE_EXAM, FAILED, INTERRUPTED, BOAT }

    private var dark by mutableStateOf(false)
    private var fontScale by mutableStateOf(1f)
    private var category by mutableStateOf(LicenseCategory.B)
    private var case by mutableStateOf(Case.STUDYING)
    private val opened = mutableListOf<String>()
    private val resumed = mutableListOf<ResumeTarget>()
    private val start = ResumeTarget.Start(Lesson("pdr", 1, "Загальні положення"))

    private val exams = listOf(17, 18, 19, 18, 18).mapIndexed { i, correct ->
        ExamResult(i.toLong(), i * 86_400_000L, i * 86_400_000L, 20, correct, 20 - correct, correct >= 18)
    }
    private val section = TopicRow("tr-01", "1", "Загальні положення", 0f)

    private fun profile(new: Boolean) = ProfileState(
        examDate = null, daysLeft = if (new) null else 24, dueToday = if (new) 0 else 23, accuracy = if (new) 0 else 92,
        answered = if (new) 0 else 1524, totalQuestions = 1762,
        strong = emptyList(), learning = emptyList(), weak = emptyList(), notStarted = listOf(section),
    )

    private val left = ExamResult(1, 1, 60_001, 20, 5, 0, false)

    /** Counted by the real calculator, so the screen and the rule cannot drift apart. */
    private fun stats(what: Case): StatsUiState {
        val calculator = ReadinessCalculator()
        val taken = when (what) {
            Case.ONE_EXAM -> exams.takeLast(1)
            Case.FAILED -> listOf(ExamResult(1, 1, 60_001, 20, 14, 3, false))
            Case.INTERRUPTED -> listOf(left)
            Case.FIRST_LAUNCH, Case.BOAT -> emptyList()
            Case.STUDYING -> exams
        }
        val known = when (what) { Case.FIRST_LAUNCH -> 0; Case.STUDYING -> 1322; else -> 881 }
        return StatsUiState(
            readiness = calculator.calculate(taken, listOf(TopicProgress("t", 1762, known, known))),
            week = emptyList(), streak = 0, recentExams = taken, weakTopics = emptyList(),
            mistakes = if (what == Case.FIRST_LAUNCH) 0 else if (what == Case.FAILED) 3 else 23,
            lastFailed = what == Case.FAILED,
        )
    }

    @Before
    fun show() {
        Settings.Global.putFloat(rule.activity.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
        rule.setContent {
            ZnakyTheme(darkTheme = dark) {
                CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale)) {
                    Box(Modifier.fillMaxSize().background(ZnakyTheme.colors.background).verticalScroll(rememberScrollState()).padding(vertical = 16.dp)) {
                        key(dark, fontScale, case, category) {
                            if (case == Case.BOAT) BoatProgress(LessonProgress(2, 14)) { opened += "course" }
                            else ProgressTab(
                                profile(case == Case.FIRST_LAUNCH), stats(case), category,
                                resume = start, onResume = { resumed += it },
                                onOpenRepetition = { opened += "repetition" }, onOpenTopics = { opened += "topics" },
                                onMock = { opened += "mock" }, onMistakes = { opened += "mistakes" },
                            )
                        }
                    }
                }
            }
        }
    }

    private fun save(name: String) {
        repeat(3) { Thread.sleep(150); rule.waitForIdle() }
        val view = rule.activity.window.decorView
        val bmp = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        rule.runOnUiThread { view.draw(Canvas(bmp)) }
        File("build/vehicle-shots").apply { mkdirs() }.let { File(it, "$name.png") }.outputStream()
            .use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test
    fun figuresOpenWhatIsBehindThem() {
        rule.onNodeWithContentDescription("84 зі 100").assertIsDisplayed()
        rule.onNodeWithText("Охоплено питань").performScrollTo().assertHeightIsAtLeast(48.dp).performClick()
        rule.onNodeWithText("На повторення").performScrollTo().performClick()
        // Past exams and the plan are in «Іспит».
        rule.onNodeWithText("Складено пробних іспитів").performScrollTo().performClick()
        assertEquals(listOf("topics", "repetition", "mock"), opened)
        rule.onNodeWithText("План підготовки").assertDoesNotExist()
    }

    /** On an ordinary phone the words stand next to the ring, and the vehicle stays clear of them. */
    @Test
    @Config(sdk = [34], qualifiers = "w390dp-h820dp-xhdpi")
    fun wordsStandNextToTheRing() {
        val ring = rule.onNodeWithContentDescription("84 зі 100").getUnclippedBoundsInRoot()
        val title = rule.onNodeWithText("Індекс підготовки").getUnclippedBoundsInRoot()
        assertTrue(title.left > ring.right && title.top < ring.bottom)
        for (night in listOf(false, true)) for (what in listOf(LicenseCategory.B, LicenseCategory.A, LicenseCategory.BOAT)) {
            dark = night
            category = what
            case = if (what == LicenseCategory.BOAT) Case.BOAT else Case.STUDYING
            rule.waitForIdle()
            save("progress-wide-${what.name.lowercase()}-${if (night) "dark" else "light"}")
        }
        category = LicenseCategory.B
        case = Case.FIRST_LAUNCH
        rule.waitForIdle()
        save("progress-wide-first-dark")
        case = Case.ONE_EXAM
        for (night in listOf(false, true)) {
            dark = night
            rule.waitForIdle()
            save("progress-wide-one-exam-${if (night) "dark" else "light"}")
        }
        case = Case.STUDYING
        rule.onNodeWithText("Як рахуємо?").assertHeightIsAtLeast(48.dp).performClick()
        rule.onNodeWithText("+54").assertIsDisplayed()
        rule.onNodeWithText("+30").assertIsDisplayed()
        rule.onNodeWithText("а не прогнозом результату", substring = true).assertExists()
    }

    @Test
    fun noScoreBeforeTheFirstExam() {
        case = Case.FIRST_LAUNCH
        rule.onNodeWithContentDescription("Оцінки ще немає").assertIsDisplayed()
        rule.onNodeWithText("Як рахуємо?").assertDoesNotExist()
        // The same step as on home; the exam is not offered yet.
        rule.onNodeWithText("Розділ 1. Загальні положення").assertExists()
        rule.onNodeWithText("Пройти пробний іспит", substring = true).assertDoesNotExist()
        rule.onNodeWithText("Почати навчання").performScrollTo().performClick()
        assertEquals(listOf<ResumeTarget>(start), resumed)
    }

    @Test
    fun aPreliminaryRatingAsksForAnotherExam() {
        case = Case.ONE_EXAM
        rule.onNodeWithContentDescription("Попередньо 74 зі 100").assertIsDisplayed()
        rule.onNodeWithText("Пройти пробний іспит · 2 із 3").performScrollTo().assertHeightIsAtLeast(48.dp).performClick()
        assertEquals(listOf("mock"), opened)
        rule.onNodeWithText("Як рахуємо?").performScrollTo().performClick()
        rule.onNodeWithText("1 із 3").assertExists()
    }

    @Test
    fun aFailedExamLeadsToItsMistakes() {
        case = Case.FAILED
        rule.onNodeWithText("Розібрати 3 помилки").performScrollTo().performClick()
        rule.onNodeWithText("Новий іспит").performScrollTo().performClick()
        assertEquals(listOf("mistakes", "mock"), opened)
    }

    @Test
    fun aFullRatingLeadsToTheMistakes() {
        rule.onNodeWithText("Розібрати 23 помилки").performScrollTo().performClick()
        assertEquals(listOf("mistakes"), opened)
    }

    @Test
    fun anInterruptedExamGivesNoRating() {
        case = Case.INTERRUPTED
        rule.onNodeWithContentDescription("Оцінки ще немає").assertIsDisplayed()
        rule.onNodeWithText("Пройти пробний іспит · 1 із 3").assertExists()
    }

    @Test
    fun boatShowsLessonsOnly() {
        case = Case.BOAT
        rule.onNodeWithContentDescription("14%").assertIsDisplayed()
        rule.onNodeWithText("2 із 14").assertIsDisplayed()
        rule.onNodeWithText("Індекс підготовки").assertDoesNotExist()
        rule.onNodeWithText("Продовжити курс").performScrollTo().performClick()
        assertEquals(listOf("course"), opened)
    }

    @Test
    fun saveShots() {
        for (night in listOf(false, true)) for (scale in listOf(1f, 2f)) for (what in Case.entries) {
            dark = night
            fontScale = scale
            case = what
            rule.waitForIdle()
            save("progress-${what.name.lowercase()}-${if (night) "dark" else "light"}-${(scale * 100).toInt()}")
        }
    }
}
