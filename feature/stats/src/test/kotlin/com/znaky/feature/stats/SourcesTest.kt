package com.znaky.feature.stats

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.znaky.core.designsystem.theme.ZnakyTheme
import com.znaky.core.model.ContentSources
import com.znaky.core.model.LicenseCategory
import com.znaky.core.model.OfficialSource
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.LocalDate

/** «Про базу питань» on a 320 dp screen, up to the largest phone font. Pictures go to build/source-shots. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w320dp-h820dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SourcesTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private fun source(name: String, number: String?, date: String, change: String? = null, changed: String? = null, checked: String? = null, url: String = "https://zakon.rada.gov.ua/x") =
        OfficialSource(name, number, LocalDate.parse(date), change, changed?.let(LocalDate::parse), checked?.let(LocalDate::parse), url)

    private val all = ContentSources(
        version = 23, questions = 2332, questionsByCategory = mapOf(LicenseCategory.B to 1762, LicenseCategory.A to 1795, LicenseCategory.BOAT to 92),
        bank = source("Наказ ГСЦ МВС", "№ 225", "2025-10-29", checked = "2026-12-27", url = "https://hsc.gov.ua/pdr"),
        rules = source("Постанова КМУ", "№ 1306", "2001-10-10", "№ 1238", "2026-10-07", "2026-12-20"),
        documents = listOf(
            source("Наказ МОЗ № 441", null, "2022-03-09"), source("КУпАП", null, "2026-11-15"),
            source("Правила перевезень електротранспортом № 1735", null, "2017-10-28"),
        ),
        boat = listOf(source("Наказ Мінтрансу", "№ 91", "2004-02-16", "№ 767", "2022-10-10"), source("Наказ Мінінфраструктури", "№ 493", "2022-07-07")),
    )

    private var sources by mutableStateOf(all)
    private var category by mutableStateOf(LicenseCategory.B)
    private var today by mutableStateOf(LocalDate.of(2026, 12, 28))
    private var documents by mutableStateOf(false)
    private var dark by mutableStateOf(false)
    private var fontScale by mutableStateOf(1f)
    private val opened = mutableListOf<String>()

    @Before
    fun show() {
        val browser = object : UriHandler {
            override fun openUri(uri: String) { opened += uri }
        }
        rule.setContent {
            ZnakyTheme(darkTheme = dark) {
                CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale), LocalUriHandler provides browser) {
                    key(dark, fontScale, documents) {
                        if (documents) SourceDocuments(sources.documents) {} else Sources(sources, category, today, {}, { opened += "documents" })
                    }
                }
            }
        }
    }

    private fun scrollTo(text: String) {
        rule.onNode(hasScrollToNodeAction()).performScrollToNode(hasText(text, substring = true))
    }

    @Test
    fun theDateOfTheOrderIsNotTheDateOfTheCheck() {
        rule.onNodeWithText("Наказ ГСЦ МВС №\u00A0225", substring = true).assertIsDisplayed()
        rule.onNodeWithText("29.10.2025", substring = true).assertIsDisplayed()
        rule.onNodeWithText("27.12.2026", substring = true).assertIsDisplayed()
        rule.onNodeWithText("1\u00A0762 із 2\u00A0332", substring = true).assertIsDisplayed()
        rule.onNodeWithText("Звірено понад 3 місяці тому", substring = true).assertDoesNotExist()
    }

    @Test
    fun everySourceOpensOnItsOfficialSite() {
        rule.onNodeWithText("Відкрити на hsc.gov.ua").assertHeightIsAtLeast(48.dp).performClick()
        scrollTo("Відкрити на zakon.rada.gov.ua")
        rule.onNodeWithText("Відкрити на zakon.rada.gov.ua").performClick()
        scrollTo("Інші документи")
        rule.onNodeWithText("Інші документи").performClick()
        assertEquals(listOf("https://hsc.gov.ua/pdr", "https://zakon.rada.gov.ua/x", "documents"), opened)
        documents = true
        rule.onNodeWithText("КУпАП").performClick()
        assertEquals(4, opened.size)
    }

    @Test
    fun anOldOrUnknownCheckIsSaid() {
        today = LocalDate.of(2027, 3, 21)
        rule.onNodeWithText("Звірено понад 3 місяці тому", substring = true).assertIsDisplayed()
        sources = all.copy(bank = all.bank.copy(checked = null), rules = all.rules.copy(checked = LocalDate.of(2027, 3, 20)))
        rule.onNodeWithText("Звірено понад 3 місяці тому", substring = true).assertDoesNotExist()
        rule.onNodeWithText("Дату не вказано", substring = true).assertIsDisplayed()
    }

    @Test
    fun theBoatCourseNamesItsOwnTexts() {
        category = LicenseCategory.BOAT
        rule.onNodeWithText("Джерела курсу").assertIsDisplayed()
        rule.onNodeWithText("Наказ Мінтрансу №\u00A091", substring = true).assertIsDisplayed()
        rule.onNodeWithText("Наказ ГСЦ МВС", substring = true).assertDoesNotExist()
    }

    private fun save(name: String) {
        rule.waitForIdle()
        val view = rule.activity.window.decorView
        val bmp = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        rule.runOnUiThread { view.draw(Canvas(bmp)) }
        File("build/source-shots").apply { mkdirs() }.let { File(it, "$name.png") }.outputStream()
            .use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test
    fun saveShots() {
        for (night in listOf(false, true)) for (scale in listOf(1f, 2f)) {
            dark = night
            fontScale = scale
            val end = "${if (night) "dark" else "light"}-${(scale * 100).toInt()}"
            documents = false
            save("sources-b-$end")
            documents = true
            save("sources-documents-$end")
        }
        documents = false
        dark = false
        fontScale = 1f
        category = LicenseCategory.BOAT
        save("sources-boat-light-100")
        category = LicenseCategory.A
        today = LocalDate.of(2027, 4, 20)
        save("sources-stale-light-100")
    }
}
