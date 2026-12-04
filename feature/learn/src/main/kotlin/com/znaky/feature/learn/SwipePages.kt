package com.znaky.feature.learn

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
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
 * Reader pages that change with a vertical swipe on the whole screen: up = next point, down = previous.
 * A page whose content scrolls first scrolls to its end (nested scroll), then the swipe moves the pager.
 * Taps are read on the pager itself (not by an overlay above it, which used to swallow every drag):
 * the left / right edge turns a page, the middle calls [onMiddleTap].
 */
@Composable
internal fun SwipePages(
    pager: PagerState,
    onMiddleTap: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable (Int) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val edge = with(LocalDensity.current) { 72.dp.toPx() }
    VerticalPager(
        state = pager,
        modifier = modifier.testTag("reader-pager").pointerInput(pager) {
            detectTapGestures { o ->
                when (tapZone(o.x, size.width, edge)) {
                    -1 -> scope.launch { pager.animateScrollToPage((pager.currentPage - 1).coerceAtLeast(0)) }
                    1 -> scope.launch { pager.animateScrollToPage((pager.currentPage + 1).coerceAtMost(pager.pageCount - 1)) }
                    else -> onMiddleTap()
                }
            }
        },
        beyondViewportPageCount = 1,
    ) { i -> content(i) }
}
