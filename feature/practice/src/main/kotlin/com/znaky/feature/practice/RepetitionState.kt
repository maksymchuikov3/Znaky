package com.znaky.feature.practice

import com.znaky.core.domain.repository.LessonProgress
import com.znaky.core.model.LicenseCategory
import com.znaky.core.model.ReviewCard
import com.znaky.core.model.pluralForm
import com.znaky.core.model.questionsCount
import java.time.LocalDate

private val MonthsGen = listOf("січня", "лютого", "березня", "квітня", "травня", "червня", "липня", "серпня", "вересня", "жовтня", "листопада", "грудня")
internal val WeekdaysShort = listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Нд")

/** Questions of a short session. */
internal const val SHORT_REVIEW = 5

/** Questions to repeat on one day. */
data class DayLoad(val date: LocalDate, val questions: Int)

/** A topic with questions to repeat today. */
data class DueTopic(val id: String, val label: String, val questions: Int)

data class RepetitionState(
    val today: LocalDate,
    val category: LicenseCategory,
    val due: Int,
    /** Of [due], questions whose latest answer was wrong. */
    val dueMistakes: Int,
    val minutes: Int,
    /** Today and the next six days. */
    val week: List<DayLoad>,
    /** The nearest day after today with questions to repeat. */
    val next: DayLoad?,
    val mistakes: Int,
    val topics: List<DueTopic>,
    /** Nothing has been answered in the course yet. */
    val isNew: Boolean,
    val lessons: LessonProgress? = null,
) {
    /** The skipper course has lessons instead of questions. */
    val lessonsOnly: Boolean get() = category.isWater && isNew

    /** «Спершу 8 помилок · ≈ 12 хв». */
    val dueDetail: String
        get() = listOfNotNull(
            when (dueMistakes) {
                0 -> null
                due -> "Робота над помилками"
                else -> "Спершу $dueMistakes ${mistakesWord(dueMistakes)}"
            },
            "≈ $minutes хв",
        ).joinToString(" · ")

    /** «Наступне повторення — завтра, 9 питань». */
    val nextDetail: String?
        get() = next?.let { "Наступне повторення — ${dayName(it.date, today)}, ${questionsCount(it.questions)}" }
}

internal fun mistakesWord(n: Int): String = pluralForm(n, "помилка", "помилки", "помилок")

/** «завтра» or «5 січня». */
internal fun dayName(date: LocalDate, today: LocalDate): String = when (date) {
    today -> "сьогодні"
    today.plusDays(1) -> "завтра"
    else -> "${date.dayOfMonth} ${MonthsGen[date.monthValue - 1]}"
}

/** Counts the queue: everything overdue belongs to today. [dueTopics]: the topic of every question due today. */
internal fun repetitionState(
    today: LocalDate,
    category: LicenseCategory,
    cards: List<ReviewCard>,
    dueTopics: List<Pair<String, String>>,
    mistakes: Int,
    secondsPerQuestion: Int,
    lessons: LessonProgress? = null,
): RepetitionState {
    val day = today.toEpochDay()
    val byDay = cards.groupingBy { maxOf(it.dueEpochDay, day) }.eachCount()
    val due = byDay[day] ?: 0
    return RepetitionState(
        today = today,
        category = category,
        due = due,
        dueMistakes = cards.count { it.dueEpochDay <= day && it.box == ReviewCard.MIN_BOX },
        minutes = (due * secondsPerQuestion + 59) / 60,
        week = (0L..6L).map { DayLoad(today.plusDays(it), byDay[day + it] ?: 0) },
        next = byDay.keys.filter { it > day }.minOrNull()?.let { DayLoad(LocalDate.ofEpochDay(it), byDay.getValue(it)) },
        mistakes = mistakes,
        topics = dueTopics.groupingBy { it }.eachCount().map { (topic, n) -> DueTopic(topic.first, topic.second, n) }.sortedByDescending { it.questions },
        isNew = cards.isEmpty(),
        lessons = lessons,
    )
}

/** Why the question is asked again. */
internal enum class ReviewReason { MISTAKE, PLANNED, CHECK }

internal fun reviewReason(card: ReviewCard?): ReviewReason? = when (card?.box) {
    null -> null
    ReviewCard.MIN_BOX -> ReviewReason.MISTAKE
    ReviewCard.MAX_BOX -> ReviewReason.CHECK
    else -> ReviewReason.PLANNED
}

/** «Сьогодні», «Завтра» or «Через 3 дні». */
internal fun nextReviewLabel(dueEpochDay: Long, todayEpochDay: Long): String {
    val days = (dueEpochDay - todayEpochDay).toInt()
    return when {
        days <= 0 -> "Сьогодні"
        days == 1 -> "Завтра"
        else -> "Через $days ${daysWord(days)}"
    }
}
