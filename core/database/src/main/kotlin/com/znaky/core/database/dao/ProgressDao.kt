package com.znaky.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.znaky.core.database.entity.AnswerLogEntity
import com.znaky.core.database.entity.BookmarkEntity
import com.znaky.core.database.entity.ExamResultEntity
import com.znaky.core.database.entity.ReviewCardEntity
import kotlinx.coroutines.flow.Flow

data class TopicProgressRow(
    val topicId: String,
    val totalQuestions: Int,
    val answeredQuestions: Int,
    val correctlyAnsweredQuestions: Int,
)

/** The topic tells which categories the question is for; questions no longer in the bank are left out. */
data class MistakeRow(val questionId: String, val topicId: String, val answeredAtMillis: Long)

data class DueRow(val questionId: String, val topicId: String)

data class ReviewCardRow(val questionId: String, val topicId: String, val box: Int, val dueEpochDay: Long)

data class StudiedRow(val questionId: String, val topicId: String, val firstAnsweredAtMillis: Long)

@Dao
interface ProgressDao {
    @Insert
    suspend fun insertAnswer(answer: AnswerLogEntity)

    @Query("SELECT * FROM review_cards WHERE course = :course AND questionId = :questionId")
    suspend fun getReviewCard(course: String, questionId: String): ReviewCardEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertReviewCard(card: ReviewCardEntity)

    /** Box 1 holds the mistakes, the most frequent first; box 6 the learned questions, checked last. */
    @Query(
        """
        SELECT r.questionId AS questionId, q.topicId AS topicId FROM review_cards r JOIN questions q ON q.id = r.questionId
        WHERE r.course = :course AND r.dueEpochDay <= :todayEpochDay
        ORDER BY CASE r.box WHEN 1 THEN 0 WHEN 6 THEN 2 ELSE 1 END,
            CASE r.box WHEN 1 THEN
                (SELECT COUNT(*) FROM answer_log a WHERE a.questionId = r.questionId AND a.course = :course AND a.isCorrect = 0)
            ELSE 0 END DESC,
            r.dueEpochDay, r.box
        """,
    )
    fun observeDue(course: String, todayEpochDay: Long): Flow<List<DueRow>>

    /** Distinct days with answers; [offsetMillis] shifts UTC to the user's time zone. */
    @Query(
        "SELECT DISTINCT (answeredAtMillis + :offsetMillis) / 86400000 FROM answer_log " +
            "WHERE course = :course AND answeredAtMillis >= :sinceMillis",
    )
    fun observeActiveDays(course: String, sinceMillis: Long, offsetMillis: Long): Flow<List<Long>>

    /** Every question answered since [sinceMillis], once, with the time of its first answer ever. */
    @Query(
        """
        SELECT a.questionId AS questionId, q.topicId AS topicId,
               (SELECT MIN(b.answeredAtMillis) FROM answer_log b WHERE b.questionId = a.questionId AND b.course = :course) AS firstAnsweredAtMillis
        FROM answer_log a JOIN questions q ON q.id = a.questionId
        WHERE a.course = :course AND a.answeredAtMillis >= :sinceMillis
        GROUP BY a.questionId
        """,
    )
    fun observeStudiedSince(course: String, sinceMillis: Long): Flow<List<StudiedRow>>

    @Query("SELECT answeredAtMillis FROM answer_log WHERE course = :course AND answeredAtMillis < :beforeMillis ORDER BY answeredAtMillis DESC LIMIT :limit")
    fun observeAnswerTimes(course: String, beforeMillis: Long, limit: Int): Flow<List<Long>>

    @Query(
        "SELECT r.questionId AS questionId, q.topicId AS topicId, r.box AS box, r.dueEpochDay AS dueEpochDay " +
            "FROM review_cards r JOIN questions q ON q.id = r.questionId WHERE r.course = :course",
    )
    fun observeReviewCards(course: String): Flow<List<ReviewCardRow>>

    /** Questions whose latest answer was wrong, newest mistake first, with the time of that answer. */
    @Query(
        """
        SELECT a.questionId AS questionId, q.topicId AS topicId, a.answeredAtMillis AS answeredAtMillis
        FROM answer_log a JOIN questions q ON q.id = a.questionId
        WHERE a.course = :course AND a.isCorrect = 0
            AND a.id = (SELECT MAX(b.id) FROM answer_log b WHERE b.questionId = a.questionId AND b.course = :course)
        ORDER BY a.answeredAtMillis DESC
        """,
    )
    fun observeMistakes(course: String): Flow<List<MistakeRow>>

    /** Time of the latest wrong answer per question. */
    @Query(
        "SELECT a.questionId AS questionId, q.topicId AS topicId, MAX(a.answeredAtMillis) AS answeredAtMillis " +
            "FROM answer_log a JOIN questions q ON q.id = a.questionId WHERE a.course = :course AND a.isCorrect = 0 GROUP BY a.questionId",
    )
    fun observeLastMistakes(course: String): Flow<List<MistakeRow>>

    @Query("SELECT questionId FROM bookmarks ORDER BY createdAtMillis DESC")
    fun observeBookmarks(): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBookmark(bookmark: BookmarkEntity)

    @Query("DELETE FROM bookmarks WHERE questionId = :questionId")
    suspend fun deleteBookmark(questionId: String)

    @Insert
    suspend fun insertExamResult(result: ExamResultEntity)

    @Query("SELECT * FROM exam_results WHERE course = :course ORDER BY finishedAtMillis DESC")
    fun observeExamResults(course: String): Flow<List<ExamResultEntity>>

    /**
     * A question counts as "correct" when its latest answer was correct.
     */
    @Query(
        """
        SELECT q.topicId AS topicId,
               COUNT(q.id) AS totalQuestions,
               SUM(CASE WHEN latest.isCorrect IS NOT NULL THEN 1 ELSE 0 END) AS answeredQuestions,
               SUM(CASE WHEN latest.isCorrect = 1 THEN 1 ELSE 0 END) AS correctlyAnsweredQuestions
        FROM questions q
        LEFT JOIN (
            SELECT a.questionId, a.isCorrect FROM answer_log a
            WHERE a.course = :course
                AND a.id = (SELECT MAX(b.id) FROM answer_log b WHERE b.questionId = a.questionId AND b.course = :course)
        ) latest ON latest.questionId = q.id
        GROUP BY q.topicId
        """,
    )
    fun observeTopicProgress(course: String): Flow<List<TopicProgressRow>>

    @Query("UPDATE answer_log SET course = :course WHERE course = ''")
    suspend fun adoptAnswers(course: String)

    @Query("UPDATE OR REPLACE review_cards SET course = :course WHERE course = ''")
    suspend fun adoptReviewCards(course: String)

    @Query("UPDATE exam_results SET course = :course WHERE course = ''")
    suspend fun adoptExamResults(course: String)

    /** Gives the progress saved before version 3 to [course]. Does nothing when there is none left. */
    @Transaction
    suspend fun adoptLegacy(course: String) {
        adoptAnswers(course)
        adoptReviewCards(course)
        adoptExamResults(course)
    }
}
