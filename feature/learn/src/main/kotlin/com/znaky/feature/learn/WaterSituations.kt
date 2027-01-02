package com.znaky.feature.learn

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.znaky.core.designsystem.R as DsR
import com.znaky.core.designsystem.component.ButtonKind
import com.znaky.core.designsystem.component.LargeTitle
import com.znaky.core.designsystem.component.LoadingBox
import com.znaky.core.designsystem.component.MovingPicture
import com.znaky.core.designsystem.component.ScenePicture
import com.znaky.core.designsystem.component.StepBar
import com.znaky.core.designsystem.component.TopBar
import com.znaky.core.designsystem.component.ZButton
import com.znaky.core.designsystem.theme.ZnakyTheme
import com.znaky.core.designsystem.theme.ZnakyType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable

// «Ситуації на воді» (assets/water/situations.json, tools/content/boat_situations.py). The questions and the scenes are ours,
// every answer is proven by a clause quoted word for word.

/** A quoted clause and where it stands in the app's books. */
@Serializable
internal data class SituationRule(val mark: String, val text: String, val book: String, val section: Int, val point: String, val at: Int)

@Serializable
internal data class WaterSituation(
    val id: String,
    val title: String,
    val question: String,
    val options: List<String>,
    val right: Int,
    val why: String,
    /** What the picture shows before the answer, for TalkBack. */
    val scene: String,
    val rules: List<SituationRule>,
) {
    /** feature/car/web3d/glossary: its still picture is the moment of the question, the moving one shows the answer. */
    val picture: String get() = "st_$id"
}

@Serializable
internal data class WaterSituations(val situations: List<WaterSituation>)

internal fun parseWaterSituations(text: String): List<WaterSituation> = waterJson.decodeFromString(WaterSituations.serializer(), text).situations

private const val PREFS = "water_situations"
private const val SOLVED = "solved"

@Composable
internal fun WaterSituationsScreen(onBack: () -> Unit, onOpenPoint: (SituationRule) -> Unit) {
    val context = LocalContext.current
    val all by produceState<List<WaterSituation>?>(null) {
        value = withContext(Dispatchers.IO) { context.assets.open("water/situations.json").bufferedReader().use { parseWaterSituations(it.readText()) } }
    }
    val prefs = remember { context.getSharedPreferences(PREFS, Context.MODE_PRIVATE) }
    var solved by remember { mutableStateOf(prefs.getStringSet(SOLVED, emptySet()).orEmpty().toSet()) }
    WaterSituationsContent(all ?: return LoadingBox(), solved, onBack, onOpenPoint) {
        solved = solved + it
        prefs.edit().putStringSet(SOLVED, solved).apply()
    }
}

/** The list, and over it the situation that was opened; after the last one the list shows again. */
@Composable
internal fun WaterSituationsContent(all: List<WaterSituation>, solved: Set<String>, onBack: () -> Unit, onOpenPoint: (SituationRule) -> Unit, onSolved: (String) -> Unit) {
    var opened by rememberSaveable { mutableIntStateOf(-1) }
    if (opened < 0) {
        SituationList(all, solved, onBack) { opened = it }
    } else {
        BackHandler { opened = -1 }
        Situation(all, opened, onClose = { opened = -1 }, onOpenPoint, onSolved) { opened = if (opened == all.lastIndex) -1 else opened + 1 }
    }
}

@Composable
private fun SituationList(all: List<WaterSituation>, solved: Set<String>, onBack: () -> Unit, onOpen: (Int) -> Unit) {
    val c = ZnakyTheme.colors
    LazyColumn(
        Modifier.fillMaxSize().background(c.background).statusBarsPadding(),
        contentPadding = PaddingValues(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item(key = "back") { TopBar(onBack = onBack) }
        item(key = "title") { LargeTitle("Ситуації на воді", subtitle = "Розв’язано ${all.count { it.id in solved }} з ${all.size}. Кожну відповідь підтверджує пункт правил") }
        item(key = "start") {
            ZButton(
                if (all.any { it.id !in solved } && solved.isNotEmpty()) "Продовжити" else "Почати",
                onClick = { onOpen(all.indexOfFirst { it.id !in solved }.coerceAtLeast(0)) },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            )
        }
        itemsIndexed(all, key = { _, s -> s.id }) { i, s ->
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp).clip(RoundedCornerShape(18.dp)).background(c.surface)
                    .clickable(role = Role.Button) { onOpen(i) }.padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // The title beside it says the same: the picture is not read out.
                ScenePicture(s.picture, c.isDark, "", Modifier.width(104.dp).clearAndSetSemantics {}, corner = 12, sample = 2)
                Text("${i + 1}. ${s.title}", style = ZnakyType.bodyStrong, color = c.textPrimary, modifier = Modifier.weight(1f))
                if (s.id in solved) Icon(painterResource(DsR.drawable.ph_check_circle), contentDescription = "Розв’язано", tint = c.success, modifier = Modifier.size(22.dp))
                else Icon(painterResource(DsR.drawable.ph_caret_right), contentDescription = null, tint = c.textTertiary, modifier = Modifier.size(18.dp))
            }
        }
    }
}

/** The picture stands still until the answer is chosen, then it plays what the rules ask for. */
@Composable
private fun Situation(all: List<WaterSituation>, index: Int, onClose: () -> Unit, onOpenPoint: (SituationRule) -> Unit, onSolved: (String) -> Unit, onNext: () -> Unit) {
    val c = ZnakyTheme.colors
    val s = all[index]
    var picked by rememberSaveable(s.id) { mutableStateOf<String?>(null) }
    Column(Modifier.fillMaxSize().background(c.background).statusBarsPadding().navigationBarsPadding()) {
        TopBar(onBack = onClose, close = true) {
            Text(s.title, style = ZnakyType.bodyStrong, color = c.textPrimary, modifier = Modifier.weight(1f).padding(start = 4.dp))
            Text("${index + 1} з ${all.size}", style = ZnakyType.footnote, color = c.textSecondary, modifier = Modifier.padding(end = 10.dp))
        }
        StepBar(all.size, index + 1, Modifier.padding(horizontal = 16.dp))
        val scroll = remember(s.id) { ScrollState(0) }
        Column(Modifier.weight(1f).verticalScroll(scroll).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            MovingPicture(s.picture, c.isDark, if (picked == null) s.scene else "${s.scene} ${s.why}", live = picked != null)
            Text(s.question, style = ZnakyType.title2, color = c.textPrimary, modifier = Modifier.padding(vertical = 4.dp).semantics { heading() })
            s.options.forEachIndexed { i, option ->
                GameOption(option, right = i == s.right, picked = picked) {
                    picked = option
                    if (i == s.right) onSolved(s.id)
                }
            }
            if (picked != null) {
                Text(s.why, style = ZnakyType.callout, color = c.textPrimary, modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp))
                s.rules.forEach { r ->
                    Column(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(c.primaryTint).padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(r.mark, style = ZnakyType.footnote, color = c.onPrimaryTint)
                        Text(r.text, style = ZnakyType.callout, color = c.textPrimary)
                    }
                }
                ZButton("Відкрити пункт", onClick = { onOpenPoint(s.rules.first()) }, kind = ButtonKind.Tinted, modifier = Modifier.fillMaxWidth())
            }
        }
        ZButton(
            if (index == all.lastIndex) "До списку" else "Далі", onClick = onNext, enabled = picked != null,
            modifier = Modifier.fillMaxWidth().padding(16.dp),
        )
    }
}
