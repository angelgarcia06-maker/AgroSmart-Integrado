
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.agrosmart.field.presentation.viewmodel.AgroSmartViewModel
import com.agrosmart.field.ui.components.AgronomicDisclaimerCard
import com.agrosmart.field.ui.components.DemoBadge
import com.agrosmart.field.ui.components.MetricGauge
import com.agrosmart.field.ui.components.SimpleBarChart
import com.agrosmart.field.ui.theme.BorderSubtle
import com.agrosmart.field.ui.theme.CardWhite
import com.agrosmart.field.ui.theme.CreamBackground
import com.agrosmart.field.ui.theme.DarkText
import com.agrosmart.field.ui.theme.ForestGreen
import com.agrosmart.field.ui.theme.LeafGreen
import com.agrosmart.field.ui.theme.MutedText
import com.agrosmart.field.ui.theme.OliveGreen
import com.agrosmart.field.ui.theme.SuccessGreen
import com.agrosmart.field.ui.theme.WarningLight
import com.agrosmart.field.ui.theme.WarningOrange
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportsScreen(
    viewModel: AgroSmartViewModel
) {
    val allAlerts by viewModel.allAlerts.collectAsState()
    val adherence by viewModel.adherencePercentage.collectAsState()
    val availability by viewModel.telemetryAvailability.collectAsState()
    val waterUsages by viewModel.waterUsages.collectAsState()
    val fruitDiscards by viewModel.fruitDiscards.collectAsState()
    val visiblePlots by viewModel.visiblePlots.collectAsState()

    var showAddWaterDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(CreamBackground)
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Reportes e Indicadores",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = DarkText
                )
                DemoBadge()
            }

            Text(
                text = "Metas del proyecto y seguimiento de adherencia en el piloto de Tambogrande.",
                style = MaterialTheme.typography.bodyMedium,
                color = MutedText
            )

            Spacer(modifier = Modifier.height(6.dp))

            // Goals Notice Card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = ForestGreen.copy(alpha = 0.08f),
                border = BorderStroke(1.dp, ForestGreen.copy(alpha = 0.2f))
            ) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.Top) {
                    Icon(Icons.Default.Info, contentDescription = null, tint = ForestGreen, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Aviso metodológico: Las metas indicadas (70% adherencia, 95% telemetría, 15% ahorro hídrico, 10% menor descarte) corresponden a objetivos propuestos del proyecto, no a resultados definitivos.",
                        fontSize = 11.sp,
                        color = ForestGreen,
                        lineHeight = 15.sp
                    )
                }
            }
        }

        // --- 1. Key Metrics Gauges (Adherence & Telemetry Availability) ---
        item {
            Text(
                text = "Indicadores de Rendimiento del Piloto",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = DarkText
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Adherence Gauge Card
                Card(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = CardWhite),
                    border = BorderStroke(1.dp, BorderSubtle)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("Adherencia < 24h", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = DarkText)
                        Text("Meta propuesta: ≥ 70%", fontSize = 11.sp, color = MutedText)
                        Spacer(modifier = Modifier.height(10.dp))
                        Box(contentAlignment = Alignment.Center) {
                            MetricGauge(
                                currentValue = adherence,
                                targetValue = 70.0,
                                label = "Adherencia",
                                color = if (adherence >= 70.0) SuccessGreen else WarningOrange,
                                modifier = Modifier.size(90.dp)
                            )
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("${adherence}%", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = DarkText)
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Alertas atendidas a tiempo sobre el total",
                            fontSize = 10.sp,
                            color = MutedText,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                }

                // Telemetry Availability Gauge Card
                Card(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = CardWhite),
                    border = BorderStroke(1.dp, BorderSubtle)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("Telemetría", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = DarkText)
                        Text("Meta propuesta: ≥ 95%", fontSize = 11.sp, color = MutedText)
                        Spacer(modifier = Modifier.height(10.dp))
                        Box(contentAlignment = Alignment.Center) {
                            MetricGauge(
                                currentValue = availability,
                                targetValue = 95.0,
                                label = "Telemetría",
                                color = if (availability >= 95.0) LeafGreen else WarningOrange,
                                modifier = Modifier.size(90.dp)
                            )
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("${availability}%", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = DarkText)
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Lecturas recibidas sobre esperadas",
                            fontSize = 10.sp,
                            color = MutedText,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                }
            }
        }

        // --- 2. Water Consumption Section (m3/ha) ---
        item {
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
                        Column {
                            Text(
                                text = "Consumo de Agua (m³/ha)",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = DarkText
                            )
                            Text(
                                text = "Meta de reducción proyectada: 15%",
                                fontSize = 11.sp,
                                color = MutedText
                            )
                        }

                        Button(
                            onClick = { showAddWaterDialog = true },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = ForestGreen),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Registrar", fontSize = 11.sp)
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    val chartItems = waterUsages.takeLast(6).map {
                        val dStr = SimpleDateFormat("dd/MM", Locale.getDefault()).format(Date(it.dateEpochMs))
                        Pair(dStr, it.m3PerHectare)
                    }

                    SimpleBarChart(
                        items = chartItems,
                        targetVal = 400.0,
                        barColor = LeafGreen
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // Historical Baseline Comparison
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = CreamBackground,
                        border = BorderStroke(1.dp, BorderSubtle),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Info, contentDescription = null, tint = MutedText, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Comparación de línea base: Datos insuficientes para comparación con línea base histórica previa. Se requiere completar la campaña 2026/2027.",
                                fontSize = 11.sp,
                                color = MutedText,
                                lineHeight = 14.sp
                            )
                        }
                    }
                }
            }
        }

        // --- 3. Fruit Discard Exploratory Indicator ---
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = CardWhite),
                border = BorderStroke(1.dp, BorderSubtle)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Descarte de Fruta (Indicador Exploratorio)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = DarkText
                    )
                    Text(
                        text = "Seguimiento por estrés hídrico o rajado de fruto · Meta: Reducción 10%",
                        fontSize = 11.sp,
                        color = MutedText
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    if (fruitDiscards.isEmpty()) {
                        Text("No hay registros exploratorios ingresados.", fontSize = 12.sp, color = MutedText)
                    } else {
                        fruitDiscards.forEach { disc ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${disc.plotId} · ${if (disc.reason == "WATER_STRESS") "Estrés hídrico" else "Rajado"}",
                                    fontSize = 12.sp,
                                    color = DarkText
                                )
                                Text(
                                    text = "${disc.discardPercent}% de descarte",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = WarningOrange
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            AgronomicDisclaimerCard()
            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    // --- Water Record Entry Modal ---
    if (showAddWaterDialog) {
        var selectedPlotId by remember { mutableStateOf(visiblePlots.firstOrNull()?.id ?: "P-01") }
        var volumeText by remember { mutableStateOf("") }
        var hectaresText by remember {
            mutableStateOf(visiblePlots.firstOrNull()?.areaHectares?.toString() ?: "4.5")
        }
        var notesText by remember { mutableStateOf("") }
        var errorMessage by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showAddWaterDialog = false },
            title = {
                Text("Registrar Consumo de Agua", fontWeight = FontWeight.Bold, color = DarkText)
            },
            text = {
                Column {
                    Text(
                        text = "Ingrese los datos de lámina o volumen de riego para el cálculo de m³/ha.",
                        fontSize = 12.sp,
                        color = MutedText
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    // Plot selector simple
                    Text("Parcela:", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = DarkText)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        visiblePlots.take(4).forEach { p ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (selectedPlotId == p.id) ForestGreen else CreamBackground,
                                border = BorderStroke(1.dp, BorderSubtle),
                                modifier = Modifier.clickable {
                                    selectedPlotId = p.id
                                    hectaresText = p.areaHectares.toString()
                                }
                            ) {
                                Text(
                                    text = p.id,
                                    color = if (selectedPlotId == p.id) Color.White else DarkText,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = volumeText,
                        onValueChange = { volumeText = it },
                        label = { Text("Volumen aplicado (m³)") },
                        placeholder = { Text("Ej. 1850") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = hectaresText,
                        onValueChange = { hectaresText = it },
                        label = { Text("Superficie regada (ha)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = notesText,
                        onValueChange = { notesText = it },
                        label = { Text("Observaciones / Turno de riego") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (errorMessage != null) {
                        Text(errorMessage ?: "", color = Color.Red, fontSize = 11.sp, modifier = Modifier.padding(top = 4.dp))
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val vol = volumeText.toDoubleOrNull()
                        val ha = hectaresText.toDoubleOrNull()
                        if (vol == null || ha == null || vol <= 0 || ha <= 0) {
                            errorMessage = "Ingrese valores numéricos positivos."
                            return@Button
                        }
                        viewModel.addWaterUsageRecord(
                            plotId = selectedPlotId,
                            volumeM3 = vol,
                            areaHectares = ha,
                            notes = notesText.trim().ifEmpty { "Registro manual demostrativo" }
                        )
                        showAddWaterDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ForestGreen)
                ) {
                    Text("Guardar Registro")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddWaterDialog = false }) {
                    Text("Cancelar")
                }
            }
        )
    }
}
