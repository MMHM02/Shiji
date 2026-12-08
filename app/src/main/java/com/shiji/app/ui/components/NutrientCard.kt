package com.shiji.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.progressSemantics
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shiji.app.ui.i18n.t

@Composable
fun NutrientCard(
    label: String,
    value: Float,
    unit: String,
    target: Float,
    color: Color,
    modifier: Modifier = Modifier,
    visit: Long? = 0L,
    active: Boolean = true
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    modifier = Modifier.size(10.dp),
                    shape = RoundedCornerShape(50),
                    color = color
                ) {}
                Spacer(Modifier.width(6.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = "${value.toInt()}",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = color
                )
                Text(
                    text = unit,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = color,
                    modifier = Modifier.padding(start = 2.dp)
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = "${t("目标", "目標", "Goal", "目標", "Meta", "Obj.")} ${target.toInt()}$unit",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(4.dp))
            NutrientProgress(value, target, color, visit, active)
        }
    }
}

@Composable
internal fun NutrientProgress(value: Float, target: Float, color: Color, visit: Long?, active: Boolean) {
    val motion = rememberProgressMotion(value, visit, active)
    val comet = rememberCometBrush(color)
    val goal = target.coerceAtLeast(1f)
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    Canvas(Modifier.fillMaxWidth().height(4.dp).progressGlass()
        .progressSemantics((value / goal).coerceIn(0f, 1f))) {
        val radius = size.height / 2
        val length = (size.width - size.height).coerceAtLeast(0f)
        fun point(distance: Float) = Offset(
            if (layoutDirection == LayoutDirection.Ltr) radius + distance else size.width - radius - distance,
            center.y
        )
        val trackEnd = length * motion.track.value
        drawLine(trackColor, point(0f), point(trackEnd), size.height, StrokeCap.Round)
        val filled = length * (motion.amount.value / goal).coerceIn(0f, 1f)
        if (filled > 0f) drawLine(color, point(0f), point(filled), size.height, StrokeCap.Round)
        val head = if (value == 0f && filled == 0f) trackEnd else filled
        val reverse = value < motion.start
        val available = if (reverse) length - head else head
        drawComet(comet, motion.light(value), 4.dp.toPx(), minOf(available, 16.dp.toPx())) { behind ->
            point(head + if (reverse) behind else -behind)
        }
    }
}
