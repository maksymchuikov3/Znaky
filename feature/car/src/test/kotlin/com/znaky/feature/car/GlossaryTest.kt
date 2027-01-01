package com.znaky.feature.car

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GlossaryTest {
    @Test
    fun everyChapterHasTermsAndNumbersAreInOrder() {
        TermCategory.entries.forEachIndexed { i, ch ->
            assertEquals(i + 1, ch.number)
            assertTrue("${ch.name} is empty", GlossaryTerms.any { it.category == ch })
        }
    }

    @Test
    fun chapterOneHasAllRulesTerms() {
        // ПДР п. 1.10 (edition of 07.10.2026) defines 92 terms; chapter 1 quotes each word for word.
        assertEquals(92, GlossaryTerms.count { it.category == TermCategory.PDR })
        assertTrue(GlossaryTerms.first { it.term == "Узбіччя" }.text.startsWith("виділений конструктивно або суцільною лінією"))
        assertTrue(GlossaryTerms.filter { it.official }.all { it.source.startsWith("ПДР") || it.source.startsWith("ПСВВШУ") || it.source.startsWith("Типова форма") })
        assertTrue(GlossaryTerms.filterNot { it.official }.all { it.source.startsWith("Довідка застосунку") })
    }

    @Test
    fun termsAreUniqueAndFilledIn() {
        val names = GlossaryTerms.map { it.term.lowercase() }
        assertEquals(names.size, names.toSet().size)
        GlossaryTerms.forEach {
            assertTrue(it.term, it.text.length > 10)
            assertTrue(it.term, it.source.isNotBlank())
        }
    }

    @Test
    fun boatTermsQuoteTheShippingRules() {
        // ПСВВШУ п. 1.1 defines 28 terms; all of them are in the «Мале судно» chapter word for word.
        assertEquals(28, GlossaryTerms.count { it.source == "ПСВВШУ п. 1.1" })
        assertTrue(GlossaryTerms.filter { it.source.startsWith("ПСВВШУ") }.all { it.category == TermCategory.WATER && it.official })
        assertTrue(GlossaryTerms.first { it.term == "Мале судно" }.text.startsWith("будь-яке судно, крім судна риболовного"))
        assertEquals("Гідроцикл", GlossaryTerms.first { it.term == "Водний мотоцикл" }.synonyms)
        // Every official boat term has its own picture, like the rest of the glossary.
        assertTrue(GlossaryTerms.filter { it.source.startsWith("ПСВВШУ") || it.source.startsWith("Типова форма") }.all { it.picture != null })
        // The water «Обгін» is a different notion from the ПДР one and keeps its own name.
        assertEquals(TermCategory.WATER, GlossaryTerms.first { it.term == "Обгін (судноплавство)" }.category)
    }

    @Test
    fun searchFindsByNameSynonymAndText() {
        assertEquals("Обгін", filterGlossary(GlossaryTerms, null, "обгін").first().term)
        assertTrue(filterGlossary(GlossaryTerms, null, "ДВЗ").any { it.term == "Двигун внутрішнього згоряння" })
        assertTrue(filterGlossary(GlossaryTerms, TermCategory.WATER, "автомагістраль").isEmpty())
    }

    @Test
    fun termsCountDeclinesInUkrainian() {
        assertEquals("1 термін", termsCount(1))
        assertEquals("3 терміни", termsCount(3))
        assertEquals("11 термінів", termsCount(11))
        assertEquals("415 термінів", termsCount(415))
    }

    @Test
    fun picturesAreNumberedAndWordOfTheDayHasOne() {
        val withPictures = GlossaryTerms.filter { it.picture != null }
        assertTrue(withPictures.size >= 40)
        assertEquals((1..withPictures.size).toList(), withPictures.map { GlossaryPictureNumbers.getValue(it.term) })
        (0L..60L).forEach { assertTrue(wordOfTheDay(it).picture != null) }
        assertEquals(wordOfTheDay(-3), wordOfTheDay(-3L + withPictures.size))
    }

    @Test
    fun movingPicturesBelongToTermsAndAreInTheBundle() {
        val bundle = java.io.File("src/main/assets/glossary3d/scenes.js").readText()
        GlossaryScenes.keys.forEach { id ->
            assertTrue(id, GlossaryTerms.any { it.picture == id })
            assertTrue("$id: run web3d/glossary/build.sh", Regex("\\b$id\\b").containsMatchIn(bundle))
            assertTrue(id, listOf("L", "D").all { java.io.File("src/main/assets/glossary/${id}_$it.webp").exists() })
        }
    }

    @Test
    fun searchFindsAbbreviations() {
        assertTrue(filterGlossary(GlossaryTerms, null, "GDI").any { it.term == "Безпосереднє впорскування" })
        assertTrue(filterGlossary(GlossaryTerms, null, "акселератор").any { it.term == "Педаль газу" })
    }

    @Test
    fun quizHidesTheAnswerInItsClue() {
        assertEquals("… з виїздом на смугу зустрічного руху.", maskTerm("Обгін з виїздом на смугу зустрічного руху.", "Обгін"))
        val clue = maskTerm("Перехрестя — місце, де дороги перетинаються. На перехрестях діють правила.", "Перехрестя")
        assertTrue(clue, !clue.contains("ерехрест", ignoreCase = true))
    }

    @Test
    fun quizRoundsHaveFourDistinctOptionsWithTheAnswer() {
        val rounds = buildQuiz(null, random = kotlin.random.Random(7))
        assertEquals(QUIZ_ROUNDS, rounds.size)
        rounds.forEach { r ->
            assertEquals(4, r.options.toSet().size)
            assertTrue(r.answer.term in r.options)
        }
        assertTrue(buildQuiz(TermCategory.WATER, random = kotlin.random.Random(1)).all { it.answer.category == TermCategory.WATER })
    }
}
