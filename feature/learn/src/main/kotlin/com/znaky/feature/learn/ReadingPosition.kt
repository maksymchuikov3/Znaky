package com.znaky.feature.learn

import androidx.compose.foundation.lazy.LazyListState
import com.znaky.core.domain.resume.ReadingPlace

/** The point a saved place refers to: [at] when it still has the same number, otherwise the first one with it; -1 when it is gone. */
internal fun PdrSection.findPoint(point: String, at: Int): Int = when {
    points.getOrNull(at)?.n == point -> at
    point.isEmpty() -> -1
    else -> points.indexOfFirst { it.n == point }
}

internal fun PdrSection.placeOf(book: String, index: Int, asBook: Boolean, finished: Boolean): ReadingPlace {
    val p = points.getOrNull(index)
    return ReadingPlace(
        book = book, section = n, point = p?.n.orEmpty(), label = p?.takeIf { !it.note }?.label.orEmpty(),
        index = index, asBook = asBook, finished = finished, savedAtMillis = System.currentTimeMillis(),
    )
}

/** The point at [index], or the nearest one after it (before it at the end) that «Як книга» shows; -1 when there is none. */
internal fun PdrSection.readableFrom(index: Int): Int {
    val from = index.coerceAtLeast(0)
    return (from..points.lastIndex).firstOrNull { points[it].isRead() } ?: points.indexOfLast { it.isRead() }
}

/** Row of every point in the list of the section page: the top bar, title and mode switch come first, then the optional cards. */
internal fun PdrSection.pointRows(book: String): List<Int> {
    var row = 3
    if (n == 12 && book == PdrText.PDR) row++
    if (intro.isNotEmpty()) row++
    return points.map { p ->
        if (p.heading != null) row++
        row++
    }
}

/** The point being read on the section page: the first one that starts on the screen, or the long one that fills it. */
internal fun LazyListState.pointOnScreen(rows: List<Int>): Int {
    val visible = layoutInfo.visibleItemsInfo.filter { it.index in rows }
    val first = visible.firstOrNull { it.offset >= -8 } ?: visible.lastOrNull() ?: return -1
    val before = visible.lastOrNull { it.index < first.index }
    val point = if (before != null && first.offset > layoutInfo.viewportSize.height / 2) before else first
    return rows.indexOf(point.index)
}
