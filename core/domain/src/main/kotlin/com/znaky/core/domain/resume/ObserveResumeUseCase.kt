package com.znaky.core.domain.resume

import com.znaky.core.domain.repository.CourseRepository
import com.znaky.core.domain.repository.ProgressRepository
import com.znaky.core.domain.repository.QuestionRepository
import com.znaky.core.domain.repository.SettingsRepository
import com.znaky.core.model.Vehicle
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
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
                    tested = tested,
                    answeredBefore = answered.any { it.answeredQuestions > 0 },
                )
            }
        }
}
