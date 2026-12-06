package com.shiji.app.ui.onboarding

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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

@Composable
fun OnboardingScreen(
    step: Int = 1,
    onStepChange: (Int) -> Unit = {},
    onComplete: (heightCm: Double, weightKg: Double, goalType: String,
                 dailyCals: Double, protein: Double, carbs: Double, fat: Double) -> Unit =
        { _, _, _, _, _, _, _ -> },
    onSkip: () -> Unit = {},
    onNavigateToAiSettings: () -> Unit = {}
) {
    var height by rememberSaveable { mutableStateOf("") }
    var weight by rememberSaveable { mutableStateOf("") }
    var selectedGoal by rememberSaveable { mutableStateOf("LOSE_SLOW") }
    var showCustom by rememberSaveable { mutableStateOf(false) }

    val h = height.toDoubleOrNull() ?: 170.0
    val w = weight.toDoubleOrNull() ?: 70.0
    val autoCals = calcCals(h, w, selectedGoal)
    var customCals by rememberSaveable { mutableStateOf(autoCals.toString()) }
    var customProtein by rememberSaveable { mutableStateOf((autoCals * 0.25 / 4).toInt().toString()) }
    var customCarbs by rememberSaveable { mutableStateOf((autoCals * 0.50 / 4).toInt().toString()) }
    var customFat by rememberSaveable { mutableStateOf((autoCals * 0.25 / 9).toInt().toString()) }

    val finalCals = if (selectedGoal == "CUSTOM") (customCals.toIntOrNull() ?: autoCals) else autoCals
    val finalProtein = if (selectedGoal == "CUSTOM") (customProtein.toIntOrNull() ?: (autoCals * 0.25 / 4).toInt())
        else (autoCals * 0.25 / 4).toInt()
    val finalCarbs = if (selectedGoal == "CUSTOM") (customCarbs.toIntOrNull() ?: (autoCals * 0.50 / 4).toInt())
        else (autoCals * 0.50 / 4).toInt()
    val finalFat = if (selectedGoal == "CUSTOM") (customFat.toIntOrNull() ?: (autoCals * 0.25 / 9).toInt())
        else (autoCals * 0.25 / 9).toInt()

    Scaffold { innerPadding ->
        when (step) {
            1 -> {
                Column(
                    modifier = Modifier.fillMaxSize().padding(innerPadding).padding(horizontal = 32.dp)
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Progress dots
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        repeat(3) { i ->
                            Surface(modifier = Modifier.size(if (i + 1 == step) 10.dp else 8.dp),
                                shape = RoundedCornerShape(50),
                                color = if (i + 1 <= step) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.surfaceVariant) {}
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text("1 / 3", style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(24.dp))

                    Text("🎯", style = MaterialTheme.typography.displayLarge)
                    Spacer(Modifier.height(12.dp))
                    Text("设定你的目标", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text("填写身体数据，自动计算每日营养目标",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(20.dp))

                    OutlinedTextField(value = height, onValueChange = { height = it.filter { c -> c.isDigit() || c == '.' } },
                        label = { Text("身高 (cm)") }, placeholder = { Text("例如 175") },
                        modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(value = weight, onValueChange = { weight = it.filter { c -> c.isDigit() || c == '.' } },
                        label = { Text("当前体重 (kg)") }, placeholder = { Text("例如 72") },
                        modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))

                    Spacer(Modifier.height(16.dp))
                    Text("目标类型", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.fillMaxWidth())

                    val presetTypes = listOf(
                        "LOSE_FAST" to "🔥 快速减脂",
                        "LOSE_SLOW" to "🥗 稳步减脂",
                        "MAINTAIN" to "⚖️ 维持体重",
                        "GAIN_SLOW" to "💪 缓慢增肌",
                        "GAIN_FAST" to "🏋️ 快速增肌",
                        "CUSTOM" to "🔧 自定义"
                    )
                    presetTypes.forEach { (type, label) ->
                        val cal = calcCals(h, w, type)
                        Card(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (selectedGoal == type) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surface),
                            border = if (selectedGoal == type) CardDefaults.outlinedCardBorder() else null,
                            onClick = feedbackClick {
                                selectedGoal = type
                                showCustom = type == "CUSTOM"
                            }
                        ) {
                            Row(modifier = Modifier.padding(16.dp).fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically) {
                                Text(if (type == "CUSTOM") "🔧 自定义（手动设置目标）"
                                else "$label · $cal kcal", fontWeight = FontWeight.Medium,
                                    style = MaterialTheme.typography.bodyMedium)
                                RadioButton(selected = selectedGoal == type, onClick = feedbackClick {
                                    selectedGoal = type; showCustom = type == "CUSTOM"
                                })
                            }
                        }
                    }

                    // Custom fields — expand when CUSTOM is selected
                    if (selectedGoal == "CUSTOM") {
                        Spacer(Modifier.height(12.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = customCals, onValueChange = { customCals = it.filter { c -> c.isDigit() } },
                                label = { Text("热量 kcal") }, modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp), singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                            OutlinedTextField(value = customProtein, onValueChange = { customProtein = it.filter { c -> c.isDigit() } },
                                label = { Text("蛋白质 g") }, modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp), singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = customCarbs, onValueChange = { customCarbs = it.filter { c -> c.isDigit() } },
                                label = { Text("碳水 g") }, modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp), singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                            OutlinedTextField(value = customFat, onValueChange = { customFat = it.filter { c -> c.isDigit() } },
                                label = { Text("脂肪 g") }, modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp), singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                        }
                    }

                    // Summary
                    if (height.isNotBlank() || weight.isNotBlank() || selectedGoal == "CUSTOM") {
                        Spacer(Modifier.height(12.dp))
                        Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f))) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text("📊 每日目标: $finalCals kcal", fontWeight = FontWeight.SemiBold,
                                    style = MaterialTheme.typography.bodyMedium)
                                Text("蛋白质 ${finalProtein}g · 碳水 ${finalCarbs}g · 脂肪 ${finalFat}g",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }

                    Spacer(Modifier.height(24.dp))
                    Button(onClick = feedbackClick { onStepChange(2) },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(26.dp)) {
                        Text("下一步", style = MaterialTheme.typography.bodyLarge)
                    }
                    Spacer(Modifier.height(8.dp))
                    TextButton(onClick = feedbackClick(onSkip)) { Text("跳过") }
                    Spacer(Modifier.height(16.dp))
                }
            }

            2 -> {
                Column(
                    modifier = Modifier.fillMaxSize().padding(innerPadding).padding(horizontal = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        repeat(3) { i ->
                            Surface(modifier = Modifier.size(if (i + 1 == step) 10.dp else 8.dp),
                                shape = RoundedCornerShape(50),
                                color = if (i + 1 <= step) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.surfaceVariant) {}
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text("2 / 3", style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)

                    Spacer(Modifier.weight(1f))

                    Text("🔑", style = MaterialTheme.typography.displayLarge)
                    Spacer(Modifier.height(16.dp))
                    Text("配置 AI", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    Text("接入你的 API Key\n拍照识食 + 文字记录 + AI 顾问",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(24.dp))
                    Button(onClick = feedbackClick(onNavigateToAiSettings),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp)) {
                        Icon(Icons.Filled.Settings, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("现在配置 API Key")
                    }
                    Spacer(Modifier.height(8.dp))
                    Text("也可以稍后在「我的 → AI 模型配置」中设置",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)

                    Spacer(Modifier.weight(1f))

                    // Back + Next — same filled button style
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedButton(onClick = feedbackClick { onStepChange(1) },
                            modifier = Modifier.weight(1f).height(48.dp),
                            shape = RoundedCornerShape(26.dp)) { Text("上一步") }
                        Button(onClick = feedbackClick { onStepChange(3) },
                            modifier = Modifier.weight(1f).height(48.dp),
                            shape = RoundedCornerShape(26.dp)) { Text("下一步") }
                    }
                    Spacer(Modifier.height(8.dp))
                    TextButton(onClick = feedbackClick(onSkip)) { Text("跳过") }
                    Spacer(Modifier.height(16.dp))
                }
            }

            3 -> {
                Column(
                    modifier = Modifier.fillMaxSize().padding(innerPadding).padding(horizontal = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        repeat(3) { i ->
                            Surface(modifier = Modifier.size(if (i + 1 == step) 10.dp else 8.dp),
                                shape = RoundedCornerShape(50),
                                color = if (i + 1 <= step) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.surfaceVariant) {}
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text("3 / 3", style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)

                    Spacer(Modifier.weight(1f))

                    Text("✅", style = MaterialTheme.typography.displayLarge)
                    Spacer(Modifier.height(16.dp))
                    Text("一切就绪！", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    Text("开始记录你的饮食\n开启健康之旅",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)

                    Spacer(Modifier.weight(1f))

                    // Back + Start — same filled button style, no skip
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedButton(onClick = feedbackClick { onStepChange(2) },
                            modifier = Modifier.weight(1f).height(48.dp),
                            shape = RoundedCornerShape(26.dp)) { Text("上一步") }
                        Button(onClick = feedbackClick {
                            onComplete(h, w, selectedGoal,
                                finalCals.toDouble(), finalProtein.toDouble(),
                                finalCarbs.toDouble(), finalFat.toDouble())
                        },
                            modifier = Modifier.weight(1f).height(48.dp),
                            shape = RoundedCornerShape(26.dp)) { Text("开始使用") }
                    }
                    Spacer(Modifier.height(16.dp))
                }
            }
        }
    }
}

private fun calcCals(heightCm: Double, weightKg: Double, goalType: String): Int {
    val bmr = 10 * weightKg + 6.25 * heightCm - 5 * 25 + 5
    val tdee = (bmr * 1.55).toInt()
    return when (goalType) {
        "LOSE_FAST" -> tdee - 750; "LOSE_SLOW" -> tdee - 350
        "GAIN_SLOW" -> tdee + 350; "GAIN_FAST" -> tdee + 700
        else -> tdee
    }
}
