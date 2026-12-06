package com.shiji.app.ui.export

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shiji.core.data.database.ShiJiDatabase
import com.shiji.core.data.repository.BackupRepository
import com.shiji.core.data.repository.DataExportManager
import com.shiji.core.data.repository.FitnessExportData
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject

@HiltViewModel
class DataExportViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    database: ShiJiDatabase
) : ViewModel() {

    private val backupRepository = BackupRepository(database)
    private val exportManager = DataExportManager()

    sealed interface UiState {
        data object Idle : UiState
        data object Exporting : UiState
        data class ExportDone(val filePath: String, val recordCount: Int) : UiState
        data object Importing : UiState
        data class ImportDone(val recordCount: Int) : UiState
        data class Error(val message: String) : UiState
    }

    data class ScreenState(
        val uiState: UiState = UiState.Idle,
        val backupFolder: String = "",
        val existingBackup: File? = null
    ) {
        val busy: Boolean
            get() = uiState == UiState.Exporting || uiState == UiState.Importing
    }

    private val _state = MutableStateFlow(ScreenState(
        backupFolder = exportManager.backupDir(context).absolutePath
    ))
    val state: StateFlow<ScreenState> = _state.asStateFlow()

    init {
        refreshBackupList()
    }

    fun refreshBackupList() {
        if (_state.value.busy) return
        _state.value = _state.value.copy(existingBackup = exportManager.listBackupFiles(context).firstOrNull())
    }

    fun exportData(destination: Uri? = null) {
        if (_state.value.busy) return
        _state.value = _state.value.copy(uiState = UiState.Exporting)
        viewModelScope.launch {
            try {
                val data = backupRepository.snapshot()
                val exported = withContext(Dispatchers.IO) {
                    if (destination == null) {
                        val file = exportManager.exportToFile(context, data)
                        file.absolutePath to file
                    } else {
                        checkNotNull(context.contentResolver.openOutputStream(destination, "wt")).bufferedWriter().use {
                            it.write(exportManager.toJson(data))
                        }
                        displayName(destination) to _state.value.existingBackup
                    }
                }
                _state.value = _state.value.copy(
                    uiState = UiState.ExportDone(exported.first, data.foodRecords.size),
                    existingBackup = exported.second
                )
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _state.value = _state.value.copy(uiState = UiState.Error("导出失败，请检查存储空间后重试"))
            }
        }
    }

    fun importData(backup: File) = restore { exportManager.readBackupFile(backup) }

    fun importData(backup: Uri) = restore { exportManager.readFromUri(context, backup) }

    internal suspend fun backupName(uri: Uri): String = withContext(Dispatchers.IO) { displayName(uri) }

    private fun displayName(uri: Uri): String = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
            if (it.moveToFirst()) it.getString(0) else null
        }
    }.getOrNull() ?: "所选 .fitness 文件"

    private fun restore(read: () -> FitnessExportData) {
        if (_state.value.busy) return
        _state.value = _state.value.copy(uiState = UiState.Importing)
        viewModelScope.launch {
            try {
                val data = withContext(Dispatchers.IO) { read() }
                backupRepository.restore(data)
                _state.value = _state.value.copy(uiState = UiState.ImportDone(data.foodRecords.size))
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _state.value = _state.value.copy(uiState = UiState.Error("导入失败，请检查备份文件是否完整且版本受支持"))
            }
        }
    }
}
