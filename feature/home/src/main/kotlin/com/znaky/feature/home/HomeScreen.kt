package com.znaky.feature.home

import com.znaky.core.designsystem.hero.HeroScene
import com.znaky.core.designsystem.component.HomeBackdrop
import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector2D
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.round
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.toOffset
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.zIndex
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.znaky.core.designsystem.R
import com.znaky.core.designsystem.component.CloseButton
import com.znaky.core.designsystem.component.LoadingBox
import com.znaky.core.designsystem.theme.ZnakyTheme
import com.znaky.core.designsystem.theme.ZnakyType
import com.znaky.core.model.ExamBlock
import com.znaky.core.model.Vehicle
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlin.math.sin

@Serializable
data object HomeRoute

/** Places the home, learn and training screens can send the user to. */
enum class HomeSection {
    RULES, SIGNS, MARKINGS, EXPLAIN, CAR, SIGN_GAME,
    /** Starts a mock exam right away. */
    EXAM,
    /** The mock exam rules screen with a start button. */
    EXAM_INTRO,
    TOPICS, PROGRESS, LEARN, TRAINING,
    /** Theme, reminders and exam category: the gear in the home header. */
    SETTINGS,
    /** «Повторення» with the spaced-repetition track. */
    REPETITION,
    /** Practice the questions whose latest answer was wrong. */
    MISTAKES,
    BOOKMARKS,
    /** 20 random questions without a timer. */
    RANDOM,
    /** «Будова авто»: 3D model with numbered parts. */
    ANATOMY,
    GLOSSARY,
    OFFICER,
    /** Theory courses outside the car programme and their 3D models. */
    MOTO_COURSE,
    BOAT_COURSE,
    ANATOMY_MOTO,
    ANATOMY_BOAT,
    /** «Ситуації в 3D»: hard topics as 3D scenes with a voiced breakdown. */
    SITUATIONS,
}

fun NavGraphBuilder.homeScreen(
    onOpenSection: (HomeSection) -> Unit,
    onOpenTopic: (String) -> Unit,
    @Suppress("UNUSED_PARAMETER") onOpenReview: () -> Unit,
) {
    composable<HomeRoute> {
        val viewModel: HomeViewModel = hiltViewModel()
        val state by viewModel.uiState.collectAsStateWithLifecycle()
        val tileOrder by viewModel.tileOrder.collectAsStateWithLifecycle()
        val tipClosed by viewModel.reorderTipClosed.collectAsStateWithLifecycle()
        HomeScreen(
            state, tileOrder, onOpenSection, onOpenTopic, viewModel::openCourse, viewModel::closeBanner,
            viewModel::setTileOrder, viewModel::resetTileOrder, tipClosed, viewModel::closeReorderTip,
        )
    }
}

internal fun questionsWord(n: Int): String = plural(n, "питання", "питання", "питань")

internal fun mistakesWord(n: Int): String = plural(n, "помилка", "помилки", "помилок")

internal fun daysWord(n: Int): String = plural(n, "день", "дні", "днів")

/** Ukrainian plural: [one] for 1, 21…; [few] for 2–4, 22…; [many] otherwise. */
internal fun plural(n: Int, one: String, few: String, many: String): String {
    val mod100 = n % 100
    val mod10 = n % 10
    return when {
        mod100 in 11..14 -> many
        mod10 == 1 -> one
        mod10 in 2..4 -> few
        else -> many
    }
}


/** Under the vehicle's name: what the course prepares for and what it is made of. */
private val Vehicle.meta: String get() = "$categories · " + if (roadRules) "34 розділи ПДР" else "Правила плавання"

/** Soft green of «Почати вчитись»: the colour of a start. */
private val StartGreen = Color(0xFF4DB384)

/** «Почати вчитись» in the dark theme: the same green, softer at night. */
private val StartGreenDark = Color(0xFF3F8F6B)

/** Text on the pastel tiles and chips: they stay light in the dark theme, so the text stays dark. */
private val TileInk = Color(0xFF2B2622)


/**
 * Home: the vehicle chosen in the settings with «Почати вчитись», a small exam-plan banner
 * that can be closed (not for the boat, which has no exam), and every section as a pastel tile. A long press on a tile starts
 * rearranging: tiles jiggle and can be dragged to a new place; the order is kept.
 */
@Composable
internal fun HomeScreen(
    state: HomeUiState,
    tileOrder: List<String>,
    onOpenSection: (HomeSection) -> Unit,
    onOpenTopic: (String) -> Unit,
    /** Marks the course as started and gives the section to continue with, or null for the contents. */
    onStart: ((Int?) -> Unit) -> Unit,
    onCloseBanner: () -> Unit,
    onTileOrder: (List<String>) -> Unit,
    onResetTileOrder: () -> Unit,
    reorderTipClosed: Boolean = true,
    onCloseReorderTip: () -> Unit = {},
) {
    val c = ZnakyTheme.colors
    when (state) {
        HomeUiState.Loading -> LoadingBox()
        HomeUiState.ContentError -> Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            Text("Не вдалося завантажити питання. Потрібно перезапустити застосунок", style = ZnakyType.body, color = c.textSecondary, textAlign = TextAlign.Center)
        }
        is HomeUiState.Ready -> {
            val vehicle = state.category.vehicle
            val surface = HomeBackdrop.surface(c.isDark)
            val defaults = homeTiles(state)
            val byId = defaults.associateBy { it.id }
            val ids = defaults.map { it.id }
            var order by remember(tileOrder, ids) { mutableStateOf(arrange(tileOrder, ids)) }
            var editing by rememberSaveable { mutableStateOf(false) }
            BackHandler(enabled = editing) { editing = false }
            Box(Modifier.fillMaxSize()) {
                HomeBackdrop.Draw(Modifier.matchParentSize())
                LazyColumn(
                    Modifier.fillMaxSize().statusBarsPadding(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 112.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item(key = "header") { Header(surface, onSettings = { onOpenSection(HomeSection.SETTINGS) }) }
                    item(key = "hero") {
                        Hero(vehicle, courseProgress(state), state.started, surface) {
                            onStart { section ->
                                // The contents stay under the section: «Назад» leads there, with signs, markings and the rest.
                                onOpenSection(if (vehicle.roadRules) HomeSection.RULES else HomeSection.LEARN)
                                if (section != null) onOpenTopic("pdr:$section")
                            }
                        }
                    }
                    if (vehicle.roadRules && !state.bannerClosed) item(key = "plan") {
                        PlanBanner(state.plan, onOpen = { onOpenSection(HomeSection.PROGRESS) }, onClose = onCloseBanner)
                    }
                    if (!reorderTipClosed) item(key = "reorderTip") {
                        // Tapping the tip itself starts the tile jiggle and hides the tip for good.
                        ReorderTip(onTap = { editing = true; onCloseReorderTip() }, onClose = onCloseReorderTip)
                    }
                    item(key = "sectionsTitle") {
                        Text(
                            "РОЗДІЛИ",
                            style = ZnakyType.caption,
                            color = c.textTertiary,
                            modifier = Modifier.padding(start = 6.dp, top = 4.dp).semantics { heading() },
                        )
                    }
                    item(key = "tiles") {
                        TileGrid(
                            tiles = order.mapNotNull { byId[it] },
                            editing = editing,
                            onStartEditing = { editing = true },
                            onSwap = { a, b ->
                                val i = order.indexOf(a)
                                val j = order.indexOf(b)
                                if (i >= 0 && j >= 0) order = order.toMutableList().apply { this[i] = b; this[j] = a }
                            },
                            onDrop = { onTileOrder(order) },
                            onOpen = { t ->
                                when {
                                    t.topic != null -> onOpenTopic(t.topic)
                                    t.section != null -> onOpenSection(t.section)
                                }
                            },
                        )
                    }
                }
                AnimatedVisibility(editing, enter = fadeIn(), exit = fadeOut(), modifier = Modifier.align(Alignment.TopCenter)) {
                    EditBar(
                        canReset = order != ids,
                        onReset = {
                            order = ids
                            onResetTileOrder()
                        },
                        onDone = { editing = false },
                    )
                }
            }
        }
    }
}

/** The saved order with unknown ids dropped and new tiles added at the end. */
private fun arrange(saved: List<String>, ids: List<String>): List<String> {
    val kept = saved.filter { it in ids }.distinct()
    return kept + ids.filter { it !in kept }
}

/** «Скинути» and «Готово» over the top while rearranging; «Скинути» is opaque, so it reads in both themes. */
@Composable
private fun EditBar(canReset: Boolean, onReset: () -> Unit, onDone: () -> Unit) {
    val dark = ZnakyTheme.colors.isDark
    Row(
        Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(Modifier.weight(1f))
        if (canReset) {
            Text(
                "Скинути",
                style = ZnakyType.footnote,
                color = if (dark) Color.White else TileInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .then(if (dark) Modifier else Modifier.shadow(2.dp, CircleShape))
                    .clip(CircleShape)
                    .background(if (dark) Color(0xFF3B3F47) else Color.White)
                    .border(1.dp, if (dark) Color.White.copy(alpha = 0.35f) else TileInk.copy(alpha = 0.18f), CircleShape)
                    .clickable(role = Role.Button, onClick = onReset)
                    .padding(horizontal = 14.dp, vertical = 8.dp),
            )
        }
        Text(
            "Готово",
            style = ZnakyType.footnote,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .clip(CircleShape)
                .background(TileInk)
                .clickable(role = Role.Button, onClick = onDone)
                .padding(horizontal = 16.dp, vertical = 8.dp),
        )
    }
}

private class HomeTile(
    val id: String,
    val title: String,
    val subtitle: String,
    @DrawableRes val icon: Int,
    /** Tonal fill and the text/icon colour of the light theme; the dark theme dims both (see [tileColors]). */
    val bg: Color,
    val ink: Color,
    val section: HomeSection? = null,
    val topic: String? = null,
) {
    /** Own soft-3D illustration in place of the icon circle («D», Maks 2026-12-05); light and dark renders. */
    val art: Pair<Int, Int>? get() = TileArt[id]
}

private val TileArt = mapOf(
    "exam" to (R.drawable.tile_ill_exam to R.drawable.tile_ill_exam_dark),
    "all" to (R.drawable.tile_ill_list to R.drawable.tile_ill_list_dark),
    "random" to (R.drawable.tile_ill_dice to R.drawable.tile_ill_dice_dark),
    "glossary" to (R.drawable.tile_ill_dict to R.drawable.tile_ill_dict_dark),
    "saved" to (R.drawable.tile_ill_saved to R.drawable.tile_ill_saved_dark),
    "repeat" to (R.drawable.tile_ill_rep to R.drawable.tile_ill_rep_dark),
    "situations" to (R.drawable.tile_ill_sit to R.drawable.tile_ill_sit_dark),
    "overview" to (R.drawable.tile_ill_car to R.drawable.tile_ill_car_dark),
)

/**
 * Every home tile in the default order (Maks, 2026-12-04): all of one size, two to a row. The theory has no tile here:
 * «Почати вчитись» on the card above opens it.
 */
private fun homeTiles(state: HomeUiState.Ready): List<HomeTile> {
    val n = state.counts
    val kind = state.category.vehicle
    val water = !kind.roadRules
    val all = HomeTile(
        "all", "Усі питання", if (n.questions > 0) "${n.questions} ${questionsWord(n.questions)}" else "За темами",
        R.drawable.ph_list_checks, Color(0xFFC9D5F2), Color(0xFF1E2B4A), HomeSection.TOPICS,
    )
    val overview = HomeTile(
        "overview",
        "Огляд ТЗ",
        when (kind) {
            Vehicle.BOAT -> "Будова судна"
            Vehicle.MOTO -> "Будова мотоцикла"
            Vehicle.CAR -> "Будова авто й електромобіля"
        },
        R.drawable.ph_engine,
        Color(0xFFBFE3E6),
        Color(0xFF0F393D),
        when (kind) {
            Vehicle.BOAT -> HomeSection.ANATOMY_BOAT
            Vehicle.MOTO -> HomeSection.ANATOMY_MOTO
            Vehicle.CAR -> HomeSection.CAR
        },
    )
    val situations = HomeTile(
        "situations", "Ситуації в 3D", "Перехрестя, кільце, обгін",
        R.drawable.ph_path, Color(0xFFDCCFF5), Color(0xFF2E1F52), HomeSection.SITUATIONS,
    )
    val exam = HomeTile(
        "exam", "Пробний іспит", "20 питань, 20 хвилин", R.drawable.ph_timer, Color(0xFFF2DDB0), Color(0xFF45310A), HomeSection.EXAM_INTRO,
    )
    val repeat = HomeTile(
        "repeat", "Повторення", if (n.due > 0) "${n.due} на повтор" else "Усе повторено",
        R.drawable.ph_arrows_clockwise, Color(0xFFF4CFD9), Color(0xFF4A1C2A), HomeSection.REPETITION,
    )
    val saved = HomeTile(
        "saved", "Збережене", if (n.saved > 0) "${n.saved} ${savedWord(n.saved)}" else "Поки порожньо",
        R.drawable.ph_bookmark_simple, Color(0xFFECCDE9), Color(0xFF42193F), HomeSection.BOOKMARKS,
    )
    val random = HomeTile("random", "20 випадкових", "Швидка розминка", R.drawable.ph_dice_five, Color(0xFFD8E8BC), Color(0xFF29390F), HomeSection.RANDOM)
    val glossary = HomeTile(
        "glossary", if (water) "Словник" else "Словник водія", "Терміни простими словами",
        R.drawable.ph_books, Color(0xFFE9D9C8), Color(0xFF3D2B19), HomeSection.GLOSSARY,
    )
    // The boat course has no official questions: its tests, repetition and bookmarks do not show.
    val tests = !water || n.questions > 0
    return listOfNotNull(
        exam.takeIf { tests }, all.takeIf { tests }, random.takeIf { tests }, glossary,
        saved.takeIf { tests }, repeat.takeIf { tests }, situations.takeIf { kind.situations3D }, overview,
    )
}

/** Where a tile sits and the animation that glides it there after the order changes. */
private class TileMotion {
    var slot by mutableStateOf(IntOffset.Zero)
    var size = IntSize.Zero
    var glide: Animatable<IntOffset, AnimationVector2D>? = null
}

/**
 * All tiles in one layout, so a tile keeps its gesture while it moves between rows.
 * Long press lifts a tile; dragging it over another one swaps the two.
 */
@Composable
private fun TileGrid(
    tiles: List<HomeTile>,
    editing: Boolean,
    onStartEditing: () -> Unit,
    onSwap: (String, String) -> Unit,
    onDrop: () -> Unit,
    onOpen: (HomeTile) -> Unit,
) {
    // Two tiles to a row, all of one size; an odd last tile keeps the same half width.
    // With a very large phone font every tile takes a whole row: long names do not fit half of a narrow screen.
    val perRow = if (LocalDensity.current.fontScale >= 1.5f) 1 else 2
    val rows = tiles.indices.chunked(perRow)
    val motions = remember { mutableMapOf<String, TileMotion>() }
    val scope = rememberCoroutineScope()
    var dragId by remember { mutableStateOf<String?>(null) }
    var dragPos by remember { mutableStateOf(Offset.Zero) }
    // The tile last swapped with; it is skipped until the finger leaves it, so a swap never undoes itself.
    var lastSwap by remember { mutableStateOf<String?>(null) }
    val swap by rememberUpdatedState(onSwap)
    val drop by rememberUpdatedState(onDrop)
    val startEditing by rememberUpdatedState(onStartEditing)
    val ids by rememberUpdatedState(tiles.map { it.id })
    val jiggle = if (editing) {
        rememberInfiniteTransition(label = "jiggle").animateFloat(0f, 6.2832f, infiniteRepeatable(tween(240, easing = LinearEasing)), label = "phase")
    } else {
        null
    }
    Layout(
        content = {
            tiles.forEachIndexed { index, tile ->
                key(tile.id) {
                    val m = motions.getOrPut(tile.id) { TileMotion() }
                    val dragged = dragId == tile.id
                    val lift by animateFloatAsState(if (dragged) 1.06f else 1f, label = "lift")
                    Tile(
                        tile = tile,
                        editing = editing,
                        onClick = { if (!editing) onOpen(tile) },
                        onMove = { by ->
                            val i = ids.indexOf(tile.id)
                            ids.getOrNull(i + by)?.let { other ->
                                swap(tile.id, other)
                                drop()
                            }
                        },
                        modifier = Modifier
                            .onPlaced {
                                m.slot = it.positionInParent().round()
                                m.size = it.size
                            }
                            .offset {
                                val target = m.slot
                                if (dragId == tile.id) {
                                    dragPos.round() - target
                                } else {
                                    val g = m.glide ?: Animatable(target, IntOffset.VectorConverter).also { m.glide = it }
                                    if (g.targetValue != target) scope.launch { g.animateTo(target, spring(stiffness = Spring.StiffnessMediumLow)) }
                                    g.value - target
                                }
                            }
                            .zIndex(if (dragged) 1f else 0f)
                            .graphicsLayer {
                                scaleX = lift
                                scaleY = lift
                                rotationZ = if (dragged) 0f else jiggle?.let { sin(it.value + index * 1.7f) * 1.1f } ?: 0f
                                shadowElevation = if (dragged) 14.dp.toPx() else 0f
                                shape = RoundedCornerShape(32.dp)
                            }
                            .pointerInput(tile.id) {
                                detectDragGesturesAfterLongPress(
                                    onDragStart = {
                                        startEditing()
                                        dragId = tile.id
                                        dragPos = m.slot.toOffset()
                                        lastSwap = null
                                    },
                                    onDrag = { change, amount ->
                                        change.consume()
                                        dragPos += amount
                                        val center = dragPos + Offset(m.size.width / 2f, m.size.height / 2f)
                                        val over = ids.firstOrNull { id ->
                                            id != tile.id && motions[id]?.let { o -> Rect(o.slot.toOffset(), o.size.toSize()).contains(center) } == true
                                        }
                                        when {
                                            over == null -> lastSwap = null
                                            over != lastSwap -> {
                                                lastSwap = over
                                                swap(tile.id, over)
                                            }
                                        }
                                    },
                                    onDragEnd = {
                                        m.glide = Animatable(dragPos.round(), IntOffset.VectorConverter)
                                        dragId = null
                                        drop()
                                    },
                                    onDragCancel = {
                                        m.glide = Animatable(dragPos.round(), IntOffset.VectorConverter)
                                        dragId = null
                                        drop()
                                    },
                                )
                            },
                    )
                }
            }
        },
    ) { measurables, constraints ->
        val width = constraints.maxWidth
        val gap = 10.dp.roundToPx()
        val rowGap = 12.dp.roundToPx()
        val half = if (perRow == 1) width else (width - gap) / 2
        val placeables = arrayOfNulls<Placeable>(measurables.size)
        val positions = arrayOfNulls<IntOffset>(measurables.size)
        var y = 0
        rows.forEach { row ->
            val height = row.maxOf { measurables[it].maxIntrinsicHeight(half) }
            row.forEachIndexed { k, i ->
                placeables[i] = measurables[i].measure(Constraints.fixed(half, height))
                positions[i] = IntOffset(k * (half + gap), y)
            }
            y += height + rowGap
        }
        layout(width, (y - rowGap).coerceAtLeast(0)) {
            placeables.forEachIndexed { i, p -> p?.place(positions[i] ?: IntOffset.Zero) }
        }
    }
}

internal fun savedWord(n: Int): String = plural(n, "збережене", "збережені", "збережених")

@Composable
private fun Header(surface: Color, onSettings: () -> Unit) {
    val c = ZnakyTheme.colors
    Row(Modifier.fillMaxWidth().padding(start = 4.dp, top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("Rushai", style = ZnakyType.largeTitle, color = c.textPrimary, modifier = Modifier.weight(1f).semantics { heading() })
        Box(
            Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(surface)
                .clickable(role = Role.Button, onClick = onSettings)
                .semantics { contentDescription = "Налаштування" },
            contentAlignment = Alignment.Center,
        ) {
            Icon(painterResource(R.drawable.ph_gear_six), contentDescription = null, tint = c.textSecondary, modifier = Modifier.size(22.dp))
        }
    }
}

/** The number in the ring on the course picture and the line that says what it measures. */
internal data class CourseProgress(val percent: Int, val label: String)

/**
 * The same number as in the profile: exam readiness, or lessons for the boat. The profile has no
 * readiness before the first mock exam, so until then the ring counts the questions learned.
 */
internal fun courseProgress(state: HomeUiState.Ready): CourseProgress = when {
    !state.category.vehicle.roadRules ->
        CourseProgress((state.lessons.share * 100).toInt(), "Пройдено ${state.lessons.done} з ${state.lessons.total} уроків")
    state.plan.examsTaken > 0 -> CourseProgress(state.plan.readiness, "Готовність до іспиту")
    else -> CourseProgress(state.plan.learned, "Вивчено питань")
}

/** Ink and arc of the ring: dark on both skies, the day one and the sunset one, as there is no disc behind it. */
private val RingInk = Color(0xFF1F2430)
private val RingArc = Color(0xFF14694A)
private val RingTrack = Color(0x8CFFFFFF)

/** Progress ring drawn right on the sky, with no background of its own (Maks, 2026-12-26). */
@Composable
private fun ProgressRing(percent: Int, modifier: Modifier = Modifier) {
    val p by animateFloatAsState(percent.coerceIn(0, 100) / 100f, tween(900), label = "ring")
    // Grows with the font a little; the picture is 112 dp high, so not all the way to 200 %.
    val density = LocalDensity.current
    val grow = density.fontScale.coerceIn(1f, 1.3f)
    val text = with(density) { (15.dp * grow).toSp() }
    Box(modifier.size(54.dp * grow), contentAlignment = Alignment.Center) {
        Canvas(Modifier.matchParentSize()) {
            val w = 5.dp.toPx() * grow
            val tl = Offset(w / 2, w / 2)
            val arc = Size(size.width - w, size.height - w)
            drawArc(RingTrack, 0f, 360f, false, tl, arc, style = Stroke(w))
            if (p > 0f) drawArc(RingArc, -90f, 360f * p, false, tl, arc, style = Stroke(w, cap = StrokeCap.Round))
        }
        Text(
            "$percent%",
            style = ZnakyType.bodyStrong.copy(fontWeight = FontWeight.ExtraBold, fontSize = text, lineHeight = text),
            color = RingInk,
            maxLines = 1,
        )
    }
}

@Composable
private fun Hero(vehicle: Vehicle, progress: CourseProgress, started: Boolean, surface: Color, onStart: () -> Unit) {
    val c = ZnakyTheme.colors
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(surface).padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // The lines below name the course and its progress; the picture adds nothing for TalkBack and does not react to taps.
        Box(Modifier.fillMaxWidth().height(112.dp).clip(RoundedCornerShape(18.dp)).clearAndSetSemantics { }) {
            HeroScene(category = vehicle.category, dark = c.isDark, description = "", modifier = Modifier.matchParentSize())
            ProgressRing(progress.percent, Modifier.align(Alignment.TopStart).padding(8.dp))
        }
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 6.dp).clearAndSetSemantics {
                contentDescription = "Активний курс: ${vehicle.title}. ${vehicle.meta}. ${progress.label}, ${progress.percent}%"
            },
        ) {
            Text(vehicle.title, style = ZnakyType.headline, color = c.textPrimary)
            Text(progress.label, style = ZnakyType.footnote, color = c.textSecondary)
        }
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(if (ZnakyTheme.colors.isDark) StartGreenDark else StartGreen)
                .clickable(role = Role.Button, onClick = onStart)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(painterResource(R.drawable.ph_play), contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
            Text(
                if (!vehicle.roadRules) "Продовжити курс" else if (started) "Продовжити навчання" else "Почати вчитись",
                style = ZnakyType.headline,
                color = Color.White,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(start = 8.dp),
            )
        }
    }
}


/** The dark-theme base the tiles are dimmed toward («Сутінки»). */
private val DuskBase = Color(0xFF2A2D33)

/** One colour for every section tile (Maks, 2026-12-04). The dark theme dims the periwinkle of «Усі питання». */
private val TileFill = Color(0xFFC9D5F2)

/** The light theme uses the soft latte of «Словник водія» for every tile (Maks, 2026-12-04). */
private val TileFillLight = Color(0xFFE9D9C8)
private val TileFillInk = Color(0xFF3D2B19)

/** Fill and text/icon colour of a tile: the shared periwinkle in light, dimmed by 62% with light text in dark. */
@Suppress("UNUSED_PARAMETER")
private fun tileColors(tile: HomeTile, dark: Boolean): Pair<Color, Color> =
    if (dark) lerp(TileFill, DuskBase, 0.62f) to lerp(TileFill, Color.White, 0.35f) else TileFillLight to TileFillInk

/**
 * The slim exam strip: the days left as the title and today's questions below. The readiness is in the ring
 * on the course picture, so it is not repeated here. 60 dp high, × in the corner.
 */
@Composable
private fun PlanBanner(plan: HomePlan, onOpen: () -> Unit, onClose: () -> Unit) {
    val c = ZnakyTheme.colors
    val daysLeft = plan.daysLeft
    val headline = when {
        daysLeft == null -> "Дата іспиту"
        daysLeft > 0 -> "До іспиту $daysLeft ${daysWord(daysLeft)}"
        daysLeft == 0 -> "Іспит сьогодні"
        else -> "Іспит минув"
    }
    val sub = if (plan.todayTarget > 0) "Сьогодні ${plan.answeredToday.coerceAtMost(plan.todayTarget)} з ${plan.todayTarget}" else null
    val shape = RoundedCornerShape(20.dp)
    val edge = if (c.isDark) Color(0x33E88A86) else Color(0x29F2877A)
    Box(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .then(if (c.isDark) Modifier else Modifier.shadow(3.dp, shape, ambientColor = Color(0x1F28405A), spotColor = Color(0x1F28405A)))
            .clip(shape)
            .background(HomeBackdrop.surface(c.isDark))
            .border(1.dp, edge, shape)
            .clickable(role = Role.Button, onClickLabel = "Відкрити план", onClick = onOpen),
    ) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 60.dp).padding(start = 12.dp, end = 44.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(Modifier.size(36.dp).clip(RoundedCornerShape(12.dp)).background(c.primaryTint), contentAlignment = Alignment.Center) {
                Icon(painterResource(R.drawable.ph_calendar_blank), contentDescription = null, tint = c.link, modifier = Modifier.size(22.dp))
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(headline, style = ZnakyType.bodyStrong, color = c.textPrimary)
                if (sub != null) Text(sub, style = ZnakyType.caption, color = c.textSecondary)
            }
        }
        CloseButton(
            onClick = onClose,
            label = "Закрити план",
            background = c.surfaceMuted,
            tint = c.textSecondary,
            modifier = Modifier.align(Alignment.TopEnd).padding(8.dp),
        )
    }
}

/** A tonal section tile, all of one size: illustration (or icon circle) on top, title and subtitle at the bottom. */
@Composable
private fun Tile(
    tile: HomeTile,
    editing: Boolean,
    onClick: () -> Unit,
    onMove: (Int) -> Unit,
    modifier: Modifier,
) {
    val dark = ZnakyTheme.colors.isDark
    val (fill, ink) = tileColors(tile, dark)
    val iconBg = Color.White.copy(alpha = if (dark) 0.30f else 0.55f)
    val shape = RoundedCornerShape(32.dp)
    Box(
        modifier
            .heightIn(min = 128.dp)
            .then(if (dark) Modifier else Modifier.shadow(3.dp, shape, ambientColor = Color(0x1F28405A), spotColor = Color(0x1F28405A)))
            .clip(shape)
            .background(fill)
            .clickable(role = Role.Button, enabled = !editing, onClick = onClick)
            .semantics {
                customActions = listOf(
                    CustomAccessibilityAction("Перемістити раніше") { onMove(-1); true },
                    CustomAccessibilityAction("Перемістити далі") { onMove(1); true },
                )
            },
    ) {
        Column(Modifier.fillMaxWidth().heightIn(min = 128.dp).padding(start = 16.dp, end = 14.dp, top = 14.dp, bottom = 16.dp), verticalArrangement = Arrangement.SpaceBetween) {
            // A large phone font wraps instead of cutting the names; the tiles of a row grow together.
            val lines = if (LocalDensity.current.fontScale > 1.15f) 3 else 1
            val art = tile.art
            if (art != null) {
                // 58 dp art drawn 6 dp up and left, so its visual weight sits where the 44 dp circle was.
                Image(
                    painterResource(if (dark) art.second else art.first),
                    contentDescription = null,
                    modifier = Modifier.size(58.dp).offset((-6).dp, (-6).dp),
                )
            } else {
                IconCircle(tile.icon, ink, iconBg, 44.dp)
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(tile.title, style = ZnakyType.headline, color = ink, maxLines = lines, overflow = TextOverflow.Ellipsis)
                Text(tile.subtitle, style = ZnakyType.caption, color = ink.copy(alpha = 0.78f), maxLines = lines, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun IconCircle(@DrawableRes icon: Int, tint: Color, bg: Color, size: androidx.compose.ui.unit.Dp) {
    Box(Modifier.size(size).clip(CircleShape).background(bg), contentAlignment = Alignment.Center) {
        Icon(painterResource(icon), contentDescription = null, tint = tint, modifier = Modifier.size(size * 0.52f))
    }
}

internal fun ExamBlock.label() = when (this) {
    ExamBlock.TRAFFIC_RULES -> "Правила дорожнього руху"
    ExamBlock.ROAD_SAFETY -> "Основи безпеки руху"
    ExamBlock.VEHICLE -> "Будова й експлуатація авто"
    ExamBlock.FIRST_AID -> "Домедична допомога"
}



/**
 * A small tip under the plan banner: tiles can be rearranged with a long press. A tiny
 * looping demo shows a tile lifting and swapping places. A tap on the card starts reordering;
 * either a tap or × hides it for good.
 */
@Composable
private fun ReorderTip(onTap: () -> Unit, onClose: () -> Unit) {
    val c = ZnakyTheme.colors
    val shape = RoundedCornerShape(20.dp)
    Box(
        Modifier
            .fillMaxWidth()
            .then(if (c.isDark) Modifier else Modifier.shadow(3.dp, shape, ambientColor = Color(0x1F28405A), spotColor = Color(0x1F28405A)))
            .clip(shape)
            .background(HomeBackdrop.surface(c.isDark))
            .then(if (c.isDark) Modifier else Modifier.border(1.dp, Color.White.copy(alpha = 0.7f), shape))
            .clickable(role = Role.Button, onClickLabel = "Змінити порядок плиток", onClick = onTap),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(start = 12.dp, top = 12.dp, bottom = 12.dp, end = 40.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            ReorderDemo()
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("Головна на свій смак", style = ZnakyType.bodyStrong, color = c.textPrimary)
                Text("Утримання плитки змінює порядок", style = ZnakyType.caption, color = c.textSecondary)
            }
        }
        CloseButton(
            onClick = onClose,
            label = "Закрити підказку",
            background = c.surfaceMuted,
            tint = c.textSecondary,
            modifier = Modifier.align(Alignment.TopEnd).padding(8.dp),
        )
    }
}

private val DemoTiles = List(4) { Color(0xFFC9D5F2) }

/** 2×2 mini tiles: the orange one is pressed, lifts, moves right, and the teal one slides into its place. 2 s loop. */
@Composable
private fun ReorderDemo() {
    val dark = ZnakyTheme.colors.isDark
    val t by rememberInfiniteTransition(label = "tip").animateFloat(
        0f, 2f, infiniteRepeatable(tween(2000, easing = LinearEasing)), label = "tipT",
    )
    fun ez(x: Float) = if (x < 0.5f) 2 * x * x else 1 - (-2 * x + 2) * (-2 * x + 2) / 2
    fun cl(x: Float) = x.coerceIn(0f, 1f)
    val up = ez(cl((t - 0.1f) / 0.3f)) * (1 - ez(cl((t - 1.2f) / 0.25f)))
    val mv = ez(cl((t - 0.4f) / 0.7f))
    val sl = ez(cl((t - 0.55f) / 0.55f))
    val finger = cl(t / 0.12f) * (1 - cl((t - 1.25f) / 0.15f))
    val alpha = minOf(cl(t / 0.12f), cl((2f - t) / 0.18f))
    val step = 46f
    Box(Modifier.size(88.dp, 68.dp).graphicsLayer { this.alpha = alpha }.semantics { contentDescription = "" }) {
        val fills = DemoTiles.map { SolidColor(if (dark) lerp(it, DuskBase, 0.62f) else TileFillLight) }
        @Composable
        fun mini(i: Int, x: Float, y: Float, lift: Float = 0f) {
            Box(
                Modifier
                    .offset(x.dp, y.dp)
                    .size(42.dp, 32.dp)
                    .graphicsLayer {
                        scaleX = 1 + 0.14f * lift; scaleY = scaleX; rotationZ = -5 * lift
                        shadowElevation = 6.dp.toPx() * lift; shape = RoundedCornerShape(9.dp); clip = true
                    }
                    .background(fills[i]),
            ) {
                val bar = if (dark) Color.White.copy(alpha = 0.4f) else Color(0x592B2622)
                Box(Modifier.offset(6.dp, 7.dp).size(18.dp, 4.dp).clip(CircleShape).background(bar))
                Box(Modifier.offset(6.dp, 15.dp).size(12.dp, 4.dp).clip(CircleShape).background(bar.copy(alpha = bar.alpha * 0.6f)))
            }
        }
        mini(2, 0f, 36f)
        mini(3, step, 36f)
        mini(1, step * (1 - sl), 0f)
        mini(0, step * mv, 0f, up)
        val ring = if (dark) Color(0xFFA9C2F8) else Color(0xFF4F7ACE)
        Box(
            Modifier
                .offset((step * mv + 16).dp, 10.dp)
                .size(22.dp)
                .graphicsLayer { this.alpha = finger; val k = 1.3f - 0.3f * cl(t / 0.35f); scaleX = k; scaleY = k }
                .clip(CircleShape)
                .background(ring.copy(alpha = 0.28f))
                .border(2.dp, ring.copy(alpha = 0.8f), CircleShape),
        )
    }
}
