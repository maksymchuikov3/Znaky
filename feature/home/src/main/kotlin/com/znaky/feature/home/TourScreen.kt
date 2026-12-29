package com.znaky.feature.home

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.znaky.core.designsystem.component.ZButton
import com.znaky.core.designsystem.theme.ZnakyTheme
import com.znaky.core.designsystem.theme.ZnakyType
import com.znaky.core.domain.repository.SettingsRepository
import com.znaky.core.model.Vehicle
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import javax.inject.Inject
import com.znaky.core.designsystem.R as DsR

/** What the app has, in moving scenes: once after the first launch, and [again] from the settings. */
@Serializable
data class TourRoute(val again: Boolean = false)

fun NavGraphBuilder.tourScreen(onDone: (again: Boolean) -> Unit) {
    composable<TourRoute> { entry ->
        val again = entry.toRoute<TourRoute>().again
        val viewModel: TourViewModel = hiltViewModel()
        val vehicle by viewModel.vehicle.collectAsStateWithLifecycle()
        val v = vehicle
        if (v == null) Box(Modifier.fillMaxSize().background(ZnakyTheme.colors.surface)) else TourScreen(v, again, { onDone(again) })
    }
}

@HiltViewModel
class TourViewModel @Inject constructor(settings: SettingsRepository) : ViewModel() {
    /** Null until the setting is read. */
    val vehicle: StateFlow<Vehicle?> = settings.licenseCategory.map { it.vehicle }.stateIn(viewModelScope, SharingStarted.Eagerly, null)
}

internal enum class TourScene { THEORY, SITUATIONS, OVERVIEW, EXAM }

/** One line under the picture. [dark] is the picture for the dark theme; a line icon has none and takes the colour of links. */
internal class TourFact(val title: String, val text: String, val icon: Int, val dark: Int? = null)

/** The skipper course has no road situations. */
internal val Vehicle.tour: List<TourScene>
    get() = if (situations3D) TourScene.entries else TourScene.entries - TourScene.SITUATIONS

internal fun TourScene.title(vehicle: Vehicle): String = when (this) {
    TourScene.THEORY -> "Уся теорія в одному місці"
    TourScene.SITUATIONS -> "Ситуації в 3D"
    TourScene.OVERVIEW -> when (vehicle) {
        Vehicle.CAR -> "Будова авто"
        Vehicle.MOTO -> "Будова мотоцикла"
        Vehicle.BOAT -> "Будова судна"
    }
    TourScene.EXAM -> if (vehicle.roadRules) "Пробний іспит" else "Тест за правилами"
}

/** One sentence for each feature (Maks, 2026-12-29). */
internal fun TourScene.facts(vehicle: Vehicle): List<TourFact> = when (this) {
    TourScene.THEORY -> if (vehicle.roadRules) listOf(
        TourFact("Теорія ПДР", "Офіційний текст 34 розділів із малюнками", DsR.drawable.ph_book_open_text),
        TourFact("Озвучення", "Прослуховування з будь-якої сторінки", DsR.drawable.ph_headphones),
        TourFact("Словник водія", "Терміни простими словами", DsR.drawable.tile_ill_dict, DsR.drawable.tile_ill_dict_dark),
    ) else listOf(
        TourFact("Курс", "8 уроків про судно, правила й безпеку", DsR.drawable.ph_boat),
        TourFact("Довідник", "Два офіційні документи з правилами", DsR.drawable.ph_book_open_text),
        TourFact("Словник", "Терміни простими словами", DsR.drawable.tile_ill_dict, DsR.drawable.tile_ill_dict_dark),
    )
    TourScene.SITUATIONS -> listOf(
        TourFact("Сцени на дорозі", "Перехрестя, кільце й обгін у русі", DsR.drawable.tile_ill_sit, DsR.drawable.tile_ill_sit_dark),
        TourFact("Розбір по кроках", "Видно, хто проїжджає першим і чому", DsR.drawable.ph_path),
        TourFact("Голос за бажанням", "Вмикається одним перемикачем", DsR.drawable.ph_speaker_high),
    )
    TourScene.OVERVIEW -> listOf(
        TourFact("Модель у 3D", "Обертання на 360° і розбирання на вузли", DsR.drawable.tile_ill_car, DsR.drawable.tile_ill_car_dark),
        TourFact("Анімації систем", "Робота вузлів показана по кроках", DsR.drawable.ph_play),
        if (vehicle == Vehicle.CAR) TourFact("Дві моделі", "Авто з ДВЗ та електромобіль", DsR.drawable.ph_lightning)
        else TourFact("Перевірка знань", "Короткий тест після кожного вузла", DsR.drawable.ph_list_checks),
    )
    TourScene.EXAM -> listOf(
        if (vehicle.roadRules) TourFact("Як справжній", "20 питань, 20 хвилин, до 2 помилок", DsR.drawable.tile_ill_exam, DsR.drawable.tile_ill_exam_dark)
        else TourFact("Умови", "10 питань, 20 хвилин, потрібно 7 правильних", DsR.drawable.tile_ill_exam, DsR.drawable.tile_ill_exam_dark),
        TourFact("Розбір помилок", "Правильні відповіді після завершення", DsR.drawable.ph_list_checks),
        TourFact("Прогрес", if (vehicle.roadRules) "План і результати під рукою" else "Результати під рукою", DsR.drawable.ph_chart_bar),
    )
}

/** The picture runs this far under the sheet, so it shows behind the sheet's round corners. */
private val TourOverlap = 30.dp

/** The sheet without the navigation bar, and how much of it is text that grows with the phone's font. */
private val TourSheet = 336.dp
private val TourSheetText = 230.dp

/** «Чотири сцени» (Maks, 2026-12-29): a moving picture on top and three short lines in the sheet of the first launch. */
@Composable
internal fun TourScreen(vehicle: Vehicle, again: Boolean, onDone: () -> Unit, startPage: Int = 0) {
    val c = ZnakyTheme.colors
    val scenes = vehicle.tour
    val pager = rememberPagerState(startPage) { scenes.size }
    val scope = rememberCoroutineScope()
    fun open(page: Int) { scope.launch { pager.animateScrollToPage(page) } }
    BackHandler(enabled = pager.currentPage > 0) { open(pager.currentPage - 1) }
    // The next page is ready beside the open one: its pictures are loaded before the swipe.
    HorizontalPager(pager, Modifier.fillMaxSize().background(c.surface), beyondViewportPageCount = 1) { page ->
        val scene = scenes[page]
        val last = page == scenes.lastIndex
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val navigation = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
            val letters = (LocalDensity.current.fontScale - 1f).coerceAtLeast(0f)
            // One line for the longest title on a small phone.
            val narrow = maxWidth < 350.dp
            val sheetHeight = min(maxHeight * 0.72f, TourSheet + TourSheetText * letters + navigation)
            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(-TourOverlap)) {
                Box(Modifier.fillMaxWidth().weight(1f)) {
                    TourPicture(scene, vehicle, active = pager.currentPage == page, bottom = TourOverlap, modifier = Modifier.fillMaxSize())
                    if (!last) SkipChip(onDone, Modifier.align(Alignment.TopEnd))
                }
                Column(
                    Modifier
                        .fillMaxWidth()
                        .height(sheetHeight)
                        .clip(RoundedCornerShape(topStart = TourOverlap, topEnd = TourOverlap))
                        .background(c.surface)
                        .navigationBarsPadding()
                        .padding(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    StepMarks(page, scenes.size)
                    Column(
                        Modifier.widthIn(max = 480.dp).weight(1f).verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(scene.title(vehicle), style = if (narrow) ZnakyType.title2 else ZnakyType.title, color = c.textPrimary, textAlign = TextAlign.Center, modifier = Modifier.semantics { heading() })
                        scene.facts(vehicle).forEach { FactRow(it) }
                    }
                    ZButton(
                        if (!last) "Далі" else if (again) "Готово" else "На головну",
                        { if (last) onDone() else open(page + 1) },
                        Modifier.widthIn(max = 480.dp).fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@Composable
private fun FactRow(fact: TourFact) {
    val c = ZnakyTheme.colors
    Row(
        Modifier.fillMaxWidth().heightIn(min = 52.dp).semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.size(46.dp).clip(RoundedCornerShape(15.dp)).background(c.primaryTint), contentAlignment = Alignment.Center) {
            if (fact.dark == null) Icon(painterResource(fact.icon), contentDescription = null, tint = c.link, modifier = Modifier.size(24.dp))
            else Image(painterResource(if (c.isDark) fact.dark else fact.icon), contentDescription = null, modifier = Modifier.size(38.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(fact.title, style = ZnakyType.bodyStrong, color = c.textPrimary)
            Text(fact.text, style = ZnakyType.footnote.copy(fontWeight = FontWeight.Normal), color = c.textSecondary)
        }
    }
}

@Composable
private fun SkipChip(onClick: () -> Unit, modifier: Modifier) {
    val c = ZnakyTheme.colors
    Box(
        modifier.statusBarsPadding().padding(end = 12.dp, top = 6.dp).clip(CircleShape).background(c.surface)
            .clickable(role = Role.Button, onClick = onClick).heightIn(min = 48.dp).padding(horizontal = 18.dp),
        contentAlignment = Alignment.Center,
    ) { Text("Пропустити", style = ZnakyType.subhead.copy(fontWeight = FontWeight.SemiBold), color = c.link) }
}
