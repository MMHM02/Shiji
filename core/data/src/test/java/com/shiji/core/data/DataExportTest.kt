package com.shiji.core.data

import com.shiji.core.data.entity.CachedFoodItemEntity
import com.shiji.core.data.repository.*
import java.io.File
import java.time.format.DateTimeParseException
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class DataExportTest {

    private val manager = DataExportManager()
    @get:Rule val folder = TemporaryFolder()

    @Test
    fun `serialize and deserialize fitness data`() {
        val original = FitnessExportData(
            version = 1,
            exportDate = "2026-07-14",
            userProfile = UserProfileData(
                heightCm = 175.0, weightKg = 72.0, goalType = "LOSE_SLOW",
                dailyCalories = 1800.0, proteinTarget = 120.0, carbsTarget = 200.0, fatTarget = 60.0
            ),
            foodRecords = listOf(
                FoodRecordExportItem(
                    mealType = "BREAKFAST", recordDate = "2026-07-14", recordTime = "08:30",
                    foodName = "牛奶面包", portion = 200.0, portionUnit = "g",
                    calories = 350.0, proteinGrams = 12.0, carbsGrams = 45.0, fatGrams = 8.0,
                    source = "MANUAL", note = null
                )
            ),
            healthMetrics = listOf(
                HealthMetricExportItem("WEIGHT", 72.0, "kg", "2026-07-14", "08:00", "MANUAL")
            )
        )

        val json = manager.toJson(original)
        assertTrue(json.contains("LOSE_SLOW"))
        assertTrue(json.contains("牛奶面包"))

        val restored = manager.fromJson(json)
        assertEquals(1, restored.version)
        assertEquals("2026-07-14", restored.exportDate)
        assertEquals(175.0, restored.userProfile?.heightCm ?: 0.0, 0.01)
        assertEquals(1, restored.foodRecords.size)
        assertEquals("牛奶面包", restored.foodRecords[0].foodName)
        assertEquals(1, restored.healthMetrics.size)
        assertEquals(72.0, restored.healthMetrics[0].value, 0.01)
    }

    @Test
    fun `empty export data serializes correctly`() {
        val data = FitnessExportData(exportDate = "2026-01-01")
        val json = manager.toJson(data)
        val restored = manager.fromJson(json)
        assertEquals(1, restored.version)
        assertNull(restored.userProfile)
        assertTrue(restored.foodRecords.isEmpty())
    }

    @Test
    fun `rejected export leaves the previous backup readable`() {
        val previous = FitnessExportData(version = 2, exportDate = "2026-07-14T08:00:00")
        val file = manager.exportToDirectory(folder.root, previous)

        assertThrows(DateTimeParseException::class.java) {
            manager.exportToDirectory(folder.root, previous.copy(exportDate = ""))
        }

        assertEquals(previous, manager.readBackupFile(file))
        assertEquals(listOf(file.name), folder.root.list()!!.toList())
        val replacement = previous.copy(exportDate = "2026-07-14T09:00:00")
        val newFile = manager.exportToDirectory(folder.root, replacement)
        assertFalse(file.exists())
        assertEquals(replacement, manager.readBackupFile(newFile))
    }

    @Test
    fun `old backup has a portion fallback and incomplete new backup is rejected`() {
        val file = File(folder.root, "legacy.fitness")
        file.writeText("""
            {
              "exportDate":"2026-07-14T08:00:00",
              "cachedFoods":[{"name":"米饭","caloriesPer100g":116,"proteinPer100g":2,"carbsPer100g":25,"fatPer100g":0}]
            }
        """.trimIndent())
        val cached = manager.readBackupFile(file).cachedFoods.single()
        assertEquals(100.0, cached.defaultPortion, 0.0)
        assertEquals("g", cached.defaultUnit)
        file.writeText("""{"version":2,"exportDate":"2026-07-14T08:00:00","foodRecords":[]}""")
        assertThrows(IllegalArgumentException::class.java) { manager.readBackupFile(file) }
    }

    @Test
    fun `saved portion is the nutrition baseline for serving and gram units`() {
        val meal = CachedFoodItemEntity(
            name = "盖饭", defaultPortion = 1.0, defaultUnit = "份",
            caloriesPer100g = 480.0, proteinPer100g = 26.5, carbsPer100g = 50.0, fatPer100g = 12.0
        )
        assertEquals(480.0, meal.nutritionForPortion(1.0).calories, 0.0)
        assertEquals(
            CachedFoodItemEntity.PortionNutrition(240.0, 13.25, 25.0, 6.0),
            meal.nutritionForPortion(0.5)
        )
        val gramBased = meal.copy(defaultPortion = 200.0, defaultUnit = "g")
        assertEquals(480.0, gramBased.nutritionForPortion(200.0).calories, 0.0)
        assertEquals(240.0, gramBased.nutritionForPortion(100.0).calories, 0.0)
    }

    @Test
    fun `version 3 full migration backup survives source file deletion`() {
        val full = FitnessExportData(
            version = FULL_MIGRATION_BACKUP_VERSION,
            exportDate = "2026-12-06T23:50:00",
            userProfile = UserProfileData(170.0, 60.0, "MAINTAIN", 2000.0, 80.0, 220.0, 60.0, 58.0),
            foodRecords = listOf(
                FoodRecordExportItem(
                    mealType = "DINNER", recordDate = "2026-12-06", recordTime = "19:00",
                    foodName = "鸡胸肉沙拉", portion = 1.0, portionUnit = "份",
                    calories = 420.0, proteinGrams = 38.0, carbsGrams = 20.0, fatGrams = 15.0,
                    source = "MANUAL", note = null, reportOwner = "shawn"
                )
            ),
            appState = AppMigrationData(
                isDarkTheme = true,
                userName = "Shawn",
                userAvatar = "🥗",
                exerciseGoalKcal = 400,
                waterGoalMl = 2200,
                preferenceStrings = mapOf("home_layout_v2_guest" to "overview,habits"),
                appearancePrefs = mapOf("theme:shawn" to "TransFlag"),
                encryptedHealthJournalBase64 = "U0hKSA=="
            )
        )
        val file = manager.exportToDirectory(folder.root, full)
        val decoded = manager.readBackupFile(file)
        assertEquals(full, decoded)
        assertTrue(file.delete())
        assertEquals("shawn", decoded.foodRecords.single().reportOwner)
        assertEquals(400, decoded.appState?.exerciseGoalKcal)
        assertEquals("U0hKSA==", decoded.appState?.encryptedHealthJournalBase64)
    }
}
