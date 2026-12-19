package com.znaky.feature.learn

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import kotlin.random.Random

/** Saves pictures of the sign sprint (longest names, mid-countdown) to build/reader-shots for the pull request. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w393dp-h851dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SignSprintShotsTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun shots() {
        // A round whose options are as long as possible: the hardest case for equal buttons.
        val seed = (0 until 400).maxBy { s -> newRoundOptions(Random(s)).sumOf { it.length } }
        rule.mainClock.autoAdvance = false
        rule.setContent { SignSprintScreen(onBack = {}, random = Random(seed)) }
        val out = File("build/reader-shots").apply { mkdirs() }
        listOf(1500L to "start", (ROUND_SECONDS * 1000L - 1500L) to "end").forEach { (ms, label) ->
            rule.mainClock.advanceTimeBy(ms)
            rule.waitForIdle()
            val view = rule.activity.window.decorView
            val bmp = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
            rule.runOnUiThread { view.draw(Canvas(bmp)) }
            File(out, "sprint-$label.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }
}
