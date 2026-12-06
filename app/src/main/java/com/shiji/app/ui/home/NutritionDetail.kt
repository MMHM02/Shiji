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
    val names = listOf("蛋白质", "碳水", "脂肪")
    val targets = listOf(goal?.proteinTargetGrams ?: 60.0, goal?.carbsTargetGrams ?: 250.0, goal?.fatTargetGrams ?: 65.0)
    fun grams(item: FoodRecordEntity, index: Int) = when (index) {
        0 -> item.proteinGrams
        1 -> item.carbsGrams
        else -> item.fatGrams
    }
    fun format(value: Double) = String.format(Locale.getDefault(), "%.1f g", value)
    Scaffold(topBar = {
        TopAppBar(title = { Text("营养明细") }, navigationIcon = {
            IconButton(onClick = feedbackClick(onBack)) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "返回") }
        }, actions = { TextButton(onClick = feedbackClick(onEditGoal)) { Text("调整目标") } })
    }) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item { Text(date.toString(), color = MaterialTheme.colorScheme.onSurfaceVariant) }
            items(names.size) { index ->
                val total = records.sumOf { grams(it, index) }
                val target = targets[index]
                Surface(shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(names[index], fontWeight = FontWeight.SemiBold)
                        Text("${format(total)} / ${format(target)}", style = MaterialTheme.typography.titleLarge)
                        NutrientProgress(total.toFloat(), target.toFloat(), colors[index], 0L, true)
                        Text(if (total > target) "超出 ${format(total - target)}" else "距离目标 ${format(target - total)}",
                            style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            item {
                Text("食物贡献", style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    names.forEachIndexed { index, name ->
                        FilterChip(selected = metric == index, onClick = feedbackClick { metric = index }, label = { Text(name) })
                    }
                }
                if (records.isEmpty()) Text("当天暂无饮食记录", style = MaterialTheme.typography.bodyMedium)
            }
            items(records.sortedByDescending { grams(it, metric) }) { item ->
                ListItem(headlineContent = { Text(item.foodName) }, supportingContent = { Text(item.recordTime) },
                    trailingContent = { Text(format(grams(item, metric)), color = colors[metric]) })
            }
        }
    }
}
