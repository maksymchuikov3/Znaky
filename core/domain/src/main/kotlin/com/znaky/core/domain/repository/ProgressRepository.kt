package com.znaky.core.domain.repository

import com.znaky.core.model.AnswerRecord
import com.znaky.core.model.ExamResult
import com.znaky.core.model.ReviewCard
import com.znaky.core.model.TopicProgress
import kotlinx.coroutines.flow.Flow

/**
 * Progress of the chosen course (car, motorcycle, boat): each has its own answers, mistakes, review cards and exams,
 * and the flows switch with the course. Saved questions and pages are shared.
 */
interface ProgressRepository {
    /** Records an answer and updates the question's spaced-repetition card. */
    suspend fun recordAnswer(record: AnswerRecord): ReviewCard

    /** The question's spaced-repetition card, or null before the first answer. */
    suspend fun getReviewCard(questionId: String): ReviewCard?

    /**
     * Marks the right answer just given as [doubtful], or takes the mark back. [before] is the question's card
     * as it was before that answer.
     */
    suspend fun setDoubtful(questionId: String, before: ReviewCard?, doubtful: Boolean): ReviewCard

    /** Spaced-repetition cards of every question answered at least once. */
    fun observeReviewCards(): Flow<List<ReviewCard>>

    /** Question id to the time of its latest answer, for questions whose latest answer was wrong; newest first. */
    fun observeMistakes(): Flow<Map<String, Long>>

    /** Question id to the time of its latest wrong answer, even if answered correctly since. */
    fun observeLastMistakes(): Flow<Map<String, Long>>

    /** Bookmarked question ids, newest first. */
    fun observeBookmarks(): Flow<List<String>>

    suspend fun setBookmarked(questionId: String, bookmarked: Boolean)

    suspend fun saveExamResult(result: ExamResult)

    fun observeExamResults(): Flow<List<ExamResult>>

    fun observeTopicProgress(): Flow<List<TopicProgress>>

    /** Ids of questions due for review today: mistakes first (the frequent ones ahead), then the most overdue, then the learned ones to check. */
    fun observeDueForReview(): Flow<List<String>>

    /** Local epoch days (since 1970-01-01) on which the user answered at least one question. */
    fun observeActiveDays(sinceEpochDay: Long): Flow<Set<Long>>

    /** Questions answered since local midnight of [epochDay], each once however many times it was answered. */
    fun observeStudiedToday(epochDay: Long): Flow<StudiedToday>

    /** Times of the latest answers before [epochDay], a few hundred at most. */
    fun observeAnswerTimesBefore(epochDay: Long): Flow<List<Long>>
}

/** Ids of the questions of one day: answered for the first time ever, and answered before. */
data class StudiedToday(val new: Set<String> = emptySet(), val repeated: Set<String> = emptySet())
