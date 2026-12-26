package com.znaky.core.model

/**
 * The kind of vehicle the learner studies for: a separate entity with everything that is its own
 * (names, what the study flow includes). What the kinds share, such as the road rules for cars and
 * motorcycles, is used by every kind it applies to.
 */
enum class Vehicle(
    /** Short name on tabs and chips. */
    val label: String,
    /** Full name. */
    val title: String,
    /** What the course prepares for, in words: shown under the name. */
    val categories: String,
    /** The category the kind selects when the learner picks it. */
    val category: LicenseCategory,
    /** Studies the road rules (ПДР) and the road signs; boats study the rules of navigation instead. */
    val roadRules: Boolean,
    /** «Ситуації в 3D» are road situations. */
    val situations3D: Boolean,
    /** What the final exam is. */
    val examNote: String,
) {
    CAR("Авто", "Автомобіль", "Категорія B", LicenseCategory.B, roadRules = true, situations3D = true, examNote = "Іспит у ТСЦ: 20 питань, 20 хвилин, до 2 помилок"),
    MOTO("Мото", "Мотоцикл", "Категорії A і A1", LicenseCategory.A, roadRules = true, situations3D = true, examNote = "Іспит у ТСЦ: 20 питань, 20 хвилин, до 2 помилок"),
    BOAT("Човен", "Човен", "Маломірні судна", LicenseCategory.BOAT, roadRules = false, situations3D = false, examNote = "Іспит на судноводія: кваліфікаційна комісія, з 18 років"),
    ;

    /** Marks what is kept for this kind of vehicle in storage: every course has its own progress. */
    val key: String get() = name.lowercase()

    /**
     * The storage key of the reading progress in a [book] of rules. Cars and motorcycles study the same ПДР,
     * so the motorcycle course keeps its own copy; the skipper books belong to one course anyway.
     */
    fun readingKey(book: String): String = if (this == MOTO && book == PDR_BOOK) "$key:$book" else book
}

/** The road rules among the books of rules. */
const val PDR_BOOK = "pdr"
