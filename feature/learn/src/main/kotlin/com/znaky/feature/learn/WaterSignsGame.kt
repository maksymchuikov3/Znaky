package com.znaky.feature.learn

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.znaky.core.designsystem.component.ButtonKind
import com.znaky.core.designsystem.component.LoadingBox
import com.znaky.core.designsystem.component.StepBar
import com.znaky.core.designsystem.component.TopBar
import com.znaky.core.designsystem.component.ZButton
import com.znaky.core.designsystem.theme.ZnakyTheme
import com.znaky.core.designsystem.theme.ZnakyType
import kotlin.random.Random

internal const val WATER_ROUNDS = 10

internal data class WaterRound(val sign: WaterSign, val names: List<String>)

/** Different signs, each with three official names of the same group beside its own. */
internal fun waterRounds(groups: List<WaterSignGroup>, random: Random): List<WaterRound> =
    groups.flatMap { g -> g.signs.map { g to it } }.shuffled(random).take(WATER_ROUNDS).map { (group, sign) ->
        val others = group.signs.map { it.name }.distinct().filter { it != sign.name }.shuffled(random).take(3)
        WaterRound(sign, (others + sign.name).shuffled(random))
    }

@Composable
internal fun WaterSignsGameScreen(onBack: () -> Unit) {
    val groups = rememberWaterSigns() ?: return LoadingBox()
    var seed by rememberSaveable { mutableIntStateOf(Random.nextInt()) }
    WaterSignsGame(remember(seed) { waterRounds(groups, Random(seed)) }, onBack) { seed = Random.nextInt() }
}

/** «Назвати знак»: ten signs of annexes 4 and 5, without a timer. */
@Composable
internal fun WaterSignsGame(rounds: List<WaterRound>, onBack: () -> Unit, onAgain: () -> Unit) {
    val c = ZnakyTheme.colors
    var index by rememberSaveable(rounds) { mutableIntStateOf(0) }
    var right by rememberSaveable(rounds) { mutableIntStateOf(0) }
    var picked by rememberSaveable(rounds) { mutableStateOf<String?>(null) }
    Column(Modifier.fillMaxSize().background(c.background).statusBarsPadding().navigationBarsPadding()) {
        TopBar(onBack = onBack, close = true) {
            Text("Назвати знак", style = ZnakyType.bodyStrong, color = c.textPrimary, modifier = Modifier.weight(1f).padding(start = 4.dp))
            if (index < rounds.size) Text("${index + 1} з ${rounds.size}", style = ZnakyType.footnote, color = c.textSecondary, modifier = Modifier.padding(end = 10.dp))
        }
        if (index >= rounds.size) {
            GameResult(right, rounds.size, "знаків названо правильно", "До знаків", onAgain, onBack)
            return@Column
        }
        val round = rounds[index]
        StepBar(rounds.size, index + 1, Modifier.padding(horizontal = 16.dp))
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            SignPicture(round.sign, "Знак, який треба назвати", Modifier.fillMaxWidth().height(210.dp))
            round.names.forEach { name ->
                GameOption(name, right = name == round.sign.name, picked = picked) {
                    picked = name
                    if (name == round.sign.name) right++
                }
            }
            if (picked != null) Text("${round.sign.index} · ${round.sign.about}", style = ZnakyType.subhead, color = c.textSecondary, modifier = Modifier.padding(horizontal = 4.dp))
        }
        ZButton(
            if (index == rounds.lastIndex) "Результат" else "Далі", onClick = { index++; picked = null }, enabled = picked != null,
            modifier = Modifier.fillMaxWidth().padding(16.dp),
        )
    }
}

/** An answer of the two water games: once something is [picked], the right one turns green and a wrong choice red. */
@Composable
internal fun GameOption(text: String, right: Boolean, picked: String?, onPick: () -> Unit) {
    val c = ZnakyTheme.colors
    val correct = picked != null && right
    val wrong = picked == text && !right
    val shape = RoundedCornerShape(16.dp)
    Box(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (correct) c.successTint else if (wrong) c.errorTint else c.surface)
            .border(1.5.dp, if (correct) c.success else if (wrong) c.error else c.separator, shape)
            .clickable(enabled = picked == null, role = Role.Button, onClick = onPick)
            .semantics { if (correct) stateDescription = "Правильно" else if (wrong) stateDescription = "Помилка" }
            .heightIn(min = 52.dp)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        contentAlignment = Alignment.CenterStart,
    ) { Text(text, style = ZnakyType.callout, color = c.textPrimary) }
}

/** «9 із 10» at the end of a water game. */
@Composable
internal fun ColumnScope.GameResult(right: Int, total: Int, what: String, backTitle: String, onAgain: () -> Unit, onBack: () -> Unit) {
    val c = ZnakyTheme.colors
    Column(Modifier.weight(1f).fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Text("$right із $total", style = ZnakyType.largeTitle, color = c.textPrimary, modifier = Modifier.semantics { heading() })
        Text(what, style = ZnakyType.callout, color = c.textSecondary)
    }
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        ZButton("Ще раз", onClick = onAgain, modifier = Modifier.fillMaxWidth())
        ZButton(backTitle, onClick = onBack, kind = ButtonKind.Tinted, modifier = Modifier.fillMaxWidth())
    }
}
