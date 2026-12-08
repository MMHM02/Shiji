package com.shiji.core.data.repository

import androidx.room.withTransaction
import com.shiji.core.data.database.ShiJiDatabase
import com.shiji.core.data.entity.CachedFoodItemEntity
import com.shiji.core.data.entity.FoodRecordEntity
import com.shiji.core.data.entity.HealthMetricEntity
import com.shiji.core.data.entity.UserGoalEntity
import kotlinx.coroutines.flow.first
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

class BackupRepository(private val database: ShiJiDatabase) {
    private val foods = database.foodRecordDao()
    private val metrics = database.healthMetricDao()
    private val goals = database.userGoalDao()
    private val library = database.cachedFoodDao()

    suspend fun snapshot(appState: AppMigrationData? = null): FitnessExportData = database.withTransaction {
        FitnessExportData(
            version = if (appState != null) FULL_MIGRATION_BACKUP_VERSION else CURRENT_BACKUP_VERSION,
            exportDate = LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME),
            userProfile = goals.getGoal().first()?.let {
                UserProfileData(
                    it.heightCm, it.currentWeightKg, it.goalType, it.dailyCalories,
                    it.proteinTargetGrams, it.carbsTargetGrams, it.fatTargetGrams, it.targetWeightKg
                )
            },
            foodRecords = foods.getAllForBackup().map {
                FoodRecordExportItem(
                    it.mealType, it.recordDate, it.recordTime, it.foodName, it.portion, it.portionUnit,
                    it.calories, it.proteinGrams, it.carbsGrams, it.fatGrams, it.source, it.note,
                    it.fiberGrams, it.aiModel, it.reportOwner
                )
            },
            healthMetrics = metrics.getAllForBackup().map {
                HealthMetricExportItem(it.metricType, it.value, it.unit, it.recordDate, it.recordTime, it.source, it.note)
            },
            cachedFoods = library.getAll().first().map {
                CachedFoodExportItem(
                    it.name, it.caloriesPer100g, it.proteinPer100g, it.carbsPer100g, it.fatPer100g,
                    it.defaultPortion, it.defaultUnit, it.useCount
                )
            },
            aiProviders = database.aiProviderDao().getAll().first().map {
                AiProviderExportItem(it.id, it.displayName, it.baseUrl, it.isEnabled, it.defaultVisionModel, it.defaultChatModel)
            },
            appState = appState
        )
    }

    suspend fun restore(data: FitnessExportData, fallbackOwner: String? = null) = database.withTransaction {
        foods.deleteAll()
        metrics.deleteAll()
        library.deleteAll()
        goals.delete()

        for (item in data.foodRecords) {
            foods.insert(
                FoodRecordEntity(
                    mealType = item.mealType, recordDate = item.recordDate, recordTime = item.recordTime,
                    foodName = item.foodName, portion = item.portion, portionUnit = item.portionUnit,
                    calories = item.calories, proteinGrams = item.proteinGrams, carbsGrams = item.carbsGrams,
                    fatGrams = item.fatGrams, source = item.source, note = item.note,
                    fiberGrams = item.fiberGrams, aiModel = item.aiModel,
                    reportOwner = item.reportOwner ?: fallbackOwner
                )
            )
        }
        for (item in data.healthMetrics) {
            metrics.insert(
                HealthMetricEntity(
                    metricType = item.metricType, value = item.value, unit = item.unit,
                    recordDate = item.recordDate, recordTime = item.recordTime,
                    source = item.source.ifBlank { "MANUAL" }, note = item.note
                )
            )
        }
        for (item in data.cachedFoods) {
            library.upsert(
                CachedFoodItemEntity(
                    name = item.name, caloriesPer100g = item.caloriesPer100g,
                    proteinPer100g = item.proteinPer100g, carbsPer100g = item.carbsPer100g,
                    fatPer100g = item.fatPer100g, defaultPortion = item.defaultPortion,
                    defaultUnit = item.defaultUnit, useCount = item.useCount
                )
            )
        }
        data.userProfile?.let {
            goals.upsert(
                UserGoalEntity(
                    heightCm = it.heightCm, currentWeightKg = it.weightKg, targetWeightKg = it.targetWeightKg,
                    goalType = it.goalType, dailyCalories = it.dailyCalories, proteinTargetGrams = it.proteinTarget,
                    carbsTargetGrams = it.carbsTarget, fatTargetGrams = it.fatTarget
                )
            )
        }
    }
}
