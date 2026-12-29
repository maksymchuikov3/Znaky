package com.znaky.feature.car

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.znaky.core.designsystem.theme.ZnakyTheme
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** The sheet over the 3D model: its stops, and pictures of them in both themes in build/sheet-shots for the pull request. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w393dp-h760dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PartSheetShotsTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private var dark by mutableStateOf(false)
    private var stop by mutableStateOf(SheetStop.Half)
    private var index by mutableIntStateOf(0)
    private var list by mutableStateOf(false)
    private var covered: Dp = 0.dp

    private fun show(): List<AnatomyPart> {
        val data = Json { ignoreUnknownKeys = true }
            .decodeFromString(AnatomyData.serializer(), File("src/main/assets/anatomy/parts.json").readText())
        val parts = data.kinds.getValue("moto").parts.map { data.parts.getValue(it) }
        rule.setContent {
            ZnakyTheme(darkTheme = dark) {
                val look = if (dark) DarkLook else LightLook
                BoxWithConstraints(Modifier.fillMaxSize().background(look.stage)) {
                    PartSheet(
                        part = parts[index], index = index, count = parts.size, look = look, stop = stop, onStop = { stop = it },
                        onStep = { index += it }, onList = { list = true }, onLesson = {}, onRest = { covered = it },
                    )
                }
                if (list) PartList(parts.map { it.name }, index, look, onClose = { list = false }) { index = it; list = false }
            }
        }
        rule.waitForIdle()
        return parts
    }

    private fun shot(name: String) {
        repeat(3) { Thread.sleep(100); rule.waitForIdle() }
        val view = rule.activity.window.decorView
        val bmp = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        rule.runOnUiThread { view.draw(Canvas(bmp)) }
        val out = File("build/sheet-shots").apply { mkdirs() }
        File(out, "sheet-$name-${if (dark) "dark" else "light"}.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test
    fun saveShots() {
        show()
        for (night in listOf(false, true)) {
            dark = night
            for (s in SheetStop.entries) {
                stop = s
                shot(s.name.lowercase())
            }
            stop = SheetStop.Half
            list = true
            shot("list")
            list = false
        }
    }

    @Test
    fun everyStopIsReachable() {
        val parts = show()
        rule.onNodeWithText(parts[0].kid).assertIsDisplayed()
        val half = covered

        rule.onNodeWithText("Повний опис").performClick()
        rule.waitForIdle()
        assertEquals(SheetStop.Full, stop)
        assertEquals("the model keeps its place under the open sheet", half, covered)

        rule.onNodeWithText("Наступна").performClick()
        rule.onNodeWithText(parts[1].name).assertIsDisplayed()

        rule.onNodeWithContentDescription("Згорнути опис").performClick()
        rule.waitForIdle()
        assertEquals(SheetStop.Half, stop)

        rule.onNodeWithText(parts[1].name).performClick()
        rule.waitForIdle()
        assertEquals(SheetStop.Peek, stop)
        assert(covered < half)

        rule.onNodeWithText("Опис деталі").performClick()
        rule.waitForIdle()
        assertEquals(SheetStop.Half, stop)

        // A swipe over the description raises the sheet instead of scrolling the text.
        rule.onNodeWithText(parts[1].kid).performTouchInput { swipeUp(startY = bottom, endY = bottom - 900f) }
        rule.waitForIdle()
        assertEquals(SheetStop.Full, stop)
    }

    @Test
    fun turnHintGivesWayToReset() {
        var turned by mutableStateOf(false)
        var resets = 0
        rule.setContent {
            ZnakyTheme(darkTheme = dark) {
                val look = if (dark) DarkLook else LightLook
                Box(Modifier.fillMaxSize().background(look.stage)) { StageControls(hint = !turned, turned = turned, look = look) { resets++ } }
            }
        }
        rule.onNodeWithText("Модель обертається пальцем").assertIsDisplayed()
        rule.onNodeWithContentDescription("Початковий вигляд").assertDoesNotExist()
        for (night in listOf(false, true)) {
            dark = night
            turned = false
            shot("turn-hint")
            turned = true
            shot("turn-reset")
        }
        rule.onNodeWithText("Модель обертається пальцем").assertDoesNotExist()
        rule.onNodeWithContentDescription("Початковий вигляд").performClick()
        assertEquals(1, resets)
    }
}
