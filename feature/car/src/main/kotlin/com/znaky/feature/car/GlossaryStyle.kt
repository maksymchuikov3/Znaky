package com.znaky.feature.car

import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.znaky.core.designsystem.R as DsR

/** Short name, colour and icon of a glossary chapter, for chips, term rows and the games. */
internal class ChapterStyle(val short: String, val hue: Color, @DrawableRes val icon: Int) {
    fun soft(dark: Boolean): Color = softOf(hue, dark)

    fun ink(dark: Boolean): Color = inkOf(hue, dark)
}

/** Very light pastel of [hue] for tiles and icon circles; a muted one in the dark theme. */
internal fun softOf(hue: Color, dark: Boolean): Color = if (dark) lerp(Color(0xFF242530), hue, 0.24f) else lerp(Color.White, hue, 0.13f)

/** [hue] for text and icons, a little lighter on dark backgrounds. */
internal fun inkOf(hue: Color, dark: Boolean): Color = if (dark) lerp(hue, Color.White, 0.28f) else hue

internal val TermCategory.style: ChapterStyle
    get() = when (this) {
        TermCategory.PDR -> ChapterStyle("ПДР 1.10", Color(0xFF5B7BC0), DsR.drawable.ph_book_open_text)
        TermCategory.RULES -> ChapterStyle("Інше з ПДР", Color(0xFF8B6FD6), DsR.drawable.ph_traffic_signal)
        TermCategory.BODY -> ChapterStyle("Кузов", Color(0xFFEE6B5B), DsR.drawable.ph_car_profile)
        TermCategory.ENGINE -> ChapterStyle("Двигун", Color(0xFFE5793D), DsR.drawable.ph_engine)
        TermCategory.TRANSMISSION -> ChapterStyle("Трансмісія", Color(0xFFC98E12), DsR.drawable.ph_gear_six)
        TermCategory.CHASSIS -> ChapterStyle("Ходова", Color(0xFF3FA08A), DsR.drawable.ph_tire)
        TermCategory.SAFETY -> ChapterStyle("Безпека", Color(0xFFE0566A), DsR.drawable.ph_shield_check)
        TermCategory.ELECTRICS -> ChapterStyle("Електрика", Color(0xFF22A3A3), DsR.drawable.ph_car_battery)
        TermCategory.ELECTRIC -> ChapterStyle("Електро", Color(0xFF4DB384), DsR.drawable.ph_lightning)
        TermCategory.SERVICE -> ChapterStyle("ТО і купівля", Color(0xFF7A8597), DsR.drawable.ph_wrench)
        TermCategory.MOTO -> ChapterStyle("Мото", Color(0xFF4F7FD6), DsR.drawable.ph_motorcycle)
        TermCategory.WATER -> ChapterStyle("Човен", Color(0xFF2E9BD6), DsR.drawable.ph_anchor)
    }

/** Accent of the glossary itself (the «all chapters» chip, the games). */
internal val GlossaryAccent = Color(0xFF6D7FD8)

/** Icon and colour of a glossary shelf, the same as the Авто / Мото / Човен switch on home. */
internal class ShelfLook(val hue: Color, @DrawableRes val icon: Int)

internal val GlossaryShelf.look: ShelfLook
    get() = when (this) {
        GlossaryShelf.CAR -> ShelfLook(Color(0xFFEE6B5B), DsR.drawable.ph_car_profile)
        GlossaryShelf.MOTO -> ShelfLook(Color(0xFF4F7FD6), DsR.drawable.ph_motorcycle)
        GlossaryShelf.BOAT -> ShelfLook(Color(0xFFE5793D), DsR.drawable.ph_boat)
    }
