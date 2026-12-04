package com.agrosmart.field.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.agrosmart.field.data.local.entity.SensorReadingEntity
import com.agrosmart.field.ui.theme.ForestGreen
import com.agrosmart.field.ui.theme.LeafGreen
import com.agrosmart.field.ui.theme.OliveGreen
import com.agrosmart.field.ui.theme.WarningOrange

/**
 * Subtle stepped bar indicator matching the right side of the main moisture card in the reference UI.
 */
@Composable
fun MoistureBarMiniChart(
    values: List<Float> = listOf(0.4f, 0.6f, 0.5f, 0.8f, 0.7f, 0.9f),
    modifier: Modifier = Modifier,
    barColor: Color = Color(0xFFD6DEC9)
) {
    Canvas(modifier = modifier) {
        val barCount = values.size
        if (barCount == 0) return@Canvas
        val totalWidth = size.width
        val barWidth = totalWidth / (barCount * 1.5f)
        val space = barWidth * 0.5f

        values.forEachIndexed { index, fraction ->
            val barHeight = size.height * fraction.coerceIn(0.1f, 1f)
            val left = index * (barWidth + space)
            val top = size.height - barHeight
            drawRoundRect(
                color = barColor,
                topLeft = Offset(left, top),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
            )
        }
    }
}

/**
 * Line chart for historical moisture readings (e.g. at 30 cm and 60 cm)
 * with a dashed line for the irrigation threshold.
 */
@Composable
fun HistoricalMoistureLineChart(
    readings30cm: List<SensorReadingEntity>,
    readings60cm: List<SensorReadingEntity>,
    thresholdValue: Double? = null,
    modifier: Modifier = Modifier
        .fillMaxWidth()
        .height(180.dp)
        .padding(horizontal = 8.dp, vertical = 12.dp)
) {
    Canvas(modifier = modifier) {
        val width = size.width
        val height = size.height
        val allValues = buildList {
            addAll(readings30cm.map { it.soilMoisturePercent })
            addAll(readings60cm.map { it.soilMoisturePercent })
            thresholdValue?.let { add(it) }
        }.filter { it in 0.0..100.0 }
        if (allValues.isEmpty()) return@Canvas

        val rawMin = allValues.min()
        val rawMax = allValues.max()
        val padding = ((rawMax - rawMin) * 0.15).coerceAtLeast(2.0)
        val minY = (rawMin - padding).coerceAtLeast(0.0).toFloat()
        val maxY = (rawMax + padding).coerceAtMost(100.0).toFloat()
        val range = (maxY - minY).coerceAtLeast(1f)
        fun yPos(value: Double): Float {
            val clamped = value.toFloat().coerceIn(minY, maxY)
            return height - ((clamped - minY) / range) * height
        }

        // Líneas guía calculadas a partir de los datos disponibles.
        val gridSteps = listOf(minY.toDouble(), ((minY + maxY) / 2.0), maxY.toDouble()).distinct()
        gridSteps.forEach { stepVal ->
            val y = yPos(stepVal)
            drawLine(
                color = Color(0xFFE2E7DC).copy(alpha = 0.5f),
                start = Offset(0f, y),
                end = Offset(width, y),
                strokeWidth = 1.dp.toPx()
            )
        }

        thresholdValue?.let { threshold ->
            val thresholdY = yPos(threshold)
            drawLine(
                color = WarningOrange,
                start = Offset(0f, thresholdY),
                end = Offset(width, thresholdY),
                strokeWidth = 1.5.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
            )
        }

        // Draw 60cm readings line (Forest Green)
        if (readings60cm.isNotEmpty()) {
            val path60 = Path()
            val stepX = if (readings60cm.size > 1) width / (readings60cm.size - 1) else width
            readings60cm.forEachIndexed { i, r ->
                val x = i * stepX
                val y = yPos(r.soilMoisturePercent)
                if (i == 0) path60.moveTo(x, y) else path60.lineTo(x, y)
            }
            drawPath(
                path = path60,
                color = ForestGreen.copy(alpha = 0.85f),
                style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
            )
            readings60cm.forEachIndexed { i, r ->
                val x = i * stepX
                val y = yPos(r.soilMoisturePercent)
                drawCircle(color = ForestGreen, radius = 3.5.dp.toPx(), center = Offset(x, y))
            }
        }

        // Draw 30cm readings line (Leaf Green)
        if (readings30cm.isNotEmpty()) {
            val path30 = Path()
            val stepX = if (readings30cm.size > 1) width / (readings30cm.size - 1) else width
            readings30cm.forEachIndexed { i, r ->
                val x = i * stepX
                val y = yPos(r.soilMoisturePercent)
                if (i == 0) path30.moveTo(x, y) else path30.lineTo(x, y)
            }
            drawPath(
                path = path30,
                color = LeafGreen,
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
            )
            readings30cm.forEachIndexed { i, r ->
                val x = i * stepX
                val y = yPos(r.soilMoisturePercent)
                drawCircle(color = Color.White, radius = 4.5.dp.toPx(), center = Offset(x, y))
                drawCircle(color = LeafGreen, radius = 3.dp.toPx(), center = Offset(x, y))
            }
        }
    }
}

/**
 * Clean circular progress gauge for adherence / availability targets.
 */
@Composable
fun MetricGauge(
    currentValue: Double,
    targetValue: Double,
    label: String,
    unit: String = "%",
    color: Color = ForestGreen,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val stroke = 10.dp.toPx()
        val diameter = minOf(size.width, size.height) - stroke
        val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
        val arcSize = Size(diameter, diameter)

        // Background Track
        drawArc(
            color = color.copy(alpha = 0.15f),
            startAngle = 135f,
            sweepAngle = 270f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Round)
        )

        // Progress Arc
        val progressFraction = (currentValue / 100.0).coerceIn(0.0, 1.0).toFloat()
        val sweepAngle = 270f * progressFraction
        drawArc(
            color = color,
            startAngle = 135f,
            sweepAngle = sweepAngle,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Round)
        )
    }
}

/**
 * Bar chart for water usage records (m3/ha).
 */
@Composable
fun SimpleBarChart(
    items: List<Pair<String, Double>>,
    targetVal: Double? = null,
    barColor: Color = OliveGreen,
    modifier: Modifier = Modifier
        .fillMaxWidth()
        .height(140.dp)
        .padding(horizontal = 8.dp, vertical = 8.dp)
) {
    Canvas(modifier = modifier) {
        if (items.isEmpty()) return@Canvas
        val width = size.width
        val height = size.height

        val maxVal = maxOf(targetVal ?: 0.0, items.maxOfOrNull { it.second } ?: 100.0) * 1.25
        val barWidth = width / (items.size * 2f)

        items.forEachIndexed { i, item ->
            val barH = (item.second / maxVal).toFloat() * height
            val x = i * (barWidth * 2f) + (barWidth * 0.5f)
            val y = height - barH

            drawRoundRect(
                color = barColor,
                topLeft = Offset(x, y),
                size = Size(barWidth, barH),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
            )
        }

        targetVal?.let { t ->
            val targetY = height - (t / maxVal).toFloat() * height
            drawLine(
                color = WarningOrange,
                start = Offset(0f, targetY),
                end = Offset(width, targetY),
                strokeWidth = 1.5.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
            )
        }
    }
}

