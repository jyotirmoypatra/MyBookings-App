package com.shena.mybookings.presentation.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

data class BarEntry(val label: String, val value: Float)

@Composable
fun BarChart(
    entries: List<BarEntry>,
    modifier: Modifier = Modifier,
    barColor: Color = MaterialTheme.colorScheme.primary,
    height: Dp = 160.dp,
) {
    if (entries.isEmpty()) return
    val max = (entries.maxOf { it.value }).coerceAtLeast(1f)
    Column(modifier.fillMaxWidth()) {
        Canvas(Modifier.fillMaxWidth().height(height).padding(horizontal = 4.dp)) {
            val count = entries.size
            val slot = size.width / count
            val barWidth = slot * 0.5f
            entries.forEachIndexed { i, e ->
                val barHeight = (e.value / max) * (size.height - 8f)
                val left = i * slot + (slot - barWidth) / 2f
                val top = size.height - barHeight
                drawRoundRectBar(barColor, left, top, barWidth, barHeight)
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            entries.forEach { e ->
                Text(
                    e.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

private fun DrawScope.drawRoundRectBar(color: Color, left: Float, top: Float, w: Float, h: Float) {
    val radius = androidx.compose.ui.geometry.CornerRadius(w / 3f, w / 3f)
    drawRoundRect(
        color = color,
        topLeft = Offset(left, top),
        size = Size(w, h.coerceAtLeast(2f)),
        cornerRadius = radius,
    )
}

@Composable
fun LineChart(
    values: List<Float>,
    labels: List<String>,
    modifier: Modifier = Modifier,
    lineColor: Color = MaterialTheme.colorScheme.primary,
    height: Dp = 170.dp,
) {
    if (values.size < 2) return
    val max = (values.max()).coerceAtLeast(1f)
    val fill = Brush.verticalGradient(
        listOf(lineColor.copy(alpha = 0.28f), lineColor.copy(alpha = 0.02f)),
    )
    Column(modifier.fillMaxWidth()) {
        Canvas(Modifier.fillMaxWidth().height(height).padding(horizontal = 4.dp)) {
            val stepX = size.width / (values.size - 1)
            fun pointY(v: Float) = size.height - (v / max) * (size.height - 10f) - 4f
            val linePath = Path()
            val areaPath = Path()
            values.forEachIndexed { i, v ->
                val x = i * stepX
                val y = pointY(v)
                if (i == 0) { linePath.moveTo(x, y); areaPath.moveTo(x, size.height); areaPath.lineTo(x, y) }
                else { linePath.lineTo(x, y); areaPath.lineTo(x, y) }
            }
            areaPath.lineTo(size.width, size.height)
            areaPath.close()
            drawPath(areaPath, brush = fill)
            drawPath(linePath, color = lineColor, style = Stroke(width = 4f))
            values.forEachIndexed { i, v ->
                drawCircle(lineColor, radius = 5f, center = Offset(i * stepX, pointY(v)))
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            labels.forEach { l ->
                Text(
                    l,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}
