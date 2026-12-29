package com.znaky.core.domain.resume

import com.znaky.core.domain.exam.ExamRules
import com.znaky.core.model.PDR_BOOK
import com.znaky.core.model.Vehicle
import com.znaky.core.model.numberedTitle

/** The button names what it does (Maks, 2026-12-29); the line under it, [whatOpens], says where. */
val ResumeTarget.action: String
    get() = when (this) {
        is ResumeTarget.Start -> "Почати навчання"
        is ResumeTarget.Reading -> "Продовжити навчання"
        is ResumeTarget.SectionTest -> if (practice != null) "Продовжити вправу" else "Закріпити тему"
        // Questions answered before any reading: the first section is a start, not a next topic.
        is ResumeTarget.NextLesson -> if (lesson.section == 1) "Почати навчання" else "Наступна тема"
        is ResumeTarget.OtherTopic -> if (practice != null) "Продовжити вправу" else "Опрацювати інші теми"
        is ResumeTarget.BoatLesson -> if (courseDone) "Повторити курс" else if (started) "Продовжити навчання" else "Почати навчання"
        ResumeTarget.Extra -> "Пройти пробний іспит"
    }

/** The same after a finished test, where every topic is simply the next one. */
val ResumeTarget.nextAction: String
    get() = if (this is ResumeTarget.NextLesson || this is ResumeTarget.OtherTopic) "Наступна тема" else action

/** «Розділ 16. Проїзд перехресть»: the section, topic or lesson that opens. */
fun ResumeTarget.whatOpens(vehicle: Vehicle): String = when (this) {
    is ResumeTarget.Start -> lesson?.let { sectionTitle(it.book, it.section, it.title) } ?: if (vehicle.roadRules) "Правила дорожнього руху" else "Правила плавання"
    is ResumeTarget.Reading -> sectionTitle(place.book, place.section, title)
    is ResumeTarget.SectionTest -> sectionTitle(lesson.book, lesson.section, lesson.title)
    is ResumeTarget.NextLesson -> sectionTitle(lesson.book, lesson.section, lesson.title)
    is ResumeTarget.OtherTopic -> topic.numberedTitle
    is ResumeTarget.BoatLesson -> if (courseDone) "Пройдено $total з $total уроків" else "Урок $number. $title"
    ResumeTarget.Extra -> ExamRules.Default.let { "${it.questionCount} питань, ${it.durationSeconds / 60} хвилин" }
}

fun sectionTitle(book: String, section: Int, title: String) = if (book == PDR_BOOK) "Розділ $section. $title" else title
