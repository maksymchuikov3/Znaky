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
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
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
import com.znaky.core.domain.reminder.ReminderScheduler
import com.znaky.core.domain.repository.SettingsRepository
import com.znaky.core.domain.repository.StudyPlan
import com.znaky.core.domain.repository.WEEKDAYS_MASK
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

    private val scheduled = mutableListOf<Int?>()
    private val reminders = object : ReminderScheduler {
        override fun schedule(minuteOfDay: Int?) { scheduled += minuteOfDay }
        override fun scheduleEvening(minuteOfDay: Int?) = Unit
    }

    private fun viewModel(handle: SavedStateHandle = SavedStateHandle()) = OnboardingViewModel(handle, settings, reminders)

    private fun idle() = shadowOf(Looper.getMainLooper()).idle()

    @Test
    fun theConfirmedChoicesAreSaved() {
        val handle = SavedStateHandle()
        val vm = viewModel(handle)
        vm.select(Vehicle.MOTO)
        vm.start()
        assertEquals(OnboardingStep.PLAN, vm.step.value)
        val date = LocalDate.of(2027, 1, 21)
        vm.plan(date, 45)
        // Closed by the system before the last step: every choice is back, nothing is written.
        val again = viewModel(handle)
        assertEquals(Vehicle.MOTO, again.vehicle.value)
        assertEquals(OnboardingStep.REMINDER, again.step.value)
        idle()
        assertTrue(writes.isEmpty())
        again.finish(7 * 60 + 35, WEEKDAYS_MASK)
        // A second quick tap changes nothing.
        again.finish(null, WEEKDAYS_MASK)
        idle()
        assertEquals(
            listOf(
                "setLicenseCategory" to LicenseCategory.A, "setExamDate" to date.toEpochDay(), "setStudyPlan" to StudyPlan(minutesPerDay = 45),
                "setReminderDays" to WEEKDAYS_MASK, "setReminderAt" to 7 * 60 + 35, "setReminderOffer" to false, "setOnboardingDone" to true,
            ),
            writes,
        )
        assertEquals(listOf<Int?>(7 * 60 + 35), scheduled)
        assertTrue(again.finished.value)
    }

    @Test
    fun noDateAndNoReminderAreMadeUp() {
        val vm = viewModel()
        vm.start()
        vm.plan(null, 25)
        vm.finish(null, WEEKDAYS_MASK)
        idle()
        assertTrue(writes.none { it.first in setOf("setExamDate", "setReminderAt", "setReminderDays") })
        assertTrue(scheduled.isEmpty())
        assertTrue(vm.finished.value)
    }

    @Test
    fun theBoatHasNoPlanStep() {
        val vm = viewModel()
        // A date chosen for the car is not carried over to the boat.
        vm.start()
        vm.plan(LocalDate.of(2027, 1, 21), 45)
        vm.back()
        vm.back()
        assertEquals(OnboardingStep.VEHICLE, vm.step.value)
        vm.select(Vehicle.BOAT)
        vm.start()
        assertEquals(OnboardingStep.REMINDER, vm.step.value)
        vm.finish(null, WEEKDAYS_MASK)
        idle()
        assertTrue(writes.none { it.first in setOf("setExamDate", "setStudyPlan") })
    }

    @Test
    fun wheelsStayInsideTheRealDates() {
        val day = LocalDate.of(2027, 1, 31)
        assertEquals(LocalDate.of(2027, 2, 28), wheelDate(day, today, month = 2))
        assertEquals(today, wheelDate(LocalDate.of(2027, 12, 3), today, year = 2026))
        assertEquals(LocalDate.of(2028, 12, 26), wheelDate(LocalDate.of(2027, 12, 31), today, year = 2028))
    }

    @Test
    fun theButtonNamesTheDate() {
        val plans = mutableListOf<Pair<LocalDate?, Int>>()
        show { OnboardingScreen(vehicle, {}, {}, step = OnboardingStep.PLAN, onPlan = { d, m -> plans += d to m }, today = today) }
        rule.onNodeWithText("Обрати 26 січня").assertIsDisplayed()
        rule.onNodeWithText("31 день до іспиту").assertIsDisplayed()
        rule.onNodeWithContentDescription("День").performSemanticsAction(SemanticsActions.SetProgress) { it(20f) }
        rule.onNodeWithContentDescription("45 хвилин на день").performScrollTo().performClick()
        rule.onNodeWithText("Обрати 21 січня").performClick()
        rule.onNodeWithText("Без дати").performClick()
        assertEquals(listOf(LocalDate.of(2027, 1, 21) to 45, null to 45), plans)
    }

    /** Maks, 2026-12-28: the sheet does not jump between the steps. */
    @Test
    fun theSheetHasOneHeightOnEveryStep() {
        var step by mutableStateOf(OnboardingStep.VEHICLE)
        show { OnboardingScreen(vehicle, {}, {}, step = step, today = today) }
        for (scale in listOf(1f, 2f)) {
            fontScale = scale
            val heights = OnboardingStep.entries.map {
                step = it
                rule.waitForIdle()
                rule.onNodeWithTag("onboarding-sheet").fetchSemanticsNode().size.height
            }
            assertEquals(1, heights.toSet().size)
        }
    }

    @Test
    fun theFirstLaunchReminderCanBeSkipped() {
        val finished = mutableListOf<Int?>()
        show { OnboardingScreen(vehicle, {}, {}, step = OnboardingStep.REMINDER, onFinish = { at, _ -> finished += at }, today = today) }
        rule.onNodeWithText("Нагадувати в будні о 19:00").assertIsDisplayed()
        rule.onNodeWithText("Не зараз").performClick()
        assertEquals(listOf<Int?>(null), finished)
    }

    @Test
    fun theButtonNamesTheCourse() {
        var started = 0
        show { OnboardingScreen(vehicle, { vehicle = it }, { started++ }) }
        rule.onNodeWithContentDescription("Автомобіль. Категорія B").assertIsSelected()
        rule.onNodeWithText("Почати з категорії\u00A0B").assertIsDisplayed()
        rule.onNodeWithContentDescription("Човен. Маломірні судна").performClick()
        rule.onNodeWithContentDescription("Човен. Маломірні судна").assertIsSelected()
        rule.onNodeWithText("Почати курс для човна").performClick()
        assertEquals(1, started)
    }

    @Test
    fun everythingIsReachableWithTheLargestFont() {
        fontScale = 2f
        show { OnboardingScreen(vehicle, { vehicle = it }, {}) }
        rule.onNodeWithText("Почати з категорії\u00A0B").assertIsDisplayed()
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
    fun theReminderNamesItsDays() {
        var accepted: Pair<Int, Int>? = null
        show { Sheet { ReminderChoice(false, {}, { h, d -> accepted = h to d }, {}) } }
        rule.onNodeWithText("Нагадувати в будні о 19:00").assertIsDisplayed()
        rule.onNodeWithContentDescription("Субота").performClick()
        rule.onNodeWithContentDescription("Неділя").performClick()
        rule.onNode(hasText("Нагадувати щодня о 19:00") and hasClickAction()).performClick()
        assertEquals(19 * 60 to 0b1111111, accepted)
    }

    @Test
    fun anyMinuteIsChosenOnTheWheels() {
        var accepted: Pair<Int, Int>? = null
        show { Sheet { ReminderChoice(false, {}, { at, d -> accepted = at to d }, {}) } }
        rule.onNodeWithContentDescription("Години").performSemanticsAction(SemanticsActions.SetProgress) { it(7f) }
        rule.onNodeWithContentDescription("Хвилини").performSemanticsAction(SemanticsActions.SetProgress) { it(35f) }
        rule.onNode(hasText("Нагадувати в будні о 07:35") and hasClickAction()).performClick()
        assertEquals(7 * 60 + 35 to WEEKDAYS_MASK, accepted)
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
        val done = ResumeTarget.TodayLesson(5)
        assertNull(homePrompt(Vehicle.CAR, checkDate = false, offerReminder = true, resume = ResumeTarget.Start(null)))
        assertEquals(HomePrompt.REMINDER, homePrompt(Vehicle.CAR, checkDate = false, offerReminder = true, resume = done))
        assertEquals(HomePrompt.CHECK_DATE, homePrompt(Vehicle.CAR, checkDate = true, offerReminder = true, resume = done))
        assertNull(homePrompt(Vehicle.CAR, checkDate = false, offerReminder = false, resume = done))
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
                    "reminder" -> Sheet { ReminderChoice(false, {}, { _, _ -> }, {}) }
                    "time" -> TimeChoice(19 * 60 + 35, "Час нагадування", {}, {})
                    "blocked" -> Sheet { ReminderChoice(true, {}, { _, _ -> }, {}) }
                    "plan" -> OnboardingScreen(vehicle, {}, {}, step = OnboardingStep.PLAN, today = today)
                    "remind" -> OnboardingScreen(vehicle, {}, {}, step = OnboardingStep.REMINDER, today = today)
                    else -> OnboardingScreen(vehicle, {}, {})
                }
            }
        }
        for (night in listOf(false, true)) {
            dark = night
            page = "start"
            for (v in Vehicle.entries) { vehicle = v; save("start-${v.key}-${if (night) "dark" else "light"}") }
            for (p in listOf("plan", "remind")) for (v in Vehicle.entries) {
                if (OnboardingStep.PLAN !in v.steps && p == "plan") continue
                page = p
                vehicle = v
                save("$p-${v.key}-${if (night) "dark" else "light"}")
            }
            for (p in listOf("date", "check", "reminder", "time", "blocked")) { page = p; save("$p-${if (night) "dark" else "light"}") }
        }
    }

    @Test
    fun saveLargeFontShots() {
        var step by mutableStateOf(OnboardingStep.VEHICLE)
        show { OnboardingScreen(vehicle, {}, {}, step = step, today = today) }
        for (scale in listOf(1f, 2f)) {
            fontScale = scale
            for (s in OnboardingStep.entries) { step = s; save("${s.name.lowercase()}-320-${(scale * 100).toInt()}") }
        }
    }
}
