package com.znaky.core.model

import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** An official document the content is taken from. */
data class OfficialSource(
    val name: String,
    /** «№ 225»; null when the name already has it. */
    val number: String?,
    /** Date of the document, not of our check. */
    val date: LocalDate,
    /** Number and date of the latest change of the document, if it has any. */
    val change: String?,
    val changeDate: LocalDate?,
    /** Day the official site was last looked at for anything newer; null when it is not known. */
    val checked: LocalDate?,
    val url: String,
) {
    val title: String get() = listOfNotNull(name, number).joinToString(" ")

    /** The check is so old that something newer may be in force. */
    fun isStale(today: LocalDate): Boolean = checked != null && ChronoUnit.DAYS.between(checked, today) > STALE_DAYS

    private companion object {
        const val STALE_DAYS = 90
    }
}

/** What the installed question bank and texts are based on. */
data class ContentSources(
    val version: Int,
    /** Questions of the ГСЦ МВС bank, without the ones for skippers. */
    val questions: Int,
    val questionsByCategory: Map<LicenseCategory, Int>,
    val bank: OfficialSource,
    val rules: OfficialSource,
    /** Other documents quoted in explanations. */
    val documents: List<OfficialSource>,
    /** Texts of the boat course. */
    val boat: List<OfficialSource>,
)

/** «29.10.2025» */
fun LocalDate.dotted(): String = "${dayOfMonth.toString().padStart(2, '0')}.${monthValue.toString().padStart(2, '0')}.$year"
