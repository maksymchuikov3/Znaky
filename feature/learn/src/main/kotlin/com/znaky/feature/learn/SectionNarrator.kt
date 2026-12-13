package com.znaky.feature.learn

import androidx.compose.runtime.Composable
import com.znaky.core.designsystem.component.Narrator
import com.znaky.core.designsystem.component.rememberNarrator

/** The reader's narrator: the shared uk-UA [Narrator]. */
internal typealias SectionNarrator = Narrator

@Composable
internal fun rememberSectionNarrator(): SectionNarrator = rememberNarrator()

/** The text of a section as speakable lines: title, then every point with its number. */
internal fun PdrSection.spokenLines(): List<String> = buildList {
    add("Розділ $n. $title.")
    intro.forEach { if (it.text.isNotBlank()) add(it.text) }
    points.forEach { p ->
        if (p.excluded) return@forEach
        p.heading?.let { add(it) }
        if (!p.note) add("Пункт ${p.n}.")
        p.blocks.forEach { if (it.text.isNotBlank()) add(it.text) }
    }
}

/** One point as speakable lines. */
internal fun PdrPoint.spokenLines(): List<String> = buildList {
    heading?.let { add(it) }
    if (!note) add("Пункт $n.")
    blocks.forEach { if (it.text.isNotBlank()) add(it.text) }
}
