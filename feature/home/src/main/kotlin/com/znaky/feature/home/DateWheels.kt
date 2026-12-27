package com.znaky.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.znaky.core.designsystem.component.cellText
import com.znaky.core.designsystem.theme.ZnakyTheme
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.roundToInt

/** The last day an exam can be planned for. */
internal fun lastExamDay(today: LocalDate): LocalDate = today.plusMonths(MONTHS_AHEAD)

/** The date with one part changed: the 31st becomes the last day of a shorter month, and the past is not reachable. */
internal fun wheelDate(date: LocalDate, today: LocalDate, day: Int = date.dayOfMonth, month: Int = date.monthValue, year: Int = date.year): LocalDate {
    val length = YearMonth.of(year, month).lengthOfMonth()
    return LocalDate.of(year, month, day.coerceIn(1, length)).coerceIn(today, lastExamDay(today))
}

/** Day, month and year on three wheels; the chosen ones are in the tinted band. */
@Composable
internal fun DateWheels(date: LocalDate, today: LocalDate, onDate: (LocalDate) -> Unit, modifier: Modifier = Modifier) {
    val c = ZnakyTheme.colors
    val row = with(LocalDensity.current) { (cellText(23).toDp() * 1.7f).coerceAtLeast(46.dp) }
    Box(modifier.fillMaxWidth().height(row * 3), contentAlignment = Alignment.Center) {
        Box(Modifier.fillMaxWidth().height(row).clip(RoundedCornerShape(15.dp)).background(c.primaryTint))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            val days = remember(date.year, date.monthValue) { List(date.lengthOfMonth()) { "${it + 1}" } }
            val years = remember(today) { (today.year..lastExamDay(today).year).map { "$it" } }
            Wheel("День", days, date.dayOfMonth - 1, Modifier.weight(1f)) { i ->
                wheelDate(date, today, day = i + 1).also(onDate).dayOfMonth - 1
            }
            Wheel("Місяць", MonthsGen, date.monthValue - 1, Modifier.weight(1.6f)) { i ->
                wheelDate(date, today, month = i + 1).also(onDate).monthValue - 1
            }
            Wheel("Рік", years, date.year - today.year, Modifier.weight(1.2f)) { i ->
                wheelDate(date, today, year = today.year + i).also(onDate).year - today.year
            }
        }
    }
}

/**
 * One wheel of three visible rows. [onPick] returns the row that was really accepted, and the wheel rolls back to it.
 * For TalkBack it is a slider that reads the chosen value.
 */
@Composable
private fun Wheel(label: String, items: List<String>, index: Int, modifier: Modifier, onPick: (Int) -> Int) {
    val c = ZnakyTheme.colors
    val row = with(LocalDensity.current) { (cellText(23).toDp() * 1.7f).coerceAtLeast(46.dp) }
    val list = rememberLazyListState(initialFirstVisibleItemIndex = index)
    val scope = rememberCoroutineScope()
    val pick by rememberUpdatedState(onPick)
    val chosen by rememberUpdatedState(index)
    val rowPx = with(LocalDensity.current) { row.toPx() }
    val centre by remember(rowPx) {
        derivedStateOf { list.firstVisibleItemIndex + if (list.firstVisibleItemScrollOffset > rowPx / 2f) 1 else 0 }
    }
    // Another wheel or a shorter month moved the date.
    LaunchedEffect(index) { if (!list.isScrollInProgress && centre != index) list.animateScrollToItem(index) }
    LaunchedEffect(list) {
        snapshotFlow { list.isScrollInProgress }.distinctUntilChanged().filter { !it }.collect {
            val at = centre
            if (at != chosen) {
                val accepted = pick(at)
                if (accepted != at) list.animateScrollToItem(accepted)
            }
        }
    }
    LazyColumn(
        modifier = modifier.height(row * 3).clearAndSetSemantics {
            contentDescription = label
            stateDescription = items.getOrElse(index) { "" }
            progressBarRangeInfo = ProgressBarRangeInfo(index.toFloat(), 0f..items.lastIndex.toFloat(), (items.size - 2).coerceAtLeast(0))
            setProgress { value ->
                val to = value.roundToInt().coerceIn(0, items.lastIndex)
                if (to != index) pick(to)
                to != index
            }
        },
        state = list,
        flingBehavior = rememberSnapFlingBehavior(list),
        contentPadding = PaddingValues(vertical = row),
    ) {
        items(items.size) { i ->
            val on = i == centre
            Box(
                Modifier.fillMaxWidth().height(row).clickable(interactionSource = null, indication = null) { scope.launch { list.animateScrollToItem(i) } },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    items[i],
                    fontSize = cellText(if (on) 22 else 18),
                    fontWeight = if (on) FontWeight.ExtraBold else FontWeight.SemiBold,
                    color = if (on) c.textPrimary else c.textTertiary,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                )
            }
        }
    }
}
