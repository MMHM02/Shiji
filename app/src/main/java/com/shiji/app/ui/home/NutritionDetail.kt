package com.shiji.app.ui.home

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.shiji.app.ui.components.NutrientProgress
import com.shiji.app.ui.components.feedbackClick
import com.shiji.app.ui.i18n.currentLang
import com.shiji.app.ui.i18n.t
import com.shiji.core.common.i18n.I18nFormats
import com.shiji.core.data.entity.FoodRecordEntity
import com.shiji.core.data.entity.UserGoalEntity
import java.time.LocalDate
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun NutritionDetail(
    records: List<FoodRecordEntity>, goal: UserGoalEntity?, date: LocalDate,
    onBack: () -> Unit, onEditGoal: () -> Unit, colors: List<Color>
) {
    var metric by remember { mutableIntStateOf(0) }
    val activeLang = currentLang()
    val names = listOf(
        t("蛋白质", "蛋白質", "Protein", "たんぱく質", "Proteína", "Protéines"),
        t("碳水", "碳水", "Carbs", "炭水化物", "Carbos", "Glucides"),
        t("脂肪", "脂肪", "Fat", "脂質", "Grasas", "Lipides")
    )
    val targets = listOf(goal?.proteinTargetGrams ?: 60.0, goal?.carbsTargetGrams ?: 250.0, goal?.fatTargetGrams ?: 65.0)
    fun grams(item: FoodRecordEntity, index: Int) = when (index) {
        0 -> item.proteinGrams
        1 -> item.carbsGrams
        else -> item.fatGrams
    }
    fun format(value: Double) = String.format(activeLang.javaLocale, "%.1f g", value)
    Scaffold(topBar = {
        TopAppBar(
            title = { Text(t("营养明细", "營養明細", "Nutrition Details", "栄養詳細", "Detalle nutricional", "Détails nutrition")) },
            navigationIcon = {
                IconButton(onClick = feedbackClick(onBack)) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, t("返回", "返回", "Back", "戻る", "Volver", "Retour"))
                }
            },
            actions = {
                TextButton(onClick = feedbackClick(onEditGoal)) {
                    Text(t("调整目标", "調整目標", "Edit Goals", "目標変更", "Editar", "Objectifs"))
                }
            }
        )
    }) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item { Text(I18nFormats.fullDate(date, activeLang), color = MaterialTheme.colorScheme.onSurfaceVariant) }
            items(names.size) { index ->
                val total = records.sumOf { grams(it, index) }
                val target = targets[index]
                Surface(shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(names[index], fontWeight = FontWeight.SemiBold)
                        Text("${format(total)} / ${format(target)}", style = MaterialTheme.typography.titleLarge)
                        NutrientProgress(total.toFloat(), target.toFloat(), colors[index], 0L, true)
                        Text(
                            if (total > target) "${t("超出", "超出", "Over by", "超過", "Exceso de", "Dépassé de")} ${format(total - target)}"
                            else "${t("距离目标", "距離目標", "Remaining", "残り", "Restante", "Reste")} ${format(target - total)}",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
            item {
                Text(t("食物贡献", "食物貢獻", "Top Contributors", "食品別の内訳", "Aporte por alimento", "Apport par aliment"), style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    names.forEachIndexed { index, name ->
                        FilterChip(selected = metric == index, onClick = feedbackClick { metric = index }, label = { Text(name) })
                    }
                }
                if (records.isEmpty()) Text(
                    t("当天暂无饮食记录", "當天暫無飲食紀錄", "No meals logged for this day", "この日の食事記録はありません", "Sin comidas registradas", "Aucun repas ce jour"),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            items(records.sortedByDescending { grams(it, metric) }) { item ->
                ListItem(headlineContent = { Text(item.foodName) }, supportingContent = { Text(item.recordTime) },
                    trailingContent = { Text(format(grams(item, metric)), color = colors[metric]) })
            }
        }
    }
}
