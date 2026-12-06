package com.shiji.app.ui.home

import androidx.compose.foundation.interaction.MutableInteractionSource
import com.shiji.app.ui.components.pressScale

import com.shiji.app.ui.components.feedbackClick

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.ui.text.font.FontWeight
import com.shiji.app.ui.components.MetricBarTrack
import com.shiji.app.ui.components.rememberProgressMotion
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.luminance
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.shiji.core.data.entity.HealthMetricEntity
import java.time.LocalDate

internal val ExerciseOrange = Color(0xFFED852C)

@Composable
internal fun ExerciseBar(total: Float, goal: Int, deduction: State<Float>, net: Boolean, height: Dp,
    visit: Long?, active: Boolean, color: Color, onToggle: () -> Unit) {
    val motion = rememberProgressMotion(total, visit, active)
    fun amount(): Float = if (net || deduction.value > 0f) total * (1f - deduction.value) else motion.amount.value
    Column(Modifier.width(52.dp).height(height), horizontalAlignment = Alignment.CenterHorizontally) {
        MetricBarTrack(Modifier.weight(1f).width(20.dp), color, goal, total == 0f,
            ::amount, { motion.track.value }, {
                val fraction = deduction.value
                if (fraction > 0f && fraction < 1f) kotlin.math.sin(fraction * Math.PI).toFloat()
                else motion.light(total)
            }, { if (deduction.value > 0f) net else total < motion.start })
        Spacer(Modifier.height(6.dp))
        Text("🏃", modifier = Modifier.clearAndSetSemantics { contentDescription = "运动" }, style = MaterialTheme.typography.bodySmall)
        Text("${amount().toInt()}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold,
            color = color)
        Text("/$goal", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        val press = remember { MutableInteractionSource() }
        IconButton(onClick = feedbackClick(onToggle), enabled = total > 0,
            modifier = Modifier.pressScale(press), interactionSource = press) {
            Icon(Icons.Rounded.PlayArrow, if (net) "查看原始摄入" else "查看运动抵扣",
                Modifier.size(28.dp).rotate(if (net) 180f else 0f),
                tint = color.copy(alpha = if (total > 0) 1f else .38f))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ExerciseDialog(date: LocalDate, records: List<HealthMetricEntity>,
    goal: Int, setGoal: (Int) -> Unit, save: (HealthMetricEntity?, Int) -> Unit, delete: (Long) -> Unit, dismiss: () -> Unit) {
    var editing by remember { mutableStateOf<HealthMetricEntity?>(null) }
    var input by remember { mutableStateOf("") }
    var deleting by remember { mutableStateOf<HealthMetricEntity?>(null) }
    var goalInput by remember { mutableStateOf<String?>(null) }
    goalInput?.let { draft ->
        AlertDialog(onDismissRequest = { goalInput = null }, title = { Text("每日运动目标") },
            text = { OutlinedTextField(draft, { goalInput = it.filter(Char::isDigit).take(6) },
                label = { Text("目标 (kcal)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true) },
            confirmButton = { TextButton(enabled = (draft.toIntOrNull() ?: 0) > 0,
                onClick = feedbackClick { setGoal(draft.toInt()); goalInput = null }) { Text("保存目标") } },
            dismissButton = { TextButton(onClick = feedbackClick { goalInput = null }) { Text("取消") } })
        return
    }
    val pending = deleting
    if (pending != null) {
        AlertDialog(onDismissRequest = { deleting = null }, title = { Text("删除这笔运动记录？") },
            text = { Text("${pending.recordDate} · ${pending.value.toInt()} kcal") },
            confirmButton = { TextButton(onClick = feedbackClick {
                delete(pending.id)
                if (editing?.id == pending.id) { editing = null; input = "" }
                deleting = null
            }) { Text("删除") } },
            dismissButton = { TextButton(onClick = feedbackClick { deleting = null }) { Text("取消") } })
        return
    }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val colors = MaterialTheme.colorScheme
    val accent = if (colors.surface.luminance() > .5f) Color(0xFF98470E) else Color(0xFFFFB782)
    val list = androidx.compose.foundation.lazy.rememberLazyListState()
    LaunchedEffect(editing?.id) { if (editing != null) list.animateScrollToItem(0) }
    ModalBottomSheet(onDismissRequest = dismiss, sheetState = sheetState, containerColor = colors.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)) {
        LazyColumn(state = list, contentPadding = PaddingValues(start = 24.dp, end = 24.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.fillMaxWidth().imePadding()) {
            item {
                Text("${date.monthValue}月${date.dayOfMonth}日", style = MaterialTheme.typography.labelLarge,
                    color = colors.onSurfaceVariant)
                Text(if (editing == null) "记录运动" else "修改运动记录",
                    style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            }
            item {
                Surface(color = ExerciseOrange.copy(alpha = .11f), shape = RoundedCornerShape(18.dp)) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("当日消耗", style = MaterialTheme.typography.labelMedium, color = accent)
                            Text("${records.sumOf { it.value }.toInt()} kcal",
                                style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                        }
                        TextButton(onClick = feedbackClick { goalInput = goal.toString() }) {
                            Text("目标 $goal kcal  ›", color = accent)
                        }
                    }
                }
            }
            item {
                OutlinedTextField(value = input, onValueChange = { input = it.filter(Char::isDigit).take(6) },
                    modifier = Modifier.fillMaxWidth(), label = { Text("本次运动消耗") }, suffix = { Text("kcal") },
                    shape = RoundedCornerShape(14.dp), singleLine = true,
                    textStyle = MaterialTheme.typography.headlineSmall,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            }
            item {
                Button(enabled = (input.toIntOrNull() ?: 0) > 0, onClick = feedbackClick { save(editing, input.toInt()); dismiss() },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp), shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = accent,
                        contentColor = if (accent.luminance() > .5f) Color.Black else Color.White)) {
                    Text(if (editing == null) "保存记录" else "保存修改")
                }
            }
            if (records.isNotEmpty()) {
                item { Text("当日记录", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold) }
                items(records, key = { it.id }) { entry ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("${entry.value.toInt()} kcal", style = MaterialTheme.typography.titleMedium)
                            Text(entry.recordTime, style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
                        }
                        TextButton(onClick = feedbackClick { editing = entry; input = entry.value.toInt().toString() }) { Text("修改") }
                        TextButton(onClick = feedbackClick { deleting = entry }) { Text("删除", color = colors.error) }
                    }
                }
            }
        }
    }
}
