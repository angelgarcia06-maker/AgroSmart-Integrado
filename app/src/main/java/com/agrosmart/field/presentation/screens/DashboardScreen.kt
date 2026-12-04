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
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.Warning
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
import com.agrosmart.field.data.local.entity.AlertLifecycleStatus
import com.agrosmart.field.data.local.entity.IrrigationAlertEntity
import com.agrosmart.field.data.local.entity.IrrigationThresholdEntity
import com.agrosmart.field.data.local.entity.PlotEntity
import com.agrosmart.field.data.local.entity.SensorReadingEntity
import com.agrosmart.field.presentation.viewmodel.AgroSmartViewModel
import com.agrosmart.field.ui.ResponsiveContainer
import com.agrosmart.field.ui.adaptiveColumns
import com.agrosmart.field.ui.components.ActionRecommendationCard
import com.agrosmart.field.ui.components.AgronomicDisclaimerCard
import com.agrosmart.field.ui.components.DemoBadge
import com.agrosmart.field.ui.components.MoistureBarMiniChart
import com.agrosmart.field.ui.components.StatCard
import com.agrosmart.field.ui.theme.CriticalRed
import com.agrosmart.field.ui.theme.SuccessGreen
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
    onNavigateToSensors: () -> Unit = {},
    onNavigateToTools: () -> Unit = {},
    onNavigateToDevices: () -> Unit = {}
) {
    val activeUser by viewModel.activeUser.collectAsState()
    val visiblePlots by viewModel.visiblePlots.collectAsState()
    val pendingAlerts by viewModel.pendingAlerts.collectAsState()
    val sensors by viewModel.sensors.collectAsState()
    val averageMoisture by viewModel.averageMoisture.collectAsState()
    val allReadings by viewModel.allReadings.collectAsState()
    val thresholds by viewModel.allThresholds.collectAsState()
    val isSimulatorActive by viewModel.isSimulatorActive.collectAsState()

    val dateFormatted = rememberDateString()
    val activeSensorsCount = sensors.count { it.status == "ACTIVE" }
    val activeAlertStates = pendingAlerts.filter { AlertLifecycleStatus.isActive(it.status) }
    val priorityAlerts = activeAlertStates.sortedWith(
        compareByDescending<IrrigationAlertEntity> { it.severity == "CRITICAL" }
            .thenByDescending { it.createdEpochMs }
    )

    val sortedPlots = visiblePlots.sortedWith(
        compareByDescending<PlotEntity> { plot -> activeAlertStates.any { it.plotId == plot.id } }
            .thenBy { it.id }
    )

    val latestGlobalReading = allReadings.maxByOrNull { it.timestampEpochMs }
    val lastUpdateStr = latestGlobalReading?.timestampEpochMs?.let {
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(it))
    } ?: "sin lecturas"

    val miniValues = allReadings
        .filter { reading -> reading.plotId in visiblePlots.map { it.id }.toSet() && reading.soilMoisturePercent in 0.0..100.0 }
        .sortedBy { it.timestampEpochMs }
        .takeLast(8)
        .map { (it.soilMoisturePercent / 100.0).toFloat() }

    ResponsiveContainer {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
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
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Spa, contentDescription = "AgroSmart", tint = Color.White, modifier = Modifier.size(20.dp))
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    DemoBadge()
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    BadgedBox(
                        badge = {
                            if (activeAlertStates.isNotEmpty()) {
                                Badge(containerColor = WarningOrange, contentColor = Color.White) {
                                    Text(activeAlertStates.size.toString())
                                }
                            }
                        }
                    ) {
                        IconButton(onClick = onNavigateToAlerts) {
                            Icon(Icons.Default.Notifications, contentDescription = "Alertas", tint = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.2f))
                            .clickable(onClick = onNavigateToSettings),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = activeUser?.name?.take(2)?.uppercase() ?: "AS",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            fontSize = 13.sp
                        )
                    }
                }
            }

            Text(
                text = "Buen día, ${activeUser?.name?.split(" ")?.getOrNull(1) ?: (activeUser?.name ?: "Productor")}",
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "$dateFormatted · Última lectura: $lastUpdateStr",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Prioridades: primero las alertas activas, nunca datos supuestos.
            PriorityCard(
                alerts = priorityAlerts,
                onOpenAlerts = onNavigateToAlerts,
                onOpenPlot = onNavigateToPlot
            )

            Spacer(modifier = Modifier.height(16.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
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
                                    .background(if (activeAlertStates.isNotEmpty()) WarningOrange else MaterialTheme.colorScheme.secondary)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Humedad promedio del suelo",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (activeAlertStates.isNotEmpty()) WarningOrange.copy(alpha = 0.15f) else SuccessGreen.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = if (activeAlertStates.isNotEmpty()) "REVISAR RIEGO" else "SEGUIMIENTO",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (activeAlertStates.isNotEmpty()) WarningOrange else SuccessGreen,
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
                                text = averageMoisture?.let { "$it%" } ?: "Sin datos",
                                style = MaterialTheme.typography.headlineLarge,
                                fontSize = if (averageMoisture == null) 28.sp else 44.sp,
                                lineHeight = 48.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Promedio de últimas lecturas válidas por profundidad",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (miniValues.isNotEmpty()) {
                            MoistureBarMiniChart(
                                values = miniValues,
                                barColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f),
                                modifier = Modifier.width(110.dp).height(48.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        InfoChip("Lecturas", "${allReadings.size}", Modifier.weight(1f))
                        InfoChip("Sensores", "$activeSensorsCount/${sensors.size}", Modifier.weight(1f))
                        InfoChip("Fuente", latestGlobalReading?.source?.replace('_', ' ') ?: "Sin dato", Modifier.weight(1f))
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (priorityAlerts.isNotEmpty()) {
                val firstAlert = priorityAlerts.first()
                ActionRecommendationCard(
                    title = "Atender: ${firstAlert.plotName}",
                    subtitle = "Humedad ${firstAlert.currentMoisturePercent}% a ${firstAlert.depthCm} cm · mínimo ${firstAlert.thresholdPercent}%. Toca para revisar y registrar la decisión.",
                    icon = Icons.Default.WaterDrop,
                    containerColor = if (firstAlert.severity == "CRITICAL") CriticalRed else WarningOrange,
                    onClick = onNavigateToAlerts
                )
            } else {
                ActionRecommendationCard(
                    title = "Sin alertas activas",
                    subtitle = "No hay lecturas válidas actualmente bajo el umbral configurado. El estado se actualiza con la telemetría.",
                    icon = Icons.Default.CheckCircle,
                    onClick = {}
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = "Accesos rápidos",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(10.dp))

            val quickColumns = adaptiveColumns(compact = 2, medium = 4, expanded = 4)
            val quickActions = listOf(
                QuickAction("Parcelas", Icons.Default.GridView) { sortedPlots.firstOrNull()?.let { onNavigateToPlot(it.id) } },
                QuickAction("Herramientas", Icons.Default.Build, onNavigateToTools),
                QuickAction("Dispositivos", Icons.Default.Devices, onNavigateToDevices),
                QuickAction("Sensores", Icons.Default.Sensors, onNavigateToSensors)
            )
            quickActions.chunked(quickColumns).forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    rowItems.forEach { action ->
                        QuickActionCard(action, Modifier.weight(1f))
                    }
                    repeat(quickColumns - rowItems.size) { Spacer(Modifier.weight(1f)) }
                }
                Spacer(modifier = Modifier.height(10.dp))
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Resumen operativo",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(10.dp))

            val statColumns = adaptiveColumns(compact = 2, medium = 4, expanded = 4)
            val statCards = listOf<@Composable (Modifier) -> Unit>(
                { modifier -> StatCard("Mis parcelas", "${visiblePlots.size}", if (activeUser?.role == "TECHNICIAN") "Piloto completo" else "Asignadas", Icons.Default.GridView, MaterialTheme.colorScheme.primary, modifier) },
                { modifier -> StatCard("Alertas activas", "${activeAlertStates.size}", if (activeAlertStates.isEmpty()) "Sin novedades" else "Por atender", Icons.Default.Notifications, if (activeAlertStates.isEmpty()) MaterialTheme.colorScheme.secondary else WarningOrange, modifier) },
                { modifier -> StatCard("Sensores", "$activeSensorsCount/${sensors.size}", "En línea", Icons.Default.Sensors, MaterialTheme.colorScheme.secondary, modifier) },
                { modifier -> StatCard("Simulador", if (isSimulatorActive) "Activo" else "Inactivo", "Telemetría local", Icons.Default.Science, MaterialTheme.colorScheme.primary, modifier) }
            )
            statCards.chunked(statColumns).forEach { rowCards ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    rowCards.forEach { card -> card(Modifier.weight(1f)) }
                    repeat(statColumns - rowCards.size) { Spacer(Modifier.weight(1f)) }
                }
                Spacer(modifier = Modifier.height(10.dp))
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Mis parcelas",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${sortedPlots.size} en seguimiento",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            sortedPlots.forEach { plot ->
                val latestReading = allReadings
                    .filter { it.plotId == plot.id && it.soilMoisturePercent in 0.0..100.0 }
                    .maxByOrNull { it.timestampEpochMs }
                val hasAlert = activeAlertStates.any { it.plotId == plot.id }
                PlotCardItem(
                    plot = plot,
                    hasAlert = hasAlert,
                    latestReading = latestReading,
                    threshold = thresholds.firstOrNull { it.plotId == plot.id && it.depthCm == latestReading?.depthCm },
                    onClick = { onNavigateToPlot(plot.id) }
                )
                Spacer(modifier = Modifier.height(10.dp))
            }

            Spacer(modifier = Modifier.height(12.dp))
            AgronomicDisclaimerCard()
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun PriorityCard(
    alerts: List<IrrigationAlertEntity>,
    onOpenAlerts: () -> Unit,
    onOpenPlot: (String) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (alerts.isEmpty()) MaterialTheme.colorScheme.surface
            else WarningOrange.copy(alpha = 0.10f)
        ),
        border = BorderStroke(1.dp, if (alerts.isEmpty()) MaterialTheme.colorScheme.outline else WarningOrange.copy(alpha = 0.5f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (alerts.isEmpty()) Icons.Default.CheckCircle else Icons.Default.Warning,
                        contentDescription = null,
                        tint = if (alerts.isEmpty()) SuccessGreen else WarningOrange,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (alerts.isEmpty()) "Prioridades del día" else "Prioridades: ${alerts.size} alerta(s)",
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                if (alerts.isNotEmpty()) {
                    Text(
                        text = "Ver todas",
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp,
                        modifier = Modifier.clickable(onClick = onOpenAlerts)
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            if (alerts.isEmpty()) {
                Text(
                    text = "No hay alertas activas. Las parcelas sin lectura se muestran como “sin dato”, no como normales.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                alerts.take(3).forEach { alert ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onOpenPlot(alert.plotId) }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(if (alert.severity == "CRITICAL") CriticalRed else WarningOrange)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${alert.plotName} · ${alert.depthCm} cm",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${alert.currentMoisturePercent}% · mínimo ${alert.thresholdPercent}% · ${alert.status}",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun InfoChip(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.background,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Text(label, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            Text(value, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
        }
    }
}

private data class QuickAction(val label: String, val icon: androidx.compose.ui.graphics.vector.ImageVector, val onClick: () -> Unit)

@Composable
private fun QuickActionCard(action: QuickAction, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = action.onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(action.icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
            Spacer(modifier = Modifier.height(6.dp))
            Text(action.label, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
        }
    }
}

@Composable
fun PlotCardItem(
    plot: PlotEntity,
    hasAlert: Boolean,
    latestReading: SensorReadingEntity? = null,
    threshold: IrrigationThresholdEntity? = null,
    onClick: () -> Unit
) {
    val moisture = latestReading?.soilMoisturePercent?.takeIf { it in 0.0..100.0 }
    val timeFormatted = latestReading?.timestampEpochMs?.let {
        SimpleDateFormat("HH:mm · dd/MM", Locale.getDefault()).format(Date(it))
    } ?: "sin lectura"

    val stateLabel = when {
        hasAlert -> "REVISAR"
        moisture == null -> "SIN DATO"
        threshold != null && moisture < threshold.minMoisturePercent -> "BAJA"
        threshold != null && moisture > threshold.maxMoisturePercent -> "ALTA"
        threshold == null -> "SIN UMBRAL"
        else -> "NORMAL"
    }
    val stateColor = when (stateLabel) {
        "REVISAR", "BAJA", "ALTA" -> WarningOrange
        "NORMAL" -> SuccessGreen
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = if (hasAlert) 1.5.dp else 1.dp,
            color = if (hasAlert) WarningOrange else MaterialTheme.colorScheme.outline
        )
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(if (hasAlert) WarningOrange.copy(alpha = 0.15f) else MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Spa, contentDescription = null, tint = if (hasAlert) WarningOrange else MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column {
                    Text(plot.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${if (plot.cropType == "MANGO_KENT") "Mango Kent" else "Mango Edward"} · ${plot.areaHectares} ha · ${if (plot.irrigationType == "DRIP") "Goteo" else "Gravedad"}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Productor: ${plot.producerName} · $timeFormatted",
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = moisture?.let { "${(it * 10).toInt() / 10.0}%" } ?: "—",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = if (hasAlert) WarningOrange else MaterialTheme.colorScheme.onSurface
                    )
                    Surface(shape = RoundedCornerShape(8.dp), color = stateColor.copy(alpha = 0.14f)) {
                        Text(
                            text = stateLabel,
                            color = stateColor,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(6.dp))
                Icon(Icons.Default.ChevronRight, contentDescription = "Ver detalle", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun rememberDateString(): String {
    return SimpleDateFormat("EEEE, dd 'de' MMMM", Locale("es", "ES")).format(Date())
        .replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale("es", "ES")) else it.toString() }
}
