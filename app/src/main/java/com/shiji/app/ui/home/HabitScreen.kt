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
                    Text("当天没有安排", Modifier.animateItem(), style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                pending.isEmpty() -> item(key = "done") {
                    Text("全部完成", Modifier.animateItem().padding(top = 6.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = .66f))
                }
                else -> items(pending.take(3), key = { it.id }) { habit ->
                    Row(Modifier.animateItem(placementSpec = spring(stiffness = Spring.StiffnessMediumLow))
                        .fillMaxWidth().height(rowHeight), verticalAlignment = Alignment.CenterVertically) {
                        val enabled = habit.id !in saving && !date.isAfter(LocalDate.now())
                        HabitCheck(checked = habit.id in saving, label = "完成 ${habit.name}",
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
        if (failed) Text("未能保存，请重试", Modifier.align(Alignment.BottomEnd),
            color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall)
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
                scope.launch { snackbar.showSnackbar("保存失败，请重试") }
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
        TopAppBar(title = { Text("习惯") },
            navigationIcon = {
                IconButton(onClick = feedbackClick(onBack)) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "返回") }
            },
            actions = {
                IconButton(onClick = feedbackClick { selected = null; editing = true }) { Icon(Icons.Default.Add, "添加习惯") }
            })
    }) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (habits.isEmpty()) {
                item {
                    Text("还没有习惯", style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(12.dp))
                    Button(onClick = feedbackClick { selected = null; editing = true }) { Text("新建习惯") }
                }
            } else {
                item { Text("查看日期  $date", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                items(habits - completed.toSet(), key = { it.id }) { habit ->
                    HabitDetailRow(habit, date, marking, working, Modifier.animateItem(),
                        edit = { selected = habit; editing = true }, mark = { done -> markHabit(habit.id, done) })
                }
                item(key = "completed-header") {
                    val rotation by animateFloatAsState(if (expanded) 180f else 0f, label = "已完成列表")
                    TextButton(onClick = feedbackClick { expanded = !expanded },
                        modifier = Modifier.animateItem().fillMaxWidth().semantics {
                            stateDescription = if (expanded) "已展开" else "已收起"
                        }) {
                        Text("已完成（${completed.size}）", Modifier.weight(1f))
                        Icon(Icons.Default.ExpandMore, null, Modifier.graphicsLayer { rotationZ = rotation })
                    }
                }
                if (expanded) {
                    if (completed.isEmpty()) item(key = "completed-empty") {
                        Text("当天暂无完成的习惯", Modifier.animateItem().padding(horizontal = 12.dp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                HabitCheck(checked, (if (checked) "撤销 " else "完成 ") + habit.name,
                    enabled = !working && !date.isAfter(LocalDate.now())) { mark(!checked) }
            }
            Column(Modifier.weight(1f).padding(horizontal = 5.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(habit.name, style = MaterialTheme.typography.titleMedium)
                Text(if (end == null) "${habit.startDate} 起 · 永久" else "${habit.startDate} 至 $end",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("累计完成 ${habit.completedDates.size} 天", style = MaterialTheme.typography.labelMedium)
                val status = when {
                    checked -> "已完成"
                    date < habit.startDate -> "未开始"
                    end != null && date > end -> "已结束"
                    else -> "待完成"
                }
                Text(status, style = MaterialTheme.typography.labelSmall)
            }
            TextButton(enabled = !working, onClick = feedbackClick(edit)) { Text("编辑") }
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
            Text(if (existing == null) "新建习惯" else "编辑习惯", style = MaterialTheme.typography.headlineSmall)
            OutlinedTextField(name, { name = it.take(100) }, Modifier.fillMaxWidth(),
                label = { Text("习惯名称") }, singleLine = true, enabled = !working)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween) {
                Text("开始日期")
                OutlinedButton(enabled = !working, onClick = feedbackClick { calendar = HabitDateField.Start }) { Text(date.toString()) }
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween) {
                Text("结束日期")
                OutlinedButton(enabled = !working, onClick = feedbackClick {
                    invalidEnd = false
                    calendar = HabitDateField.End
                }) { Text(if (permanent) "永久" else end?.toString() ?: "选择日期") }
            }
            if (!permanent) OutlinedTextField(duration, { duration = it.filter { c -> c in '0'..'9' }.take(10) },
                Modifier.fillMaxWidth(), label = { Text("持续时间（天）") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true, enabled = !working)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) {
                if (existing != null) TextButton(enabled = !working, onClick = feedbackClick { confirmDelete = true }) { Text("删除") }
                TextButton(enabled = !working, onClick = feedbackClick(close)) { Text("取消") }
                Button(enabled = !working && name.isNotBlank() && (permanent || days != null), onClick = feedbackClick {
                    save(HabitPlan(existing?.id ?: UUID.randomUUID().toString(), name.trim(), date, if (permanent) null else days))
                }) { Text("保存") }
            }
        }
    }
    calendar?.let { field ->
        AlertDialog(onDismissRequest = { calendar = null },
            title = { Text(if (field == HabitDateField.Start) "选择开始日期" else "选择结束日期") },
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
                    if (invalidEnd) Text("请选择开始日期当天或之后", color = MaterialTheme.colorScheme.error)
                }
            },
            confirmButton = {
                if (field == HabitDateField.End) TextButton(onClick = feedbackClick {
                    permanent = true
                    calendar = null
                }) { Text("永久") }
            },
            dismissButton = { TextButton(onClick = feedbackClick { calendar = null }) { Text("取消") } })
    }
    if (confirmDelete && existing != null) AlertDialog(onDismissRequest = { confirmDelete = false },
        title = { Text("删除「${existing.name}」？") },
        confirmButton = { TextButton(onClick = feedbackClick { confirmDelete = false; delete(existing.id) }) { Text("删除习惯") } },
        dismissButton = { TextButton(onClick = feedbackClick { confirmDelete = false }) { Text("取消") } })
}
