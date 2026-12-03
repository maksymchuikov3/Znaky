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
    /** The category the kind selects when the learner picks it. */
    val category: LicenseCategory,
    /** Studies the road rules (ПДР) and the road signs; boats study the rules of navigation instead. */
    val roadRules: Boolean,
    /** «Ситуації в 3D» are road situations. */
    val situations3D: Boolean,
    /** What the final exam is. */
    val examNote: String,
) {
    CAR("Авто", "Автомобіль", LicenseCategory.B, roadRules = true, situations3D = true, examNote = "Іспит у ТСЦ: 20 питань, 20 хвилин, до 2 помилок"),
    MOTO("Мото", "Мотоцикл і мопед", LicenseCategory.A, roadRules = true, situations3D = true, examNote = "Іспит у ТСЦ: 20 питань, 20 хвилин, до 2 помилок"),
    BOAT("Човен", "Маломірне судно", LicenseCategory.BOAT, roadRules = false, situations3D = false, examNote = "Іспит на судноводія: кваліфікаційна комісія, з 18 років"),
}
