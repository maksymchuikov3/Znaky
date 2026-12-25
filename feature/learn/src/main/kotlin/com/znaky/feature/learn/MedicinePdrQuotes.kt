package com.znaky.feature.learn

import androidx.annotation.DrawableRes

/**
 * Points of the Rules (ПДР) that bear on first aid after a crash. Only the number is kept here:
 * the text comes word for word from assets/pdr/pdr.json, the whole point from its first word.
 * [highlight] marks the sub-item that speaks about first aid (it is only tinted, never cut).
 */
internal data class PdrQuote(val point: String, val title: String, val highlight: String? = null)

internal val MedicinePdrQuotes = listOf(
    PdrQuote("2.10", "Обов’язки водія у разі ДТП"),
    PdrQuote("9.10", "Знак аварійної зупинки"),
    PdrQuote("31.4.7", "Аптечка, підпункт «є»", highlight = "медична аптечка"),
)

/** 3D picture of a chapter (res/drawable-nodpi/med_<art>_light|dark.webp). */
@DrawableRes
internal fun medicineArt(art: String, dark: Boolean): Int = when (art) {
    "scene" -> if (dark) R.drawable.med_scene_dark else R.drawable.med_scene_light
    "call" -> if (dark) R.drawable.med_call_dark else R.drawable.med_call_light
    "breath" -> if (dark) R.drawable.med_breath_dark else R.drawable.med_breath_light
    "cpr" -> if (dark) R.drawable.med_cpr_dark else R.drawable.med_cpr_light
    "pressure" -> if (dark) R.drawable.med_pressure_dark else R.drawable.med_pressure_light
    "tourniquet" -> if (dark) R.drawable.med_tourniquet_dark else R.drawable.med_tourniquet_light
    "recovery" -> if (dark) R.drawable.med_recovery_dark else R.drawable.med_recovery_light
    "spine" -> if (dark) R.drawable.med_spine_dark else R.drawable.med_spine_light
    "helmet" -> if (dark) R.drawable.med_helmet_dark else R.drawable.med_helmet_light
    "burn" -> if (dark) R.drawable.med_burn_dark else R.drawable.med_burn_light
    "blanket" -> if (dark) R.drawable.med_blanket_dark else R.drawable.med_blanket_light
    else -> if (dark) R.drawable.med_kit_dark else R.drawable.med_kit_light
}
