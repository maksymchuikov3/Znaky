package com.znaky.feature.home

import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.znaky.core.designsystem.R
import com.znaky.core.designsystem.component.LoadingBox
import com.znaky.core.designsystem.theme.ZnakyTheme
import com.znaky.core.designsystem.theme.ZnakyType
import com.znaky.core.model.ExamBlock
import com.znaky.core.model.LicenseCategory
import kotlinx.serialization.Serializable
import java.time.LocalDate
import java.util.Locale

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
        LifecycleResumeEffect(Unit) {
            viewModel.refresh()
            onPauseOrDispose { }
        }
        HomeScreen(state, onOpenSection, onOpenTopic, viewModel::setCategory, viewModel::markStarted, viewModel::closeBanner)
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

internal fun chaptersWord(n: Int): String = plural(n, "розділу", "розділів", "розділів")

/** Tile and vehicle colours of the home mockup; the same hue is used in both themes. */
private class Hue(val color: Color)

@Composable
private fun Hue.tileBg(): Color {
    val c = ZnakyTheme.colors
    return if (c.isDark) lerp(c.surface, color, 0.18f) else lerp(Color.White, color, 0.12f)
}

@Composable
private fun Hue.ink(): Color = if (ZnakyTheme.colors.isDark) lerp(color, Color.White, 0.35f) else color

/** What the learner is studying for. The moped is part of «Мото». */
private class Vehicle(
    val category: LicenseCategory,
    val label: String,
    @DrawableRes val icon: Int,
    @DrawableRes val scene: Int,
    val title: String,
    val meta: String,
    val hue: Hue,
)

private val Vehicles = listOf(
    Vehicle(LicenseCategory.B, "Авто", R.drawable.ph_car_profile, R.drawable.scene_car, "Автомобіль", "Категорія B · 34 розділи ПДР", Hue(Color(0xFFEE6B5B))),
    Vehicle(LicenseCategory.A, "Мото", R.drawable.ph_motorcycle, R.drawable.scene_moto, "Мотоцикл і мопед", "Категорії A і A1 · 34 розділи ПДР", Hue(Color(0xFF4F7FD6))),
    Vehicle(LicenseCategory.BOAT, "Човен", R.drawable.ph_boat, R.drawable.scene_boat, "Маломірне судно", "Правила плавання для малих суден", Hue(Color(0xFFE5793D))),
)

private fun vehicleFor(category: LicenseCategory): Vehicle = when {
    category.isWater -> Vehicles[2]
    category.isMoto -> Vehicles[1]
    else -> Vehicles[0]
}

/** Soft green of «Почати вчитись»: the colour of a start. */
private val StartGreen = Color(0xFF4DB384)

private val ExamDay = java.time.format.DateTimeFormatter.ofPattern("d MMMM", Locale.forLanguageTag("uk"))

/**
 * Home: vehicle tabs, the chosen vehicle with «Почати вчитись», a small exam-plan banner
 * that can be closed, and every section as a pastel tile.
 */
@Composable
internal fun HomeScreen(
    state: HomeUiState,
    onOpenSection: (HomeSection) -> Unit,
    onOpenTopic: (String) -> Unit,
    onCategory: (LicenseCategory) -> Unit,
    onStarted: () -> Unit,
    onCloseBanner: () -> Unit,
) {
    val c = ZnakyTheme.colors
    when (state) {
        HomeUiState.Loading -> LoadingBox()
        HomeUiState.ContentError -> Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            Text("Не вдалося завантажити питання. Перезапустіть застосунок.", style = ZnakyType.body, color = c.textSecondary, textAlign = TextAlign.Center)
        }
        is HomeUiState.Ready -> {
            val vehicle = vehicleFor(state.category)
            val current = state.chapters.getOrNull(state.current)
            LazyColumn(
                Modifier.fillMaxSize().background(c.background).statusBarsPadding(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item(key = "header") { Header(onSettings = { onOpenSection(HomeSection.PROGRESS) }) }
                item(key = "tabs") { VehicleTabs(vehicle, onCategory) }
                item(key = "hero") {
                    Hero(vehicle, state.started) {
                        onStarted()
                        onOpenSection(if (state.category.isWater) HomeSection.LEARN else HomeSection.RULES)
                    }
                }
                if (!state.bannerClosed) item(key = "plan") {
                    PlanBanner(state.plan, onOpen = { onOpenSection(HomeSection.PROGRESS) }, onClose = onCloseBanner)
                }
                item(key = "sectionsTitle") {
                    Text(
                        "РОЗДІЛИ",
                        style = ZnakyType.caption,
                        color = c.textTertiary,
                        modifier = Modifier.padding(start = 6.dp, top = 4.dp).semantics { heading() },
                    )
                }
                val tiles = homeTiles(state, current)
                tiles.forEach { row ->
                    item(key = "tiles:" + row.first().title) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            row.forEach { t ->
                                Tile(t, Modifier.weight(1f)) {
                                    when {
                                        t.topic != null -> onOpenTopic(t.topic)
                                        t.section != null -> onOpenSection(t.section)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private class HomeTile(
    val title: String,
    val subtitle: String,
    @DrawableRes val icon: Int,
    val hue: Hue,
    val section: HomeSection? = null,
    val topic: String? = null,
    val wide: Boolean = false,
)

/** Tiles in rows of two; a wide tile takes a row of its own. */
private fun homeTiles(state: HomeUiState.Ready, current: BookChapter?): List<List<HomeTile>> {
    val n = state.counts
    val water = state.category.isWater
    val stepTarget = current?.let { ch ->
        when {
            ch.readTarget != null && !ch.read -> ch.readTarget
            ch.hasQuestions -> ch.topicId
            else -> ch.readTarget
        }
    }
    val step = HomeTile(
        "Крок за кроком",
        current?.let { if (it.num.isNotBlank()) "Розділ ${it.num}: ${it.title}" else it.title } ?: "Усе пройдено",
        R.drawable.ph_traffic_signal,
        Hue(Color(0xFFE0566A)),
        section = if (stepTarget == null) HomeSection.EXAM_INTRO else null,
        topic = stepTarget,
    )
    val all = HomeTile("Усі питання", if (n.questions > 0) "${n.questions} ${questionsWord(n.questions)}" else "За темами", R.drawable.ph_list_checks, Hue(Color(0xFF3D8BD9)), HomeSection.TOPICS)
    val theory = HomeTile(
        if (water) "Теорія судноводія" else "Теорія ПДР",
        if (water) "Правила плавання, судно, безпека на воді" else "Розділи 1–34, знаки, розмітка, регулювальник",
        R.drawable.ph_book_open_text,
        Hue(Color(0xFF2FA66F)),
        if (water) HomeSection.LEARN else HomeSection.RULES,
        wide = true,
    )
    val exam = HomeTile("Пробний іспит", "20 питань, 20 хвилин", R.drawable.ph_timer, Hue(Color(0xFF5B6FD6)), HomeSection.EXAM_INTRO)
    val overview = HomeTile(
        "Огляд ТЗ",
        when {
            water -> "Будова судна"
            state.category.isMoto -> "Будова мотоцикла"
            else -> "Будова авто й електромобіля"
        },
        R.drawable.ph_engine,
        Hue(Color(0xFF22A3A3)),
        when {
            water -> HomeSection.ANATOMY_BOAT
            state.category.isMoto -> HomeSection.ANATOMY_MOTO
            else -> HomeSection.CAR
        },
    )
    val repeat = HomeTile("Повторення", if (n.due > 0) "${n.due} на повтор" else "Усе повторено", R.drawable.ph_arrows_clockwise, Hue(Color(0xFFD99A12)), HomeSection.REPETITION)
    val saved = HomeTile("Збережене", if (n.saved > 0) "${n.saved} ${savedWord(n.saved)}" else "Поки порожньо", R.drawable.ph_bookmark_simple, Hue(Color(0xFFD94F86)), HomeSection.BOOKMARKS)
    val random = HomeTile("20 випадкових", "Швидка розминка", R.drawable.ph_dice_five, Hue(Color(0xFF5FA03E)), HomeSection.RANDOM)
    val glossary = HomeTile(if (water) "Словник" else "Словник водія", "Терміни простими словами", R.drawable.ph_books, Hue(Color(0xFF5C74A8)), HomeSection.GLOSSARY)
    if (water) return listOf(listOf(step, all), listOf(theory), listOf(exam, overview), listOf(repeat, saved), listOf(random, glossary))
    val situations = HomeTile("Ситуації в 3D", "Перехрестя, кільце, обгін: розбір з анімацією й голосом", R.drawable.ph_path, Hue(Color(0xFFEE6B5B)), HomeSection.SITUATIONS, wide = true)
    return listOf(listOf(step, all), listOf(theory), listOf(situations), listOf(exam, overview), listOf(repeat, saved), listOf(random, glossary))
}

internal fun savedWord(n: Int): String = plural(n, "збережене", "збережені", "збережених")

@Composable
private fun Header(onSettings: () -> Unit) {
    val c = ZnakyTheme.colors
    Row(Modifier.fillMaxWidth().padding(start = 4.dp, top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("Rushai", style = ZnakyType.largeTitle, color = c.textPrimary, modifier = Modifier.weight(1f).semantics { heading() })
        Box(
            Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(c.surface)
                .clickable(role = Role.Button, onClick = onSettings)
                .semantics { contentDescription = "Налаштування" },
            contentAlignment = Alignment.Center,
        ) {
            Icon(painterResource(R.drawable.ph_gear_six), contentDescription = null, tint = c.textSecondary, modifier = Modifier.size(22.dp))
        }
    }
}

@Composable
private fun VehicleTabs(selected: Vehicle, onCategory: (LicenseCategory) -> Unit) {
    val c = ZnakyTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(c.surface)
            .padding(4.dp)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Vehicles.forEach { v ->
            val on = v === selected
            val bg by animateColorAsState(if (on) v.hue.tileBg() else Color.Transparent, label = "vehicleTab")
            Row(
                Modifier
                    .weight(1f)
                    .heightIn(min = 40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(bg)
                    .selectable(selected = on, role = Role.Tab) { if (!on) onCategory(v.category) }
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(painterResource(v.icon), contentDescription = null, tint = if (on) v.hue.ink() else c.textTertiary, modifier = Modifier.size(18.dp))
                Text(v.label, style = ZnakyType.footnote, color = if (on) c.textPrimary else c.textTertiary, maxLines = 1, modifier = Modifier.padding(start = 6.dp))
            }
        }
    }
}

@Composable
private fun Hero(vehicle: Vehicle, started: Boolean, onStart: () -> Unit) {
    val c = ZnakyTheme.colors
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(c.surface).padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Image(
            painterResource(vehicle.scene),
            contentDescription = vehicle.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxWidth().height(112.dp).clip(RoundedCornerShape(18.dp)),
        )
        Row(Modifier.padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(vehicle.title, style = ZnakyType.headline, color = c.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(vehicle.meta, style = ZnakyType.footnote, color = c.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(StartGreen)
                .clickable(role = Role.Button, onClick = onStart)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(painterResource(R.drawable.ph_play), contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
            Text(
                if (started) "Продовжити навчання" else "Почати вчитись",
                style = ZnakyType.headline,
                color = Color.White,
                maxLines = 1,
                modifier = Modifier.padding(start = 8.dp),
            )
        }
    }
}

private val BannerBrush = Brush.linearGradient(listOf(Color(0xFFF2877A), Color(0xFFE393B0), Color(0xFFB898DE)))

@Composable
private fun PlanBanner(plan: HomePlan, onOpen: () -> Unit, onClose: () -> Unit) {
    val daysLeft = plan.daysLeft
    val headline = when {
        daysLeft == null -> "Вибери дату іспиту"
        daysLeft > 0 -> "$daysLeft ${daysWord(daysLeft)} до іспиту"
        daysLeft == 0 -> "Іспит сьогодні"
        else -> "Іспит минув"
    }
    val kicker = plan.examDate?.let { "Іспит у ТСЦ · " + LocalDate.ofEpochDay(it).format(ExamDay) } ?: "План до іспиту"
    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(BannerBrush)
            .clickable(role = Role.Button, onClick = onOpen),
    ) {
        Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 12.dp, top = 12.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(kicker, style = ZnakyType.caption, color = Color.White.copy(alpha = 0.9f), maxLines = 1)
                Text(headline, style = ZnakyType.title2, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (plan.todayTarget > 0) {
                    val done = plan.answeredToday.coerceAtMost(plan.todayTarget)
                    Text("Сьогодні: $done з ${plan.todayTarget} питань", style = ZnakyType.footnote, color = Color.White, maxLines = 1)
                    TodayBar(done / plan.todayTarget.toFloat(), Modifier.padding(top = 4.dp, end = 12.dp).fillMaxWidth().height(5.dp))
                }
            }
            ReadinessRing(plan.readiness, Modifier.padding(end = 18.dp))
        }
        Box(
            Modifier
                .align(Alignment.TopEnd)
                .padding(4.dp)
                .size(32.dp)
                .clip(CircleShape)
                .clickable(role = Role.Button, onClick = onClose)
                .semantics { contentDescription = "Закрити план" },
            contentAlignment = Alignment.Center,
        ) {
            Icon(painterResource(R.drawable.ph_x), contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
private fun TodayBar(progress: Float, modifier: Modifier) {
    val p by animateFloatAsState(progress.coerceIn(0f, 1f), label = "today")
    Canvas(modifier) {
        val r = size.height / 2
        drawRoundRect(Color.White.copy(alpha = 0.3f), cornerRadius = androidx.compose.ui.geometry.CornerRadius(r, r))
        if (p > 0f) drawRoundRect(Color.White, size = Size(size.width * p, size.height), cornerRadius = androidx.compose.ui.geometry.CornerRadius(r, r))
    }
}

@Composable
private fun ReadinessRing(percent: Int, modifier: Modifier) {
    val p by animateFloatAsState(percent.coerceIn(0, 100) / 100f, label = "ready")
    Box(modifier.size(54.dp).clearAndSetSemantics { contentDescription = "Готовність $percent%" }, contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(54.dp)) {
            val w = 5.dp.toPx()
            val d = size.minDimension - w
            val tl = Offset(w / 2, w / 2)
            drawArc(Color.White.copy(alpha = 0.3f), 0f, 360f, false, tl, Size(d, d), style = Stroke(w))
            drawArc(Color.White, -90f, 360f * p, false, tl, Size(d, d), style = Stroke(w, cap = StrokeCap.Round))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("$percent%", style = ZnakyType.footnote, color = Color.White, maxLines = 1)
            Text("готовність", style = ZnakyType.caption.copy(fontSize = 7.sp, lineHeight = 8.sp), color = Color.White, maxLines = 1)
        }
    }
}

@Composable
private fun Tile(tile: HomeTile, modifier: Modifier, onClick: () -> Unit) {
    val c = ZnakyTheme.colors
    Row(
        modifier
            .heightIn(min = if (tile.wide) 76.dp else 92.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(tile.hue.tileBg())
            .clickable(role = Role.Button, onClick = onClick)
            .padding(14.dp),
        verticalAlignment = if (tile.wide) Alignment.CenterVertically else Alignment.Top,
    ) {
        Column(Modifier.weight(1f).padding(end = 6.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(tile.title, style = ZnakyType.bodyStrong, color = c.textPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(tile.subtitle, style = ZnakyType.caption, color = c.textSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        Box(
            Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(c.surface.copy(alpha = if (c.isDark) 0.35f else 0.75f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(painterResource(tile.icon), contentDescription = null, tint = tile.hue.ink(), modifier = Modifier.size(24.dp))
        }
    }
}

internal fun ExamBlock.label() = when (this) {
    ExamBlock.TRAFFIC_RULES -> "Правила дорожнього руху"
    ExamBlock.ROAD_SAFETY -> "Основи безпеки руху"
    ExamBlock.VEHICLE -> "Будова й експлуатація авто"
    ExamBlock.FIRST_AID -> "Домедична допомога"
}
