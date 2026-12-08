package com.shiji.core.common.util

import com.shiji.core.common.i18n.EffectiveLanguage
import com.shiji.core.common.i18n.tr
import java.time.LocalTime

/** Portion unit conversion utility. Reference values only — AI/model provides real estimates. */
object PortionConverter {

    enum class PortionUnit(val display: String) {
        GRAMS("g"), MILLILITERS("ml"), SERVING("份"), BOWL("碗"), PIECE("个"), CUP("杯");

        fun localizedDisplay(): String = when (this) {
            GRAMS -> "g"
            MILLILITERS -> "ml"
            SERVING -> tr("份", "份", "serving", "人前", "ración", "portion")
            BOWL -> tr("碗", "碗", "bowl", "杯", "tazón", "bol")
            PIECE -> tr("个", "個", "piece", "個", "unidad", "pièce")
            CUP -> tr("杯", "杯", "cup", "カップ", "taza", "tasse")
        }

        companion object {
            private val aliases = mapOf(
                "serving" to SERVING, "portion" to SERVING, "ración" to SERVING, "racion" to SERVING, "人前" to SERVING, "一人前" to SERVING,
                "bowl" to BOWL, "bol" to BOWL, "tazón" to BOWL, "tazon" to BOWL,
                "piece" to PIECE, "pièce" to PIECE, "unidad" to PIECE, "個" to PIECE,
                "cup" to CUP, "tasse" to CUP, "taza" to CUP, "カップ" to CUP
            )

            fun fromString(s: String): PortionUnit {
                val trimmed = s.trim()
                val lower = trimmed.lowercase()
                return entries.find {
                    it.name.equals(trimmed, ignoreCase = true) ||
                        it.display == trimmed ||
                        it.localizedDisplay().equals(trimmed, ignoreCase = true)
                } ?: aliases[lower] ?: GRAMS
            }
        }
    }

    /** Reference kcal per typical portion (per 100g or per unit) — approximate only */
    private val referenceDensity = mapOf(
        "米饭" to 1.16, "面条" to 1.38, "馒头" to 2.21,
        "水" to 1.0, "牛奶" to 1.03, "豆浆" to 1.02,
        "鸡蛋" to 0.55, "苹果" to 0.85, "香蕉" to 0.95
    )

    /** Estimate grams from a non-weight unit. Very rough — user should verify. */
    fun estimateGrams(foodName: String, amount: Double, unit: PortionUnit): Double = when (unit) {
        PortionUnit.GRAMS -> amount
        PortionUnit.MILLILITERS -> amount * (referenceDensity[foodName] ?: 1.0)
        PortionUnit.SERVING -> amount * 200.0  // 1 份 ≈ 200g
        PortionUnit.BOWL -> amount * 250.0     // 1 碗 ≈ 250g
        PortionUnit.PIECE -> amount * 100.0    // 1 个 ≈ 100g
        PortionUnit.CUP -> amount * 240.0      // 1 杯 ≈ 240ml ≈ 240g
    }

    /** Auto-infer meal type from current time */
    fun inferMealType(): String {
        val h = LocalTime.now().hour
        val m = LocalTime.now().minute
        val minutes = h * 60 + m
        return when {
            minutes in 300..630 -> "BREAKFAST"   // 05:00-10:30
            minutes in 631..840 -> "LUNCH"       // 10:31-14:00
            minutes in 841..1020 -> "SNACK"      // 14:01-17:00
            else -> "DINNER"
        }
    }

    fun mealTypeDisplay(type: String, lang: EffectiveLanguage = com.shiji.core.common.i18n.AppLocale.effective): String = when (type) {
        "BREAKFAST" -> tr("🥣 早餐", "🥣 早餐", "🥣 Breakfast", "🥣 朝食", "🥣 Desayuno", "🥣 Petit-déj", lang)
        "LUNCH" -> tr("🍱 午餐", "🍱 午餐", "🍱 Lunch", "🍱 昼食", "🍱 Almuerzo", "🍱 Déjeuner", lang)
        "DINNER" -> tr("🍽️ 晚餐", "🍽️ 晚餐", "🍽️ Dinner", "🍽️ 夕食", "🍽️ Cena", "🍽️ Dîner", lang)
        "SNACK" -> tr("🍎 加餐", "🍎 點心", "🍎 Snack", "🍎 間食", "🍎 Snack", "🍎 Collation", lang)
        else -> tr("🍽️ 餐食", "🍽️ 餐點", "🍽️ Meal", "🍽️ 食事", "🍽️ Comida", "🍽️ Repas", lang)
    }

    fun mealTypeEmoji(type: String): String = when (type) {
        "BREAKFAST" -> "🥣"
        "LUNCH" -> "🍱"
        "DINNER" -> "🍽️"
        "SNACK" -> "🍎"
        else -> "🍽️"
    }
}
