package com.znaky.feature.home

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.SavedStateHandle
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.znaky.core.designsystem.component.AppName
import com.znaky.core.designsystem.component.TimeChoice
import com.znaky.core.designsystem.component.reminderTime
import com.znaky.core.designsystem.theme.ZnakyTheme
import com.znaky.core.designsystem.theme.ZnakyType
import com.znaky.core.domain.repository.Lesson
import com.znaky.core.domain.repository.SettingsRepository
import com.znaky.core.domain.resume.ResumeTarget
import com.znaky.core.model.LicenseCategory
import com.znaky.core.model.Vehicle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.lang.reflect.Proxy
import java.time.LocalDate

/** The first launch and what home asks later, on a 320 dp screen. Pictures go to build/onboarding-shots. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w320dp-h690dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class OnboardingTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private var dark by mutableStateOf(false)
    private var fontScale by mutableStateOf(1f)
    private var vehicle by mutableStateOf(Vehicle.CAR)
    private val today = LocalDate.of(2026, 12, 26)

    private fun show(content: @Composable () -> Unit) {
        Settings.Global.putFloat(rule.activity.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
        rule.setContent {
            ZnakyTheme(darkTheme = dark) {
                CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale)) {
                    Box(Modifier.fillMaxSize().background(ZnakyTheme.colors.surface)) { content() }
                }
            }
        }
    }

    @Composable
    private fun Sheet(content: @Composable () -> Unit) {
        Box(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) { content() }
    }

    private fun save(name: String) {
        repeat(3) { Thread.sleep(150); rule.waitForIdle() }
        val view = rule.activity.window.decorView
        val bmp = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        rule.runOnUiThread { view.draw(Canvas(bmp)) }
        File("build/onboarding-shots").apply { mkdirs() }.let { File(it, "$name.png") }.outputStream()
            .use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    /** Writes made through the settings, by name. */
    private val writes = mutableListOf<Pair<String, Any?>>()
    private val settings = Proxy.newProxyInstance(javaClass.classLoader, arrayOf(SettingsRepository::class.java)) { _, method, args ->
        writes += method.name to args?.firstOrNull()
        Unit
    } as SettingsRepository

    private fun viewModel(handle: SavedStateHandle = SavedStateHandle()) = OnboardingViewModel(handle, settings)

    private fun idle() = shadowOf(Looper.getMainLooper()).idle()

    /** The first launch asks only for the vehicle; the date and the reminder come on home after a lesson. */
    @Test
    fun onlyTheVehicleIsAskedFor() {
        val handle = SavedStateHandle()
        viewModel(handle).select(Vehicle.MOTO)
        // Closed by the system before the button: the choice is back, nothing is written.
        val again = viewModel(handle)
        assertEquals(Vehicle.MOTO, again.vehicle.value)
        idle()
        assertTrue(writes.isEmpty())
        again.start()
        // A second quick tap changes nothing.
        again.start()
        idle()
        assertEquals(
            listOf("setLicenseCategory" to LicenseCategory.A, "setPlanOffer" to true, "setReminderOffer" to true, "setOnboardingDone" to true),
            writes,
        )
        assertTrue(again.finished.value)
    }

    @Test
    fun theBoatHasNoPlan() {
        val vm = viewModel()
        vm.select(Vehicle.BOAT)
        vm.start()
        idle()
        assertTrue("setPlanOffer" to false in writes)
    }

    @Test
    fun theVehicleIsChosen() {
        var started = 0
        show { OnboardingScreen(vehicle, { vehicle = it }, { started++ }) }
        rule.onNodeWithContentDescription("Автомобіль. Категорія B").assertIsSelected()
        rule.onNodeWithText("Далі").assertIsDisplayed()
        rule.onNodeWithContentDescription("Човен. Маломірні судна").performClick()
        rule.onNodeWithContentDescription("Човен. Маломірні судна").assertIsSelected()
        rule.onNodeWithText("Далі").performClick()
        assertEquals(1, started)
    }

    @Test
    fun everythingIsReachableWithTheLargestFont() {
        fontScale = 2f
        show { OnboardingScreen(vehicle, { vehicle = it }, {}) }
        rule.onNodeWithText("Далі").assertIsDisplayed()
        rule.onNodeWithText("Умовами користування", substring = true).assertIsDisplayed()
        rule.onNodeWithContentDescription("Човен. Маломірні судна").performScrollTo().assertIsDisplayed()
    }

    /** Home, the first launch and the opening screen: one whole line, never cut. */
    @Test
    fun theNameFitsWithTheLargestFont() {
        fontScale = 2f
        var size by mutableStateOf(32)
        show {
            // The width left for the name on home, next to the settings button.
            Box(Modifier.width(236.dp)) { AppName(ZnakyType.largeTitle.copy(fontSize = size.sp), Color.Black) }
        }
        for (s in listOf(32, 40)) {
            size = s
            rule.waitForIdle()
            val layouts = mutableListOf<TextLayoutResult>()
            rule.onNodeWithText("Старт ПДР").performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
            assertEquals(1, layouts.single().lineCount)
            assertFalse(layouts.single().hasVisualOverflow)
        }
        save("name-320-200")
    }

    @Test
    fun theDateIsSavedOnlyByTheButton() {
        var saved: LocalDate? = null
        show { Sheet { ExamDateChoice(today, null, { saved = it }, {}) } }
        rule.onNodeWithText("Зберегти").assertIsNotEnabled()
        rule.onNodeWithContentDescription("25 грудня, п’ятниця").assertIsNotEnabled()
        rule.onNodeWithContentDescription("Наступний місяць").performClick()
        rule.onNodeWithContentDescription("21 січня, четвер").performClick()
        assertNull(saved)
        rule.onNodeWithText("Зберегти 21 січня").performClick()
        assertEquals(LocalDate.of(2027, 1, 21), saved)
    }

    @Test
    fun theOffersCanBePutOff() {
        val taps = mutableListOf<String>()
        var plan by mutableStateOf(true)
        show {
            Sheet {
                if (plan) PlanOffer({ taps += "date" }, { taps += "later" })
                else ReminderOffer(false, {}, { taps += "on" }, { taps += "off" })
            }
        }
        rule.onNodeWithText("Обрати дату").performClick()
        rule.onNodeWithText("Ще не знаю").performClick()
        plan = false
        rule.onNodeWithText("19:00").assertIsDisplayed()
        rule.onNodeWithText("Увімкнути").performClick()
        rule.onNodeWithText("Не зараз").performClick()
        assertEquals(listOf("date", "later", "on", "off"), taps)
    }

    @Test
    fun aFailedLoadCanBeTriedAgain() {
        var state by mutableStateOf(HomeUiState.ContentError(again = false, loading = false, reason = "x"))
        var tries = 0
        show { LoadFailed(state) { tries++ } }
        rule.onNodeWithText("Збій може бути тимчасовим").assertIsDisplayed()
        rule.onAllNodesWithText("Написати про проблему").assertCountEquals(0)
        save("failed-first")
        rule.onNodeWithText("Спробувати ще раз").performClick()
        state = state.copy(loading = true)
        rule.onNodeWithText("Завантаження…").assertIsNotEnabled()
        state = state.copy(again = true, loading = false)
        rule.onNodeWithText("Написати про проблему").assertIsDisplayed()
        assertEquals(1, tries)
        dark = true
        save("failed-again")
    }

    @Test
    fun theTimeIsTypedInTheClock() {
        var saved: Int? = null
        show { TimeChoice(19 * 60, "Час нагадування", { saved = it }, {}) }
        rule.onNodeWithText("Ввести цифрами").performClick()
        rule.onAllNodes(hasSetTextAction())[0].performTextReplacement("07")
        assertNull(saved)
        rule.onNodeWithText("Зберегти 07:00").performClick()
        assertEquals(7 * 60, saved)
    }

    @Test
    fun theTimeIsReadAsAWord() {
        assertEquals("щодня об 11:05", reminderTime(0b1111111, 11 * 60 + 5))
        assertEquals("у вихідні о 00:30", reminderTime(0b1100000, 30))
    }

    @Test
    fun theClockFitsASmallScreen() {
        var saved: Int? = null
        show { TimeChoice(19 * 60 + 35, "Час нагадування", { saved = it }, {}) }
        rule.onNodeWithText("Скасувати").assertIsDisplayed()
        save("time-320")
        rule.onNodeWithText("Зберегти 19:35").assertIsDisplayed().performClick()
        assertEquals(19 * 60 + 35, saved)
    }

    @Test
    fun homeAsksOneThingAtATime() {
        fun after(section: Int) = ResumeTarget.NextLesson(Lesson("pdr", section, "Загальні положення"))
        val fresh = HomeOffers(plan = true, reminder = true)
        // Nothing before the first lesson is finished.
        assertNull(homePrompt(Vehicle.CAR, fresh, ResumeTarget.Start(null)))
        assertEquals(HomePrompt.PLAN, homePrompt(Vehicle.CAR, fresh, after(2)))
        // The reminder waits for the lesson after that.
        val planned = HomeOffers(reminder = true, offeredAt = after(2).step)
        assertNull(homePrompt(Vehicle.CAR, planned, after(2)))
        assertEquals(HomePrompt.REMINDER, homePrompt(Vehicle.CAR, planned, after(3)))
        // The skipper course has no exam to plan.
        assertEquals(HomePrompt.REMINDER, homePrompt(Vehicle.BOAT, fresh, after(2)))
        assertEquals(HomePrompt.CHECK_DATE, homePrompt(Vehicle.CAR, fresh.copy(checkDate = true), after(2)))
        assertNull(homePrompt(Vehicle.CAR, HomeOffers(), after(2)))
    }

    @Test
    @Config(qualifiers = "w390dp-h800dp-xhdpi")
    fun saveShots() {
        var page by mutableStateOf("start")
        show {
            key(page) {
                when (page) {
                    "date" -> Sheet { ExamDateChoice(today, LocalDate.of(2027, 1, 21), {}, {}) }
                    "check" -> Sheet { CheckDate(LocalDate.of(2027, 1, 19), {}, {}, {}) }
                    "plan" -> Sheet { PlanOffer({}, {}) }
                    "reminder" -> Sheet { ReminderOffer(false, {}, {}, {}) }
                    "time" -> TimeChoice(19 * 60 + 35, "Час нагадування", {}, {})
                    "blocked" -> Sheet { ReminderOffer(true, {}, {}, {}) }
                    else -> OnboardingScreen(vehicle, {}, {})
                }
            }
        }
        for (night in listOf(false, true)) {
            dark = night
            page = "start"
            for (v in Vehicle.entries) { vehicle = v; save("start-${v.key}-${if (night) "dark" else "light"}") }
            for (p in listOf("date", "check", "plan", "reminder", "time", "blocked")) { page = p; save("$p-${if (night) "dark" else "light"}") }
        }
    }

    @Test
    fun saveLargeFontShots() {
        show { OnboardingScreen(vehicle, {}, {}) }
        for (scale in listOf(1f, 2f)) { fontScale = scale; save("vehicle-320-${(scale * 100).toInt()}") }
    }
}
