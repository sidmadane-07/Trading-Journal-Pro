package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.data.EquityPoint
import com.example.ui.theme.LocalAurumColors
import kotlin.math.max
import kotlin.math.min

@Composable
fun EquityCurveCanvas(
    points: List<EquityPoint>,
    netProfit: Double,
    modifier: Modifier = Modifier
) {
    val aurum = LocalAurumColors.current
    val lineColor = if (netProfit >= 0.0) aurum.profit else aurum.loss
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
    val goldDotColor = aurum.goldBright

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(176.dp),
        contentAlignment = Alignment.Center
    ) {
        if (points.isEmpty()) {
            Text(
                text = "Log trades in this month to plot your equity curve.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val padX = 16.dp.toPx()
                val padY = 18.dp.toPx()
                val plotW = (size.width - padX * 2).coerceAtLeast(1f)
                val plotH = (size.height - padY * 2).coerceAtLeast(1f)

                val values = listOf(0.0) + points.map { it.cumulativeProfit }
                val minVal = min(values.minOrNull() ?: 0.0, 0.0)
                val maxVal = max(values.maxOrNull() ?: 1.0, 0.0)
                val span = max(maxVal - minVal, 1.0)

                fun yFor(v: Double): Float {
                    val norm = ((v - minVal) / span).toFloat()
                    return (size.height - padY) - (norm * plotH)
                }

                // Horizontal reference grid lines
                val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 10f))
                val zeroY = yFor(0.0)
                drawLine(
                    color = gridColor,
                    start = Offset(padX, zeroY),
                    end = Offset(size.width - padX, zeroY),
                    strokeWidth = 1.2.dp.toPx(),
                    pathEffect = dash
                )

                val coords = values.mapIndexed { idx, value ->
                    val x = if (values.size <= 1) padX else padX + (idx.toFloat() / (values.size - 1)) * plotW
                    Offset(x, yFor(value))
                }

                val linePath = Path().apply {
                    coords.forEachIndexed { idx, offset ->
                        if (idx == 0) moveTo(offset.x, offset.y) else lineTo(offset.x, offset.y)
                    }
                }

                val fillPath = Path().apply {
                    addPath(linePath)
                    lineTo(coords.last().x, zeroY)
                    lineTo(coords.first().x, zeroY)
                    close()
                }

                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            lineColor.copy(alpha = 0.28f),
                            lineColor.copy(alpha = 0.02f)
                        ),
                        startY = padY,
                        endY = size.height - padY
                    )
                )

                drawPath(
                    path = linePath,
                    color = lineColor,
                    style = Stroke(
                        width = 2.6.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )

                // Plot nodes
                coords.drop(1).forEachIndexed { idx, offset ->
                    val isLast = idx == coords.size - 2
                    drawCircle(
                        color = if (isLast) goldDotColor else lineColor,
                        radius = if (isLast) 5.dp.toPx() else 3.dp.toPx(),
                        center = offset
                    )
                }
            }
        }
    }
}
