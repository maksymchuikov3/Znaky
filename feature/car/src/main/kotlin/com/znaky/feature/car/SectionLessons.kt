package com.znaky.feature.car

import androidx.compose.runtime.Immutable
import com.znaky.core.model.pluralForm

/** A finished animated lesson shown in «Будова». [topic] is set for the step-by-step ones of [carTopics]. */
@Immutable
internal data class SectionLesson(val id: String, val title: String, val meta: String, val topic: String? = null)

/** Lessons of «Будова» and the progress shared with «Огляд ТЗ» (preferences «overview_done»). */
@Immutable
internal class LessonShelf(private val byKind: Map<String, List<SectionLesson>>, val done: Set<String> = emptySet(), val last: String? = null) {
    fun of(kind: String): List<SectionLesson> = byKind[kind].orEmpty()

    /** The lesson opened last while it is not finished, otherwise the first one not finished yet. */
    fun next(kind: String): SectionLesson? = of(kind).filter { it.id !in done }.let { left -> left.firstOrNull { it.id == last } ?: left.firstOrNull() }
}

/** Marks a topic among the ids of «Огляд ТЗ» systems in the saved progress. */
internal fun topicLessonId(topic: String) = "topic:$topic"

private fun steps(n: Int) = "$n ${pluralForm(n, "крок", "кроки", "кроків")} · анімація"

/** Every lesson that is ready, by vehicle: the animated systems of «Огляд ТЗ» and the topics. */
internal fun lessonsByKind(book: OverviewBook): Map<String, List<SectionLesson>> = book.vehicles.associate { v ->
    val kind = anatomyKind(v.id)
    val systems = v.groups.flatMap { it.systems }.mapNotNull { s -> book.lessons[s.lesson]?.let { SectionLesson(s.id, s.title, steps(it.steps.size)) } }
    val topics = carTopics.values.filter { kind in it.kinds }.map { SectionLesson(topicLessonId(it.id), it.title, steps(it.steps.size), topic = it.id) }
    kind to systems + topics
}
