package com.shiji.app.ui.foodlibrary

import com.shiji.app.ui.components.feedbackClick
import com.shiji.app.ui.components.feedbackClickable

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
import com.shiji.app.ui.i18n.t
import com.shiji.core.common.util.PortionConverter
import com.shiji.core.data.entity.CachedFoodItemEntity

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FoodLibraryScreen(
    foods: List<CachedFoodItemEntity> = emptyList(),
    onAddFood: (CachedFoodItemEntity) -> Unit = {},
    onDeleteFood: (Long) -> Unit = {},
    onSelectFood: (CachedFoodItemEntity) -> Unit = {},
    onBack: () -> Unit = {}
) {
    var searchQuery by remember { mutableStateOf("") }
    var showAddDialog by remember { mutableStateOf(false) }

    val filtered = remember(foods, searchQuery) {
        if (searchQuery.isBlank()) foods
        else foods.filter { it.name.contains(searchQuery, ignoreCase = true) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(t("个人食物库", "個人食物庫", "Food Library", "マイ食品リスト", "Biblioteca", "Mes aliments"), fontWeight = FontWeight.SemiBold) },
                navigationIcon = { IconButton(onClick = feedbackClick(onBack)) { Icon(Icons.Filled.ArrowBack, t("返回", "返回", "Back", "戻る", "Volver", "Retour")) } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            OutlinedTextField(value = searchQuery, onValueChange = { searchQuery = it },
                placeholder = { Text(t("搜索食物...", "搜尋食物...", "Search foods...", "食品を検索...", "Buscar...", "Rechercher...")) },
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                leadingIcon = { Icon(Icons.Filled.Search, t("搜索", "搜尋", "Search", "検索", "Buscar", "Rechercher")) },
                shape = RoundedCornerShape(12.dp), singleLine = true)

            if (foods.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("🍽️", style = MaterialTheme.typography.displayLarge)
                        Spacer(Modifier.height(16.dp))
                        Text(t("还没有添加食物", "還沒有新增食物", "No saved foods yet", "食品がまだ登録されていません", "Aún no hay alimentos guardados", "Aucun aliment enregistré"),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(t("在记录确认页点击「加入食物库」即可添加", "在紀錄確認頁點擊「加入食物庫」即可新增", "Tap \"Save to Library\" when logging a meal", "記録確認画面で「マイ食品に追加」を押すと保存されます", "Pulsa «Guardar en biblioteca» al registrar", "Appuyez sur « Ajouter aux favoris » lors de la saisie"),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.outline)
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filtered, key = { it.id }) { item ->
                        Card(
                            modifier = Modifier.fillMaxWidth().feedbackClickable { onSelectFood(item) },
                            shape = RoundedCornerShape(16.dp),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                        ) {
                            Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text("🍽️", style = MaterialTheme.typography.titleLarge)
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(item.name, fontWeight = FontWeight.SemiBold,
                                        style = MaterialTheme.typography.bodyLarge)
                                    val portionStr = if (item.defaultPortion % 1 == 0.0) item.defaultPortion.toInt().toString()
                                        else String.format("%.1f", item.defaultPortion)
                                    Text(
                                        "${portionStr}${item.defaultUnit} · ${item.caloriesPer100g.toInt()}kcal · ${t("蛋白", "蛋白", "P", "P", "P", "P")}${item.proteinPer100g.toInt()}g · ${t("碳水", "碳水", "C", "C", "C", "G")}${item.carbsPer100g.toInt()}g · ${t("脂肪", "脂肪", "F", "F", "G", "L")}${item.fatPer100g.toInt()}g",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = feedbackClick { onDeleteFood(item.id) }) {
                                    Icon(Icons.Filled.Delete, t("删除", "刪除", "Delete", "削除", "Eliminar", "Supprimer"), tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                    item { Spacer(Modifier.height(16.dp)) }
                }
            }
        }
    }

    if (showAddDialog) {
        val defaultUnitStr = PortionConverter.PortionUnit.SERVING.localizedDisplay()
        var newName by remember { mutableStateOf("") }
        var newPortion by remember { mutableStateOf("1") }
        var newUnit by remember { mutableStateOf(defaultUnitStr) }
        var newCal by remember { mutableStateOf("") }
        var newProtein by remember { mutableStateOf("") }
        var newCarbs by remember { mutableStateOf("") }
        var newFat by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text(t("添加食物", "新增食物", "Add Food", "食品を追加", "Añadir alimento", "Ajouter un aliment")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = newName, onValueChange = { newName = it },
                        label = { Text(t("名称", "名稱", "Name", "名前", "Nombre", "Nom")) }, singleLine = true, shape = RoundedCornerShape(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = newPortion,
                            onValueChange = { newPortion = it.filter { it.isDigit() || it == '.' } },
                            label = { Text(t("份量", "份量", "Portion", "分量", "Porción", "Portion")) }, modifier = Modifier.weight(1f), singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            shape = RoundedCornerShape(10.dp))
                        OutlinedTextField(value = newUnit, onValueChange = { newUnit = it },
                            label = { Text(t("单位", "單位", "Unit", "単位", "Unidad", "Unité")) }, modifier = Modifier.weight(0.8f), singleLine = true,
                            shape = RoundedCornerShape(10.dp))
                    }
                    OutlinedTextField(value = newCal,
                        onValueChange = { newCal = it.filter { it.isDigit() || it == '.' } },
                        label = { Text(t("热量 (kcal)", "熱量 (kcal)", "Calories (kcal)", "カロリー (kcal)", "Calorías (kcal)", "Calories (kcal)")) }, singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = RoundedCornerShape(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        OutlinedTextField(value = newProtein,
                            onValueChange = { newProtein = it.filter { it.isDigit() || it == '.' } },
                            label = { Text(t("蛋白g", "蛋白g", "P g", "P g", "P g", "P g")) }, modifier = Modifier.weight(1f), singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            shape = RoundedCornerShape(10.dp))
                        OutlinedTextField(value = newCarbs,
                            onValueChange = { newCarbs = it.filter { it.isDigit() || it == '.' } },
                            label = { Text(t("碳水g", "碳水g", "C g", "C g", "C g", "G g")) }, modifier = Modifier.weight(1f), singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            shape = RoundedCornerShape(10.dp))
                        OutlinedTextField(value = newFat,
                            onValueChange = { newFat = it.filter { it.isDigit() || it == '.' } },
                            label = { Text(t("脂肪g", "脂肪g", "F g", "F g", "G g", "L g")) }, modifier = Modifier.weight(1f), singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            shape = RoundedCornerShape(10.dp))
                    }
                }
            },
            confirmButton = {
                Button(onClick = feedbackClick {
                    if (newName.isNotBlank()) {
                        onAddFood(CachedFoodItemEntity(
                            name = newName,
                            caloriesPer100g = newCal.toDoubleOrNull() ?: 0.0,
                            proteinPer100g = newProtein.toDoubleOrNull() ?: 0.0,
                            carbsPer100g = newCarbs.toDoubleOrNull() ?: 0.0,
                            fatPer100g = newFat.toDoubleOrNull() ?: 0.0,
                            defaultPortion = newPortion.toDoubleOrNull() ?: 1.0,
                            defaultUnit = newUnit.ifBlank { defaultUnitStr }))
                        showAddDialog = false
                    }
                }) { Text(t("添加", "新增", "Add", "追加", "Añadir", "Ajouter")) }
            },
            dismissButton = { TextButton(onClick = feedbackClick { showAddDialog = false }) { Text(t("取消", "取消", "Cancel", "キャンセル", "Cancelar", "Annuler")) } }
        )
    }
}
