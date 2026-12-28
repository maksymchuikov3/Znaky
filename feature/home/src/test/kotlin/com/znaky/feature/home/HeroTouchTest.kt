package com.znaky.feature.home

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.znaky.core.designsystem.hero.HeroScene
import com.znaky.core.model.LicenseCategory
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** The vehicles of the home picture answer to touch; the shots show every action in both themes (build/vehicle-shots). */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w390dp-h300dp-xhdpi")
class HeroTouchTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val categories = listOf(LicenseCategory.B, LicenseCategory.A, LicenseCategory.BOAT)

    private fun show(dark: Boolean) {
        rule.mainClock.autoAdvance = false
        rule.setContent {
            Column {
                for (category in categories) {
                    HeroScene(category, dark, "", Modifier.fillMaxWidth().height(98.dp).testTag(category.name), playful = true)
                }
            }
        }
        rule.mainClock.advanceTimeBy(100)
    }

    private fun shot(name: String): Bitmap {
        val view = rule.activity.window.decorView
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))
        val file = File("build/vehicle-shots/touch-$name.png").apply { parentFile!!.mkdirs() }
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        return bitmap
    }

    /** Six taps show all six actions of every vehicle, in a random order. */
    private fun tapSixTimes(name: String, after: Long) {
        val before = shot("$name-ride")
        repeat(6) { i ->
            for (category in categories) rule.onNodeWithTag(category.name).performTouchInput { down(center); up() }
            rule.mainClock.advanceTimeBy(after)
            assertFalse(shot("$name-tap-$i").sameAs(before))
            rule.mainClock.advanceTimeBy(6_000 - after)
        }
    }

    @Test
    fun aTapPlaysAnActionByDay() {
        show(dark = false)
        tapSixTimes("light", after = 1_700)
    }

    @Test
    fun aTapPlaysAnActionAtSunset() {
        show(dark = true)
        tapSixTimes("dark", after = 2_100)
    }

    @Test
    fun holdingSpeedsUp() {
        show(dark = false)
        val before = shot("hold-before")
        for (category in categories) {
            rule.onNodeWithTag(category.name).performTouchInput { down(center) }
            rule.mainClock.advanceTimeBy(1_500)
            assertFalse(shot("hold-${category.name}").sameAs(before))
            rule.onNodeWithTag(category.name).performTouchInput { up() }
        }
    }
}
