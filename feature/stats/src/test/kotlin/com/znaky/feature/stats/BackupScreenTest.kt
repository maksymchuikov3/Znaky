package com.znaky.feature.stats

import android.graphics.Bitmap
import android.graphics.Canvas
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.znaky.core.designsystem.component.PolicyContent
import com.znaky.core.designsystem.theme.ZnakyTheme
import com.znaky.core.domain.backup.BackupRead
import com.znaky.core.domain.backup.BackupSummary
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/** «Резервна копія» and its sheets on a 320 dp screen. Pictures go to build/vehicle-shots (printed by CI). */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w320dp-h690dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class BackupScreenTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private var dark by mutableStateOf(false)
    private var fontScale by mutableStateOf(1f)
    private var ui by mutableStateOf(BackupUi())
    private var first by mutableStateOf(false)
    private var policy by mutableStateOf(false)
    private var busy by mutableStateOf(false)
    private val calls = mutableListOf<String>()
    private val saved = LocalDateTime.of(2026, 12, 24, 20, 41).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    private val file = BackupRead.Ready(saved, BackupSummary(930, 3, 14, 41, 0), Unit)
    private val restore = BackupSheet.Restore(file, BackupSummary(12, 0, 1, 0, 0))

    private fun show() {
        Settings.Global.putFloat(rule.activity.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
        rule.setContent {
            ZnakyTheme(darkTheme = dark) {
                CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale)) {
                    val sheet = ui.sheet
                    key(sheet, policy) {
                        Box(Modifier.fillMaxSize().background(ZnakyTheme.colors.surface)) {
                            when {
                                policy -> Box(Modifier.verticalScroll(rememberScrollState())) { PolicyContent {} }
                                sheet != null -> Box(Modifier.verticalScroll(rememberScrollState())) {
                                    BackupSheetContent(sheet, busy, { calls += "restore" }, { calls += "undo" }, { calls += "other" }, { calls += "close" })
                                }
                                else -> BackupContent(
                                    ui, first, {}, { calls += "android" }, { calls += "save" }, { calls += "open" }, { calls += "askUndo" },
                                    { calls += "share $it" }, { calls += "closeSaved" },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    private fun shot(name: String) {
        repeat(3) { Thread.sleep(100); rule.waitForIdle() }
        val view = rule.activity.window.decorView
        val bmp = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        rule.runOnUiThread { view.draw(Canvas(bmp)) }
        File("build/vehicle-shots").apply { mkdirs() }.let { File(it, "backup-$name.png") }.outputStream()
            .use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun tap(text: String) = rule.onNode(hasText(text, substring = true) and hasClickAction()).performScrollTo().assertHeightIsAtLeast(48.dp).performClick()

    @Test
    fun rowsLeadWhereTheySay() {
        show()
        rule.onNodeWithText("Файл ще не збережено", substring = true).performScrollTo().assertIsDisplayed()
        rule.onAllNodesWithText("Скасувати відновлення").assertCountEquals(0)
        listOf("Копія Android", "Зберегти у файл", "Відновити з файлу").forEach(::tap)
        ui = BackupUi(savedAt = saved, restoredAt = saved, savedFile = "content://file")
        rule.waitForIdle()
        rule.onNodeWithText("Останній: 24 грудня о 20:41", substring = true).performScrollTo().assertIsDisplayed()
        tap("Скасувати відновлення")
        rule.onNodeWithText("Надіслати").performClick()
        assertEquals(listOf("android", "save", "open", "askUndo", "share content://file"), calls)
    }

    @Test
    fun theFirstLaunchOnlyRestores() {
        first = true
        show()
        tap("Відновити з файлу")
        listOf("Копія Android", "Зберегти у файл").forEach { rule.onAllNodesWithText(it).assertCountEquals(0) }
    }

    @Test
    fun theSheetComparesAndAsks() {
        ui = BackupUi(sheet = restore)
        show()
        rule.onNodeWithText("930", substring = true).assertIsDisplayed()
        // A kind of data that neither side has is left out.
        rule.onAllNodesWithText("Уроки курсів", substring = true).assertCountEquals(0)
        tap("Не змінювати")
        rule.onNodeWithText("Відновити").performClick()
        assertEquals(listOf("close", "restore"), calls)
        busy = true
        rule.onNodeWithText("Відновити").assertIsNotEnabled()
    }

    @Test
    fun errorsSayThatThePhoneIsUntouched() {
        show()
        for (sheet in listOf(BackupSheet.Damaged, BackupSheet.Newer)) {
            ui = BackupUi(sheet = sheet)
            rule.waitForIdle()
            rule.onNodeWithText("Дані на телефоні не змінено", substring = true).assertIsDisplayed()
            tap("Обрати інший файл")
        }
        assertEquals(listOf("other", "other"), calls)
    }

    @Test
    fun momentNamesTodayAndTheDay() {
        assertEquals("сьогодні о 20:41", moment(saved, LocalDate.of(2026, 12, 24)))
        assertEquals("24 грудня о 20:41", moment(saved, LocalDate.of(2026, 12, 25)))
    }

    @Test
    fun shots() {
        show()
        val plain = BackupUi(savedAt = saved, restoredAt = saved, savedFile = "content://file")
        for (night in listOf(false, true)) {
            dark = night
            val t = if (night) "dark" else "light"
            ui = plain; shot("screen-$t")
            ui = BackupUi(sheet = restore); shot("restore-$t")
            ui = BackupUi(sheet = BackupSheet.Damaged); shot("damaged-$t")
        }
        ui = BackupUi(sheet = BackupSheet.Undo); shot("undo")
        ui = BackupUi(); first = true; shot("first"); first = false
        policy = true; shot("policy"); policy = false
        fontScale = 2f
        ui = plain; shot("screen-200")
        ui = BackupUi(sheet = restore); shot("restore-200")
    }
}
