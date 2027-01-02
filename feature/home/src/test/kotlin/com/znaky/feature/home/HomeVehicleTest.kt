package com.znaky.feature.home

import android.graphics.Bitmap
import android.graphics.Canvas
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.click
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.znaky.core.designsystem.theme.ZnakyTheme
import com.znaky.core.domain.repository.Lesson
import com.znaky.core.domain.readiness.ReadinessCalculator
import com.znaky.core.domain.repository.LessonProgress
import com.znaky.core.domain.resume.ReadingPlace
import com.znaky.core.domain.resume.ResumeTarget
import com.znaky.core.domain.resume.SectionQuestions
import com.znaky.core.domain.resume.StoredPractice
import com.znaky.core.model.ExamBlock
import com.znaky.core.model.Topic
import com.znaky.core.model.ExamResult
import com.znaky.core.model.LicenseCategory
import com.znaky.core.model.TopicProgress
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

private val reading = ResumeTarget.Reading(ReadingPlace("pdr", 16, "16.5", "16.5", 4), "Проїзд перехресть")
private val start = ResumeTarget.Start(Lesson("pdr", 1, "Загальні положення", points = 10))
private val lesson = ResumeTarget.BoatLesson("w3", 3, 8, "Розходження та обгін", card = 1, started = true)
private val test = ResumeTarget.SectionTest(
    Lesson("pdr", 16, "Проїзд перехресть", read = true), SectionQuestions(listOf(Topic("tr-16", "16", "Проїзд перехресть", ExamBlock.TRAFFIC_RULES, 143))),
)
private val testLeft = test.copy(
    practice = StoredPractice(
        mode = "topic", name = "Тест · розділ 16", questionIds = List(10) { "q$it" }, answerOrder = emptyMap(), goal = 10, index = 3,
        results = List(10) { if (it < 3) true else null }, epochDay = 20_000, section = 16,
    ),
)
private val next = ResumeTarget.NextLesson(Lesson("pdr", 17, "Переваги маршрутних транспортних засобів"))

/** Home shows the chosen vehicle only and has nothing to switch it with. Pictures go to build/vehicle-shots. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w320dp-h690dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HomeVehicleTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private var dark by mutableStateOf(false)
    private var fontScale by mutableStateOf(1f)
    private var category by mutableStateOf(LicenseCategory.B)
    private val opened = mutableListOf<HomeSection>()
    private val resumed = mutableListOf<ResumeTarget>()
    private var resume by mutableStateOf<ResumeTarget>(reading)
    private var mistakes by mutableStateOf(8)
    private var readiness by mutableStateOf(rating(5))
    private var planClosed by mutableStateOf(false)
    private var examDate by mutableStateOf<Long?>(20_000)
    private var practised by mutableStateOf(true)
    private var tipClosed by mutableStateOf(true)
    private var due by mutableIntStateOf(23)
    private var read by mutableIntStateOf(15)
    private var guideRead by mutableIntStateOf(0)
    private var boatGuideRead by mutableIntStateOf(0)
    private var datesAsked = 0
    private var vehicleAsked = 0
    private var editing = false
    private var order by mutableStateOf(emptyList<String>())

    @Before
    fun show() {
        Settings.Global.putFloat(rule.activity.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
        rule.setContent {
            ZnakyTheme(darkTheme = dark) {
                CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale)) {
                    Box(Modifier.fillMaxSize().background(ZnakyTheme.colors.background)) {
                        HomeScreen(
                            state = HomeUiState.Ready(
                                saved = 3, streak = 2, category = category,
                                plan = HomePlan(examDate = examDate, daysLeft = examDate?.let { 24 }, readiness = readiness, answeredToday = 12, todayTarget = 40),
                                counts = HomeCounts(questions = if (category.isWater) 92 else 1762, due = if (practised) due else 0, saved = if (practised) 3 else 0, mistakes = mistakes, practised = practised),
                                resume = resume, lessons = LessonProgress(2, 8), bannerClosed = planClosed, theory = LessonProgress(read, 34), guideRead = guideRead, boatGuideRead = boatGuideRead,
                            ),
                            tileOrder = order,
                            onOpenSection = { opened += it },
                            onOpenTopic = {},
                            onResume = { resumed += it },
                            onCloseBanner = { planClosed = true }, onTileOrder = { order = it }, onResetTileOrder = { order = emptyList() },
                            reorderTipClosed = tipClosed, onCloseReorderTip = { tipClosed = true },
                            onAddDate = { datesAsked++ },
                            onVehicle = { vehicleAsked++ },
                            onEditing = { editing = it },
                        )
                    }
                }
            }
        }
    }

    private fun rating(exams: Int) = ReadinessCalculator().calculate(
        List(exams) { ExamResult(it.toLong(), it.toLong(), it.toLong(), 20, 18, 2, true) }, listOf(TopicProgress("t", 1762, 930, 881)),
    )

    /** The same three states as in the profile. */
    @Test
    fun readinessNeedsAnExam() {
        for ((exams, text) in listOf(0 to "—", 1 to "≈74", 3 to "74")) {
            readiness = rating(exams)
            rule.waitForIdle()
            rule.onNodeWithText("Індекс підготовки $text · сьогодні 12 з 40").assertExists()
            save("home-readiness-$exams")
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
    fun onlyTheActiveCourseIsShown() {
        resume = start
        rule.onNodeWithContentDescription("Змінити курс: Автомобіль · категорія B").assertIsDisplayed()
        listOf("Авто", "Мото", "Човен").forEach { rule.onAllNodesWithText(it).assertCountEquals(0) }
        category = LicenseCategory.A
        rule.onNodeWithContentDescription("Змінити курс: Мотоцикл · категорії A і A1").assertIsDisplayed()
    }

    /** «Основи керування ТЗ» is a row under «Будова авто» like the others, for the car only. */
    @Test
    @Config(qualifiers = "w360dp-h1400dp-xhdpi")
    fun theDrivingGuideIsARowOfTheCar() {
        rule.onNodeWithText("9 глав").assertIsDisplayed()
        guideRead = guideChapters(setOf("osnovy-1", "osnovy-2", "osnovy-12", "pdr-3", "moto:pdr-4"))
        rule.onNodeWithText("2 з 9 глав").assertIsDisplayed()
        save("home-guide-light")
        rule.onNodeWithText("Основи керування ТЗ").performClick()
        assertEquals(listOf(HomeSection.DRIVING_BASICS), opened)
        dark = true
        save("home-guide-dark")
        for (other in listOf(LicenseCategory.A, LicenseCategory.BOAT)) {
            category = other
            rule.onAllNodesWithText("Основи керування ТЗ").assertCountEquals(0)
        }
    }

    @Test
    fun theDrivingGuideHasAsManyChaptersAsItsBook() {
        val book = org.json.JSONObject(File("../learn/src/main/assets/pdr/osnovy.json").readText())
        assertEquals(GUIDE_CHAPTERS, book.getJSONArray("sections").length())
        val boat = org.json.JSONObject(File("../learn/src/main/assets/pdr/sudno.json").readText())
        assertEquals(BOAT_GUIDE_CHAPTERS, boat.getJSONArray("sections").length())
    }

    /** Its counterpart «Основи судноводіння» is a row of the boat only. */
    @Test
    @Config(qualifiers = "w360dp-h1400dp-xhdpi")
    fun theSkipperGuideIsARowOfTheBoat() {
        rule.onAllNodesWithText("Основи судноводіння").assertCountEquals(0)
        category = LicenseCategory.BOAT
        resume = lesson
        rule.onNodeWithText("10 глав").assertIsDisplayed()
        boatGuideRead = boatGuideChapters(setOf("sudno-1", "sudno-10", "sudno-11", "osnovy-2", "boat-3"))
        rule.onNodeWithText("2 з 10 глав").assertIsDisplayed()
        save("home-boat-guide-light")
        rule.onNodeWithText("Основи судноводіння").performClick()
        assertEquals(listOf(HomeSection.BOAT_BASICS), opened)
        dark = true
        save("home-boat-guide-dark")
    }

    @Test
    fun theBoatTilesCountWhatTheyOpen() {
        fun count(file: String, list: String) = org.json.JSONObject(File("../learn/src/main/assets/water/$file").readText()).getJSONArray(list).length()
        assertEquals(BOAT_LIST, count("questions.json", "questions"))
        assertEquals(BOAT_FIGURES, count("lights.json", "figures"))
        assertEquals(BOAT_SITUATIONS, count("situations.json", "situations"))
    }

    /** The course changes from the card; the exam has a tab of its own. */
    @Test
    fun theCourseLineOpensTheChoice() {
        rule.onNodeWithContentDescription("Змінити курс: Автомобіль · категорія B").assertHeightIsAtLeast(48.dp).performClick()
        assertEquals(1, vehicleAsked)
        rule.onAllNodesWithText("Пробний іспит").assertCountEquals(0)
    }

    @Test
    @Config(qualifiers = "w360dp-h1500dp-xhdpi")
    fun theBoatHasLessonsAndNoExam() {
        category = LicenseCategory.BOAT
        resume = lesson
        listOf("Пробний іспит", "74", "Дата іспиту", "Повторення").forEach { rule.onAllNodesWithText(it).assertCountEquals(0) }
        rule.onNodeWithText("Урок 3. Розходження та обгін").assertIsDisplayed()
        rule.onNodeWithText("Продовжити навчання").performClick()
        assertEquals(listOf<ResumeTarget>(lesson), resumed)
        for (text in listOf("Уроки", "Курс · Пройдено 2 із 8 уроків", "Усі питання", "Ситуації на воді", "Вогні суден", "Знаки", "Довідник", "Збережене", "Будова судна")) rule.onNodeWithText(text).performClick()
        assertEquals(
            listOf(HomeSection.BOAT_COURSE, HomeSection.BOAT_COURSE, HomeSection.BOAT_QUESTIONS, HomeSection.BOAT_SITUATIONS, HomeSection.BOAT_LIGHTS, HomeSection.BOAT_SIGNS, HomeSection.LEARN, HomeSection.BOOKMARKS, HomeSection.ANATOMY_BOAT),
            opened,
        )
    }

    @Test
    fun theBoatCourseStartsAndEnds() {
        category = LicenseCategory.BOAT
        resume = ResumeTarget.BoatLesson("w1", 1, 8, "Судно, документи і посвідчення")
        rule.onNodeWithText("Почати навчання").assertIsDisplayed()
        resume = ResumeTarget.BoatLesson("w1", 1, 8, "Судно, документи і посвідчення", started = true, courseDone = true)
        rule.onNodeWithText("Пройдено 8 з 8 уроків").assertIsDisplayed()
        rule.onNodeWithText("Повторити курс").assertIsDisplayed()
    }

    /** The name says what opens, the line under it says where (Maks, 2026-12-29). */
    @Test
    fun theButtonNamesTheActionAndThePlace() {
        val other = ResumeTarget.OtherTopic(Topic("dt-35", "35", "Основи безпечного водіння", ExamBlock.TRAFFIC_RULES, 171))
        for ((target, action, place) in listOf(
            Triple(reading, "Продовжити навчання", "Розділ 16. Проїзд перехресть"),
            Triple(test, "Закріпити тему", "Розділ 16. Проїзд перехресть"),
            Triple(testLeft, "Продовжити вправу", "Розділ 16. Проїзд перехресть"),
            Triple(next, "Наступна тема", "Розділ 17. Переваги маршрутних транспортних засобів"),
            Triple(other, "Опрацювати інші теми", "Основи безпечного водіння"),
            Triple(ResumeTarget.Extra, "Пройти пробний іспит", "20 питань, 20 хвилин"),
        )) {
            resume = target
            rule.onNodeWithText(place).assertIsDisplayed()
            rule.onNodeWithText(action).assertHeightIsAtLeast(72.dp).performClick()
            assertEquals(target, resumed.last())
        }
    }

    /** «Теорія ПДР» stands right under the main button and is as wide and as tall. */
    @Test
    fun theTheoryIsUnderTheMainButton() {
        val main = rule.onNodeWithText("Продовжити навчання").fetchSemanticsNode().boundsInRoot
        val theory = rule.onNodeWithText("Теорія ПДР").fetchSemanticsNode().boundsInRoot
        assertTrue(theory.top > main.bottom)
        assertEquals(main.width, theory.width)
        assertEquals(main.height, theory.height)
        rule.onNodeWithText("Прочитано 15 із 34").assertIsDisplayed()
        read = 0
        rule.onNodeWithText("34 розділи").assertIsDisplayed()
        rule.onNodeWithText("Теорія ПДР").performClick()
        assertEquals(listOf(HomeSection.RULES), opened)
    }

    @Test
    fun aNewCourseStarts() {
        resume = start
        rule.onNodeWithText("Розділ 1. Загальні положення").assertIsDisplayed()
        rule.onNodeWithText("Почати навчання").performClick()
        assertEquals(listOf<ResumeTarget>(start), resumed)
    }

    @Test
    fun mistakesOpenWithOneTap() {
        rule.onNodeWithText("Опрацювати 8 помилок").assertHeightIsAtLeast(48.dp).performClick()
        assertEquals(listOf(HomeSection.MISTAKES), opened)
        mistakes = 1
        rule.onNodeWithText("Опрацювати 1 помилку").assertIsDisplayed()
        mistakes = 3
        rule.onNodeWithText("Опрацювати 3 помилки").assertIsDisplayed()
    }

    @Test
    fun closingThePlanKeepsTheMistakes() {
        rule.onNodeWithContentDescription("Закрити план").performClick()
        rule.onAllNodesWithText("До іспиту 24 дні").assertCountEquals(0)
        rule.onNodeWithText("Опрацювати 8 помилок").assertIsDisplayed()
    }

    @Test
    fun theRowHidesWhenThereIsNothingToAdd() {
        fun hidden() = rule.onAllNodesWithText("Опрацювати", substring = true).assertCountEquals(0)
        rule.onNodeWithText("Опрацювати 8 помилок").assertIsDisplayed()
        mistakes = 0
        hidden()
        mistakes = 8
        category = LicenseCategory.BOAT
        hidden()
    }

    /** The first launch: no date, no answers. */
    private fun newcomer() {
        resume = start
        examDate = null
        practised = false
        mistakes = 0
    }

    @Test
    fun todayIsShownWithoutTheExamDate() {
        newcomer()
        rule.onNodeWithText("12 з 40 питань").assertIsDisplayed().performClick()
        assertEquals(listOf(HomeSection.PROGRESS), opened)
        rule.onNodeWithContentDescription("Додати дату іспиту").assertHeightIsAtLeast(48.dp).performClick()
        assertEquals(1, datesAsked)
    }

    /** «На сьогодні все повторено» needs answers: before the first one there was nothing to repeat. */
    @Test
    @Config(qualifiers = "w360dp-h1200dp-xhdpi")
    fun nothingIsRepeatedBeforeTheFirstAnswer() {
        newcomer()
        rule.onAllNodesWithText("все повторено", substring = true).assertCountEquals(0)
        // «Повторення» and «Збережене».
        rule.onAllNodesWithText("Поки порожньо", substring = true).assertCountEquals(2)
        practised = true
        rule.onNodeWithText("23 питання на сьогодні", substring = true).assertExists()
        due = 0
        rule.onNodeWithText("На сьогодні все повторено", substring = true).assertExists()
    }

    @Test
    @Config(qualifiers = "w360dp-h1200dp-xhdpi")
    fun theFirstAnswerMovesNoTile() {
        val titles = listOf("Усі питання", "Ситуації в 3D", "20 випадкових", "Словник водія", "Повторення", "Збережене", "Будова авто")
        fun places() = titles.map { rule.onNodeWithText(it).fetchSemanticsNode().positionInRoot }
        newcomer()
        examDate = 20_000
        rule.waitForIdle()
        val before = places()
        practised = true
        rule.waitForIdle()
        assertEquals(before, places())
        rule.onNodeWithText("Повторення").performClick()
        assertEquals(listOf(HomeSection.REPETITION), opened)
    }

    @Test
    @Config(qualifiers = "w360dp-h1200dp-xhdpi")
    fun theTipStartsRearrangingOnce() {
        rule.onAllNodesWithText("Головна на свій смак").assertCountEquals(0)
        tipClosed = false
        rule.onNodeWithText("Головна на свій смак").assertIsDisplayed().performClick()
        rule.onNodeWithText("Готово").performClick()
        rule.onAllNodesWithText("Головна на свій смак").assertCountEquals(0)
        assertEquals(emptyList<HomeSection>(), opened)
    }

    @Test
    @Config(qualifiers = "w360dp-h1200dp-xhdpi")
    fun theTipCloses() {
        tipClosed = false
        rule.onNodeWithContentDescription("Закрити підказку").performClick()
        rule.onAllNodesWithText("Головна на свій смак").assertCountEquals(0)
        rule.onAllNodesWithText("Готово").assertCountEquals(0)
    }

    /** The whole vehicle is in the picture. */
    private fun saveHeroes(size: String) {
        newcomer()
        tipClosed = false
        for (night in listOf(false, true)) for (c in listOf(LicenseCategory.B, LicenseCategory.A, LicenseCategory.BOAT)) {
            dark = night
            category = c
            resume = if (c.isWater) lesson else start
            save("hero-$size-${c.vehicle.key}-${if (night) "dark" else "light"}")
        }
    }

    @Test
    @Config(qualifiers = "w412dp-h915dp-xhdpi")
    fun saveHeroesOnAPhone() = saveHeroes("phone")

    @Test
    @Config(qualifiers = "w800dp-h1000dp-mdpi")
    fun saveHeroesOnATablet() = saveHeroes("tablet")

    @Test
    @Config(qualifiers = "w360dp-h640dp-xhdpi")
    fun theStepAndItsButtonFitASmallScreen() {
        rule.onNodeWithText("Продовжити навчання").assertIsDisplayed()
        save("small-active")
        newcomer()
        rule.onNodeWithText("Почати навчання").assertIsDisplayed()
        rule.onNodeWithText("Сьогодні").assertIsDisplayed()
        save("small-newcomer")
        dark = true
        save("small-newcomer-dark")
    }

    @Test
    @Config(qualifiers = "w320dp-h1200dp-xhdpi")
    fun tilesMoveWithoutDragging() {
        rule.onNodeWithText("Усі питання").performTouchInput { longClick() }
        rule.onNodeWithText("Словник водія").performClick()
        rule.onNodeWithContentDescription("Словник водія: перемістити раніше").assertHeightIsAtLeast(48.dp).performClick()
        assertEquals(listOf("all", "situations", "glossary", "random", "saved", "overview", "basics"), order)
        save("home-edit")
        dark = true
        save("home-edit-dark")
        dark = false
        rule.onNodeWithText("Готово").performClick()
        rule.onNodeWithText("Словник водія").performClick()
        assertEquals(listOf(HomeSection.GLOSSARY), opened)
    }

    /** A tap outside the tiles is «Готово»: the order stays and nothing under the finger opens. */
    @Test
    @Config(qualifiers = "w360dp-h1200dp-xhdpi")
    fun aTapOutsideTheTilesEndsRearranging() {
        fun rearrange() {
            rule.onNodeWithText("Усі питання").performTouchInput { longClick() }
            rule.onNodeWithText("Готово").assertIsDisplayed()
        }
        rearrange()
        rule.onNodeWithText("Словник водія").performClick()
        rule.onNodeWithContentDescription("Словник водія: перемістити раніше").performClick()
        rule.onNodeWithText("Готово").assertIsDisplayed()
        val moved = listOf("all", "situations", "glossary", "random", "saved", "overview", "basics")
        for (outside in listOf("НАВЧАННЯ", "Продовжити навчання", "Повторення", "ДОДАТКОВО")) {
            rule.onNodeWithText(outside).performTouchInput { click() }
            rule.onAllNodesWithText("Готово").assertCountEquals(0)
            assertEquals(moved, order)
            rearrange()
        }
        rule.onNodeWithText("Готово").performClick()
        assertEquals(emptyList<HomeSection>(), opened)
        assertEquals(emptyList<ResumeTarget>(), resumed)
        rule.onNodeWithText("Повторення").performClick()
        assertEquals(listOf(HomeSection.REPETITION), opened)
    }

    /** The bar with «Готово» takes the place of the tabs; «Скасувати» is there once something moved. */
    @Test
    @Config(qualifiers = "w320dp-h1200dp-xhdpi")
    fun theBarOfRearrangingIsAtTheBottom() {
        fontScale = 2f
        rule.onNodeWithText("Усі питання").performScrollTo().performTouchInput { longClick() }
        rule.onNodeWithText("Готово").assertIsDisplayed().assertHeightIsAtLeast(56.dp)
        rule.onAllNodesWithText("Скасувати").assertCountEquals(0)
        assertEquals(true, editing)
        order = listOf("situations", "all", "random", "glossary", "saved", "overview")
        rule.onNodeWithText("Скасувати").assertIsDisplayed()
        save("home-edit-200")
        rule.onNodeWithText("Скасувати").performClick()
        assertEquals(emptyList<String>(), order)
        rule.onAllNodesWithText("Готово").assertCountEquals(0)
        assertEquals(false, editing)
    }

    /** «Скасувати» puts back the order from before this rearranging, not the default one. */
    @Test
    @Config(qualifiers = "w360dp-h1200dp-xhdpi")
    fun cancelKeepsTheEarlierOrder() {
        val mine = listOf("situations", "all", "random", "glossary", "saved", "overview")
        order = mine
        rule.onNodeWithText("Усі питання").performTouchInput { longClick() }
        rule.onAllNodesWithText("Скасувати").assertCountEquals(0)
        rule.onNodeWithText("Словник водія").performClick()
        rule.onNodeWithContentDescription("Словник водія: перемістити раніше").performClick()
        assertEquals(listOf("situations", "all", "glossary", "random", "saved", "overview", "basics"), order)
        rule.onNodeWithText("Скасувати").performClick()
        assertEquals(mine, order)
        rule.onAllNodesWithText("Готово").assertCountEquals(0)
    }

    @Test
    @Config(qualifiers = "w360dp-h900dp-xhdpi")
    fun scrollingKeepsRearranging() {
        rule.onNodeWithText("Усі питання").performScrollTo().performTouchInput { longClick() }
        rule.onNodeWithText("НАВЧАННЯ").performTouchInput { swipeUp(startY = centerY, endY = centerY - 200f) }
        rule.onNodeWithText("Готово").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w320dp-h1200dp-xhdpi")
    fun saveNarrowShots() {
        save("narrow-100")
        fontScale = 1.3f
        save("narrow-130")
    }

    /** «Додатково»: one card of rows, each a full-width button. */
    @Test
    @Config(qualifiers = "w390dp-h1200dp-xhdpi")
    fun theOtherSectionsAreRowsOfOneCard() {
        rule.onNodeWithText("ДОДАТКОВО").assertIsDisplayed()
        fun bounds(title: String) = rule.onNodeWithText(title).fetchSemanticsNode().boundsInRoot
        val rows = listOf("Збережене", "Будова авто", "Основи керування ТЗ").map(::bounds)
        rows.zipWithNext { a, b ->
            assertEquals(a.left, b.left, 1f)
            assertEquals(a.width, b.width, 1f)
            assertEquals(a.bottom, b.top, 1f)
        }
        save("more-light")
        dark = true
        save("more-dark")
    }

    @Test
    @Config(qualifiers = "w320dp-h2400dp-xhdpi")
    fun saveTheCardWithTheLargestFont() {
        fontScale = 2f
        save("more-200")
        rule.onNodeWithText("Збережене").performTouchInput { longClick() }
        save("more-200-edit")
    }

    @Test
    @Config(qualifiers = "w390dp-h1130dp-xhdpi")
    fun saveMistakesShots() {
        save("mistakes-light")
        dark = true
        save("mistakes-dark")
        dark = false
        planClosed = true
        save("mistakes-plan-closed")
    }

    @Test
    @Config(qualifiers = "w390dp-h800dp-xhdpi")
    fun saveResumeShots() {
        for ((name, target) in listOf("reading" to reading, "test" to test, "test-left" to testLeft, "next" to next, "start" to start)) {
            resume = target
            dark = name == "test"
            save("resume-$name")
        }
    }

    @Test
    fun saveShots() {
        for (night in listOf(false, true)) for (c in listOf(LicenseCategory.B, LicenseCategory.A, LicenseCategory.BOAT)) for (scale in listOf(1f, 2f)) {
            dark = night
            category = c
            resume = if (c.isWater) lesson else reading
            fontScale = scale
            save("home-${c.vehicle.key}-${if (night) "dark" else "light"}-${(scale * 100).toInt()}")
        }
    }
}
