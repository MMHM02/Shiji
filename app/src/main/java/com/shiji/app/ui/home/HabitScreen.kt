package com.shiji.app.ui.home

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.shiji.app.ui.components.RecordCalendar
import com.shiji.app.ui.components.feedbackClick
import com.shiji.app.ui.i18n.currentLang
import com.shiji.app.ui.i18n.t
import com.shiji.core.common.i18n.I18nFormats
import com.shiji.core.data.datastore.HabitPlan
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.UUID

@Composable
internal fun HabitWidgetContent(
    habits: List<HabitPlan>, date: LocalDate, onComplete: suspend (String) -> Unit
) {
    val scheduled = habits.filter { it.includes(date) }
    val scope = rememberCoroutineScope()
    val saving = remember(date) { mutableStateListOf<String>() }
    val pending = scheduled.filter { date !in it.completedDates || it.id in saving }
    var failed by remember(date) { mutableStateOf(false) }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val rowHeight = (maxHeight / 3).coerceAtMost(34.dp)
        LazyColumn(userScrollEnabled = false, modifier = Modifier.fillMaxWidth()) {
            when {
                scheduled.isEmpty() -> item(key = "empty") {
                    Text(
                        t("当天没有安排", "當天沒有安排", "No habits scheduled", "今日の予定なし", "Sin hábitos hoy", "Aucune habitude"),
                        Modifier.animateItem(), style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                pending.isEmpty() -> item(key = "done") {
                    Text(
                        t("全部完成", "全部完成", "All completed", "すべて完了", "Todo completado", "Tout terminé"),
                        Modifier.animateItem().padding(top = 6.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = .66f)
                    )
                }
                else -> items(pending.take(3), key = { it.id }) { habit ->
                    Row(Modifier.animateItem(placementSpec = spring(stiffness = Spring.StiffnessMediumLow))
                        .fillMaxWidth().height(rowHeight), verticalAlignment = Alignment.CenterVertically) {
                        val enabled = habit.id !in saving && !date.isAfter(LocalDate.now())
                        val completePrefix = t("完成", "完成", "Complete", "完了:", "Completar", "Valider")
                        HabitCheck(checked = habit.id in saving, label = "$completePrefix ${habit.name}",
                            enabled = enabled, modifier = Modifier.size(width = 34.dp, height = rowHeight)) {
                            saving.add(habit.id)
                            failed = false
                            scope.launch {
                                try {
                                    onComplete(habit.id)
                                    delay(150)
                                } catch (e: CancellationException) {
                                    throw e
                                } catch (_: Exception) {
                                    failed = true
                                } finally {
                                    saving.remove(habit.id)
                                }
                            }
                        }
                        Text(habit.name, style = MaterialTheme.typography.bodySmall, maxLines = 1,
                            overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
        if (failed) Text(
            t("未能保存，请重试", "未能儲存，請重試", "Save failed — retry", "保存に失敗しました", "Error al guardar", "Échec de sauvegarde"),
            Modifier.align(Alignment.BottomEnd),
            color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall
        )
    }
}

@Composable
private fun HabitCheck(
    checked: Boolean, label: String, enabled: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit
) {
    IconButton(onClick = feedbackClick(onClick), enabled = enabled,
        modifier = modifier.semantics { contentDescription = label }) {
        Crossfade(checked, animationSpec = tween(145), label = "打卡状态") { done ->
            Icon(if (done) Icons.Default.CheckCircle else Icons.Outlined.RadioButtonUnchecked, null,
                Modifier.size(19.dp), tint = MaterialTheme.colorScheme.primary)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HabitScreen(
    habits: List<HabitPlan>, date: LocalDate, onBack: () -> Unit,
    onSave: suspend (HabitPlan) -> Unit, onDelete: suspend (String) -> Unit,
    onSetDone: suspend (String, Boolean) -> Unit
) {
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    var editing by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf<HabitPlan?>(null) }
    var working by remember { mutableStateOf(false) }
    var expanded by remember { mutableStateOf(false) }
    var marking by remember { mutableStateOf<Pair<String, Boolean>?>(null) }
    val completed = habits.filter { habit ->
        marking?.takeIf { it.first == habit.id }?.let { !it.second } ?: (date in habit.completedDates)
    }
    val saveFailedMsg = t("保存失败，请重试", "儲存失敗，請重試", "Save failed — please retry", "保存に失敗しました。再試行してください", "No se pudo guardar", "Échec d'enregistrement")
    val activeLang = currentLang()
    fun change(action: suspend () -> Unit, success: () -> Unit = {}) {
        if (working) return
        working = true
        scope.launch {
            try {
                action()
                success()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                scope.launch { snackbar.showSnackbar(saveFailedMsg) }
            } finally {
                working = false
            }
        }
    }
    fun markHabit(id: String, done: Boolean) {
        if (working) return
        marking = id to done
        change({
            try {
                onSetDone(id, done)
                delay(150)
            } finally { marking = null }
        })
    }
    Scaffold(snackbarHost = { SnackbarHost(snackbar) }, topBar = {
        TopAppBar(title = { Text(t("习惯", "習慣", "Habits", "習慣", "Hábitos", "Habitudes")) },
            navigationIcon = {
                IconButton(onClick = feedbackClick(onBack)) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, t("返回", "返回", "Back", "戻る", "Volver", "Retour"))
                }
            },
            actions = {
                IconButton(onClick = feedbackClick { selected = null; editing = true }) {
                    Icon(Icons.Default.Add, t("添加习惯", "新增習慣", "Add Habit", "習慣を追加", "Añadir hábito", "Ajouter une habitude"))
                }
            })
    }) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (habits.isEmpty()) {
                item {
                    Text(t("还没有习惯", "還沒有習慣", "No habits yet", "まだ習慣がありません", "Aún no hay hábitos", "Aucune habitude pour l'instant"),
                        style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(12.dp))
                    Button(onClick = feedbackClick { selected = null; editing = true }) {
                        Text(t("新建习惯", "新建習慣", "Create Habit", "習慣を作成", "Crear hábito", "Créer une habitude"))
                    }
                }
            } else {
                item {
                    Text("${t("查看日期", "檢視日期", "Date", "表示日", "Fecha", "Date")}  ${I18nFormats.fullDate(date, activeLang)}",
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                items(habits - completed.toSet(), key = { it.id }) { habit ->
                    HabitDetailRow(habit, date, marking, working, Modifier.animateItem(),
                        edit = { selected = habit; editing = true }, mark = { done -> markHabit(habit.id, done) })
                }
                item(key = "completed-header") {
                    val rotation by animateFloatAsState(if (expanded) 180f else 0f, label = "completedExpand")
                    val expandedDesc = t("已展开", "已展開", "Expanded", "展開", "Expandido", "Déplié")
                    val collapsedDesc = t("已收起", "已收起", "Collapsed", "折りたたみ", "Contraído", "Replié")
                    TextButton(onClick = feedbackClick { expanded = !expanded },
                        modifier = Modifier.animateItem().fillMaxWidth().semantics {
                            stateDescription = if (expanded) expandedDesc else collapsedDesc
                        }) {
                        Text("${t("已完成", "已完成", "Completed", "完了", "Completados", "Terminées")} (${completed.size})", Modifier.weight(1f))
                        Icon(Icons.Default.ExpandMore, null, Modifier.graphicsLayer { rotationZ = rotation })
                    }
                }
                if (expanded) {
                    if (completed.isEmpty()) item(key = "completed-empty") {
                        Text(
                            t("当天暂无完成的习惯", "當天暫無完成的習慣", "No habits completed on this day", "この日に完了した習慣はありません", "Sin hábitos completados este día", "Aucune habitude terminée ce jour"),
                            Modifier.animateItem().padding(horizontal = 12.dp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    items(completed, key = { it.id }) { habit ->
                        HabitDetailRow(habit, date, marking, working, Modifier.animateItem(),
                            edit = { selected = habit; editing = true }, mark = { done -> markHabit(habit.id, done) })
                    }
                }
            }
        }
    }
    if (editing) HabitEditor(selected, date, working, close = { editing = false },
        save = { habit -> change({ onSave(habit) }) { editing = false } },
        delete = { id -> change({ onDelete(id) }) { editing = false } })
}

@Composable
private fun HabitDetailRow(
    habit: HabitPlan, date: LocalDate, marking: Pair<String, Boolean>?, working: Boolean, modifier: Modifier,
    edit: () -> Unit, mark: (Boolean) -> Unit
) {
    val done = date in habit.completedDates
    val checked = marking?.takeIf { it.first == habit.id }?.second ?: done
    val end = habit.endDate
    Surface(modifier, shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            if (habit.includes(date) || done || checked) {
                val actionPrefix = if (checked) t("撤销", "撤銷", "Undo", "元に戻す:", "Deshacer", "Annuler")
                else t("完成", "完成", "Complete", "完了:", "Completar", "Valider")
                HabitCheck(checked, "$actionPrefix ${habit.name}",
                    enabled = !working && !date.isAfter(LocalDate.now())) { mark(!checked) }
            }
            Column(Modifier.weight(1f).padding(horizontal = 5.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(habit.name, style = MaterialTheme.typography.titleMedium)
                Text(
                    if (end == null) t("${habit.startDate} 起 · 永久", "${habit.startDate} 起 · 永久", "From ${habit.startDate} · Ongoing", "${habit.startDate}〜 · ずっと", "Desde ${habit.startDate} · Continuo", "Depuis le ${habit.startDate} · Continu")
                    else t("${habit.startDate} 至 $end", "${habit.startDate} 至 $end", "${habit.startDate} – $end", "${habit.startDate} 〜 $end", "${habit.startDate} a $end", "${habit.startDate} au $end"),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    t(
                        "累计完成 ${habit.completedDates.size} 天",
                        "累計完成 ${habit.completedDates.size} 天",
                        "Completed ${habit.completedDates.size} days total",
                        "累計 ${habit.completedDates.size} 日達成",
                        "Completado ${habit.completedDates.size} días en total",
                        "${habit.completedDates.size} jours complétés au total"
                    ),
                    style = MaterialTheme.typography.labelMedium
                )
                val status = when {
                    checked -> t("已完成", "已完成", "Done", "完了", "Hecho", "Fait")
                    date < habit.startDate -> t("未开始", "未開始", "Upcoming", "開始前", "Próximo", "À venir")
                    end != null && date > end -> t("已结束", "已結束", "Ended", "終了", "Finalizado", "Terminé")
                    else -> t("待完成", "待完成", "Pending", "未完了", "Pendiente", "À faire")
                }
                Text(status, style = MaterialTheme.typography.labelSmall)
            }
            TextButton(enabled = !working, onClick = feedbackClick(edit)) { Text(t("编辑", "編輯", "Edit", "編集", "Editar", "Modifier")) }
        }
    }
}

private enum class HabitDateField { Start, End }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HabitEditor(
    existing: HabitPlan?, defaultDate: LocalDate, working: Boolean,
    close: () -> Unit, save: (HabitPlan) -> Unit, delete: (String) -> Unit
) {
    var name by remember { mutableStateOf(existing?.name.orEmpty()) }
    var date by remember { mutableStateOf(existing?.startDate ?: defaultDate) }
    var duration by remember { mutableStateOf(existing?.durationDays?.toString() ?: "30") }
    var permanent by remember { mutableStateOf(existing != null && existing.durationDays == null) }
    var calendar by remember { mutableStateOf<HabitDateField?>(null) }
    var invalidEnd by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    val days = duration.toIntOrNull()?.takeIf { it > 0 }
    val end = days?.let { date.plusDays(it.toLong() - 1) }
    val preventDismiss by rememberUpdatedState(working)
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true,
        confirmValueChange = { it != SheetValue.Hidden || !preventDismiss })
    ModalBottomSheet(onDismissRequest = { if (!working) close() }, sheetState = sheet) {
        Column(Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                if (existing == null) t("新建习惯", "新建習慣", "New Habit", "新規習慣", "Nuevo hábito", "Nouvelle habitude")
                else t("编辑习惯", "編輯習慣", "Edit Habit", "習慣を編集", "Editar hábito", "Modifier l'habitude"),
                style = MaterialTheme.typography.headlineSmall
            )
            OutlinedTextField(name, { name = it.take(100) }, Modifier.fillMaxWidth(),
                label = { Text(t("习惯名称", "習慣名稱", "Habit Name", "習慣名", "Nombre del hábito", "Nom de l'habitude")) }, singleLine = true, enabled = !working)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween) {
                Text(t("开始日期", "開始日期", "Start Date", "開始日", "Fecha de inicio", "Date de début"))
                OutlinedButton(enabled = !working, onClick = feedbackClick { calendar = HabitDateField.Start }) { Text(date.toString()) }
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween) {
                Text(t("结束日期", "結束日期", "End Date", "終了日", "Fecha de fin", "Date de fin"))
                OutlinedButton(enabled = !working, onClick = feedbackClick {
                    invalidEnd = false
                    calendar = HabitDateField.End
                }) {
                    Text(
                        if (permanent) t("永久", "永久", "Ongoing", "無期限", "Indefinido", "Continu")
                        else end?.toString() ?: t("选择日期", "選擇日期", "Choose date", "日付を選択", "Elegir fecha", "Choisir date")
                    )
                }
            }
            if (!permanent) OutlinedTextField(duration, { duration = it.filter { c -> c in '0'..'9' }.take(10) },
                Modifier.fillMaxWidth(),
                label = { Text(t("持续时间（天）", "持續時間（天）", "Duration (days)", "期間（日）", "Duración (días)", "Durée (jours)")) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true, enabled = !working)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) {
                if (existing != null) TextButton(enabled = !working, onClick = feedbackClick { confirmDelete = true }) {
                    Text(t("删除", "刪除", "Delete", "削除", "Eliminar", "Supprimer"))
                }
                TextButton(enabled = !working, onClick = feedbackClick(close)) {
                    Text(t("取消", "取消", "Cancel", "キャンセル", "Cancelar", "Annuler"))
                }
                Button(enabled = !working && name.isNotBlank() && (permanent || days != null), onClick = feedbackClick {
                    save(HabitPlan(existing?.id ?: UUID.randomUUID().toString(), name.trim(), date, if (permanent) null else days))
                }) { Text(t("保存", "儲存", "Save", "保存", "Guardar", "Enregistrer")) }
            }
        }
    }
    calendar?.let { field ->
        AlertDialog(onDismissRequest = { calendar = null },
            title = {
                Text(
                    if (field == HabitDateField.Start) t("选择开始日期", "選擇開始日期", "Pick Start Date", "開始日を選択", "Fecha de inicio", "Date de début")
                    else t("选择结束日期", "選擇結束日期", "Pick End Date", "終了日を選択", "Fecha de fin", "Date de fin")
                )
            },
            text = {
                Column {
                    val highlighted = if (field == HabitDateField.Start) date else (end ?: date)
                    RecordCalendar(highlighted, emptySet(), { picked ->
                        when (field) {
                            HabitDateField.Start -> {
                                date = picked
                                calendar = null
                            }
                            HabitDateField.End -> {
                                val count = ChronoUnit.DAYS.between(date, picked) + 1
                                if (count in 1..Int.MAX_VALUE.toLong()) {
                                    duration = count.toString()
                                    permanent = false
                                    calendar = null
                                } else invalidEnd = true
                            }
                        }
                    }, showLegend = false)
                    if (invalidEnd) Text(
                        t("请选择开始日期当天或之后", "請選擇開始日期當天或之後", "Choose start date or later", "開始日以降を選択してください", "Elige una fecha igual o posterior al inicio", "Choisissez une date dès le début"),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            confirmButton = {
                if (field == HabitDateField.End) TextButton(onClick = feedbackClick {
                    permanent = true
                    calendar = null
                }) { Text(t("永久", "永久", "Ongoing", "無期限", "Indefinido", "Continu")) }
            },
            dismissButton = {
                TextButton(onClick = feedbackClick { calendar = null }) {
                    Text(t("取消", "取消", "Cancel", "キャンセル", "Cancelar", "Annuler"))
                }
            })
    }
    if (confirmDelete && existing != null) AlertDialog(onDismissRequest = { confirmDelete = false },
        title = {
            Text(t("删除「${existing.name}」？", "刪除「${existing.name}」？", "Delete \"${existing.name}\"?", "「${existing.name}」を削除しますか？", "¿Eliminar «${existing.name}»?", "Supprimer « ${existing.name} » ?"))
        },
        confirmButton = {
            TextButton(onClick = feedbackClick { confirmDelete = false; delete(existing.id) }) {
                Text(t("删除习惯", "刪除習慣", "Delete Habit", "削除", "Eliminar", "Supprimer"))
            }
        },
        dismissButton = {
            TextButton(onClick = feedbackClick { confirmDelete = false }) {
                Text(t("取消", "取消", "Cancel", "キャンセル", "Cancelar", "Annuler"))
            }
        })
}
