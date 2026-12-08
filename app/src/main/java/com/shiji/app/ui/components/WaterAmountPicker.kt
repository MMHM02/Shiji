package com.shiji.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.shiji.app.ui.i18n.t
import com.shiji.app.ui.theme.Fat
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

private const val MinWaterSteps = 5      // 50 ml
private const val MaxWaterSteps = 200    // 2000 ml
private const val StepMl = 10
private const val DefaultWaterMl = 250

@Composable
internal fun ScaleRuler(
    targetValue: Int,
    minValue: Int,
    maxValue: Int,
    step: Int,
    unit: String,
    label: String,
    hint: String,
    majorEvery: Int,
    halfEvery: Int,
    accentColor: Color,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    isScrollingState: (Boolean) -> Unit = {}
) {
    val minSteps = minValue / step
    val maxSteps = maxValue / step
    val clampedInitial = targetValue.coerceIn(minSteps * step, maxSteps * step)
    val initialIndex = ((clampedInitial / step) - minSteps).coerceIn(0, maxSteps - minSteps)
    val ruler = rememberLazyListState(initialIndex)
    val scope = rememberCoroutineScope()
    val steps by remember(minSteps, maxSteps) {
        derivedStateOf {
            val info = ruler.layoutInfo
            val center = (info.viewportEndOffset + info.viewportStartOffset) / 2
            info.visibleItemsInfo.minByOrNull { abs(it.offset + it.size / 2 - center) }
                ?.let { it.index + minSteps } ?: (clampedInitial / step)
        }
    }
    val selectedValue = steps * step
    val latestChange by rememberUpdatedState(onValueChange)
    val latestScrolling by rememberUpdatedState(isScrollingState)

    LaunchedEffect(selectedValue) {
        latestChange(selectedValue)
    }
    LaunchedEffect(ruler.isScrollInProgress) {
        latestScrolling(ruler.isScrollInProgress)
    }
    LaunchedEffect(targetValue) {
        val targetIndex = ((targetValue.coerceIn(minSteps * step, maxSteps * step) / step) - minSteps)
            .coerceIn(0, maxSteps - minSteps)
        if (!ruler.isScrollInProgress && ruler.firstVisibleItemIndex != targetIndex && selectedValue != targetValue) {
            ruler.animateScrollToItem(targetIndex)
        }
    }

    val colors = MaterialTheme.colorScheme
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            "$selectedValue $unit",
            style = MaterialTheme.typography.displaySmall,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            color = accentColor
        )
        Text(
            hint,
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant
        )
        BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
            val tickWidth = 12.dp
            LazyRow(
                state = ruler,
                flingBehavior = rememberSnapFlingBehavior(ruler),
                contentPadding = PaddingValues(horizontal = ((maxWidth - tickWidth) / 2).coerceAtLeast(0.dp)),
                modifier = Modifier.fillMaxWidth().semantics {
                    contentDescription = label
                    progressBarRangeInfo = ProgressBarRangeInfo(
                        selectedValue.toFloat(),
                        (minSteps * step).toFloat()..(maxSteps * step).toFloat(),
                        (maxSteps - minSteps - 1).coerceAtLeast(0)
                    )
                    setProgress { value ->
                        val targetStep = (value / step).roundToInt().coerceIn(minSteps, maxSteps)
                        scope.launch { ruler.scrollToItem(targetStep - minSteps) }
                        true
                    }
                }
            ) {
                items(maxSteps - minSteps + 1) { index ->
                    val current = (index + minSteps) * step
                    val isMajor = current % majorEvery == 0
                    val isHalf = current % halfEvery == 0
                    Box(
                        modifier = Modifier.width(tickWidth).height(68.dp),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        Spacer(
                            Modifier
                                .padding(top = 8.dp)
                                .width(if (isMajor) 2.dp else 1.dp)
                                .height(if (isMajor) 28.dp else if (isHalf) 20.dp else 13.dp)
                                .background(colors.onSurfaceVariant.copy(alpha = if (isMajor) 0.72f else 0.42f))
                        )
                        if (isMajor) {
                            Text(
                                current.toString(),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.onSurfaceVariant,
                                softWrap = false,
                                maxLines = 1,
                                modifier = Modifier
                                    .padding(top = 42.dp)
                                    .wrapContentWidth(unbounded = true)
                            )
                        }
                    }
                }
            }
            Spacer(
                Modifier
                    .width(3.dp)
                    .height(40.dp)
                    .background(accentColor, RoundedCornerShape(2.dp))
            )
        }
    }
}

@Composable
internal fun WaterScaleRuler(
    targetMl: Int = DefaultWaterMl,
    accentColor: Color = Fat,
    onAmountChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    isScrollingState: (Boolean) -> Unit = {}
) {
    ScaleRuler(
        targetValue = targetMl,
        minValue = MinWaterSteps * StepMl,
        maxValue = MaxWaterSteps * StepMl,
        step = StepMl,
        unit = "ml",
        label = t("自定义水量（ml）", "自訂水量（ml）", "Custom Water (ml)", "水分量 (ml)", "Agua (ml)", "Quantité d'eau (ml)"),
        hint = t("左右滑动选择水量（50 - 2000 ml）", "左右滑動選擇水量（50 - 2000 ml）", "Swipe to select (50 - 2000 ml)", "左右にスワイプ (50 - 2000 ml)", "Desliza para elegir (50 - 2000 ml)", "Glissez pour choisir (50 - 2000 ml)"),
        majorEvery = 100,
        halfEvery = 50,
        accentColor = accentColor,
        onValueChange = onAmountChange,
        modifier = modifier,
        isScrollingState = isScrollingState
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CustomWaterSheet(
    title: String = t("记录饮水", "記錄飲水", "Log Water", "水分を記録", "Registrar agua", "Noter l'eau"),
    waterMl: Int? = null,
    goalMl: Int? = null,
    initialMl: Int = DefaultWaterMl,
    accentColor: Color = Fat,
    quickOptions: List<Int> = listOf(150, 200, 300, 550),
    onClose: () -> Unit,
    onConfirm: (Int) -> Unit,
    onEditGoal: (() -> Unit)? = null
) {
    var rulerTarget by remember { mutableIntStateOf(initialMl) }
    var selectedMl by remember { mutableIntStateOf(initialMl) }
    var isScrolling by remember { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme

    ModalBottomSheet(
        onDismissRequest = onClose,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 24.dp, end = 24.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)

            if (waterMl != null && goalMl != null) {
                Surface(color = accentColor.copy(alpha = 0.11f), shape = RoundedCornerShape(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                t("今日已饮水", "今日已飲水", "Drank Today", "今日の摂取", "Bebido hoy", "Bu aujourd'hui"),
                                style = MaterialTheme.typography.labelMedium,
                                color = accentColor
                            )
                            Text(
                                "$waterMl ml",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (onEditGoal != null) {
                            TextButton(onClick = feedbackClick(onEditGoal)) {
                                Text("${t("目标", "目標", "Goal", "目標", "Meta", "Obj.")} $goalMl ml  ›", color = accentColor)
                            }
                        }
                    }
                }
            }

            if (quickOptions.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    quickOptions.forEach { ml ->
                        FilterChip(
                            selected = selectedMl == ml,
                            onClick = feedbackClick { rulerTarget = ml },
                            label = { Text("${ml}ml", maxLines = 1, softWrap = false) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            WaterScaleRuler(
                targetMl = rulerTarget,
                accentColor = accentColor,
                onAmountChange = { selectedMl = it },
                isScrollingState = { isScrolling = it }
            )

            Button(
                onClick = feedbackClick { onConfirm(selectedMl) },
                enabled = !isScrolling && selectedMl > 0,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.primary,
                    contentColor = colors.onPrimary
                )
            ) {
                Text("${t("确认添加", "確認新增", "Add", "追加する", "Añadir", "Ajouter")} $selectedMl ml")
            }
        }
    }
}
