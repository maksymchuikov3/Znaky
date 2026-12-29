package com.znaky.feature.learn

import com.znaky.core.domain.resume.ReadingPlace

internal fun PdrSection.placeOf(book: String, index: Int, finished: Boolean): ReadingPlace {
    val p = points.getOrNull(index)
    return ReadingPlace(
        book = book, section = n, point = p?.n.orEmpty(), label = p?.takeIf { !it.note }?.label.orEmpty(),
        index = index, asBook = true, finished = finished, savedAtMillis = System.currentTimeMillis(),
    )
}
