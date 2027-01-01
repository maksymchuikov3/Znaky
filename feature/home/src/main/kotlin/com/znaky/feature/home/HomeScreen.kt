package com.znaky.feature.home

import com.znaky.core.designsystem.component.AppName
import com.znaky.core.designsystem.hero.HeroScene
import com.znaky.core.designsystem.hero.heroBannerHeight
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
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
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
import com.znaky.core.designsystem.component.CourseButton
import com.znaky.core.designsystem.component.TheoryColors
import com.znaky.core.designsystem.component.Divider
import com.znaky.core.designsystem.component.LinearBar
import com.znaky.core.designsystem.component.LoadingBox
import com.znaky.core.designsystem.component.MovingPicture
import com.znaky.core.designsystem.component.VehicleSheet
import com.znaky.core.designsystem.theme.ZnakyTheme
import com.znaky.core.designsystem.theme.ZnakyType
import com.znaky.core.domain.backup.RestoreNotice
import com.znaky.core.domain.readiness.ReadinessCalculator
import com.znaky.core.domain.repository.LessonProgress
import com.znaky.core.domain.resume.ResumeTarget
import com.znaky.core.domain.resume.action
import com.znaky.core.domain.resume.whatOpens
import com.znaky.core.model.ExamBlock
import com.znaky.core.model.PDR_BOOK
import com.znaky.core.model.Vehicle
import com.znaky.core.model.questionsCount
import java.time.LocalDate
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
    /** The «Іспит» tab. */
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
    /** «Основи керування ТЗ»: our own guide for the car. */
    DRIVING_BASICS,
    /** Theory courses outside the car programme and their 3D models. */
    MOTO_COURSE,
    BOAT_COURSE,
    /** «Знаки й сигнали» of the skipper course. */
    BOAT_SIGNS,
    ANATOMY_MOTO,
    ANATOMY_BOAT,
    /** «Ситуації в 3D»: hard topics as 3D scenes with a voiced breakdown. */
    SITUATIONS,
}

fun NavGraphBuilder.homeScreen(
    onOpenSection: (HomeSection) -> Unit,
    onOpenTopic: (String) -> Unit,
    /** The main button: the place in the theory, the test of the section or the next section. */
    onResume: (ResumeTarget) -> Unit,
    @Suppress("UNUSED_PARAMETER") onOpenReview: () -> Unit,
    /** Rearranging started or ended: its bar takes the place of the tabs. */
    onEditing: (Boolean) -> Unit = {},
) {
    composable<HomeRoute> {
        val viewModel: HomeViewModel = hiltViewModel()
        val state by viewModel.uiState.collectAsStateWithLifecycle()
        val tileOrder by viewModel.tileOrder.collectAsStateWithLifecycle()
        val tipClosed by viewModel.reorderTipClosed.collectAsStateWithLifecycle()
        val restored by viewModel.restored.collectAsStateWithLifecycle()
        var pickingDate by rememberSaveable { mutableStateOf(false) }
        var choosingVehicle by rememberSaveable { mutableStateOf(false) }
        HomeScreen(
            state, tileOrder, onOpenSection, onOpenTopic, onResume, viewModel::closeBanner,
            viewModel::setTileOrder, viewModel::resetTileOrder, tipClosed, viewModel::closeReorderTip,
            onAddDate = { pickingDate = true },
            restored = restored, onCloseRestored = viewModel::closeRestored,
            onVehicle = { choosingVehicle = true },
            onRetry = viewModel::retry,
            onEditing = onEditing,
        )
        val ready = state as? HomeUiState.Ready
        val examDate = ready?.plan?.examDate?.let(LocalDate::ofEpochDay)
        when {
            choosingVehicle && ready != null -> VehicleSheet(
                ready.category.vehicle,
                onSave = { viewModel.setVehicle(it); choosingVehicle = false },
                onDismiss = { choosingVehicle = false },
            )
            pickingDate -> ExamDateSheet(
                today = LocalDate.now(),
                initial = examDate,
                onSave = { viewModel.saveExamDate(it); pickingDate = false },
                onDismiss = { pickingDate = false },
            )
            ready?.prompt == HomePrompt.CHECK_DATE && examDate != null -> CheckDateSheet(
                examDate,
                onConfirm = viewModel::confirmExamDate,
                onChange = { pickingDate = true },
                onRemove = { viewModel.saveExamDate(null) },
            )
            ready?.prompt == HomePrompt.PLAN -> PlanSheet(
                onDate = { viewModel.closePlanOffer(); pickingDate = true },
                onDismiss = viewModel::closePlanOffer,
            )
            ready?.prompt == HomePrompt.REMINDER -> ReminderSheet(viewModel::acceptReminder, viewModel::declineReminder)
        }
    }
}

internal fun questionsWord(n: Int): String = plural(n, "питання", "питання", "питань")

internal fun mistakesWord(n: Int): String = plural(n, "помилка", "помилки", "помилок")

/** After a verb: «Опрацювати 1 помилку, 2 помилки, 8 помилок». */
internal fun fixMistakesLabel(n: Int): String = "Опрацювати $n ${plural(n, "помилку", "помилки", "помилок")}"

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
internal val Vehicle.meta: String get() = "$categories · " + if (roadRules) "34 розділи ПДР" else "Правила плавання"

/** Soft green of the lesson progress; the dark theme has it softer. */
private val StartGreen = Color(0xFF4DB384)
private val StartGreenDark = Color(0xFF3F8F6B)


/**
 * Home: the next step of the chosen course with its button, a small exam-plan banner that can be closed
 * (today's questions while the exam date is not chosen, lesson progress for the boat), and every section
 * as a pastel tile: the first four are large, «Повторення» is a row under them and the others are rows of one card «Додатково». A long press on a tile or a tap on the tip above them starts
 * rearranging: tiles jiggle and can be dragged to a new place; the order is kept. «Готово», a tap anywhere outside
 * the tiles (it opens nothing) or leaving the screen ends it.
 */
@Composable
internal fun HomeScreen(
    state: HomeUiState,
    tileOrder: List<String>,
    onOpenSection: (HomeSection) -> Unit,
    onOpenTopic: (String) -> Unit,
    onResume: (ResumeTarget) -> Unit,
    onCloseBanner: () -> Unit,
    onTileOrder: (List<String>) -> Unit,
    onResetTileOrder: () -> Unit,
    reorderTipClosed: Boolean = true,
    onCloseReorderTip: () -> Unit = {},
    onAddDate: () -> Unit = {},
    restored: RestoreNotice? = null,
    onCloseRestored: () -> Unit = {},
    onVehicle: () -> Unit = {},
    onRetry: () -> Unit = {},
    onEditing: (Boolean) -> Unit = {},
) {
    val c = ZnakyTheme.colors
    when (state) {
        HomeUiState.Loading -> LoadingBox()
        is HomeUiState.ContentError -> LoadFailed(state, onRetry)
        is HomeUiState.Ready -> {
            val vehicle = state.category.vehicle
            val surface = HomeBackdrop.surface(c.isDark)
            val defaults = homeTiles(state)
            val byId = defaults.associateBy { it.id }
            val ids = defaults.map { it.id }
            var order by remember(tileOrder, ids) { mutableStateOf(arrange(tileOrder, ids)) }
            // Not saved: rearranging ends when another screen opens.
            var editing by remember { mutableStateOf(false) }
            // The saved order as it was when rearranging started, for «Скасувати».
            val before = remember(editing, ids) { tileOrder }
            BackHandler(enabled = editing) { editing = false }
            val reportEditing by rememberUpdatedState(onEditing)
            DisposableEffect(editing) {
                reportEditing(editing)
                onDispose { reportEditing(false) }
            }
            val listState = rememberLazyListState()
            val tileTouch = remember { TileTouch() }
            Box(Modifier.fillMaxSize()) {
                HomeBackdrop.Draw(Modifier.matchParentSize())
                LazyColumn(
                    Modifier
                        .fillMaxSize()
                        .doneOnTapOutside(editing, tileTouch, isScrolling = { listState.isScrollInProgress }) { editing = false }
                        .statusBarsPadding(),
                    state = listState,
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 112.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item(key = "header") { Header(surface, onSettings = { onOpenSection(HomeSection.SETTINGS) }) }
                    if (restored != null) item(key = "restored") { RestoredCard(restored, surface, onCloseRestored) }
                    item(key = "hero") {
                        Hero(
                            vehicle, state.resume, if (vehicle.roadRules) state.theory else state.lessons, surface,
                            onVehicle = onVehicle,
                            onResume = { onResume(state.resume) },
                            onContents = { onOpenSection(if (vehicle.roadRules) HomeSection.RULES else HomeSection.BOAT_COURSE) },
                        )
                    }
                    if (!vehicle.roadRules) item(key = "lessons") {
                        LessonsBanner(state.lessons, onOpen = { onOpenSection(HomeSection.BOAT_COURSE) })
                    } else if (!state.bannerClosed || state.mistakesToFix > 0) item(key = "plan") {
                        // Closing the plan leaves the mistakes in place.
                        TodayCard {
                            if (!state.bannerClosed) {
                                if (state.plan.examDate == null) {
                                    if (state.plan.todayTarget > 0) TodayRow(state.plan, onOpen = { onOpenSection(HomeSection.PROGRESS) }, onAddDate = onAddDate)
                                    else AddDateBanner(onAddDate)
                                }
                                else PlanBanner(state.plan, onOpen = { onOpenSection(HomeSection.PROGRESS) }, onClose = onCloseBanner)
                            }
                            if (state.mistakesToFix > 0) {
                                if (!state.bannerClosed) Divider()
                                MistakesRow(state.mistakesToFix, onOpen = { onOpenSection(HomeSection.MISTAKES) })
                            }
                        }
                    }
                    if (!reorderTipClosed) item(key = "reorderTip") {
                        // Tapping the tip itself starts the tile jiggle and hides the tip for good.
                        ReorderTip(onTap = { editing = true; onCloseReorderTip() }, onClose = onCloseReorderTip)
                    }
                    item(key = "sectionsTitle") { TilesTitle(if (defaults.size > vehicle.largeTiles) "НАВЧАННЯ" else "РОЗДІЛИ", Modifier.padding(top = 4.dp)) }
                    item(key = "tiles") {
                        TileGrid(
                            tiles = order.mapNotNull { byId[it] },
                            largeTiles = vehicle.largeTiles,
                            editing = editing,
                            touch = tileTouch,
                            onStartEditing = { editing = true },
                            onSwap = { a, b ->
                                val i = order.indexOf(a)
                                val j = order.indexOf(b)
                                if (i >= 0 && j >= 0) order = order.toMutableList().apply { this[i] = b; this[j] = a }
                            },
                            onDrop = { onTileOrder(order) },
                            fixed = repeatTile(state)?.let { tile -> { FixedRow(tile, !editing) { onOpenSection(HomeSection.REPETITION) } } },
                            onOpen = { t ->
                                when {
                                    t.topic != null -> onOpenTopic(t.topic)
                                    t.section != null -> onOpenSection(t.section)
                                }
                            },
                        )
                    }
                    if (vehicle == Vehicle.CAR) item(key = "drivingBasics") {
                        GuideBlock(state.guideRead, enabled = !editing) { onOpenSection(HomeSection.DRIVING_BASICS) }
                    }
                }
                AnimatedVisibility(
                    editing,
                    enter = slideInVertically { it } + fadeIn(),
                    exit = slideOutVertically { it } + fadeOut(),
                    modifier = Modifier.align(Alignment.BottomCenter),
                ) {
                    EditBar(
                        canCancel = order != arrange(before, ids),
                        onCancel = {
                            order = arrange(before, ids)
                            if (before.isEmpty()) onResetTileOrder() else onTileOrder(before)
                            editing = false
                        },
                        onDone = { editing = false },
                    )
                }
            }
        }
    }
}

/** How many tiles are large; the rest of a longer list are rows of the card «Додатково». */
private val Vehicle.largeTiles: Int get() = if (roadRules) 4 else 2

@Composable
private fun TilesTitle(text: String, modifier: Modifier = Modifier) {
    Text(text, style = ZnakyType.caption, color = ZnakyTheme.colors.textTertiary, modifier = modifier.padding(start = 6.dp).semantics { heading() })
}

/** The saved order with unknown ids dropped and new tiles added at the end. */
private fun arrange(saved: List<String>, ids: List<String>): List<String> {
    val kept = saved.filter { it in ids }.distinct()
    return kept + ids.filter { it !in kept }
}

/** Whether the current touch is on a tile that can be moved. */
private class TileTouch {
    var onTile = false
}

/**
 * While [editing], a tap outside the tiles calls [onDone] and never reaches what is under it, so nothing opens by
 * accident. Scrolling, and the touch that stops it, do not count as a tap.
 */
private fun Modifier.doneOnTapOutside(editing: Boolean, touch: TileTouch, isScrolling: () -> Boolean, onDone: () -> Unit): Modifier =
    pointerInput(editing) {
        if (!editing) return@pointerInput
        awaitEachGesture {
            // The initial pass comes here before the tiles, which then report the touch as theirs.
            touch.onTile = false
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            if (isScrolling()) return@awaitEachGesture
            while (true) {
                val change = awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { it.id == down.id } ?: break
                if (touch.onTile || (change.position - down.position).getDistance() > viewConfiguration.touchSlop) break
                if (change.changedToUp()) {
                    change.consume()
                    onDone()
                    break
                }
            }
        }
    }

/**
 * «Скасувати» (once something moved, puts it back and ends) and a wide «Готово» at the bottom while rearranging, in
 * place of the tabs.
 */
@Composable
private fun EditBar(canCancel: Boolean, onCancel: () -> Unit, onDone: () -> Unit) {
    val c = ZnakyTheme.colors
    val dark = c.isDark
    val shape = RoundedCornerShape(36.dp)
    val density = LocalDensity.current
    val under = HomeBackdrop.bottom(dark)
    // Both labels have to fit a 320 dp screen with any phone font.
    val scale = density.fontScale.coerceAtMost(1.3f)
    val narrow = LocalConfiguration.current.screenWidthDp / scale < 340
    CompositionLocalProvider(LocalDensity provides Density(density.density, scale)) {
        Row(
            Modifier
                .fillMaxWidth()
                .background(Brush.verticalGradient(0f to under.copy(alpha = 0f), 0.6f to under))
                .navigationBarsPadding()
                .padding(start = 16.dp, end = 16.dp, top = 40.dp, bottom = 10.dp)
                .shadow(if (dark) 14.dp else 10.dp, shape, ambientColor = Color(0x3328405A), spotColor = Color(0x3328405A))
                .clip(shape)
                .background(if (dark) Color(0xFF33373F) else Color.White)
                .border(1.dp, if (dark) Color(0x1FFFFFFF) else Color(0xFFE7E9ED), shape)
                // A touch between the buttons does nothing.
                .pointerInput(Unit) { awaitEachGesture { awaitFirstDown() } }
                .padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (canCancel) {
                EditButton(
                    "Скасувати", R.drawable.ph_arrow_counter_clockwise.takeUnless { narrow }, ZnakyType.bodyStrong,
                    ink = c.textPrimary, fill = if (dark) Color(0xFF3F444D) else Color(0xFFE9EDF4), onClick = onCancel,
                )
            }
            EditButton(
                "Готово", R.drawable.check_bold, ZnakyType.button,
                ink = if (dark) Color(0xFF15203A) else Color.White, fill = c.link, onClick = onDone, modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun EditButton(text: String, @DrawableRes icon: Int?, style: TextStyle, ink: Color, fill: Color, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(fill)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) Icon(painterResource(icon), contentDescription = null, tint = ink, modifier = Modifier.size(20.dp))
        Text(text, style = style, color = ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
    /** A row shows the subtitle too: a number of the learner's own, or what the name alone does not say. */
    val inRow: Boolean = false,
) {
    /** Own soft-3D illustration in place of the icon circle («D», Maks 2026-12-05); light and dark renders. */
    val art: Pair<Int, Int>? get() = TileArt[id]
}

private val TileArt = mapOf(
    "all" to (R.drawable.tile_ill_list to R.drawable.tile_ill_list_dark),
    "random" to (R.drawable.tile_ill_dice to R.drawable.tile_ill_dice_dark),
    "glossary" to (R.drawable.tile_ill_dict to R.drawable.tile_ill_dict_dark),
    "saved" to (R.drawable.tile_ill_saved to R.drawable.tile_ill_saved_dark),
    "repeat" to (R.drawable.tile_ill_rep to R.drawable.tile_ill_rep_dark),
    "situations" to (R.drawable.tile_ill_sit to R.drawable.tile_ill_sit_dark),
    "guide" to (R.drawable.tile_ill_list to R.drawable.tile_ill_list_dark),
    "signs" to (R.drawable.tile_water_sign to R.drawable.tile_water_sign),
    "overview" to (R.drawable.tile_ill_car to R.drawable.tile_ill_car_dark),
)

/**
 * Every home tile in the default order : all of one size, two to a row. The theory has no tile here:
 * «Продовжити навчання» on the card above opens it. The mock exam is the «Іспит» tab.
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
        when (kind) {
            Vehicle.BOAT -> "Будова судна"
            Vehicle.MOTO -> "Будова мотоцикла"
            Vehicle.CAR -> "Будова авто"
        },
        if (kind == Vehicle.CAR) "ДВЗ та електромобіль" else "",
        R.drawable.ph_engine,
        Color(0xFFBFE3E6),
        Color(0xFF0F393D),
        when (kind) {
            Vehicle.BOAT -> HomeSection.ANATOMY_BOAT
            Vehicle.MOTO -> HomeSection.ANATOMY_MOTO
            Vehicle.CAR -> HomeSection.CAR
        },
        inRow = kind == Vehicle.CAR,
    )
    val situations = HomeTile(
        "situations", "Ситуації в 3D", "Перехрестя, кільце, обгін",
        R.drawable.ph_path, Color(0xFFDCCFF5), Color(0xFF2E1F52), HomeSection.SITUATIONS,
    )
    val saved = HomeTile(
        "saved", "Збережене", if (n.saved > 0) "${n.saved} ${savedWord(n.saved)}" else "Поки порожньо",
        R.drawable.ph_bookmark_simple, Color(0xFFECCDE9), Color(0xFF42193F), HomeSection.BOOKMARKS,
        inRow = true,
    )
    val random = HomeTile("random", "20 випадкових", "Швидка розминка", R.drawable.ph_dice_five, Color(0xFFD8E8BC), Color(0xFF29390F), HomeSection.RANDOM)
    val glossary = HomeTile(
        "glossary", if (water) "Словник" else "Словник водія", "Терміни простими словами",
        R.drawable.ph_books, Color(0xFFE9D9C8), Color(0xFF3D2B19), HomeSection.GLOSSARY,
    )
    if (water) {
        // Lessons are on the card above, the questions in the «Тест» tab.
        val signs = HomeTile(
            "signs", "Знаки", "Додатки 4 і 5", R.drawable.ph_anchor, Color(0xFFBFE3E6), Color(0xFF0F393D), HomeSection.BOAT_SIGNS,
        )
        val guide = HomeTile(
            "guide", "Довідник", "2 документи", R.drawable.ph_book_open_text, Color(0xFFC9D5F2), Color(0xFF1E2B4A), HomeSection.LEARN,
        )
        return listOf(signs, guide, saved, glossary, overview)
    }
    // The order never changes on its own (Maks, 2026-12-29).
    return listOfNotNull(all, situations.takeIf { kind.situations3D }, random, glossary, saved, overview)
}

/** «Повторення» has a constant place under the large tiles; null for a course without questions. */
private fun repeatTile(state: HomeUiState.Ready): HomeTile? {
    val n = state.counts
    if (!state.category.vehicle.roadRules) return null
    return HomeTile(
        "repeat", "Повторення",
        when {
            n.due > 0 -> "${n.due} ${questionsWord(n.due)} на сьогодні"
            n.practised -> "На сьогодні все повторено"
            else -> "Поки порожньо"
        },
        R.drawable.ph_arrows_clockwise, Color(0xFFF4CFD9), Color(0xFF4A1C2A), HomeSection.REPETITION,
        inRow = true,
    )
}

/** The row of a [tile] that is not rearranged. */
@Composable
private fun FixedRow(tile: HomeTile, enabled: Boolean, onOpen: () -> Unit) {
    Box(Modifier.fillMaxWidth()) {
        CardBackground(Modifier.matchParentSize())
        Box(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(CardRadius)).clickable(enabled = enabled, role = Role.Button, onClick = onOpen).heightIn(min = 60.dp),
            contentAlignment = Alignment.CenterStart,
        ) { CardRowContent(tile, ZnakyTheme.colors.isDark, picked = false, isFirst = true, isLast = true, onMove = {}) }
    }
}

/**
 * «Основи керування ТЗ» under the card «Додатково» (Maks, 2027-01-02): a live scene of the guide and a mark for every chapter read.
 * It has a constant place and is not rearranged.
 */
@Composable
private fun GuideBlock(read: Set<Int>, enabled: Boolean, onOpen: () -> Unit) {
    val c = ZnakyTheme.colors
    val count = if (read.isEmpty()) "$GUIDE_CHAPTERS глав" else "${read.size} з $GUIDE_CHAPTERS глав"
    Box(Modifier.fillMaxWidth()) {
        CardBackground(Modifier.matchParentSize())
        Column(Modifier.fillMaxWidth().clearAndSetSemantics {}) {
            Box(
                Modifier.fillMaxWidth().padding(start = 8.dp, end = 8.dp, top = 8.dp).height(136.dp).clip(RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center,
            ) {
                // Wider than high: the top and the bottom of the scene are cut.
                MovingPicture("kermo", c.isDark, "", Modifier.fillMaxWidth().wrapContentHeight(unbounded = true), live = enabled)
            }
            Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 14.dp, top = 12.dp, bottom = 14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Основи керування ТЗ", style = ZnakyType.headline, color = c.textPrimary, modifier = Modifier.weight(1f))
                    Icon(painterResource(R.drawable.ph_caret_right_line), contentDescription = null, tint = c.textSecondary, modifier = Modifier.size(18.dp))
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        for (n in 1..GUIDE_CHAPTERS) {
                            Box(Modifier.weight(1f).height(5.dp).clip(CircleShape).background(if (n in read) c.success else c.textPrimary.copy(alpha = 0.12f)))
                        }
                    }
                    Text(count, style = ZnakyType.subhead, color = c.textSecondary)
                }
            }
        }
        // Over the scene, which would take the touches itself.
        Box(
            Modifier.matchParentSize().clip(RoundedCornerShape(CardRadius)).clickable(enabled = enabled, role = Role.Button, onClick = onOpen)
                .semantics { contentDescription = "Основи керування ТЗ, " + if (read.isEmpty()) count else "прочитано $count" },
        )
    }
}

/** Where a tile sits and the animation that glides it there after the order changes. */
private class TileMotion {
    var slot by mutableStateOf(IntOffset.Zero)
    var size = IntSize.Zero
    var glide: Animatable<IntOffset, AnimationVector2D>? = null
}

/**
 * All tiles in one layout, the first [largeTiles] large and the others rows of one card under «ДОДАТКОВО» (Maks, 2026-12-28), so a tile keeps
 * its gesture while it moves between the two.
 * Long press lifts a tile; dragging it over another one swaps the two. While rearranging, a tap on a tile
 * shows two arrows on it that move it without dragging.
 */
@Composable
private fun TileGrid(
    tiles: List<HomeTile>,
    largeTiles: Int,
    editing: Boolean,
    touch: TileTouch,
    onStartEditing: () -> Unit,
    onSwap: (String, String) -> Unit,
    onDrop: () -> Unit,
    onOpen: (HomeTile) -> Unit,
    /** Stays between the large tiles and the card, whatever their order. */
    fixed: (@Composable () -> Unit)? = null,
) {
    // Two large tiles to a row; every other tile is a row of the card.
    // With a very large phone font every tile takes a whole row: «Повторення» does not fit half of a narrow screen.
    val fontScale = LocalDensity.current.fontScale
    val perRow = if (fontScale >= 1.5f || (halfRow() - 30) / fontScale < 96f) 1 else 2
    val large = tiles.size.coerceAtMost(largeTiles)
    val rows = (0 until large).chunked(perRow) + (large until tiles.size).map { listOf(it) }
    val motions = remember { mutableMapOf<String, TileMotion>() }
    val scope = rememberCoroutineScope()
    var dragId by remember { mutableStateOf<String?>(null) }
    // The tile that shows the arrows: the last one touched while rearranging.
    var pickedId by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(editing) { if (!editing) pickedId = null }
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
                    val lift by animateFloatAsState(if (!dragged) 1f else if (index >= large) 1.02f else 1.06f, label = "lift")
                    Tile(
                        tile = tile,
                        row = if (index < large) null else CardRow(first = index == large, last = index == tiles.lastIndex, lifted = dragged),
                        editing = editing,
                        picked = editing && pickedId == tile.id && dragId == null,
                        isFirst = index == 0,
                        isLast = index == tiles.lastIndex,
                        onClick = { if (editing) pickedId = tile.id else onOpen(tile) },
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
                                rotationZ = if (dragged) 0f else jiggle?.let { sin(it.value + index * 1.7f) * if (index >= large) 0.35f else 1.1f } ?: 0f
                                shadowElevation = if (dragged) 14.dp.toPx() else 0f
                                shape = RoundedCornerShape(if (index >= large) CardRadius else 32.dp)
                            }
                            .pointerInput(touch) {
                                awaitEachGesture {
                                    awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                                    touch.onTile = true
                                }
                            }
                            .pointerInput(tile.id) {
                                detectDragGesturesAfterLongPress(
                                    onDragStart = {
                                        startEditing()
                                        dragId = tile.id
                                        pickedId = tile.id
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
            if (large < tiles.size) {
                TilesTitle("ДОДАТКОВО")
                CardBackground()
            }
            if (fixed != null) Box { fixed() }
        },
    ) { measurables, constraints ->
        val width = constraints.maxWidth
        val gap = 10.dp.roundToPx()
        val rowGap = 12.dp.roundToPx()
        val placeables = arrayOfNulls<Placeable>(measurables.size)
        val positions = arrayOfNulls<IntOffset>(measurables.size)
        var y = 0
        var cardTop = 0
        val between = if (fixed != null) measurables.lastIndex else -1
        fun placeFixed() {
            if (between < 0) return
            val row = measurables[between].measure(Constraints.fixedWidth(width))
            placeables[between] = row
            positions[between] = IntOffset(0, y)
            y += row.height + rowGap
        }
        rows.forEach { row ->
            if (row.first() == large) {
                placeFixed()
                val title = measurables[tiles.size].measure(Constraints(maxWidth = width))
                placeables[tiles.size] = title
                positions[tiles.size] = IntOffset(0, y + 4.dp.roundToPx())
                y += 4.dp.roundToPx() + title.height + rowGap
            }
            val inCard = row.first() >= large
            if (row.first() == large) cardTop = y
            val half = if (inCard || perRow == 1) width else (width - gap) / 2
            val height = row.maxOf { measurables[it].maxIntrinsicHeight(half) }
            row.forEachIndexed { k, i ->
                placeables[i] = measurables[i].measure(Constraints.fixed(half, height))
                positions[i] = IntOffset(k * (half + gap), y)
            }
            y += if (inCard) height else height + rowGap
        }
        if (large == tiles.size) {
            placeFixed()
            y -= rowGap
        }
        else {
            val card = tiles.size + 1
            placeables[card] = measurables[card].measure(Constraints.fixed(width, y - cardTop))
            positions[card] = IntOffset(0, cardTop)
        }
        layout(width, y.coerceAtLeast(0)) {
            // The card lies under its rows.
            if (large < tiles.size) placeables[tiles.size + 1]?.place(positions[tiles.size + 1] ?: IntOffset.Zero, zIndex = -1f)
            placeables.forEachIndexed { i, p -> if (i <= tiles.size || i == between) p?.place(positions[i] ?: IntOffset.Zero) }
        }
    }
}

internal fun savedWord(n: Int): String = plural(n, "збережене", "збережені", "збережених")

@Composable
private fun Header(surface: Color, onSettings: () -> Unit) {
    val c = ZnakyTheme.colors
    Row(Modifier.fillMaxWidth().padding(start = 4.dp, top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        AppName(ZnakyType.largeTitle, c.textPrimary, modifier = Modifier.weight(1f).semantics { heading() })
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

@Composable
private fun Hero(vehicle: Vehicle, resume: ResumeTarget, progress: LessonProgress, surface: Color, onVehicle: () -> Unit, onResume: () -> Unit, onContents: () -> Unit) {
    val c = ZnakyTheme.colors
    val course = "${vehicle.title} · ${vehicle.categories.replaceFirstChar(Char::lowercase)}"
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(surface).padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            HeroScene(
                category = vehicle.category,
                dark = c.isDark,
                description = "",
                // The lines below name the course and the place in it; the picture adds nothing for TalkBack. Its answers to touch are only for fun.
                modifier = Modifier.fillMaxWidth().height(heroBannerHeight(maxWidth)).clip(RoundedCornerShape(18.dp)).clearAndSetSemantics { },
                playful = true,
            )
        }
        Column {
            // Opens «Тип транспорту».
            Row(
                Modifier.clip(RoundedCornerShape(12.dp))
                    .clickable(role = Role.Button, onClick = onVehicle)
                    .heightIn(min = 48.dp).padding(horizontal = 6.dp)
                    .semantics { contentDescription = "Змінити курс: $course" },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(course, style = ZnakyType.footnote, color = c.link, modifier = Modifier.weight(1f, fill = false).clearAndSetSemantics { })
                Icon(painterResource(R.drawable.ph_caret_down), contentDescription = null, tint = c.link, modifier = Modifier.size(14.dp))
            }
            CourseButton(resume.action, resume.whatOpens(vehicle), onResume)
        }
        CourseButton(
            if (vehicle.roadRules) "Теорія ПДР" else "Уроки",
            when {
                progress.total == 0 -> ""
                // «Курс · Пройдено 2 із 8 уроків» stands right below for the boat.
                !vehicle.roadRules -> "${progress.total} ${plural(progress.total, "урок", "уроки", "уроків")}"
                progress.done == 0 -> "${progress.total} ${plural(progress.total, "розділ", "розділи", "розділів")}"
                // The line never wraps: with a large font the numbers alone still fit 320 dp.
                LocalDensity.current.fontScale > 1.3f -> "${progress.done} із ${progress.total}"
                else -> "Прочитано ${progress.done} із ${progress.total}"
            },
            onContents,
            colors = TheoryColors,
            icon = R.drawable.ph_book_open_text,
            onClickLabel = if (vehicle.roadRules) "Усі розділи ПДР" else "Усі уроки курсу",
        )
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

private val BannerBrush = Brush.linearGradient(listOf(Color(0xFFF2877A), Color(0xFFE393B0), Color(0xFFB898DE)))

/** Gauge arc of the dark theme: the same coral → pink, a little lighter so it reads on «Сутінки». */
private val GaugeBrushDark = Brush.linearGradient(listOf(Color(0xFFE88A86), Color(0xFFEFA3BF)))

/** One card for the plan and the mistakes under it. */
@Composable
private fun TodayCard(content: @Composable () -> Unit) {
    val c = ZnakyTheme.colors
    val shape = RoundedCornerShape(20.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .then(if (c.isDark) Modifier else Modifier.shadow(3.dp, shape, ambientColor = Color(0x1F28405A), spotColor = Color(0x1F28405A)))
            .clip(shape)
            .background(HomeBackdrop.surface(c.isDark))
            .border(1.dp, if (c.isDark) Color(0x33E88A86) else Color(0x29F2877A), shape),
    ) { content() }
}

/** One tap to the questions whose latest answer is wrong. */
@Composable
private fun MistakesRow(count: Int, onOpen: () -> Unit) {
    val c = ZnakyTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onOpen)
            .heightIn(min = 52.dp)
            .padding(start = 20.dp, end = 14.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.size(36.dp).clip(RoundedCornerShape(12.dp)).background(c.redTint), contentAlignment = Alignment.Center) {
            Icon(painterResource(R.drawable.ph_warning), contentDescription = null, tint = c.red, modifier = Modifier.size(20.dp))
        }
        Text(fixMistakesLabel(count), style = ZnakyType.bodyStrong, color = c.textPrimary, modifier = Modifier.weight(1f))
        Icon(painterResource(R.drawable.ph_caret_right), contentDescription = null, tint = c.link, modifier = Modifier.size(16.dp))
    }
}

/**
 * The slim exam strip «G · Спідометр» (Maks, 2026-12-04): a small speedometer whose arc and needle grow with
 * readiness, the days left as the title, readiness and today's questions below. 60 dp high, × in the corner.
 */
@Composable
private fun PlanBanner(plan: HomePlan, onOpen: () -> Unit, onClose: () -> Unit) {
    val c = ZnakyTheme.colors
    val daysLeft = plan.daysLeft ?: return
    val headline = when {
        daysLeft > 0 -> "До іспиту $daysLeft ${daysWord(daysLeft)}"
        daysLeft == 0 -> "Іспит сьогодні"
        else -> "Іспит минув"
    }
    val sub = buildString {
        append("Індекс підготовки ${plan.readiness?.label ?: "—"}")
        if (plan.todayTarget > 0) append(" · сьогодні ${plan.answeredToday.coerceAtMost(plan.todayTarget)} з ${plan.todayTarget}")
    }
    Box(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .clickable(role = Role.Button, onClickLabel = "Відкрити план", onClick = onOpen),
    ) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 60.dp).padding(start = 12.dp, end = 44.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Speedometer(plan.readiness)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(headline, style = ZnakyType.bodyStrong, color = c.textPrimary)
                Text(sub, style = ZnakyType.caption, color = c.textSecondary)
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

/** The exam day is not chosen: today's questions all the same, and the date beside them. */
@Composable
private fun TodayRow(plan: HomePlan, onOpen: () -> Unit, onAddDate: () -> Unit) {
    val c = ZnakyTheme.colors
    val done = plan.answeredToday.coerceAtMost(plan.todayTarget)

    @Composable
    fun today(modifier: Modifier) = Row(
        modifier
            .clickable(role = Role.Button, onClickLabel = "Відкрити план", onClick = onOpen)
            .heightIn(min = 60.dp)
            .padding(start = 20.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.size(36.dp).clip(RoundedCornerShape(12.dp)).background(c.primaryTint), contentAlignment = Alignment.Center) {
            Icon(painterResource(R.drawable.ph_list_checks), contentDescription = null, tint = c.link, modifier = Modifier.size(22.dp))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text("Сьогодні", style = ZnakyType.bodyStrong, color = c.textPrimary)
            Text("$done з ${questionsCount(plan.todayTarget)}", style = ZnakyType.caption, color = c.textSecondary)
        }
    }

    @Composable
    fun date(modifier: Modifier) = Box(
        modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(role = Role.Button, onClick = onAddDate)
            .semantics { contentDescription = "Додати дату іспиту" },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            "Додати дату",
            style = ZnakyType.footnote,
            color = c.link,
            modifier = Modifier.clip(RoundedCornerShape(12.dp)).background(c.primaryTint).padding(horizontal = 11.dp, vertical = 9.dp),
        )
    }

    if (LocalDensity.current.fontScale > 1.3f) Column(Modifier.fillMaxWidth()) {
        today(Modifier.fillMaxWidth())
        date(Modifier.padding(start = 12.dp, bottom = 8.dp))
    } else Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        today(Modifier.weight(1f))
        date(Modifier.padding(end = 8.dp))
    }
}

/** Neither the exam day nor questions for today: the learner adds it when it is known; there is no countdown until then. */
@Composable
private fun AddDateBanner(onClick: () -> Unit) {
    val c = ZnakyTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 60.dp)
            .padding(start = 20.dp, end = 14.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.size(36.dp).clip(RoundedCornerShape(12.dp)).background(c.primaryTint), contentAlignment = Alignment.Center) {
            Icon(painterResource(R.drawable.ph_calendar_blank), contentDescription = null, tint = c.link, modifier = Modifier.size(22.dp))
        }
        Text("Додати дату іспиту", style = ZnakyType.bodyStrong, color = c.textPrimary, modifier = Modifier.weight(1f))
        Icon(painterResource(R.drawable.ph_caret_right), contentDescription = null, tint = c.link, modifier = Modifier.size(16.dp))
    }
}

/** The boat course is measured in lessons: how many are finished, in place of the exam strip. */
@Composable
private fun LessonsBanner(lessons: LessonProgress, onOpen: () -> Unit) {
    val c = ZnakyTheme.colors
    val shape = RoundedCornerShape(20.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .then(if (c.isDark) Modifier else Modifier.shadow(3.dp, shape, ambientColor = Color(0x1F28405A), spotColor = Color(0x1F28405A)))
            .clip(shape)
            .background(HomeBackdrop.surface(c.isDark))
            .clickable(role = Role.Button, onClickLabel = "Відкрити курс", onClick = onOpen)
            .heightIn(min = 60.dp)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.size(36.dp).clip(RoundedCornerShape(12.dp)).background(c.primaryTint), contentAlignment = Alignment.Center) {
            Icon(painterResource(R.drawable.ph_book_open_text), contentDescription = null, tint = c.link, modifier = Modifier.size(22.dp))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Курс · Пройдено ${lessons.done} із ${lessons.total} уроків", style = ZnakyType.bodyStrong, color = c.textPrimary)
            LinearBar(lessons.share, Modifier.fillMaxWidth(), height = 6.dp, color = if (c.isDark) StartGreenDark else StartGreen)
        }
    }
}

/**
 * A half-circle gauge: grey track with ticks, a coral arc and a needle at the readiness, the number under the hub.
 * The arc of a preliminary rating is dotted.
 */
@Composable
private fun Speedometer(readiness: ReadinessCalculator.Readiness?) {
    val c = ZnakyTheme.colors
    val p by animateFloatAsState((readiness?.percent ?: 0) / 100f, label = "gauge")
    val track = if (c.isDark) Color(0xFF3A3E46) else Color(0xFFE3E5EA)
    val hub = if (c.isDark) Color.White else Color(0xFF1F2430)
    val needle = if (c.isDark) Color(0xFFEFA3BF) else Color(0xFFE0605A)
    val arc = if (c.isDark) GaugeBrushDark else BannerBrush
    val label = readiness?.label ?: "—"
    // The line beside the gauge already says the index.
    Box(Modifier.size(width = 52.dp, height = 44.dp).clearAndSetSemantics { }) {
        Canvas(Modifier.size(width = 52.dp, height = 32.dp)) {
            val w = 4.5f.dp.toPx()
            val r = size.width / 2 - w / 2
            val center = Offset(size.width / 2, size.height - 3.dp.toPx())
            val tl = Offset(center.x - r, center.y - r)
            drawArc(track, 180f, 180f, false, tl, Size(r * 2, r * 2), style = Stroke(w, cap = StrokeCap.Round))
            for (i in 1..4) {
                val a = Math.toRadians(180.0 + 36.0 * i)
                val r1 = r - w * 1.3f
                val r2 = r1 - 3.dp.toPx()
                drawLine(
                    track.copy(alpha = 1f), Offset(center.x + r1 * kotlin.math.cos(a).toFloat(), center.y + r1 * kotlin.math.sin(a).toFloat()),
                    Offset(center.x + r2 * kotlin.math.cos(a).toFloat(), center.y + r2 * kotlin.math.sin(a).toFloat()),
                    strokeWidth = 1.5f.dp.toPx(), cap = StrokeCap.Round,
                )
            }
            val dots = if (readiness?.isPreliminary == true) PathEffect.dashPathEffect(floatArrayOf(0.1f, w * 1.6f)) else null
            if (p > 0f) drawArc(arc, 180f, 180f * p, false, tl, Size(r * 2, r * 2), style = Stroke(w, cap = StrokeCap.Round, pathEffect = dots))
            val a = Math.toRadians(180.0 + 180.0 * p)
            val len = r - w * 1.6f
            drawLine(
                needle, center, Offset(center.x + len * kotlin.math.cos(a).toFloat(), center.y + len * kotlin.math.sin(a).toFloat()),
                strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round,
            )
            drawCircle(hub, 3.5f.dp.toPx(), center)
        }
        // Part of the drawing, so it keeps its size; the line beside it repeats the number in the phone's font size.
        val scale = LocalDensity.current.fontScale
        Text(
            label,
            Modifier.align(Alignment.BottomCenter),
            style = ZnakyType.caption.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, fontSize = (11 / scale).sp, lineHeight = (12 / scale).sp),
            color = c.textPrimary,
            maxLines = 1,
        )
    }
}


/**
 * A tonal section tile: illustration (or icon circle) on top, title and subtitle at the bottom. With [row] it is a row of the card
 * «Додатково» instead: the picture on a square plate, the name and an arrow.
 */
@Composable
private fun Tile(
    tile: HomeTile,
    row: CardRow?,
    editing: Boolean,
    picked: Boolean,
    isFirst: Boolean,
    isLast: Boolean,
    onClick: () -> Unit,
    onMove: (Int) -> Unit,
    modifier: Modifier,
) {
    val dark = ZnakyTheme.colors.isDark
    val (fill, ink) = tileColors(tile, dark)
    val iconBg = Color.White.copy(alpha = if (dark) 0.30f else 0.55f)
    val shape = row?.shape(picked) ?: RoundedCornerShape(32.dp)
    val line = ZnakyTheme.colors.textPrimary.copy(alpha = 0.12f)
    Box(
        modifier
            .heightIn(min = if (row != null) 60.dp else 128.dp)
            .then(if (dark || row != null) Modifier else Modifier.shadow(3.dp, shape, ambientColor = Color(0x1F28405A), spotColor = Color(0x1F28405A)))
            .clip(shape)
            .background(if (row == null) fill else if (row.lifted) CardRow.liftedFill(dark) else Color.Transparent)
            .then(
                if (row == null || row.first || row.lifted) Modifier
                else Modifier.drawBehind { drawLine(line, Offset(14.dp.toPx(), 0f), Offset(size.width - 14.dp.toPx(), 0f), 1.dp.toPx()) },
            )
            .then(if (picked) Modifier.border(2.dp, ZnakyTheme.colors.link, shape) else Modifier)
            .clickable(role = Role.Button, onClickLabel = if (editing) "Вибрати для переміщення" else null, onClick = onClick)
            .semantics {
                if (editing) selected = picked
                customActions = listOf(
                    CustomAccessibilityAction("Перемістити раніше") { onMove(-1); true },
                    CustomAccessibilityAction("Перемістити далі") { onMove(1); true },
                )
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        if (row != null) CardRowContent(tile, dark, picked, isFirst, isLast, onMove)
        else Column(Modifier.fillMaxWidth().heightIn(min = 128.dp).padding(start = 16.dp, end = 14.dp, top = 14.dp, bottom = 16.dp), verticalArrangement = Arrangement.SpaceBetween) {
            // Long names wrap instead of being cut on a narrow screen or with a large font; the tiles of a row grow together.
            val lines = if (LocalDensity.current.fontScale > 1.15f) 3 else 2
            val art = tile.art
            if (picked) {
                Row(Modifier.fillMaxWidth().height(58.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MoveButton(R.drawable.ph_caret_left, "${tile.title}: перемістити раніше", enabled = !isFirst) { onMove(-1) }
                    MoveButton(R.drawable.ph_caret_right, "${tile.title}: перемістити далі", enabled = !isLast) { onMove(1) }
                }
            } else if (art != null) {
                // 58 dp art drawn 6 dp up and left, so its visual weight sits where the 44 dp circle was.
                Image(
                    painterResource(if (dark) art.second else art.first),
                    contentDescription = null,
                    modifier = Modifier.size(58.dp).offset((-6).dp, (-6).dp),
                )
            } else {
                IconCircle(tile.icon, ink, iconBg, 44.dp)
            }
            Column(Modifier.padding(top = 4.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(tile.title, style = ZnakyType.headline, color = ink, maxLines = lines, overflow = TextOverflow.Ellipsis)
                Text(tile.subtitle, style = ZnakyType.caption, color = ink.copy(alpha = 0.78f), maxLines = lines, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

/** Half of the screen less the margins and the gap, in dp: the width of a tile when two share a row. */
@Composable
private fun halfRow(): Int = (LocalConfiguration.current.screenWidthDp - 42) / 2

private val CardRadius = 20.dp

/** The place of a tile in the card «Додатково»; [lifted] while it is dragged out of it. */
private class CardRow(val first: Boolean, val last: Boolean, val lifted: Boolean) {
    /** Only the corners of the card are round, unless the row stands on its own. */
    fun shape(picked: Boolean): RoundedCornerShape {
        val top = if (first || lifted || picked) CardRadius else 0.dp
        val bottom = if (last || lifted || picked) CardRadius else 0.dp
        return RoundedCornerShape(topStart = top, topEnd = top, bottomStart = bottom, bottomEnd = bottom)
    }

    companion object {
        fun liftedFill(dark: Boolean): Color = if (dark) Color(0xFF3B3F47) else Color.White
    }
}

/** The one card behind the rows. */
@Composable
private fun CardBackground(modifier: Modifier = Modifier) {
    val c = ZnakyTheme.colors
    val shape = RoundedCornerShape(CardRadius)
    Box(
        modifier
            .then(if (c.isDark) Modifier else Modifier.shadow(3.dp, shape, ambientColor = Color(0x1F28405A), spotColor = Color(0x1F28405A)))
            .clip(shape)
            .background(HomeBackdrop.surface(c.isDark)),
    )
}

@Composable
private fun CardRowContent(tile: HomeTile, dark: Boolean, picked: Boolean, isFirst: Boolean, isLast: Boolean, onMove: (Int) -> Unit) {
    val c = ZnakyTheme.colors
    // Beside the arrows a large font leaves no place for the name, so they go under it.
    val arrowsBelow = LocalDensity.current.fontScale > 1.3f
    @Composable
    fun Arrows() = Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        MoveButton(R.drawable.ph_caret_left, "${tile.title}: перемістити раніше", enabled = !isFirst) { onMove(-1) }
        MoveButton(R.drawable.ph_caret_right, "${tile.title}: перемістити далі", enabled = !isLast) { onMove(1) }
    }
    Row(
        Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // The same pictures as on the large tiles (Maks, 2026-12-28), on a square plate.
        Box(Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(if (dark) Color(0xFF474C57) else Color(0xFFF1F3F7)), contentAlignment = Alignment.Center) {
            val art = tile.art
            if (art != null) Image(painterResource(if (dark) art.second else art.first), contentDescription = null, modifier = Modifier.size(36.dp))
            else Icon(painterResource(tile.icon), contentDescription = null, tint = c.textPrimary, modifier = Modifier.size(22.dp))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(tile.title, style = ZnakyType.bodyStrong, color = c.textPrimary, maxLines = 3, overflow = TextOverflow.Ellipsis)
            if (tile.inRow) Text(tile.subtitle, style = ZnakyType.subhead.copy(lineHeight = 18.sp), color = c.textSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (picked && arrowsBelow) Arrows()
        }
        if (!picked) Icon(painterResource(R.drawable.ph_caret_right_line), contentDescription = null, tint = c.textSecondary, modifier = Modifier.size(18.dp))
        else if (!arrowsBelow) Arrows()
    }
}

/** An arrow on the picked tile; pale at the end of the list. */
@Composable
private fun MoveButton(@DrawableRes icon: Int, label: String, enabled: Boolean, onClick: () -> Unit) {
    val c = ZnakyTheme.colors
    Box(
        Modifier
            .size(48.dp)
            .graphicsLayer { alpha = if (enabled) 1f else 0.4f }
            .clip(RoundedCornerShape(16.dp))
            .background(HomeBackdrop.surface(c.isDark))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Icon(painterResource(icon), contentDescription = null, tint = c.link, modifier = Modifier.size(20.dp))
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
