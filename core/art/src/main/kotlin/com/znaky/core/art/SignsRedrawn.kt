package com.znaky.core.art

/*
 * The one sign with neither an official vector nor a picture in the annex of the Rules, redrawn
 * after the official МВС theory course (pdr.infotech.gov.ua/theory/road-signs). Every other sign
 * comes from [OfficialSigns]: tools/signs/convert.py (ДСТУ 4100) and tools/signs/pdr_annex.py
 * (Додаток 1 до ПДР). This entry replaces the older hand-drawn version of the same code.
 */

private fun ArtCanvas.pram() {
    // Pram, hood on the right, handle to the right.
    svgFill("M-16 -4 L12 -4 Q12 8 -2 8 Q-16 8 -16 -4 Z", S_BLACK)
    svgFill("M-2 -6 L-2 -22 Q12 -22 14 -6 Z", S_BLACK)
    poly(S_BLACK, 2.4f, 12f, -4f, 16f, -18f, 22f, -18f)
    listOf(-10f, 6f).forEach { circle(it, 14f, 4.6f, fill(S_BLACK)); circle(it, 14f, 2.2f, fill(S_WHITE)) }
}

internal val redrawnSigns: Map<String, SignArt> = linkedMapOf(
    "7.30" to { plate { at(50f, 50f, 1.15f) { pram() } } },
)
