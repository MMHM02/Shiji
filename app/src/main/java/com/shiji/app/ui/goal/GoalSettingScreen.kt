package com.shiji.app.ui.goal

import com.shiji.app.ui.components.feedbackClick

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.shiji.app.ui.i18n.t
import com.shiji.core.data.entity.UserGoalEntity

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoalSettingScreen(
    onBack: () -> Unit = {},
    existingGoal: UserGoalEntity? = null,
    latestWeight: Double? = null,
    onSave: (UserGoalEntity) -> Unit = {}
) {
    // Pre-fill from existing data or current weight tracking
    val savedWeight = existingGoal?.currentWeightKg ?: latestWeight
    var height by remember { mutableStateOf(existingGoal?.heightCm?.let { if (it % 1 == 0.0) it.toInt().toString() else it.toString() } ?: "175") }
    var weight by remember(savedWeight) { mutableStateOf(savedWeight?.let { if (it % 1 == 0.0) it.toInt().toString() else it.toString() } ?: "72") }
    var goalType by remember { mutableStateOf(existingGoal?.goalType ?: "CUSTOM") }
    var showAdvanced by remember { mutableStateOf(goalType == "CUSTOM") }

    val h = height.toDoubleOrNull() ?: 170.0
    val w = weight.toDoubleOrNull() ?: 70.0
    val autoCals = calcCals(h, w, goalType)
    val autoProtein = (autoCals * 0.25 / 4).toInt()
    val autoCarbs = (autoCals * 0.50 / 4).toInt()
    val autoFat = (autoCals * 0.25 / 9).toInt()

    var customCals by remember { mutableStateOf((existingGoal?.dailyCalories?.toInt()?.toString() ?: autoCals.toString())) }
    var customProtein by remember { mutableStateOf((existingGoal?.proteinTargetGrams?.toInt()?.toString() ?: autoProtein.toString())) }
    var customCarbs by remember { mutableStateOf((existingGoal?.carbsTargetGrams?.toInt()?.toString() ?: autoCarbs.toString())) }
    var customFat by remember { mutableStateOf((existingGoal?.fatTargetGrams?.toInt()?.toString() ?: autoFat.toString())) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(t("目标设定", "目標設定", "Daily Goals", "目標設定", "Objetivos", "Objectifs"), fontWeight = FontWeight.SemiBold) },
                navigationIcon = { IconButton(onClick = feedbackClick(onBack)) { Icon(Icons.Filled.ArrowBack, t("返回", "返回", "Back", "戻る", "Volver", "Retour")) } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(innerPadding).padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text("🎯 ${t("设定你的目标", "設定你的目標", "Set Your Goal", "目標を設定", "Define tu objetivo", "Définir l'objectif")}",
                style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
            Text(
                t(
                    "体重与体重追踪同步，修改后两边数据保持一致",
                    "體重與體重追蹤同步，修改後兩邊數據保持一致",
                    "Weight stays synced with your Weight Tracker automatically",
                    "体重は体重管理画面と自動で同期されます",
                    "El peso se sincroniza con tu registro de peso",
                    "Le poids reste synchronisé avec votre suivi de poids"
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(Modifier.height(8.dp))

            OutlinedTextField(
                value = height, onValueChange = { height = it.filter { c -> c.isDigit() || c == '.' } },
                label = { Text(t("身高 (cm)", "身高 (cm)", "Height (cm)", "身長 (cm)", "Altura (cm)", "Taille (cm)")) },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
            )
            OutlinedTextField(
                value = weight, onValueChange = { weight = it.filter { c -> c.isDigit() || c == '.' } },
                label = { Text(t("当前体重 (kg)", "目前體重 (kg)", "Current Weight (kg)", "現在の体重 (kg)", "Peso actual (kg)", "Poids actuel (kg)")) },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
            )
            if (savedWeight != null && savedWeight != w) {
                Text("📌 ${t("最新记录体重", "最新紀錄體重", "Latest weight", "最新の記録", "Último peso", "Dernier poids")}: ${savedWeight}kg",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary)
            }

            Text(t("目标类型", "目標類型", "Goal Type", "目標タイプ", "Tipo de objetivo", "Type d'objectif"),
                style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)

            val presetTypes = listOf(
                "LOSE_FAST" to t("🔥 快速减脂", "🔥 快速減脂", "🔥 Fast Fat Loss", "🔥 急速減量", "🔥 Pérdida rápida", "🔥 Perte rapide"),
                "LOSE_SLOW" to t("🥗 稳步减脂", "🥗 穩步減脂", "🥗 Steady Fat Loss", "🥗 緩やかな減量", "🥗 Pérdida gradual", "🥗 Perte modérée"),
                "MAINTAIN" to t("⚖️ 维持体重", "⚖️ 維持體重", "⚖️ Maintain Weight", "⚖️ 体重維持", "⚖️ Mantener peso", "⚖️ Maintien du poids"),
                "GAIN_SLOW" to t("💪 缓慢增肌", "💪 緩慢增肌", "💪 Lean Gain", "💪 緩やかな増量", "💪 Ganancia limpia", "💪 Prise douce"),
                "GAIN_FAST" to t("🏋️ 快速增肌", "🏋️ 快速增肌", "🏋️ Muscle Gain", "🏋️ 積極的増量", "🏋️ Volumen", "💪 Prise de masse"),
                "CUSTOM" to t("🔧 自定义", "🔧 自訂", "🔧 Custom", "🔧 カスタム", "🔧 Personalizado", "🔧 Personnalisé")
            )

            presetTypes.forEach { (type, label) ->
                val targetCal = calcCals(h, w, type)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (goalType == type) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surface
                    ),
                    border = if (goalType == type) CardDefaults.outlinedCardBorder() else null,
                    onClick = feedbackClick {
                        goalType = type
                        showAdvanced = type == "CUSTOM"
                    }
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp).fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            if (type == "CUSTOM") t("🔧 自定义（手动设置所有指标）", "🔧 自訂（手動設定所有指標）", "🔧 Custom (set macros manually)", "🔧 カスタム（手動入力）", "🔧 Personalizado (ajuste manual)", "🔧 Personnalisé (saisie manuelle)")
                            else "$label · $targetCal kcal",
                            fontWeight = FontWeight.Medium
                        )
                        RadioButton(selected = goalType == type, onClick = feedbackClick {
                            goalType = type
                            showAdvanced = type == "CUSTOM"
                        })
                    }
                }
            }

            // Always show editable fields (expanded for CUSTOM)
            if (goalType == "CUSTOM" || showAdvanced) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    onClick = feedbackClick { showAdvanced = !showAdvanced }
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically) {
                            val overrideNote = if (goalType != "CUSTOM") t("（可手动覆盖）", "（可手動覆蓋）", " (editable)", "（上書き可）", " (editable)", " (modifiable)") else ""
                            Text("📊 ${t("营养目标", "營養目標", "Macro Targets", "栄養目標", "Objetivos", "Objectifs")}$overrideNote",
                                fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.titleSmall)
                            if (goalType != "CUSTOM")
                                Icon(if (showAdvanced) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore, null)
                        }
                        if (goalType == "CUSTOM" || showAdvanced) {
                            Spacer(Modifier.height(12.dp))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(value = customCals,
                                    onValueChange = { customCals = it.filter { c -> c.isDigit() } },
                                    label = { Text(t("热量 kcal", "熱量 kcal", "Calories kcal", "カロリー kcal", "Calorías kcal", "Calories kcal")) }, modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(10.dp), singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                                OutlinedTextField(value = customProtein,
                                    onValueChange = { customProtein = it.filter { c -> c.isDigit() } },
                                    label = { Text(t("蛋白质 g", "蛋白質 g", "Protein g", "たんぱく質 g", "Proteína g", "Protéines g")) }, modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(10.dp), singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                            }
                            Spacer(Modifier.height(8.dp))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(value = customCarbs,
                                    onValueChange = { customCarbs = it.filter { c -> c.isDigit() } },
                                    label = { Text(t("碳水 g", "碳水 g", "Carbs g", "炭水化物 g", "Carbos g", "Glucides g")) }, modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(10.dp), singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                                OutlinedTextField(value = customFat,
                                    onValueChange = { customFat = it.filter { c -> c.isDigit() } },
                                    label = { Text(t("脂肪 g", "脂肪 g", "Fat g", "脂質 g", "Grasas g", "Lipides g")) }, modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(10.dp), singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                            }
                            if (goalType != "CUSTOM") {
                                Spacer(Modifier.height(8.dp))
                                TextButton(onClick = feedbackClick {
                                    customCals = autoCals.toString()
                                    customProtein = autoProtein.toString()
                                    customCarbs = autoCarbs.toString()
                                    customFat = autoFat.toString()
                                }) { Text(t("重置为自动计算", "重設為自動計算", "Reset to Auto", "自動計算に戻す", "Restablecer", "Réinitialiser")) }
                            }
                        }
                    }
                }
            }

            Button(
                onClick = feedbackClick {
                    onSave(UserGoalEntity(
                        heightCm = h,
                        currentWeightKg = w,
                        dailyCalories = (customCals.toIntOrNull() ?: autoCals).toDouble(),
                        proteinTargetGrams = (customProtein.toIntOrNull() ?: autoProtein).toDouble(),
                        carbsTargetGrams = (customCarbs.toIntOrNull() ?: autoCarbs).toDouble(),
                        fatTargetGrams = (customFat.toIntOrNull() ?: autoFat).toDouble(),
                        goalType = goalType,
                        updatedAt = System.currentTimeMillis()
                    ))
                },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(26.dp)
            ) { Text(t("保存目标", "儲存目標", "Save Goals", "目標を保存", "Guardar objetivos", "Enregistrer"), style = MaterialTheme.typography.bodyLarge) }

            Spacer(Modifier.height(16.dp))
        }
    }
}

private fun calcCals(heightCm: Double, weightKg: Double, goalType: String): Int {
    val bmr = 10 * weightKg + 6.25 * heightCm - 5 * 25 + 5
    val tdee = (bmr * 1.55).toInt()
    return when (goalType) {
        "LOSE_FAST" -> tdee - 750
        "LOSE_SLOW" -> tdee - 350
        "GAIN_SLOW" -> tdee + 350
        "GAIN_FAST" -> tdee + 700
        else -> tdee // MAINTAIN and CUSTOM default to TDEE
    }
}
