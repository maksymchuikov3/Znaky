package com.znaky.core.domain.readiness

import com.znaky.core.domain.exam.ExamRules
import com.znaky.core.model.ExamResult
import com.znaky.core.model.TopicProgress
import kotlin.math.roundToInt

/**
 * Answers "am I ready for the exam?" with a 0..100 score.
 *
 * Score = 60% recent exam performance + 40% topic coverage. It is a guide for studying, not a forecast.
 * Every screen shows [Readiness.percent] and [Readiness.label], never the bare score: until the first counted
 * exam there is no rating, and until [minExams] of them it is a preliminary one.
 * The user is considered [Level.READY] only after at least [minExams] mock exams,
 * a high enough score and every one of the last [minExams] exams passed.
 */
class ReadinessCalculator(
    private val minExams: Int = 3,
    private val recentWindow: Int = 5,
    private val rules: ExamRules = ExamRules.Default,
) {
    enum class Level { TOO_EARLY, GETTING_THERE, ALMOST, READY }

    data class Readiness(
        /** Always [examPoints] + [coveragePoints]. */
        val score: Int,
        val level: Level,
        /** Counted exams only: interrupted attempts are left out. */
        val examsTaken: Int,
        val topicCoverage: Float,
        /** How many of [examsTaken] were passed. */
        val examsPassed: Int = 0,
        /** Mean result of the latest exams, 0..1. */
        val examAverage: Float = 0f,
        val examPoints: Int = 0,
        val coveragePoints: Int = 0,
        /** Questions whose latest answer is correct, and all questions of the course. */
        val correctQuestions: Int = 0,
        val totalQuestions: Int = 0,
        /** Exams the average is taken from, and how many it takes for the rating to stop being preliminary. */
        val examsInAverage: Int = 0,
        val examsNeeded: Int = 3,
    ) {
        /** Null until the first counted exam: there is nothing to rate yet. */
        val percent: Int? get() = score.takeIf { examsTaken > 0 }
        val isPreliminary: Boolean get() = examsTaken in 1 until examsNeeded
        /** «Індекс підготовки»: a bare number out of 100, a per cent reads as the chance to pass. */
        val label: String get() = when {
            examsTaken == 0 -> "—"
            isPreliminary -> "≈$score"
            else -> "$score"
        }
    }

    /** Left before the end: questions unanswered although neither the time nor the allowed mistakes had run out. */
    fun isInterrupted(exam: ExamResult): Boolean = with(exam) {
        val rules = if (totalQuestions == ExamRules.Boat.questionCount) ExamRules.Boat else rules
        !passed && mistakes <= rules.maxMistakes &&
            correctAnswers + mistakes < totalQuestions && finishedAtMillis - startedAtMillis < rules.durationSeconds * 1000L
    }

    fun calculate(allExams: List<ExamResult>, topics: List<TopicProgress>): Readiness {
        // An interrupted attempt says nothing about the knowledge.
        val exams = allExams.filterNot(::isInterrupted)
        val recent = exams.sortedByDescending { it.finishedAtMillis }.take(recentWindow)
        val examScore = if (recent.isEmpty()) 0f else {
            recent.map { it.correctAnswers.toFloat() / it.totalQuestions.coerceAtLeast(1) }.average().toFloat()
        }
        val totalQuestions = topics.sumOf { it.totalQuestions }
        val correct = topics.sumOf { it.correctlyAnsweredQuestions }
        val coverage = if (totalQuestions == 0) 0f else correct.toFloat() / totalQuestions

        // Rounded one by one, so the parts shown to the learner add up to the score.
        val examPoints = (examScore * 60).roundToInt()
        val coveragePoints = (coverage * 40).roundToInt()
        val score = (examPoints + coveragePoints).coerceIn(0, 100)
        val lastPassed = recent.size >= minExams && recent.take(minExams).all { it.passed }
        val level = when {
            exams.size < minExams -> Level.TOO_EARLY
            score >= 85 && lastPassed -> Level.READY
            score >= 70 -> Level.ALMOST
            else -> Level.GETTING_THERE
        }
        return Readiness(
            score = score, level = level, examsTaken = exams.size, topicCoverage = coverage,
            examsPassed = exams.count { it.passed }, examAverage = examScore,
            examPoints = examPoints, coveragePoints = coveragePoints,
            correctQuestions = correct, totalQuestions = totalQuestions,
            examsInAverage = recent.size, examsNeeded = minExams,
        )
    }
}
