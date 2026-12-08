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
import com.shiji.app.ui.i18n.t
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
    var showSheet by remember { mutableStateOf(false) }
    var showGoalDialog by remember { mutableStateOf(false) }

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
        TextButton(onClick = feedbackClick { showSheet = true }, contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)) {
            Text("+", style = MaterialTheme.typography.labelMedium, color = color, fontWeight = FontWeight.Bold)
        }
    }

    if (showSheet) {
        CustomWaterSheet(
            title = t("记录饮水", "記錄飲水", "Log Water", "水分を記録", "Registrar agua", "Noter l'eau"),
            waterMl = waterMl,
            goalMl = goalMl,
            accentColor = color,
            onClose = { showSheet = false },
            onConfirm = { ml ->
                onAdd(ml)
                showSheet = false
            },
            onEditGoal = {
                showSheet = false
                showGoalDialog = true
            }
        )
    }

    // Goal dialog
    if (showGoalDialog) {
        var goalInput by remember { mutableStateOf(goalMl.toString()) }
        AlertDialog(
            onDismissRequest = { showGoalDialog = false },
            title = { Text(t("每日饮水目标", "每日飲水目標", "Daily Water Goal", "1日の水分目標", "Meta diaria de agua", "Objectif hydrique")) },
            text = {
                OutlinedTextField(value = goalInput,
                    onValueChange = { goalInput = it.filter { c -> c.isDigit() } },
                    label = { Text(t("目标 (ml)", "目標 (ml)", "Goal (ml)", "目標 (ml)", "Meta (ml)", "Objectif (ml)")) },
                    singleLine = true, shape = RoundedCornerShape(12.dp))
            },
            confirmButton = { TextButton(onClick = feedbackClick {
                (goalInput.toIntOrNull() ?: goalMl).let { if (it > 0) onSetGoal(it) }; showGoalDialog = false
            }) { Text(t("保存", "儲存", "Save", "保存", "Guardar", "Enregistrer")) } },
            dismissButton = { TextButton(onClick = feedbackClick { showGoalDialog = false }) { Text(t("取消", "取消", "Cancel", "キャンセル", "Cancelar", "Annuler")) } }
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
