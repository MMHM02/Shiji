package com.shiji.core.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.shiji.core.data.database.ShiJiDatabase
import com.shiji.core.data.repository.BackupRepository
import com.shiji.core.data.repository.CachedFoodExportItem
import com.shiji.core.data.repository.DataExportManager
import com.shiji.core.data.repository.FitnessExportData
import com.shiji.core.data.repository.FoodRecordExportItem
import com.shiji.core.data.repository.HealthMetricExportItem
import com.shiji.core.data.repository.UserProfileData
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BackupRestoreTest {
    private lateinit var db: ShiJiDatabase
    private lateinit var repository: BackupRepository
    private val date = "2026-07-14"
    private val meal = FoodRecordExportItem(
        "LUNCH", date, "12:00", "盖饭", 1.0, "份",
        480.0, 26.5, 50.0, 12.0, "MANUAL", null
    )
    private val backup = FitnessExportData(
        version = 2,
        exportDate = "${date}T12:00:00",
        foodRecords = listOf(meal, meal),
        healthMetrics = listOf(HealthMetricExportItem("WATER", 650.0, "ml", date, "09:00", "MANUAL")),
        cachedFoods = listOf(CachedFoodExportItem("盖饭", 240.0, 13.25, 25.0, 6.0, 0.5, "份")),
        userProfile = UserProfileData(null, null, "MAINTAIN", 2000.0, 80.0, 250.0, 65.0, 70.0)
    )

    @Before
    fun setup() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(), ShiJiDatabase::class.java
        ).build()
        repository = BackupRepository(db)
    }

    @After
    fun close() = db.close()

    @Test
    fun repeatedRestoreReplacesExistingRecordsAndKeepsLegitimateEqualEntries() = runBlocking {
        repository.restore(backup.copy(foodRecords = listOf(meal.copy(foodName = "旧食物"))))
        val codec = DataExportManager()
        val decoded = codec.fromJson(codec.toJson(backup))
        repeat(2) { repository.restore(decoded) }

        assertEquals(backup, repository.snapshot().copy(exportDate = backup.exportDate))
        assertEquals(650.0, db.healthMetricDao().observeDailyWater(date).first()!!, 0.0)
    }

    @Test
    fun exerciseSessionsCanBeEditedDeletedAndRestoredIndividually() = runBlocking {
        val dao = db.healthMetricDao()
        val session = com.shiji.core.data.entity.HealthMetricEntity(metricType = "EXERCISE_KCAL",
            unit = "kcal", value = 100.0, recordDate = date, recordTime = "12:00")
        val firstId = dao.insert(session)
        val secondId = dao.insert(session.copy(value = 200.0))
        dao.insert(session.copy(recordDate = "2026-07-13"))
        val day = dao.getByTypeAndDateRange(session.metricType, date, date)
        assertEquals(300.0, day.first().sumOf { it.value }, 0.0)
        dao.update(session.copy(id = secondId, value = 250.0))
        val codec = DataExportManager()
        val saved = codec.fromJson(codec.toJson(repository.snapshot()))
        dao.deleteById(firstId)
        assertEquals(250.0, day.first().single().value, 0.0)
        repository.restore(saved)
        assertEquals(listOf(100.0, 250.0), day.first().map { it.value }.sorted())
    }

    @Test
    fun failedRestoreRollsBackEarlierWrites() = runBlocking {
        repository.restore(backup)
        db.openHelper.writableDatabase.execSQL(
            """
            CREATE TRIGGER fail_backup_insert BEFORE INSERT ON cached_food_items
            WHEN NEW.name = 'invalid'
            BEGIN SELECT RAISE(ABORT, 'simulated write failure'); END
            """.trimIndent()
        )
        val failure = runCatching {
            repository.restore(
                backup.copy(foodRecords = emptyList(), cachedFoods = backup.cachedFoods.map { it.copy(name = "invalid") })
            )
        }
        assertTrue(failure.isFailure)
        assertEquals(backup, repository.snapshot().copy(exportDate = backup.exportDate))

        repository.restore(backup.copy(userProfile = null))
        assertNull(db.userGoalDao().getGoal().first())
    }

    @Test
    fun restoredDataPersistsAfterDeletingSourceFileAndCanReExport() = runBlocking {
        val tempDir = ApplicationProvider.getApplicationContext<android.content.Context>().cacheDir
        val codec = DataExportManager()
        val sourceFile = java.io.File(tempDir, "temp_import_test.fitness")
        val withOwner = backup.copy(
            foodRecords = listOf(meal.copy(reportOwner = "alice"))
        )
        sourceFile.writeText(codec.toJson(withOwner))

        val loaded = codec.readBackupFile(sourceFile)
        repository.restore(loaded)
        assertTrue(sourceFile.delete())

        val reExported = repository.snapshot()
        assertEquals(withOwner.foodRecords, reExported.foodRecords)
        assertEquals(withOwner.healthMetrics, reExported.healthMetrics)
        assertEquals(withOwner.cachedFoods, reExported.cachedFoods)
        assertEquals(withOwner.userProfile, reExported.userProfile)
    }
}
