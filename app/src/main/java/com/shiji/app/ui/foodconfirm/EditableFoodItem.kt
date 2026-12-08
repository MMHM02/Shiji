package com.shiji.app.ui.foodconfirm

import androidx.compose.runtime.Composable
import com.shiji.app.ui.i18n.t
import com.shiji.core.ai.api.FoodAnalysisResult
import com.shiji.core.common.i18n.tr
import java.util.UUID

/**
 * An AI-recognized food item in editable form.
 * Strings for numeric fields keep text editing natural; validated at save time.
 * Shared by camera / voice / text record flows.
 */
data class EditableFoodItem(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val portion: String,
    val portionUnit: String,
    val calories: String,
    val proteinGrams: Double,
    val carbsGrams: Double,
    val fatGrams: Double,
    val confidence: Float = 1f
) {
    fun portionValue(): Double = portion.toDoubleOrNull() ?: 1.0
    fun caloriesValue(): Double = calories.toDoubleOrNull() ?: 0.0
    fun displayName(): String = name.trim().ifBlank {
        tr("未命名食物", "未命名食物", "Unnamed food", "名称未設定", "Sin nombre", "Sans nom")
    }

    companion object {
        fun from(item: FoodAnalysisResult.FoodItem): EditableFoodItem = EditableFoodItem(
            name = item.name,
            portion = if (item.portion % 1.0 == 0.0) item.portion.toInt().toString() else item.portion.toString(),
            portionUnit = item.portionUnit,
            calories = item.calories.toInt().toString(),
            proteinGrams = item.proteinGrams,
            carbsGrams = item.carbsGrams,
            fatGrams = item.fatGrams,
            confidence = item.confidence
        )
    }
}

/** Meal suggestion from the current hour. */
fun guessMealType(): String = when (java.time.LocalTime.now().hour) {
    in 5..9 -> "BREAKFAST"
    in 10..14 -> "LUNCH"
    in 15..16 -> "SNACK"
    in 17..21 -> "DINNER"
    else -> "SNACK"
}

@Composable
fun mealTypeShortOptions(): List<Pair<String, String>> = listOf(
    "BREAKFAST" to t("🥣 早", "🥣 早", "🥣 Brkfst", "🥣 朝", "🥣 Des.", "🥣 Matin"),
    "LUNCH" to t("🍱 午", "🍱 午", "🍱 Lunch", "🍱 昼", "🍱 Alm.", "🍱 Midi"),
    "DINNER" to t("🍽️ 晚", "🍽️ 晚", "🍽️ Dinner", "🍽️ 夜", "🍽️ Cena", "🍱 Dîner"),
    "SNACK" to t("🍎 加", "🍎 點", "🍎 Snack", "🍎 間食", "🍎 Snack", "🍎 Encas")
)
