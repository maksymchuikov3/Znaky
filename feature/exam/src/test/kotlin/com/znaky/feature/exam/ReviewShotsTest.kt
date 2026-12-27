package com.znaky.feature.exam

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.znaky.core.designsystem.theme.ZnakyTheme
import com.znaky.core.domain.exam.ExamRules
import com.znaky.core.domain.exam.ExamSession
import com.znaky.core.domain.review.SimilarQuestion
import com.znaky.core.model.Answer
import com.znaky.core.model.ExamBlock
import com.znaky.core.model.Explanation
import com.znaky.core.model.Question
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** The review of the exam: its way through the mistakes, and pictures in both themes in build/review-shots. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w393dp-h851dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ReviewShotsTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private var dark by mutableStateOf(false)

    private fun q(id: String, text: String) = Question(
        id = id,
        topicId = "t",
        block = ExamBlock.TRAFFIC_RULES,
        text = text,
        answers = listOf(Answer("a", "Не має права: виїзд на смугу йому заборонено"), Answer("b", "Має право")),
        correctAnswerId = "b",
        ruleRefs = listOf("17.1", "15.9 е)"),
    )

    private val review = ReviewData(
        rules = mapOf(
            "17.1" to "На дорозі із смугою для маршрутних транспортних засобів, позначеній дорожнім знаком 5.8 або 5.11 забороняються рух і зупинка інших транспортних засобів на цій смузі.",
            "15.9 е)" to "Зупинка забороняється: … е) ближче 30 м від посадкових майданчиків для зупинки маршрутних транспортних засобів;",
        ),
    )

    /** A question whose explanation quotes a document other than the Rules. */
    private val wound = Question(
        id = "o-37-58",
        topicId = "fa-37",
        block = ExamBlock.values().first(),
        text = "За наявності у постраждалого в ДТП ран у ділянці голови необхідно:",
        answers = listOf(
            Answer("a", "Накласти марлеву пов’язку та зафіксувати її без створення надмірного тиску"),
            Answer("b", "Здійснювати тиск на рани до повної зупинки кровотечі"),
        ),
        correctAnswerId = "a",
        ruleRefs = listOf("Наказ МОЗ № 441 · Травма голови · п. 5 пп. 7"),
    )
    private val woundReview = ReviewData(
        rules = mapOf(
            "Наказ МОЗ № 441 · Травма голови · п. 5 пп. 7" to
                "Послідовність дій при наданні домедичної допомоги постраждалим при підозрі на травму голови: … 7) за наявності ран в області голови: … накласти марлеву пов’язку та зафіксувати без створення надмірного тиску;\nне проводити пальпацію рани;\nне здійснювати тиск в рані;\nне використовувати антисептиків при обробці ран;\nне здійснювати спроб пальпації чи вправлення кісткових уламків;",
        ),
    )

    /** Question 6 of 20: 1 and 3 are mistakes, 2 and 4 are right, 5 is skipped. */
    private val running = ExamSession(
        rules = ExamRules.Default,
        questions = List(20) { q("e$it", "Питання") },
        startedAtMillis = 0,
        answers = mapOf("e0" to "a", "e1" to "b", "e2" to "a", "e3" to "b"),
        currentIndex = 5,
    )

    private val long = q("e0", "Чи має право водій білого автомобіля в даній ситуації виїхати і зупинитися на смузі для маршрутних транспортних засобів для посадки пасажира?")
    private val technical = Question(
        id = "o-45-10", topicId = "cat-b-45", block = ExamBlock.VEHICLE, text = "Для чого здійснюють балансування коліс?",
        answers = listOf(Answer("a", "Для запобігання биттю колеса під час руху"), Answer("b", "Для зменшення витрати палива")),
        correctAnswerId = "a",
    )
    private val finished = running.copy(
        questions = listOf(long, technical, wound.copy(correctAnswerId = "a")) + List(17) { q("r$it", "Питання") },
        answers = mapOf("e0" to "a", "o-45-10" to "b", "o-37-58" to "b") + (0..14).associate { "r$it" to "b" },
        finishReason = ExamSession.FinishReason.TIME_OUT, finishedAtMillis = 1_200_000,
    )
    private val clause = "У разі причетності до дорожньо-транспортної пригоди водій зобов'язаний:\nа) негайно зупинити транспортний засіб і залишатися на місці пригоди;\n" +
        "б) увімкнути аварійну сигналізацію і встановити знак аварійної зупинки відповідно до вимог пункту 9.10 цих Правил;\n" +
        "в) не переміщати транспортний засіб і предмети, що мають причетність до пригоди;\n" +
        "г) вжити можливих заходів для надання домедичної допомоги потерпілим, викликати бригаду екстреної (швидкої) медичної допомоги, а в разі відсутності можливості вжити зазначених заходів звернутися по допомогу до присутніх;"
    private val data = ReviewData(
        rules = review.rules + woundReview.rules + ("2.10" to clause),
        topicTitles = mapOf("cat-b-45" to "Будова автомобіля"),
        similar = mapOf("e0" to SimilarQuestion("e5", "17.1")),
        dueDays = mapOf("e0" to 1L, "o-45-10" to 1L, "o-37-58" to 1L),
    )

    /** A checked explanation: the reasons stand in the cards of the answers, the clause folds out under the rule. */
    private val explained = long.copy(
        id = "e6",
        explanation = Explanation(
            why = "Смуга призначена лише для маршрутних транспортних засобів, тому зупинятися на ній не можна.",
            wrong = mapOf("a" to "Посадка пасажира не є винятком: заборонено і рух, і зупинку на цій смузі."),
            rule = "Смуга зі знаком 5.8 або 5.11 — лише для маршрутних транспортних засобів.",
        ),
    )

    /** The test of the boat course: 8 of 10, the mistakes with the clause of the rules for skippers. */
    private val overtaking = Question(
        id = "o-w-273", topicId = "bt-rozkhodzhennia", block = ExamBlock.TRAFFIC_RULES,
        text = "Коли обгін неможливий через небезпеку зіткнення судно, що обганяють повинне подати?",
        answers = listOf(Answer("a", "«Шість, коротких звуків», що означає: «Мене обганяти не можна»"), Answer("b", "«П’ять, коротких звуків», що означає: «Мене обганяти не можна»")),
        correctAnswerId = "b", ruleRefs = listOf("Правила судноплавства п. 6.10.7"),
    )
    private val boatTest = ExamSession(
        rules = ExamRules.Boat, questions = listOf(overtaking) + List(9) { q("w$it", "Питання") }, startedAtMillis = 0,
        answers = mapOf("o-w-273" to "a", "w0" to "a") + (1..8).associate { "w$it" to "b" },
        finishReason = ExamSession.FinishReason.ALL_ANSWERED, finishedAtMillis = 660_000,
    )

    private enum class Case { EXAM, RESULT, SIMILAR, REASON, TEST }

    private var case by mutableStateOf(Case.EXAM)
    private var fontScale by mutableStateOf(1f)
    private val opened = mutableListOf<String>()

    private fun show() = rule.setContent {
        CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale)) {
            ZnakyTheme(darkTheme = dark) {
                Box(Modifier.fillMaxSize().background(ZnakyTheme.colors.background)) {
                    when (case) {
                        Case.EXAM -> Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            ExamProgress(running)
                            QuestionStrip(running) {}
                            AnswerStrip(running) {}
                        }
                        Case.RESULT -> ExamResultContent(
                            finished, data, {}, {}, { opened += "theory ${it.point}" },
                            ReviewActions(onSimilar = { opened += "similar ${it.questionId}" }, onOpenVehicle = { opened += "vehicle $it" }, similarResults = mapOf("e5" to true)),
                            today = 0,
                        )
                        Case.TEST -> ExamResultContent(
                            boatTest,
                            data.copy(
                                rules = data.rules + ("Правила судноплавства п. 6.10.7" to "Коли обгін неможливий через небезпеку зіткнення судно, що обганяють, повинне подати \"п'ять коротких звуків\"."),
                                dueDays = mapOf("o-w-273" to 1L),
                            ),
                            {}, {}, { opened += "${it.book} ${it.section} ${it.point}" }, today = 0,
                        )
                        Case.REASON -> ExamReview(
                            finished.copy(questions = listOf(explained), answers = mapOf("e6" to "a")), ReviewGroup.MISTAKES, 0, data,
                            ReviewActions(), today = 0, onPosition = {}, onClose = {}, onOpenTheory = { opened += "theory ${it.point}" },
                        )
                        Case.SIMILAR -> SimilarContent(
                            SimilarUiState(long.copy(id = "e5", ruleRefs = listOf("2.10")), data.rules, "a"), "2.10", fromExam = true,
                            onBack = {}, onAnswer = {}, onOpenTheory = {}, onOpenVehicle = {},
                        )
                    }
                }
            }
        }
    }

    @Test
    fun reviewGoesThroughEveryMistake() {
        case = Case.RESULT
        show()
        rule.onNodeWithText("Розібрати 3 помилки").performClick()
        rule.onNodeWithText("1 із 3").assertIsDisplayed()
        rule.onNodeWithText("Чому так?").performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("Схоже питання").performClick()
        rule.onNodeWithText("Наступне").performClick()
        // A technical question has no clause: no «Чому так?» and no pair, only the source and the way to «Будова».
        rule.onNodeWithText("Окремої норми в ПДР немає").assertIsDisplayed()
        rule.onNodeWithText("Чому так?").assertDoesNotExist()
        rule.onNodeWithText("Схоже питання").assertDoesNotExist()
        rule.onNodeWithText("Будова авто").performClick()
        rule.onNodeWithText("Наступне").performClick()
        rule.onNodeWithText("Завершити").performClick()
        rule.onNodeWithText("Розібрано 3 помилки").assertIsDisplayed()
        rule.onNodeWithText("Завтра").assertIsDisplayed()
        rule.onNodeWithText("Схожі питання: 1 із 1 правильно").assertIsDisplayed()
        rule.onNodeWithText("Готово").performClick()
        rule.onNodeWithText("Не складено").assertIsDisplayed()
        assertEquals(listOf("similar e5", "vehicle ice"), opened)
    }

    @Test
    fun theTestOfTheBoatCourseCountsAndQuotes() {
        case = Case.TEST
        show()
        rule.onNodeWithText("8 із 10").assertIsDisplayed()
        rule.onNodeWithText("Складено").assertDoesNotExist()
        rule.onNodeWithText("Розібрати 2 помилки").performClick()
        rule.onNodeWithText("Правила судноплавства п. 6.10.7").performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("Відкрити в теорії").performScrollTo().performClick()
        assertEquals(listOf("psvv 6 6.10.7"), opened)
        rule.onNodeWithText("Наступне").performClick()
        rule.onNodeWithText("Завершити").performClick()
        rule.onNodeWithText("Наступне повторення").assertDoesNotExist()
        rule.onNodeWithText("Готово").performClick()
        rule.onNodeWithText("Новий тест").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun checkedReasonStandsInTheCardOfItsAnswer() {
        case = Case.REASON
        show()
        rule.onNodeWithText("Посадка пасажира не є винятком", substring = true).assertExists()
        rule.onNodeWithText("Смуга призначена лише", substring = true).assertExists()
        rule.onNodeWithText("Перевірено експертом").assertExists()
        // The clause is folded and opens word for word.
        rule.onNodeWithText("забороняються рух і зупинка", substring = true).assertDoesNotExist()
        rule.onNodeWithText("ПДР п. 17.1").performScrollTo().performClick()
        rule.onNodeWithText("забороняються рух і зупинка", substring = true).assertExists()
    }

    @Test
    fun skippedQuestionIsNotAWrongChoice() {
        case = Case.RESULT
        show()
        rule.onNodeWithContentDescription("Питання 19, без відповіді").performClick()
        rule.onNodeWithText("1 із 2").assertIsDisplayed()
        rule.onNodeWithText("Обрано").assertDoesNotExist()
        rule.onNodeWithText("Правильно").assertExists()
    }

    @Test
    fun longClauseOpensWhole() {
        case = Case.SIMILAR
        show()
        rule.onNodeWithText("Показати повністю").performScrollTo().performClick()
        rule.onNodeWithText("Згорнути").assertExists()
    }

    @Test
    fun saveShots() {
        show()
        for (night in listOf(false, true)) for (scale in listOf(1f, 2f)) {
            dark = night
            fontScale = scale
            val tag = (if (night) "dark" else "light") + if (scale > 1f) "-200" else ""
            case = Case.EXAM
            if (scale == 1f) save("review-strip-$tag")
            case = Case.SIMILAR
            save("review-similar-$tag")
            case = Case.REASON
            save("review-reason-$tag")
            case = Case.TEST
            save("test-result-$tag")
            rule.onNodeWithText("Розібрати 2 помилки").performScrollTo().performClick()
            save("test-review-$tag")
            rule.onNodeWithContentDescription("Закрити розбір").performClick()
            case = Case.RESULT
            save("review-result-$tag")
            rule.onNodeWithText("Розібрати 3 помилки").performScrollTo().performClick()
            save("review-one-$tag")
            rule.onNodeWithText("Наступне").performClick()
            save("review-nonorm-$tag")
            rule.onNodeWithText("Наступне").performClick()
            save("review-firstaid-$tag")
            rule.onNodeWithText("Завершити").performClick()
            save("review-end-$tag")
            rule.onNodeWithText("Готово").performScrollTo().performClick()
        }
    }

    private fun save(name: String) {
        repeat(3) { Thread.sleep(100); rule.waitForIdle() }
        val view = rule.activity.window.decorView
        val bmp = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        rule.runOnUiThread { view.draw(Canvas(bmp)) }
        File("build/review-shots").apply { mkdirs() }.resolve("$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
