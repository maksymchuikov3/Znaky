package com.znaky.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.znaky.core.designsystem.theme.ZnakyTheme

/**
 * A thin line under a horizontally scrolling strip of chips: the short bar shows how much of the
 * strip is visible and where you are in it, so it is clear that the row can be swiped.
 * Use it under every such strip in the app. It hides itself when everything fits.
 */
@Composable
fun ScrollTrack(state: LazyListState, modifier: Modifier = Modifier) {
    val c = ZnakyTheme.colors
    val metrics by remember(state) {
        derivedStateOf {
            val info = state.layoutInfo
            val total = info.totalItemsCount
            val visible = info.visibleItemsInfo
            if (total == 0 || visible.isEmpty() || visible.size >= total && visible.last().offset + visible.last().size <= info.viewportEndOffset) {
                null
            } else {
                val first = visible.first()
                val frac = (first.index + (-first.offset).toFloat() / first.size.coerceAtLeast(1)) / (total - visible.size).coerceAtLeast(1)
                visible.size.toFloat() / total to frac.coerceIn(0f, 1f)
            }
        }
    }
    val m = metrics ?: return
    val thumb = m.first.coerceIn(0.18f, 0.9f)
    Box(
        modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp).height(3.dp).clip(CircleShape).background(c.separator),
    ) {
        Box(
            Modifier
                .fillMaxWidth(thumb)
                .height(3.dp)
                .align(BiasAlignment(horizontalBias = -1f + 2f * m.second, verticalBias = 0f))
                .clip(CircleShape)
                .background(androidx.compose.ui.graphics.Color(0xFF8E8E8E)),
        )
    }
}
