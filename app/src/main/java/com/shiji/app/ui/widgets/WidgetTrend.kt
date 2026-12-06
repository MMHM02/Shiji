package com.shiji.app.ui.widgets

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.shiji.app.ui.components.trendCurve

@Composable
internal fun WidgetTrend(values: List<Double>, color: Color, label: String, modifier: Modifier = Modifier) {
    val track = MaterialTheme.colorScheme.outlineVariant
    Canvas(modifier.fillMaxWidth().height(43.dp).semantics { contentDescription = label }) {
        val minimum = values.minOrNull() ?: return@Canvas
        val range = values.maxOrNull()!! - minimum
        val span = range.coerceAtLeast(.05)
        val inset = 4.dp.toPx()
        if (size.height < inset * 2 || size.width < inset * 2) return@Canvas
        drawLine(track, Offset(inset, size.height - inset), Offset(size.width - inset, size.height - inset))
        val points = values.mapIndexed { index, value ->
            val x = if (values.size == 1) .5f else index.toFloat() / values.lastIndex
            val y = if (range == 0.0) .5f else ((value - minimum) / span).toFloat()
            Offset(inset + x * (size.width - 2 * inset), size.height - inset - y * (size.height - 2 * inset))
        }
        val line = trendCurve(points)
        if (points.size > 1) {
            val fill = Path().apply {
                addPath(line)
                lineTo(points.last().x, size.height)
                lineTo(points.first().x, size.height)
                close()
            }
            drawPath(fill, Brush.verticalGradient(listOf(color.copy(alpha = .28f), Color.Transparent)))
            drawPath(line, color, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round))
        }
        drawCircle(color, 2.6.dp.toPx(), points.last())
    }
}
