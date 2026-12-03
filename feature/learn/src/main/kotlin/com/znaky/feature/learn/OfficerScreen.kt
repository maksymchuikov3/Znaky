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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import com.znaky.core.art.Officer
import com.znaky.core.art.OfficerScheme
import com.znaky.core.designsystem.art.ArtImage
import com.znaky.core.designsystem.component.Pill
import com.znaky.core.designsystem.component.TopBar
import com.znaky.core.designsystem.component.ZButton
import com.znaky.core.designsystem.theme.ZnakyTheme
import com.znaky.core.designsystem.theme.ZnakyType

/**
 * One signal of the traffic officer seen from one side. [pose] is the figure (core:art Officer),
 * [scheme] the crossroads from above (core:art OfficerScheme) or null for signals without one,
 * [focus] the approaches the scheme shows.
 */
@Immutable
internal data class OfficerSignal(
    val id: String,
    val group: String,
    val title: String,
    val pose: String,
    val scheme: String?,
    val focus: String,
    val cars: String,
    val tram: String? = null,
    val walkers: String? = null,
    val ref: String,
)

@Immutable
internal data class OfficerGroup(val id: String, val name: String, val color: Color, val pose: String, val note: String)

internal object OfficerGuide {
    val groups = listOf(
        OfficerGroup("a", "Руки в сторони", Color(0xFF3D8BD9), "sides", "Руки витягнуті в сторони, опущені або права рука зігнута перед грудьми — це один сигнал (п. 8.8 «а»)."),
        OfficerGroup("b", "Права рука вперед", Color(0xFF2FA66F), "forward", "Права рука витягнута вперед (п. 8.8 «б»). Найбільше свободи — з лівого боку регулювальника."),
        OfficerGroup("c", "Рука вгору", Color(0xFFE0566A), "up", "Рука піднята вгору: рух заборонено всім (п. 8.8 «в»)."),
        OfficerGroup("o", "Інші сигнали", Color(0xFFD99A12), "whistle", "Свисток, жезл, вимога зупинитися, перевага над світлофором (п. 8.3, 8.8–8.11)."),
    )

    private const val STOP = "Рух заборонено: зупиніться перед стоп-лінією, а якщо її немає — перед переходом чи перехрестям."

    val signals = listOf(
        OfficerSignal("a-all", "a", "Руки в сторони: усі боки", "sides", "sides", "SNEW",
            "З боків рук — прямо і праворуч. З боку грудей і спини — стоп.", "З боків рук — лише прямо.", "Переходять за спиною і перед грудьми.", "8.8 «а»"),
        OfficerSignal("a-side", "a", "З боку рук (зліва чи справа)", "sides", "sides", "WE",
            "Можна прямо і праворуч. Ліворуч і на розворот не можна.", "Лише прямо.", null, "8.8 «а»"),
        OfficerSignal("a-front", "a", "З боку грудей або спини", "sides", "sides", "SN", STOP, "Стоп.", null, "8.8 «а»"),
        OfficerSignal("a-down", "a", "Руки опущені", "down", "sides", "SNEW",
            "Те саме, що руки в сторони: з боків — прямо і праворуч, з грудей і спини — стоп.", "З боків — лише прямо.", null, "8.8 «а»"),
        OfficerSignal("a-chest", "a", "Права рука перед грудьми", "chest", "sides", "SNEW",
            "Те саме, що руки в сторони: з боків — прямо і праворуч, з грудей і спини — стоп.", "З боків — лише прямо.", null, "8.8 «а»"),
        OfficerSignal("a-walk", "a", "Пішоходи при руках у сторони", "sides", "sides", "",
            "Транспорт з боку грудей і спини стоїть, тож пішоходи переходять там.", null, "Можна за спиною і перед грудьми регулювальника.", "8.8 «а»"),
        OfficerSignal("b-all", "b", "Права рука вперед: усі боки", "forward", "forward", "SNEW",
            "З лівого боку — будь-куди. З боку грудей — лише праворуч. З правого боку і спини — стоп.", "З лівого боку — лише ліворуч.", "Переходять лише за спиною.", "8.8 «б»"),
        OfficerSignal("b-left", "b", "З лівого боку", "forward", "forward", "E",
            "У всіх напрямках: прямо, праворуч, ліворуч і на розворот.", "Лише ліворуч.", null, "8.8 «б»"),
        OfficerSignal("b-chest", "b", "З боку грудей", "forward", "forward", "S",
            "Лише праворуч, усім транспортним засобам, і трамваю теж.", null, null, "8.8 «б»"),
        OfficerSignal("b-right", "b", "З правого боку або спини", "forward", "forward", "WN", STOP, "Стоп.", null, "8.8 «б»"),
        OfficerSignal("b-walk", "b", "Пішоходи при руці вперед", "forward", "forward", "",
            "Транспорт зі спини стоїть, тож пішоходи переходять там.", null, "Лише за спиною регулювальника.", "8.8 «б»"),
        OfficerSignal("c-up", "c", "Рука піднята вгору", "up", "up", "SNEW",
            "Рух заборонено всім транспортним засобам і пішоходам у всіх напрямках.", "Стоп.", "Стоп.", "8.8 «в»"),
        OfficerSignal("c-late", "c", "Не встигаєте зупинитися", "up", "up", "S",
            "Якщо рука піднялася, коли ви вже так близько, що зупинитися можна лише екстреним гальмуванням, — їдьте далі, забезпечивши безпеку.", null, null, "8.11"),
        OfficerSignal("o-priority", "o", "Регулювальник важливіший", "sides", null, "",
            "Сигнали регулювальника мають перевагу над світлофором і знаками. Його додаткові вимоги виконують, навіть якщо вони суперечать світлофору, знакам чи розмітці.", null, null, "8.3"),
        OfficerSignal("o-whistle", "o", "Свисток", "whistle", null, "",
            "Свистком регулювальник лише привертає увагу. Що робити, показує положення корпусу й рук.", null, null, "8.8"),
        OfficerSignal("o-stop", "o", "Вимога зупинитися", "stop", null, "",
            "Поліцейський вказує на авто диском з червоним сигналом або рукою, а потім — місце зупинки. Також: проблисковий маячок, гучномовець або табло. Зупиніться там, де вказано, за правилами зупинки.", null, null, "8.9"),
        OfficerSignal("o-baton", "o", "Жезл", "down", null, "",
            "Жезл використовують поліцейські та працівники військової інспекції безпеки дорожнього руху, лише для регулювання руху.", null, null, "8.8"),
        OfficerSignal("o-where", "o", "Де зупинитися на «стоп»", "up", null, "",
            "Перед стоп-лінією 1.12 або знаком 5.69 «Місце зупинки». Якщо їх немає — перед пішохідним переходом, а якщо і його немає — перед перехрещуваною проїзною частиною, не заважаючи пішоходам.", null, null, "8.10"),
        OfficerSignal("o-other", "o", "Інші зрозумілі сигнали", "forward", null, "",
            "Регулювальник може подавати й інші сигнали, зрозумілі водіям і пішоходам, — їх теж виконують.", null, null, "8.8"),
    )

    fun inGroup(id: String) = signals.filter { it.group == id }
}

/**
 * The traffic officer, laid out like the sign catalogue: groups of signals on top, a grid of
 * cards (the crossroads from above with the officer's figure), each card opening from the bottom
 * with what cars, trams and pedestrians may do. «Тест» runs the officer questions.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun OfficerScreen(onBack: () -> Unit, onTest: () -> Unit) {
    val c = ZnakyTheme.colors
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
            TopBar(onBack = onBack) { Pill("Тест", icon = Icons.Rounded.Quiz, onClick = onTest) }
        }
        item(key = "title", span = { GridItemSpan(maxLineSpan) }) {
            Column(Modifier.padding(horizontal = 4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Регулювальник", style = ZnakyType.largeTitle, color = c.textPrimary, modifier = Modifier.semantics { heading() })
                Text(
                    "Що дозволяє кожен сигнал з кожного боку. На схемах регулювальник стоїть грудьми донизу; зелене — можна, червоне — стоп.",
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
                        ArtImage(null, Modifier.size(width = 20.dp, height = 34.dp)) { Officer.pose(this, g.pose) }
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
        val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(onDismissRequest = { opened = null }, sheetState = sheet, containerColor = c.surface) {
            Column(
                Modifier.fillMaxWidth().navigationBarsPadding().verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(s.title, style = ZnakyType.title2, color = c.textPrimary)
                SignalPicture(s, Modifier.fillMaxWidth().aspectRatio(1.25f), animate = true)
                Rule("Автомобілі", s.cars, c.primaryTint, c.onPrimaryTint)
                s.tram?.let { Rule("Трамвай", it, c.purpleTint, c.purple) }
                s.walkers?.let { Rule("Пішоходи", it, c.successTint, c.success) }
                Pill("п. ${s.ref} ПДР", background = c.surfaceMuted, contentColor = c.textSecondary)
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
        if (s.scheme != null) {
            ArtImage("Схема перехрестя: ${s.title}", Modifier.fillMaxSize()) {
                OfficerScheme.draw(this, s.scheme, s.focus.ifEmpty { "SNEW" }, answers = true, dark = c.isDark)
            }
            Box(
                Modifier.align(Alignment.BottomStart).padding(6.dp).fillMaxHeight(0.42f).aspectRatio(0.62f).clip(RoundedCornerShape(12.dp)).background(c.surface.copy(alpha = 0.92f)),
            ) {
                ArtImage("Регулювальник", Modifier.fillMaxSize().padding(3.dp)) { Officer.pose(this, s.pose, t) }
            }
        } else {
            ArtImage("Регулювальник", Modifier.fillMaxSize().padding(12.dp)) { Officer.pose(this, s.pose, t) }
        }
    }
}
