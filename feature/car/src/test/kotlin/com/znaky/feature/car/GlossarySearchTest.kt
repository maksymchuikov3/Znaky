package com.znaky.feature.car

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GlossarySearchTest {
    @Test
    fun oneWrongLetterStillFindsTheTerm() {
        assertTrue(nearPrefix("абсорбр", "абсорбер"))
        assertTrue(nearPrefix("клірес", "кліренс"))
        assertFalse(nearPrefix("кузов", "кліренс"))
        assertEquals("Кліренс", filterGlossary(GlossaryTerms, null, "кліренз").first().term)
        assertTrue(filterGlossary(GlossaryTerms, null, "абсорбр").any { it.term == "Абсорбер" })
    }

    @Test
    fun synonymMatchIsMarked() {
        val absorber = GlossaryTerms.first { it.term == "Абсорбер" }
        assertTrue(filterGlossary(GlossaryTerms, null, "адсорб").contains(absorber))
        assertTrue(matchedBySynonym(absorber, "адсорб"))
        assertFalse(matchedBySynonym(absorber, "абсорб"))
    }

    @Test
    fun relatedKeepsRuleReferencesWhole() {
        assertEquals(listOf("ПДР, розділ 14"), relatedItems("ПДР, розділ 14"))
        assertEquals(listOf("Система уловлювання парів бензину", "Бампер"), relatedItems("Система уловлювання парів бензину, Бампер"))
        assertTrue(relatedItems(null).isEmpty())
    }

    @Test
    fun numberedMeaningsBecomeAList() {
        val (lead, items) = splitMeanings(GlossaryTerms.first { it.term == "Абсорбер" }.text)
        assertEquals("Має два значення.", lead)
        assertEquals(2, items.size)
        assertTrue(items[0].startsWith("Ємність із вугіллям"))
        assertEquals("Звичайний текст.", splitMeanings("Звичайний текст.").first)
    }

    @Test
    fun referenceTextsDoNotAddressTheReader() {
        val you = Regex("""\b(тисни|не відпускай|гальмуй|кермуй|їдь|дивись|перевір|проїдеш|пам[’']ятайте|вашого|ваше|ви|ти)\b""", RegexOption.IGNORE_CASE)
        GlossaryTerms.filterNot { it.official }.forEach { assertFalse(it.term, you.containsMatchIn(it.text)) }
    }

    @Test
    fun firstWaveIllustratesMoreThanHalfOfTheRulesTerms() {
        val official = GlossaryTerms.filter { it.official }
        assertTrue(official.count { it.picture != null } * 2 > official.size)
    }

    @Test
    fun matchSummaryCountsHowEachTermWasFound() {
        val r = filterGlossary(GlossaryTerms, null, "адсо")
        assertTrue(matchSummary(r, "адсо").contains("за синонімом"))
        assertEquals("", matchSummary(emptyList(), "x"))
    }

    @Test
    fun everyChapterHasPicturesAsInTheMockupPlan() {
        // Plan from the variant A mockup: ≈265 of 593 terms illustrated, every chapter has its own pictures.
        assertTrue(GlossaryTerms.count { it.picture != null } >= 250)
        TermCategory.entries.forEach { ch -> assertTrue(ch.name, GlossaryTerms.any { it.category == ch && it.picture != null }) }
    }

    @Test
    fun shelvesSplitAllTermsAndKeepMotoAndBoatApart() {
        val sizes = GlossaryShelf.entries.map { shelfTerms(GlossaryTerms, it).size }
        assertEquals(GlossaryTerms.size, sizes.sum())
        assertTrue(shelfTerms(GlossaryTerms, GlossaryShelf.MOTO).all { it.category == TermCategory.MOTO })
        assertTrue(shelfTerms(GlossaryTerms, GlossaryShelf.BOAT).all { it.category == TermCategory.WATER })
        assertFalse(TermCategory.MOTO in CarChapters || TermCategory.WATER in CarChapters)
    }

    @Test
    fun glossaryOpensOnTheShelfOfTheLicence() {
        assertEquals(GlossaryShelf.BOAT, shelfFor(com.znaky.core.model.Vehicle.BOAT))
        assertEquals(GlossaryShelf.MOTO, shelfFor(com.znaky.core.model.Vehicle.MOTO))
        assertEquals(GlossaryShelf.CAR, shelfFor(com.znaky.core.model.Vehicle.CAR))
    }
}
