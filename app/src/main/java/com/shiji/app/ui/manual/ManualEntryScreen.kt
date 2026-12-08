package com.shiji.app.ui.manual

import com.shiji.app.ui.components.feedbackClick
import com.shiji.app.ui.components.feedbackClickable
import com.shiji.app.ui.components.feedbackToggle

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.shiji.core.common.util.PortionConverter
import com.shiji.core.common.util.PortionConverter.PortionUnit
import com.shiji.core.data.entity.CachedFoodItemEntity
import com.shiji.core.data.entity.FoodRecordEntity
import androidx.hilt.navigation.compose.hiltViewModel
import com.shiji.app.ui.foodconfirm.mealTypeShortOptions
import com.shiji.app.ui.i18n.t
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManualEntryScreen(
    onSaved: (FoodRecordEntity) -> Unit = {},
    onBack: () -> Unit = {},
    selectedDate: LocalDate = LocalDate.now(),
    cachedFoods: List<CachedFoodItemEntity> = emptyList(),
    onSearchFoods: (String) -> List<CachedFoodItemEntity> = { emptyList() },
    viewModel: ManualEntryViewModel = hiltViewModel()
) {
    var foodName by remember { mutableStateOf("") }
    var portion by remember { mutableStateOf("100") }
    var selectedUnit by remember { mutableStateOf(PortionUnit.GRAMS.name) }
    val unitObj = PortionUnit.entries.firstOrNull { it.name.equals(selectedUnit, ignoreCase = true) }
    val unitLabel = unitObj?.localizedDisplay() ?: selectedUnit
    var linkedFood by remember { mutableStateOf<CachedFoodItemEntity?>(null) }
    var calories by remember { mutableStateOf("") }
    var protein by remember { mutableStateOf("") }
    var carbs by remember { mutableStateOf("") }
    var fat by remember { mutableStateOf("") }
    var selectedMeal by remember { mutableStateOf(PortionConverter.inferMealType()) }
    var showUnitPicker by remember { mutableStateOf(false) }
    var showFoodSuggestions by remember { mutableStateOf(false) }

    val digitFilter = { c: Char -> c.isDigit() || c == '.' }
    fun fillNutrition(item: CachedFoodItemEntity, amount: Double) {
        val nutrition = item.nutritionForPortion(amount)
        calories = nutrition.calories.asInput()
        protein = nutrition.protein.asInput()
        carbs = nutrition.carbs.asInput()
        fat = nutrition.fat.asInput()
    }

    // Auto-suggest from food library
    val matches = remember(foodName, cachedFoods) {
        if (foodName.length >= 1) cachedFoods.filter { it.name.contains(foodName, ignoreCase = true) }.take(5)
        else emptyList()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(t("手动添加食物", "手動新增食物", "Manual Food Entry", "食品を手動追加", "Registro manual", "Saisie manuelle"), fontWeight = FontWeight.SemiBold) },
                navigationIcon = { IconButton(onClick = feedbackClick(onBack)) { Icon(Icons.Filled.ArrowBack, t("返回", "返回", "Back", "戻る", "Volver", "Retour")) } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Food name with search
            item {
                OutlinedTextField(
                    value = foodName, onValueChange = {
                        foodName = it
                        linkedFood = null
                        showFoodSuggestions = it.isNotEmpty()
                    },
                    label = { Text(t("食物名称", "食物名稱", "Food Name", "食品名", "Alimento", "Aliment")) },
                    placeholder = { Text(t("如：宫保鸡丁盖饭", "如：宮保雞丁蓋飯", "e.g., Grilled chicken bowl", "例：鶏胸肉サラダ", "Ej.: Pollo a la plancha", "Ex. : Poulet grillé")) },
                    modifier = Modifier.fillMaxWidth(),
                    trailingIcon = { Icon(Icons.Filled.Search, t("搜索", "搜尋", "Search", "検索", "Buscar", "Rechercher")) },
                    shape = RoundedCornerShape(12.dp)
                )
            }
            if (showFoodSuggestions && matches.isNotEmpty()) {
                items(matches) { item ->
                    Card(
                        modifier = Modifier.fillMaxWidth().feedbackClickable {
                            foodName = item.name
                            portion = item.defaultPortion.asInput()
                            selectedUnit = item.defaultUnit
                            linkedFood = item
                            fillNutrition(item, item.defaultPortion)
                            showFoodSuggestions = false
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("🍽️", style = MaterialTheme.typography.titleLarge)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(item.name, fontWeight = FontWeight.Medium)
                                val unit = PortionUnit.entries.firstOrNull { it.name.equals(item.defaultUnit, ignoreCase = true) }
                                    ?.localizedDisplay() ?: item.defaultUnit
                                Text("${item.defaultPortion.asInput()} $unit · ${item.caloriesPer100g.asInput()} kcal",
                                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }

            // Portion + Unit
            item {
                Text(t("份量与单位", "份量與單位", "Portion & Unit", "分量と単位", "Porción y unidad", "Portion et unité"),
                    style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = portion, onValueChange = {
                            portion = it.filter(digitFilter)
                            val amount = portion.toDoubleOrNull()?.takeIf { n -> n.isFinite() && n > 0.0 }
                            val food = linkedFood
                            if (amount != null && food != null) fillNutrition(food, amount)
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp)
                    )
                    Box {
                        OutlinedButton(onClick = feedbackClick { showUnitPicker = true }) { Text(unitLabel) }
                        DropdownMenu(expanded = showUnitPicker, onDismissRequest = { showUnitPicker = false }) {
                            PortionUnit.entries.forEach { unit ->
                                DropdownMenuItem(text = { Text("${unit.localizedDisplay()} (${unit.name})") },
                                    onClick = feedbackClick {
                                        if (!unit.name.equals(selectedUnit, ignoreCase = true)) linkedFood = null
                                        selectedUnit = unit.name
                                        showUnitPicker = false
                                    })
                            }
                        }
                    }
                }
            }

            // AI Calculate button
            item {
                var aiLoading by remember { mutableStateOf(false) }
                var aiResult by remember { mutableStateOf<String?>(null) }
                val aiDoneMsg = t("✅ AI 已估算", "✅ AI 已估算", "✅ Estimated by AI", "✅ AI が算出", "✅ Estimado por IA", "✅ Estimé par IA")
                val offlineMsg = t("⚡ 离线估算", "⚡ 離線估算", "⚡ Offline Estimate", "⚡ オフライン算出", "⚡ Estimación local", "⚡ Estimation locale")
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(t("营养素", "營養素", "Nutrition", "栄養素", "Nutrición", "Nutrition"),
                        style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f))
                    Button(
                        onClick = feedbackClick {
                            if (foodName.isNotBlank()) {
                                aiLoading = true; aiResult = null
                                linkedFood = null
                                viewModel.estimate(foodName, portion, unitLabel) { estimate ->
                                    if (estimate != null) {
                                        calories = estimate.calories.toInt().toString()
                                        protein = estimate.protein.toInt().toString()
                                        carbs = estimate.carbs.toInt().toString()
                                        fat = estimate.fat.toInt().toString()
                                        aiResult = aiDoneMsg
                                    } else {
                                        // Offline fallback based on food name
                                        val fn = foodName.lowercase()
                                        val hasProtein = listOf("鸡", "雞", "肉", "chicken", "meat", "beef", "pork", "鶏", "肉", "pollo", "carne", "poulet", "viande").any { it in fn }
                                        val hasCarb = listOf("面", "麵", "饭", "飯", "noodle", "rice", "pasta", "麺", "ご飯", "arroz", "fideos", "riz", "pâtes").any { it in fn }
                                        val hasEgg = listOf("蛋", "egg", "卵", "huevo", "œuf", "oeuf").any { it in fn }
                                        val hasDrink = listOf("奶", "豆浆", "豆漿", "milk", "soy", "牛乳", "豆乳", "leche", "lait").any { it in fn }
                                        val hasBread = listOf("包", "bread", "toast", "パン", "pan", "pain").any { it in fn }
                                        val hasFried = listOf("炸", "油", "fried", "oil", "揚げ", "frito", "frit").any { it in fn }
                                        calories = when { hasProtein -> "450"; hasCarb -> "500"; hasEgg -> "150"; hasDrink -> "120"; else -> "300" }
                                        protein = when { hasProtein || hasEgg -> "25"; else -> "12" }
                                        carbs = when { hasCarb || hasBread -> "60"; else -> "25" }
                                        fat = when { hasFried -> "20"; else -> "8" }
                                        aiResult = offlineMsg
                                    }
                                    aiLoading = false
                                }
                            }
                        },
                        enabled = foodName.isNotBlank() && !aiLoading,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(if (aiLoading) Icons.Filled.MoreVert else Icons.Filled.Send, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (aiLoading) t("计算中...", "計算中...", "Estimating...", "計算中...", "Calculando...", "Calcul...") else "🤖 ${t("AI 计算", "AI 計算", "AI Estimate", "AI で計算", "Calcular IA", "Estimer IA")}")
                    }
                }
                if (aiResult != null) {
                    Text(aiResult!!, style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary)
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = calories, onValueChange = { linkedFood = null; calories = it.filter(digitFilter) },
                        label = { Text(t("热量(kcal)", "熱量(kcal)", "Calories(kcal)", "カロリー", "Calorías", "Calories")) }, modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), shape = RoundedCornerShape(12.dp))
                    OutlinedTextField(value = protein, onValueChange = { linkedFood = null; protein = it.filter(digitFilter) },
                        label = { Text(t("蛋白(g)", "蛋白(g)", "Protein(g)", "たんぱく質(g)", "Proteína(g)", "Protéines(g)")) }, modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), shape = RoundedCornerShape(12.dp))
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = carbs, onValueChange = { linkedFood = null; carbs = it.filter(digitFilter) },
                        label = { Text(t("碳水(g)", "碳水(g)", "Carbs(g)", "炭水化物(g)", "Carbos(g)", "Glucides(g)")) }, modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), shape = RoundedCornerShape(12.dp))
                    OutlinedTextField(value = fat, onValueChange = { linkedFood = null; fat = it.filter(digitFilter) },
                        label = { Text(t("脂肪(g)", "脂肪(g)", "Fat(g)", "脂質(g)", "Grasas(g)", "Lipides(g)")) }, modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), shape = RoundedCornerShape(12.dp))
                }
            }

            // Meal type
            item {
                Text(t("餐次", "餐次", "Meal", "食事区分", "Comida", "Repas"),
                    style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    mealTypeShortOptions().forEach { (type, label) ->
                        FilterChip(selected = selectedMeal == type, onClick = feedbackClick { selectedMeal = type },
                            label = { Text(label, style = MaterialTheme.typography.bodySmall) })
                    }
                }
            }

            // Save
            item {
                Spacer(Modifier.height(16.dp))
                // Add to library checkbox
                var addToLib by remember { mutableStateOf(false) }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(checked = addToLib, onCheckedChange = feedbackToggle { addToLib = it })
                    Text("📦 ${t("同时加入个人食物库", "同時加入個人食物庫", "Also save to Food Library", "マイ食品リストにも保存", "Guardar también en biblioteca", "Enregistrer dans Mes aliments")}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(Modifier.height(4.dp))

                val validPortion = portion.toDoubleOrNull()?.takeIf { it.isFinite() && it > 0.0 }
                val unnamed = t("未命名食物", "未命名食物", "Unnamed food", "名称未設定の食品", "Alimento sin nombre", "Aliment sans nom")
                Button(onClick = feedbackClick {
                    val p = requireNotNull(validPortion)
                    val c = calories.toDoubleOrNull() ?: 0.0
                    val pr = protein.toDoubleOrNull() ?: 0.0
                    val cb = carbs.toDoubleOrNull() ?: 0.0
                    val f = fat.toDoubleOrNull() ?: 0.0
                    val record = FoodRecordEntity(
                        foodName = foodName.ifBlank { unnamed },
                        portion = p, portionUnit = selectedUnit,
                        calories = c, proteinGrams = pr, carbsGrams = cb, fatGrams = f,
                        mealType = selectedMeal,
                        recordDate = selectedDate.format(DateTimeFormatter.ISO_LOCAL_DATE),
                        recordTime = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm")),
                        source = "MANUAL"
                    )
                    if (addToLib) {
                        viewModel.addToLibrary(foodName.ifBlank { unnamed }, p, selectedUnit, c, pr, cb, f)
                    }
                    onSaved(record)
                }, modifier = Modifier.fillMaxWidth().height(52.dp), enabled = foodName.isNotBlank() && validPortion != null,
                    shape = RoundedCornerShape(26.dp)) {
                    Icon(Icons.Filled.Add, null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(t("保存记录", "儲存紀錄", "Save Meal", "記録を保存", "Guardar", "Enregistrer"), style = MaterialTheme.typography.bodyLarge)
                }
            }
            item { Spacer(Modifier.height(32.dp)) }
        }
    }
}

private fun Double.asInput(): String = toBigDecimal().stripTrailingZeros().toPlainString()
