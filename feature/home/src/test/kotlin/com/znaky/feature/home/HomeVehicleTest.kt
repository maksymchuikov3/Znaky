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
import com.znaky.core.model.LicenseCategory
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Home shows the chosen vehicle only and has nothing to switch it with. Pictures go to build/vehicle-shots. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w320dp-h690dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HomeVehicleTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private var dark by mutableStateOf(false)
    private var fontScale by mutableStateOf(1f)
    private var category by mutableStateOf(LicenseCategory.B)
    private var exams by mutableStateOf(3)
    private var plan by mutableStateOf(HomePlan(examDate = 20_000, daysLeft = 24, readiness = 38, learned = 21, answeredToday = 12, todayTarget = 40))
    private val opened = mutableListOf<HomeSection>()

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
                                plan = plan.copy(examsTaken = exams),
                                counts = HomeCounts(questions = if (category.isWater) 0 else 1762, due = 5, saved = 3),
                                started = true, lessons = LessonProgress(3, 14),
                            ),
                            tileOrder = emptyList(),
                            onOpenSection = { opened += it },
                            onOpenTopic = {},
                            onStart = { it(null) },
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
        rule.onNodeWithContentDescription("Активний курс: Автомобіль. Категорія B · 34 розділи ПДР. Готовність до іспиту, 38%").assertIsDisplayed().assertHasNoClickAction()
        listOf("Авто", "Мото", "Човен").forEach { rule.onAllNodesWithText(it).assertCountEquals(0) }
        category = LicenseCategory.A
        rule.onNodeWithContentDescription("Активний курс: Мотоцикл. Категорії A і A1 · 34 розділи ПДР. Готовність до іспиту, 38%").assertIsDisplayed()
    }

    @Test
    fun theBoatHasLessonsAndNoExam() {
        category = LicenseCategory.BOAT
        rule.onNodeWithContentDescription("Пройдено 3 з 14 уроків, 21%", substring = true).assertIsDisplayed()
        listOf("Пробний іспит", "До іспиту 24 дні", "Дата іспиту").forEach { rule.onAllNodesWithText(it).assertCountEquals(0) }
        rule.onNodeWithText("Продовжити курс").performClick()
        assertEquals(listOf(HomeSection.LEARN), opened)
    }

    @Test
    fun beforeTheFirstMockExamTheRingCountsLearnedQuestions() {
        exams = 0
        rule.onNodeWithContentDescription("Вивчено питань, 21%", substring = true).assertIsDisplayed()
        rule.onAllNodesWithText("Готовність", substring = true).assertCountEquals(0)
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
