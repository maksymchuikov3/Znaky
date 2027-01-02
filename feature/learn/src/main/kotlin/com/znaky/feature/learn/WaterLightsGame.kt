package com.znaky.feature.learn

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.znaky.core.designsystem.component.ButtonKind
import com.znaky.core.designsystem.component.LoadingBox
import com.znaky.core.designsystem.component.StepBar
import com.znaky.core.designsystem.component.TopBar
import com.znaky.core.designsystem.component.ZButton
import com.znaky.core.designsystem.theme.ZnakyTheme
import com.znaky.core.designsystem.theme.ZnakyType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlin.random.Random

// «Вогні суден»: the figures of annex 1 to «Правила судноплавства на ВВШ» (assets/water/lights.json, tools/content/boat_catalogue.py).
// The pictures and the answers are the official ones, only the question above them is ours.

@Serializable
internal data class WaterView(val image: String, val w: Int, val h: Int)

@Serializable
internal data class WaterFigure(
    /** «Рис. 22» and its place among the points of the annex. */
    val n: Int,
    val at: Int,
    /** «Пункт 3.13.1: Одиночні малі моторні судна.» */
    val caption: String,
    /** Figures that share a kind are never offered against each other. */
    val kinds: List<String> = emptyList(),
    val night: WaterView? = null,
    val day: WaterView? = null,
) {
    /** The caption without the number of the clause, which would give the answer away. */
    val answer: String get() = caption.substringAfter(": ").removeSuffix(".").replaceFirstChar { it.uppercase() }
}

@Serializable
internal data class WaterFigures(val section: Int, val figures: List<WaterFigure>)

internal data class LightsRound(val figure: WaterFigure, val answers: List<String>)

internal fun parseWaterFigures(text: String): WaterFigures = waterJson.decodeFromString(WaterFigures.serializer(), text)

/** Different figures, each with two captions beside its own, as many as the exam offers. */
internal fun lightsRounds(figures: List<WaterFigure>, random: Random): List<LightsRound> =
    figures.shuffled(random).take(WATER_ROUNDS).map { figure ->
        val others = figures.filter { it.n != figure.n && it.kinds.none { k -> k in figure.kinds } }.map { it.answer }.distinct().shuffled(random).take(2)
        LightsRound(figure, (others + figure.answer).shuffled(random))
    }

@Composable
internal fun WaterLightsScreen(onBack: () -> Unit, onOpenPoint: (section: Int, figure: WaterFigure) -> Unit) {
    val context = LocalContext.current
    val book by produceState<WaterFigures?>(null) {
        value = withContext(Dispatchers.IO) { context.assets.open("water/lights.json").bufferedReader().use { parseWaterFigures(it.readText()) } }
    }
    val loaded = book ?: return LoadingBox()
    var seed by rememberSaveable { mutableIntStateOf(Random.nextInt()) }
    WaterLightsGame(remember(seed) { lightsRounds(loaded.figures, Random(seed)) }, onBack, { onOpenPoint(loaded.section, it) }) { seed = Random.nextInt() }
}

/** Ten figures without a timer. */
@Composable
internal fun WaterLightsGame(rounds: List<LightsRound>, onBack: () -> Unit, onOpenPoint: (WaterFigure) -> Unit, onAgain: () -> Unit) {
    val c = ZnakyTheme.colors
    // Keyed by the figures, not by the list: coming back from the annex makes an equal list anew.
    val key = rounds.joinToString { "${it.figure.n}" }
    var index by rememberSaveable(key) { mutableIntStateOf(0) }
    var right by rememberSaveable(key) { mutableIntStateOf(0) }
    var picked by rememberSaveable(key) { mutableStateOf<String?>(null) }
    Column(Modifier.fillMaxSize().background(c.background).statusBarsPadding().navigationBarsPadding()) {
        TopBar(onBack = onBack, close = true) {
            Text("Вогні суден", style = ZnakyType.bodyStrong, color = c.textPrimary, modifier = Modifier.weight(1f).padding(start = 4.dp))
            if (index < rounds.size) Text("${index + 1} з ${rounds.size}", style = ZnakyType.footnote, color = c.textSecondary, modifier = Modifier.padding(end = 10.dp))
        }
        if (index >= rounds.size) {
            GameResult(right, rounds.size, "сигналів названо правильно", "На головну", onAgain, onBack)
            return@Column
        }
        val round = rounds[index]
        val figure = round.figure
        StepBar(rounds.size, index + 1, Modifier.padding(horizontal = 16.dp))
        // Every figure starts from its picture.
        val scroll = remember(index) { ScrollState(0) }
        Column(Modifier.weight(1f).verticalScroll(scroll).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                figure.night?.let { FigureView(it, "Уночі", Modifier.weight(1f)) }
                figure.day?.let { FigureView(it, "Удень", Modifier.weight(1f)) }
            }
            Text("Що означає ця сигналізація?", style = ZnakyType.title2, color = c.textPrimary, modifier = Modifier.padding(vertical = 4.dp).semantics { heading() })
            round.answers.forEach { answer ->
                GameOption(answer, right = answer == figure.answer, picked = picked) {
                    picked = answer
                    if (answer == figure.answer) right++
                }
            }
            if (picked != null) {
                Text("Правила судноплавства на ВВШ, додаток 1, рис. ${figure.n}", style = ZnakyType.footnote, color = c.textSecondary, modifier = Modifier.padding(horizontal = 4.dp))
                Text(figure.caption, style = ZnakyType.callout, color = c.textPrimary, modifier = Modifier.padding(horizontal = 4.dp))
                ZButton("Відкрити пункт", onClick = { onOpenPoint(figure) }, kind = ButtonKind.Tinted, modifier = Modifier.fillMaxWidth())
            }
        }
        ZButton(
            if (index == rounds.lastIndex) "Результат" else "Далі", onClick = { index++; picked = null }, enabled = picked != null,
            modifier = Modifier.fillMaxWidth().padding(16.dp),
        )
    }
}

@Composable
private fun FigureView(view: WaterView, title: String, modifier: Modifier) {
    val c = ZnakyTheme.colors
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(Modifier.fillMaxWidth().height(190.dp).clip(RoundedCornerShape(14.dp)).background(Color.White).padding(6.dp), contentAlignment = Alignment.Center) {
            WaterPicture(view.image, "Рисунок сигналізації, ${title.lowercase()}", Modifier.aspectRatio(view.w.toFloat() / view.h, matchHeightConstraintsFirst = view.w < view.h))
        }
        Text(title, style = ZnakyType.footnote, color = c.textSecondary)
    }
}
