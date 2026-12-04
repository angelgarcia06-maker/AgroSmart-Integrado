package com.agrosmart.field.presentation.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CellTower
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.SensorsOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.agrosmart.field.data.local.entity.ConnectivityIncidentEntity
import com.agrosmart.field.data.local.entity.SensorEntity
import com.agrosmart.field.presentation.viewmodel.AgroSmartViewModel
import com.agrosmart.field.ui.components.AgronomicDisclaimerCard
import com.agrosmart.field.ui.components.DemoBadge
import com.agrosmart.field.ui.theme.CriticalRed
import com.agrosmart.field.ui.theme.SuccessGreen
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SensorsScreen(
    viewModel: AgroSmartViewModel
) {
    val sensors by viewModel.sensors.collectAsState()
    val allPlots by viewModel.allPlots.collectAsState()
    val incidents by viewModel.connectivityIncidents.collectAsState()

    val activeCount = sensors.count { it.status == "ACTIVE" }
    val totalExpected = sensors.sumOf { it.expectedReadingsCount }
    val totalReceived = sensors.sumOf { it.receivedReadingsCount }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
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
                    text = "Sensores Demostrativos",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                DemoBadge()
            }

            Text(
                text = "Telemetría simulada a 30 y 60 cm en 5 parcelas del piloto Tambogrande.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Prominent disclaimer banner
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Sensores demostrativos: Datos simulados para la evaluación técnica del MVP. No se utilizan sensores físicos en campo.",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.primary,
                        lineHeight = 15.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Summary Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Activos", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                        Text("$activeCount / ${sensors.size}", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = MaterialTheme.colorScheme.onSurface)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Disponibilidad", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                        val avail = if (totalExpected == 0) 100.0 else (totalReceived.toDouble() / totalExpected.toDouble() * 100.0)
                        Text("${(avail * 10).toInt() / 10.0}%", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = MaterialTheme.colorScheme.secondary)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Incidentes", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                        Text("${incidents.size}", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = if (incidents.isEmpty()) MaterialTheme.colorScheme.onSurface else CriticalRed)
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Sensores Instalados en Campo",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        items(sensors, key = { it.id }) { sensor ->
            val plot = allPlots.firstOrNull { it.id == sensor.plotId }
            SensorItemCard(
                sensor = sensor,
                plotName = plot?.name ?: sensor.plotId,
                onToggleConnection = {
                    if (sensor.status == "ACTIVE") {
                        viewModel.simulateSensorDisconnect(sensor.id, sensor.plotId)
                    } else {
                        viewModel.restoreSensorConnection(sensor.id, sensor.plotId)
                    }
                }
            )
        }

        // Connectivity Incidents Section
        if (incidents.isNotEmpty()) {
            item {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Registro de Incidentes de Conectividad",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            items(incidents, key = { it.id }) { incident ->
                IncidentItemCard(incident = incident)
            }
        }

        item {
            Spacer(modifier = Modifier.height(8.dp))
            AgronomicDisclaimerCard()
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun SensorItemCard(
    sensor: SensorEntity,
    plotName: String,
    onToggleConnection: () -> Unit
) {
    val isDisconnected = sensor.status == "DISCONNECTED"
    val timeFormatted = SimpleDateFormat("HH:mm:ss · dd/MM", Locale.getDefault()).format(Date(sensor.lastTransmissionEpochMs))

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, if (isDisconnected) CriticalRed else MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(if (isDisconnected) CriticalRed.copy(alpha = 0.14f) else MaterialTheme.colorScheme.secondary.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isDisconnected) Icons.Default.SensorsOff else Icons.Default.Sensors,
                            contentDescription = null,
                            tint = if (isDisconnected) CriticalRed else MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Column {
                        Text(
                            text = "${sensor.id} (${sensor.depthCm} cm)",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = plotName,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (isDisconnected) CriticalRed.copy(alpha = 0.14f) else SuccessGreen.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = if (isDisconnected) "DESCONECTADO" else "EN LÍNEA",
                        color = if (isDisconnected) CriticalRed else SuccessGreen,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            val isRecent = (System.currentTimeMillis() - sensor.lastTransmissionEpochMs) < (60 * 60 * 1000L)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Última transmisión: $timeFormatted",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isRecent) "(Reciente)" else "(Retrasada)",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isRecent) MaterialTheme.colorScheme.secondary else CriticalRed
                        )
                    }
                    Text(
                        text = "Paquetes: ${sensor.receivedReadingsCount} de ${sensor.expectedReadingsCount} esperados",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                OutlinedButton(
                    onClick = onToggleConnection,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = if (isDisconnected) SuccessGreen else CriticalRed
                    )
                ) {
                    Icon(
                        imageVector = if (isDisconnected) Icons.Default.Wifi else Icons.Default.WifiOff,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (isDisconnected) "Reconectar" else "Simular caída", fontSize = 11.sp)
                }
            }
        }
    }
}

@Composable
private fun IncidentItemCard(
    incident: ConnectivityIncidentEntity
) {
    val startedStr = SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()).format(Date(incident.startedEpochMs))
    val resolvedStr = incident.resolvedEpochMs?.let {
        SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()).format(Date(it))
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = if (incident.isResolved) MaterialTheme.colorScheme.surface else CriticalRed.copy(alpha = 0.14f).copy(alpha = 0.5f)),
        border = BorderStroke(1.dp, if (incident.isResolved) MaterialTheme.colorScheme.outline else CriticalRed.copy(alpha = 0.4f))
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Sensor: ${incident.sensorId}",
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = if (incident.isResolved) "Resuelto ($resolvedStr)" else "Activo (desde $startedStr)",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 11.sp,
                    color = if (incident.isResolved) SuccessGreen else CriticalRed
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = incident.incidentDetails,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}