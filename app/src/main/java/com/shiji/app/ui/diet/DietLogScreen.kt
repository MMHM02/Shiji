package com.shiji.app.ui.diet

import com.shiji.app.ui.components.feedbackClick

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.shiji.core.common.i18n.I18nFormats
import com.shiji.core.common.util.PortionConverter
import com.shiji.core.data.entity.FoodRecordEntity
import com.shiji.app.ui.components.RecordDateSheet
import com.shiji.app.ui.i18n.currentLang
import com.shiji.app.ui.i18n.t
import com.shiji.app.ui.theme.*
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DietLogScreen(
    records: List<FoodRecordEntity> = emptyList(),
    date: LocalDate = LocalDate.now(),
    onDateChange: (LocalDate) -> Unit = {},
    onDeleteRecord: (Long) -> Unit = {},
    onBack: () -> Unit = {},
    waterMl: Int = 0,
    waterGoalMl: Int = 2000,
    datesWithRecords: Set<LocalDate> = emptySet(),
    onAddRecord: () -> Unit = {}
) {
    var showCalendar by remember { mutableStateOf(false) }
    if (showCalendar) {
        RecordDateSheet(date, datesWithRecords,
            onSelectDate = { onDateChange(it); showCalendar = false },
            onDismiss = { showCalendar = false })
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(t("饮食日志", "飲食日誌", "Food Log", "食事ログ", "Registro", "Journal"), fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = feedbackClick(onBack)) {
                        Icon(Icons.Filled.ArrowBack, t("返回", "返回", "Back", "戻る", "Volver", "Retour"))
                    }
                },
                actions = {
                    TextButton(onClick = feedbackClick(onAddRecord)) {
                        Text(t("记一餐", "記一餐", "Log Meal", "記録する", "Añadir", "Ajouter"))
                    }
                    IconButton(onClick = feedbackClick { showCalendar = true }) {
                        Icon(Icons.Filled.CalendarMonth, t("日历", "日曆", "Calendar", "カレンダー", "Calendario", "Calendrier"))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { innerPadding ->
        val activeLang = currentLang()
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            // Date display
            Text(
                text = "${I18nFormats.readableMonthDay(date, activeLang)} ${I18nFormats.weekdayShort(date.dayOfWeek, activeLang)}",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )

            // Summary calories bar
            val totalCal = records.sumOf { it.calories }.toInt()
            if (records.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    Text("🔥 $totalCal", style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium, color = Calories)
                    Text("🥩 ${records.sumOf { it.proteinGrams }.toInt()}g",
                        style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("🍚 ${records.sumOf { it.carbsGrams }.toInt()}g",
                        style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("🫒 ${records.sumOf { it.fatGrams }.toInt()}g",
                        style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            if (records.isEmpty() && waterMl == 0) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("📋", style = MaterialTheme.typography.displayLarge)
                        Spacer(Modifier.height(12.dp))
                        Text(
                            if (date == LocalDate.now()) t("今天还没有记录", "今天還沒有紀錄", "No meals logged today", "今日の記録はまだありません", "Sin comidas registradas hoy", "Aucun repas noté aujourd'hui")
                            else t("这一天还没有记录", "這一天還沒有紀錄", "No meals logged on this day", "この日の記録はありません", "Sin comidas registradas este día", "Aucun repas noté ce jour"),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                val mealOrder = listOf("BREAKFAST", "LUNCH", "SNACK", "DINNER")
                val grouped = records.groupBy { it.mealType }
                val hasFood = records.isNotEmpty()

                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (hasFood) {
                        mealOrder.forEach { mealType ->
                            val meals = grouped[mealType] ?: return@forEach
                            val subtotal = meals.sumOf { it.calories }
                            item {
                                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(PortionConverter.mealTypeDisplay(mealType, activeLang),
                                        style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                                    Text("${t("小计", "小計", "Subtotal", "小計", "Subtotal", "Sous-total")}: ${subtotal.toInt()} kcal",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            items(meals, key = { it.id }) { record ->
                                Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp),
                                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)) {
                                    Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Text(PortionConverter.mealTypeEmoji(record.mealType),
                                            style = MaterialTheme.typography.titleLarge)
                                        Spacer(Modifier.width(12.dp))
                                        Column(Modifier.weight(1f)) {
                                            Text(record.foodName, fontWeight = FontWeight.SemiBold,
                                                style = MaterialTheme.typography.bodyLarge)
                                            Text(
                                                "${if (record.portion == record.portion.toLong().toDouble()) record.portion.toLong() else String.format("%.1f", record.portion)}${record.portionUnit} · ${record.recordTime}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Text("${record.calories.toInt()}", fontFamily = FontFamily.Monospace,
                                            style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold,
                                            color = Calories)
                                        Text(" kcal", style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        IconButton(onClick = feedbackClick { onDeleteRecord(record.id) }) {
                                            Icon(Icons.Filled.Delete, t("删除", "刪除", "Delete", "削除", "Eliminar", "Supprimer"), tint = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                            }
                        }
                        // Food total
                        item {
                            HorizontalDivider()
                            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically) {
                                Text(t("食物总摄入", "食物總攝取", "Total Food Intake", "食事合計", "Total de alimentos", "Total des apports"),
                                    fontWeight = FontWeight.SemiBold,
                                    style = MaterialTheme.typography.titleMedium)
                                Text("${records.sumOf { it.calories }.toInt()} kcal",
                                    fontFamily = FontFamily.Monospace,
                                    style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    // Water intake row — always visible on the selected date
                    item {
                        HorizontalDivider()
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("💧", style = MaterialTheme.typography.titleLarge)
                                Spacer(Modifier.width(8.dp))
                                Column {
                                    Text(t("饮水", "飲水", "Water", "水分", "Agua", "Eau"),
                                        fontWeight = FontWeight.SemiBold,
                                        style = MaterialTheme.typography.titleMedium)
                                    Text("${t("目标", "目標", "Goal", "目標", "Meta", "Obj.")} $waterGoalMl ml",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Text(
                                "$waterMl / ${waterGoalMl}ml",
                                fontFamily = FontFamily.Monospace,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Fat
                            )
                        }
                        LinearProgressIndicator(
                            progress = { (waterMl.toFloat() / waterGoalMl.coerceAtLeast(1)).coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth().height(6.dp),
                            color = Fat,
                            trackColor = Fat.copy(alpha = 0.15f)
                        )
                    }

                    item { Spacer(Modifier.height(16.dp)) }
                }
            }
        }
    }
}
