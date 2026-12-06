package com.shiji.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun RecordDateSheet(
    selectedDate: LocalDate, datesWithRecords: Set<LocalDate>, onSelectDate: (LocalDate) -> Unit,
    onDismiss: () -> Unit
) {
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheet,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surface) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)
            .padding(bottom = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.widthIn(max = 420.dp).fillMaxWidth().padding(start = 8.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text("选择日期", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                TextButton(onClick = feedbackClick { onSelectDate(LocalDate.now()) }) { Text("回到今天") }
            }
            RecordCalendar(selectedDate, datesWithRecords, onSelectDate,
                modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth())
        }
    }
}

@Composable
fun RecordCalendar(
    currentDate: LocalDate,
    datesWithRecords: Set<LocalDate>,
    onSelectDate: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
    showLegend: Boolean = true
) {
    val today = LocalDate.now()
    var monthOffset by rememberSaveable(currentDate) { mutableIntStateOf(0) }
    val yearMonth = YearMonth.from(currentDate).plusMonths(monthOffset.toLong())
    val calendarStart = yearMonth.atDay(1).with(DayOfWeek.MONDAY)
    val days = (0 until 42).map { calendarStart.plusDays(it.toLong()) }
    val colors = MaterialTheme.colorScheme
    val recordColor = colors.primary.copy(alpha = .20f)

    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = feedbackClick { monthOffset-- }) {
                    Icon(Icons.Filled.ChevronLeft, "上个月")
                }
                Text(yearMonth.format(DateTimeFormatter.ofPattern("yyyy年M月")),
                    fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.titleSmall)
                IconButton(onClick = feedbackClick { monthOffset++ }) {
                    Icon(Icons.Filled.ChevronRight, "下个月")
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth()) {
                listOf("一", "二", "三", "四", "五", "六", "日").forEach { d ->
                    Text(d, Modifier.weight(1f), textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Spacer(Modifier.height(4.dp))
            for (row in 0 until 6) {
                Row(Modifier.fillMaxWidth()) {
                    for (col in 0 until 7) {
                        val d = days[row * 7 + col]
                        val hasRecord = d in datesWithRecords
                        val isToday = d == today
                        val isSelected = d == currentDate
                        val inMonth = d.month == yearMonth.month

                        Box(
                            modifier = Modifier.weight(1f).aspectRatio(1f).padding(1.dp)
                                .clip(CircleShape)
                                .then(when {
                                    inMonth && isSelected -> Modifier.background(colors.primary)
                                    inMonth && hasRecord -> Modifier.background(recordColor)
                                    inMonth && isToday -> Modifier.background(colors.primary.copy(alpha = .08f))
                                    else -> Modifier
                                })
                                .feedbackClickable(enabled = inMonth) { onSelectDate(d) },
                            contentAlignment = Alignment.Center
                        ) {
                            if (inMonth) {
                                Text(d.dayOfMonth.toString(),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = if (isToday || isSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = when { isSelected -> MaterialTheme.colorScheme.onPrimary
                                        else -> MaterialTheme.colorScheme.onSurface })
                                if (hasRecord && isSelected) Box(Modifier.align(Alignment.BottomCenter)
                                    .padding(bottom = 4.dp).size(4.dp).background(colors.onPrimary, CircleShape))
                            }
                        }
                    }
                }
            }
            // Legend
            if (showLegend) Row(Modifier.fillMaxWidth().padding(top = 4.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(10.dp).background(recordColor, CircleShape))
                Spacer(Modifier.width(6.dp))
                Text("有记录", style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
