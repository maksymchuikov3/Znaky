package com.znaky.feature.learn

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.PagerSnapDistance
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

/** Which tap zone a tap at [x] falls into: -1 = previous page, 1 = next page, 0 = middle. */
internal fun tapZone(x: Float, width: Int, edge: Float): Int = when {
    x < edge -> -1
    x > width - edge -> 1
    else -> 0
}

/**
 * Share of the page a slow drag must cover to turn the page (the pager default is half the screen, which
 * felt like «дуже сильно треба гортати»). A quick flick turns the page whatever its length.
 */
internal const val PAGE_TURN_THRESHOLD = 0.15f

/**
 * Reader pages that change with a swipe on the whole screen, like a book. Horizontal mode (default):
 * left = next point, right = previous. Vertical mode («Режим читання» in the menu): up = next, down = previous.
 * An ordinary short swipe turns the page ([PAGE_TURN_THRESHOLD], one page at a time).
 * Reader pages never scroll (see [paginate]): a long point is laid out on several pages.
 * Taps are read on the pager itself (not by an overlay above it, which used to swallow every drag):
 * the left / right edge turns a page, the middle calls [onMiddleTap].
 */
@Composable
internal fun SwipePages(
    pager: PagerState,
    onMiddleTap: () -> Unit,
    modifier: Modifier = Modifier,
    horizontal: Boolean = true,
    content: @Composable (Int) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val edge = with(LocalDensity.current) { 72.dp.toPx() }
    val tapModifier = modifier.testTag("reader-pager").pointerInput(pager) {
        detectTapGestures { o ->
            when (tapZone(o.x, size.width, edge)) {
                -1 -> scope.launch { pager.animateScrollToPage((pager.currentPage - 1).coerceAtLeast(0)) }
                1 -> scope.launch { pager.animateScrollToPage((pager.currentPage + 1).coerceAtMost(pager.pageCount - 1)) }
                else -> onMiddleTap()
            }
        }
    }
    val fling = PagerDefaults.flingBehavior(
        state = pager,
        pagerSnapDistance = PagerSnapDistance.atMost(1),
        snapPositionalThreshold = PAGE_TURN_THRESHOLD,
    )
    if (horizontal) {
        HorizontalPager(state = pager, modifier = tapModifier, beyondViewportPageCount = 1, flingBehavior = fling) { i -> content(i) }
    } else {
        VerticalPager(state = pager, modifier = tapModifier, beyondViewportPageCount = 1, flingBehavior = fling) { i -> content(i) }
    }
}

/**
 * Calls [onPage] for every page turned to. When the text is laid out anew and [pages] really differ, the pager
 * goes to [samePlace] instead, so the reader stays where it was.
 *
 * Pages are compared by content, not by instance. The layout often runs again with the same result (the system bars
 * settle, the app returns to the screen), and a state does not take an equal value: compared by instance, such pages
 * looked new for ever and every turned page jumped back.
 */
@Composable
internal fun <T> PageTurns(pager: PagerState, pages: List<T>, samePlace: () -> Int, onPage: () -> Unit) {
    var laidOut by remember { mutableStateOf(pages) }
    LaunchedEffect(pager.currentPage, pages) {
        if (laidOut != pages) {
            laidOut = pages
            pager.scrollToPage(samePlace())
        } else {
            onPage()
        }
    }
}
