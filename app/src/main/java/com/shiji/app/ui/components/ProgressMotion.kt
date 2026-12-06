package com.shiji.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

internal class ProgressMotion(initial: Float, revealed: Boolean) {
    val amount = Animatable(initial)
    val track = Animatable(if (revealed) 1f else 0f)
    var start by mutableFloatStateOf(initial)

    fun light(target: Float): Float {
        val fraction = when {
            amount.isRunning && target != start -> (amount.value - start) / (target - start)
            target == 0f && track.isRunning -> track.value
            else -> return 0f
        }
        return sin(PI * fraction.coerceIn(0f, 1f)).toFloat()
    }
}

@Composable
internal fun rememberProgressMotion(target: Float, visit: Long?, active: Boolean): ProgressMotion {
    var playedVisit by rememberSaveable { mutableStateOf<Long?>(null) }
    val motion = remember {
        val revealed = visit != null && visit == playedVisit
        ProgressMotion(if (revealed) target else 0f, revealed)
    }
    LaunchedEffect(visit, active, target) {
        if (!active || visit == null) return@LaunchedEffect
        val replay = playedVisit != visit
        if (replay) {
            playedVisit = visit
            motion.amount.snapTo(0f)
            motion.track.snapTo(0f)
        }
        if (motion.track.value < 1f) launch { motion.track.animateTo(1f, tween(560)) }
        motion.start = motion.amount.value
        if (motion.start != target) motion.amount.animateTo(target, tween(if (replay) 780 else 620))
    }
    return motion
}

// One unit-sized shader is reused at every position and scale along the path.
@Composable
internal fun rememberCometBrush(color: Color) = remember(color) {
    Brush.radialGradient(
        0f to color.copy(alpha = 0f),
        .44f to color.copy(alpha = 0f),
        .62f to color.copy(alpha = .48f),
        .82f to color.copy(alpha = .18f),
        1f to color.copy(alpha = 0f),
        center = Offset.Zero, radius = 1f
    )
}

internal inline fun DrawScope.drawComet(
    brush: Brush, light: Float, radius: Float, length: Float, positionBehindHead: (Float) -> Offset
) {
    if (light <= 0f || length <= 0f) return
    val head = positionBehindHead(0f)
    val core = Path().apply { addOval(Rect(head, radius * .44f)) }
    clipPath(core, ClipOp.Difference) {
        for (i in 12 downTo 0) {
            val behind = i / 12f
            val strength = 1f - behind
            val center = positionBehindHead(length * behind)
            val scale = radius * (.25f + .75f * strength)
            withTransform({
                translate(center.x, center.y)
                scale(scale, scale, Offset.Zero)
            }) {
                drawCircle(brush, 1f, Offset.Zero, alpha = light * strength * strength)
            }
        }
    }
}
