package com.shiji.app.ui.components

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.shiji.app.ui.theme.BrandGreen
import com.shiji.app.ui.theme.Fat

@Composable
fun WaterProgressBar(
    waterMl: Int,
    goalMl: Int,
    onAdd: (Int) -> Unit,
    onSetGoal: (Int) -> Unit,
    height: Dp = 200.dp,
    modifier: Modifier = Modifier,
    visit: Long? = 0L,
    active: Boolean = true,
    color: Color = Fat
) {
    val target = waterMl.toFloat()
    val motion = rememberProgressMotion(target, visit, active)
    var showPopup by remember { mutableStateOf(false) }
    var showGoalDialog by remember { mutableStateOf(false) }
    var confirmMl by remember { mutableIntStateOf(0) }
    var showConfirm by remember { mutableStateOf(false) }

    val quickOptions = listOf(150, 200, 300, 550)

    Column(
        modifier = modifier.width(52.dp).height(height),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Bottom
    ) {
        MetricBarTrack(Modifier.weight(1f).width(20.dp), color, goalMl, waterMl == 0,
            { motion.amount.value }, { motion.track.value }, { motion.light(target) }, { target < motion.start })
        Spacer(Modifier.height(6.dp))
        Text("💧", style = MaterialTheme.typography.bodySmall)
        Text("${motion.amount.value.toInt()}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = color)
        Text("/${goalMl}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        TextButton(onClick = feedbackClick { showPopup = true }, contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)) {
            Text("+", style = MaterialTheme.typography.labelMedium, color = color, fontWeight = FontWeight.Bold)
        }
    }

    // Pick amount popup
    if (showPopup) {
        var customMl by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showPopup = false },
            title = { Text("记录饮水") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        quickOptions.forEach { ml ->
                            FilterChip(
                                selected = false,
                                onClick = feedbackClick { confirmMl = ml; showPopup = false; showConfirm = true },
                                label = { Text("${ml}ml", style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier.height(32.dp)
                            )
                        }
                    }
                    OutlinedTextField(
                        value = customMl, onValueChange = { customMl = it.filter { c -> c.isDigit() } },
                        label = { Text("自定义 (ml)") }, modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp), singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = BrandGreen,
                            cursorColor = BrandGreen
                        )
                    )
                    Button(
                        onClick = feedbackClick {
                            (customMl.toIntOrNull() ?: 0).let { if (it > 0) { onAdd(it); showPopup = false } }
                        },
                        enabled = customMl.toIntOrNull()?.let { it > 0 } == true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = BrandGreen)
                    ) { Text("确认添加", color = Color.White) }
                }
            },
            confirmButton = { TextButton(onClick = feedbackClick { showGoalDialog = true; showPopup = false }) { Text("修改目标") } },
            dismissButton = { TextButton(onClick = feedbackClick { showPopup = false }) { Text("关闭") } }
        )
    }

    // Confirm popup (when quick chip is tapped)
    if (showConfirm && confirmMl > 0) {
        AlertDialog(
            onDismissRequest = { showConfirm = false },
            title = { Text("确认加水量", textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                modifier = Modifier.fillMaxWidth()) },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    Text("${confirmMl}ml", style = MaterialTheme.typography.displayMedium,
                        fontWeight = FontWeight.Bold, color = color)
                }
            },
            confirmButton = {
                Button(onClick = feedbackClick { onAdd(confirmMl); showConfirm = false },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = BrandGreen),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
                    Text("确定", color = Color.White)
                }
            },
            dismissButton = { TextButton(onClick = feedbackClick { showConfirm = false }) { Text("取消") } }
        )
    }

    // Goal dialog
    if (showGoalDialog) {
        var goalInput by remember { mutableStateOf(goalMl.toString()) }
        AlertDialog(
            onDismissRequest = { showGoalDialog = false },
            title = { Text("每日饮水目标") },
            text = {
                OutlinedTextField(value = goalInput,
                    onValueChange = { goalInput = it.filter { c -> c.isDigit() } },
                    label = { Text("目标 (ml)") }, singleLine = true, shape = RoundedCornerShape(12.dp))
            },
            confirmButton = { TextButton(onClick = feedbackClick {
                (goalInput.toIntOrNull() ?: goalMl).let { if (it > 0) onSetGoal(it) }; showGoalDialog = false
            }) { Text("保存") } },
            dismissButton = { TextButton(onClick = feedbackClick { showGoalDialog = false }) { Text("取消") } }
        )
    }
}


@Composable
internal fun MetricBarTrack(
    modifier: Modifier, color: Color, goal: Int, empty: Boolean, amount: () -> Float,
    track: () -> Float, light: () -> Float, descending: () -> Boolean
) {
    val edgeGlow = remember(color) {
        Brush.radialGradient(
            0f to color.copy(alpha = .20f),
            .45f to color.copy(alpha = .09f),
            1f to color.copy(alpha = 0f),
            center = Offset.Zero, radius = 1f
        )
    }
    Canvas(modifier.clip(CircleShape).progressGlass()) {
        drawRoundRect(color.copy(alpha = .15f), size = Size(size.width, size.height * track()),
            topLeft = Offset(0f, size.height * (1f - track())), cornerRadius = CornerRadius(size.width / 2))
        val filled = size.height * (amount() / goal.coerceAtLeast(1)).coerceIn(0f, 1f)
        if (filled > 0f) {
            clipRect(top = size.height - minOf(filled, size.height * track())) {
                drawRect(color)
            }
        }
        val head = if (empty && filled == 0f) size.height * track() else filled
        val glow = light()
        if (glow > 0f && head > 0f) {
            val reverse = descending()
            val tail = minOf(if (reverse) size.height - head else head, size.width * 1.35f)
            val y = size.height - head + if (reverse) -tail / 2 else tail / 2
            // Narrow, non-overlapping ellipses keep the middle of the water column clear.
            for (edge in 0..1) {
                withTransform({
                    translate(edge * size.width, y)
                    scale(size.width * .17f, size.width * .12f + tail / 2, Offset.Zero)
                }) {
                    drawCircle(edgeGlow, radius = 1f, center = Offset.Zero, alpha = glow)
                }
            }
        }
    }
}
