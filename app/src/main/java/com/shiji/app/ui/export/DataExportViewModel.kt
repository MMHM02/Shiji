package com.shiji.app.ui.export

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.util.Base64
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shiji.app.ui.profile.AccountAppearancePreferences
import com.shiji.core.common.i18n.tr
import com.shiji.core.common.security.EncryptedKeyStore
import com.shiji.core.data.database.ShiJiDatabase
import com.shiji.core.data.datastore.UserPreferences
import com.shiji.core.data.repository.AppMigrationData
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
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import javax.inject.Inject

private const val MAX_IMPORT_BYTES = 64 * 1024 * 1024

@HiltViewModel
class DataExportViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    database: ShiJiDatabase,
    private val userPreferences: UserPreferences,
    private val encryptedKeyStore: EncryptedKeyStore
) : ViewModel() {

    private val backupRepository = BackupRepository(database)
    private val exportManager = DataExportManager()

    sealed interface UiState {
        data object Idle : UiState
        data object Exporting : UiState
        data class ExportDone(
            val locationLabel: String,
            val recordCount: Int,
            val shareUri: Uri?,
            val includesHealthJournal: Boolean
        ) : UiState
        data object Importing : UiState
        data class ImportDone(
            val recordCount: Int,
            val includesHealthJournal: Boolean,
            val includesAppPrefs: Boolean
        ) : UiState
        data class Error(val message: String) : UiState
    }

    sealed interface StagedBackup {
        val displayName: String

        data class Fitness(
            override val displayName: String,
            val data: FitnessExportData,
            val hasPlainHealthJournal: Boolean,
            val hasEncryptedHealthJournal: Boolean
        ) : StagedBackup

        data class StandaloneHealth(
            override val displayName: String,
            val bytes: ByteArray
        ) : StagedBackup
    }

    data class ScreenState(
        val uiState: UiState = UiState.Idle,
        val existingBackup: File? = null,
        val supportsHealthJournal: Boolean = false,
        val hasHealthJournalData: Boolean = false,
        val stagedBackup: StagedBackup? = null
    ) {
        val busy: Boolean
            get() = uiState == UiState.Exporting || uiState == UiState.Importing
    }

    private val _state = MutableStateFlow(
        ScreenState(
            supportsHealthJournal = EditionBackupBridge.supportsHealthJournalBackup,
            hasHealthJournalData = EditionBackupBridge.hasHealthJournalData(context)
        )
    )
    val state: StateFlow<ScreenState> = _state.asStateFlow()

    init {
        refreshBackupList()
    }

    fun refreshBackupList() {
        if (_state.value.busy) return
        _state.value = _state.value.copy(
            existingBackup = exportManager.listBackupFiles(context).firstOrNull(),
            hasHealthJournalData = EditionBackupBridge.hasHealthJournalData(context)
        )
    }

    fun exportToDownloads(healthPassword: CharArray? = null) {
        if (_state.value.busy) {
            healthPassword?.fill('\u0000')
            return
        }
        _state.value = _state.value.copy(uiState = UiState.Exporting)
        viewModelScope.launch {
            try {
                val (data, includesHealth) = buildExportPayload(healthPassword)
                val jsonText = exportManager.toJson(data)
                val stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"))
                val fileName = "shiji_backup_$stamp.fitness"
                val (label, shareUri) = withContext(Dispatchers.IO) {
                    val cacheShareUri = writeShareCopy(fileName, jsonText)
                    val savedLabel = writeToPublicDownloads(fileName, jsonText) ?: tr(
                        "已准备就绪（可通过下方分享或另存保存）",
                        "已準備就緒（可透過下方分享或另存儲存）",
                        "Ready (use Share or Save As below)",
                        "準備完了（下の「共有」または「名前を付けて保存」を利用できます）",
                        "Listo (puedes compartir o guardar como)",
                        "Prêt (utilisez Partager ou Enregistrer sous)"
                    )
                    savedLabel to cacheShareUri
                }
                _state.value = _state.value.copy(
                    uiState = UiState.ExportDone(
                        locationLabel = label,
                        recordCount = data.foodRecords.size,
                        shareUri = shareUri,
                        includesHealthJournal = includesHealth
                    )
                )
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _state.value = _state.value.copy(
                    uiState = UiState.Error(
                        tr(
                            "导出失败，请检查存储空间后重试",
                            "匯出失敗，請檢查儲存空間後重試",
                            "Export failed. Check available storage and try again.",
                            "エクスポートに失敗しました。空き容量を確認して再試行してください。",
                            "Error al exportar. Revisa el espacio disponible e inténtalo de nuevo.",
                            "Échec de l'exportation. Vérifiez l'espace de stockage et réessayez."
                        )
                    )
                )
            } finally {
                healthPassword?.fill('\u0000')
            }
        }
    }

    fun exportData(destination: Uri? = null, healthPassword: CharArray? = null) {
        if (_state.value.busy) {
            healthPassword?.fill('\u0000')
            return
        }
        _state.value = _state.value.copy(uiState = UiState.Exporting)
        viewModelScope.launch {
            try {
                val (data, includesHealth) = buildExportPayload(healthPassword)
                val jsonText = exportManager.toJson(data)
                val stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"))
                val (label, shareUri, existing) = withContext(Dispatchers.IO) {
                    if (destination == null) {
                        val file = exportManager.exportToFile(context, data)
                        Triple(file.absolutePath, writeShareCopy(file.name, jsonText), file)
                    } else {
                        checkNotNull(context.contentResolver.openOutputStream(destination, "wt")).bufferedWriter().use {
                            it.write(jsonText)
                        }
                        val name = displayName(destination)
                        Triple(
                            tr(
                                "已保存到：$name",
                                "已儲存至：$name",
                                "Saved to: $name",
                                "保存先：$name",
                                "Guardado en: $name",
                                "Enregistré dans : $name"
                            ),
                            writeShareCopy(name, jsonText),
                            _state.value.existingBackup
                        )
                    }
                }
                _state.value = _state.value.copy(
                    uiState = UiState.ExportDone(label, data.foodRecords.size, shareUri, includesHealth),
                    existingBackup = existing
                )
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _state.value = _state.value.copy(
                    uiState = UiState.Error(
                        tr(
                            "导出失败，请检查存储空间后重试",
                            "匯出失敗，請檢查儲存空間後重試",
                            "Export failed. Check available storage and try again.",
                            "エクスポートに失敗しました。空き容量を確認して再試行してください。",
                            "Error al exportar. Revisa el espacio disponible e inténtalo de nuevo.",
                            "Échec de l'exportation. Vérifiez l'espace de stockage et réessayez."
                        )
                    )
                )
            } finally {
                healthPassword?.fill('\u0000')
            }
        }
    }

    fun stageImportFromUri(uri: Uri) {
        if (_state.value.busy) return
        viewModelScope.launch {
            try {
                val staged = withContext(Dispatchers.IO) {
                    val bytes = readUriBytes(uri)
                    val name = displayName(uri)
                    parseStagedBytes(name, bytes)
                }
                _state.value = _state.value.copy(stagedBackup = staged, uiState = UiState.Idle)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _state.value = _state.value.copy(
                    stagedBackup = null,
                    uiState = UiState.Error(
                        tr(
                            "无法读取所选文件，请确认它是食记导出的 .fitness 或 .shjh 备份",
                            "無法讀取所選檔案，請確認它是食記匯出的 .fitness 或 .shjh 備份",
                            "Could not read the selected file. Make sure it is a .fitness or .shjh backup exported by ShiJi.",
                            "選択したファイルを読み込めません。食記からエクスポートした .fitness または .shjh バックアップか確認してください。",
                            "No se pudo leer el archivo. Asegúrate de que sea una copia .fitness o .shjh exportada por ShiJi.",
                            "Impossible de lire le fichier. Vérifiez qu'il s'agit d'une sauvegarde .fitness ou .shjh exportée par ShiJi."
                        )
                    )
                )
            }
        }
    }

    fun stageImportFromFile(file: File) {
        if (_state.value.busy) return
        viewModelScope.launch {
            try {
                val staged = withContext(Dispatchers.IO) {
                    parseStagedBytes(file.name, file.readBytes())
                }
                _state.value = _state.value.copy(stagedBackup = staged, uiState = UiState.Idle)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _state.value = _state.value.copy(
                    stagedBackup = null,
                    uiState = UiState.Error(
                        tr(
                            "无法读取备份文件，请检查文件是否完整",
                            "無法讀取備份檔案，請檢查檔案是否完整",
                            "Could not read the backup file. Check that it is complete.",
                            "バックアップファイルを読み込めません。ファイルが破損していないか確認してください。",
                            "No se pudo leer el archivo de copia. Verifica que esté completo.",
                            "Impossible de lire le fichier de sauvegarde. Vérifiez qu'il est intact."
                        )
                    )
                )
            }
        }
    }

    fun dismissStagedImport() {
        _state.value = _state.value.copy(stagedBackup = null)
    }

    fun confirmStagedImport(healthPassword: CharArray? = null, onAppearanceRestored: () -> Unit = {}) {
        val staged = _state.value.stagedBackup ?: run {
            healthPassword?.fill('\u0000')
            return
        }
        if (_state.value.busy) {
            healthPassword?.fill('\u0000')
            return
        }
        _state.value = _state.value.copy(uiState = UiState.Importing)
        viewModelScope.launch {
            try {
                when (staged) {
                    is StagedBackup.StandaloneHealth -> {
                        val pwd = healthPassword?.takeIf { it.isNotEmpty() }
                            ?: throw IllegalArgumentException(
                                tr(
                                    "请输入健康备份密码",
                                    "請輸入健康備份密碼",
                                    "Enter the health backup password",
                                    "健康バックアップのパスワードを入力してください",
                                    "Introduce la contraseña de la copia de salud",
                                    "Saisissez le mot de passe de la sauvegarde santé"
                                )
                            )
                        withContext(Dispatchers.IO) {
                            EditionBackupBridge.restoreStandaloneHealthBackup(context, staged.bytes, pwd)
                        }
                        _state.value = _state.value.copy(
                            stagedBackup = null,
                            hasHealthJournalData = EditionBackupBridge.hasHealthJournalData(context),
                            uiState = UiState.ImportDone(
                                recordCount = 0,
                                includesHealthJournal = true,
                                includesAppPrefs = false
                            )
                        )
                    }
                    is StagedBackup.Fitness -> {
                        val data = staged.data
                        val owner = currentAccountUsername()
                        backupRepository.restore(data, fallbackOwner = owner)
                        var restoredPrefs = false
                        var restoredHealth = false
                        data.appState?.let { migration ->
                            val avatarPath = withContext(Dispatchers.IO) {
                                migration.avatarPngBase64?.let { saveRestoredAvatar(it) }
                            }
                            userPreferences.restoreMigrationSnapshot(
                                snapshot = UserPreferences.MigrationPrefsSnapshot(
                                    isDarkTheme = migration.isDarkTheme,
                                    userName = migration.userName,
                                    userAvatar = migration.userAvatar,
                                    exerciseGoalKcal = migration.exerciseGoalKcal,
                                    waterGoalMl = migration.waterGoalMl,
                                    dailyCaloriesTarget = migration.dailyCaloriesTarget,
                                    goalType = migration.goalType,
                                    stringEntries = migration.preferenceStrings
                                ),
                                restoredAvatarPath = avatarPath,
                                activeOwner = owner
                            )
                            restoreAppearancePrefs(migration.appearancePrefs)
                            restoredPrefs = true
                            val plainHealth = migration.healthJournalJson
                            val encryptedHealth = migration.encryptedHealthJournalBase64
                            if (EditionBackupBridge.supportsHealthJournalBackup) {
                                restoredHealth = when {
                                    plainHealth != null -> withContext(Dispatchers.IO) {
                                        EditionBackupBridge.restorePlainHealthJournalJson(context, plainHealth)
                                    }
                                    encryptedHealth != null && healthPassword != null && healthPassword.isNotEmpty() ->
                                        withContext(Dispatchers.IO) {
                                            EditionBackupBridge.restoreEncryptedHealthJournal(context, encryptedHealth, healthPassword)
                                        }
                                    else -> false
                                }
                            }
                        }
                        if (restoredPrefs) onAppearanceRestored()
                        _state.value = _state.value.copy(
                            stagedBackup = null,
                            hasHealthJournalData = EditionBackupBridge.hasHealthJournalData(context),
                            uiState = UiState.ImportDone(
                                recordCount = data.foodRecords.size,
                                includesHealthJournal = restoredHealth,
                                includesAppPrefs = restoredPrefs
                            )
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _state.value = _state.value.copy(
                    uiState = UiState.Error(
                        tr(
                            "导入失败，请检查文件是否完整或加密密码是否正确",
                            "匯入失敗，請檢查檔案是否完整或加密密碼是否正確",
                            "Import failed. Check that the file is intact and the encryption password is correct.",
                            "インポートに失敗しました。ファイルが破損していないか、暗号化パスワードが正しいか確認してください。",
                            "Error al importar. Verifica que el archivo esté completo y que la contraseña sea correcta.",
                            "Échec de l'importation. Vérifiez que le fichier est intact et le mot de passe correct."
                        )
                    )
                )
            } finally {
                healthPassword?.fill('\u0000')
            }
        }
    }

    fun shareIntentFor(uri: Uri): Intent = Intent(Intent.ACTION_SEND).apply {
        type = "application/octet-stream"
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }

    private suspend fun buildExportPayload(healthPassword: CharArray?): Pair<FitnessExportData, Boolean> {
        val prefsSnapshot = userPreferences.exportMigrationSnapshot()
        val avatarBase64 = withContext(Dispatchers.IO) {
            val localPath = prefsSnapshot.userAvatar?.let { raw ->
                when {
                    raw.startsWith("/") -> raw
                    raw.startsWith("file://") -> Uri.parse(raw).path
                    else -> null
                }
            }
            localPath?.let { path ->
                val file = File(path)
                if (file.isFile && file.length() in 1L..(8L * 1024 * 1024)) {
                    Base64.encodeToString(file.readBytes(), Base64.NO_WRAP)
                } else null
            }
        }
        val usePasswordForHealth = healthPassword != null && healthPassword.isNotEmpty()
        val healthEncrypted = if (usePasswordForHealth && EditionBackupBridge.supportsHealthJournalBackup) {
            withContext(Dispatchers.IO) {
                EditionBackupBridge.exportEncryptedHealthJournal(context, healthPassword!!)
            }
        } else null
        val healthPlain = if (!usePasswordForHealth && EditionBackupBridge.supportsHealthJournalBackup) {
            withContext(Dispatchers.IO) {
                EditionBackupBridge.exportPlainHealthJournalJson(context)
            }
        } else null
        val migration = AppMigrationData(
            isDarkTheme = prefsSnapshot.isDarkTheme,
            userName = prefsSnapshot.userName,
            userAvatar = prefsSnapshot.userAvatar,
            avatarPngBase64 = avatarBase64,
            exerciseGoalKcal = prefsSnapshot.exerciseGoalKcal,
            waterGoalMl = prefsSnapshot.waterGoalMl,
            dailyCaloriesTarget = prefsSnapshot.dailyCaloriesTarget,
            goalType = prefsSnapshot.goalType,
            preferenceStrings = prefsSnapshot.stringEntries,
            appearancePrefs = exportAppearancePrefs(),
            healthJournalJson = healthPlain,
            encryptedHealthJournalBase64 = healthEncrypted
        )
        return backupRepository.snapshot(migration) to (healthPlain != null || healthEncrypted != null)
    }

    private fun parseStagedBytes(name: String, bytes: ByteArray): StagedBackup {
        if (EditionBackupBridge.isStandaloneHealthBackup(bytes)) {
            return StagedBackup.StandaloneHealth(name, bytes)
        }
        val data = exportManager.fromJson(bytes.toString(Charsets.UTF_8))
        val tempFile = File(context.cacheDir, "staged_validate.fitness")
        val validated = try {
            tempFile.writeBytes(bytes)
            exportManager.readBackupFile(tempFile)
        } finally {
            tempFile.delete()
        }
        val hasPlain = validated.appState?.healthJournalJson != null
        val hasEncrypted = validated.appState?.encryptedHealthJournalBase64 != null
        return StagedBackup.Fitness(
            displayName = name,
            data = data.copy(
                version = validated.version,
                exportDate = validated.exportDate,
                userProfile = validated.userProfile,
                foodRecords = validated.foodRecords,
                healthMetrics = validated.healthMetrics,
                cachedFoods = validated.cachedFoods,
                aiProviders = validated.aiProviders,
                appState = validated.appState
            ),
            hasPlainHealthJournal = hasPlain,
            hasEncryptedHealthJournal = hasEncrypted
        )
    }

    private fun readUriBytes(uri: Uri): ByteArray {
        val input = checkNotNull(context.contentResolver.openInputStream(uri)) {
            tr("无法打开文件", "無法開啟檔案", "Unable to open file", "ファイルを開けません", "No se pudo abrir el archivo", "Impossible d'ouvrir le fichier")
        }
        return input.use { stream ->
            val out = ByteArrayOutputStream()
            val buf = ByteArray(8192)
            var total = 0
            while (true) {
                val read = stream.read(buf)
                if (read == -1) break
                total += read
                if (total > MAX_IMPORT_BYTES) {
                    throw IOException(tr("备份文件过大", "備份檔案過大", "Backup file is too large", "バックアップファイルが大きすぎます", "El archivo de copia es demasiado grande", "Le fichier de sauvegarde est trop volumineux"))
                }
                out.write(buf, 0, read)
            }
            out.toByteArray()
        }
    }

    private fun writeShareCopy(fileName: String, content: String): Uri? = runCatching {
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        exportDir.listFiles()?.forEach { it.delete() }
        val file = File(exportDir, if (fileName.endsWith(".fitness")) fileName else "$fileName.fitness")
        file.writeText(content, Charsets.UTF_8)
        FileProvider.getUriForFile(context, "${context.packageName}.files", file)
    }.getOrNull()

    private fun writeToPublicDownloads(fileName: String, content: String): String? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                put(MediaStore.Downloads.MIME_TYPE, "application/octet-stream")
                put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/ShiJi")
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: return null
            try {
                checkNotNull(resolver.openOutputStream(uri, "wt")).use {
                    it.write(content.toByteArray(Charsets.UTF_8))
                }
                values.clear()
                values.put(MediaStore.Downloads.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                return tr(
                    "已保存到：下载/ShiJi/$fileName",
                    "已儲存至：下載/ShiJi/$fileName",
                    "Saved to: Downloads/ShiJi/$fileName",
                    "保存先：ダウンロード/ShiJi/$fileName",
                    "Guardado en: Descargas/ShiJi/$fileName",
                    "Enregistré dans : Téléchargements/ShiJi/$fileName"
                )
            } catch (e: Exception) {
                runCatching { resolver.delete(uri, null, null) }
                throw e
            }
        }
        return runCatching {
            @Suppress("DEPRECATION")
            val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "ShiJi")
                .apply { mkdirs() }
            val out = File(dir, fileName)
            out.writeText(content, Charsets.UTF_8)
            tr(
                "已保存到：下载/ShiJi/$fileName",
                "已儲存至：下載/ShiJi/$fileName",
                "Saved to: Downloads/ShiJi/$fileName",
                "保存先：ダウンロード/ShiJi/$fileName",
                "Guardado en: Descargas/ShiJi/$fileName",
                "Enregistré dans : Téléchargements/ShiJi/$fileName"
            )
        }.getOrNull()
    }

    private fun saveRestoredAvatar(base64: String): String? = runCatching {
        val bytes = Base64.decode(base64, Base64.DEFAULT)
        if (bytes.isEmpty()) return null
        val target = File.createTempFile("avatar-", ".png", context.filesDir)
        target.writeBytes(bytes)
        target.absolutePath
    }.getOrNull()

    private fun exportAppearancePrefs(): Map<String, String> {
        val prefs = context.getSharedPreferences("shiji_card_delivery", Context.MODE_PRIVATE)
        val allowedPrefixes = listOf("theme:", "metric:", "tone:", "launcher:", "seen:", "years:")
        return prefs.all.entries.mapNotNull { (key, value) ->
            when {
                value is String && allowedPrefixes.any { key.startsWith(it) } -> key to value
                value is Boolean && key.startsWith("seen:") -> key to "bool:$value"
                value is Set<*> && key.startsWith("years:") ->
                    key to "set:" + value.filterIsInstance<String>().joinToString(",")
                else -> null
            }
        }.toMap()
    }

    private fun restoreAppearancePrefs(entries: Map<String, String>) {
        if (entries.isEmpty()) return
        val prefs = context.getSharedPreferences("shiji_card_delivery", Context.MODE_PRIVATE)
        val allowedPrefixes = listOf("theme:", "metric:", "tone:", "launcher:", "seen:", "years:")
        val activeOwner = currentAccountUsername() ?: ":debug-guest:"
        prefs.edit().apply {
            entries.forEach { (key, value) ->
                if (allowedPrefixes.any { key.startsWith(it) }) {
                    when {
                        value.startsWith("bool:") -> putBoolean(key, value.removePrefix("bool:").toBoolean())
                        value.startsWith("set:") -> {
                            val set = value.removePrefix("set:").split(',').filter { it.isNotBlank() }.toSet()
                            putStringSet(key, set)
                        }
                        else -> putString(key, value)
                    }
                }
            }
            // Mirror theme/launcher/metric/tone keys to active owner if exported under a different owner.
            val themeKey = "theme:$activeOwner"
            if (themeKey !in entries) {
                entries.entries.firstOrNull { it.key.startsWith("theme:") }?.let { (srcKey, srcVal) ->
                    val srcOwner = srcKey.removePrefix("theme:")
                    putString(themeKey, srcVal)
                    entries["launcher:$srcOwner"]?.let { putString("launcher:$activeOwner", it) }
                    entries.forEach { (k, v) ->
                        if (k.startsWith("metric:$srcOwner:")) {
                            putString("metric:$activeOwner:${k.removePrefix("metric:$srcOwner:")}", v)
                        } else if (k.startsWith("tone:$srcOwner:")) {
                            putString("tone:$activeOwner:${k.removePrefix("tone:$srcOwner:")}", v)
                        }
                    }
                }
            }
        }.apply()
        val appearance = context.getSharedPreferences(AccountAppearancePreferences, Context.MODE_PRIVATE)
        if (!appearance.contains("overview_variant")) {
            appearance.edit().putInt("overview_variant", 0).apply()
        }
    }

    private fun currentAccountUsername(): String? = runCatching {
        encryptedKeyStore.accountSession()?.let(::JSONObject)
            ?.takeIf { it.optLong("expires_at") > System.currentTimeMillis() }
            ?.optString("username")?.takeIf { it.isNotBlank() }
    }.getOrNull()

    private fun displayName(uri: Uri): String = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
            if (it.moveToFirst()) it.getString(0) else null
        }
    }.getOrNull() ?: uri.lastPathSegment?.substringAfterLast('/')
        ?: tr("所选备份文件", "所選備份檔案", "Selected backup file", "選択したバックアップファイル", "Archivo seleccionado", "Fichier sélectionné")
}
