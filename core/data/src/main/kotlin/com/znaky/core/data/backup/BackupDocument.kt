package com.znaky.core.data.backup

import android.content.SharedPreferences
import com.znaky.core.database.dao.ProgressTables
import com.znaky.core.database.entity.AnswerLogEntity
import com.znaky.core.database.entity.BookmarkEntity
import com.znaky.core.database.entity.ExamResultEntity
import com.znaky.core.database.entity.ReviewCardEntity
import com.znaky.core.domain.backup.BackupSummary
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Preference files that belong to the learner's progress. The Android backup rules of the app list the same ones. */
internal object BackupPrefs {
    val FILES = listOf(
        "anatomy_steps", "course_progress", "glossary_game", "home", "overview_done", "reader", "situations3d", "theory_read",
    )
}

/**
 * The progress file. New fields need default values: files of older versions must stay readable.
 * [VERSION] grows only when an older app could no longer understand a new file.
 */
@Serializable
internal data class BackupDocument(
    val format: String = "",
    val version: Int = 0,
    val app: String = "",
    val createdAt: Long = 0,
    val answers: List<Answer> = emptyList(),
    val cards: List<Card> = emptyList(),
    val exams: List<Exam> = emptyList(),
    val saved: List<Saved> = emptyList(),
    val settings: Map<String, Value> = emptyMap(),
    /** Preference file -> its entries. */
    val prefs: Map<String, Map<String, Value>> = emptyMap(),
) {
    @Serializable
    data class Answer(
        @SerialName("q") val question: String,
        @SerialName("a") val answer: String,
        @SerialName("ok") val correct: Boolean,
        @SerialName("at") val at: Long,
        @SerialName("c") val course: String = "",
    )

    @Serializable
    data class Card(
        @SerialName("q") val question: String,
        @SerialName("box") val box: Int,
        @SerialName("due") val due: Long,
        @SerialName("c") val course: String = "",
    )

    @Serializable
    data class Exam(
        val started: Long,
        val finished: Long,
        val total: Int,
        val correct: Int,
        val mistakes: Int,
        val passed: Boolean,
        @SerialName("c") val course: String = "",
    )

    @Serializable
    data class Saved(@SerialName("q") val question: String, @SerialName("at") val at: Long)

    /** A stored setting with its type: exactly one field is set. */
    @Serializable
    data class Value(
        val b: Boolean? = null,
        val i: Int? = null,
        val l: Long? = null,
        val f: Float? = null,
        val s: String? = null,
        val ss: Set<String>? = null,
    ) {
        val any: Any? get() = b ?: i ?: l ?: f ?: s ?: ss
    }

    fun tables() = ProgressTables(
        answers = answers.map { AnswerLogEntity(questionId = it.question, answerId = it.answer, isCorrect = it.correct, answeredAtMillis = it.at, course = it.course) },
        cards = cards.map { ReviewCardEntity(questionId = it.question, box = it.box, dueEpochDay = it.due, course = it.course) },
        exams = exams.map {
            ExamResultEntity(
                startedAtMillis = it.started, finishedAtMillis = it.finished, totalQuestions = it.total,
                correctAnswers = it.correct, mistakes = it.mistakes, passed = it.passed, course = it.course,
            )
        },
        bookmarks = saved.map { BookmarkEntity(it.question, it.at) },
    )

    fun summary() = BackupSummary(
        questions = answers.distinctBy { it.course to it.question }.size,
        exams = exams.size,
        saved = saved.size,
        // Service entries of the 3D section start with «__».
        situations = prefs["situations3d"].orEmpty().keys.count { !it.startsWith("__") },
        lessons = prefs["course_progress"].orEmpty().values.sumOf { it.ss?.size ?: 0 },
    )

    companion object {
        // The app was called Rushai when the format appeared. Files saved then must still open, so the mark stays.
        const val FORMAT = "rushai-progress"
        const val VERSION = 1

        fun answers(rows: List<AnswerLogEntity>) = rows.map { Answer(it.questionId, it.answerId, it.isCorrect, it.answeredAtMillis, it.course) }

        fun cards(rows: List<ReviewCardEntity>) = rows.map { Card(it.questionId, it.box, it.dueEpochDay, it.course) }

        fun exams(rows: List<ExamResultEntity>) = rows.map {
            Exam(it.startedAtMillis, it.finishedAtMillis, it.totalQuestions, it.correctAnswers, it.mistakes, it.passed, it.course)
        }

        fun saved(rows: List<BookmarkEntity>) = rows.map { Saved(it.questionId, it.createdAtMillis) }

        /** Null for a type that settings never hold. */
        fun value(v: Any?): Value? = when (v) {
            is Boolean -> Value(b = v)
            is Int -> Value(i = v)
            is Long -> Value(l = v)
            is Float -> Value(f = v)
            is String -> Value(s = v)
            is Set<*> -> Value(ss = v.filterIsInstance<String>().toSet())
            else -> null
        }
    }
}

/** Replaces the whole file at once and waits until it is on the disk. */
internal fun SharedPreferences.replaceAll(values: Map<String, BackupDocument.Value>) {
    val editor = edit().clear()
    values.forEach { (key, value) ->
        when (val v = value.any) {
            is Boolean -> editor.putBoolean(key, v)
            is Int -> editor.putInt(key, v)
            is Long -> editor.putLong(key, v)
            is Float -> editor.putFloat(key, v)
            is String -> editor.putString(key, v)
            is Set<*> -> editor.putStringSet(key, v.filterIsInstance<String>().toSet())
        }
    }
    check(editor.commit()) { "Preferences were not written" }
}
