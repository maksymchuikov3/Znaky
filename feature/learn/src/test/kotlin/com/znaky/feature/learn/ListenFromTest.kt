package com.znaky.feature.learn

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** «Слухати» → «З цієї сторінки» reads from the open page; «З початку розділу» from page 1. Saves light/dark shots. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w393dp-h851dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ListenFromTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private val book = runBlocking { PdrText.load(ApplicationProvider.getApplicationContext()) }
    private var colors by mutableStateOf(Paper)
    private var picked: Boolean? = null
    private var pages: List<ReaderPage> = emptyList()

    private fun setScreen(pageNo: Int) = rule.setContent {
        val s = book.sections.first { it.n == 1 }
        BoxWithConstraints(Modifier.fillMaxSize().background(colors.bg)) {
            val density = LocalDensity.current
            val measurer = rememberTextMeasurer()
            val context = LocalContext.current
            val w = (constraints.maxWidth - with(density) { 56.dp.roundToPx() }).coerceAtLeast(1)
            val h = (constraints.maxHeight - with(density) { (56 + 96 + 4).dp.roundToPx() }).coerceAtLeast(1)
            val m = remember(w, h) { PageMetrics(w, h, density, measurer, ReaderStyles(1f, FontFamily.Serif)) }
            val list = remember(m) { buildReaderPages(context, PdrText.PDR, s, s.points.filter { !it.excluded && it.blocks.isNotEmpty() }, m) }
            pages = list
            Column(Modifier.fillMaxSize().padding(horizontal = 28.dp).padding(top = 56.dp), verticalArrangement = Arrangement.spacedBy(PageMetrics.GAP)) {
                list.getOrNull(pageNo)?.pieces?.forEach { ReaderPiece(it, m, colors) }
            }
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.32f)))
            Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)).background(colors.bg).padding(top = 20.dp)) {
                ListenFromContent(pageNo + 1, colors, onDismiss = {}) { picked = it }
            }
        }
    }

    @Test
    fun readsFromTheOpenPage() {
        setScreen(12)
        rule.onNodeWithText("З цієї сторінки").performClick()
        assertEquals(false, picked)
        rule.onNodeWithText("З початку розділу").performClick()
        assertEquals(true, picked)
        val s = book.sections.first { it.n == 1 }
        val fromHere = spokenPages(s, pages, 12)
        assertTrue(fromHere.isNotEmpty() && fromHere.all { it.first >= 12 } && fromHere.first().first == 12)
        assertEquals(0, spokenPages(s, pages, 0).first().first)
        assertTrue(spokenPages(s, pages, 0).any { it.second.startsWith("Пункт 1.1") })
    }

    @Test
    fun saveShots() {
        val out = File("build/reader-shots").apply { mkdirs() }
        setScreen(12)
        for ((c, name) in listOf(Paper to "light", Night to "dark")) {
            colors = c
            repeat(3) { Thread.sleep(100); rule.waitForIdle() }
            val view = rule.activity.window.decorView
            val bmp = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
            rule.runOnUiThread { view.draw(Canvas(bmp)) }
            File(out, "listen-$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }
}
