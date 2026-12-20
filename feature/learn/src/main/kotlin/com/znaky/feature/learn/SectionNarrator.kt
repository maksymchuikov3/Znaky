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

/**
 * The reader's pages from [from] to the end as speakable lines, each marked with its page so the reader can turn
 * pages after the voice. Only the text on the pages is read (word for word); «§ 1.2» is read as «Пункт 1.2.».
 * From the first page the section's intro is read too, as before.
 */
internal fun spokenPages(section: PdrSection, pages: List<ReaderPage>, from: Int): List<Pair<Int, String>> = buildList {
    if (from <= 0) section.intro.forEach { if (it.text.isNotBlank()) add(0 to it.text) }
    for (i in from.coerceAtLeast(0)..pages.lastIndex) {
        pages[i].pieces.forEach { p ->
            if (p is Piece.Txt) add(i to if (p.kind == TextKind.Rule) (if (p.text.startsWith("§ ")) "Пункт ${p.text.removePrefix("§ ")}." else "${p.text}.") else p.text)
        }
    }
}
