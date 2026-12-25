package com.znaky.feature.exam

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.znaky.core.designsystem.theme.ZnakyTheme
import com.znaky.core.domain.exam.ExamRules
import com.znaky.core.domain.exam.ExamSession
import com.znaky.core.model.Answer
import com.znaky.core.model.ExamBlock
import com.znaky.core.model.Question
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Pictures of the review rows (number badge) and the running exam's progress in both themes, saved to build/review-shots for the pull request. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w393dp-h851dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ReviewShotsTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private var dark by mutableStateOf(false)
    private var firstAid by mutableStateOf(false)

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

    @Test
    fun saveShots() {
        val long = q("q8", "Чи має право водій білого автомобіля в даній ситуації виїхати і зупинитися на смузі для маршрутних транспортних засобів для посадки пасажира?")
        rule.setContent {
            ZnakyTheme(darkTheme = dark) {
                val c = ZnakyTheme.colors
                Column(Modifier.fillMaxSize().background(c.background).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ExamProgress(running)
                    QuestionStrip(running) {}
                    AnswerStrip(running) {}
                    if (firstAid) {
                        ReviewRow(8, wound, "b", woundReview, expanded = true, onToggle = {}, onOpenTheory = {})
                        return@Column
                    }
                    ReviewRow(8, long, "a", review, expanded = true, onToggle = {}, onOpenTheory = {})
                    ReviewRow(12, long, "b", ReviewData(), expanded = false, onToggle = {}, onOpenTheory = {})
                    ReviewRow(19, long, "a", ReviewData(), expanded = false, onToggle = {}, onOpenTheory = {})
                }
            }
        }
        val out = File("build/review-shots").apply { mkdirs() }
        for ((night, aid) in listOf(false to false, true to false, false to true, true to true)) {
            dark = night
            firstAid = aid
            repeat(3) { Thread.sleep(150); rule.waitForIdle() }
            val view = rule.activity.window.decorView
            val bmp = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
            rule.runOnUiThread { view.draw(Canvas(bmp)) }
            File(out, (if (aid) "review-firstaid-" else "review-") + (if (night) "dark.png" else "light.png")).outputStream()
                .use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }
}
