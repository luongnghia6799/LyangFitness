package com.lyang.fitness.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.util.Locale

private val ChartCardShape = RoundedCornerShape(24.dp)

data class ChartPoint(
    val label: String,
    val value: Float,
)

@Composable
fun LineChartCard(
    title: String,
    subtitle: String,
    unit: String,
    points: List<ChartPoint>,
    lineColor: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier,
) {
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
    val dotCenterColor = MaterialTheme.colorScheme.surface
    Surface(
        shape = ChartCardShape,
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(18.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(14.dp))

            if (points.isEmpty()) {
                Text(
                    "Chưa có dữ liệu để vẽ biểu đồ.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                val minVal = points.minOf { it.value }
                val maxVal = points.maxOf { it.value }
                val span = (maxVal - minVal).takeIf { it > 0.001f } ?: 1f

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        "Thấp nhất: ${String.format(Locale.US, "%.1f", minVal)} $unit",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        "Cao nhất: ${String.format(Locale.US, "%.1f", maxVal)} $unit",
                        style = MaterialTheme.typography.labelSmall,
                        color = lineColor,
                        fontWeight = FontWeight.SemiBold,
                    )
                }

                Spacer(Modifier.height(10.dp))

                val reveal = remember(points) { Animatable(0f) }
                LaunchedEffect(points) {
                    reveal.snapTo(0f)
                    reveal.animateTo(1f, tween(480, easing = FastOutSlowInEasing))
                }

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(152.dp),
                ) {
                    val padX = 12.dp.toPx()
                    val padY = 14.dp.toPx()
                    val chartW = (size.width - padX * 2).coerceAtLeast(1f)
                    val chartH = (size.height - padY * 2).coerceAtLeast(1f)

                    for (i in 0..2) {
                        val y = padY + chartH * (i / 2f)
                        drawLine(
                            color = gridColor,
                            start = Offset(padX, y),
                            end = Offset(size.width - padX, y),
                            strokeWidth = 1.dp.toPx(),
                        )
                    }

                    val coords = points.mapIndexed { idx, pt ->
                        val x = if (points.size == 1) {
                            padX + chartW / 2f
                        } else {
                            padX + chartW * (idx.toFloat() / (points.size - 1).toFloat())
                        }
                        val norm = if (points.size == 1) 0.5f else (pt.value - minVal) / span
                        val y = padY + chartH * (1f - norm)
                        Offset(x, y)
                    }

                    clipRect(right = size.width * reveal.value) {
                        if (coords.size >= 2) {
                            val fillPath = Path().apply {
                                moveTo(coords.first().x, padY + chartH)
                                coords.forEach { lineTo(it.x, it.y) }
                                lineTo(coords.last().x, padY + chartH)
                                close()
                            }
                            drawPath(
                                path = fillPath,
                                brush = Brush.verticalGradient(
                                    colors = listOf(lineColor.copy(alpha = 0.24f), Color.Transparent),
                                    startY = padY,
                                    endY = padY + chartH,
                                ),
                            )

                            val strokePath = Path().apply {
                                moveTo(coords.first().x, coords.first().y)
                                for (i in 1 until coords.size) {
                                    lineTo(coords[i].x, coords[i].y)
                                }
                            }
                            drawPath(
                                path = strokePath,
                                color = lineColor,
                                style = Stroke(
                                    width = 3.dp.toPx(),
                                    cap = StrokeCap.Round,
                                    join = StrokeJoin.Round,
                                ),
                            )
                        }

                        coords.forEach { pt ->
                            drawCircle(color = lineColor, radius = 5.dp.toPx(), center = pt)
                            drawCircle(color = dotCenterColor, radius = 2.2.dp.toPx(), center = pt)
                        }
                    }
                }

                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        points.first().label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (points.size > 1) {
                        Text(
                            points.last().label,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}
