package com.shiji.app.domain.ai

import com.shiji.core.ai.api.AdvisorContext
import com.shiji.core.common.i18n.tr
import com.shiji.core.data.dao.HealthMetricDao
import com.shiji.core.data.dao.UserGoalDao
import com.shiji.core.data.entity.UserGoalEntity
import com.shiji.core.data.repository.FoodRepositoryImpl
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import javax.inject.Inject

/**
 * Builds the advisor's system-prompt context from the user's real local data.
 * Read fresh for every message so the AI always talks about current numbers.
 */
class AdvisorContextBuilder @Inject constructor(
    private val foodRepository: FoodRepositoryImpl,
    private val userGoalDao: UserGoalDao,
    private val healthMetricDao: HealthMetricDao
) {

    suspend fun build(userName: String): AdvisorContext {
        val today = LocalDate.now()
        val todayStr = today.toString()
        val goal = userGoalDao.getGoal().first() ?: UserGoalEntity()

        val todayRecords = foodRepository.getRecordsByDate(todayStr).first()
        val weekRecords = foodRepository.getRecordsByDateRange(
            today.minusDays(6).toString(), todayStr
        ).first()

        val todayCal = todayRecords.sumOf { it.calories }
        val todayProtein = todayRecords.sumOf { it.proteinGrams }
        val todayCarbs = todayRecords.sumOf { it.carbsGrams }
        val todayFat = todayRecords.sumOf { it.fatGrams }

        val weekByDay = weekRecords.groupBy { it.recordDate }
            .mapValues { (_, rs) -> rs.sumOf { it.calories } }
        val weekAvg = if (weekByDay.isEmpty()) null else weekByDay.values.average()

        val latestWeight = healthMetricDao.getByType("WEIGHT").first().firstOrNull()

        val noneYet = tr("暂无记录", "暫無紀錄", "None yet", "記録なし", "Sin registros", "Aucun repas")
        val noData = tr("暂无数据", "暫無數據", "No data", "データなし", "Sin datos", "Aucune donnée")
        val mealsText = if (todayRecords.isEmpty()) noneYet
        else todayRecords.groupBy { it.mealType }.entries.joinToString("; ") { (meal, rs) ->
            "${mealTypeLabel(meal)}: ${rs.joinToString(", ") { it.foodName }}"
        }

        return AdvisorContext(
            userName = userName,
            todayCaloriesText = "${todayCal.toInt()} kcal",
            calorieGoalText = "${goal.dailyCalories.toInt()} kcal",
            todayProteinText = "${todayProtein.toInt()} g",
            proteinGoalText = "${goal.proteinTargetGrams.toInt()} g",
            todayCarbsText = "${todayCarbs.toInt()} g",
            carbsGoalText = "${goal.carbsTargetGrams.toInt()} g",
            todayFatText = "${todayFat.toInt()} g",
            fatGoalText = "${goal.fatTargetGrams.toInt()} g",
            weightText = latestWeight?.let { "${it.value} kg" } ?: noneYet,
            goalTypeText = goalTypeLabel(goal.goalType),
            weekAvgCaloriesText = weekAvg?.let { "${it.toInt()} kcal" } ?: noData,
            todayMealsText = mealsText
        )
    }

    /** True when the user has logged anything today — decides rich vs fallback prompt. */
    suspend fun hasAnyData(): Boolean {
        val today = LocalDate.now().toString()
        return foodRepository.getRecordsByDate(today).first().isNotEmpty()
    }

    private fun mealTypeLabel(mealType: String) = when (mealType) {
        "BREAKFAST" -> tr("早餐", "早餐", "Breakfast", "朝食", "Desayuno", "Petit-déjeuner")
        "LUNCH" -> tr("午餐", "午餐", "Lunch", "昼食", "Almuerzo", "Déjeuner")
        "DINNER" -> tr("晚餐", "晚餐", "Dinner", "夕食", "Cena", "Dîner")
        "SNACK" -> tr("加餐", "點心", "Snack", "間食", "Snack", "Collation")
        else -> mealType
    }

    private fun goalTypeLabel(goalType: String) = when (goalType) {
        "LOSE_FAST" -> tr("快速减脂", "快速減脂", "Fast fat loss", "急速減量", "Pérdida rápida", "Perte rapide")
        "LOSE_SLOW" -> tr("温和减脂", "溫和減脂", "Steady fat loss", "緩やかな減量", "Pérdida gradual", "Perte modérée")
        "GAIN_SLOW" -> tr("缓慢增肌", "緩慢增肌", "Lean muscle gain", "緩やかな増量", "Ganancia limpia", "Prise de masse douce")
        "GAIN_FAST" -> tr("快速增肌", "快速增肌", "Muscle gain", "積極的増量", "Volumen muscular", "Prise de masse")
        else -> tr("保持健康", "保持健康", "Maintain health", "健康維持", "Mantener peso", "Maintien")
    }
}
