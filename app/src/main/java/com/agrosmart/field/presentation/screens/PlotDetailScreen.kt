package com.agrosmart.field.presentation.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeviceThermostat
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Opacity
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.SensorsOff
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import com.agrosmart.field.simulation.WokwiTelemetrySource
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.agrosmart.field.data.local.entity.IrrigationThresholdEntity
import com.agrosmart.field.data.local.entity.PlotEntity
import com.agrosmart.field.data.local.entity.SensorEntity
import com.agrosmart.field.data.local.entity.SensorReadingEntity
import com.agrosmart.field.presentation.viewmodel.AgroSmartViewModel
import com.agrosmart.field.ui.components.AgronomicDisclaimerCard
import com.agrosmart.field.ui.components.DemoBadge
import com.agrosmart.field.ui.components.HistoricalMoistureLineChart
import com.agrosmart.field.ui.theme.BorderSubtle
import com.agrosmart.field.ui.theme.CardWhite
import com.agrosmart.field.ui.theme.CreamBackground
import com.agrosmart.field.ui.theme.CriticalLight
import com.agrosmart.field.ui.theme.CriticalRed
import com.agrosmart.field.ui.theme.DarkText
import com.agrosmart.field.ui.theme.ForestGreen
import com.agrosmart.field.ui.theme.LeafGreen
import com.agrosmart.field.ui.theme.MutedText
import com.agrosmart.field.ui.theme.SuccessGreen
import com.agrosmart.field.ui.theme.SuccessLight
import com.agrosmart.field.ui.theme.WarningLight
import com.agrosmart.field.ui.theme.WarningOrange
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun PlotDetailScreen(
    plotId: String,
    viewModel: AgroSmartViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToAlerts: () -> Unit = {}
) {
    val isWokwiActive by viewModel.isWokwiActive.collectAsState()
    val wokwiStatus by viewModel.wokwiStatus.collectAsState()
    val wokwiPlotId by viewModel.wokwiPlotId.collectAsState()
    val usingWokwi = isWokwiActive && plotId == wokwiPlotId
    val activeUser by viewModel.activeUser.collectAsState()
    val plotState by viewModel.getPlotFlow(plotId).collectAsState(initial = null)
    val readings30State by viewModel.getReadingsHistory(plotId, 30).collectAsState(initial = emptyList())
    val readings60State by viewModel.getReadingsHistory(plotId, 60).collectAsState(initial = emptyList())
    val thresholdsState by viewModel.getThresholdsForPlot(plotId).collectAsState(initial = emptyList())
    val sensorsState by viewModel.sensors.collectAsState()
    val pendingAlerts by viewModel.pendingAlerts.collectAsState()

    val plotSensors = sensorsState.filter { it.plotId == plotId }
    val sensor30 = plotSensors.firstOrNull { it.depthCm == 30 }
    val sensor60 = plotSensors.firstOrNull { it.depthCm == 60 }

    val latest30 = readings30State.lastOrNull()
    val latest60 = readings60State.lastOrNull()

    val threshold30 = thresholdsState.firstOrNull { it.depthCm == 30 }
    val threshold60 = thresholdsState.firstOrNull { it.depthCm == 60 }

    var showThresholdEditDialog by remember { mutableStateOf(false) }
    var editingDepth by remember { mutableStateOf(30) }

    val plot = plotState ?: return Box(
        modifier = Modifier.fillMaxSize().background(CreamBackground),
        contentAlignment = Alignment.Center
    ) {
        Text("Cargando parcela...")
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CreamBackground)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        // --- Top Bar ---
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = onNavigateBack) {
                Icon(
                    imageVector = Icons.Default.ArrowBack,
                    contentDescription = "Volver",
                    tint = DarkText
                )
            }
            DemoBadge()
        }

        // --- Plot Title & Sector ---
        Text(
            text = plot.name,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = DarkText
        )
        Text(
            text = "${plot.sector} · ${if (plot.cropType == "MANGO_KENT") "Mango Kent" else "Mango Edward"} · ${plot.areaHectares} ha · ${if (plot.irrigationType == "DRIP") "Goteo" else "Gravedad"}",
            style = MaterialTheme.typography.bodyMedium,
            color = MutedText
        )
        Text(
            text = "Productor asignado: ${plot.producerName}",
            style = MaterialTheme.typography.labelSmall,
            color = LeafGreen,
            fontWeight = FontWeight.SemiBold
        )

        val plotAlerts = pendingAlerts.filter { it.plotId == plot.id }
        if (plotAlerts.isNotEmpty()) {
            Spacer(modifier = Modifier.height(14.dp))
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(onClick = onNavigateToAlerts),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = WarningLight),
                border = BorderStroke(1.dp, WarningOrange)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(WarningOrange.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = null,
                                tint = WarningOrange,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Alerta de riego pendiente en esta parcela",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = WarningOrange
                            )
                            Text(
                                text = "Toca para revisar y registrar decisión (Regué / No regué) →",
                                fontSize = 11.sp,
                                color = DarkText
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // --- Moisture Depth Cards (30 cm & 60 cm) ---
        Text(
            text = "Monitoreo de Humedad de Suelo",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = DarkText
        )

        Spacer(modifier = Modifier.height(10.dp))

        DepthMoistureCard(
            depthCm = 30,
            reading = latest30,
            threshold = threshold30,
            sensor = sensor30,
            canEditThreshold = activeUser?.role == "TECHNICIAN",
            onEditThreshold = {
                editingDepth = 30
                showThresholdEditDialog = true
            }
        )

        Spacer(modifier = Modifier.height(12.dp))

        DepthMoistureCard(
            depthCm = 60,
            reading = latest60,
            threshold = threshold60,
            sensor = sensor60,
            canEditThreshold = activeUser?.role == "TECHNICIAN",
            onEditThreshold = {
                editingDepth = 60
                showThresholdEditDialog = true
            }
        )

        Spacer(modifier = Modifier.height(16.dp))

        // --- Environmental Context Card ---
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = CardWhite),
            border = BorderStroke(1.dp, BorderSubtle)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Condiciones Ambientales Contextuales",
                    style = MaterialTheme.typography.labelLarge,
                    color = DarkText
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.DeviceThermostat,
                            contentDescription = null,
                            tint = LeafGreen,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (latest30?.ambientHumidityPercent == WokwiTelemetrySource.AMBIENT_UNAVAILABLE) "Sin dato"
                                else "${latest30?.ambientTempCelsius ?: 28.5}°C",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = DarkText
                        )
                        Text(
                            text = " (Ambiente)",
                            fontSize = 11.sp,
                            color = MutedText
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Opacity,
                            contentDescription = null,
                            tint = LeafGreen,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (latest30?.ambientHumidityPercent == WokwiTelemetrySource.AMBIENT_UNAVAILABLE) "Sin dato"
                                else "${latest30?.ambientHumidityPercent ?: 58.0}%",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = DarkText
                        )
                        Text(
                            text = " (HR rel.)",
                            fontSize = 11.sp,
                            color = MutedText
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Nota agronómica: Las variables atmosféricas son datos de contexto microclimático y no constituyen diagnóstico de plagas o enfermedades.",
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.sp,
                    color = MutedText,
                    lineHeight = 13.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // --- Historical Chart Section ---
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = CardWhite),
            border = BorderStroke(1.dp, BorderSubtle)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Histórico de Humedad (%)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = DarkText
                    )
                    Text(
                        text = "Últimas 24-48 h",
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedText
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Chart Legend
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    ChartLegendItem(color = LeafGreen, label = "30 cm")
                    ChartLegendItem(color = ForestGreen, label = "60 cm")
                    ChartLegendItem(color = WarningOrange, label = "Umbral mín.", isDashed = true)
                }

                Spacer(modifier = Modifier.height(8.dp))

                HistoricalMoistureLineChart(
                    readings30cm = readings30State,
                    readings60cm = readings60State,
                    thresholdValue = threshold30?.minMoisturePercent ?: 28.0
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "Eje vertical: Humedad de suelo (% volumétrico) · Eje horizontal: Secuencia de horas",
                    fontSize = 10.sp,
                    color = MutedText
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        if (usingWokwi) {
            Text("Wokwi por MQTT · $wokwiStatus", color = MutedText)
        } else {
            // --- DEMO CONTROLS (Simulador de Telemetría) ---
            var sliderMoisture by remember { mutableFloatStateOf(20f) }
            var selectedSimDepth by remember { mutableIntStateOf(30) }
            var simulationFeedbackMsg by remember { mutableStateOf<String?>(null) }
            var simulationFeedbackIsAlert by remember { mutableStateOf(false) }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFF1F5EB)),
                border = BorderStroke(1.dp, LeafGreen.copy(alpha = 0.4f))
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Laboratorio de pruebas (Simulador)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = ForestGreen
                        )
                        DemoBadge(text = "DEMO")
                    }

                    Text(
                        text = "Ajusta la humedad para simular en tiempo real la telemetría de esta parcela y verificar el motor de alertas:",
                        style = MaterialTheme.typography.bodyMedium,
                        fontSize = 12.sp,
                        color = MutedText
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    // Depth Selector: 30 cm vs 60 cm
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (selectedSimDepth == 30) ForestGreen else CardWhite,
                            border = BorderStroke(1.dp, if (selectedSimDepth == 30) ForestGreen else BorderSubtle),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { selectedSimDepth = 30 }
                        ) {
                            Text(
                                text = "Superficial (30 cm)",
                                color = if (selectedSimDepth == 30) Color.White else DarkText,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(vertical = 8.dp),
                                textAlign = TextAlign.Center
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (selectedSimDepth == 60) ForestGreen else CardWhite,
                            border = BorderStroke(1.dp, if (selectedSimDepth == 60) ForestGreen else BorderSubtle),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { selectedSimDepth = 60 }
                        ) {
                            Text(
                                text = "Profundo (60 cm)",
                                color = if (selectedSimDepth == 60) Color.White else DarkText,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(vertical = 8.dp),
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    val activeThreshold = if (selectedSimDepth == 30) (threshold30?.minMoisturePercent ?: 28.0) else (threshold60?.minMoisturePercent ?: 26.0)
                    val isBelowTh = sliderMoisture < activeThreshold

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Humedad a simular:",
                            fontSize = 13.sp,
                            color = DarkText,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "${sliderMoisture.toInt()}%",
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isBelowTh) WarningOrange else LeafGreen
                        )
                    }

                    // Slider from 10% to 75%
                    Slider(
                        value = sliderMoisture,
                        onValueChange = { sliderMoisture = it },
                        valueRange = 10f..75f,
                        steps = 64,
                        colors = SliderDefaults.colors(
                            thumbColor = if (isBelowTh) WarningOrange else LeafGreen,
                            activeTrackColor = if (isBelowTh) WarningOrange else LeafGreen,
                            inactiveTrackColor = BorderSubtle
                        )
                    )

                    // Quick Presets Row: 65%, 40%, 25%, 20%
                    Text(
                        text = "Valores rápidos para la demostración:",
                        fontSize = 11.sp,
                        color = MutedText
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(65f, 40f, 25f, 20f).forEach { presetVal ->
                            val isSelected = sliderMoisture.toInt() == presetVal.toInt()
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (isSelected) LeafGreen.copy(alpha = 0.2f) else CardWhite,
                                border = BorderStroke(1.dp, if (isSelected) LeafGreen else BorderSubtle),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { sliderMoisture = presetVal }
                            ) {
                                Text(
                                    text = "${presetVal.toInt()}%",
                                    fontSize = 11.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (presetVal < 28f) WarningOrange else ForestGreen,
                                    modifier = Modifier.padding(vertical = 6.dp),
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Apply Button
                    Button(
                        onClick = {
                            val valueToApply = (sliderMoisture * 10).toInt() / 10.0
                            viewModel.simulateCustomMoisture(plot.id, selectedSimDepth, valueToApply)
                            if (valueToApply < activeThreshold) {
                                simulationFeedbackMsg = "⚠️ Alerta generada: Humedad en ${valueToApply}% por debajo del umbral (${activeThreshold}%). Se creó la alerta de riego."
                                simulationFeedbackIsAlert = true
                            } else {
                                simulationFeedbackMsg = "✓ Humedad simulada en ${valueToApply}%. Nivel dentro del rango objetivo."
                                simulationFeedbackIsAlert = false
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isBelowTh) WarningOrange else ForestGreen
                        )
                    ) {
                        Icon(
                            imageVector = if (isBelowTh) Icons.Default.Warning else Icons.Default.WaterDrop,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isBelowTh) "Simular Humedad Baja (${sliderMoisture.toInt()}%)" else "Aplicar Humedad (${sliderMoisture.toInt()}%)",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }

                    // In-App Feedback Banner with direct navigation to Alerts
                    if (simulationFeedbackMsg != null) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (simulationFeedbackIsAlert) WarningLight else SuccessLight,
                            border = BorderStroke(1.dp, if (simulationFeedbackIsAlert) WarningOrange else SuccessGreen),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = simulationFeedbackMsg ?: "",
                                    fontSize = 11.sp,
                                    color = if (simulationFeedbackIsAlert) WarningOrange else DarkText,
                                    fontWeight = FontWeight.SemiBold
                                )
                                if (simulationFeedbackIsAlert) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End
                                    ) {
                                        TextButton(onClick = onNavigateToAlerts) {
                                            Text("VER EN PESTAÑA ALERTAS →", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = ForestGreen)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Connectivity simulation toggle
                    val isDisconnected = sensor30?.status == "DISCONNECTED"
                    OutlinedButton(
                        onClick = {
                            val sensorId = sensor30?.id ?: "SE-TB-01"
                            if (isDisconnected) {
                                viewModel.restoreSensorConnection(sensorId, plot.id)
                            } else {
                                viewModel.simulateSensorDisconnect(sensorId, plot.id)
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = if (isDisconnected) Icons.Default.Wifi else Icons.Default.WifiOff,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = if (isDisconnected) SuccessGreen else CriticalRed
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isDisconnected) "Reconectar Sensor (Simulación)" else "Simular Sensor Desconectado",
                            fontSize = 12.sp,
                            color = DarkText
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        AgronomicDisclaimerCard()

        Spacer(modifier = Modifier.height(20.dp))
    }

    // --- Threshold Edit Dialog (for Technician) ---
    if (showThresholdEditDialog) {
        val currentTh = if (editingDepth == 30) threshold30 else threshold60
        var minValText by remember { mutableStateOf(currentTh?.minMoisturePercent?.toString() ?: "28.0") }
        var maxValText by remember { mutableStateOf(currentTh?.maxMoisturePercent?.toString() ?: "42.0") }
        var reasonText by remember { mutableStateOf("") }
        var errorText by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showThresholdEditDialog = false },
            title = {
                Text(
                    text = "Ajustar Umbral ($editingDepth cm)",
                    fontWeight = FontWeight.Bold,
                    color = DarkText
                )
            },
            text = {
                Column {
                    Text(
                        text = "Configuración técnica para ${plot.name}. Toda modificación queda registrada en la bitácora de auditoría.",
                        fontSize = 12.sp,
                        color = MutedText
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = minValText,
                        onValueChange = { minValText = it },
                        label = { Text("Umbral Mínimo (%)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = maxValText,
                        onValueChange = { maxValText = it },
                        label = { Text("Umbral Máximo (%)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = reasonText,
                        onValueChange = { reasonText = it },
                        label = { Text("Motivo del cambio (requerido)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (errorText != null) {
                        Text(
                            text = errorText ?: "",
                            color = CriticalRed,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val minD = minValText.replace(',', '.').toDoubleOrNull()
                        val maxD = maxValText.replace(',', '.').toDoubleOrNull()
                        if (minD == null || maxD == null || minD !in 0.0..100.0 || maxD !in 0.0..100.0 || minD >= maxD) {
                            errorText = "Usa valores entre 0 y 100 %, con mínimo menor al máximo."
                            return@Button
                        }
                        if (reasonText.trim().isEmpty()) {
                            errorText = "Debe indicar el motivo del ajuste."
                            return@Button
                        }
                        viewModel.updateThreshold(
                            plotId = plot.id,
                            depthCm = editingDepth,
                            newMin = minD,
                            newMax = maxD,
                            reason = reasonText.trim()
                        )
                        showThresholdEditDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ForestGreen)
                ) {
                    Text("Guardar con Auditoría")
                }
            },
            dismissButton = {
                TextButton(onClick = { showThresholdEditDialog = false }) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
private fun DepthMoistureCard(
    depthCm: Int,
    reading: SensorReadingEntity?,
    threshold: IrrigationThresholdEntity?,
    sensor: SensorEntity?,
    canEditThreshold: Boolean,
    onEditThreshold: () -> Unit
) {
    val moisture = reading?.soilMoisturePercent ?: 30.0
    val minThreshold = threshold?.minMoisturePercent ?: 28.0
    val maxThreshold = threshold?.maxMoisturePercent ?: 42.0

    val isDisconnected = sensor?.status == "DISCONNECTED"
    val status = when {
        isDisconnected -> "DESCONECTADO"
        reading == null -> "SIN LECTURA"
        moisture < minThreshold - 4.0 -> "CRÍTICA"
        moisture < minThreshold -> "BAJA"
        moisture > maxThreshold -> "ALTA"
        else -> "NORMAL"
    }
    val isCritical = status == "CRÍTICA" || isDisconnected
    val isWarning = status == "BAJA" || status == "ALTA"
    val statusColor = when {
        isCritical -> CriticalRed
        isWarning -> WarningOrange
        reading == null -> MutedText
        else -> SuccessGreen
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = CardWhite),
        border = BorderStroke(
            1.dp,
            if (isCritical || isWarning) statusColor else BorderSubtle
        )
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(if (depthCm == 30) LeafGreen.copy(alpha = 0.15f) else ForestGreen.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${depthCm}",
                            fontWeight = FontWeight.Bold,
                            color = if (depthCm == 30) LeafGreen else ForestGreen,
                            fontSize = 13.sp
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = if (depthCm == 30) "Humedad superficial (30 cm)" else "Humedad profunda (60 cm)",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = DarkText
                        )
                        Text(
                            text = if (depthCm == 30) "Zona de absorción activa · Sensor: ${sensor?.id ?: "SE-TB-XX"}" else "Reserva de agua del suelo · Sensor: ${sensor?.id ?: "SE-TB-XX"}",
                            fontSize = 11.sp,
                            color = MutedText
                        )
                    }
                }

                // Status Pill
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = when {
                        isCritical -> CriticalLight
                        isWarning -> WarningLight
                        reading == null -> CardWhite
                        else -> SuccessLight
                    }
                ) {
                    Text(
                        text = status,
                        color = statusColor,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column {
                    Text(
                        text = if (reading != null) "${moisture}%" else "—",
                        fontSize = 36.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isWarning || isCritical) statusColor else DarkText
                    )
                    Text(
                        text = "Umbral objetivo: $minThreshold% - $maxThreshold%",
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedText
                    )
                }

                if (canEditThreshold) {
                    TextButton(onClick = onEditThreshold) {
                        Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(14.dp), tint = ForestGreen)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Ajustar umbral", fontSize = 12.sp, color = ForestGreen)
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            val timeStr = reading?.timestampEpochMs?.let {
                SimpleDateFormat("HH:mm:ss · dd/MM", Locale.getDefault()).format(Date(it))
            } ?: "Reciente"

            Text(
                text = "Última transmisión: $timeStr",
                style = MaterialTheme.typography.labelSmall,
                color = MutedText,
                fontSize = 10.sp
            )
        }
    }
}

@Composable
private fun ChartLegendItem(
    color: Color,
    label: String,
    isDashed: Boolean = false
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .width(16.dp)
                .height(3.dp)
                .background(color)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            fontSize = 11.sp,
            color = MutedText
        )
    }
}

