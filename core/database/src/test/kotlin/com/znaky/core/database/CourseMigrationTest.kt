package com.znaky.core.database

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** A database of version 2, as released, opens in version 3 with every answer, card and exam kept. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class CourseMigrationTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Test
    fun progressSurvivesTheUpdate() = runTest {
        context.openOrCreateDatabase(NAME, Context.MODE_PRIVATE, null).use { db ->
            listOf(
                "CREATE TABLE `topics` (`id` TEXT NOT NULL, `number` TEXT NOT NULL, `title` TEXT NOT NULL, `block` TEXT NOT NULL, `sortOrder` INTEGER NOT NULL, PRIMARY KEY(`id`))",
                "CREATE TABLE `questions` (`id` TEXT NOT NULL, `topicId` TEXT NOT NULL, `block` TEXT NOT NULL, `text` TEXT NOT NULL, `answersJson` TEXT NOT NULL, `correctAnswerId` TEXT NOT NULL, `imageAsset` TEXT, `ruleRefs` TEXT NOT NULL, `explanation` TEXT, `categories` TEXT NOT NULL, PRIMARY KEY(`id`), FOREIGN KEY(`topicId`) REFERENCES `topics`(`id`) ON UPDATE NO ACTION ON DELETE NO ACTION )",
                "CREATE INDEX `index_questions_topicId` ON `questions` (`topicId`)",
                "CREATE TABLE `answer_log` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `questionId` TEXT NOT NULL, `answerId` TEXT NOT NULL, `isCorrect` INTEGER NOT NULL, `answeredAtMillis` INTEGER NOT NULL)",
                "CREATE INDEX `index_answer_log_questionId` ON `answer_log` (`questionId`)",
                "CREATE TABLE `review_cards` (`questionId` TEXT NOT NULL, `box` INTEGER NOT NULL, `dueEpochDay` INTEGER NOT NULL, PRIMARY KEY(`questionId`))",
                "CREATE TABLE `exam_results` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `startedAtMillis` INTEGER NOT NULL, `finishedAtMillis` INTEGER NOT NULL, `totalQuestions` INTEGER NOT NULL, `correctAnswers` INTEGER NOT NULL, `mistakes` INTEGER NOT NULL, `passed` INTEGER NOT NULL)",
                "CREATE TABLE `content_meta` (`key` TEXT NOT NULL, `version` INTEGER NOT NULL, `rulesEdition` TEXT NOT NULL, PRIMARY KEY(`key`))",
                "CREATE TABLE `bookmarks` (`questionId` TEXT NOT NULL, `createdAtMillis` INTEGER NOT NULL, PRIMARY KEY(`questionId`))",
                "INSERT INTO topics VALUES ('8', '8', 'Тема', 'TRAFFIC_RULES', 1)",
                "INSERT INTO questions VALUES ('q1', '8', 'TRAFFIC_RULES', 'Питання', '[]', 'a', NULL, '', NULL, 'B')",
                "INSERT INTO answer_log (questionId, answerId, isCorrect, answeredAtMillis) VALUES ('q1', 'b', 0, 1000)",
                "INSERT INTO review_cards VALUES ('q1', 1, 5)",
                "INSERT INTO exam_results (startedAtMillis, finishedAtMillis, totalQuestions, correctAnswers, mistakes, passed) VALUES (1, 2, 20, 19, 1, 1)",
            ).forEach(db::execSQL)
            db.version = 2
        }
        val db = Room.databaseBuilder(context, ZnakyDatabase::class.java, NAME)
            .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
            .allowMainThreadQueries()
            .build()
        val dao = db.progressDao()
        // Until the course is known the rows wait without one; a second call changes nothing.
        dao.adoptLegacy("moto")
        dao.adoptLegacy("car")
        assertEquals(listOf("q1"), dao.observeMistakes("moto").first().map { it.questionId })
        assertEquals(listOf("q1"), dao.observeDue("moto", 10).first().map { it.questionId })
        assertEquals(1, dao.observeExamResults("moto").first().size)
        assertEquals(1, dao.observeTopicProgress("moto").first().single().answeredQuestions)
        assertEquals(0, dao.observeMistakes("car").first().size)
        assertEquals(0, dao.observeExamResults("car").first().size)
        assertEquals(0, dao.observeTopicProgress("car").first().single().answeredQuestions)
        db.close()
    }

    private companion object {
        const val NAME = "migration-test.db"
    }
}
