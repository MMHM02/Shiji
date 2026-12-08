package com.shiji.core.data.repository

import android.content.Context
import android.net.Uri
import com.shiji.core.common.i18n.tr
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileOutputStream
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

@Serializable
data class FitnessExportData(
    val version: Int = 1,
    val exportDate: String = "",
    val userProfile: UserProfileData? = null,
    val foodRecords: List<FoodRecordExportItem> = emptyList(),
    val healthMetrics: List<HealthMetricExportItem> = emptyList(),
    val cachedFoods: List<CachedFoodExportItem> = emptyList(),
    val aiProviders: List<AiProviderExportItem> = emptyList(),
    val appState: AppMigrationData? = null
)
const val CURRENT_BACKUP_VERSION = 2
const val FULL_MIGRATION_BACKUP_VERSION = 3

@Serializable
data class AppMigrationData(
    val isDarkTheme: Boolean? = null,
    val userName: String? = null,
    val userAvatar: String? = null,
    val avatarPngBase64: String? = null,
    val exerciseGoalKcal: Int? = null,
    val waterGoalMl: Int? = null,
    val dailyCaloriesTarget: Int? = null,
    val goalType: String? = null,
    val preferenceStrings: Map<String, String> = emptyMap(),
    val appearancePrefs: Map<String, String> = emptyMap(),
    val healthJournalJson: String? = null,
    val encryptedHealthJournalBase64: String? = null
)

@Serializable data class UserProfileData(
    val heightCm: Double?, val weightKg: Double?, val goalType: String,
    val dailyCalories: Double, val proteinTarget: Double, val carbsTarget: Double, val fatTarget: Double,
    val targetWeightKg: Double? = null
)
@Serializable data class FoodRecordExportItem(
    val mealType: String, val recordDate: String, val recordTime: String,
    val foodName: String, val portion: Double, val portionUnit: String,
    val calories: Double, val proteinGrams: Double, val carbsGrams: Double, val fatGrams: Double,
    val source: String, val note: String?, val fiberGrams: Double = 0.0, val aiModel: String? = null,
    val reportOwner: String? = null
)
@Serializable data class HealthMetricExportItem(
    val metricType: String, val value: Double, val unit: String,
    val recordDate: String, val recordTime: String, val source: String, val note: String? = null
)
@Serializable data class CachedFoodExportItem(
    val name: String, val caloriesPer100g: Double,
    val proteinPer100g: Double, val carbsPer100g: Double, val fatPer100g: Double,
    val defaultPortion: Double = 100.0, val defaultUnit: String = "g", val useCount: Int = 0
)
@Serializable data class AiProviderExportItem(
    val id: String, val displayName: String, val baseUrl: String,
    val isEnabled: Boolean, val defaultVisionModel: String?, val defaultChatModel: String?
)

class DataExportManager {

    private val json = Json { prettyPrint = true; ignoreUnknownKeys = true; encodeDefaults = true }

    fun toJson(data: FitnessExportData): String = json.encodeToString(data)
    fun fromJson(jsonString: String): FitnessExportData = json.decodeFromString(jsonString)

    fun readFromUri(context: Context, uri: Uri): FitnessExportData =
        validateBackup(requireNotNull(context.contentResolver.openInputStream(uri)).bufferedReader().use { it.readText() })

    /** Backup folder — inside Android/data, accessible via file manager. */
    fun backupDir(context: Context): File {
        val dir = context.getExternalFilesDir(null) ?: context.filesDir
        return File(dir, "ShiJi").also { it.mkdirs() }
    }

    fun exportToFile(context: Context, data: FitnessExportData): File =
        exportToDirectory(backupDir(context), data)

    internal fun exportToDirectory(directory: File, data: FitnessExportData): File = synchronized(exportLock) {
        val previousExports = listBackupFiles(directory).filter { it.name.startsWith("shiji_backup_") }
        val stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"))
        val temporary = File.createTempFile("shiji_backup_${stamp}_", ".tmp", directory)
        try {
            FileOutputStream(temporary).use { output ->
                output.write(toJson(data).toByteArray(Charsets.UTF_8))
                output.fd.sync()
            }
            check(readBackupFile(temporary) == data)
            val file = File(directory, "${temporary.nameWithoutExtension}.fitness")
            Files.move(temporary.toPath(), file.toPath(), StandardCopyOption.ATOMIC_MOVE)
            previousExports.forEach { it.delete() }
            file
        } finally {
            temporary.delete()
        }
    }

    /** List .fitness files in the backup folder (typically 0 or 1). */
    fun listBackupFiles(context: Context): List<File> =
        listBackupFiles(backupDir(context))

    private fun listBackupFiles(directory: File): List<File> =
        directory.listFiles { f -> f.isFile && f.extension == "fitness" }.orEmpty()
            .sortedWith(compareByDescending<File> { it.lastModified() }.thenByDescending { it.name })

    /** Read a .fitness file from the backup folder. */
    fun readBackupFile(file: File): FitnessExportData =
        validateBackup(file.readText())

    private fun validateBackup(content: String): FitnessExportData {
        val data = fromJson(content)
        require(data.version in 1..FULL_MIGRATION_BACKUP_VERSION) {
            tr("不支持此备份版本", "不支援此備份版本", "Unsupported backup version", "このバックアップバージョンには対応していません", "Versión de respaldo no compatible", "Version de sauvegarde non prise en charge")
        }
        LocalDateTime.parse(data.exportDate, DateTimeFormatter.ISO_LOCAL_DATE_TIME)
        if (data.version >= 2) {
            val fields = json.parseToJsonElement(content) as kotlinx.serialization.json.JsonObject
            require(listOf("foodRecords", "healthMetrics", "cachedFoods", "userProfile").all(fields::containsKey)) {
                tr("备份缺少必要的数据字段", "備份缺少必要的資料欄位", "Backup is missing required fields", "バックアップに必要なデータ項目が不足しています", "Faltan campos obligatorios en la copia", "Champs requis manquants dans la sauvegarde")
            }
        }
        return data
    }

    private companion object {
        val exportLock = Any()
    }
}
