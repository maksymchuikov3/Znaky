package com.znaky.feature.learn

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.znaky.core.designsystem.theme.ZnakyTheme
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import kotlin.random.Random

/** «Знаки й сигнали» of the skipper course: the official words, the search, the game. Pictures go to build/reader-shots. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w393dp-h851dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class WaterSignsTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private val assets = File("src/main/assets")
    private val groups = parseWaterSigns(File(assets, "water/signs.json").readText())
    private val signs = groups.flatMap { it.signs }

    @Test
    fun namesAndPurposesAreTheAnnexesWordForWord() {
        val book = Json { ignoreUnknownKeys = true }.decodeFromString(PdrBook.serializer(), File(assets, "pdr/psvv.json").readText())
        fun norm(s: String) = s.replace(Regex("""\s+"""), " ").trim()
        assertEquals(36, signs.size)
        signs.forEach { sign ->
            val point = book.sections[sign.section - 1].points[sign.at]
            assertEquals(sign.id, sign.index, point.n)
            val official = norm(point.blocks.joinToString(" ") { it.text })
            (sign.about.split("\n") + sign.name).forEach { assertTrue("${sign.id}: $it", norm(it) in official) }
            assertTrue(sign.id, File(assets, sign.image).isFile)
            val grids = listOfNotNull(sign.looks, sign.lights)
            assertTrue(sign.id, grids.isNotEmpty())
            // The headings of the columns are only in the pictures of the tables, all the other words are in the text of the point.
            val rows = grids.flatMap { it.rows }
            val items = rows.flatMap { it.cells }.flatten()
            (sign.notes + rows.flatMap { it.head.split("\n") } + items.map { it.text })
                .forEach { assertTrue("${sign.id}: $it", norm(it) in official) }
            assertTrue(sign.id, items.all { it.image == null || File(assets, it.image).isFile })
        }
    }

    @Test
    fun aCardDrawsTheSignOnce() = signs.forEach { sign ->
        val pictures = sign.looks?.rows.orEmpty().flatMap { it.cells }.flatten().mapNotNull { it.image }
        assertTrue(sign.id, sign.top != pictures.isNotEmpty() || (!sign.top && sign.lights != null))
        if (sign.id != "s06" && sign.id != "s07") assertEquals(sign.id, pictures.distinct(), pictures)
    }

    @Test
    fun theSearchTakesTheIndexAndTheName() {
        assertEquals(listOf("А.1"), signs.filter { it.matches("а.1") }.map { it.index })
        assertEquals(listOf("А.1"), signs.filter { it.matches(" А1 ") }.map { it.index })
        assertTrue(signs.any { it.matches("обгін") })
        assertEquals(signs.size, signs.count { it.matches("") })
    }

    @Test
    fun everyRoundHasOneRightNameAmongDifferentOnes() {
        repeat(50) { seed ->
            val rounds = waterRounds(groups, Random(seed))
            assertEquals(WATER_ROUNDS, rounds.distinctBy { it.sign.id }.size)
            rounds.forEach {
                assertEquals(4, it.names.distinct().size)
                assertTrue(it.sign.name in it.names)
            }
        }
    }

    private enum class Case { LIST, SHORE, DETAILS, LEADING, SEMAPHORE, BUOY, GAME }

    private var case by mutableStateOf(Case.LIST)
    private var dark by mutableStateOf(false)
    private val opened = mutableListOf<String>()

    private fun show() = rule.setContent {
        ZnakyTheme(darkTheme = dark) {
            key(case, dark) {
                Box(Modifier.fillMaxSize().background(ZnakyTheme.colors.surface)) {
                    when (case) {
                        Case.LIST, Case.SHORE -> WaterSigns(groups, {}, { opened += "game" }, { opened += it.index }, startTab = if (case == Case.LIST) 0 else 1)
                        Case.DETAILS -> SignDetails(signs.first()) { opened += "point" }
                        Case.LEADING, Case.SEMAPHORE, Case.BUOY -> Column(Modifier.verticalScroll(rememberScrollState())) {
                            SignDetails(signs.first { it.id == mapOf(Case.LEADING to "b01", Case.SEMAPHORE to "s06", Case.BUOY to "p05")[case] }) {}
                        }
                        Case.GAME -> WaterSignsGame(waterRounds(groups, Random(3)), {}, {})
                    }
                }
            }
        }
    }

    private fun save(name: String) {
        repeat(4) { Thread.sleep(150); rule.waitForIdle() }
        val view = rule.activity.window.decorView
        val bmp = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        rule.runOnUiThread { view.draw(Canvas(bmp)) }
        File("build/reader-shots").apply { mkdirs() }.resolve("$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test
    fun theCatalogueFindsASign() {
        show()
        rule.onNodeWithText("Назвати знак").performClick()
        assertEquals(listOf("game"), opened)
        rule.onNode(hasSetTextAction()).performTextInput("нема такого")
        rule.onNodeWithText("Такого знака в додатках немає").assertIsDisplayed()
    }

    @Test
    fun aSignOpensInTheSheetAndLeadsToItsPoint() {
        show()
        rule.onNodeWithText("А.1").performClick()
        rule.onNodeWithText("А.1 · ${signs.first().name}").assertIsDisplayed()
        rule.onNodeWithText("Відкрити пункт").performScrollTo().performClick()
        assertEquals(listOf("А.1"), opened)
    }

    @Test
    fun theGameCountsRightNames() {
        case = Case.GAME
        show()
        val rounds = waterRounds(groups, Random(3))
        rounds.forEachIndexed { i, round ->
            rule.onNodeWithText(if (i == 0) round.names.first { it != round.sign.name } else round.sign.name).performClick()
            rule.onNodeWithText(if (i == rounds.lastIndex) "Результат" else "Далі").performClick()
        }
        rule.onNodeWithText("9 із 10").assertIsDisplayed()
    }

    @Test
    fun saveShots() {
        show()
        for (night in listOf(false, true)) for (what in Case.entries) {
            dark = night
            case = what
            save("water-${what.name.lowercase()}-${if (night) "dark" else "light"}")
        }
    }
}
