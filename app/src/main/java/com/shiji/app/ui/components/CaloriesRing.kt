package com.shiji.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.shiji.app.ui.i18n.t
import com.shiji.app.ui.theme.BrandGreen
import com.shiji.app.ui.theme.Error
import com.shiji.app.ui.theme.Warning

@Composable
fun CaloriesRing(
    intake: Float,
    target: Float,
    size: Dp = 240.dp,
    strokeWidth: Dp = 16.dp,
    modifier: Modifier = Modifier,
    visit: Long? = 0L,
    exercise: Float = 0f,
    deduction: State<Float>? = null,
    net: Boolean = false,
    active: Boolean = true,
    customColor: androidx.compose.ui.graphics.Color? = null
) {
    val goal = target.coerceAtLeast(1f)
    val ratio = (intake / goal).coerceIn(0f, 1.2f)
    val motion = rememberProgressMotion(intake, visit, active)
    val displayed by remember(intake, motion, exercise, deduction, net) { derivedStateOf {
        val fraction = deduction?.value ?: 0f
        if (net || fraction > 0f) intake - exercise * fraction else motion.amount.value
    } }
    val ringColor = customColor ?: when {
        ratio >= 1f -> Error
        ratio >= 0.9f -> Warning
        else -> BrandGreen
    }

    val comet = rememberCometBrush(ringColor)
    val trackColor = MaterialTheme.colorScheme.surfaceVariant


    Box(contentAlignment = Alignment.Center, modifier = modifier.size(size)) {
        Box(Modifier.matchParentSize().graphicsLayer {
            val phase = deduction?.value ?: 0f
            val amplitude = if (net) sin(PI * phase).toFloat() * 2.dp.toPx() else 0f
            translationX = amplitude * sin(PI * 44 * phase).toFloat()
            translationY = amplitude * .45f * sin(PI * 60 * phase).toFloat()
        }) {
            // Give each arc its own alpha mask so the glass cannot merge their rounded ends.
            Canvas(Modifier.matchParentSize().progressGlass(strokeWidth)) {
                drawRoundedRing(trackColor, 360f * motion.track.value, strokeWidth.toPx())
            }
            Canvas(Modifier.matchParentSize().progressGlass(strokeWidth)) {
                val stroke = strokeWidth.toPx()
                val sweepAngle = (displayed / goal).coerceIn(0f, 1f) * 360f
                drawRoundedRing(ringColor, sweepAngle, stroke)
                val head = if (intake == 0f && displayed == 0f) motion.track.value * 360f else sweepAngle
                val radius = (this.size.minDimension - stroke) / 2
                val radians = head * PI.toFloat() / 180f
                val progress = deduction?.value ?: 0f
                if (net && progress > 0f && progress < 1f && displayed > 0f) {
                    val angle = radians - PI.toFloat() / 2
                    val outward = Offset(cos(angle), sin(angle))
                    val tangent = Offset(-outward.y, outward.x)
                    val tip = center + outward * radius
                    repeat(12) { i ->
                        val age = (progress * 15f + i * .37f) % 1f
                        val debris = tip + tangent * (stroke * age * (1 + i % 3)) +
                            outward * (stroke * (i % 5 - 2) * age * .55f)
                        drawLine(ringColor.copy(alpha = (1f - age) * .9f), debris,
                            debris + tangent * (stroke * .25f), stroke * .13f)
                    }
                }
                val reverse = intake < motion.start
                val available = if (reverse) (2 * PI.toFloat() - radians) * radius else radians * radius
                drawComet(comet, motion.light(intake), stroke * .85f, minOf(available, stroke * 3f)) { behind ->
                    val angle = radians - PI.toFloat() / 2 + (if (reverse) behind else -behind) / radius
                    center + Offset(cos(angle), sin(angle)) * radius
                }
            }
        }

        // Center text
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            androidx.compose.material3.Text(
                text = "${displayed.toInt().toLocaleString()}",
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onBackground,
                letterSpacing = (-0.015).em
            )
            androidx.compose.material3.Text(
                text = if (net || (deduction?.value ?: 0f) > 0f) t("摄入 − 运动 · kcal", "攝取 − 運動 · kcal", "Intake − Burn · kcal", "摂取 − 消費 · kcal", "Ingesta − Gasto · kcal", "Apport − Effort · kcal")
                else "/ ${target.toInt().toLocaleString()} kcal",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.Medium
            )
            androidx.compose.material3.Text(
                text = "${((displayed / goal).coerceIn(0f, 1.2f) * 100).toInt()}%",
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = ringColor
            )
        }
    }
}

private fun DrawScope.drawRoundedRing(color: Color, sweep: Float, stroke: Float) {
    val diameter = size.minDimension - stroke
    if (sweep <= 0f || diameter <= 0f) return
    drawArc(
        color = color,
        startAngle = -90f,
        sweepAngle = sweep,
        useCenter = false,
        topLeft = center - Offset(diameter / 2, diameter / 2),
        size = Size(diameter, diameter),
        style = Stroke(width = stroke, cap = StrokeCap.Round)
    )
}

private fun Int.toLocaleString(): String = buildString {
    val s = this@toLocaleString.toString()
    for (i in s.indices) {
        if (i > 0 && s[i - 1].isDigit() && (s.length - i) % 3 == 0) append(',')
        append(s[i])
    }
}
