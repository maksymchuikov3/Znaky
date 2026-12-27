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

data class ProgressTables(
    val answers: List<AnswerLogEntity>,
    val cards: List<ReviewCardEntity>,
    val exams: List<ExamResultEntity>,
    val bookmarks: List<BookmarkEntity>,
)

/** Everything the learner produced, in one piece. The question bank is not part of it. */
@Dao
interface BackupDao {
    /** Oldest first: the order decides which answer is the latest. */
    @Query("SELECT * FROM answer_log ORDER BY id")
    suspend fun answers(): List<AnswerLogEntity>

    @Query("SELECT * FROM review_cards")
    suspend fun cards(): List<ReviewCardEntity>

    @Query("SELECT * FROM exam_results ORDER BY id")
    suspend fun exams(): List<ExamResultEntity>

    @Query("SELECT * FROM bookmarks")
    suspend fun bookmarks(): List<BookmarkEntity>

    @Query("DELETE FROM answer_log")
    suspend fun clearAnswers()

    @Query("DELETE FROM review_cards")
    suspend fun clearCards()

    @Query("DELETE FROM exam_results")
    suspend fun clearExams()

    @Query("DELETE FROM bookmarks")
    suspend fun clearBookmarks()

    @Insert
    suspend fun insertAnswers(rows: List<AnswerLogEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCards(rows: List<ReviewCardEntity>)

    @Insert
    suspend fun insertExams(rows: List<ExamResultEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBookmarks(rows: List<BookmarkEntity>)

    @Transaction
    suspend fun read(): ProgressTables = ProgressTables(answers(), cards(), exams(), bookmarks())

    /** All or nothing: an error leaves the old rows in place. */
    @Transaction
    suspend fun replace(tables: ProgressTables) {
        clearAnswers()
        clearCards()
        clearExams()
        clearBookmarks()
        insertAnswers(tables.answers)
        insertCards(tables.cards)
        insertExams(tables.exams)
        insertBookmarks(tables.bookmarks)
    }
}
