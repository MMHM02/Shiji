package com.shiji.app.ui.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.shiji.app.ui.components.feedbackClick
import com.shiji.app.ui.components.feedbackClickable
import com.shiji.app.ui.components.trendCurve
import com.shiji.app.ui.i18n.currentLang
import com.shiji.app.ui.i18n.t
import com.shiji.core.common.i18n.I18nFormats
import com.shiji.core.common.util.PortionConverter
import com.shiji.core.data.entity.FoodRecordEntity
import java.math.BigDecimal
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

private val shortDate = DateTimeFormatter.ofPattern("M/d")
private val recordTime = DateTimeFormatter.ofPattern("HH:mm")

internal fun frequentFoods(records: List<FoodRecordEntity>): List<FoodRecordEntity> = records
    .filter { it.foodName.isNotBlank() && it.portion.isFinite() && it.portion > 0 }
    .sortedWith(compareByDescending<FoodRecordEntity> { it.recordDate }.thenByDescending { it.recordTime }.thenByDescending { it.id })
    .groupBy { it.foodName.trim().lowercase(Locale.ROOT) }.values
    .sortedByDescending { it.size }.take(3).map { it.first() }

private fun Double.portionText(): String = BigDecimal.valueOf(this).stripTrailingZeros().toPlainString()

@Composable
internal fun ColumnScope.FrequentFoodRows(foods: List<FoodRecordEntity>, open: (FoodRecordEntity) -> Unit) {
    if (foods.isEmpty()) Text(
        t("记过的食物会出现在这里", "記過的食物會出現在這裡", "Logged foods appear here", "記録した食品がここに表示されます", "Tus comidas frecuentes aparecerán aquí", "Vos aliments fréquents s'afficheront ici"),
        style = MaterialTheme.typography.bodySmall
    )
    else Column(Modifier.fillMaxWidth().weight(1f), verticalArrangement = Arrangement.SpaceEvenly) {
        foods.forEach { food ->
            Row(Modifier.fillMaxWidth().clip(CircleShape).feedbackClickable { open(food) }.padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(food.foodName, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("${food.portion.portionText()} ${food.portionUnit}", color = MaterialTheme.colorScheme.primary,
                    maxLines = 1, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun RepeatFoodSheet(food: FoodRecordEntity, date: LocalDate, close: () -> Unit, save: (FoodRecordEntity) -> Unit) {
    var portion by remember(food.id) { mutableStateOf(food.portion.portionText()) }
    var meal by remember(food.id) { mutableStateOf(PortionConverter.inferMealType()) }
    var showMeals by remember { mutableStateOf(false) }
    val parsed = portion.toDoubleOrNull()?.takeIf { it.isFinite() && it > 0 }
    val ratio = parsed?.div(food.portion)?.takeIf { it.isFinite() }
    val nutrition = listOf(food.calories, food.proteinGrams, food.carbsGrams, food.fatGrams, food.fiberGrams)
    val amounts = ratio?.let { scale -> nutrition.map { it * scale }.takeIf { it.all(Double::isFinite) } }
    ModalBottomSheet(onDismissRequest = close, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState())
            .padding(start = 22.dp, end = 22.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(food.foodName, style = MaterialTheme.typography.headlineSmall)
            Text("${t("记录到", "紀錄至", "Log to", "記録日:", "Registrar para", "Ajouter au")} ${I18nFormats.shortMonthDay(date, currentLang())}", style = MaterialTheme.typography.bodyMedium)
            OutlinedTextField(portion, { portion = it.filter { c -> c.isDigit() || c == '.' }.take(16) },
                Modifier.fillMaxWidth(), label = { Text("${t("份量", "份量", "Portion", "分量", "Porción", "Portion")} (${food.portionUnit})") }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Box {
                    OutlinedButton(onClick = feedbackClick { showMeals = true }) { Text(PortionConverter.mealTypeDisplay(meal)) }
                    DropdownMenu(showMeals, onDismissRequest = { showMeals = false }) {
                        listOf("BREAKFAST", "LUNCH", "DINNER", "SNACK").forEach { option ->
                            DropdownMenuItem(text = { Text(PortionConverter.mealTypeDisplay(option)) }, onClick = feedbackClick {
                                meal = option
                                showMeals = false
                            })
                        }
                    }
                }
                amounts?.let { Text("${it[0].roundToInt()} kcal", style = MaterialTheme.typography.titleMedium) }
            }
            Button(enabled = amounts != null, modifier = Modifier.fillMaxWidth(), onClick = feedbackClick {
                if (amounts != null && parsed != null) {
                    save(FoodRecordEntity(mealType = meal, recordDate = date.toString(), recordTime = LocalTime.now().format(recordTime),
                        foodName = food.foodName, portion = parsed, portionUnit = food.portionUnit, calories = amounts[0],
                        proteinGrams = amounts[1], carbsGrams = amounts[2], fatGrams = amounts[3], fiberGrams = amounts[4],
                        source = "MANUAL"))
                }
            }) { Text(t("确认记录", "確認紀錄", "Confirm", "記録する", "Confirmar", "Confirmer")) }
        }
    }
}

@Composable
internal fun BackfillPreview(days: List<LocalDate>, recordedDates: Set<LocalDate>) {
    val colors = MaterialTheme.colorScheme
    days.chunked(4).forEach { row ->
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            row.forEach { day ->
                val recorded = day in recordedDates
                Box(Modifier.weight(1f).height(20.dp).background(
                    if (recorded) colors.primaryContainer else colors.surfaceVariant.copy(alpha = .40f), CircleShape),
                    contentAlignment = Alignment.Center) {
                    Text(day.dayOfMonth.toString(), style = MaterialTheme.typography.labelSmall,
                        color = if (recorded) colors.onPrimaryContainer else colors.onSurfaceVariant)
                }
            }
            repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun BackfillWeekSheet(days: List<LocalDate>, recordedDates: Set<LocalDate>, onDismiss: () -> Unit, choose: (LocalDate) -> Unit) {
    val activeLang = currentLang()
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, bottom = 18.dp)) {
            Text(t("本周补录", "本週補錄", "Backfill This Week", "今週の記録", "Completar semana", "Compléter la semaine"),
                Modifier.padding(bottom = 6.dp), style = MaterialTheme.typography.headlineSmall)
            days.asReversed().forEach { day ->
                ListItem(headlineContent = { Text(I18nFormats.shortMonthDay(day, activeLang)) }, trailingContent = {
                    Text(
                        if (day in recordedDates) t("有记录", "有紀錄", "Logged", "記録あり", "Registrado", "Enregistré")
                        else t("补一条", "補一筆", "Add entry", "追加", "Añadir", "Ajouter"),
                        color = MaterialTheme.colorScheme.primary
                    )
                }, modifier = Modifier.clip(CircleShape).feedbackClickable { choose(day) },
                    colors = ListItemDefaults.colors(containerColor = androidx.compose.ui.graphics.Color.Transparent))
            }
        }
    }
}

@Composable
internal fun ColumnScope.WeeklyCaloriesPreview(days: List<LocalDate>, records: List<FoodRecordEntity>,
                                                target: Float, open: (LocalDate) -> Unit) {
    val groups = remember(records) { records.groupBy { it.recordDate } }
    val samples = days.map { day -> groups[day.toString()]?.sumOf { it.calories } }
    val colors = MaterialTheme.colorScheme
    val axisTop = maxOf(target.toDouble(), samples.filterNotNull().maxOrNull() ?: 0.0, 1.0)
    val baseline = samples.filterNotNull()
    Text(
        if (baseline.isEmpty()) t("这 7 天暂无记录", "這 7 天暫無紀錄", "No meals in the past 7 days", "過去7日間の記録なし", "Sin registros en 7 días", "Aucun repas ces 7 jours")
        else t(
            "有记录日均 ${baseline.average().roundToInt()} kcal · 目标 ${target.roundToInt()} kcal",
            "有紀錄日均 ${baseline.average().roundToInt()} kcal · 目標 ${target.roundToInt()} kcal",
            "Avg ${baseline.average().roundToInt()} kcal · Goal ${target.roundToInt()} kcal",
            "平均 ${baseline.average().roundToInt()} kcal · 目標 ${target.roundToInt()} kcal",
            "Prom. ${baseline.average().roundToInt()} kcal · Meta ${target.roundToInt()} kcal",
            "Moy. ${baseline.average().roundToInt()} kcal · Obj. ${target.roundToInt()} kcal"
        ),
        style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
    Canvas(Modifier.fillMaxWidth().weight(1f)) {
        val cell = size.width / days.size.coerceAtLeast(1)
        val padding = 4.dp.toPx()
        val h = (size.height - padding * 2).coerceAtLeast(0f)
        fun y(kcal: Double) = padding + h * (1.0 - kcal / axisTop).toFloat()
        drawLine(colors.outlineVariant, Offset(0f, y(target.toDouble())), Offset(size.width, y(target.toDouble())),
            strokeWidth = 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx())))
        val segment = mutableListOf<Offset>()
        fun flush() {
            if (segment.size > 1) drawPath(trendCurve(segment), colors.primary, style = Stroke(2.dp.toPx()))
            segment.forEach { drawCircle(colors.primary, 2.4.dp.toPx(), it) }
            segment.clear()
        }
        samples.forEachIndexed { index, kcal ->
            if (kcal == null) flush() else segment.add(Offset(cell * (index + .5f), y(kcal)))
        }
        flush()
    }
    Row(Modifier.fillMaxWidth()) {
        days.forEach { day ->
            Box(Modifier.weight(1f).height(26.dp).clip(CircleShape).feedbackClickable { open(day) },
                contentAlignment = Alignment.Center) {
                Text(day.dayOfMonth.toString(), style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
            }
        }
    }
}
