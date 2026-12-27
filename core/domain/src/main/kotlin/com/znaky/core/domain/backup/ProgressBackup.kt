package com.znaky.core.domain.backup

import kotlinx.coroutines.flow.StateFlow
import java.io.InputStream
import java.io.OutputStream

/** What a progress file, or the phone, holds: the numbers shown before a restore. */
data class BackupSummary(
    /** Questions answered at least once, in every course. */
    val questions: Int,
    val exams: Int,
    val saved: Int,
    val situations: Int,
    val lessons: Int,
)

sealed interface BackupRead {
    /** A readable file; [content] goes back to [ProgressBackup.restore] as it is. */
    data class Ready(val createdAtMillis: Long, val summary: BackupSummary, val content: Any) : BackupRead

    /** Not a progress file, or a broken one. */
    data object Damaged : BackupRead

    /** Made by a newer version of the app. */
    data object Newer : BackupRead
}

/** Said once on home after the progress came back. */
enum class RestoreNotice {
    DONE,

    /** The reminder came back switched on, but this phone does not let notifications through yet. */
    REMINDERS_BLOCKED,
}

/**
 * The progress of all courses with the plan and the settings: as a file, and what happens after Android itself
 * brought it to a new phone. A running exam is never copied. After [restore] and [undo] the app has to start
 * again, because its screens keep parts of the old data in memory.
 */
interface ProgressBackup {
    suspend fun write(out: OutputStream)

    /** Only reads: nothing on the phone changes. */
    suspend fun read(input: InputStream): BackupRead

    suspend fun current(): BackupSummary

    /** Replaces the data on the phone. When it fails, the old data is put back and the error is thrown. */
    suspend fun restore(file: BackupRead.Ready)

    /** When the last restore happened, while it can still be undone. */
    suspend fun undoableSince(): Long?

    /** Puts back the data the phone had before the last [restore]. */
    suspend fun undo()

    /** Time of the last saved file. */
    fun lastSavedAt(): Long?

    fun markSaved(atMillis: Long)

    val notice: StateFlow<RestoreNotice?>

    fun closeNotice()

    /** Once per start: notices data restored by Android or from a file and sets the reminders again. */
    suspend fun onAppStart()
}
