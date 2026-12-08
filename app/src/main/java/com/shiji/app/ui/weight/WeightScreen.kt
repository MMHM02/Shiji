package com.shiji.app.ui.weight

import com.shiji.app.ui.components.feedbackClick
import com.shiji.app.ui.components.trendCurve
import com.shiji.app.ui.i18n.t

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shiji.core.data.entity.HealthMetricEntity
import kotlinx.coroutines.flow.Flow

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WeightScreen(
    onBack: () -> Unit = {},
    onSaveWeight: (Double) -> Unit = {},
    weightHistory: Flow<List<HealthMetricEntity>> = kotlinx.coroutines.flow.flowOf(emptyList())
) {
    var selectedRange by remember { mutableIntStateOf(7) }
    var showAddDialog by remember { mutableStateOf(false) }

    val weightData by weightHistory.collectAsStateWithLifecycle(emptyList())

    val latestWeight = weightData.lastOrNull()?.value
    val isEmpty = weightData.isEmpty()
    val colors = MaterialTheme.colorScheme

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = { Text(t("体重追踪", "體重追蹤", "Weight Tracker", "体重管理", "Control de peso", "Suivi du poids"), fontWeight = FontWeight.SemiBold) },
                navigationIcon = { IconButton(onClick = feedbackClick(onBack)) { Icon(Icons.Filled.ArrowBack, t("返回", "返回", "Back", "戻る", "Volver", "Retour")) } },
                actions = { IconButton(onClick = feedbackClick { showAddDialog = true }) { Icon(Icons.Filled.Add, t("记录", "紀錄", "Log", "記録", "Registrar", "Ajouter")) } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().background(colors.background).background(Brush.verticalGradient(listOf(
                colors.primary.copy(alpha = .10f), colors.secondary.copy(alpha = .045f), colors.background
            ))).padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                WeightGlassCard(radius = 28, accent = .19f) {
                    Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 29.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(t("当前体重", "目前體重", "Current Weight", "現在の体重", "Peso actual", "Poids actuel"),
                            style = MaterialTheme.typography.titleSmall, color = colors.onSurfaceVariant)
                        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(latestWeight?.toString() ?: "—",
                                fontFamily = FontFamily.Monospace, fontSize = 48.sp, fontWeight = FontWeight.Bold,
                                color = colors.primary, letterSpacing = (-0.03).em)
                            if (latestWeight != null) Text("kg", Modifier.padding(bottom = 7.dp),
                                style = MaterialTheme.typography.titleMedium, color = colors.onSurfaceVariant)
                        }
                    }
                }
            }

            if (weightData.size >= 2) {
                item {
                    WeightGlassCard(radius = 22, accent = .105f) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(t("体重趋势", "體重趨勢", "Weight Trend", "体重推移", "Tendencia", "Tendance"),
                                    style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                    val daysUnit = t("天", "天", "d", "日", "d", "j")
                                    listOf(7, 30, 90).forEach { days ->
                                        FilterChip(selected = selectedRange == days, onClick = feedbackClick { selectedRange = days },
                                            label = { Text("$days$daysUnit") })
                                    }
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                            Canvas(modifier = Modifier.fillMaxWidth().height(160.dp)) {
                                val w = size.width; val h = size.height
                                val pL = 40.dp.toPx(); val pR = 16.dp.toPx()
                                val pT = 12.dp.toPx(); val pB = 24.dp.toPx()
                                val cW = w - pL - pR; val cH = h - pT - pB
                                val pts = weightData.takeLast(selectedRange.coerceAtMost(weightData.size))
                                if (pts.size >= 2) {
                                    val minW = (pts.minOf { it.value } - 0.5).toFloat()
                                    val maxW = (pts.maxOf { it.value } + 0.5).toFloat()
                                    for (i in 0..3) {
                                        val y = pT + cH * i / 3f
                                        drawLine(colors.outlineVariant.copy(alpha = .6f), Offset(pL, y), Offset(w - pR, y), 1.dp.toPx())
                                    }
                                    val points = pts.mapIndexed { index, point ->
                                        Offset(pL + cW * index / pts.lastIndex,
                                            pT + cH * (1f - (point.value.toFloat() - minW) / (maxW - minW)))
                                    }
                                    val curve = trendCurve(points)
                                    val fill = Path().apply {
                                        addPath(curve)
                                        lineTo(points.last().x, pT + cH)
                                        lineTo(points.first().x, pT + cH)
                                        close()
                                    }
                                    drawPath(fill, Brush.verticalGradient(listOf(colors.primary.copy(alpha = .20f),
                                        Color.Transparent), startY = pT, endY = pT + cH))
                                    drawPath(curve, colors.primary, style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round))
                                    points.forEach { point -> drawCircle(colors.primary, 3.dp.toPx(), point) }
                                }
                            }
                        }
                    }
                }
            }

            item { Text(t("历史记录", "歷史紀錄", "History", "履歴", "Historial", "Historique"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold) }
            if (isEmpty) {
                item {
                    Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        Text(
                            t("还没有体重记录\n点击右上角 + 添加第一条", "還沒有體重紀錄\n點擊右上角 + 新增第一筆", "No weight entries yet\nTap + above to log your first", "まだ体重の記録がありません\n右上の + から追加してください", "Aún no hay registros de peso\nPulsa + arriba para añadir", "Aucune mesure pour l'instant\nAppuyez sur + ci-dessus"),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            items(weightData.reversed()) { entry ->
                WeightGlassCard(radius = 16, accent = .075f) {
                    Row(modifier = Modifier.padding(16.dp).fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically) {
                        Text(entry.recordDate, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${entry.value} kg", color = colors.primary, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    if (showAddDialog) {
        WeightRecordSheet(onClose = { showAddDialog = false }) { weight ->
            onSaveWeight(weight)
            showAddDialog = false
        }
    }
}


@Composable
private fun WeightGlassCard(radius: Int, accent: Float, content: @Composable () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val dark = colors.background.luminance() < .35f
    val shape = RoundedCornerShape(radius.dp)
    val highlight = Color.White.copy(alpha = if (dark) .24f else .93f)
    Box(Modifier.fillMaxWidth().clip(shape)
        .background(Brush.linearGradient(listOf(
            colors.primary.copy(alpha = accent * .45f),
            Color.White.copy(alpha = if (dark) .035f else .38f),
            colors.primary.copy(alpha = accent)
        )))
        .border(1.2.dp, Brush.linearGradient(listOf(highlight,
            colors.primary.copy(alpha = .18f), highlight.copy(alpha = highlight.alpha * .70f))), shape)) {
        content()
    }
}
