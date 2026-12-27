package com.znaky.feature.stats

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.znaky.core.domain.backup.BackupRead
import com.znaky.core.domain.backup.BackupSummary
import com.znaky.core.domain.backup.ProgressBackup
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import javax.inject.Inject

/** The sheet over «Резервна копія». */
internal sealed interface BackupSheet {
    data class Restore(val file: BackupRead.Ready, val phone: BackupSummary) : BackupSheet

    data object Damaged : BackupSheet

    data object Newer : BackupSheet

    data object SaveFailed : BackupSheet

    data object RestoreFailed : BackupSheet

    data object Undo : BackupSheet
}

internal data class BackupUi(
    val savedAt: Long? = null,
    /** When the last restore happened, while it can be undone. */
    val restoredAt: Long? = null,
    val sheet: BackupSheet? = null,
    val busy: Boolean = false,
    /** The file saved just now, for «Надіслати». */
    val savedFile: String? = null,
    /** The data was replaced: the app has to start again. */
    val restart: Boolean = false,
)

@HiltViewModel
internal class BackupViewModel @Inject constructor(
    @ApplicationContext context: Context,
    private val backup: ProgressBackup,
) : ViewModel() {
    private val resolver: ContentResolver = context.contentResolver
    private val _ui = MutableStateFlow(BackupUi(savedAt = backup.lastSavedAt()))
    val ui: StateFlow<BackupUi> = _ui.asStateFlow()

    init {
        viewModelScope.launch { backup.undoableSince().let { at -> _ui.update { it.copy(restoredAt = at) } } }
    }

    fun save(uri: Uri) = work(BackupSheet.SaveFailed) {
        withContext(Dispatchers.IO) {
            // «wt» also cuts the rest of an older, longer file that is written over.
            (resolver.openOutputStream(uri, "wt") ?: throw IOException("No access to the file")).use { backup.write(it) }
        }
        val now = System.currentTimeMillis()
        backup.markSaved(now)
        _ui.update { it.copy(savedAt = now, savedFile = uri.toString()) }
    }

    fun open(uri: Uri) = work(BackupSheet.Damaged) {
        val read = withContext(Dispatchers.IO) {
            (resolver.openInputStream(uri) ?: throw IOException("No access to the file")).use { backup.read(it) }
        }
        val sheet = when (read) {
            is BackupRead.Ready -> BackupSheet.Restore(read, backup.current())
            BackupRead.Damaged -> BackupSheet.Damaged
            BackupRead.Newer -> BackupSheet.Newer
        }
        _ui.update { it.copy(sheet = sheet) }
    }

    fun restore(file: BackupRead.Ready) = work(BackupSheet.RestoreFailed) {
        backup.restore(file)
        _ui.update { it.copy(sheet = null, restart = true) }
    }

    fun askUndo() = _ui.update { it.copy(sheet = BackupSheet.Undo) }

    fun undo() = work(BackupSheet.RestoreFailed) {
        backup.undo()
        _ui.update { it.copy(sheet = null, restart = true) }
    }

    fun closeSheet() = _ui.update { it.copy(sheet = null) }

    fun closeSaved() = _ui.update { it.copy(savedFile = null) }

    /** One thing at a time; whatever goes wrong with a file ends in the sheet that says so. */
    private fun work(failure: BackupSheet, block: suspend () -> Unit) {
        if (_ui.value.busy) return
        _ui.update { it.copy(busy = true, savedFile = null) }
        viewModelScope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _ui.update { it.copy(sheet = failure) }
            } finally {
                _ui.update { it.copy(busy = false) }
            }
        }
    }
}
