package com.znaky.feature.home

import android.graphics.Bitmap
import android.graphics.Canvas
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.znaky.core.designsystem.theme.ZnakyTheme
import com.znaky.core.model.Vehicle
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

/** The tour after the first launch, on a 320 dp screen. Pictures go to build/onboarding-shots. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w320dp-h690dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class TourTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private var dark by mutableStateOf(false)
    private var fontScale by mutableStateOf(1f)
    private var vehicle by mutableStateOf(Vehicle.CAR)
    private var page by mutableIntStateOf(0)
    private var done = 0

    @Before
    fun picturesOfTheOtherModule() {
        openTourAsset = { _, path -> File("../car/src/main/assets/$path").inputStream() }
    }

    private fun show(again: Boolean = false, moving: Boolean = false) {
        Settings.Global.putFloat(rule.activity.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, if (moving) 1f else 0f)
        rule.setContent {
            ZnakyTheme(darkTheme = dark) {
                CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale)) {
                    key(vehicle, page) { TourScreen(vehicle, again, { done++ }, startPage = page) }
                }
            }
        }
    }

    /** The next page is composed beside the open one, so the same button can be there twice: only the one on the screen counts. */
    private fun visible(text: String) = rule.onAllNodesWithText(text).let { all ->
        val width = rule.activity.window.decorView.width
        val at = all.fetchSemanticsNodes().indexOfFirst { it.boundsInRoot.width > 0 && it.positionInRoot.x >= 0 && it.positionInRoot.x < width }
        if (at < 0) null else all[at]
    }

    @Test
    fun theButtonLeadsThroughEveryScene() {
        show()
        for (scene in Vehicle.CAR.tour) {
            rule.waitForIdle()
            assertTrue(scene.name, visible(scene.title(Vehicle.CAR)) != null)
            val last = scene == Vehicle.CAR.tour.last()
            assertEquals(!last, visible("Пропустити") != null)
            assertEquals(0, done)
            visible(if (last) "На головну" else "Далі")!!.performClick()
        }
        rule.waitForIdle()
        assertEquals(1, done)
    }

    @Test
    fun theTourCanBeSkippedAtOnce() {
        show()
        visible("Пропустити")!!.performClick()
        assertEquals(1, done)
    }

    @Test
    fun theTourFromTheSettingsEndsWithDone() {
        page = Vehicle.CAR.tour.lastIndex
        show(again = true)
        visible("Готово")!!.performClick()
        assertEquals(1, done)
    }

    @Test
    fun everyCourseSeesItsOwnSections() {
        assertEquals(TourScene.entries.toList(), Vehicle.CAR.tour)
        assertEquals(TourScene.entries.toList(), Vehicle.MOTO.tour)
        assertFalse(TourScene.SITUATIONS in Vehicle.BOAT.tour)
        val boat = Vehicle.BOAT.tour.flatMap { s -> s.facts(Vehicle.BOAT).map { it.title + it.text } + s.title(Vehicle.BOAT) }
        assertTrue(boat.none { "ПДР" in it || "ТЗ" in it || "20 питань" in it })
        for (v in Vehicle.entries) for (s in v.tour) assertEquals(3, s.facts(v).size)
    }

    private fun save(name: String) {
        // The pictures are read on another thread.
        repeat(4) { Thread.sleep(200); rule.waitForIdle() }
        shot(name)
    }

    private fun shot(name: String): Bitmap {
        val view = rule.activity.window.decorView
        val bmp = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        rule.runOnUiThread { view.draw(Canvas(bmp)) }
        File("build/onboarding-shots").apply { mkdirs() }.let { File(it, "$name.png") }.outputStream()
            .use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        return bmp
    }

    @Test
    @Config(qualifiers = "w390dp-h800dp-xhdpi")
    fun saveShots() {
        show()
        for (night in listOf(false, true)) {
            dark = night
            for (v in Vehicle.entries) for (i in v.tour.indices) {
                vehicle = v
                page = i
                save("tour-${v.key}-${i + 1}-${if (night) "dark" else "light"}")
            }
        }
    }

    /** The clock of the pictures runs: frames of every scene differ from one second to the next. */
    @Test
    fun thePicturesMove() {
        // Before the content: the clock of the pictures never stops, so waiting for it would not end.
        rule.mainClock.autoAdvance = false
        show(moving = true)
        for (i in Vehicle.CAR.tour.indices) {
            page = i
            rule.mainClock.advanceTimeByFrame()
            // The pictures are read on another thread, the clock of the scene goes on by the frames below.
            repeat(4) { Thread.sleep(200); rule.mainClock.advanceTimeBy(100) }
            val frames = List(3) { n ->
                rule.mainClock.advanceTimeBy(1_100)
                shot("tour-move-${i + 1}-${n + 1}")
            }
            assertFalse("scene $i", frames[0].sameAs(frames[1]))
        }
    }

    @Test
    fun saveSmallShots() {
        show()
        for (scale in listOf(1f, 2f)) {
            fontScale = scale
            for (i in Vehicle.CAR.tour.indices) { page = i; save("tour-320-${i + 1}-${(scale * 100).toInt()}") }
        }
    }
}
