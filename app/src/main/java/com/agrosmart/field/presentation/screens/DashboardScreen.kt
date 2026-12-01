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
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.DeviceThermostat
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Opacity
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import com.agrosmart.field.data.local.entity.PlotEntity
import com.agrosmart.field.data.local.entity.SensorReadingEntity
import com.agrosmart.field.presentation.viewmodel.AgroSmartViewModel
import com.agrosmart.field.ui.components.ActionRecommendationCard
import com.agrosmart.field.ui.components.AgronomicDisclaimerCard
import com.agrosmart.field.ui.components.DemoBadge
import com.agrosmart.field.ui.components.MoistureBarMiniChart
import com.agrosmart.field.ui.components.StatCard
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
fun DashboardScreen(
    viewModel: AgroSmartViewModel,
    onNavigateToPlot: (String) -> Unit,
    onNavigateToAlerts: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onNavigateToSensors: () -> Unit = {}
) {
    val activeUser by viewModel.activeUser.collectAsState()
    val visiblePlots by viewModel.visiblePlots.collectAsState()
    val pendingAlerts by viewModel.pendingAlerts.collectAsState()
    val sensors by viewModel.sensors.collectAsState()
    val averageMoisture by viewModel.averageMoisture.collectAsState()
    val allReadings by viewModel.allReadings.collectAsState()

    val dateFormatted = rememberDateString()
    val activeSensorsCount = sensors.count { it.status == "ACTIVE" }

    // Sort plots: plots requiring attention (with pending alerts) appear first
    val sortedPlots = visiblePlots.sortedByDescending { plot ->
        pendingAlerts.any { it.plotId == plot.id }
    }

    val hasGeneralAlert = pendingAlerts.isNotEmpty()
    val latestGlobalReading = allReadings.maxByOrNull { it.timestampEpochMs }
    val lastUpdateStr = latestGlobalReading?.timestampEpochMs?.let {
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(it))
    } ?: "Reciente"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CreamBackground)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        // --- Top Bar: App Emblem, Demo Badge & Profile/Notification ---
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp, bottom = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(ForestGreen),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Spa,
                        contentDescription = "AgroSmart",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                DemoBadge()
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                // Bell with alert counter
                BadgedBox(
                    badge = {
                        if (pendingAlerts.isNotEmpty()) {
                            Badge(
                                containerColor = WarningOrange,
                                contentColor = Color.White
                            ) {
                                Text(pendingAlerts.size.toString())
                            }
                        }
                    }
                ) {
                    IconButton(onClick = onNavigateToAlerts) {
                        Icon(
                            imageVector = Icons.Default.Notifications,
                            contentDescription = "Alertas",
                            tint = DarkText
                        )
                    }
                }

                Spacer(modifier = Modifier.width(6.dp))

                // Profile Avatar button to settings
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(LeafGreen.copy(alpha = 0.2f))
                        .clickable(onClick = onNavigateToSettings),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = activeUser?.name?.take(2)?.uppercase() ?: "AS",
                        fontWeight = FontWeight.Bold,
                        color = ForestGreen,
                        fontSize = 13.sp
                    )
                }
            }
        }

        // --- Greeting & Date ---
        Text(
            text = "Buen día, ${activeUser?.name?.split(" ")?.getOrNull(1) ?: (activeUser?.name ?: "Productor")}",
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold,
            color = DarkText
        )
        Text(
            text = "$dateFormatted · Actualizado a las $lastUpdateStr",
            style = MaterialTheme.typography.bodyMedium,
            color = MutedText
        )

        Spacer(modifier = Modifier.height(18.dp))

        // --- Hero Card: Moisture Level & Weather Chips ---
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = CardWhite),
            border = BorderStroke(1.dp, BorderSubtle)
        ) {
            Column(
                modifier = Modifier.padding(20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(if (hasGeneralAlert) WarningOrange else LeafGreen)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Humedad Promedio del Suelo",
                            style = MaterialTheme.typography.labelLarge,
                            color = MutedText
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (hasGeneralAlert) WarningLight else SuccessLight
                    ) {
                        Text(
                            text = if (hasGeneralAlert) "REVISAR RIEGO" else "NIVEL NORMAL",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (hasGeneralAlert) WarningOrange else SuccessGreen,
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
                            text = "${averageMoisture}%",
                            style = MaterialTheme.typography.headlineLarge,
                            fontSize = 44.sp,
                            lineHeight = 48.sp,
                            fontWeight = FontWeight.Bold,
                            color = DarkText
                        )
                        Text(
                            text = "Estrato radicular 30 - 60 cm (Piloto Tambogrande)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MutedText
                        )
                    }

                    // Stepped mini-bars matching design
                    MoistureBarMiniChart(
                        values = listOf(0.45f, 0.60f, 0.52f, 0.85f, 0.72f, 0.95f),
                        modifier = Modifier
                            .width(110.dp)
                            .height(48.dp)
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Weather Context Chips (Tambogrande)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    WeatherContextChip(
                        icon = Icons.Default.DeviceThermostat,
                        value = "28.5°C",
                        label = "Temp."
                    )
                    WeatherContextChip(
                        icon = Icons.Default.Opacity,
                        value = "58%",
                        label = "HR amb."
                    )
                    WeatherContextChip(
                        icon = Icons.Default.Air,
                        value = "12 km/h",
                        label = "Viento"
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // --- Highlighted Action Recommendation Card ---
        if (pendingAlerts.isNotEmpty()) {
            val firstAlert = pendingAlerts.first()
            ActionRecommendationCard(
                title = "Atención requerida: ${firstAlert.plotName}",
                subtitle = "Suelo registra ${firstAlert.currentMoisturePercent}% a ${firstAlert.depthCm} cm (mínimo: ${firstAlert.thresholdPercent}%). Toca para revisar y registrar decisión.",
                icon = Icons.Default.WaterDrop,
                containerColor = CriticalRed,
                onClick = onNavigateToAlerts
            )
        } else {
            ActionRecommendationCard(
                title = "Humedad en rango adecuado",
                subtitle = "Todas las parcelas monitoreadas se encuentran dentro del nivel hídrico esperado.",
                icon = Icons.Default.CheckCircle,
                onClick = {}
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        // --- Quick Summary Stat Cards Grid ---
        Text(
            text = "Resumen Operativo",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = DarkText
        )

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            StatCard(
                title = "Mis parcelas",
                value = "${visiblePlots.size}",
                subtitle = if (activeUser?.role == "TECHNICIAN") "Piloto Completo" else "Asignadas",
                icon = Icons.Default.GridView,
                iconColor = ForestGreen,
                modifier = Modifier.weight(1f)
            )
            StatCard(
                title = "Alertas",
                value = "${pendingAlerts.size}",
                subtitle = if (pendingAlerts.isEmpty()) "Sin novedades" else "Por revisar",
                icon = Icons.Default.Notifications,
                iconColor = if (pendingAlerts.isEmpty()) LeafGreen else WarningOrange,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            StatCard(
                title = "Sensores",
                value = "$activeSensorsCount/${sensors.size}",
                subtitle = "En línea (30 y 60 cm)",
                icon = Icons.Default.Sensors,
                iconColor = LeafGreen,
                modifier = Modifier
                    .weight(1f)
                    .clickable { onNavigateToSensors() }
            )
            StatCard(
                title = "Laboratorio",
                value = "Pruebas",
                subtitle = "Simulador local",
                icon = Icons.Default.Science,
                iconColor = ForestGreen,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        // --- Plots List Section: "Mis parcelas" ---
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Mis parcelas",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = DarkText
            )
            Text(
                text = "${sortedPlots.size} en seguimiento",
                style = MaterialTheme.typography.labelSmall,
                color = MutedText
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        sortedPlots.forEach { plot ->
            val latestReading = allReadings.filter { it.plotId == plot.id }.maxByOrNull { it.timestampEpochMs }
            val hasAlert = pendingAlerts.any { it.plotId == plot.id }
            PlotCardItem(
                plot = plot,
                hasAlert = hasAlert,
                latestReading = latestReading,
                onClick = { onNavigateToPlot(plot.id) }
            )
            Spacer(modifier = Modifier.height(10.dp))
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Agronomic disclaimer card at footer
        AgronomicDisclaimerCard()

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun WeatherContextChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    value: String,
    label: String
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = CreamBackground,
        border = BorderStroke(1.dp, BorderSubtle)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = LeafGreen,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Column {
                Text(
                    text = value,
                    style = MaterialTheme.typography.labelLarge,
                    color = DarkText,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MutedText,
                    fontSize = 10.sp
                )
            }
        }
    }
}

@Composable
fun PlotCardItem(
    plot: PlotEntity,
    hasAlert: Boolean,
    latestReading: SensorReadingEntity? = null,
    onClick: () -> Unit
) {
    val moisture = latestReading?.soilMoisturePercent
    val timeFormatted = latestReading?.timestampEpochMs?.let {
        SimpleDateFormat("HH:mm · dd/MM", Locale.getDefault()).format(Date(it))
    } ?: "Reciente"

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = CardWhite),
        border = BorderStroke(
            width = if (hasAlert) 1.5.dp else 1.dp,
            color = if (hasAlert) WarningOrange else BorderSubtle
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(if (hasAlert) WarningLight else ForestGreen.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Spa,
                        contentDescription = null,
                        tint = if (hasAlert) WarningOrange else ForestGreen,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = plot.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = DarkText
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${if (plot.cropType == "MANGO_KENT") "Mango Kent" else "Mango Edward"} · ${plot.areaHectares} ha · ${if (plot.irrigationType == "DRIP") "Goteo" else "Gravedad"}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontSize = 12.sp,
                        color = MutedText
                    )
                    Text(
                        text = "Productor: ${plot.producerName} · $timeFormatted",
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 11.sp,
                        color = LeafGreen
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(horizontalAlignment = Alignment.End) {
                    if (moisture != null) {
                        Text(
                            text = "${moisture}%",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = if (hasAlert) WarningOrange else DarkText
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (hasAlert) WarningLight else SuccessLight
                    ) {
                        Text(
                            text = if (hasAlert) "BAJA" else "NORMAL",
                            color = if (hasAlert) WarningOrange else SuccessGreen,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = "Ver detalle",
                    tint = MutedText
                )
            }
        }
    }
}

@Composable
private fun rememberDateString(): String {
    return SimpleDateFormat("EEEE, dd 'de' MMMM", Locale("es", "ES")).format(Date())
        .replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale("es", "ES")) else it.toString() }
}
