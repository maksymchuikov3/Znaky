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
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.znaky.core.designsystem.theme.ZnakyTheme
import com.znaky.core.domain.plan.ExamPlanner
import com.znaky.core.domain.plan.DailyGoal
import com.znaky.core.domain.plan.PlanDayKind
import com.znaky.core.domain.plan.ScheduleOption
import com.znaky.core.domain.plan.StudyDay
import com.znaky.core.domain.plan.StudyState
import com.znaky.core.domain.repository.StudyPlan
import com.znaky.core.domain.repository.WEEKDAYS_MASK
import com.znaky.core.model.ExamBlock
import com.znaky.core.model.Topic
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.LocalDate

/** «План підготовки» on a 320 dp screen, up to the largest phone font. CI prints the pictures from build/vehicle-shots. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w320dp-h820dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PlanScreenTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private enum class Case { LESSON, MISSED, FIRST, REST, DONE, MOCK, EXAM, CALENDAR, UPDATE, SETTINGS }

    private var dark by mutableStateOf(false)
    private var fontScale by mutableStateOf(1f)
    private var case by mutableStateOf(Case.LESSON)
    private val opened = mutableListOf<String>()
    private var applied: ScheduleOption? = null
    private var saved: Pair<Long?, StudyPlan>? = null

    private val monday = LocalDate.of(2026, 12, 28).toEpochDay()
    private val exam = LocalDate.of(2027, 1, 21).toEpochDay()
    private val weekdays = StudyPlan(weekdays = WEEKDAYS_MASK, minutesPerDay = 30)

    private fun day(today: Long, state: StudyState, examDay: Long? = exam, plan: StudyPlan = weekdays, active: Set<Long> = emptySet()): StudyDay {
        val kind = ExamPlanner.kind(today, today, examDay, plan, active)
        return StudyDay(
            today = today, kind = kind, goal = if (kind == PlanDayKind.STUDY) ExamPlanner.goal(state, plan) else DailyGoal(),
            state = state, plan = plan, exam = examDay, activeDays = active,
            topic = Topic("16", "16", "Проїзд перехресть", ExamBlock.TRAFFIC_RULES),
            nextTopic = Topic("17", "17", "Переваги маршрутних транспортних засобів", ExamBlock.TRAFFIC_RULES),
        )
    }

    private val week = (monday..monday + 4).toSet()

    private fun state(case: Case): PlanUiState = planUiState(
        when (case) {
            Case.LESSON, Case.SETTINGS -> day(monday, StudyState(300, newToday = 15, reviewPool = 10, repeatedToday = 3), active = setOf(monday))
            Case.MISSED, Case.UPDATE, Case.CALENDAR -> day(monday + 8, StudyState(200, reviewPool = 10), active = week)
            Case.FIRST -> day(monday, StudyState(1762), examDay = null, plan = StudyPlan())
            Case.REST -> day(monday + 5, StudyState(200), active = week)
            Case.DONE -> day(monday, StudyState(300, newToday = 20, reviewPool = 10, repeatedToday = 10), active = setOf(monday))
            Case.MOCK -> day(exam - 3, StudyState(0), active = week)
            Case.EXAM -> day(exam, StudyState(0), active = week)
        },
        mistakes = 4,
    )

    @Before
    fun show() {
        Settings.Global.putFloat(rule.activity.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
        rule.setContent {
            ZnakyTheme(darkTheme = dark) {
                CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale)) {
                    key(dark, fontScale, case) {
                        val p = state(case)
                        if (case == Case.SETTINGS) PlanSettings(p.day, onBack = {}) { date, plan -> saved = date to plan }
                        else Box(Modifier.fillMaxSize().background(ZnakyTheme.colors.background).verticalScroll(rememberScrollState()).padding(vertical = 16.dp)) {
                            when (case) {
                                Case.CALENDAR -> PlanCalendar(p)
                                Case.UPDATE -> ScheduleChoice(p, onApply = { applied = it }, onDismiss = {})
                                else -> PlanToday(
                                    p, onLesson = { opened += "lesson" }, onMistakes = { opened += "mistakes" }, onMock = { opened += "mock" },
                                    onOpenSettings = { opened += "settings" }, onCalendar = { opened += "calendar" }, onUpdate = { opened += "update" },
                                )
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
    fun oneLessonForToday() {
        rule.onNodeWithText("Проїзд перехресть").assertIsDisplayed()
        rule.onNodeWithText("Залишилося 12 питань · ≈ 12 хв").assertIsDisplayed()
        rule.onNodeWithText("До іспиту 24 дні").assertIsDisplayed()
        rule.onNodeWithText("Оновити графік").assertDoesNotExist()
        rule.onNodeWithText("Продовжити навчання").assertHeightIsAtLeast(48.dp).performClick()
        rule.onNodeWithText("Весь план").performScrollTo().performClick()
        rule.onNodeWithText("Час і дні навчання").performScrollTo().performClick()
        assertEquals(listOf("lesson", "calendar", "settings"), opened)
    }

    @Test
    fun missedLessonIsCaughtUpOnlyAfterApply() {
        case = Case.MISSED
        rule.onNodeWithText("Пропущено 4 січня").performScrollTo().performClick()
        assertEquals(listOf("update"), opened)
        case = Case.UPDATE
        rule.onNodeWithText("Додати суботу, 9 січня").assertIsDisplayed()
        rule.onNodeWithText("30 хв на день · 180 із 200 питань").assertIsDisplayed()
        rule.onNodeWithText("Займатися по 33 хв").performClick()
        assertEquals(null, applied)
        rule.onNodeWithText("Застосувати").performScrollTo().performClick()
        assertEquals(ScheduleOption.LongerDays(33), applied)
    }

    @Test
    fun keepingTheScheduleStopsTheOffer() {
        val p = state(Case.MISSED)
        val kept = p.day.plan.with(p.options.last(), p.day.today, p.missed?.toEpochDay())
        assertEquals(null, planUiState(p.day.copy(plan = kept), 0).missed)
    }

    @Test
    fun otherDaysHaveOneActionToo() {
        case = Case.FIRST
        rule.onNodeWithText("Почати заняття").assertIsDisplayed()
        rule.onNodeWithText("Дата іспиту").performScrollTo().assertIsDisplayed()
        case = Case.REST
        rule.onNodeWithText("Наступне заняття — у понеділок, 4 січня").assertIsDisplayed()
        case = Case.DONE
        rule.onNodeWithText("Заняття завершено").assertIsDisplayed()
        case = Case.MOCK
        rule.onNodeWithText("Почати пробний іспит").performClick()
        case = Case.EXAM
        rule.onNodeWithText("Повторити помилки").performClick()
        assertEquals(listOf("mock", "mistakes"), opened)
    }

    @Test
    fun settingsNeedADayAndShowTheForecast() {
        case = Case.SETTINGS
        rule.onNodeWithText("20 нових питань за заняття").performScrollTo().assertIsDisplayed()
        rule.onNodeWithContentDescription("15 хвилин").performScrollTo().performClick()
        rule.onNodeWithText("Обрати 30 хв").performScrollTo().performClick()
        val days = listOf("Понеділок", "Вівторок", "Середа", "Четвер", "П’ятниця")
        days.forEach { rule.onNodeWithContentDescription(it).performScrollTo().performClick() }
        rule.onNodeWithText("Потрібен хоча б один день").assertExists()
        rule.onNodeWithText("Зберегти план").performClick()
        assertEquals(null, saved)
        rule.onNodeWithContentDescription("Субота").performScrollTo().performClick()
        rule.onNodeWithText("Зберегти план").performClick()
        assertEquals(exam to StudyPlan(weekdays = 0b0100000, minutesPerDay = 30), saved)
    }

    @Test
    fun saveShots() {
        for (night in listOf(false, true)) for (scale in listOf(1f, 2f)) for (what in Case.entries) {
            dark = night
            fontScale = scale
            case = what
            rule.waitForIdle()
            save("plan-${what.name.lowercase()}-${if (night) "dark" else "light"}-${(scale * 100).toInt()}")
        }
    }
}
