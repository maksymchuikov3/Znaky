package com.znaky.core.data.content

import com.znaky.core.model.ContentSources
import com.znaky.core.model.LicenseCategory
import com.znaky.core.model.OfficialSource
import java.time.LocalDate

/** Everything «Про базу питань» says comes from the pack inside the installed app. */
fun ContentPack.toSources(): ContentSources? = sources?.let { s ->
    ContentSources(
        version = version,
        // The questions for skippers are not from the bank of the service centres.
        questions = questions.count { it.categories != listOf(LicenseCategory.BOAT.name) },
        questionsByCategory = questions.flatMap { it.categories }.groupingBy { it }.eachCount().mapKeys { LicenseCategory.valueOf(it.key) },
        bank = s.bank.toModel(),
        rules = s.rules.toModel(),
        documents = s.documents.map { it.toModel() },
        boat = s.boat.map { it.toModel() },
    )
}

private fun SourceDto.toModel() = OfficialSource(
    name = name,
    number = number,
    date = LocalDate.parse(date),
    change = change,
    changeDate = changeDate?.let(LocalDate::parse),
    checked = checked?.let(LocalDate::parse),
    url = url,
)
