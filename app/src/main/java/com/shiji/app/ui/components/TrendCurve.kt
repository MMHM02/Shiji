package com.shiji.app.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import kotlin.math.abs

/** Interpolate between samples without overshooting the values at either end of a segment. */
internal fun trendCurve(points: List<Offset>): Path = Path().apply {
    if (points.isEmpty()) return@apply
    moveTo(points[0].x, points[0].y)
    val slopes = points.zipWithNext { a, b ->
        if (b.x > a.x) (b.y - a.y) / (b.x - a.x) else 0f
    }
    fun tangent(index: Int): Float {
        if (index == 0 || index == points.lastIndex) return 0f
        val left = slopes[index - 1]
        val right = slopes[index]
        return when {
            left > 0f && right > 0f -> minOf(left, right)
            left < 0f && right < 0f -> -minOf(abs(left), abs(right))
            else -> 0f
        }
    }
    for (index in 0 until points.lastIndex) {
        val from = points[index]
        val to = points[index + 1]
        if (to.x <= from.x) {
            moveTo(to.x, to.y)
            continue
        }
        val third = (to.x - from.x) / 3f
        cubicTo(from.x + third, from.y + tangent(index) * third,
            to.x - third, to.y - tangent(index + 1) * third, to.x, to.y)
    }
}
