package com.shiji.core.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "cached_food_items")
data class CachedFoodItemEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,                  // 食物名称
    // 历史列名。自 0.2.4 起，这四列存的是 defaultPortion 对应的营养总量。
    val caloriesPer100g: Double,
    val proteinPer100g: Double = 0.0,
    val carbsPer100g: Double = 0.0,
    val fatPer100g: Double = 0.0,
    val defaultPortion: Double = 100.0,
    val defaultUnit: String = "g",
    val useCount: Int = 0,             // 使用次数（排序用）
    val createdAt: Long = System.currentTimeMillis()
) {
    /** 按同一单位的份量换算。旧数据的营养基准没有单独的标记。 */
    fun nutritionForPortion(portion: Double): PortionNutrition {
        val factor = if (defaultPortion > 0.0) portion / defaultPortion else 1.0
        return PortionNutrition(
            caloriesPer100g * factor,
            proteinPer100g * factor,
            carbsPer100g * factor,
            fatPer100g * factor
        )
    }

    data class PortionNutrition(
        val calories: Double,
        val protein: Double,
        val carbs: Double,
        val fat: Double
    )
}
