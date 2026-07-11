package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.cos
import kotlin.math.sin

/**
 * A beautiful smooth Line Chart with grid lines and a glowing ambient gradient area fill underneath.
 */
@Composable
fun EquityCurveChart(
    points: List<Double>,
    modifier: Modifier = Modifier,
    lineColor: Color = Color(0xFF2563EB),
    gradientColors: List<Color> = listOf(Color(0xFF2563EB).copy(alpha = 0.35f), Color.Transparent)
) {
    if (points.size < 2) {
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            Text(
                "Need at least 2 trade points to draw Equity Curve",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
            )
        }
        return
    }

    val maxVal = points.maxOrNull() ?: 10000.0
    val minVal = points.minOrNull() ?: 10000.0
    val diff = (maxVal - minVal).coerceAtLeast(10.0)
    
    // Add 5% padding to top and bottom of chart bounds
    val padding = diff * 0.05
    val chartMax = maxVal + padding
    val chartMin = minVal - padding
    val chartDiff = chartMax - chartMin

    Canvas(modifier = modifier) {
        val width = size.width
        val height = size.height

        // 1. Draw horizontal grid lines (4 lines)
        val gridLines = 4
        for (i in 0 until gridLines) {
            val y = (height / (gridLines - 1)) * i
            drawLine(
                color = Color.Gray.copy(alpha = 0.15f),
                start = Offset(0f, y),
                end = Offset(width, y),
                strokeWidth = 1.dp.toPx()
            )
        }

        // 2. Build points paths
        val path = Path()
        val fillPath = Path()
        val stepX = width / (points.size - 1)

        for (i in points.indices) {
            val pointValue = points[i]
            val x = stepX * i
            // Invert Y so higher value is at the top
            val y = height - (((pointValue - chartMin) / chartDiff) * height).toFloat()

            if (i == 0) {
                path.moveTo(x, y)
                fillPath.moveTo(x, height)
                fillPath.lineTo(x, y)
            } else {
                path.lineTo(x, y)
                fillPath.lineTo(x, y)
            }

            if (i == points.size - 1) {
                fillPath.lineTo(x, height)
                fillPath.close()
            }
        }

        // 3. Draw gradient fill
        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = gradientColors,
                startY = 0f,
                endY = height
            )
        )

        // 4. Draw stroke line
        drawPath(
            path = path,
            color = lineColor,
            style = Stroke(width = 3.dp.toPx())
        )

        // 5. Draw glowing endpoints
        for (i in points.indices) {
            val pointValue = points[i]
            val x = stepX * i
            val y = height - (((pointValue - chartMin) / chartDiff) * height).toFloat()
            
            // Draw only first, last and middle for performance & clean aesthetic
            if (i == 0 || i == points.size - 1 || (points.size > 5 && i == points.size / 2)) {
                drawCircle(
                    color = lineColor,
                    radius = 4.dp.toPx(),
                    center = Offset(x, y)
                )
                drawCircle(
                    color = Color.White,
                    radius = 2.dp.toPx(),
                    center = Offset(x, y)
                )
            }
        }
    }
}

/**
 * Modern Donut Chart showing Win/Loss/Break-Even distribution
 */
@Composable
fun WinLossDonutChart(
    wins: Int,
    losses: Int,
    breakEvens: Int,
    modifier: Modifier = Modifier
) {
    val total = (wins + losses + breakEvens).toFloat()
    if (total == 0f) {
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            Text(
                "No trading data available",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
            )
        }
        return
    }

    val winAngle = (wins / total) * 360f
    val lossAngle = (losses / total) * 360f
    val beAngle = (breakEvens / total) * 360f

    val winColor = Color(0xFF10B981) // Emerald Green
    val lossColor = Color(0xFFEF4444) // Coral Red
    val beColor = Color(0xFFFBBF24) // Gold Yellow

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val canvasSize = size
            val radius = size.minDimension / 2
            val strokeWidth = 14.dp.toPx()
            val innerSize = canvasSize.minDimension - strokeWidth

            var currentAngle = -90f // Start at the top

            if (wins > 0) {
                drawArc(
                    color = winColor,
                    startAngle = currentAngle,
                    sweepAngle = winAngle,
                    useCenter = false,
                    style = Stroke(width = strokeWidth),
                    size = Size(innerSize, innerSize),
                    topLeft = Offset((canvasSize.width - innerSize) / 2, (canvasSize.height - innerSize) / 2)
                )
                currentAngle += winAngle
            }

            if (losses > 0) {
                drawArc(
                    color = lossColor,
                    startAngle = currentAngle,
                    sweepAngle = lossAngle,
                    useCenter = false,
                    style = Stroke(width = strokeWidth),
                    size = Size(innerSize, innerSize),
                    topLeft = Offset((canvasSize.width - innerSize) / 2, (canvasSize.height - innerSize) / 2)
                )
                currentAngle += lossAngle
            }

            if (breakEvens > 0) {
                drawArc(
                    color = beColor,
                    startAngle = currentAngle,
                    sweepAngle = beAngle,
                    useCenter = false,
                    style = Stroke(width = strokeWidth),
                    size = Size(innerSize, innerSize),
                    topLeft = Offset((canvasSize.width - innerSize) / 2, (canvasSize.height - innerSize) / 2)
                )
            }
        }

        // Center Text
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "${((wins / total) * 100).toInt()}%",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Win Rate",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * Beautiful bar chart with custom values that fit perfectly in our dashboards
 */
@Composable
fun HorizontalPerformanceBarChart(
    labels: List<String>,
    values: List<Double>,
    modifier: Modifier = Modifier,
    barColor: Color = Color(0xFF3B82F6)
) {
    if (labels.isEmpty() || values.isEmpty()) {
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            Text(
                "No statistics found",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
            )
        }
        return
    }

    val maxAbsVal = values.maxOf { kotlin.math.abs(it) }.coerceAtLeast(1.0)

    Column(modifier = modifier) {
        labels.indices.forEach { index ->
            val label = labels[index]
            val value = values[index]
            val fraction = (kotlin.math.abs(value) / maxAbsVal).toFloat()
            val isPositive = value >= 0

            Column(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = label,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = (if (isPositive) "+" else "") + String.format("$%.2f", value),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isPositive) Color(0xFF10B981) else Color(0xFFEF4444)
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f), shape = MaterialTheme.shapes.small)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(fraction.coerceIn(0.01f, 1f))
                            .fillMaxHeight()
                            .background(
                                color = if (isPositive) Color(0xFF10B981) else Color(0xFFEF4444),
                                shape = MaterialTheme.shapes.small
                            )
                    )
                }
            }
        }
    }
}
