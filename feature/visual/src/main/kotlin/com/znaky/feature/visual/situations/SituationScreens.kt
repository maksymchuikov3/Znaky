package com.znaky.feature.visual.situations

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.runtime.key
import androidx.compose.ui.platform.LocalDensity
import com.znaky.core.art.Traffic3D
import com.znaky.core.designsystem.art.drawArt
import com.znaky.core.designsystem.art.rememberArtCanvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.znaky.core.art.Situations3D
import com.znaky.core.designsystem.R
import com.znaky.core.designsystem.component.AnswerOption
import com.znaky.core.designsystem.component.AnswerState
import com.znaky.core.designsystem.component.ButtonKind
import com.znaky.core.designsystem.component.LargeTitle
import com.znaky.core.designsystem.component.LinearBar
import com.znaky.core.designsystem.component.NumberBadge
import com.znaky.core.designsystem.component.TopBar
import com.znaky.core.designsystem.component.SavedToastHost
import com.znaky.core.designsystem.component.ZButton
import com.znaky.core.designsystem.component.rememberSavedToastState
import com.znaky.core.designsystem.component.ZCard
import com.znaky.core.designsystem.theme.ZnakyTheme
import com.znaky.core.designsystem.theme.ZnakyType
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val all get() = Situations3D.all

// ---------------------------------------------------------------- hub

/** The situations [set] stands for: "" all, "t:<TOPIC>" one topic, "mistakes" those answered wrong. */
internal fun situationSet(set: String, results: Map<String, Boolean>): List<Situations3D.Situation> = when {
    set.startsWith("t:") -> all.filter { it.topic.name == set.removePrefix("t:") }
    set.startsWith("wrong:") -> all.filter { it.topic.name == set.removePrefix("wrong:") && results[it.id] == false }
    set == "mistakes" -> all.filter { results[it.id] == false }
    else -> all
}.ifEmpty { all }

/** «Ситуації в 3D»: overall progress, mistakes to go over again and the topics. */
@Composable
internal fun SituationsHubScreen(
    onBack: () -> Unit,
    onOpen: (id: String, set: String) -> Unit,
    onOpenTopic: (String) -> Unit,
    viewModel: SituationsViewModel = hiltViewModel(),
) {
    val c = ZnakyTheme.colors
    val results by viewModel.results.collectAsStateWithLifecycle()
    val done = all.count { it.id in results }
    val mistakes = all.filter { results[it.id] == false }
    val next = all.firstOrNull { it.id !in results } ?: all.first()
    val topics = remember { Situations3D.topics() }
    var filter by rememberSaveable { mutableIntStateOf(0) }
    val visible = topics.filter { (_, list) ->
        when (filter) {
            1 -> list.any { it.id in results } && list.any { it.id !in results }
            2 -> list.any { results[it.id] == false }
            else -> true
        }
    }
    val resume = when (filter) {
        1 -> visible.firstOrNull()?.second?.firstOrNull { it.id !in results }
        2 -> mistakes.firstOrNull()
        else -> next
    }
    Column(Modifier.fillMaxSize().background(c.background).statusBarsPadding().navigationBarsPadding()) {
        TopBar(onBack = onBack, backLabel = "Головна") {
            Row(
                Modifier.clip(CircleShape).background(c.primaryTint)
                    .clickable(role = Role.Button) { viewModel.setTourSeen(false); onOpen(next.id, "") }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(painterResource(R.drawable.ph_speaker_high), contentDescription = null, tint = c.onPrimaryTint, modifier = Modifier.size(16.dp))
                Text("Як це працює", style = ZnakyType.footnote, color = c.onPrimaryTint)
            }
        }
        Text("Ситуації в 3D", style = ZnakyType.largeTitle, color = c.textPrimary,
            modifier = Modifier.padding(horizontal = 16.dp).semantics { heading() })
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf("Усі", "У процесі", "Помилки · ${mistakes.size}").forEachIndexed { index, label ->
                val active = filter == index
                Text(
                    label, style = ZnakyType.subhead, color = if (active) c.onPrimary else c.textPrimary,
                    modifier = Modifier.clip(CircleShape).background(if (active) c.primary else c.surfaceMuted)
                        .selectable(selected = active, role = Role.Tab, onClick = { filter = index })
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                )
            }
        }
        if (visible.isEmpty()) {
            Column(
                Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(if (filter == 2) "Немає помилок для повторення" else "Немає незавершених тем",
                    style = ZnakyType.headline, color = c.textPrimary)
                ZButton("Усі теми", onClick = { filter = 0 })
            }
        } else key(filter) {
            LazyVerticalGrid(
                columns = GridCells.Adaptive((136 * LocalDensity.current.fontScale.coerceAtLeast(1f)).dp),
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(visible, key = { it.first.name }) { (topic, list) ->
                    val wrong = list.filter { results[it.id] == false }
                    TopicPreview(topic, list.count { it.id in results }, list.size, wrong.size) {
                        if (filter == 2) onOpen(wrong.first().id, "wrong:${topic.name}") else onOpenTopic(topic.name)
                    }
                }
            }
        }
        if (resume != null) {
            val label = when {
                filter == 2 -> "Повторити помилки"
                done == 0 -> "Почати"
                done == all.size -> "Пройти ще раз"
                else -> "Продовжити"
            }
            ZButton(label, onClick = {
                val set = when (filter) {
                    1 -> "t:${resume.topic.name}"
                    2 -> "mistakes"
                    else -> ""
                }
                onOpen(resume.id, set)
            }, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp))
        }
    }
}

private val topicTints = listOf(
    Color(0xFFE1F1FF), Color(0xFFFFF1D8), Color(0xFFEDE6FF),
    Color(0xFFF0E8FF), Color(0xFFDCF5EB), Color(0xFFFFE9E1),
    Color(0xFFFFE8EF), Color(0xFFE4F3F4), Color(0xFFE3EBFF),
)

/** Stable editorial artwork for the gallery. The interactive exercise uses its own geometry. */
@DrawableRes
private fun topicCover(topic: Situations3D.Topic, dark: Boolean): Int = when (topic) {
    Situations3D.Topic.EQUAL -> if (dark) R.drawable.road_equal_night else R.drawable.road_equal
    Situations3D.Topic.PRIORITY -> if (dark) R.drawable.road_priority_night else R.drawable.road_priority
    Situations3D.Topic.MAIN_BENDS -> if (dark) R.drawable.road_main_bends_night else R.drawable.road_main_bends
    Situations3D.Topic.TRAM -> if (dark) R.drawable.road_tram_night else R.drawable.road_tram
    Situations3D.Topic.ROUNDABOUT -> if (dark) R.drawable.road_roundabout_night else R.drawable.road_roundabout
    Situations3D.Topic.LIGHTS -> if (dark) R.drawable.road_lights_night else R.drawable.road_lights
    Situations3D.Topic.OFFICER -> if (dark) R.drawable.road_officer_night else R.drawable.road_officer
    Situations3D.Topic.OVERTAKING -> if (dark) R.drawable.road_overtaking_night else R.drawable.road_overtaking
    Situations3D.Topic.MANOEUVRES -> if (dark) R.drawable.road_manoeuvres_night else R.drawable.road_manoeuvres
}

@Composable
private fun TopicPreview(topic: Situations3D.Topic, done: Int, total: Int, wrong: Int, open: () -> Unit) {
    val c = ZnakyTheme.colors
    val tint = topicTints[topic.ordinal % topicTints.size]
    val background = if (c.isDark) androidx.compose.ui.graphics.lerp(c.surface, tint, 0.055f) else androidx.compose.ui.graphics.lerp(c.surface, tint, 0.24f)
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(background)
            .clickable(role = Role.Button, onClick = open).padding(8.dp),
    ) {
        androidx.compose.foundation.Image(
            painter = painterResource(topicCover(topic, c.isDark)),
            contentDescription = null,
            contentScale = androidx.compose.ui.layout.ContentScale.Crop,
            modifier = Modifier.fillMaxWidth().aspectRatio(1.35f).clip(RoundedCornerShape(14.dp)),
        )
        Column(Modifier.padding(horizontal = 4.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(topic.title, style = ZnakyType.bodyStrong, minLines = 2, color = c.textPrimary)
            Text(if (wrong == 0) "$done із $total" else "$done із $total · Помилок: $wrong",
                style = ZnakyType.caption, color = c.textSecondary)
            LinearBar(done.toFloat() / total, Modifier.fillMaxWidth(), color = c.primary)
        }
    }
}

/** One topic: its situations with their results. */
@Composable
internal fun SituationsTopicScreen(
    topic: String,
    onBack: () -> Unit,
    onOpen: (id: String, set: String) -> Unit,
    viewModel: SituationsViewModel = hiltViewModel(),
) {
    val c = ZnakyTheme.colors
    val results by viewModel.results.collectAsStateWithLifecycle()
    val saved by viewModel.saved.collectAsStateWithLifecycle()
    val set = "t:$topic"
    val list = situationSet(set, results)
    val title = Situations3D.Topic.entries.firstOrNull { it.name == topic }?.title ?: "Ситуації в 3D"
    val done = list.count { it.id in results }
    val next = list.firstOrNull { it.id !in results } ?: list.first()
    Column(Modifier.fillMaxSize().background(c.background).statusBarsPadding().navigationBarsPadding()) {
        TopBar(onBack = onBack, backLabel = "Ситуації в 3D")
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(key = "heading") { LargeTitle(title) }
            item(key = "resume") {
                ZButton(
                    if (done == 0) "Почати" else if (done < list.size) "Продовжити" else "Пройти ще раз",
                    onClick = { onOpen(next.id, set) },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                )
            }
            items(count = list.size, key = { list[it].id }) { i ->
                val s = list[i]
                val art = rememberArtCanvas()
                val camera = remember(s.id) { Traffic3D.camera(s.stage, Traffic3D.View.CITY, s.right.play) }
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp)
                        .clip(RoundedCornerShape(18.dp)).background(c.surface)
                        .clickable(role = Role.Button) { onOpen(s.id, set) }.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Canvas(Modifier.width(80.dp).height(64.dp).clip(RoundedCornerShape(12.dp))) {
                        drawArt(art) {
                            Traffic3D.draw(this, s.stage, s.right.play, 0f, camera, c.isDark,
                                paths = false, blinkPhase = 0f, labels = false)
                        }
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text("${i + 1}. ${s.title}", style = ZnakyType.bodyStrong, color = c.textPrimary)
                        Text("п. ${s.point} ПДР" + if (s.id in saved) " · Збережено" else "",
                            style = ZnakyType.caption, color = c.textSecondary)
                    }
                    when (results[s.id]) {
                        true -> StatusDot(c.success, Icons.Rounded.Check)
                        false -> StatusDot(c.error, Icons.Rounded.Close)
                        null -> Icon(painterResource(R.drawable.ph_caret_right), null,
                            tint = c.textSecondary, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}

private fun plural(n: Int, one: String, few: String, many: String): String = when {
    n % 10 == 1 && n % 100 != 11 -> one
    n % 10 in 2..4 && n % 100 !in 12..14 -> few
    else -> many
}

@Composable
private fun StatusDot(color: Color, icon: androidx.compose.ui.graphics.vector.ImageVector) {
    Box(Modifier.size(32.dp).clip(CircleShape).background(color), contentAlignment = Alignment.Center) {
        Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
    }
}

// ---------------------------------------------------------------- question and breakdown


/** One situation: the scene, the question and, after the answer, the animated breakdown with voice. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class, androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
internal fun SituationScreen(
    startId: String,
    set: String,
    onBack: () -> Unit,
    onOpenRule: (section: Int, point: String) -> Unit,
    viewModel: SituationsViewModel = hiltViewModel(),
) {
    val c = ZnakyTheme.colors
    val results by viewModel.results.collectAsStateWithLifecycle()
    val saved by viewModel.saved.collectAsStateWithLifecycle()
    val sound by viewModel.sound.collectAsStateWithLifecycle()
    // The set is fixed when the screen opens, so answering a mistake right doesn't reshuffle it.
    val ids = rememberSaveable(set) { ArrayList(situationSet(set, results).map { it.id }) }
    val items = remember(ids) { ids.mapNotNull { Situations3D.byId(it) }.ifEmpty { all } }
    var index by rememberSaveable { mutableIntStateOf(items.indexOfFirst { it.id == startId }.coerceAtLeast(0)) }
    val s = items[index.coerceIn(0, items.size - 1)]
    var selected by rememberSaveable(index) { mutableStateOf<Int?>(null) }
    var view by rememberSaveable(index) { mutableIntStateOf(0) }
    /** 1 = «Правильний проїзд», 0 = «Приклад ДТП». */
    var tab by rememberSaveable(index) { mutableIntStateOf(1) }
    val speed = 1f
    val answered = selected != null
    val version = if (tab == 1) s.right else s.crash
    val duration = version.play.duration
    val time = remember(index, tab) { mutableFloatStateOf(0f) }
    var playing by remember(index, tab) { mutableStateOf(false) }
    var cue by remember(index, tab) { mutableIntStateOf(0) }
    var menu by remember { mutableStateOf(false) }
    val toast = rememberSavedToastState()
    val narrator = rememberNarrator()
    val scope = rememberCoroutineScope()
    val scroll = rememberScrollState()

    val soundOn by rememberUpdatedState(sound)

    // Voiced tour on the first visit (or when asked for again from the hub).
    var tourStep by rememberSaveable { mutableIntStateOf(if (viewModel.tourPending) 0 else -1) }
    val tour = remember { tourSteps(all.size) }
    val targets = remember { mutableStateMapOf<TourTarget, Rect>() }
    val answersInView = remember { BringIntoViewRequester() }
    fun endTour() { view = 0; narrator.stop(); tourStep = -1; viewModel.setTourSeen() }
    LaunchedEffect(tourStep) {
        when (tour.getOrNull(tourStep)?.target) {
            TourTarget.ANSWERS -> answersInView.bringIntoView()
            TourTarget.SCENE, TourTarget.SOUND -> scroll.animateScrollTo(0)
            TourTarget.VIEWS -> {
                scroll.animateScrollTo(0)
                // Fly the camera over the three views while the step is read.
                try { for (v in listOf(1, 2, 0)) { delay(1700); view = v } } finally { view = 0 }
            }
            null -> Unit
        }
    }

    fun syncCue() { cue = version.cues.indexOfFirst { it.t > time.floatValue + 0.01f }.let { if (it < 0) version.cues.size else it } }

    LaunchedEffect(index, tab, playing, speed) {
        if (!playing) return@LaunchedEffect
        if (time.floatValue >= duration) { time.floatValue = 0f; cue = 0 }
        var last = withFrameNanos { it }
        while (playing) {
            val now = withFrameNanos { it }
            val t = (time.floatValue + (now - last) / 1_000_000_000f * speed).coerceAtMost(duration)
            last = now
            time.floatValue = t
            while (cue < version.cues.size && version.cues[cue].t <= t) {
                if (soundOn) narrator.say(version.cues[cue].text, speed, flush = cue == 0)
                cue++
            }
            if (t >= duration) playing = false
        }
    }
    // Leaving the situation stops the voice.
    LaunchedEffect(index) { narrator.stop() }

    val isSaved = s.id in saved
    val sceneKey = remember(s.id) { SceneKey.of(s) }
    var expanded by rememberSaveable(index) { mutableStateOf(false) }
    androidx.activity.compose.BackHandler(enabled = expanded) { expanded = false }
    var keySheet by rememberSaveable(index) { mutableStateOf(false) }

    Box(Modifier.fillMaxSize().background(c.background)) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            if (expanded) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Ситуація ${index + 1} з ${items.size}", style = ZnakyType.footnote, color = c.textPrimary,
                        modifier = Modifier.clip(CircleShape).background(c.surface)
                            .clickable(role = Role.Button) { menu = true }.padding(horizontal = 14.dp, vertical = 8.dp))
                }
            } else {
                // Header: back, title with the situation number (opens the list), save.
                Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    RoundButton(R.drawable.ph_caret_left, "Назад", c.surface, c.textPrimary, onClick = onBack)
                    Column(
                        Modifier
                            .weight(1f)
                            .padding(horizontal = 8.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(role = Role.Button) { menu = true }
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                            .semantics { contentDescription = "Ситуація ${index + 1} з ${items.size}. Вибрати іншу" },
                    ) {
                        Text(
                            if (answered) "Розбір" else "Ситуація",
                            style = ZnakyType.title2, color = c.textPrimary, maxLines = 1,
                            modifier = Modifier.semantics { heading() },
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("${index + 1} з ${items.size}", style = ZnakyType.footnote, color = c.textSecondary)
                            Icon(painterResource(R.drawable.ph_list), contentDescription = null, tint = c.link, modifier = Modifier.padding(start = 5.dp).size(18.dp))
                        }
                    }
                    RoundButton(
                        if (sound) R.drawable.ph_speaker_high else R.drawable.ph_speaker_slash,
                        if (sound) "Вимкнути голос" else "Увімкнути голос",
                        c.primaryTint, c.link,
                        Modifier.tourTarget(TourTarget.SOUND, targets),
                    ) {
                        viewModel.setSound(!sound)
                        if (sound) narrator.stop()
                    }
                    Spacer(Modifier.width(8.dp))
                    RoundButton(
                        R.drawable.ph_bookmark_simple, if (isSaved) "Прибрати зі збереженого" else "Зберегти",
                        if (isSaved) c.accentTint else c.surface, c.accent, filled = isSaved,
                    ) {
                        viewModel.setSaved(s.id, !isSaved)
                        toast.show(!isSaved)
                    }
                }
    
            }
            // Keep the same scene and player mounted while the available height changes.
            SituationScene(
                situation = s,
                version = version,
                time = time,
                view = view,
                showPaths = answered,
                progress = if (answered && duration > 0f) { { (time.floatValue / duration).coerceIn(0f, 1f) } } else null,
                // Smaller on short phones so the breakdown text keeps room.
                height = minOf(236.dp, androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp.dp * 0.32f),
                pins = true,
                modifier = (if (expanded) Modifier.weight(1f).fillMaxWidth() else Modifier.padding(start = 16.dp, end = 16.dp, top = 10.dp))
                    .tourTarget(TourTarget.SCENE, targets),
            )
            // On narrow phones the view switch moves to its own line instead of being cut off.
            FlowRow(
                Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (answered) {
                    MiniPlayer(
                        playing = playing,
                        time = time.floatValue,
                        duration = duration,
                        onToggle = { if (playing) { playing = false; narrator.stop() } else { syncCue(); playing = true } },
                        onReplay = { narrator.stop(); time.floatValue = 0f; cue = 0; playing = true },
                    )
                }
                ViewSwitch(view, Modifier.align(Alignment.CenterVertically).tourTarget(TourTarget.VIEWS, targets)) { view = it }
                if (!expanded) {
                    RoundButton(R.drawable.ph_arrows_out_simple, "На весь екран", c.primaryTint, c.link) { expanded = true }
                } else {
                    androidx.compose.foundation.Canvas(Modifier.size(48.dp).clip(CircleShape).background(c.surface)
                        .clickable(role = Role.Button) { expanded = false }.semantics { contentDescription = "Згорнути" }) {
                        val w = size.width
                        val ink = c.textPrimary
                        for (i in listOf(-1f, 1f)) for (j in listOf(-1f, 1f)) {
                            val corner = androidx.compose.ui.geometry.Offset(w * (0.5f + i * 0.08f), w * (0.5f + j * 0.08f))
                            drawLine(ink, corner, corner.copy(x = corner.x + i * w * 0.16f), 2.dp.toPx())
                            drawLine(ink, corner, corner.copy(y = corner.y + j * w * 0.16f), 2.dp.toPx())
                        }
                    }
                }
            }
            if (answered) {
                Row(Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    VersionChip("Правильний проїзд", tab == 1) { if (tab != 1) { narrator.stop(); tab = 1; playing = true } }
                    VersionChip("Приклад ДТП", tab == 0) { if (tab != 0) { narrator.stop(); tab = 0; playing = true } }
                }
                if (sound && !narrator.available) {
                    Text(
                        "Український голос недоступний на цьому телефоні",
                        style = ZnakyType.caption.copy(fontWeight = FontWeight.Normal), color = c.textTertiary,
                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 6.dp),
                    )
                }
            }

            if (expanded) {
                Spacer(Modifier.height(8.dp))
            } else Column(
                Modifier.weight(1f).verticalScroll(scroll).padding(horizontal = 16.dp).padding(top = 12.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (!answered) {
                    Column(
                        Modifier.tourTarget(TourTarget.ANSWERS, targets).bringIntoViewRequester(answersInView),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                    Text(s.question, style = ZnakyType.title2, color = c.textPrimary)
                    Answers(s, selected = null) { i ->
                        selected = i
                        viewModel.record(s.id, i == s.correct)
                        // The breakdown starts right away with the right way through.
                        tab = 1
                        time.floatValue = 0f
                        cue = 0
                        playing = true
                        scope.launch { scroll.scrollTo(0) }
                    }
                    }
                    SceneLegend(s)
                    sceneKey?.let {
                        Text("Як читати схему?", style = ZnakyType.bodyStrong, color = c.link,
                            modifier = Modifier.fillMaxWidth().clickable(role = Role.Button) { keySheet = true }.padding(vertical = 12.dp))
                    }
                } else {
                    Verdict(s, selected!!)
                    WhyCard(s.explanation)
                    RuleCard(s.point, s.explanation + " " + s.answers[s.correct], onOpen = { narrator.stop(); onOpenRule(s.section, s.point) })
                    var open by rememberSaveable(index) { mutableStateOf(false) }
                    ZCard(Modifier.fillMaxWidth()) {
                        Row(
                            Modifier.fillMaxWidth().heightIn(min = 32.dp).clickable(role = Role.Button) { open = !open },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Питання і всі відповіді", style = ZnakyType.bodyStrong, color = c.textPrimary, modifier = Modifier.weight(1f))
                            Icon(
                                painterResource(R.drawable.ph_caret_down), contentDescription = if (open) "Згорнути" else "Розгорнути", tint = c.textSecondary,
                                modifier = Modifier.size(18.dp).graphicsLayer { rotationZ = if (open) 180f else 0f },
                            )
                        }
                        if (open) {
                            SceneLegend(s)
                            Text(s.question, style = ZnakyType.headline, color = c.textPrimary, modifier = Modifier.padding(top = 10.dp, bottom = 10.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { Answers(s, selected) {} }
                        }
                    }
                }
            }
            if (answered) {
                val last = index == items.size - 1
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    RoundButton(R.drawable.ph_list, "До списку", c.primaryTint, c.link) { menu = true }
                    ZButton(
                        if (last) "Готово" else "Наступна ситуація",
                        onClick = {
                            narrator.stop()
                            if (last) onBack() else { index++; scope.launch { scroll.scrollTo(0) } }
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
        if (menu) {
            com.znaky.core.designsystem.component.ZSheet(onDismiss = { menu = false }) {
                Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Ситуації", style = ZnakyType.title2, color = c.textPrimary)
                    Text(
                        "Зелені відповіді правильні, червоні — помилкові. Дотик до номера відкриває питання.",
                        style = ZnakyType.subhead, color = c.textSecondary,
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items.forEachIndexed { i, item ->
                            val ok = results[item.id]
                            val bg = when (ok) { true -> c.successTint; false -> c.errorTint; null -> c.surfaceMuted }
                            val fg = when (ok) { true -> c.success; false -> c.error; null -> c.textSecondary }
                            Box(
                                Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(bg)
                                    .then(if (i == index) Modifier.border(2.dp, c.primary, RoundedCornerShape(14.dp)) else Modifier)
                                    .clickable(role = Role.Button) {
                                        menu = false; narrator.stop(); index = i
                                        scope.launch { scroll.scrollTo(0) }
                                    }
                                    .semantics { contentDescription = "Ситуація ${i + 1}: ${item.title}, " + when (ok) { true -> "правильно"; false -> "помилка"; null -> "без відповіді" } },
                                contentAlignment = Alignment.Center,
                            ) { Text("${i + 1}", style = ZnakyType.bodyStrong, color = fg) }
                        }
                    }
                }
            }
        }
        if (keySheet) sceneKey?.let { SceneKeySheet(it, onDismiss = { keySheet = false }) }
        SavedToastHost(toast, Modifier.align(Alignment.BottomCenter))
        if (tourStep in tour.indices) {
            SituationsTour(
                step = tourStep,
                steps = tour,
                targets = targets,
                narrator = narrator,
                soundOn = sound,
                onNext = { if (tourStep < tour.lastIndex) tourStep++ else endTour() },
                onSkip = ::endTour,
            )
        }
    }
}

@Composable
private fun RoundButton(@DrawableRes icon: Int, label: String, background: Color, tint: Color, modifier: Modifier = Modifier, filled: Boolean = false, onClick: () -> Unit) {
    Box(
        modifier
            .size(48.dp)
            .shadow(1.dp, RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .background(background)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        if (filled) Icon(Icons.Rounded.Bookmark, contentDescription = null, tint = tint, modifier = Modifier.size(24.dp))
        else Icon(painterResource(icon), contentDescription = null, tint = tint, modifier = Modifier.size(24.dp))
    }
}

/** The answer options; [selected] null means not answered yet. */
@Composable
private fun Answers(s: Situations3D.Situation, selected: Int?, onPick: (Int) -> Unit) {
    s.answers.forEachIndexed { i, a ->
        val state = when {
            selected == null -> AnswerState.NEUTRAL
            i == s.correct -> AnswerState.CORRECT
            i == selected -> AnswerState.WRONG
            else -> AnswerState.NEUTRAL
        }
        AnswerOption(i, a, state, enabled = selected == null, onClick = { onPick(i) })
    }
}

/** The right answer first; a wrong pick is named under it. */
@Composable
internal fun Verdict(s: Situations3D.Situation, selected: Int) {
    val c = ZnakyTheme.colors
    val right = selected == s.correct
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(c.successTint).padding(horizontal = 16.dp, vertical = 14.dp)
            .semantics(mergeDescendants = true) {},
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(Icons.Rounded.Check, contentDescription = null, tint = c.success, modifier = Modifier.size(16.dp))
            Text(if (right) "Правильно!" else "Правильна відповідь", style = ZnakyType.caption, color = c.success)
        }
        Text(s.answers[s.correct], style = ZnakyType.headline, color = c.textPrimary, modifier = Modifier.padding(top = 4.dp))
        if (!right) {
            Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.Close, contentDescription = null, tint = c.error, modifier = Modifier.size(16.dp).padding(top = 2.dp))
                Text(
                    buildAnnotatedString {
                        append("Обрано: ")
                        withStyle(SpanStyle(color = c.error, fontWeight = FontWeight.SemiBold)) { append(s.answers[selected]) }
                    },
                    style = ZnakyType.subhead, color = c.textSecondary,
                )
            }
        }
    }
}

/** The explanation from the data, unchanged, one sentence per numbered step. */
@Composable
private fun WhyCard(explanation: String) {
    val c = ZnakyTheme.colors
    val steps = remember(explanation) { explanationSteps(explanation) }
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(c.primaryTint).padding(16.dp)) {
        Text("Чому так?", style = ZnakyType.headline, color = c.textPrimary, modifier = Modifier.padding(bottom = 10.dp).semantics { heading() })
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            steps.forEachIndexed { i, step ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (steps.size > 1) {
                        Box(Modifier.padding(top = 1.dp).size(24.dp).clip(CircleShape).background(c.primaryTint), contentAlignment = Alignment.Center) {
                            Text("${i + 1}", style = ZnakyType.caption, color = c.link)
                        }
                    }
                    Text(bold(step), style = ZnakyType.callout, color = c.textPrimary, modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

/** Splits at sentence ends («. », «! », «? ») before a capital letter or a quote; «п. 16.12» stays whole. */
internal fun explanationSteps(text: String): List<String> =
    text.split(Regex("""(?<=[.!?])\s+(?=(\*\*)?[А-ЯІЇЄҐA-Z«])""")).map { it.trim() }.filter { it.isNotEmpty() }

/** The point of the Rules, quoted word for word, and the way into the reader. */
@Composable
private fun RuleCard(point: String, context: String, onOpen: () -> Unit) {
    val c = ZnakyTheme.colors
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val paragraphs by androidx.compose.runtime.produceState<List<String>?>(null, point) { value = PdrQuote.point(ctx, point) }
    var full by rememberSaveable(point) { mutableStateOf(false) }
    ZCard(Modifier.fillMaxWidth()) {
        Text("Пункт $point ПДР", style = ZnakyType.bodyStrong, color = c.link, modifier = Modifier.padding(bottom = 10.dp).semantics { heading() })
        val list = paragraphs
        if (!list.isNullOrEmpty()) {
            val shown = if (full) list else listOf(list[bestParagraph(list, context)])
            Column(
                Modifier.drawBehind {
                    drawRect(c.link, size = androidx.compose.ui.geometry.Size(3.dp.toPx(), size.height))
                }.padding(start = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                shown.forEach { Text("«$it»", style = ZnakyType.callout, color = c.textPrimary) }
            }
            if (list.size > 1) {
                Text(
                    if (full) "Згорнути" else "Увесь пункт · ще ${list.size - 1} ${plural(list.size - 1, "абзац", "абзаци", "абзаців")}",
                    style = ZnakyType.footnote, color = c.link,
                    modifier = Modifier.padding(top = 6.dp).clip(RoundedCornerShape(8.dp)).clickable(role = Role.Button) { full = !full }.padding(vertical = 6.dp),
                )
            }
        }
        Row(
            Modifier
                .padding(top = 8.dp)
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(c.primaryTint)
                .clickable(role = Role.Button, onClick = onOpen)
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Відкрити п. $point у ПДР", style = ZnakyType.bodyStrong, color = c.link, modifier = Modifier.weight(1f))
            Icon(painterResource(R.drawable.ph_caret_right), contentDescription = null, tint = c.link, modifier = Modifier.size(18.dp))
        }
    }
}

/** The paragraph of a point that shares most words with the explanation: the one this situation is about. */
internal fun bestParagraph(paragraphs: List<String>, context: String): Int {
    fun stems(t: String) = Regex("[а-яіїєґ']{5,}").findAll(t.lowercase().replace('’', '\'')).map { it.value.take(5) }.toSet()
    val ctx = stems(context)
    return paragraphs.indices.maxByOrNull { i -> stems(paragraphs[i]).count { it in ctx } * 100 - i } ?: 0
}

/** Play/pause and start again, in one small row. The voiced text is not shown. */
@Composable
private fun MiniPlayer(
    playing: Boolean,
    time: Float,
    duration: Float,
    onToggle: () -> Unit,
    onReplay: () -> Unit,
) {
    val c = ZnakyTheme.colors
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(48.dp)
                .clickable(role = Role.Button, onClick = onToggle)
                .semantics { contentDescription = if (playing) "Пауза" else "Відтворити" },
            contentAlignment = Alignment.Center,
        ) {
            Box(Modifier.size(36.dp).clip(CircleShape).background(c.primary), contentAlignment = Alignment.Center) {
                Icon(painterResource(if (playing) R.drawable.ph_pause else R.drawable.ph_play), contentDescription = null, tint = c.onPrimary, modifier = Modifier.size(18.dp))
            }
        }
        Text("${clock(time)} / ${clock(duration)}", style = ZnakyType.footnote, color = c.textSecondary, maxLines = 1)
        SmallIcon(R.drawable.ph_arrow_counter_clockwise, "Спочатку", c.textSecondary, onReplay)
    }
}

@Composable
private fun SmallIcon(@DrawableRes icon: Int, label: String, tint: Color, onClick: () -> Unit) {
    Box(
        Modifier.size(40.dp).clip(CircleShape).clickable(role = Role.Button, onClick = onClick).semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) { Icon(painterResource(icon), contentDescription = null, tint = tint, modifier = Modifier.size(20.dp)) }
}

@Composable
private fun VersionChip(label: String, on: Boolean, onClick: () -> Unit) {
    val c = ZnakyTheme.colors
    Box(
        Modifier
            .heightIn(min = 36.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (on) c.primaryTint else c.surfaceMuted)
            .selectable(selected = on, role = Role.Tab, onClick = onClick)
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center,
    ) { Text(label, style = ZnakyType.footnote.copy(fontWeight = FontWeight.SemiBold), color = if (on) c.link else c.textSecondary, maxLines = 1) }
}

/** «Білет | Місто | Схема», under the scene so it never covers the picture. */
@Composable
internal fun ViewSwitch(selected: Int, modifier: Modifier = Modifier, onSelect: (Int) -> Unit) {
    val c = ZnakyTheme.colors
    Row(
        modifier.clip(RoundedCornerShape(14.dp)).background(c.surfaceMuted).padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Views.forEachIndexed { i, (_, label) ->
            val on = i == selected
            Box(
                Modifier
                    .heightIn(min = 36.dp)
                    .then(if (on) Modifier.shadow(1.dp, RoundedCornerShape(11.dp)) else Modifier)
                    .clip(RoundedCornerShape(11.dp))
                    .background(if (on) c.primary else Color.Transparent)
                    .selectable(selected = on, role = Role.Tab, onClick = { onSelect(i) })
                    .padding(horizontal = 9.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(label, style = ZnakyType.footnote.copy(fontWeight = FontWeight.SemiBold), color = if (on) c.onPrimary else c.textSecondary, maxLines = 1)
            }
        }
    }
}

private fun clock(t: Float): String {
    val s = t.toInt().coerceAtLeast(0)
    return "${s / 60}:${(s % 60).toString().padStart(2, '0')}"
}

/** Text with **bold** parts. */
internal fun bold(text: String): AnnotatedString = buildAnnotatedString {
    text.split("**").forEachIndexed { i, part ->
        if (i % 2 == 1) withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(part) } else append(part)
    }
}
