package com.znaky.feature.home

import android.graphics.Bitmap
import android.graphics.Canvas
import android.provider.Settings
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
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.znaky.core.designsystem.theme.ZnakyTheme
import com.znaky.core.domain.repository.LessonProgress
import com.znaky.core.domain.resume.ReadingPlace
import com.znaky.core.domain.resume.ResumeTarget
import com.znaky.core.domain.resume.StoredPractice
import com.znaky.core.model.LicenseCategory
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

private val reading = ResumeTarget.Reading(ReadingPlace("pdr", 16, "16.5", "16.5", 4), "Проїзд перехресть")
private val practice = ResumeTarget.Practice(
    StoredPractice(
        mode = "topic", name = "Проїзд перехресть", questionIds = List(20) { "q$it" }, answerOrder = emptyMap(), goal = 20, index = 7,
        results = List(20) { if (it < 7) true else null }, epochDay = 20_000,
    ),
)

/** Home shows the chosen vehicle only and has nothing to switch it with. Pictures go to build/vehicle-shots. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w320dp-h690dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HomeVehicleTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private var dark by mutableStateOf(false)
    private var fontScale by mutableStateOf(1f)
    private var category by mutableStateOf(LicenseCategory.B)
    private val opened = mutableListOf<HomeSection>()
    private val resumed = mutableListOf<ResumeTarget>()
    private var resume by mutableStateOf<ResumeTarget>(reading)

    @Before
    fun show() {
        Settings.Global.putFloat(rule.activity.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
        rule.setContent {
            ZnakyTheme(darkTheme = dark) {
                CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale)) {
                    Box(Modifier.fillMaxSize().background(ZnakyTheme.colors.background)) {
                        HomeScreen(
                            state = HomeUiState.Ready(
                                saved = 3, streak = 2, category = category,
                                plan = HomePlan(examDate = 20_000, daysLeft = 24, readiness = 38, answeredToday = 12, todayTarget = 40),
                                counts = HomeCounts(questions = if (category.isWater) 0 else 1762, due = 5, saved = 3),
                                resume = resume, lessons = LessonProgress(3, 14),
                            ),
                            tileOrder = emptyList(),
                            onOpenSection = { opened += it },
                            onOpenTopic = {},
                            onResume = { resumed += it },
                            onCloseBanner = {}, onTileOrder = {}, onResetTileOrder = {},
                            reorderTipClosed = true, onCloseReorderTip = {},
                        )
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
    fun onlyTheActiveCourseIsShown() {
        resume = ResumeTarget.Start(null)
        rule.onNodeWithContentDescription("Активний курс: Автомобіль. Категорія B · 34 розділи ПДР").assertIsDisplayed().assertHasNoClickAction()
        listOf("Авто", "Мото", "Човен").forEach { rule.onAllNodesWithText(it).assertCountEquals(0) }
        category = LicenseCategory.A
        rule.onNodeWithContentDescription("Активний курс: Мотоцикл. Категорії A і A1 · 34 розділи ПДР").assertIsDisplayed()
    }

    @Test
    fun theBoatHasLessonsAndNoExam() {
        category = LicenseCategory.BOAT
        rule.onNodeWithText("Пройдено 3 з 14 уроків").assertIsDisplayed()
        listOf("Пробний іспит", "38%", "Дата іспиту").forEach { rule.onAllNodesWithText(it).assertCountEquals(0) }
        rule.onNodeWithText("Продовжити курс").performClick()
        assertEquals(listOf<ResumeTarget>(reading), resumed)
        rule.onNodeWithText("Зміст").performClick()
        assertEquals(listOf(HomeSection.LEARN), opened)
    }

    @Test
    fun theButtonNamesThePlaceAndOpensIt() {
        rule.onNodeWithContentDescription("Активний курс: Автомобіль. Проїзд перехресть · п. 16.5").assertIsDisplayed()
        rule.onNodeWithText("Продовжити навчання").performClick()
        assertEquals(listOf<ResumeTarget>(reading), resumed)
        resume = practice
        rule.onNodeWithContentDescription("Активний курс: Автомобіль. Проїзд перехресть · питання 8 із 20").assertIsDisplayed()
        resume = ResumeTarget.TodayLesson(12)
        rule.onNodeWithContentDescription("Активний курс: Автомобіль. Заняття на сьогодні · 12 питань").assertIsDisplayed()
        rule.onNodeWithText("Продовжити навчання").assertIsDisplayed()
    }

    @Test
    fun aNewCourseStarts() {
        resume = ResumeTarget.Start(null)
        rule.onNodeWithContentDescription("Активний курс: Автомобіль. Категорія B · 34 розділи ПДР").assertIsDisplayed()
        rule.onNodeWithText("Почати вчитись").assertIsDisplayed()
        rule.onNodeWithText("Зміст").performClick()
        assertEquals(listOf(HomeSection.RULES), opened)
    }

    @Test
    @Config(qualifiers = "w390dp-h800dp-xhdpi")
    fun saveResumeShots() {
        for ((name, target) in listOf("reading" to reading, "practice" to practice, "today" to ResumeTarget.TodayLesson(12), "start" to ResumeTarget.Start(null))) {
            resume = target
            dark = name == "practice"
            save("resume-$name")
        }
    }

    @Test
    fun saveShots() {
        for (night in listOf(false, true)) for (c in listOf(LicenseCategory.B, LicenseCategory.A, LicenseCategory.BOAT)) for (scale in listOf(1f, 2f)) {
            dark = night
            category = c
            fontScale = scale
            save("home-${c.vehicle.key}-${if (night) "dark" else "light"}-${(scale * 100).toInt()}")
        }
    }
}
