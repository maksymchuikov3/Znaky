package com.znaky.feature.visual.situations

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.znaky.core.art.Situations3D
import com.znaky.core.art.Traffic3D
import com.znaky.core.designsystem.art.ArtImage
import com.znaky.core.designsystem.component.AnswerOption
import com.znaky.core.designsystem.component.AnswerState
import com.znaky.core.designsystem.theme.ZnakyTheme
import com.znaky.core.designsystem.theme.ZnakyType
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * The question and the breakdown of «Ситуації в 3D» as laid out on the screen (scene with number
 * badges, legend, key of the scene, question; verdict and «Що показує…»), in both themes, saved to
 * build/situation-shots for the pull request. The scene is drawn still, without the animation clock.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w393dp-h1100dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SituationShotsTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private var dark by mutableStateOf(false)
    private var id by mutableStateOf("x-osie-L-NSWR")
    private var answered by mutableStateOf(false)

    @Test
    fun keysAreFound() {
        assertTrue(SceneKey.of(Situations3D.byId("x-osie-L-NSWR")!!) == SceneKey.Officer("sides", 'W', "до червоного правим боком"))
        assertTrue(SceneKey.of(Situations3D.byId("x-mew-S-ERWL")!!) == SceneKey.Sign("2.1"))
        assertTrue(SceneKey.of(Situations3D.byId("x-lg-L-NSWR")!!) == SceneKey.Light(Traffic3D.Light.GREEN))
        assertTrue(SceneKey.of(Situations3D.byId("right-hand")!!) == SceneKey.Equal)
    }

    /** Step 1 of the breakdown always has something to look at. */
    @Test
    fun everySituationHasItsDetail() {
        for (s in Situations3D.all) for (v in listOf(s.right, s.crash)) for (view in listOf(Traffic3D.View.TICKET, Traffic3D.View.CITY)) {
            val spot = keySpot(s, v, 0f, Traffic3D.camera(s.stage, view, v.play), 720f, 440f)
            assertTrue("${s.id} $view", spot != null && spot[0] in 0f..720f && spot[1] in 0f..440f)
        }
    }

    @Test
    fun saveShots() {
        rule.setContent {
            ZnakyTheme(darkTheme = dark) {
                val c = ZnakyTheme.colors
                val s = Situations3D.byId(id)!!
                val key = SceneKey.of(s)
                Column(Modifier.fillMaxSize().background(c.background).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    val play = s.right.play
                    val t = if (answered) Traffic3D.lastFullFrame(s.stage, play) * 0.6f else 0f
                    ArtImage(null, Modifier.fillMaxWidth().height(236.dp).clip(RoundedCornerShape(26.dp))) {
                        Traffic3D.draw(this, s.stage, play, t, Traffic3D.camera(s.stage, Traffic3D.View.TICKET, play), c.isDark, answered, 0.2f, labels = false, pins = true)
                    }
                    ViewSwitch(0) {}
                    SceneLegend(s)
                    if (!answered) {
                        key?.let { SceneKeyRow(it, onOpen = {}) }
                        Text(s.question, style = ZnakyType.title2, color = c.textPrimary)
                        s.answers.forEachIndexed { i, a -> AnswerOption(i, a, AnswerState.NEUTRAL, enabled = true, onClick = {}) }
                    } else {
                        Verdict(s, (s.correct + 1) % s.answers.size)
                        key?.let { SceneKeyCard(it) }
                    }
                }
            }
        }
        val out = File("build/situation-shots").apply { mkdirs() }
        for ((sid, tag) in listOf("right-hand" to "equal", "x-osie-L-NSWR" to "officer", "x-mew-S-ERWL" to "sign", "roundabout" to "signs", "x-bsw-S-ESNRWR" to "plate", "x-lg-L-NSWR" to "light")) {
            for (ans in listOf(false, true)) {
                if (ans && tag == "light") continue
                for (night in listOf(false, true)) {
                    id = sid; answered = ans; dark = night
                    repeat(3) { Thread.sleep(150); rule.waitForIdle() }
                    val view = rule.activity.window.decorView
                    val bmp = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
                    rule.runOnUiThread { view.draw(Canvas(bmp)) }
                    File(out, "$tag-${if (ans) "rozbir" else "pytannia"}-${if (night) "dark" else "light"}.png").outputStream()
                        .use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
                }
            }
        }
    }
}
