package com.shiji.app.ui.home

import androidx.compose.foundation.interaction.MutableInteractionSource
import com.shiji.app.ui.components.pressScale

import com.shiji.app.ui.components.feedbackClick
import com.shiji.app.ui.components.feedbackClickable

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridItemSpan
import com.shiji.app.ui.widgets.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.Create
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import com.shiji.app.ui.components.*
import com.shiji.app.ui.i18n.currentLang
import com.shiji.app.ui.i18n.t
import com.shiji.app.ui.theme.*
import com.shiji.core.common.i18n.I18nFormats
import com.shiji.core.data.entity.HealthMetricEntity
import com.shiji.core.data.entity.FoodRecordEntity
import com.shiji.core.data.datastore.HabitPlan
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HomeScreen(
    todayRecords: List<FoodRecordEntity> = emptyList(),
    calorieTarget: Float = 2000f,
    proteinTarget: Float = 60f,
    carbsTarget: Float = 250f,
    fatTarget: Float = 65f,
    exercises: List<HealthMetricEntity> = emptyList(),
    onSaveExercise: (HealthMetricEntity?, Int) -> Unit = { _, _ -> },
    onDeleteExercise: (Long) -> Unit = {},
    waterMl: Int = 0,
    exerciseGoal: Int = com.shiji.core.data.datastore.UserPreferences.DEFAULT_EXERCISE_GOAL,
    onSetExerciseGoal: (Int) -> Unit = {},
    waterGoalMl: Int = 2000,
    selectedDate: LocalDate = LocalDate.now(),
    datesWithRecords: Set<LocalDate> = emptySet(),
    onDateChange: (LocalDate) -> Unit = {},
    onAddWater: (Int) -> Unit = {},
    onSetWaterGoal: (Int) -> Unit = {},
    onNavigateToCamera: () -> Unit = {},
    onNavigateToTextRecord: () -> Unit = {},
    onNavigateToManual: () -> Unit = {},
    weightHistory: List<HealthMetricEntity> = emptyList(),
    habits: List<HabitPlan> = emptyList(),
    onCompleteHabit: suspend (String) -> Unit = {},
    onNavigateToHabits: () -> Unit = {},
    onNavigateToGoals: () -> Unit = {},
    onNavigateToWeight: () -> Unit = {},
    onNavigateToSettings: () -> Unit = {},
    onNavigateToDietLog: () -> Unit = {},
    modifier: Modifier = Modifier,
    active: Boolean = true,
    ringColor: androidx.compose.ui.graphics.Color? = null,
    waterColor: androidx.compose.ui.graphics.Color = Fat,
    exerciseColor: androidx.compose.ui.graphics.Color = ExerciseOrange,
    proteinColor: androidx.compose.ui.graphics.Color = Protein,
    carbsColor: androidx.compose.ui.graphics.Color = Carbs,
    fatColor: androidx.compose.ui.graphics.Color = Fat,
    storedLayout: String? = null,
    saveLayout: suspend (String) -> Unit = {},
    onNavigateToHealth: ((HomeCard) -> Unit)? = null,
    weekRecords: List<FoodRecordEntity> = emptyList(),
    onRepeatFood: (FoodRecordEntity) -> Unit = {}
) {
    val today = LocalDate.now()
    val isToday = selectedDate == today
    val activeLang = currentLang()
    val totalCal = todayRecords.sumOf { it.calories }.toFloat()
    val totalProtein = todayRecords.sumOf { it.proteinGrams }.toFloat()
    val totalCarbs = todayRecords.sumOf { it.carbsGrams }.toFloat()
    val totalFat = todayRecords.sumOf { it.fatGrams }.toFloat()
    var showDatePicker by remember { mutableStateOf(false) }
    var showBackfill by remember { mutableStateOf(false) }
    var repeatFood by remember(selectedDate) { mutableStateOf<FoodRecordEntity?>(null) }
    val weekDays = remember(today) { (6L downTo 0L).map(today::minusDays) }
    val frequent = remember(weekRecords) { frequentFoods(weekRecords) }

    var visit by remember { mutableStateOf<Long?>(null) }
    LaunchedEffect(active) {
        if (active) {
            visit = withFrameNanos { it }
        } else {
            visit = null
        }
    }

    var library by rememberSaveable { mutableStateOf(false) }
    val exercise = remember(exercises) { exercises.sumOf { it.value }.toFloat() }
    var editor by remember(selectedDate, active) { mutableStateOf(false) }
    var net by remember(selectedDate, active, exercise, totalCal) { mutableStateOf(false) }
    val fraction = androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (net) 1f else 0f,
        animationSpec = androidx.compose.animation.core.tween(if (net) 3000 else 350,
            easing = androidx.compose.animation.core.LinearEasing), label = "运动抵扣")
    if (editor) ExerciseDialog(selectedDate, exercises, exerciseGoal, onSetExerciseGoal, onSaveExercise, onDeleteExercise) {
        editor = false
    }

    if (showDatePicker) {
        RecordDateSheet(selectedDate, datesWithRecords,
            onSelectDate = { onDateChange(it); showDatePicker = false },
            onDismiss = { showDatePicker = false })
    }
    if (showBackfill) {
        BackfillWeekSheet(weekDays, datesWithRecords, onDismiss = { showBackfill = false }) { date ->
            onDateChange(date)
            showBackfill = false
        }
    }
    repeatFood?.let { food ->
        RepeatFoodSheet(food, selectedDate, close = { repeatFood = null }, save = { record ->
            repeatFood = null
            onRepeatFood(record)
        })
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically) {
                    Column(
                        modifier = Modifier.feedbackClickable { showDatePicker = true }
                    ) {
                        Text(
                            if (isToday) t("今天", "今天", "Today", "今日", "Hoy", "Aujourd'hui")
                            else t("补签", "補簽", "Past Day", "過去の日", "Día anterior", "Jour passé"),
                            style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "${I18nFormats.readableMonthDay(selectedDate, activeLang)} ${I18nFormats.weekdayShort(selectedDate.dayOfWeek, activeLang)}",
                                style = MaterialTheme.typography.headlineLarge,
                                fontWeight = FontWeight.Bold, letterSpacing = (-0.01).em
                            )
                            Icon(Icons.Filled.ArrowDropDown, null, modifier = Modifier.size(24.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (!isToday) {
                            TextButton(
                                onClick = feedbackClick { onDateChange(today) },
                                contentPadding = PaddingValues(0.dp)
                            ) {
                                Text(
                                    t("← 回到今天", "← 回到今天", "← Back to Today", "← 今日に戻る", "← Volver a hoy", "← Retour à aujourd'hui"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                    IconButton(onClick = feedbackClick { library = true }) {
                        Icon(Icons.Default.AddCircleOutline, t("添加组件", "新增小工具", "Customize Widgets", "ウィジェット管理", "Añadir widgets", "Ajouter un widget"))
                    }
                }
            }
        }
    ) { innerPadding ->
        val colors = MaterialTheme.colorScheme
        val lNutrition = t("营养目标", "營養目標", "Macros", "栄養目標", "Macros", "Macros")
        val lProtein = t("蛋白质", "蛋白質", "Protein", "たんぱく質", "Proteína", "Protéines")
        val lCarbs = t("碳水", "碳水", "Carbs", "炭水化物", "Carbos", "Glucides")
        val lFat = t("脂肪", "脂肪", "Fat", "脂質", "Grasas", "Lipides")
        val lMeals = if (isToday) t("今日饮食", "今日飲食", "Today's Meals", "今日の食事", "Comidas de hoy", "Repas du jour")
        else t("当日饮食", "當日飲食", "Meals", "この日の食事", "Comidas", "Repas")
        val lFoodLogSubtitle = t("饮食记录", "飲食紀錄", "Food entries", "食事記録", "Registros", "Entrées")
        val lExercise = t("运动", "運動", "Activity", "運動", "Ejercicio", "Activité")
        val lWeight = t("体重", "體重", "Weight", "体重", "Peso", "Poids")
        val lNoRecord = t("暂无记录", "暫無紀錄", "No data", "記録なし", "Sin datos", "Aucune donnée")
        val lWeightTrend = t("体重趋势", "體重趨勢", "Weight trend", "体重推移", "Tendencia", "Tendance")
        val lHabits = t("习惯", "習慣", "Habits", "習慣", "Hábitos", "Habitudes")
        val lFrequent = t("常吃速记", "常吃速記", "Frequent", "よく食べる", "Frecuentes", "Fréquents")
        val lWeekBackfill = t("本周补录", "本週補錄", "7-Day Log", "今週の記録", "Semana", "Semaine")
        val lRecordedDays = "${weekDays.count { it in datesWithRecords }} / 7 ${t("天有记录", "天有紀錄", "days logged", "日記録", "días", "jours")}"
        val lWeekCalories = t("近 7 天热量", "近 7 天熱量", "7-Day Calories", "7日間カロリー", "Calorías 7 días", "Calories 7 jours")
        val lMedication = t("用药", "用藥", "Meds", "服薬", "Medicación", "Traitement")
        val lMedicationSub = t("查看用药计划", "檢視用藥計畫", "View schedule", "予定を確認", "Ver pauta", "Voir le suivi")
        val lLabs = t("化验", "檢驗", "Labs", "検査", "Análisis", "Bilans")
        val lLabsSub = t("查看实测记录", "檢視實測紀錄", "View lab results", "結果を確認", "Ver resultados", "Voir résultats")
        val lTargetKcal = "${t("目标", "目標", "Goal", "目標", "Meta", "Objectif")} $exerciseGoal kcal"
        val lEntriesCount = t("${todayRecords.size} 条", "${todayRecords.size} 筆", "${todayRecords.size} items", "${todayRecords.size} 件", "${todayRecords.size} elem.", "${todayRecords.size} ajouts")
        val widgets = buildList {
            add(FeatureWidget("nutrition", lNutrition, Icons.Default.Restaurant, proteinColor,
                initial = true, open = onNavigateToGoals) {
                listOf(Triple(lProtein, totalProtein to proteinTarget, proteinColor),
                    Triple(lCarbs, totalCarbs to carbsTarget, carbsColor),
                    Triple(lFat, totalFat to fatTarget, fatColor)).forEach { (name, amounts, tint) ->
                    Text("$name  ${amounts.first.toInt()} g", style = MaterialTheme.typography.labelMedium)
                    NutrientProgress(amounts.first, amounts.second, tint, visit, active)
                }
            })
            add(FeatureWidget("meals", lMeals, Icons.Default.MenuBook, colors.secondary,
                initial = true, open = onNavigateToDietLog) {
                WidgetValue(lEntriesCount, lFoodLogSubtitle)
                todayRecords.sortedByDescending { it.recordTime }.take(2).forEach {
                    Text(it.foodName, maxLines = 1, style = MaterialTheme.typography.labelMedium)
                }
            })
            add(FeatureWidget("exercise", lExercise, Icons.Default.DirectionsRun, exerciseColor,
                fixedRows = true, open = { editor = true }) {
                val amount = if (net || fraction.value > 0f) exercise * (1f - fraction.value) else exercise
                WidgetValue("${amount.toInt()} kcal", lTargetKcal)
                NutrientProgress(amount, exerciseGoal.toFloat(), exerciseColor, visit, active)
            })
            add(FeatureWidget("weight", lWeight, Icons.Default.MonitorWeight, colors.secondary,
                size = WidgetSize.Trend, open = onNavigateToWeight) {
                val latest = weightHistory.lastOrNull()
                WidgetValue(latest?.let { "${it.value} kg" } ?: lNoRecord, latest?.recordDate.orEmpty())
                if (latest != null) WidgetTrend(weightHistory.map { it.value }, colors.secondary, lWeightTrend)
            })
            add(FeatureWidget("habits", lHabits, Icons.Default.Checklist, colors.primary,
                fixedRows = true, inlineHeader = true, open = onNavigateToHabits) {
                HabitWidgetContent(habits, selectedDate, onCompleteHabit)
            })
            add(FeatureWidget("frequent-foods", lFrequent, Icons.Default.RestaurantMenu, colors.tertiary,
                size = WidgetSize.Trend, glass = true, open = {
                    frequent.firstOrNull()?.let { repeatFood = it } ?: onNavigateToManual()
                }) { FrequentFoodRows(frequent) { repeatFood = it } })
            add(FeatureWidget("week-backfill", lWeekBackfill, Icons.Default.CalendarMonth, colors.secondary,
                fixedRows = true, inlineHeader = true, glass = true, open = { showBackfill = true }) {
                BackfillPreview(weekDays, datesWithRecords)
                Text(lRecordedDays, style = MaterialTheme.typography.labelSmall)
            })
            add(FeatureWidget("week-calories", lWeekCalories, Icons.Default.ShowChart, colors.primary,
                size = WidgetSize.Trend, glass = true, open = onNavigateToDietLog) {
                WeeklyCaloriesPreview(weekDays, weekRecords, calorieTarget) { day ->
                    onDateChange(day)
                    onNavigateToDietLog()
                }
            })
            if (onNavigateToHealth != null) {
                add(FeatureWidget("medication", lMedication, Icons.Default.Medication, colors.secondary,
                    open = { onNavigateToHealth(HomeCard.Medication) }) { Text(lMedicationSub) })
                add(FeatureWidget("labs", lLabs, Icons.Default.Biotech, colors.tertiary,
                    open = { onNavigateToHealth(HomeCard.Labs) }) { Text(lLabsSub) })
            }
        }
        WidgetDesktop(widgets, storedLayout, saveLayout, library, { library = false },
            Modifier.fillMaxSize().padding(innerPadding), visit = visit,
            fixedContent = {
                item(key = "fixed-home-ring", span = { GridItemSpan(WidgetDesktopColumns) }) {
                    Column(Modifier.testTag("home-fixed-ring"), horizontalAlignment = Alignment.CenterHorizontally) {
                        BoxWithConstraints(Modifier.fillMaxWidth()) {
                            val ringSize = (maxWidth - 120.dp).coerceIn(80.dp, 200.dp)
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Bottom
                            ) {
                                ExerciseBar(exercise, exerciseGoal, fraction, net, ringSize, visit, active, exerciseColor) { net = !net }
                                CaloriesRing(modifier = Modifier.padding(bottom = 24.dp), intake = totalCal, target = calorieTarget, size = ringSize, visit = visit, active = active,
                                    exercise = exercise, deduction = fraction, net = net, customColor = ringColor)
                                WaterProgressBar(
                                    waterMl = waterMl,
                                    goalMl = waterGoalMl,
                                    onAdd = onAddWater,
                                    onSetGoal = onSetWaterGoal,
                                    visit = visit, active = active,
                                    height = ringSize, color = waterColor
                                )
                            }
                        }
                        val press = remember { MutableInteractionSource() }
                        ElevatedButton(
                            onClick = feedbackClick { editor = true },
                            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp).heightIn(min = 48.dp).pressScale(press),
                            interactionSource = press,
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.elevatedButtonColors(
                                containerColor = MaterialTheme.colorScheme.surface,
                                contentColor = MaterialTheme.colorScheme.onSurface
                            ),
                            elevation = ButtonDefaults.elevatedButtonElevation(defaultElevation = 3.dp)
                        ) {
                            Text(t("记录运动", "記錄運動", "Log Activity", "運動を記録", "Registrar ejercicio", "Noter l'activité"))
                        }
                    }
                }
                item(key = "fixed-home-record", span = { GridItemSpan(WidgetDesktopColumns) }) {
                    Row(
                        modifier = Modifier.fillMaxWidth().testTag("home-fixed-record"),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        QuickEntryCard(icon = Icons.Filled.CameraAlt,
                            label = t("拍照识食", "拍照辨識", "Scan", "写真", "Foto", "Photo"),
                            onClick = onNavigateToCamera, modifier = Modifier.weight(1f))
                        QuickEntryCard(icon = Icons.Outlined.Create,
                            label = t("文字记录", "文字紀錄", "Text", "テキスト", "Texto", "Texte"),
                            onClick = onNavigateToTextRecord, modifier = Modifier.weight(1f))
                        QuickEntryCard(icon = Icons.Filled.EditNote,
                            label = t("手动记录", "手動紀錄", "Manual", "手動", "Manual", "Manuel"),
                            onClick = onNavigateToManual, modifier = Modifier.weight(1f))
                    }
                }
            })
    }
}
