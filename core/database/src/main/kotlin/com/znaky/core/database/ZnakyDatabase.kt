package com.znaky.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import com.znaky.core.database.dao.BackupDao
import com.znaky.core.database.dao.ContentDao
import com.znaky.core.database.dao.ProgressDao
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.znaky.core.database.entity.AnswerLogEntity
import com.znaky.core.database.entity.BookmarkEntity
import com.znaky.core.database.entity.ContentMetaEntity
import com.znaky.core.database.entity.ExamResultEntity
import com.znaky.core.database.entity.QuestionEntity
import com.znaky.core.database.entity.ReviewCardEntity
import com.znaky.core.database.entity.TopicEntity

@Database(
    entities = [
        TopicEntity::class,
        QuestionEntity::class,
        AnswerLogEntity::class,
        ReviewCardEntity::class,
        ExamResultEntity::class,
        ContentMetaEntity::class,
        BookmarkEntity::class,
    ],
    version = 3,
    exportSchema = true,
)
abstract class ZnakyDatabase : RoomDatabase() {
    abstract fun contentDao(): ContentDao
    abstract fun progressDao(): ProgressDao
    abstract fun backupDao(): BackupDao
}

/** Version 2 adds bookmarks; answers and review cards are kept. */
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `bookmarks` (`questionId` TEXT NOT NULL, `createdAtMillis` INTEGER NOT NULL, PRIMARY KEY(`questionId`))",
        )
    }
}

/**
 * Version 3 keeps answers, review cards and exam results per course. Existing rows get an empty course;
 * [com.znaky.core.database.dao.ProgressDao.adoptLegacy] gives them to the course that was studied before the update.
 */
val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `answer_log` ADD COLUMN `course` TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE `exam_results` ADD COLUMN `course` TEXT NOT NULL DEFAULT ''")
        db.execSQL(
            "CREATE TABLE `review_cards_new` (`questionId` TEXT NOT NULL, `box` INTEGER NOT NULL, `dueEpochDay` INTEGER NOT NULL, " +
                "`course` TEXT NOT NULL DEFAULT '', PRIMARY KEY(`course`, `questionId`))",
        )
        db.execSQL("INSERT INTO `review_cards_new` (`questionId`, `box`, `dueEpochDay`) SELECT `questionId`, `box`, `dueEpochDay` FROM `review_cards`")
        db.execSQL("DROP TABLE `review_cards`")
        db.execSQL("ALTER TABLE `review_cards_new` RENAME TO `review_cards`")
    }
}
