package com.shiji.app.ui.profile

import com.shiji.app.ui.components.feedbackClick
import com.shiji.app.ui.i18n.t

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog

data class DietCard(val year: Int, val days: Int, val favorite: String, val count: Int, val kcal: Long)

internal fun localDietCard(year: Int, all: List<com.shiji.core.data.dao.DietReportRow>): DietCard? {
    val rows = all.filter { it.day.startsWith("$year-") }
    if (rows.isEmpty()) return null
    val counts = sortedMapOf<String, Int>()
    rows.forEach { counts[it.food] = counts.getOrDefault(it.food, 0) + it.entries }
    val favorite = counts.maxBy { it.value }
    return DietCard(year, rows.map { it.day }.distinct().size, favorite.key, favorite.value,
        kotlin.math.round(rows.sumOf { it.kcal }).toLong())
}

@Composable
internal fun AnnualCard(card: DietCard, close: () -> Unit) {
    Dialog(onDismissRequest = close) {
        Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface) {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(t("${card.year} · 食记年度卡片", "${card.year} · 食記年度卡片", "${card.year} · ShiJi Annual Card", "${card.year} · 食記 年間カード", "${card.year} · Tarjeta anual de ShiJi", "${card.year} · Carte annuelle ShiJi"), color = MaterialTheme.colorScheme.primary)
                Text(t("这一年，你记录了 ${card.days} 天饮食", "這一年，你記錄了 ${card.days} 天飲食", "You logged meals on ${card.days} days this year", "今年は ${card.days} 日分の食事を記録しました", "Registraste comidas ${card.days} días este año", "Vous avez enregistré ${card.days} jours de repas cette année"), style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.SemiBold)
                HorizontalDivider()
                Text(t("最常记录的食物", "最常記錄的食物", "Most logged food", "最も多く記録した食品", "Alimento más registrado", "Aliment le plus suivi"), style = MaterialTheme.typography.labelLarge)
                Text(t("${card.favorite} · ${card.count} 次", "${card.favorite} · ${card.count} 次", "${card.favorite} · ${card.count}×", "${card.favorite} · ${card.count} 回", "${card.favorite} · ${card.count} veces", "${card.favorite} · ${card.count} fois"), style = MaterialTheme.typography.titleLarge)
                Text(t("记录的总热量", "記錄的總熱量", "Total calories logged", "記録した総カロリー", "Calorías totales registradas", "Calories totales enregistrées"), style = MaterialTheme.typography.labelLarge)
                Text("${card.kcal} kcal", style = MaterialTheme.typography.titleLarge)
                Button(onClick = feedbackClick(close), modifier = Modifier.fillMaxWidth()) { Text(t("看完了", "看完了", "Done", "閉じる", "Listo", "Terminé")) }
            }
        }
    }
}
