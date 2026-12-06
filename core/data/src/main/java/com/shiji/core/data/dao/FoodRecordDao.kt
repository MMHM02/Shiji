package com.shiji.core.data.dao

import androidx.room.*
import com.shiji.core.data.entity.FoodRecordEntity
import kotlinx.coroutines.flow.Flow

data class DietReportRow(val day: String, val food: String, val entries: Int, val kcal: Double)

@Dao
interface FoodRecordDao {
    @Query("""SELECT recordDate AS day, substr(trim(foodName),1,160) AS food, COUNT(*) AS entries,
        SUM(calories) AS kcal FROM food_records WHERE reportOwner = :owner
        AND recordDate BETWEEN :start AND :end AND trim(foodName) != ''
        GROUP BY recordDate, substr(trim(foodName),1,160) ORDER BY day, food""")
    fun reportRows(owner: String, start: String, end: String): Flow<List<DietReportRow>>

    @Query("SELECT * FROM food_records ORDER BY recordDate, recordTime, id")
    suspend fun getAllForBackup(): List<FoodRecordEntity>

    @Query("DELETE FROM food_records")
    suspend fun deleteAll()

    @Query("SELECT * FROM food_records WHERE recordDate = :date ORDER BY recordTime ASC")
    fun getRecordsByDate(date: String): Flow<List<FoodRecordEntity>>

    @Query("SELECT * FROM food_records WHERE recordDate BETWEEN :startDate AND :endDate ORDER BY recordDate ASC, recordTime ASC")
    fun getRecordsByDateRange(startDate: String, endDate: String): Flow<List<FoodRecordEntity>>

    @Query("SELECT * FROM food_records WHERE recordDate = :date AND mealType = :mealType ORDER BY recordTime ASC")
    fun getRecordsByDateAndMeal(date: String, mealType: String): Flow<List<FoodRecordEntity>>

    @Query("SELECT SUM(calories) FROM food_records WHERE recordDate = :date")
    fun getDailyCalories(date: String): Flow<Double?>

    @Query("SELECT * FROM food_records WHERE id = :id")
    suspend fun getById(id: Long): FoodRecordEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(record: FoodRecordEntity): Long

    @Update
    suspend fun update(record: FoodRecordEntity)

    @Query("DELETE FROM food_records WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT * FROM food_records WHERE imageUri IS NOT NULL AND imageUri != '' AND createdAt < :beforeTimestamp")
    suspend fun getRecordsWithOldPhotos(beforeTimestamp: Long): List<FoodRecordEntity>

    /** ADR-23: photos are temporary — clear the reference (and file), keep the record itself. */
    @Query("UPDATE food_records SET imageUri = NULL WHERE imageUri IS NOT NULL AND imageUri != '' AND createdAt < :beforeTimestamp")
    suspend fun deleteRecordsWithOldPhotos(beforeTimestamp: Long): Int

    @Query("SELECT DISTINCT recordDate FROM food_records")
    fun getDistinctDatesWithRecords(): Flow<List<String>>
}
