package com.znaky.core.domain.resume

import com.znaky.core.domain.repository.CourseRepository
import com.znaky.core.domain.repository.ProgressRepository
import com.znaky.core.domain.repository.QuestionRepository
import com.znaky.core.domain.repository.SettingsRepository
import com.znaky.core.model.PDR_BOOK
import com.znaky.core.model.Topic
import com.znaky.core.model.TopicProgress
import com.znaky.core.model.Vehicle
import com.znaky.core.model.numberedTitle
import com.znaky.core.model.sectionNumber
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map

/** What the main button of home opens in the chosen course. */
class ObserveResumeUseCase(
    private val settings: SettingsRepository,
    private val store: ResumeStore,
    private val courses: CourseRepository,
    private val progress: ProgressRepository,
    private val questions: QuestionRepository,
) {
    @OptIn(ExperimentalCoroutinesApi::class)
    operator fun invoke(): Flow<ResumeTarget> =
        settings.licenseCategory.map { it.vehicle }.distinctUntilChanged().flatMapLatest { vehicle ->
            if (vehicle == Vehicle.BOAT) courses.observeBoatCourse().map(::boatTarget)
            else combine(
                store.observeReading(vehicle),
                combine(store.observePractice(vehicle, sectionTest = true), store.observeTested(vehicle)) { test, tested -> test to tested },
                courses.observeLessons(vehicle),
                progress.observeTopicProgress(),
                questions.observeTopics(),
            ) { reading, (test, tested), lessons, answered, topics ->
                resumeTarget(
                    reading = reading,
                    test = test,
                    lessons = lessons,
                    tests = topics.byRoadSection(),
                    tested = tested + answered.goneThrough(topics),
                    answeredBefore = answered.any { it.answeredQuestions > 0 },
                    others = topics.otherTopics(),
                )
            }
        }

    /** What was finished with the test of [section] (or of a topic outside the sections) and what comes next. */
    suspend fun after(section: Int): AfterTest {
        val vehicle = settings.licenseCategory.first().vehicle
        val topics = questions.observeTopics().first()
        val lessons = courses.observeLessons(vehicle).first()
        val lesson = lessons.firstOrNull { it.book == PDR_BOOK && it.section == section }
        val title = lesson?.let { sectionTitle(it.book, it.section, it.title) } ?: topics.firstOrNull { it.sectionNumber == section }?.numberedTitle.orEmpty()
        val next = targetAfter(
            section = section,
            lessons = lessons,
            tests = topics.byRoadSection(),
            tested = store.observeTested(vehicle).first() + progress.observeTopicProgress().first().goneThrough(topics),
            others = topics.otherTopics(),
        )
        return AfterTest(title, next)
    }

    /** Topics outside the sections with every question answered, however it was opened. */
    private fun List<TopicProgress>.goneThrough(topics: List<Topic>): Set<Int> {
        val done = filter { it.totalQuestions > 0 && it.answeredQuestions >= it.totalQuestions }.map { it.topicId }.toSet()
        return topics.otherTopics().filter { it.id in done }.map { it.sectionNumber }.toSet()
    }
}

/** The finished section or topic and what comes after it. */
data class AfterTest(val title: String, val next: ResumeTarget)
