package com.agrosmart.field.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.agrosmart.field.ui.theme.LeafGreen
import com.agrosmart.field.ui.theme.WarningOrange
import kotlin.math.roundToInt

/**
 * Perfil de suelo interactivo: dos estratos (30 y 60 cm) con relleno
 * proporcional a la humedad válida. Tocar un estrato muestra su detalle.
 */
@Composable
fun SoilProfileChart(
    moisture30: Double?,
    moisture60: Double?,
    threshold30: Double?,
    threshold60: Double?,
    modifier: Modifier = Modifier
) {
    var selectedDepth by remember { mutableIntStateOf(30) }
    val selectedValue = if (selectedDepth == 30) moisture30 else moisture60
    val selectedThreshold = if (selectedDepth == 30) threshold30 else threshold60
    val primary = MaterialTheme.colorScheme.primary
    val outline = MaterialTheme.colorScheme.outline

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(176.dp)
                .pointerInput(moisture30, moisture60) {
                    detectTapGestures { offset ->
                        selectedDepth = if (offset.y < size.height / 2f) 30 else 60
                    }
                }
        ) {
            val gap = 10.dp.toPx()
            val layerHeight = (size.height - gap) / 2f
            val corner = 14.dp.toPx()
            val border = 1.dp.toPx()

            fun drawLayer(
                top: Float,
                moisture: Double?,
                threshold: Double?,
                depth: Int
            ) {
                val baseColor = Color(0xFF8D6E63)
                drawRoundRect(
                    color = baseColor.copy(alpha = 0.28f),
                    topLeft = Offset(0f, top),
                    size = Size(size.width, layerHeight),
                    cornerRadius = CornerRadius(corner, corner)
                )
                if (moisture != null && moisture in 0.0..100.0) {
                    val fillWidth = (size.width * (moisture / 100.0).toFloat()).coerceIn(0f, size.width)
                    drawRoundRect(
                        color = LeafGreen.copy(alpha = if (selectedDepth == depth) 0.75f else 0.52f),
                        topLeft = Offset(0f, top),
                        size = Size(fillWidth, layerHeight),
                        cornerRadius = CornerRadius(corner, corner)
                    )
                    if (threshold != null && threshold in 0.0..100.0) {
                        val x = (size.width * (threshold / 100.0).toFloat()).coerceIn(0f, size.width)
                        drawLine(
                            color = WarningOrange,
                            start = Offset(x, top + 8.dp.toPx()),
                            end = Offset(x, top + layerHeight - 8.dp.toPx()),
                            strokeWidth = 2.dp.toPx()
                        )
                    }
                }
                drawRoundRect(
                    color = if (selectedDepth == depth) primary else outline,
                    topLeft = Offset(border / 2f, top + border / 2f),
                    size = Size(size.width - border, layerHeight - border),
                    cornerRadius = CornerRadius(corner, corner),
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = border)
                )
            }

            drawLayer(0f, moisture30, threshold30, 30)
            drawLayer(layerHeight + gap, moisture60, threshold60, 60)
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(30, 60).forEach { depth ->
                val value = if (depth == 30) moisture30 else moisture60
                val threshold = if (depth == 30) threshold30 else threshold60
                val selected = selectedDepth == depth
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                    else MaterialTheme.colorScheme.surface,
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                    )
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = "Estrato $depth cm",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = value?.let { "${roundOne(it)} %" } ?: "Sin dato",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = threshold?.let { "Mínimo: ${roundOne(it)} %" } ?: "Umbral no configurado",
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        Text(
            text = if (selectedValue == null) {
                "Estrato ${selectedDepth} cm: sin lectura válida. No se muestra un valor supuesto."
            } else {
                "Estrato ${selectedDepth} cm: ${roundOne(selectedValue)} %" +
                    (selectedThreshold?.let { " · mínimo ${roundOne(it)} %" } ?: "")
            },
            modifier = Modifier.padding(top = 6.dp),
            fontSize = 10.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private fun roundOne(value: Double): Double = (value * 10).roundToInt() / 10.0
