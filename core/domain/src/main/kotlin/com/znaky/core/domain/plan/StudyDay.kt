package com.znaky.core.domain.plan

import com.znaky.core.domain.repository.ProgressRepository
import com.znaky.core.domain.repository.QuestionRepository
import com.znaky.core.domain.repository.SettingsRepository
import com.znaky.core.domain.repository.StudyPlan
import com.znaky.core.domain.repository.StudiedToday
import com.znaky.core.model.Question
import com.znaky.core.model.Topic
import com.znaky.core.model.TopicProgress
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first

/** Today in the plan of the chosen course. */
data class StudyDay(
    val today: Long,
    val kind: PlanDayKind,
    /** Empty on days without a lesson. */
    val goal: DailyGoal,
    val state: StudyState,
    val plan: StudyPlan,
    /** The exam day, when it is chosen and has not passed. */
    val exam: Long?,
    /** Days with answers over the last two months. */
    val activeDays: Set<Long>,
    /** The topic of today's new questions; null when none are left. */
    val topic: Topic?,
    /** The topic the next lesson starts with; null when nothing new is left by then. */
    val nextTopic: Topic?,
)

/** Topics in the order they are studied: the sections of the road rules by number, then the others. */
fun List<Topic>.inStudyOrder(): List<Topic> =
    sortedWith(compareBy({ it.number.substringBefore('.').toIntOrNull() ?: Int.MAX_VALUE }, { it.number }))

/** The topic of the first unanswered question after [skip] others, in study order. */
internal fun topicAfter(topics: List<Topic>, progress: List<TopicProgress>, skip: Int): Topic? {
    val byId = progress.associateBy { it.topicId }
    var left = skip
    return topics.inStudyOrder().firstOrNull { topic ->
        val unanswered = byId[topic.id]?.let { it.totalQuestions - it.answeredQuestions } ?: 0
        left -= unanswered
        left < 0
    }
}

/** Counts the day once for every screen, so home, the profile and the plan always agree. */
class ObserveStudyDayUseCase(
    private val progress: ProgressRepository,
    private val questions: QuestionRepository,
    private val settings: SettingsRepository,
) {
    private data class Answers(val today: StudiedToday, val due: List<String>, val pace: Int, val activeDays: Set<Long>)

    operator fun invoke(today: Long): Flow<StudyDay> = combine(
        combine(settings.examDate, settings.studyPlan) { exam, plan -> exam?.takeIf { it >= today } to plan },
        progress.observeTopicProgress(),
        questions.observeTopics(),
        combine(
            progress.observeStudiedToday(today),
            progress.observeDueForReview(),
            progress.observeAnswerTimesBefore(today),
            progress.observeActiveDays(today - ACTIVE_DAYS),
        ) { studied, due, times, days -> Answers(studied, due, ExamPlanner.pace(times), days) },
    ) { (exam, plan), topicProgress, topics, answers ->
        val studied = answers.today
        val state = StudyState(
            remaining = (topicProgress.sumOf { it.totalQuestions - it.answeredQuestions } + studied.new.size).coerceAtLeast(0),
            newToday = studied.new.size,
            // A mistake in a new question waits until tomorrow.
            reviewPool = (answers.due - studied.new + studied.repeated).toSet().size,
            repeatedToday = studied.repeated.size,
            secondsPerQuestion = answers.pace,
        )
        val kind = ExamPlanner.kind(today, today, exam, plan, answers.activeDays)
        val goal = if (kind == PlanDayKind.STUDY) ExamPlanner.goal(state, plan) else DailyGoal(secondsPerQuestion = answers.pace)
        StudyDay(
            today = today, kind = kind, goal = goal, state = state, plan = plan, exam = exam, activeDays = answers.activeDays,
            topic = topicAfter(topics, topicProgress, 0),
            nextTopic = topicAfter(topics, topicProgress, goal.newLeft),
        )
    }

    private companion object {
        const val ACTIVE_DAYS = 60
    }
}

/** The questions behind the button of the plan: what is left of today's goal, or a short extra practice after it. */
class PlanSessionUseCase(
    private val day: ObserveStudyDayUseCase,
    private val progress: ProgressRepository,
    private val questions: QuestionRepository,
    private val settings: SettingsRepository,
) {
    suspend operator fun invoke(today: Long): List<Question> {
        val goal = day(today).first().goal
        val order = questions.observeTopics().first().inStudyOrder().withIndex().associate { (i, topic) -> topic.id to i }
        val answered = progress.observeReviewCards().first().mapTo(HashSet()) { it.questionId }
        // Sorting is stable: within a topic the questions keep the order of the official bank.
        val pool = questions.getQuestionPool(settings.licenseCategory.first()).filter { it.topicId in order }
        val new = pool.filter { it.id !in answered }.sortedBy { order.getValue(it.topicId) }
        val studied = progress.observeStudiedToday(today).first()
        val due = progress.observeDueForReview().first() - studied.new - studied.repeated
        if (goal.left > 0) return new.take(goal.newLeft) + questions.getQuestions(due.take(goal.reviewLeft))
        val review = questions.getQuestions(due.take(EXTRA))
        val extra = review + new.take(EXTRA - review.size)
        return extra.ifEmpty { pool.shuffled().take(EXTRA) }
    }

    private companion object {
        const val EXTRA = 10
    }
}
