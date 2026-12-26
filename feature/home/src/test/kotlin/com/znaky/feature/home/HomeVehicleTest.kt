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
                                plan = HomePlan(examDate = 20_000, daysLeft = 24, readiness = 38, answeredToday = 12, todayTarget = 40),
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
        assertEquals(listOf(HomeSection.LEARN), opened)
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
