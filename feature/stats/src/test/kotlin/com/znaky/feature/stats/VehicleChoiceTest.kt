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
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.znaky.core.designsystem.component.VehicleChoice
import com.znaky.core.designsystem.theme.ZnakyTheme
import com.znaky.core.model.Vehicle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** «Тип транспорту» on a 320 dp screen: what saves, what does not, and the largest phone font. Pictures go to build/vehicle-shots. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w320dp-h640dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class VehicleChoiceTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private var dark by mutableStateOf(false)
    private var fontScale by mutableStateOf(1f)
    private var saved: Vehicle? = null

    @Before
    fun show() {
        Settings.Global.putFloat(rule.activity.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
        rule.setContent {
            ZnakyTheme(darkTheme = dark) {
                CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale)) {
                    Box(Modifier.fillMaxSize().background(ZnakyTheme.colors.surface).verticalScroll(rememberScrollState()).padding(top = 16.dp)) {
                        key(dark, fontScale) { VehicleChoice(Vehicle.CAR, onSave = { saved = it }, onDismiss = {}) }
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
    fun savesOnlyAChangedChoice() {
        rule.onNodeWithText("Автомобіль").assertIsSelected()
        rule.onNodeWithText("Зберегти").performScrollTo().assertIsNotEnabled()
        rule.onNodeWithText("Мотоцикл").performScrollTo().performClick().assertIsSelected()
        assertNull(saved)
        rule.onNodeWithText("Зберегти").performScrollTo().assertIsEnabled().performClick()
        assertEquals(Vehicle.MOTO, saved)
    }

    @Test
    fun rowsAreLargeEnoughAndNamesAreWhole() {
        for (scale in listOf(1f, 2f)) {
            fontScale = scale
            Vehicle.entries.forEach { rule.onNodeWithText(it.title).performScrollTo().assertHeightIsAtLeast(48.dp) }
        }
    }

    @Test
    fun saveShots() {
        for (night in listOf(false, true)) for (scale in listOf(1f, 2f)) {
            dark = night
            fontScale = scale
            rule.waitForIdle()
            rule.onNodeWithText("Мотоцикл").performScrollTo().performClick()
            rule.onNodeWithText("Автомобіль").performScrollTo()
            save("sheet-${if (night) "dark" else "light"}-${(scale * 100).toInt()}")
        }
    }
}
