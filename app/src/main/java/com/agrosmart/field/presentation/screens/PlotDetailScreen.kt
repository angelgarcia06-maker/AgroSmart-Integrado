package com.agrosmart.field.presentation.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.location.LocationManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.SensorsOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.agrosmart.field.data.local.entity.IrrigationThresholdEntity
import com.agrosmart.field.data.local.entity.PlotEntity
import com.agrosmart.field.data.local.entity.SensorEntity
import com.agrosmart.field.data.local.entity.SensorReadingEntity
import com.agrosmart.field.presentation.viewmodel.AgroSmartViewModel
import com.agrosmart.field.simulation.WokwiTelemetrySource
import com.agrosmart.field.ui.ResponsiveContainer
import com.agrosmart.field.ui.components.AgronomicDisclaimerCard
import com.agrosmart.field.ui.components.DemoBadge
import com.agrosmart.field.ui.components.HistoricalMoistureLineChart
import com.agrosmart.field.ui.components.SoilProfileChart
import com.agrosmart.field.ui.isCompactWidth
import com.agrosmart.field.ui.theme.CriticalRed
import com.agrosmart.field.ui.theme.SuccessGreen
import com.agrosmart.field.ui.theme.WarningOrange
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class HistoryRange(val label: String, val hours: Long?) {
    H24("24 h", 24),
    D7("7 días", 24 * 7),
    D30("30 días", 24 * 30),
    D90("90 días", 24 * 90),
    ALL("Todo", null);

    fun fromEpochMs(now: Long): Long = hours?.let { now - it * 3600_000L } ?: 0L
}

@Composable
fun PlotDetailScreen(
    plotId: String,
    viewModel: AgroSmartViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToAlerts: () -> Unit = {}
) {
    val context = LocalContext.current
    val isWokwiActive by viewModel.isWokwiActive.collectAsState()
    val wokwiStatus by viewModel.wokwiStatus.collectAsState()
    val wokwiPlotId by viewModel.wokwiPlotId.collectAsState()
    val usingWokwi = isWokwiActive && plotId == wokwiPlotId
    val activeUser by viewModel.activeUser.collectAsState()
    val plotState by viewModel.getPlotFlow(plotId).collectAsState(initial = null)
    val sensorsState by viewModel.sensors.collectAsState()
    val pendingAlerts by viewModel.pendingAlerts.collectAsState()
    val thresholdsState by viewModel.getThresholdsForPlot(plotId).collectAsState(initial = emptyList())

    var historyRange by remember { mutableStateOf(HistoryRange.D7) }
    val fromEpochMs = remember(historyRange) { historyRange.fromEpochMs(System.currentTimeMillis()) }
    val toEpochMs = remember { System.currentTimeMillis() + 60_000L }
    val readings30State by remember(plotId, historyRange) {
        viewModel.getReadingsInRange(plotId, 30, fromEpochMs, toEpochMs)
    }.collectAsState(initial = emptyList())
    val readings60State by remember(plotId, historyRange) {
        viewModel.getReadingsInRange(plotId, 60, fromEpochMs, toEpochMs)
    }.collectAsState(initial = emptyList())

    // Los valores actuales se consultan aparte del rango histórico: un rango
    // vacío no debe ocultar la última lectura válida disponible.
    val latest30State by remember(plotId) { viewModel.getLatestReading(plotId, 30) }
        .collectAsState(initial = null)
    val latest60State by remember(plotId) { viewModel.getLatestReading(plotId, 60) }
        .collectAsState(initial = null)

    val latest30 = latest30State?.takeIf { it.soilMoisturePercent in 0.0..100.0 }
    val latest60 = latest60State?.takeIf { it.soilMoisturePercent in 0.0..100.0 }
    val plotSensors = sensorsState.filter { it.plotId == plotId }
    val sensor30 = plotSensors.firstOrNull { it.depthCm == 30 }
    val sensor60 = plotSensors.firstOrNull { it.depthCm == 60 }
    val threshold30 = thresholdsState.firstOrNull { it.depthCm == 30 }
    val threshold60 = thresholdsState.firstOrNull { it.depthCm == 60 }

    var showThresholdEditDialog by remember { mutableStateOf(false) }
    var editingDepth by remember { mutableIntStateOf(30) }
    var showManualLocationDialog by remember { mutableStateOf(false) }
    var locationFeedback by remember { mutableStateOf<String?>(null) }

    fun captureLastKnownLocation() {
        val manager = context.getSystemService(android.content.Context.LOCATION_SERVICE) as? LocationManager
        if (manager == null) {
            locationFeedback = "El dispositivo no expone servicios de ubicación."
            return
        }
        val providers = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER, LocationManager.PASSIVE_PROVIDER)
        val location = providers
            .mapNotNull { provider -> runCatching { manager.getLastKnownLocation(provider) }.getOrNull() }
            .maxByOrNull { it.time }
        if (location == null) {
            locationFeedback = "No hay una ubicación reciente disponible. Activa el GPS o ingresa coordenadas manualmente."
            return
        }
        viewModel.updatePlotLocation(plotId, location.latitude, location.longitude, "GPS_DISPOSITIVO") { ok ->
            locationFeedback = if (ok) "Ubicación GPS registrada." else "No se pudo guardar la ubicación."
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) captureLastKnownLocation()
        else locationFeedback = "Permiso de ubicación denegado. Puedes ingresar coordenadas manualmente."
    }

    val plot = plotState ?: return Box(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center
    ) { Text("Cargando parcela…") }

    ResponsiveContainer {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = onNavigateBack) {
                    Icon(Icons.Default.ArrowBack, contentDescription = "Volver", tint = MaterialTheme.colorScheme.onSurface)
                }
                DemoBadge()
            }

            Text(plot.name, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
            Text(
                text = "${plot.sector} · ${if (plot.cropType == "MANGO_KENT") "Mango Kent" else "Mango Edward"} · ${plot.areaHectares} ha · ${if (plot.irrigationType == "DRIP") "Goteo" else "Gravedad"}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Productor asignado: ${plot.producerName}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.secondary,
                fontWeight = FontWeight.SemiBold
            )

            val plotAlerts = pendingAlerts.filter { it.plotId == plot.id }
            if (plotAlerts.isNotEmpty()) {
                Spacer(modifier = Modifier.height(14.dp))
                Card(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable(onClick = onNavigateToAlerts),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = WarningOrange.copy(alpha = 0.15f)),
                    border = BorderStroke(1.dp, WarningOrange)
                ) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Warning, contentDescription = null, tint = WarningOrange, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text("Alerta de riego activa en esta parcela", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = WarningOrange)
                            Text("Toca para revisar y registrar la decisión.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))
            Text("Monitoreo de humedad de suelo", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

            Spacer(modifier = Modifier.height(10.dp))

            val compact = isCompactWidth()
            if (compact) {
                DepthMoistureCard(
                    depthCm = 30,
                    reading = latest30,
                    threshold = threshold30,
                    sensor = sensor30,
                    canEditThreshold = activeUser?.role == "TECHNICIAN",
                    onEditThreshold = { editingDepth = 30; showThresholdEditDialog = true }
                )
                Spacer(modifier = Modifier.height(12.dp))
                DepthMoistureCard(
                    depthCm = 60,
                    reading = latest60,
                    threshold = threshold60,
                    sensor = sensor60,
                    canEditThreshold = activeUser?.role == "TECHNICIAN",
                    onEditThreshold = { editingDepth = 60; showThresholdEditDialog = true }
                )
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    DepthMoistureCard(
                        depthCm = 30,
                        reading = latest30,
                        threshold = threshold30,
                        sensor = sensor30,
                        canEditThreshold = activeUser?.role == "TECHNICIAN",
                        onEditThreshold = { editingDepth = 30; showThresholdEditDialog = true },
                        modifier = Modifier.weight(1f)
                    )
                    DepthMoistureCard(
                        depthCm = 60,
                        reading = latest60,
                        threshold = threshold60,
                        sensor = sensor60,
                        canEditThreshold = activeUser?.role == "TECHNICIAN",
                        onEditThreshold = { editingDepth = 60; showThresholdEditDialog = true },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Perfil de suelo interactivo", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("Toca un estrato para ver su detalle. El relleno representa sólo lecturas válidas.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.height(10.dp))
                    SoilProfileChart(
                        moisture30 = latest30?.soilMoisturePercent,
                        moisture60 = latest60?.soilMoisturePercent,
                        threshold30 = threshold30?.minMoisturePercent,
                        threshold60 = threshold60?.minMoisturePercent
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            val latestAmbient = listOfNotNull(latest30, latest60).maxByOrNull { it.timestampEpochMs }
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Contexto ambiental", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        AmbientValue("Temperatura", latestAmbient?.ambientTempCelsius, "°C", Modifier.weight(1f))
                        AmbientValue("Humedad relativa", latestAmbient?.ambientHumidityPercent, "%", Modifier.weight(1f))
                        AmbientValue("Fuente", null, "", Modifier.weight(1f), text = latestAmbient?.source?.replace('_', ' ') ?: "Sin dato")
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        "Las variables atmosféricas son contexto microclimático; no constituyen diagnóstico de plagas o enfermedades. Si no hay dato, se muestra “sin dato”.",
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 13.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Histórico de humedad", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("${readings30State.size} lecturas a 30 cm · ${readings60State.size} a 60 cm en ${historyRange.label.lowercase()}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HistoryRange.entries.forEach { range ->
                            FilterChip(
                                selected = historyRange == range,
                                onClick = { historyRange = range },
                                label = { Text(range.label, fontSize = 10.sp) }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        ChartLegendItem(MaterialTheme.colorScheme.secondary, "30 cm")
                        ChartLegendItem(MaterialTheme.colorScheme.primary, "60 cm")
                        if (threshold30 != null) ChartLegendItem(WarningOrange, "Umbral mín.")
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    if (readings30State.isEmpty() && readings60State.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxWidth().height(120.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Sin lecturas para el rango seleccionado.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    } else {
                        HistoricalMoistureLineChart(
                            readings30cm = readings30State.sortedBy { it.timestampEpochMs },
                            readings60cm = readings60State.sortedBy { it.timestampEpochMs },
                            thresholdValue = threshold30?.minMoisturePercent
                        )
                    }
                    Text(
                        "Eje vertical: humedad volumétrica (%) · eje horizontal: secuencia temporal del rango.",
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Ubicación de la parcela", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    if (plot.latitude != null && plot.longitude != null) {
                        Text("${plot.latitude}, ${plot.longitude}", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        Text("Origen: ${plot.locationSource ?: "registro manual"}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        Text("Sin coordenadas registradas. No se inventan ubicaciones.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = {
                                val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                                val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
                                if (fine || coarse) captureLastKnownLocation()
                                else locationPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Usar GPS", fontSize = 11.sp)
                        }
                        OutlinedButton(onClick = { showManualLocationDialog = true }, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Ingresar", fontSize = 11.sp)
                        }
                        OutlinedButton(
                            onClick = {
                                val lat = plot.latitude
                                val lon = plot.longitude
                                if (lat != null && lon != null) {
                                    runCatching {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("geo:$lat,$lon?q=$lat,$lon")))
                                    }.onFailure { locationFeedback = "No hay una aplicación de mapas disponible." }
                                }
                            },
                            enabled = plot.latitude != null && plot.longitude != null,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Map, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Mapa", fontSize = 11.sp)
                        }
                    }
                    locationFeedback?.let {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(it, fontSize = 11.sp, color = MaterialTheme.colorScheme.secondary)
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            if (usingWokwi) {
                Text("Wokwi por MQTT · $wokwiStatus", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
            } else {
                SimulationCard(
                    plotId = plot.id,
                    sensor30 = sensor30,
                    threshold30 = threshold30?.minMoisturePercent,
                    threshold60 = threshold60?.minMoisturePercent,
                    viewModel = viewModel,
                    onNavigateToAlerts = onNavigateToAlerts
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
            AgronomicDisclaimerCard()
            Spacer(modifier = Modifier.height(20.dp))
        }
    }

    if (showThresholdEditDialog) {
        val currentTh = if (editingDepth == 30) threshold30 else threshold60
        var minValText by remember { mutableStateOf(currentTh?.minMoisturePercent?.toString() ?: "") }
        var maxValText by remember { mutableStateOf(currentTh?.maxMoisturePercent?.toString() ?: "") }
        var reasonText by remember { mutableStateOf("") }
        var errorText by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showThresholdEditDialog = false },
            title = { Text("Ajustar umbral ($editingDepth cm)", fontWeight = FontWeight.Bold) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text("Configuración técnica para ${plot.name}. Todo cambio queda en la bitácora de auditoría.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(minValText, { minValText = it }, label = { Text("Umbral mínimo (%)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(maxValText, { maxValText = it }, label = { Text("Umbral máximo (%)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(reasonText, { reasonText = it }, label = { Text("Motivo del cambio (requerido)") }, modifier = Modifier.fillMaxWidth())
                    errorText?.let { Text(it, color = CriticalRed, fontSize = 11.sp, modifier = Modifier.padding(top = 4.dp)) }
                }
            },
            confirmButton = {
                Button(onClick = {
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
                    viewModel.updateThreshold(plot.id, editingDepth, minD, maxD, reasonText.trim())
                    showThresholdEditDialog = false
                }) { Text("Guardar con auditoría") }
            },
            dismissButton = { TextButton(onClick = { showThresholdEditDialog = false }) { Text("Cancelar") } }
        )
    }

    if (showManualLocationDialog) {
        var latText by remember { mutableStateOf(plot.latitude?.toString() ?: "") }
        var lonText by remember { mutableStateOf(plot.longitude?.toString() ?: "") }
        var error by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { showManualLocationDialog = false },
            title = { Text("Coordenadas de la parcela", fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text("Ingresa coordenadas verificadas en campo. No se generan coordenadas aproximadas.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(latText, { latText = it }, label = { Text("Latitud (-90 a 90)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(lonText, { lonText = it }, label = { Text("Longitud (-180 a 180)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    error?.let { Text(it, color = CriticalRed, fontSize = 11.sp, modifier = Modifier.padding(top = 4.dp)) }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val lat = latText.replace(',', '.').toDoubleOrNull()
                    val lon = lonText.replace(',', '.').toDoubleOrNull()
                    if (lat == null || lon == null || lat !in -90.0..90.0 || lon !in -180.0..180.0) {
                        error = "Ingresa latitud y longitud válidas."
                        return@Button
                    }
                    viewModel.updatePlotLocation(plot.id, lat, lon, "MANUAL_USUARIO") { ok ->
                        locationFeedback = if (ok) "Coordenadas guardadas." else "No se pudieron guardar las coordenadas."
                    }
                    showManualLocationDialog = false
                }) { Text("Guardar") }
            },
            dismissButton = { TextButton(onClick = { showManualLocationDialog = false }) { Text("Cancelar") } }
        )
    }
}

@Composable
private fun AmbientValue(
    label: String,
    value: Double?,
    unit: String,
    modifier: Modifier = Modifier,
    text: String? = null
) {
    val valid = text ?: value
        ?.takeIf { it != WokwiTelemetrySource.AMBIENT_UNAVAILABLE && it.isFinite() && it >= 0.0 }
        ?.let { "$it$unit" }
        ?: "Sin dato"
    Column(modifier = modifier) {
        Text(label, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(valid, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun SimulationCard(
    plotId: String,
    sensor30: SensorEntity?,
    threshold30: Double?,
    threshold60: Double?,
    viewModel: AgroSmartViewModel,
    onNavigateToAlerts: () -> Unit
) {
    var sliderMoisture by remember { mutableFloatStateOf(20f) }
    var selectedSimDepth by remember { mutableIntStateOf(30) }
    var feedback by remember { mutableStateOf<String?>(null) }
    val activeThreshold = if (selectedSimDepth == 30) threshold30 else threshold60
    val isBelow = activeThreshold?.let { sliderMoisture < it } ?: false

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Simulador local", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                DemoBadge(text = "DEMO")
            }
            Text("Solicita una lectura simulada. La alerta sólo se confirma cuando el motor procesa la lectura y aparece en Alertas.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(30, 60).forEach { depth ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (selectedSimDepth == depth) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.weight(1f).clickable { selectedSimDepth = depth }
                    ) {
                        Text(
                            text = "$depth cm",
                            color = if (selectedSimDepth == depth) Color.White else MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(vertical = 8.dp),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Humedad a simular", fontSize = 13.sp)
                Text("${sliderMoisture.toInt()}%", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = if (isBelow) WarningOrange else MaterialTheme.colorScheme.secondary)
            }
            Slider(
                value = sliderMoisture,
                onValueChange = { sliderMoisture = it },
                valueRange = 10f..75f,
                steps = 64,
                colors = SliderDefaults.colors(
                    thumbColor = if (isBelow) WarningOrange else MaterialTheme.colorScheme.secondary,
                    activeTrackColor = if (isBelow) WarningOrange else MaterialTheme.colorScheme.secondary
                )
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                listOf(65f, 40f, 25f, 20f).forEach { preset ->
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.weight(1f).clickable { sliderMoisture = preset }
                    ) {
                        Text("${preset.toInt()}%", fontSize = 11.sp, modifier = Modifier.padding(vertical = 6.dp), textAlign = TextAlign.Center)
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Button(
                onClick = {
                    val value = (sliderMoisture * 10).toInt() / 10.0
                    viewModel.simulateCustomMoisture(plotId, selectedSimDepth, value)
                    feedback = "Solicitud enviada: ${value}% a $selectedSimDepth cm. Revisa Alertas para confirmar el resultado del motor."
                },
                modifier = Modifier.fillMaxWidth().height(48.dp),
                colors = ButtonDefaults.buttonColors(containerColor = if (isBelow) WarningOrange else MaterialTheme.colorScheme.primary)
            ) {
                Icon(if (isBelow) Icons.Default.Warning else Icons.Default.WaterDrop, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(if (isBelow) "Solicitar humedad baja" else "Solicitar humedad", fontWeight = FontWeight.Bold)
            }
            feedback?.let {
                Spacer(modifier = Modifier.height(8.dp))
                Text(it, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                TextButton(onClick = onNavigateToAlerts) { Text("Ver alertas", fontSize = 11.sp) }
            }
            Spacer(modifier = Modifier.height(8.dp))
            val isDisconnected = sensor30?.status == "DISCONNECTED"
            OutlinedButton(
                onClick = {
                    val sensorId = sensor30?.id ?: return@OutlinedButton
                    if (isDisconnected) viewModel.restoreSensorConnection(sensorId, plotId)
                    else viewModel.simulateSensorDisconnect(sensorId, plotId)
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = sensor30 != null
            ) {
                Icon(if (isDisconnected) Icons.Default.Wifi else Icons.Default.WifiOff, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (isDisconnected) "Reconectar sensor" else "Simular sensor desconectado", fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun DepthMoistureCard(
    depthCm: Int,
    reading: SensorReadingEntity?,
    threshold: IrrigationThresholdEntity?,
    sensor: SensorEntity?,
    canEditThreshold: Boolean,
    onEditThreshold: () -> Unit,
    modifier: Modifier = Modifier
) {
    val moisture = reading?.soilMoisturePercent?.takeIf { it in 0.0..100.0 }
    val minThreshold = threshold?.minMoisturePercent
    val maxThreshold = threshold?.maxMoisturePercent
    val isDisconnected = sensor?.status == "DISCONNECTED"
    val status = when {
        isDisconnected -> "DESCONECTADO"
        moisture == null -> "SIN LECTURA"
        minThreshold == null -> "SIN UMBRAL"
        moisture < minThreshold - 4.0 -> "CRÍTICA"
        moisture < minThreshold -> "BAJA"
        maxThreshold != null && moisture > maxThreshold -> "ALTA"
        else -> "NORMAL"
    }
    val statusColor = when (status) {
        "CRÍTICA", "DESCONECTADO" -> CriticalRed
        "BAJA", "ALTA", "SIN UMBRAL" -> WarningOrange
        "SIN LECTURA" -> MaterialTheme.colorScheme.onSurfaceVariant
        else -> SuccessGreen
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, if (status in setOf("CRÍTICA", "BAJA", "ALTA", "DESCONECTADO")) statusColor else MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier.size(34.dp).clip(CircleShape).background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) { Text("$depthCm", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary, fontSize = 13.sp) }
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(if (depthCm == 30) "Humedad superficial" else "Humedad profunda", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text("Sensor: ${sensor?.id ?: "no registrado"}", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Surface(shape = RoundedCornerShape(10.dp), color = statusColor.copy(alpha = 0.14f)) {
                    Text(status, color = statusColor, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
                Column {
                    Text(moisture?.let { "$it%" } ?: "—", fontSize = 34.sp, fontWeight = FontWeight.Bold, color = if (status in setOf("BAJA", "CRÍTICA", "ALTA")) statusColor else MaterialTheme.colorScheme.onSurface)
                    Text(
                        if (minThreshold != null && maxThreshold != null) "Umbral: $minThreshold% - $maxThreshold%" else "Umbral no configurado",
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (canEditThreshold) {
                    TextButton(onClick = onEditThreshold) {
                        Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Ajustar", fontSize = 11.sp)
                    }
                }
            }
            Text(
                text = "Última transmisión: ${reading?.timestampEpochMs?.let { SimpleDateFormat("HH:mm · dd/MM", Locale.getDefault()).format(Date(it)) } ?: "sin dato"}",
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ChartLegendItem(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.width(16.dp).height(3.dp).background(color))
        Spacer(modifier = Modifier.width(6.dp))
        Text(label, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
