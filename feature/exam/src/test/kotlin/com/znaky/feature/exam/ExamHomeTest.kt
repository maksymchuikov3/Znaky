package com.znaky.feature.exam

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.znaky.core.designsystem.theme.ZnakyTheme
import com.znaky.core.domain.exam.ExamRules
import com.znaky.core.model.OfficialSource
import com.znaky.core.model.Vehicle
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.LocalDate

/** The «Іспит» tab on a 320 dp screen, up to the largest phone font. CI prints the pictures from build/review-shots. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w320dp-h820dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ExamHomeTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private val day = 86_400_000L
    private val taken = ExamHomeState(
        Vehicle.CAR, ExamRules.Default, available = true, daysLeft = 24,
        past = listOf(
            PastExam(1_798_000_000_000L, 19, 20, passed = true),
            PastExam(1_798_000_000_000L - 2 * day, 5, 20, passed = false, interrupted = true),
            PastExam(1_798_000_000_000L - 5 * day, 15, 20, passed = false),
        ),
        bank = OfficialSource("Наказ ГСЦ МВС", "№ 225", LocalDate.of(2025, 10, 29), null, null, null, "https://hsc.gov.ua"),
    )
    private val first = taken.copy(daysLeft = null, past = emptyList())

    private val boat = ExamHomeState(
        Vehicle.BOAT, ExamRules.Boat, available = true, daysLeft = null,
        past = listOf(PastExam(1_798_000_000_000L, 8, 10, passed = true), PastExam(1_798_000_000_000L - 2 * day, 6, 10, passed = false)),
    )

    private var state by mutableStateOf(taken)
    private var interrupted by mutableStateOf(false)
    private var dark by mutableStateOf(false)
    private var fontScale by mutableStateOf(1f)
    private val opened = mutableListOf<String>()

    @Before
    fun show() {
        rule.setContent {
            ZnakyTheme(darkTheme = dark) {
                CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale)) {
                    key(dark, fontScale) { ExamHome(state, interrupted, { opened += "start" }, { opened += "plan" }, { opened += "settings" }, { opened += "sources" }) }
                }
            }
        }
    }

    private fun save(name: String) {
        rule.waitForIdle()
        val view = rule.activity.window.decorView
        val bmp = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        rule.runOnUiThread { view.draw(Canvas(bmp)) }
        File("build/review-shots").apply { mkdirs() }.let { File(it, "$name.png") }.outputStream()
            .use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test
    fun everythingAboutTheExamIsOneTapAway() {
        rule.onNodeWithText("Почати іспит").assertHeightIsAtLeast(48.dp).performClick()
        rule.onNodeWithText("План підготовки").assertHeightIsAtLeast(48.dp).performClick()
        rule.onNodeWithContentDescription("Налаштування").assertHeightIsAtLeast(48.dp).performClick()
        rule.onNodeWithText("Питання ГСЦ МВС").assertHeightIsAtLeast(48.dp).performClick()
        rule.onNodeWithText("Наказ № 225 від 29.10.2025", substring = true).assertIsDisplayed()
        assertEquals(listOf("start", "plan", "settings", "sources"), opened)
        rule.onNodeWithText("Складено · 19 із 20").assertIsDisplayed()
        rule.onNodeWithText("Не складено · 15 із 20").assertIsDisplayed()
        rule.onNodeWithText("Перервано, не враховано").assertIsDisplayed()
    }

    @Test
    fun beforeTheFirstExam() {
        state = first
        rule.onNodeWithText("Обрати дату", substring = true).assertIsDisplayed()
        rule.onNodeWithText("Результати з’являться після першого іспиту").assertIsDisplayed()
    }

    @Test
    fun anExamCutOffByARestartIsExplained() {
        interrupted = true
        rule.onNodeWithText("Попередній іспит перервано").assertIsDisplayed()
        rule.onNodeWithText("Почати іспит").assertIsDisplayed()
    }

    /** Only a part of the real exam can be asked, so nothing on the tab is called an exam but the warning. */
    @Test
    fun theBoatCourseHasATestAndNotAnExam() {
        state = boat
        listOf("Тест", "Тест за правилами", "10 питань, 20 хвилин", "Потрібно 7 правильних", "Це не повний іспит", "8 із 10", "6 із 10")
            .forEach { rule.onNodeWithText(it).assertIsDisplayed() }
        listOf("Іспит", "Пробний іспит", "План підготовки", "Складено", "Не складено").forEach { rule.onNodeWithText(it, substring = it.endsWith("ладено")).assertDoesNotExist() }
        rule.onNodeWithText("Почати тест").assertHeightIsAtLeast(48.dp).performClick()
        assertEquals(listOf("start"), opened)
        interrupted = true
        rule.onNodeWithText("Телефон було перезавантажено. Спробу не враховано").assertIsDisplayed()
        state = boat.copy(past = emptyList())
        rule.onNodeWithText("Результати з’являться після першого тесту").assertExists()
    }

    @Test
    fun saveShots() {
        for (night in listOf(false, true)) for (scale in listOf(1f, 2f)) for ((name, s) in listOf("taken" to taken, "first" to first, "boat" to boat)) {
            dark = night
            fontScale = scale
            state = s
            save("exam-home-$name-${if (night) "dark" else "light"}-${(scale * 100).toInt()}")
        }
    }
}
