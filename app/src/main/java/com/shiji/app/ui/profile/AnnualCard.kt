package com.shiji.app.ui.profile

import com.shiji.app.ui.components.feedbackClick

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
                Text("${card.year} · 食记年度卡片", color = MaterialTheme.colorScheme.primary)
                Text("这一年，你记录了 ${card.days} 天饮食", style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.SemiBold)
                HorizontalDivider()
                Text("最常记录的食物", style = MaterialTheme.typography.labelLarge)
                Text("${card.favorite} · ${card.count} 次", style = MaterialTheme.typography.titleLarge)
                Text("记录的总热量", style = MaterialTheme.typography.labelLarge)
                Text("${card.kcal} kcal", style = MaterialTheme.typography.titleLarge)
                Button(onClick = feedbackClick(close), modifier = Modifier.fillMaxWidth()) { Text("看完了") }
            }
        }
    }
}
