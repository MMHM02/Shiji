package com.shiji.app.ui.onboarding

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Balance
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.TrackChanges
import androidx.compose.material.icons.outlined.TrendingDown
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.shiji.app.ui.components.feedbackClick
import com.shiji.app.ui.i18n.LanguageOptionList
import com.shiji.app.ui.i18n.currentAppLanguageSelection
import com.shiji.app.ui.i18n.currentLang
import com.shiji.app.ui.i18n.t
import com.shiji.app.ui.theme.Carbs
import com.shiji.app.ui.theme.Fat
import com.shiji.app.ui.theme.Protein
import com.shiji.core.common.i18n.AppLanguage
import com.shiji.core.common.i18n.AppLocale

private const val TOTAL_STEPS = 4

@Composable
fun OnboardingScreen(
    step: Int = 1,
    onStepChange: (Int) -> Unit = {},
    appLanguage: AppLanguage = AppLocale.language,
    onSelectLanguage: (AppLanguage) -> Unit = {},
    onComplete: (
        heightCm: Double,
        weightKg: Double,
        goalType: String,
        dailyCals: Double,
        protein: Double,
        carbs: Double,
        fat: Double
    ) -> Unit = { _, _, _, _, _, _, _ -> },
    onSkip: () -> Unit = {},
    onNavigateToAiSettings: () -> Unit = {}
) {
    val safeStep = step.coerceIn(1, TOTAL_STEPS)
    var height by rememberSaveable { mutableStateOf("") }
    var weight by rememberSaveable { mutableStateOf("") }
    var selectedGoal by rememberSaveable { mutableStateOf("LOSE_SLOW") }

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

    val colors = MaterialTheme.colorScheme
    val selectedLanguage = currentAppLanguageSelection().takeIf { appLanguage == AppLocale.language } ?: appLanguage

    Scaffold(
        containerColor = colors.background
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            colors.primary.copy(alpha = 0.08f),
                            colors.background,
                            colors.background
                        )
                    )
                )
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .fillMaxSize()
                    .padding(horizontal = 24.dp)
            ) {
                OnboardingHeader(
                    step = safeStep,
                    totalSteps = TOTAL_STEPS,
                    showSkip = safeStep < TOTAL_STEPS,
                    onSkip = onSkip
                )

                AnimatedContent(
                    targetState = safeStep,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    transitionSpec = {
                        val forward = targetState >= initialState
                        (slideInHorizontally(tween(260)) { width -> if (forward) width / 4 else -width / 4 } +
                            fadeIn(tween(240))) togetherWith
                            (slideOutHorizontally(tween(220)) { width -> if (forward) -width / 5 else width / 5 } +
                                fadeOut(tween(180)))
                    },
                    label = "onboardingStep"
                ) { currentStep ->
                    when (currentStep) {
                        1 -> LanguageWelcomeStep(
                            selectedLanguage = selectedLanguage,
                            onSelectLanguage = onSelectLanguage
                        )
                        2 -> GoalSetupStep(
                            height = height,
                            onHeightChange = { height = it },
                            weight = weight,
                            onWeightChange = { weight = it },
                            heightNum = h,
                            weightNum = w,
                            selectedGoal = selectedGoal,
                            onSelectGoal = { type ->
                                if (type == "CUSTOM" && selectedGoal != "CUSTOM") {
                                    customCals = autoCals.toString()
                                    customProtein = (autoCals * 0.25 / 4).toInt().toString()
                                    customCarbs = (autoCals * 0.50 / 4).toInt().toString()
                                    customFat = (autoCals * 0.25 / 9).toInt().toString()
                                }
                                selectedGoal = type
                            },
                            customCals = customCals,
                            onCustomCals = { customCals = it },
                            customProtein = customProtein,
                            onCustomProtein = { customProtein = it },
                            customCarbs = customCarbs,
                            onCustomCarbs = { customCarbs = it },
                            customFat = customFat,
                            onCustomFat = { customFat = it },
                            finalCals = finalCals,
                            finalProtein = finalProtein,
                            finalCarbs = finalCarbs,
                            finalFat = finalFat
                        )
                        3 -> AiSetupStep(onNavigateToAiSettings = onNavigateToAiSettings)
                        else -> ReadyStep(
                            selectedLanguage = selectedLanguage,
                            finalCals = finalCals,
                            finalProtein = finalProtein,
                            finalCarbs = finalCarbs,
                            finalFat = finalFat
                        )
                    }
                }

                OnboardingFooter(
                    step = safeStep,
                    onBack = { onStepChange((safeStep - 1).coerceAtLeast(1)) },
                    onNext = {
                        if (safeStep < TOTAL_STEPS) {
                            onStepChange(safeStep + 1)
                        } else {
                            onComplete(
                                h,
                                w,
                                selectedGoal,
                                finalCals.toDouble(),
                                finalProtein.toDouble(),
                                finalCarbs.toDouble(),
                                finalFat.toDouble()
                            )
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun OnboardingHeader(
    step: Int,
    totalSteps: Int,
    showSkip: Boolean,
    onSkip: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 14.dp, bottom = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.surfaceContainerHigh
            ) {
                Text(
                    text = "$step / $totalSteps",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                )
            }
            if (showSkip) {
                TextButton(onClick = feedbackClick(onSkip)) {
                    Text(t("跳过", "略過", "Skip", "スキップ", "Omitir", "Passer"))
                }
            } else {
                Spacer(Modifier.height(40.dp))
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(totalSteps) { index ->
                val filled = index + 1 <= step
                val active = index + 1 == step
                val segColor by animateColorAsState(
                    targetValue = if (filled) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    },
                    animationSpec = tween(260),
                    label = "stepBarColor"
                )
                val segHeight by animateDpAsState(
                    targetValue = if (active) 5.dp else 4.dp,
                    animationSpec = tween(220),
                    label = "stepBarHeight"
                )
                Box(
                    modifier = Modifier
                        .weight(if (active) 1.4f else 1f)
                        .height(segHeight)
                        .clip(RoundedCornerShape(50))
                        .background(segColor)
                )
            }
        }
    }
}

@Composable
private fun LanguageWelcomeStep(
    selectedLanguage: AppLanguage,
    onSelectLanguage: (AppLanguage) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(8.dp))
        HeroBadge(
            icon = Icons.Outlined.Restaurant,
            tint = MaterialTheme.colorScheme.primary
        )
        Spacer(Modifier.height(16.dp))
        Text(
            text = t(
                "欢迎使用食记",
                "歡迎使用食記",
                "Welcome to ShiJi",
                "食記へようこそ",
                "Bienvenido a ShiJi",
                "Bienvenue dans ShiJi"
            ),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = t(
                "记录每一餐与健康变化，选择你的偏好语言开始",
                "記錄每一餐與健康變化，選擇你的偏好語言開始",
                "Choose your preferred language for meals, health logs & AI",
                "食事と健康の記録に使う言語を選択してください",
                "Elige tu idioma para comidas, salud y asistente IA",
                "Choisissez votre langue pour vos repas, santé et IA"
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(18.dp))
        LanguageOptionList(
            selected = selectedLanguage,
            onSelect = onSelectLanguage,
            compact = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun GoalSetupStep(
    height: String,
    onHeightChange: (String) -> Unit,
    weight: String,
    onWeightChange: (String) -> Unit,
    heightNum: Double,
    weightNum: Double,
    selectedGoal: String,
    onSelectGoal: (String) -> Unit,
    customCals: String,
    onCustomCals: (String) -> Unit,
    customProtein: String,
    onCustomProtein: (String) -> Unit,
    customCarbs: String,
    onCustomCarbs: (String) -> Unit,
    customFat: String,
    onCustomFat: (String) -> Unit,
    finalCals: Int,
    finalProtein: Int,
    finalCarbs: Int,
    finalFat: Int
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        HeroBadge(
            icon = Icons.Outlined.TrackChanges,
            tint = MaterialTheme.colorScheme.primary
        )
        Spacer(Modifier.height(14.dp))
        Text(
            text = t(
                "设定每日目标",
                "設定每日目標",
                "Set Your Daily Target",
                "1日の目標を設定",
                "Define tu meta diaria",
                "Définissez vos objectifs"
            ),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = t(
                "填写身体数据，智能测算热量与三大营养素",
                "填寫身體數據，智慧試算熱量與三大營養素",
                "Enter your metrics to calculate calories and macros",
                "体格データから最適なカロリーと栄養目標を算出します",
                "Calcula tus calorías y macronutrientes diarios",
                "Calculez vos besoins quotidiens en calories et macros"
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(18.dp))

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
                value = height,
                onValueChange = { onHeightChange(it.filter { c -> c.isDigit() || c == '.' }) },
                label = { Text(t("身高 (cm)", "身高 (cm)", "Height (cm)", "身長 (cm)", "Altura (cm)", "Taille (cm)")) },
                placeholder = { Text("170") },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp),
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
            )
            OutlinedTextField(
                value = weight,
                onValueChange = { onWeightChange(it.filter { c -> c.isDigit() || c == '.' }) },
                label = { Text(t("体重 (kg)", "體重 (kg)", "Weight (kg)", "体重 (kg)", "Peso (kg)", "Poids (kg)")) },
                placeholder = { Text("70") },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp),
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
            )
        }

        Spacer(Modifier.height(18.dp))
        Text(
            text = t("目标偏好", "目標偏好", "Goal Focus", "目標タイプ", "Tipo de objetivo", "Objectif"),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))

        val presetTypes = listOf(
            Triple("LOSE_FAST", Icons.Outlined.LocalFireDepartment, t("快速减脂", "快速減脂", "Fast Fat Loss", "急速減量", "Pérdida rápida", "Perte rapide")),
            Triple("LOSE_SLOW", Icons.Outlined.TrendingDown, t("稳步减脂", "穩步減脂", "Steady Fat Loss", "緩やかな減量", "Pérdida gradual", "Perte modérée")),
            Triple("MAINTAIN", Icons.Outlined.Balance, t("维持体重", "維持體重", "Maintain Weight", "体重維持", "Mantener peso", "Maintien du poids")),
            Triple("GAIN_SLOW", Icons.Outlined.TrendingUp, t("缓慢增肌", "緩慢增肌", "Lean Gain", "緩やかな増量", "Ganancia limpia", "Prise de masse douce")),
            Triple("GAIN_FAST", Icons.Outlined.FitnessCenter, t("快速增肌", "快速增肌", "Muscle Gain", "積極的増量", "Volumen muscular", "Prise de masse")),
            Triple("CUSTOM", Icons.Outlined.Tune, t("自定义目标", "自訂目標", "Custom Target", "カスタム目標", "Personalizado", "Personnalisé"))
        )

        presetTypes.forEach { (type, icon, label) ->
            val cal = calcCals(heightNum, weightNum, type)
            val isSelected = selectedGoal == type
            Surface(
                onClick = feedbackClick { onSelectGoal(type) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 3.dp),
                shape = RoundedCornerShape(16.dp),
                color = if (isSelected) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                } else {
                    MaterialTheme.colorScheme.surface
                },
                border = BorderStroke(
                    width = if (isSelected) 1.5.dp else 1.dp,
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    }
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (type == "CUSTOM") {
                                t("手动设置热量与营养", "手動設定熱量與營養", "Set calories & macros manually", "数値を手動で入力", "Configurar manualmente", "Régler manuellement")
                            } else {
                                "$cal kcal / ${t("天", "天", "day", "日", "día", "jour")}"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    RadioButton(
                        selected = isSelected,
                        onClick = feedbackClick { onSelectGoal(type) }
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = selectedGoal == "CUSTOM",
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Column(Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = customCals,
                        onValueChange = { onCustomCals(it.filter { c -> c.isDigit() }) },
                        label = { Text(t("热量 kcal", "熱量 kcal", "Calories", "カロリー", "Calorías", "Calories")) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                    OutlinedTextField(
                        value = customProtein,
                        onValueChange = { onCustomProtein(it.filter { c -> c.isDigit() }) },
                        label = { Text(t("蛋白质 g", "蛋白質 g", "Protein g", "たんぱく質 g", "Proteína g", "Protéines g")) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = customCarbs,
                        onValueChange = { onCustomCarbs(it.filter { c -> c.isDigit() }) },
                        label = { Text(t("碳水 g", "碳水 g", "Carbs g", "炭水化物 g", "Carbos g", "Glucides g")) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                    OutlinedTextField(
                        value = customFat,
                        onValueChange = { onCustomFat(it.filter { c -> c.isDigit() }) },
                        label = { Text(t("脂肪 g", "脂肪 g", "Fat g", "脂質 g", "Grasas g", "Lipides g")) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        DailyTargetSummaryCard(
            cals = finalCals,
            protein = finalProtein,
            carbs = finalCarbs,
            fat = finalFat
        )
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun DailyTargetSummaryCard(
    cals: Int,
    protein: Int,
    carbs: Int,
    fat: Int
) {
    val totalGrams = (protein + carbs + fat).coerceAtLeast(1)
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = t("每日目标预览", "每日目標預覽", "Daily Target Preview", "1日の目標プレビュー", "Resumen diario", "Aperçu quotidien"),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "$cals kcal",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(50)),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Box(Modifier.weight(protein.toFloat() / totalGrams).fillMaxSize().background(Protein))
                Box(Modifier.weight(carbs.toFloat() / totalGrams).fillMaxSize().background(Carbs))
                Box(Modifier.weight(fat.toFloat() / totalGrams).fillMaxSize().background(Fat))
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                MacroDotLabel(Protein, "${t("蛋白", "蛋白", "P", "P", "P", "P")} ${protein}g")
                MacroDotLabel(Carbs, "${t("碳水", "碳水", "C", "C", "C", "G")} ${carbs}g")
                MacroDotLabel(Fat, "${t("脂肪", "脂肪", "F", "F", "G", "L")} ${fat}g")
            }
        }
    }
}

@Composable
private fun MacroDotLabel(color: Color, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Surface(modifier = Modifier.size(8.dp), shape = CircleShape, color = color) {}
        Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun AiSetupStep(onNavigateToAiSettings: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(16.dp))
        HeroBadge(
            icon = Icons.Outlined.AutoAwesome,
            tint = MaterialTheme.colorScheme.primary
        )
        Spacer(Modifier.height(16.dp))
        Text(
            text = t(
                "连接智能 AI 引擎",
                "連接智慧 AI 引擎",
                "Connect Your AI",
                "AI モデルを設定",
                "Conecta tu IA",
                "Connectez votre IA"
            ),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = t(
                "接入你自己的 API Key，解锁全流程智能记录体验",
                "接入你自己的 API Key，解鎖全流程智慧紀錄體驗",
                "Bring your own API Key to unlock vision and smart insights",
                "お手持ちの API Key を設定して、スマート記録を解放します",
                "Usa tu propia API Key para funciones de visión y análisis",
                "Utilisez votre propre clé API pour la reconnaissance et l'analyse"
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(22.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                AiFeatureRow(
                    icon = Icons.Outlined.PhotoCamera,
                    title = t("拍照识食 & 化验单提取", "拍照辨識 & 檢驗單擷取", "Photo Food & Lab Scan", "写真で食事・検査結果を読み取り", "Escaneo de platos y análisis", "Scan des repas et bilans"),
                    desc = t("一拍即得热量、宏量营养与检验指标", "一拍即得熱量、宏量營養與檢驗指標", "Estimate nutrients and extract lab panels in seconds", "写真から栄養素や検査項目を自動抽出", "Estima nutrientes y extrae analíticas al instante", "Estimez les apports et extrayez vos résultats")
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                AiFeatureRow(
                    icon = Icons.Outlined.Mic,
                    title = t("自然语言快速记餐", "自然語言快速記餐", "Natural Text Logging", "自然な文章ですばやく記録", "Registro por texto natural", "Saisie en langage naturel"),
                    desc = t("像聊天一样输入饮食内容，自动拆解份量", "像聊天一樣輸入飲食內容，自動拆解份量", "Describe a meal in plain words to log it automatically", "食べたものをそのまま入力するだけで自動記録", "Describe tus comidas con tus propias palabras", "Décrivez simplement votre repas pour l'enregistrer")
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                AiFeatureRow(
                    icon = Icons.Outlined.Psychology,
                    title = t("私人营养与健康顾问", "私人營養與健康顧問", "Personal AI Advisor", "パーソナル栄養アドバイザー", "Asesor nutricional IA", "Conseiller personnel IA"),
                    desc = t("结合真实记录提供个性化建议", "結合真實紀錄提供個人化建議", "Tailored suggestions grounded in your actual logs", "実際の記録データに基づいたアドバイスを提案", "Recomendaciones según tu progreso real", "Conseils adaptés à vos vraies données")
                )
            }
        }

        Spacer(Modifier.height(14.dp))
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    Icons.Outlined.Lock,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = t(
                        "密钥仅保存在本机加密存储，直连你配置的模型服务商",
                        "金鑰僅儲存在本機加密空間，直連你設定的模型服務商",
                        "Keys stay encrypted on device and connect directly to your provider",
                        "API Key は端末内に暗号化保存され、直接プロバイダーへ通信します",
                        "Tus claves se cifran en el dispositivo sin intermediarios",
                        "Vos clés restent chiffrées localement sur votre appareil"
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(Modifier.height(18.dp))
        FilledTonalButton(
            onClick = feedbackClick(onNavigateToAiSettings),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
        ) {
            Icon(Icons.Outlined.Settings, null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                t("现在配置 API Key", "立即設定 API Key", "Configure API Key Now", "今すぐ API Key を設定", "Configurar API Key ahora", "Configurer la clé API"),
                fontWeight = FontWeight.SemiBold
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = t(
                "也可以稍后在「我的 → AI 模型配置」中随时设置",
                "也可稍後於「我的 → AI 模型設定」中隨時設定",
                "You can also set this anytime in Profile → AI Models",
                "あとから「マイページ → AI モデル設定」でも変更できます",
                "También puedes hacerlo luego en Perfil → Modelos IA",
                "Modifiable plus tard dans Profil → Modèles IA"
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.outline,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun AiFeatureRow(icon: ImageVector, title: String, desc: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
            modifier = Modifier.size(38.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
            }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun ReadyStep(
    selectedLanguage: AppLanguage,
    finalCals: Int,
    finalProtein: Int,
    finalCarbs: Int,
    finalFat: Int
) {
    val activeLang = currentLang()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.weight(0.5f))
        HeroBadge(
            icon = Icons.Filled.CheckCircle,
            tint = MaterialTheme.colorScheme.primary
        )
        Spacer(Modifier.height(18.dp))
        Text(
            text = t(
                "一切准备就绪",
                "一切準備就緒",
                "You're All Set",
                "準備が整いました",
                "Todo listo",
                "Tout est prêt"
            ),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = t(
                "开始记录每日饮食、体重与健康变化吧",
                "開始記錄每日飲食、體重與健康變化吧",
                "Start tracking meals, nutrition, and daily wellness",
                "毎日の食事や健康データを気軽に記録しましょう",
                "Comienza a registrar tus comidas y tu bienestar diario",
                "Commencez à suivre vos repas et votre bien-être"
            ),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(24.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                ReadySummaryRow(
                    label = t("界面语言", "介面語言", "Language", "言語", "Idioma", "Langue"),
                    value = if (selectedLanguage == AppLanguage.SYSTEM) {
                        "${selectedLanguage.localizedLabel(activeLang)} (${activeLang.nativeName})"
                    } else {
                        selectedLanguage.localizedLabel(activeLang)
                    }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                ReadySummaryRow(
                    label = t("每日热量目标", "每日熱量目標", "Calorie Goal", "カロリー目標", "Meta calórica", "Objectif calorique"),
                    value = "$finalCals kcal"
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                ReadySummaryRow(
                    label = t("营养素分配", "營養素分配", "Macro Targets", "栄養バランス", "Macronutrientes", "Macronutriments"),
                    value = "${t("蛋白", "蛋白", "P", "P", "P", "P")} ${finalProtein}g · ${t("碳水", "碳水", "C", "C", "C", "G")} ${finalCarbs}g · ${t("脂肪", "脂肪", "F", "F", "G", "L")} ${finalFat}g"
                )
            }
        }
        Spacer(Modifier.weight(1f))
    }
}

@Composable
private fun ReadySummaryRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun HeroBadge(icon: ImageVector, tint: Color) {
    Box(contentAlignment = Alignment.Center) {
        Surface(
            modifier = Modifier.size(84.dp),
            shape = CircleShape,
            color = tint.copy(alpha = 0.12f)
        ) {}
        Surface(
            modifier = Modifier.size(62.dp),
            shape = CircleShape,
            color = tint.copy(alpha = 0.18f)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(32.dp))
            }
        }
    }
}

@Composable
private fun OnboardingFooter(
    step: Int,
    onBack: () -> Unit,
    onNext: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 16.dp)
    ) {
        if (step == 1) {
            Button(
                onClick = feedbackClick(onNext),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(26.dp)
            ) {
                Text(
                    text = t("继续", "繼續", "Continue", "次へ", "Continuar", "Continuer"),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
        } else {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(
                    onClick = feedbackClick(onBack),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp),
                    shape = RoundedCornerShape(26.dp)
                ) {
                    Text(
                        text = t("上一步", "上一步", "Back", "戻る", "Atrás", "Retour"),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Button(
                    onClick = feedbackClick(onNext),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp),
                    shape = RoundedCornerShape(26.dp)
                ) {
                    Text(
                        text = if (step == TOTAL_STEPS) {
                            t("开始使用", "開始使用", "Get Started", "はじめる", "Comenzar", "C'est parti")
                        } else {
                            t("下一步", "下一步", "Next", "次へ", "Siguiente", "Suivant")
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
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
        else -> tdee
    }
}
