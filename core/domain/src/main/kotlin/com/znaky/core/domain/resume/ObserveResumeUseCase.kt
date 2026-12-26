package com.znaky.core.domain.resume

import com.znaky.core.domain.plan.ObserveStudyDayUseCase
import com.znaky.core.domain.repository.CourseRepository
import com.znaky.core.domain.repository.ProgressRepository
import com.znaky.core.domain.repository.SettingsRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map

/** What «Продовжити навчання» opens in the chosen course. */
class ObserveResumeUseCase(
    private val settings: SettingsRepository,
    private val store: ResumeStore,
    private val courses: CourseRepository,
    private val progress: ProgressRepository,
    private val studyDay: ObserveStudyDayUseCase,
) {
    @OptIn(ExperimentalCoroutinesApi::class)
    operator fun invoke(today: Long): Flow<ResumeTarget> =
        settings.licenseCategory.map { it.vehicle }.distinctUntilChanged().flatMapLatest { vehicle ->
            combine(
                store.observeReading(vehicle),
                store.observePractice(vehicle),
                courses.observeLessons(vehicle),
                progress.observeTopicProgress(),
                studyDay(today),
            ) { reading, practice, lessons, topics, day ->
                resumeTarget(
                    reading = reading,
                    practice = practice,
                    lessons = lessons,
                    answeredBefore = topics.any { it.answeredQuestions > 0 },
                    // The skipper course has no questions.
                    questionsLeft = if (vehicle.roadRules) day.goal.left else 0,
                    today = today,
                    hasQuestions = vehicle.roadRules,
                )
            }
        }
}
