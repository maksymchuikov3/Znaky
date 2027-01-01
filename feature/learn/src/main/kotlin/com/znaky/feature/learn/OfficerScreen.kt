package com.znaky.feature.learn

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.rememberLazyListState
import com.znaky.core.designsystem.component.ScrollTrack
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.znaky.core.art.Officer
import com.znaky.core.art.OfficerScheme
import com.znaky.core.designsystem.art.ArtImage
import com.znaky.core.designsystem.component.TopBar
import com.znaky.core.designsystem.component.ZSheet
import com.znaky.core.designsystem.component.ZButton
import com.znaky.core.designsystem.theme.ZnakyTheme
import com.znaky.core.designsystem.theme.ZnakyType

/** What the picture of a card shows. */
internal enum class OfficerPicture {
    /** The crossroads from above, with cars, trams or pedestrians. */
    CARS, TRAMS, WALKERS, SPECIAL,

    /** The officer as a driver sees him, with the allowed moves below. */
    SEEN,

    /** The figure alone, or a small scene of its own. */
    FIGURE, PRIORITY, HAZARD, RAILWAY,
}

/** Paragraphs of the official text: point [n] of the ПДР, the ones that begin with [starts]. */
@Immutable
internal data class Clause(val n: String, val starts: List<String>) {
    constructor(n: String, vararg starts: String) : this(n, starts.toList())

    fun find(book: PdrBook): List<PdrBlock> {
        val blocks = book.sections.firstOrNull { it.n == n.substringBefore('.').toInt() }?.points.orEmpty().filter { it.n == n }.flatMap { it.blocks }
        return starts.mapNotNull { start -> blocks.firstOrNull { it.text.startsWith(start) } }
    }
}

/**
 * One signal of the traffic officer seen from one side. [pose] is the figure and [view] the side it
 * is seen from (core:art Officer), [scheme] the signal at the crossroads (core:art OfficerScheme),
 * [focus] the approaches the scheme shows, [clauses] the verbatim text of the ПДР under the picture.
 */
@Immutable
internal data class OfficerSignal(
    val id: String,
    val group: String,
    val title: String,
    val pose: String,
    val scheme: String?,
    val focus: String,
    val ref: String,
    val clauses: List<Clause>,
    val cars: String? = null,
    val tram: String? = null,
    val walkers: String? = null,
    val picture: OfficerPicture = if (scheme != null) OfficerPicture.CARS else OfficerPicture.FIGURE,
    val view: Officer.View = Officer.View.FRONT,
)

@Immutable
internal data class OfficerGroup(val id: String, val name: String, val color: Color, val pose: String, val note: String, val view: Officer.View = Officer.View.FRONT)

internal object OfficerGuide {
    val groups = listOf(
        OfficerGroup("a", "Руки в сторони", Color(0xFF3D8BD9), "sides", "Руки витягнуті в сторони, опущені або права рука зігнута перед грудьми: це один сигнал (п. 8.8 «а»)."),
        OfficerGroup("b", "Права рука вперед", Color(0xFF2FA66F), "forward", "Права рука витягнута вперед (п. 8.8 «б»)."),
        OfficerGroup("c", "Рука вгору", Color(0xFFE0566A), "up", "Рука піднята вгору: рух заборонено всім (п. 8.8 «в»)."),
        OfficerGroup("v", "Очима водія", Color(0xFF2E9AA6), "forward", "Як регулювальника видно з дороги і який рух дозволено автомобілю з цього боку (п. 8.8).", Officer.View.LEFT),
        OfficerGroup("t", "Трамвай", Color(0xFF7A63C9), "sides", "Напрямки, дозволені трамваю за кожним сигналом (п. 8.8)."),
        OfficerGroup("p", "Пішоходи", Color(0xFF4F8F4A), "down", "Де дозволено переходити проїзну частину за кожним сигналом (п. 8.8, 4.9)."),
        OfficerGroup("o", "Інші сигнали", Color(0xFFD99A12), "whistle", "Хто такий регулювальник, перевага над світлофором, свисток, жезл, вимога зупинитися, переїзд (п. 1.10, 8.3, 8.8–8.11, 20.5)."),
    )

    private const val STOP = "Рух заборонено."

    private const val A = "руки витягнуті в сторони"
    private const val A_SIDES = "з лівого і правого боків"
    private const val A_CHEST = "з боку грудей і спини"
    private const val B = "права рука витягнута вперед"
    private const val B_LEFT = "з лівого боку"
    private const val B_CHEST = "з боку грудей -"
    private const val B_RIGHT = "з правого боку та спини"
    private const val C = "рука піднята вгору"
    private const val C_ALL = "рух усіх транспортних засобів і пішоходів заборонено в усіх"

    private fun p88(vararg starts: String) = listOf(Clause("8.8", *starts))

    private val wholeA = p88(A, A_SIDES, A_CHEST)
    private val wholeB = p88(B, B_LEFT, B_CHEST, B_RIGHT)
    private val wholeC = p88(C, C_ALL)

    private fun seen(id: String, title: String, signal: String, side: Char, view: Officer.View, cars: String, pose: String = signal) = OfficerSignal(
        "v-$id", "v", title, pose, signal, side.toString(),
        ref = when (signal) { "sides" -> "8.8 «а»"; "forward" -> "8.8 «б»"; else -> "8.8 «в»" },
        clauses = when (signal) {
            "sides" -> p88(A, if (side in "WE") A_SIDES else A_CHEST)
            "forward" -> p88(B, when (side) { 'E' -> B_LEFT; 'S' -> B_CHEST; else -> B_RIGHT })
            else -> wholeC
        },
        cars = cars, picture = OfficerPicture.SEEN, view = view,
    )

    val signals = listOf(
        OfficerSignal("a-all", "a", "Руки в сторони: усі боки", "sides", "sides", "SNEW", "8.8 «а»", wholeA,
            cars = "З лівого і правого боків: прямо і праворуч. З боку грудей і спини рух заборонено.",
            tram = "З лівого і правого боків: лише прямо.",
            walkers = "За спиною та перед грудьми регулювальника."),
        OfficerSignal("a-side", "a", "З лівого і правого боків", "sides", "sides", "WE", "8.8 «а»", p88(A, A_SIDES),
            cars = "Прямо і праворуч.", tram = "Лише прямо."),
        OfficerSignal("a-front", "a", "З боку грудей і спини", "sides", "sides", "SN", "8.8 «а»", p88(A, A_CHEST),
            cars = STOP, tram = STOP),
        OfficerSignal("a-down", "a", "Руки опущені", "down", "sides", "SNEW", "8.8 «а»", wholeA,
            cars = "Той самий сигнал, що й руки в сторони.", tram = "З лівого і правого боків: лише прямо.",
            walkers = "За спиною та перед грудьми регулювальника."),
        OfficerSignal("a-chest", "a", "Права рука зігнута перед грудьми", "chest", "sides", "SNEW", "8.8 «а»", wholeA,
            cars = "Той самий сигнал, що й руки в сторони.", tram = "З лівого і правого боків: лише прямо.",
            walkers = "За спиною та перед грудьми регулювальника."),

        OfficerSignal("b-all", "b", "Права рука вперед: усі боки", "forward", "forward", "SNEW", "8.8 «б»", wholeB,
            cars = "З лівого боку: у всіх напрямках. З боку грудей: лише праворуч. З правого боку та спини рух заборонено.",
            tram = "З лівого боку: ліворуч. З боку грудей: праворуч.", walkers = "За спиною регулювальника."),
        OfficerSignal("b-left", "b", "З лівого боку", "forward", "forward", "E", "8.8 «б»", p88(B, B_LEFT),
            cars = "У всіх напрямках.", tram = "Ліворуч."),
        OfficerSignal("b-chest", "b", "З боку грудей", "forward", "forward", "S", "8.8 «б»", p88(B, B_CHEST),
            cars = "Лише праворуч.", tram = "Лише праворуч."),
        OfficerSignal("b-right", "b", "З правого боку та спини", "forward", "forward", "WN", "8.8 «б»", p88(B, B_RIGHT),
            cars = STOP, tram = STOP),

        OfficerSignal("c-up", "c", "Рука піднята вгору", "up", "up", "SNEW", "8.8 «в»", wholeC,
            cars = STOP, tram = STOP, walkers = "Перехід заборонено."),
        OfficerSignal("c-late", "c", "Зупинитися без екстреного гальмування неможливо", "up", "up", "S", "8.11", listOf(Clause("8.11", "Водіям, які"))),
        OfficerSignal("o-where", "c", "Де зупинитися на заборонний сигнал", "up", null, "", "8.10", listOf(Clause("8.10", "У разі подання"))),

        seen("a-chest", "Видно груди, руки в сторони", "sides", 'S', Officer.View.FRONT, STOP),
        seen("a-back", "Видно спину, руки в сторони", "sides", 'N', Officer.View.BACK, STOP),
        seen("a-left", "Стоїть лівим боком, руки в сторони", "sides", 'E', Officer.View.LEFT, "Прямо і праворуч."),
        seen("a-right", "Стоїть правим боком, руки в сторони", "sides", 'W', Officer.View.RIGHT, "Прямо і праворуч."),
        seen("a-down", "Стоїть боком, руки опущені", "sides", 'W', Officer.View.RIGHT, "Прямо і праворуч.", pose = "down"),
        seen("a-bent", "Стоїть боком, рука зігнута перед грудьми", "sides", 'W', Officer.View.RIGHT, "Прямо і праворуч.", pose = "chest"),
        seen("b-left", "Жезл спрямований ліворуч", "forward", 'E', Officer.View.LEFT, "У всіх напрямках."),
        seen("b-chest", "Видно груди, жезл уперед", "forward", 'S', Officer.View.FRONT, "Лише праворуч."),
        seen("b-right", "Жезл спрямований праворуч", "forward", 'W', Officer.View.RIGHT, STOP),
        seen("b-back", "Видно спину, жезл уперед", "forward", 'N', Officer.View.BACK, STOP),
        seen("c-up", "Рука вгорі, з будь-якого боку", "up", 'W', Officer.View.RIGHT, STOP),

        OfficerSignal("t-sides", "t", "Руки в сторони: трамвай прямо", "sides", "sides", "EW", "8.8 «а»", p88(A, A_SIDES),
            tram = "З лівого і правого боків: лише прямо.", picture = OfficerPicture.TRAMS),
        OfficerSignal("t-sides-stop", "t", "Руки в сторони: груди і спина", "sides", "sides", "SN", "8.8 «а»", p88(A, A_CHEST),
            tram = STOP, picture = OfficerPicture.TRAMS),
        OfficerSignal("t-left", "t", "Рука вперед: з лівого боку", "forward", "forward", "E", "8.8 «б»", p88(B, B_LEFT),
            tram = "Ліворуч.", picture = OfficerPicture.TRAMS),
        OfficerSignal("t-chest", "t", "Рука вперед: з боку грудей", "forward", "forward", "S", "8.8 «б»", p88(B, B_CHEST),
            tram = "Лише праворуч.", picture = OfficerPicture.TRAMS),
        OfficerSignal("t-forward-stop", "t", "Рука вперед: правий бік і спина", "forward", "forward", "WN", "8.8 «б»", p88(B, B_RIGHT),
            tram = STOP, picture = OfficerPicture.TRAMS),
        OfficerSignal("t-up", "t", "Рука вгору: трамвай стоїть", "up", "up", "SNEW", "8.8 «в»", wholeC,
            tram = STOP, picture = OfficerPicture.TRAMS),

        OfficerSignal("p-sides", "p", "Руки в сторони, опущені або зігнута перед грудьми", "sides", "sides", "", "8.8 «а»", p88(A, A_SIDES, A_CHEST),
            walkers = "Дозволено за спиною та перед грудьми регулювальника.", picture = OfficerPicture.WALKERS),
        OfficerSignal("p-forward", "p", "Права рука вперед", "forward", "forward", "", "8.8 «б»", p88(B, B_LEFT, B_RIGHT),
            walkers = "Дозволено за спиною регулювальника.", picture = OfficerPicture.WALKERS),
        OfficerSignal("p-up", "p", "Рука піднята вгору", "up", "up", "", "8.8 «в»", wholeC,
            walkers = "Перехід заборонено.", picture = OfficerPicture.WALKERS),
        OfficerSignal("p-late", "p", "Перехід не закінчено", "up", "up", "", "4.9", listOf(Clause("4.9", "У місцях, де рух", "У таких місцях")),
            picture = OfficerPicture.WALKERS),
        OfficerSignal("p-turn", "p", "Автомобіль повертає, пішоходи переходять", "sides", "sides", "W", "16.2", listOf(Clause("16.2", "На регульованих і нерегульованих")),
            picture = OfficerPicture.WALKERS),

        OfficerSignal("o-who", "o", "Хто такий регулювальник", "disc", null, "", "1.10", listOf(Clause("1.10", "регулювальник - "))),
        OfficerSignal("o-priority", "o", "Перевага над світлофором і знаками", "sides", null, "", "8.3", listOf(Clause("8.3", "Сигнали регулювальника", "Сигнали світлофорів", "Водії та пішоходи")),
            picture = OfficerPicture.PRIORITY),
        OfficerSignal("o-crossroads", "o", "Регульоване перехрестя", "sides", "sides", "SNEW", "16.1", listOf(Clause("16.1", "Перехрестя, де", "У разі вимкнення"))),
        OfficerSignal("o-whistle", "o", "Свисток", "whistle", null, "", "8.8", p88("Для привертання уваги")),
        OfficerSignal("o-baton", "o", "Жезл", "down", null, "", "8.8", p88("Жезл використовується")),
        OfficerSignal("o-other", "o", "Інші зрозумілі сигнали", "forward", null, "", "8.8", p88("Регулювальник може подавати")),
        OfficerSignal("o-stop", "o", "Вимога зупинитися", "stop", null, "", "8.9",
            listOf(Clause("8.9", "Вимога про зупинку", "сигнального диска", "увімкненого проблискового", "гучномовного", "спеціального табло", "Водій повинен зупинити"))),
        OfficerSignal("o-hazard", "o", "Зупинка на вимогу поліцейського: аварійна сигналізація", "stop", null, "", "9.9 «б»",
            listOf(Clause("9.9", "Аварійна світлова сигналізація", "у разі зупинки на вимогу")), picture = OfficerPicture.HAZARD),
        OfficerSignal("o-special", "o", "Автомобіль з маячком і регулювальник", "sides", "sides", "S", "3.1, 3.2",
            listOf(Clause("3.1", "Водії оперативних"), Clause("3.2", "У разі наближення")), picture = OfficerPicture.SPECIAL),
        OfficerSignal("o-railway", "o", "Черговий по переїзду", "up", null, "", "20.5 «а»",
            listOf(Clause("20.5", "Рух через переїзд", "черговий по переїзду")), picture = OfficerPicture.RAILWAY),
    )

    fun inGroup(id: String) = signals.filter { it.group == id }
}

/**
 * The traffic officer, laid out like the sign catalogue: groups of signals on top, a grid of
 * cards (the crossroads from above with the officer's figure), each card opening from the bottom
 * with what cars, trams and pedestrians may do and the official text of the ПДР. «Тест» runs the officer questions.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun OfficerScreen(onBack: () -> Unit, onTest: () -> Unit, viewModel: RulesViewModel = hiltViewModel()) {
    val c = ZnakyTheme.colors
    val book by viewModel.book(PdrText.PDR).collectAsStateWithLifecycle()
    var selected by rememberSaveable { mutableStateOf("a") }
    var opened by rememberSaveable { mutableStateOf<String?>(null) }
    val group = OfficerGuide.groups.first { it.id == selected }
    val shown = OfficerGuide.inGroup(selected)
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = Modifier.fillMaxSize().background(c.background).statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item(key = "top", span = { GridItemSpan(maxLineSpan) }) {
            TopBar(onBack = onBack)
        }
        item(key = "title", span = { GridItemSpan(maxLineSpan) }) {
            Column(Modifier.padding(horizontal = 4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Регулювальник", style = ZnakyType.largeTitle, color = c.textPrimary, modifier = Modifier.semantics { heading() })
                Text(
                    "Що дозволяє кожен сигнал з кожного боку. На схемах регулювальник стоїть грудьми донизу; зелене — дозволено, червоне — стоп.",
                    style = ZnakyType.callout,
                    color = c.textSecondary,
                )
            }
        }
        item(key = "groups", span = { GridItemSpan(maxLineSpan) }) {
            val stripState = rememberLazyListState()
            Column {
            LazyRow(state = stripState, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(OfficerGuide.groups, key = { it.id }) { g ->
                    val on = g.id == selected
                    val bg by animateColorAsState(if (on) g.color.copy(alpha = 0.16f) else c.surface, label = "group")
                    Row(
                        Modifier
                            .clip(CircleShape)
                            .background(bg)
                            .border(if (on) 2.dp else 0.dp, if (on) g.color else c.surface, CircleShape)
                            .clickable(role = Role.Tab) { selected = g.id }
                            .semantics { this.selected = on }
                            .heightIn(min = 44.dp)
                            .padding(start = 8.dp, end = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        ArtImage(null, Modifier.size(width = 20.dp, height = 34.dp)) { Officer.pose(this, g.pose, view = g.view) }
                        Text(g.name, style = ZnakyType.footnote, color = if (on) c.textPrimary else c.textSecondary, maxLines = 1)
                    }
                }
            }
                ScrollTrack(stripState, Modifier.padding(horizontal = 0.dp))
            }
        }
        item(key = "note:$selected", span = { GridItemSpan(maxLineSpan) }) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("${group.name.uppercase()} · ${shown.size}", style = ZnakyType.footnote, color = group.color)
                Text(group.note, style = ZnakyType.subhead, color = c.textSecondary)
            }
        }
        items(shown, key = { it.id }) { s ->
            Column(
                Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(c.surface)
                    .clickable(role = Role.Button, onClickLabel = "Відкрити «${s.title}»") { opened = s.id },
            ) {
                SignalPicture(s, Modifier.fillMaxWidth().aspectRatio(1f), animate = false)
                Text(
                    s.title,
                    style = ZnakyType.footnote,
                    color = c.textPrimary,
                    minLines = 2,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                )
            }
        }
        item(key = "testButton", span = { GridItemSpan(maxLineSpan) }) {
            ZButton("Тест: сигнали регулювальника", onClick = onTest, icon = Icons.Rounded.Quiz, modifier = Modifier.fillMaxWidth().padding(top = 6.dp))
        }
    }
    val s = OfficerGuide.signals.firstOrNull { it.id == opened }
    if (s != null) {
        ZSheet(onDismiss = { opened = null }) {
            Column(
                Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(s.title, style = ZnakyType.title2, color = c.textPrimary)
                SignalPicture(s, Modifier.fillMaxWidth().aspectRatio(1.25f), animate = true)
                s.cars?.let { Rule("Автомобілі", it, c.primaryTint, c.onPrimaryTint) }
                s.tram?.let { Rule("Трамвай", it, c.purpleTint, c.purple) }
                s.walkers?.let { Rule("Пішоходи", it, c.successTint, c.success) }
                book?.let { b -> Official(s, b) }
                ZButton("Перевірити себе", onClick = {
                    opened = null
                    onTest()
                }, icon = Icons.Rounded.Quiz, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun Rule(who: String, text: String, bg: Color, ink: Color) {
    val c = ZnakyTheme.colors
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(bg).padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(who.uppercase(), style = ZnakyType.caption, color = ink)
        Text(text, style = ZnakyType.body, color = c.textPrimary)
    }
}

/** The paragraphs of the ПДР behind the card, word for word. */
@Composable
private fun Official(s: OfficerSignal, book: PdrBook) {
    val c = ZnakyTheme.colors
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(c.surfaceMuted).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text("ПДР п. ${s.ref}", style = ZnakyType.caption, color = c.textTertiary)
        s.clauses.flatMap { it.find(book) }.forEach { block ->
            Text(listOfNotNull(block.mark, block.text).joinToString(" "), style = ZnakyType.subhead, color = c.textSecondary)
        }
    }
}

/** The crossroads from above with the figure in the corner, or the figure alone; the baton nods when [animate]. */
@Composable
private fun SignalPicture(s: OfficerSignal, modifier: Modifier, animate: Boolean) {
    val c = ZnakyTheme.colors
    val t = if (animate) {
        val loop = rememberInfiniteTransition(label = "officer")
        loop.animateFloat(0f, 1f, infiniteRepeatable(tween(1600, easing = LinearEasing), RepeatMode.Restart), label = "nod").value
    } else {
        0f
    }
    Box(modifier.clip(RoundedCornerShape(20.dp)).background(if (c.isDark) c.surfaceMuted else c.primaryTint)) {
        when (s.picture) {
            OfficerPicture.SEEN -> if (!animate) {
                // The card shows what the driver sees; the sheet adds the scheme from above.
                ArtImage(s.title, Modifier.fillMaxSize()) {
                    OfficerScheme.seen(this, s.scheme.orEmpty(), s.focus.first(), s.pose, s.view, c.isDark)
                }
            } else {
                Scheme(s, t)
            }
            OfficerPicture.FIGURE -> ArtImage("Регулювальник", Modifier.fillMaxSize().padding(12.dp)) { Officer.pose(this, s.pose, t) }
            OfficerPicture.PRIORITY -> ArtImage(s.title, Modifier.fillMaxSize().padding(6.dp)) { OfficerScheme.priority(this, t) }
            OfficerPicture.HAZARD -> ArtImage(s.title, Modifier.fillMaxSize()) { OfficerScheme.hazard(this, c.isDark, t) }
            OfficerPicture.RAILWAY -> ArtImage(s.title, Modifier.fillMaxSize().padding(6.dp)) { OfficerScheme.railway(this, c.isDark, t) }
            else -> Scheme(s, t)
        }
    }
}

@Composable
private fun BoxScope.Scheme(s: OfficerSignal, t: Float) {
    val c = ZnakyTheme.colors
    ArtImage("Схема перехрестя: ${s.title}", Modifier.fillMaxSize()) {
        OfficerScheme.draw(
            this, s.scheme.orEmpty(), s.focus, answers = true, dark = c.isDark,
            tram = s.picture == OfficerPicture.TRAMS,
            walkers = s.picture == OfficerPicture.WALKERS,
            special = s.picture == OfficerPicture.SPECIAL,
        )
    }
    Box(
        Modifier.align(Alignment.BottomStart).padding(6.dp).fillMaxHeight(0.42f).aspectRatio(0.62f).clip(RoundedCornerShape(12.dp)).background(c.surface.copy(alpha = 0.92f)),
    ) {
        ArtImage("Регулювальник", Modifier.fillMaxSize().padding(3.dp)) { Officer.pose(this, s.pose, t, s.view) }
    }
}
