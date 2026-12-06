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
import com.shiji.app.ui.theme.*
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
                        Text(if (isToday) "今天" else "补签",
                            style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                if (isToday) formatDateLabel(selectedDate)
                                else selectedDate.format(DateTimeFormatter.ofPattern("M月d日 EEEE")),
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
                                Text("← 回到今天", style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                    IconButton(onClick = feedbackClick { library = true }) {
                        Icon(Icons.Default.AddCircleOutline, "添加组件")
                    }
                }
            }
        }
    ) { innerPadding ->
        val colors = MaterialTheme.colorScheme
        val widgets = buildList {
            add(FeatureWidget("nutrition", "营养目标", Icons.Default.Restaurant, proteinColor,
                initial = true, open = onNavigateToGoals) {
                listOf(Triple("蛋白质", totalProtein to proteinTarget, proteinColor),
                    Triple("碳水", totalCarbs to carbsTarget, carbsColor),
                    Triple("脂肪", totalFat to fatTarget, fatColor)).forEach { (name, amounts, tint) ->
                    Text("$name  ${amounts.first.toInt()} g", style = MaterialTheme.typography.labelMedium)
                    NutrientProgress(amounts.first, amounts.second, tint, visit, active)
                }
            })
            add(FeatureWidget("meals", if (isToday) "今日饮食" else "当日饮食", Icons.Default.MenuBook, colors.secondary,
                initial = true, open = onNavigateToDietLog) {
                WidgetValue("${todayRecords.size} 条", "饮食记录")
                todayRecords.sortedByDescending { it.recordTime }.take(2).forEach {
                    Text(it.foodName, maxLines = 1, style = MaterialTheme.typography.labelMedium)
                }
            })
            add(FeatureWidget("exercise", "运动", Icons.Default.DirectionsRun, exerciseColor,
                fixedRows = true, open = { editor = true }) {
                val amount = if (net || fraction.value > 0f) exercise * (1f - fraction.value) else exercise
                WidgetValue("${amount.toInt()} kcal", "目标 $exerciseGoal kcal")
                NutrientProgress(amount, exerciseGoal.toFloat(), exerciseColor, visit, active)
            })
            add(FeatureWidget("weight", "体重", Icons.Default.MonitorWeight, colors.secondary,
                size = WidgetSize.Trend, open = onNavigateToWeight) {
                val latest = weightHistory.lastOrNull()
                WidgetValue(latest?.let { "${it.value} kg" } ?: "暂无记录", latest?.recordDate.orEmpty())
                if (latest != null) WidgetTrend(weightHistory.map { it.value }, colors.secondary, "体重趋势")
            })
            add(FeatureWidget("habits", "习惯", Icons.Default.Checklist, colors.primary,
                fixedRows = true, inlineHeader = true, open = onNavigateToHabits) {
                HabitWidgetContent(habits, selectedDate, onCompleteHabit)
            })
            add(FeatureWidget("frequent-foods", "常吃速记", Icons.Default.RestaurantMenu, colors.tertiary,
                size = WidgetSize.Trend, glass = true, open = {
                    frequent.firstOrNull()?.let { repeatFood = it } ?: onNavigateToManual()
                }) { FrequentFoodRows(frequent) { repeatFood = it } })
            add(FeatureWidget("week-backfill", "本周补录", Icons.Default.CalendarMonth, colors.secondary,
                fixedRows = true, inlineHeader = true, glass = true, open = { showBackfill = true }) {
                BackfillPreview(weekDays, datesWithRecords)
                Text("${weekDays.count { it in datesWithRecords }} / 7 天有记录", style = MaterialTheme.typography.labelSmall)
            })
            add(FeatureWidget("week-calories", "近 7 天热量", Icons.Default.ShowChart, colors.primary,
                size = WidgetSize.Trend, glass = true, open = onNavigateToDietLog) {
                WeeklyCaloriesPreview(weekDays, weekRecords, calorieTarget) { day ->
                    onDateChange(day)
                    onNavigateToDietLog()
                }
            })
            if (onNavigateToHealth != null) {
                add(FeatureWidget("medication", "用药", Icons.Default.Medication, colors.secondary,
                    open = { onNavigateToHealth(HomeCard.Medication) }) { Text("查看用药计划") })
                add(FeatureWidget("labs", "化验", Icons.Default.Biotech, colors.tertiary,
                    open = { onNavigateToHealth(HomeCard.Labs) }) { Text("查看实测记录") })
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
                            Text("记录运动")
                        }
                    }
                }
                item(key = "fixed-home-record", span = { GridItemSpan(WidgetDesktopColumns) }) {
                    Row(
                        modifier = Modifier.fillMaxWidth().testTag("home-fixed-record"),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        QuickEntryCard(icon = Icons.Filled.CameraAlt, label = "拍照识食",
                            onClick = onNavigateToCamera, modifier = Modifier.weight(1f))
                        QuickEntryCard(icon = Icons.Outlined.Create, label = "文字记录",
                            onClick = onNavigateToTextRecord, modifier = Modifier.weight(1f))
                        QuickEntryCard(icon = Icons.Filled.EditNote, label = "手动记录",
                            onClick = onNavigateToManual, modifier = Modifier.weight(1f))
                    }
                }
            })
    }
}

private fun formatDateLabel(date: LocalDate): String {
    val dayOfWeek = when (date.dayOfWeek) {
        java.time.DayOfWeek.MONDAY -> "周一"
        java.time.DayOfWeek.TUESDAY -> "周二"
        java.time.DayOfWeek.WEDNESDAY -> "周三"
        java.time.DayOfWeek.THURSDAY -> "周四"
        java.time.DayOfWeek.FRIDAY -> "周五"
        java.time.DayOfWeek.SATURDAY -> "周六"
        else -> "周日"
    }
    return "${date.monthValue}月${date.dayOfMonth}日 $dayOfWeek"
}
