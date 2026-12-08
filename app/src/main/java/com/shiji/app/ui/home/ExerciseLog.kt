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
import com.shiji.app.ui.components.ScaleRuler
import com.shiji.app.ui.components.rememberProgressMotion
import com.shiji.app.ui.i18n.currentLang
import com.shiji.app.ui.i18n.t
import com.shiji.core.common.i18n.I18nFormats
import kotlin.math.roundToInt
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
        val exerciseCd = t("运动", "運動", "Activity", "運動", "Ejercicio", "Activité")
        Text("🏃", modifier = Modifier.clearAndSetSemantics { contentDescription = exerciseCd }, style = MaterialTheme.typography.bodySmall)
        Text("${amount().toInt()}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold,
            color = color)
        Text("/$goal", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        val press = remember { MutableInteractionSource() }
        IconButton(onClick = feedbackClick(onToggle), enabled = total > 0,
            modifier = Modifier.pressScale(press), interactionSource = press) {
            Icon(
                Icons.Rounded.PlayArrow,
                if (net) t("查看原始摄入", "檢視原始攝取", "Show total intake", "総摂取を表示", "Ver ingesta bruta", "Voir apports bruts")
                else t("查看运动抵扣", "檢視運動抵扣", "Show net calories", "正味カロリーを表示", "Ver neto tras ejercicio", "Voir net après effort"),
                Modifier.size(28.dp).rotate(if (net) 180f else 0f),
                tint = color.copy(alpha = if (total > 0) 1f else .38f)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ExerciseDialog(date: LocalDate, records: List<HealthMetricEntity>,
    goal: Int, setGoal: (Int) -> Unit, save: (HealthMetricEntity?, Int) -> Unit, delete: (Long) -> Unit, dismiss: () -> Unit) {
    var editing by remember { mutableStateOf<HealthMetricEntity?>(null) }
    var rulerTarget by remember { mutableIntStateOf(200) }
    var selectedKcal by remember { mutableIntStateOf(200) }
    var isScrolling by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<HealthMetricEntity?>(null) }
    var goalInput by remember { mutableStateOf<String?>(null) }
    goalInput?.let { draft ->
        AlertDialog(onDismissRequest = { goalInput = null },
            title = { Text(t("每日运动目标", "每日運動目標", "Daily Activity Goal", "1日の運動目標", "Meta diaria de ejercicio", "Objectif d'activité")) },
            text = { OutlinedTextField(draft, { goalInput = it.filter(Char::isDigit).take(6) },
                label = { Text(t("目标 (kcal)", "目標 (kcal)", "Goal (kcal)", "目標 (kcal)", "Meta (kcal)", "Objectif (kcal)")) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true) },
            confirmButton = { TextButton(enabled = (draft.toIntOrNull() ?: 0) > 0,
                onClick = feedbackClick { setGoal(draft.toInt()); goalInput = null }) { Text(t("保存目标", "儲存目標", "Save", "保存", "Guardar", "Enregistrer")) } },
            dismissButton = { TextButton(onClick = feedbackClick { goalInput = null }) { Text(t("取消", "取消", "Cancel", "キャンセル", "Cancelar", "Annuler")) } })
        return
    }
    val pending = deleting
    if (pending != null) {
        AlertDialog(onDismissRequest = { deleting = null },
            title = { Text(t("删除这笔运动记录？", "刪除這筆運動紀錄？", "Delete this workout?", "この運動記録を削除しますか？", "¿Eliminar este ejercicio?", "Supprimer cette séance ?")) },
            text = { Text("${pending.recordDate} · ${pending.value.toInt()} kcal") },
            confirmButton = { TextButton(onClick = feedbackClick {
                delete(pending.id)
                if (editing?.id == pending.id) { editing = null; rulerTarget = 200 }
                deleting = null
            }) { Text(t("删除", "刪除", "Delete", "削除", "Eliminar", "Supprimer")) } },
            dismissButton = { TextButton(onClick = feedbackClick { deleting = null }) { Text(t("取消", "取消", "Cancel", "キャンセル", "Cancelar", "Annuler")) } })
        return
    }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val colors = MaterialTheme.colorScheme
    val accent = if (colors.surface.luminance() > .5f) Color(0xFF98470E) else Color(0xFFFFB782)
    val list = androidx.compose.foundation.lazy.rememberLazyListState()
    val activeLang = currentLang()
    LaunchedEffect(editing?.id) { if (editing != null) list.animateScrollToItem(0) }
    ModalBottomSheet(onDismissRequest = dismiss, sheetState = sheetState, containerColor = colors.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)) {
        LazyColumn(state = list, contentPadding = PaddingValues(start = 24.dp, end = 24.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.fillMaxWidth().imePadding()) {
            item {
                Text(I18nFormats.readableMonthDay(date, activeLang), style = MaterialTheme.typography.labelLarge,
                    color = colors.onSurfaceVariant)
                Text(
                    if (editing == null) t("记录运动", "記錄運動", "Log Activity", "運動を記録", "Registrar ejercicio", "Noter l'activité")
                    else t("修改运动记录", "修改運動紀錄", "Edit Activity", "運動を編集", "Editar ejercicio", "Modifier l'activité"),
                    style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold
                )
            }
            item {
                Surface(color = ExerciseOrange.copy(alpha = .11f), shape = RoundedCornerShape(18.dp)) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(t("当日消耗", "當日消耗", "Burned Today", "今日の消費", "Quemado hoy", "Dépensé"), style = MaterialTheme.typography.labelMedium, color = accent)
                            Text("${records.sumOf { it.value }.toInt()} kcal",
                                style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                        }
                        TextButton(onClick = feedbackClick { goalInput = goal.toString() }) {
                            Text("${t("目标", "目標", "Goal", "目標", "Meta", "Obj.")} $goal kcal  ›", color = accent)
                        }
                    }
                }
            }
            item {
                val presets = listOf(100, 200, 300, 500)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    presets.forEach { kcal ->
                        FilterChip(
                            selected = selectedKcal == kcal,
                            onClick = feedbackClick { rulerTarget = kcal },
                            label = { Text("${kcal} kcal", maxLines = 1, softWrap = false) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ExerciseOrange.copy(alpha = .16f),
                                selectedLabelColor = accent
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
            item {
                ScaleRuler(
                    targetValue = rulerTarget,
                    minValue = 10,
                    maxValue = 2000,
                    step = 10,
                    unit = "kcal",
                    label = t("运动消耗（kcal）", "運動消耗（kcal）", "Activity Burn (kcal)", "消費カロリー (kcal)", "Calorías quemadas", "Dépense (kcal)"),
                    hint = t("左右滑动选择消耗（10 - 2000 kcal）", "左右滑動選擇消耗（10 - 2000 kcal）", "Swipe to select burn (10 - 2000 kcal)", "左右にスワイプして選択 (10 - 2000 kcal)", "Desliza para elegir (10 - 2000 kcal)", "Glissez pour choisir (10 - 2000 kcal)"),
                    majorEvery = 100,
                    halfEvery = 50,
                    accentColor = accent,
                    onValueChange = { selectedKcal = it },
                    isScrollingState = { isScrolling = it }
                )
            }
            item {
                Button(enabled = !isScrolling && selectedKcal > 0,
                    onClick = feedbackClick { save(editing, selectedKcal); dismiss() },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp), shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = accent,
                        contentColor = if (accent.luminance() > .5f) Color.Black else Color.White)) {
                    Text(
                        if (editing == null) "${t("保存记录", "儲存紀錄", "Save", "保存", "Guardar", "Enregistrer")} $selectedKcal kcal"
                        else "${t("保存修改", "儲存修改", "Update", "更新", "Actualizar", "Mettre à jour")} $selectedKcal kcal"
                    )
                }
            }
            if (records.isNotEmpty()) {
                item { Text(t("当日记录", "當日紀錄", "Today's Workouts", "今日の運動", "Registros de hoy", "Séances du jour"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold) }
                items(records, key = { it.id }) { entry ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("${entry.value.toInt()} kcal", style = MaterialTheme.typography.titleMedium)
                            Text(entry.recordTime, style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
                        }
                        TextButton(onClick = feedbackClick {
                            editing = entry
                            rulerTarget = ((entry.value / 10.0).roundToInt() * 10).coerceIn(10, 2000)
                        }) { Text(t("修改", "修改", "Edit", "編集", "Editar", "Modifier")) }
                        TextButton(onClick = feedbackClick { deleting = entry }) { Text(t("删除", "刪除", "Delete", "削除", "Eliminar", "Supprimer"), color = colors.error) }
                    }
                }
            }
        }
    }
}
