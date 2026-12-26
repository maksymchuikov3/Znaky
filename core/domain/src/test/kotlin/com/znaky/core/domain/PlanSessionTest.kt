package com.znaky.core.domain

import com.znaky.core.domain.plan.ObserveStudyDayUseCase
import com.znaky.core.domain.plan.PlanSessionUseCase
import com.znaky.core.domain.repository.ProgressRepository
import com.znaky.core.domain.repository.QuestionRepository
import com.znaky.core.domain.repository.SettingsRepository
import com.znaky.core.domain.repository.StudiedToday
import com.znaky.core.domain.repository.StudyPlan
import com.znaky.core.model.ExamBlock
import com.znaky.core.model.LicenseCategory
import com.znaky.core.model.ReviewCard
import com.znaky.core.model.Topic
import com.znaky.core.model.TopicProgress
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import java.lang.reflect.Proxy

/** The button of the plan opens exactly the questions the plan counts. */
class PlanSessionTest {
    private val today = 20_000L
    private val topics = listOf(Topic("10", "10", "Десята", ExamBlock.TRAFFIC_RULES, 20), Topic("2", "2", "Друга", ExamBlock.TRAFFIC_RULES, 6))
    private val bank = topics.flatMap { t -> List(t.questionCount) { testQuestion("${t.id}-$it").copy(topicId = t.id) } }

    /** Answers only the calls listed in [calls]. */
    private inline fun <reified T> fake(calls: Map<String, (Array<Any?>) -> Any?>): T =
        Proxy.newProxyInstance(T::class.java.classLoader, arrayOf(T::class.java)) { _, method, args ->
            (calls[method.name] ?: error(method.name))(args ?: emptyArray())
        } as T

    /** [before] were answered on earlier days, [due] of them are to be repeated. */
    private fun useCases(before: Set<String>, due: List<String>, studied: StudiedToday, minutes: Int = 15): Pair<ObserveStudyDayUseCase, PlanSessionUseCase> {
        val answered = before + studied.new
        val progress = fake<ProgressRepository>(mapOf(
            "observeTopicProgress" to { flowOf(topics.map { t -> TopicProgress(t.id, t.questionCount, answered.count { it.startsWith("${t.id}-") }, 0) }) },
            "observeStudiedToday" to { flowOf(studied) },
            "observeDueForReview" to { flowOf(due) },
            "observeAnswerTimesBefore" to { flowOf(emptyList<Long>()) },
            "observeActiveDays" to { flowOf(emptySet<Long>()) },
            "observeReviewCards" to { flowOf(answered.map { ReviewCard(it, 1, today) }) },
        ))
        val questions = fake<QuestionRepository>(mapOf(
            "observeTopics" to { flowOf(topics) },
            "getQuestionPool" to { bank },
            "getQuestions" to { args -> (args[0] as Collection<*>).map { id -> bank.first { it.id == id } } },
        ))
        val settings = fake<SettingsRepository>(mapOf(
            "getExamDate" to { flowOf<Long?>(null) },
            "getStudyPlan" to { flowOf(StudyPlan(weekdays = 0b1111111, minutesPerDay = minutes)) },
            "getLicenseCategory" to { flowOf(LicenseCategory.B) },
        ))
        val day = ObserveStudyDayUseCase(progress, questions, settings)
        return day to PlanSessionUseCase(day, progress, questions, settings)
    }

    @Test fun startsWithTheFirstUnansweredSection() = runBlocking {
        val (day, session) = useCases(before = setOf("2-0"), due = listOf("2-0"), studied = StudiedToday())
        val d = day(today).first()
        assertEquals(14 to 1, d.goal.newTarget to d.goal.reviewTarget)
        assertEquals("2", d.topic?.id)
        assertEquals("10", d.nextTopic?.id)
        val ids = session(today).map { it.id }
        assertEquals(d.goal.left, ids.size)
        assertEquals(listOf("2-1", "2-2", "2-3", "2-4", "2-5", "10-0"), ids.take(6))
        assertEquals("2-0", ids.last())
    }

    @Test fun continuesWithWhatIsLeft() = runBlocking {
        // «2-1» was answered wrong today: it waits until tomorrow, and «2-0» is already repeated.
        val (day, session) = useCases(setOf("2-0", "10-0"), listOf("2-0", "2-1", "10-0"), StudiedToday(new = setOf("2-1"), repeated = setOf("2-0")))
        val goal = day(today).first().goal
        assertEquals(15 to 13, goal.total to goal.left)
        val ids = session(today).map { it.id }
        assertEquals(13, ids.size)
        assertEquals("10-0", ids.last())
        assertEquals("2-2", ids.first())
    }

    @Test fun finishedGoalLeavesShortExtraPractice() = runBlocking {
        val new = bank.take(15).map { it.id }.toSet()
        val (day, session) = useCases(emptySet(), emptyList(), StudiedToday(new = new))
        assertEquals(0, day(today).first().goal.left)
        assertEquals(10, session(today).size)
    }
}
