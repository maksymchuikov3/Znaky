package com.znaky.feature.learn

import android.graphics.Bitmap
import android.graphics.Canvas
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.znaky.core.designsystem.theme.ZnakyTheme
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import kotlin.random.Random

/** «Усі питання», «Вогні суден» and «Ситуації на воді» of the skipper course. Pictures go to build/reader-shots. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w393dp-h851dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class WaterTestsTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private val assets = File("src/main/assets")
    private val list = parseWaterQuestions(File(assets, "water/questions.json").readText())
    private val lights = parseWaterFigures(File(assets, "water/lights.json").readText())

    @Test
    fun theListIsWholeAndHasAnAnswerOnlyWithAClause() {
        assertEquals(435, list.questions.size)
        assertEquals(435, list.questions.distinctBy { it.id }.size)
        assertEquals(list.topics.map { it.id }.toSet(), list.questions.map { it.topic }.toSet())
        list.questions.forEach {
            assertEquals(it.id, 3, it.options.size)
            assertEquals(it.id, it.right != null, it.rules.isNotEmpty())
            assertTrue(it.id, it.rules.all { r -> r.key.isNotBlank() && r.text.isNotBlank() })
        }
    }

    /** The same answers and clauses as in the test, and nothing proven beyond it but word for word copies. */
    @Test
    fun theAnswersAreTheOnesOfTheTest() {
        val pack = Json.parseToJsonElement(File("../../core/data/src/main/assets/content/questions.json").readText()).jsonObject
        val bank = pack.getValue("questions").jsonArray.map { it.jsonObject }.filter { it.getValue("id").jsonPrimitive.content.startsWith("o-w-") }
            .associateBy { it.getValue("id").jsonPrimitive.content.removePrefix("o-w-") }
        val proven = list.questions.filter { it.right != null }
        assertEquals(emptySet<String>(), bank.keys - proven.map { it.id }.toSet())
        proven.forEach { q ->
            val own = bank[q.id]
            if (own == null) {
                val twin = proven.first { it.id in bank && it.text == q.text }
                assertEquals(q.id, twin.options to twin.right, q.options to q.right)
            } else {
                assertEquals(q.id, own.getValue("text").jsonPrimitive.content, q.text)
                assertEquals(q.id, own.getValue("correctAnswerId").jsonPrimitive.content, "abc"[q.right!!].toString())
                assertEquals(q.id, own.getValue("ruleRefs").jsonArray.map { it.jsonPrimitive.content }, q.rules.map { it.key })
            }
        }
    }

    @Test
    fun theFiguresAreTheOnesOfTheAnnex() {
        val book = Json { ignoreUnknownKeys = true }.decodeFromString(PdrBook.serializer(), File(assets, "pdr/psvv.json").readText())
        assertEquals((1..73).toList(), lights.figures.map { it.n })
        lights.figures.forEach { f ->
            val point = book.sections[lights.section - 1].points[f.at]
            assertEquals("Рис. ${f.n}", point.n)
            assertTrue(f.caption, point.blocks.any { it.text == f.caption })
            val views = listOfNotNull(f.night, f.day)
            assertTrue("${f.n}", views.isNotEmpty() && views.all { File(assets, it.image).isFile })
        }
        assertEquals(73, lights.figures.distinctBy { it.answer }.size)
    }

    @Test
    fun noRoundOffersTwoRightCaptions() {
        repeat(200) { seed ->
            val rounds = lightsRounds(lights.figures, Random(seed))
            assertEquals(WATER_ROUNDS, rounds.distinctBy { it.figure.n }.size)
            rounds.forEach { r ->
                assertEquals(3, r.answers.distinct().size)
                assertTrue(r.figure.answer in r.answers)
                lights.figures.filter { it.answer in r.answers && it.n != r.figure.n }
                    .forEach { assertTrue("${r.figure.n} ${it.n}", it.kinds.none { k -> k in r.figure.kinds }) }
            }
        }
    }

    /** Nothing is asked without a clause, and the clause is the text of the book that «Відкрити пункт» opens. */
    @Test
    fun theSituationsRestOnTheRulesWordForWord() {
        val json = Json { ignoreUnknownKeys = true }
        val books = listOf("psvv", "boat").associateWith { json.decodeFromString(PdrBook.serializer(), File(assets, "pdr/$it.json").readText()) }
        val car = File("../car/src/main/assets")
        val bundle = File(car, "glossary3d/scenes.js").readText()
        assertEquals(situations.size, situations.distinctBy { it.id }.size)
        situations.forEach { s ->
            assertEquals(s.id, 3, s.options.distinct().size)
            assertTrue(s.id, s.right in s.options.indices && s.why.isNotBlank() && s.scene.isNotBlank() && s.rules.isNotEmpty())
            s.rules.forEach { r ->
                val point = books.getValue(r.book).sections.first { it.n == r.section }.points[r.at]
                assertEquals(s.id, r.point, point.n)
                val lines = point.blocks.map { listOfNotNull(it.mark, it.text).joinToString(" ") }
                r.text.lines().forEach { part -> assertTrue("${s.id}: $part", lines.any { part.removePrefix("… ").removeSuffix(" …") in it }) }
            }
            assertTrue("${s.picture}: run web3d/glossary/build.sh", Regex("\\b${s.picture}\\b").containsMatchIn(bundle))
            assertTrue(s.picture, listOf("L", "D").all { File(car, "glossary/${s.picture}_$it.webp").exists() })
        }
    }

    @Test
    fun aSituationShowsItsClauseAfterTheAnswer() {
        // No WebView under Robolectric: the still picture stays.
        Settings.Global.putFloat(rule.activity.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
        case = Case.SITUATIONS
        show()
        val first = situations.first()
        rule.onNodeWithText("Розв’язано 0 з ${situations.size}", substring = true).assertIsDisplayed()
        save("water-situations-list")
        rule.onNodeWithText("Почати").performClick()
        rule.onAllNodesWithText(first.why).assertCountEquals(0)
        save("water-situations-question")
        rule.onNodeWithText(first.options[first.right]).performScrollTo().performClick()
        rule.onNodeWithText(first.why).performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("Відкрити пункт").performScrollTo().performClick()
        assertEquals(listOf(first.rules.first().mark), opened)
        assertEquals(setOf(first.id), solved)
        save("water-situations-answer")
        rule.onNodeWithText("Далі").performClick()
        rule.onNodeWithText(situations[1].question).assertIsDisplayed()
        // A wrong choice shows the right one and the clause, but does not count as solved.
        rule.onNodeWithText(situations[1].options[(situations[1].right + 1) % 3]).performScrollTo().performClick()
        rule.onNodeWithText(situations[1].why).performScrollTo().assertIsDisplayed()
        assertEquals(setOf(first.id), solved)
    }

    private enum class Case { LIST, LIGHTS, SITUATIONS }

    private var case by mutableStateOf(Case.LIST)
    private var dark by mutableStateOf(false)
    private val opened = mutableListOf<String>()
    private val situations = parseWaterSituations(File(assets, "water/situations.json").readText())
    private var solved by mutableStateOf(emptySet<String>())
    private val rounds = lightsRounds(lights.figures, Random(5))

    private fun show() = rule.setContent {
        ZnakyTheme(darkTheme = dark) {
            key(case, dark) {
                Box(Modifier.fillMaxSize().background(ZnakyTheme.colors.surface)) {
                    when (case) {
                        Case.LIST -> WaterQuestions(list, {}, { opened += "practice" })
                        Case.SITUATIONS -> WaterSituationsContent(situations, solved, {}, { opened += it.mark }, { solved = solved + it })
                        Case.LIGHTS -> WaterLightsGame(rounds, {}, { opened += "${it.n}" }, {})
                    }
                }
            }
        }
    }

    @Test
    fun aQuestionOpensWithItsClauseOrSaysThereIsNoAnswer() {
        show()
        rule.onNodeWithText("Тренування з відповідями").performClick()
        assertEquals(listOf("practice"), opened)
        val search = rule.onNode(hasSetTextAction())
        search.performTextInput("51")
        val proven = list.questions.first { it.n == 51 }
        rule.onNodeWithText("51. ${proven.text}").performClick()
        rule.onNodeWithText(proven.options[proven.right!!]).assertIsDisplayed()
        rule.onNodeWithText("Без офіційної відповіді").assertDoesNotExist()
        search.performTextReplacement("120")
        val open = list.questions.first { it.n == 120 }
        assertNull(open.right)
        rule.onNodeWithText("Без офіційної відповіді").assertIsDisplayed()
        // Both questions printed under 21 are found.
        search.performTextReplacement("21")
        rule.onAllNodesWithText("21. ", substring = true).assertCountEquals(2)
        search.performTextReplacement("нема такого")
        rule.onNodeWithText("Нічого не знайдено").assertIsDisplayed()
    }

    @Test
    fun theLightsCountRightAnswersAndLeadToTheAnnex() {
        case = Case.LIGHTS
        show()
        rounds.forEachIndexed { i, r ->
            rule.onNodeWithText(if (i == 0) r.answers.first { it != r.figure.answer } else r.figure.answer).performScrollTo().performClick()
            if (i == 0) rule.onNodeWithText("Відкрити пункт").performScrollTo().performClick()
            rule.onNodeWithText(if (i == rounds.lastIndex) "Результат" else "Далі").performClick()
        }
        assertEquals(listOf("${rounds.first().figure.n}"), opened)
        rule.onNodeWithText("9 із 10").assertIsDisplayed()
    }

    private fun save(name: String) {
        repeat(4) { Thread.sleep(150); rule.waitForIdle() }
        val view = rule.activity.window.decorView
        val bmp = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        rule.runOnUiThread { view.draw(Canvas(bmp)) }
        File("build/reader-shots").apply { mkdirs() }.resolve("$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test
    fun saveShots() {
        show()
        for (night in listOf(false, true)) for (what in listOf(Case.LIST, Case.LIGHTS)) {
            dark = night
            case = what
            val theme = if (night) "dark" else "light"
            if (what == Case.LIGHTS) rule.onNodeWithText(rounds.first().figure.answer).performScrollTo().performClick()
            else {
                rule.onNode(hasSetTextAction()).performTextInput("ракет")
                rule.onNodeWithText("51. ", substring = true).performClick()
            }
            save("water-tests-${what.name.lowercase()}-$theme")
        }
    }
}
