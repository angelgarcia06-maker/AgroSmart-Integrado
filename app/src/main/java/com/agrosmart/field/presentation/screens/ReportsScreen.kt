package com.agrosmart.field.presentation.screens

import android.content.Intent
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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.agrosmart.field.domain.reports.ReportData
import com.agrosmart.field.domain.reports.ReportFiles
import com.agrosmart.field.domain.reports.ReportFormat
import com.agrosmart.field.domain.reports.ReportRange
import com.agrosmart.field.presentation.viewmodel.AgroSmartViewModel
import com.agrosmart.field.ui.ResponsiveContainer
import com.agrosmart.field.ui.components.AgronomicDisclaimerCard
import com.agrosmart.field.ui.components.DemoBadge
import com.agrosmart.field.ui.components.MetricGauge
import com.agrosmart.field.ui.components.SimpleBarChart
import com.agrosmart.field.ui.theme.SuccessGreen
import com.agrosmart.field.ui.theme.WarningOrange
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ReportsScreen(viewModel: AgroSmartViewModel) {
    val allAlerts by viewModel.allAlerts.collectAsState()
    val adherence by viewModel.adherencePercentage.collectAsState()
    val availability by viewModel.telemetryAvailability.collectAsState()
    val waterUsages by viewModel.waterUsages.collectAsState()
    val fruitDiscards by viewModel.fruitDiscards.collectAsState()
    val visiblePlots by viewModel.visiblePlots.collectAsState()

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedRange by remember { mutableStateOf(ReportRange.LAST_30_DAYS) }
    var selectedFormat by remember { mutableStateOf(ReportFormat.PDF) }
    var selectedPlotIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var reportPreview by remember { mutableStateOf<ReportData?>(null) }
    var feedback by remember { mutableStateOf<String?>(null) }
    var pendingSave by remember { mutableStateOf<ReportData?>(null) }
    var pendingSaveFormat by remember { mutableStateOf(ReportFormat.PDF) }
    var showAddWaterDialog by remember { mutableStateOf(false) }

    val effectivePlotIds = if (selectedPlotIds.isEmpty()) visiblePlots.map { it.id }.toSet() else selectedPlotIds
    val editable = effectivePlotIds.isNotEmpty()

    val saveLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val data = pendingSave
        val uri = result.data?.data
        if (result.resultCode == android.app.Activity.RESULT_OK && data != null && uri != null) {
            runCatching {
                ReportFiles.writeToUri(context, data, pendingSaveFormat, uri)
            }.onSuccess { feedback = "Reporte guardado en el destino seleccionado." }
                .onFailure { feedback = "No se pudo guardar: ${it.message ?: "error desconocido"}" }
        }
        pendingSave = null
    }

    fun generate(shareAfter: Boolean, previewOnly: Boolean = false) {
        if (!editable) {
            feedback = "Selecciona al menos una parcela."
            return
        }
        scope.launch {
            feedback = null
            val data = viewModel.buildReport(selectedRange, effectivePlotIds.toList())
            if (previewOnly) {
                reportPreview = data
                return@launch
            }
            val file = runCatching { ReportFiles.writeToCache(context, data, selectedFormat) }.getOrElse {
                feedback = "No se pudo generar el archivo: ${it.message ?: "error"}"
                return@launch
            }
            if (shareAfter) {
                val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = selectedFormat.mimeType
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(Intent.EXTRA_SUBJECT, "AgroSmart Field · ${selectedRange.label}")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(intent, "Compartir reporte"))
            } else {
                pendingSave = data
                pendingSaveFormat = selectedFormat
                val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
                    addCategory(Intent.CATEGORY_OPENABLE)
                    type = selectedFormat.mimeType
                    putExtra(Intent.EXTRA_TITLE, ReportFiles.fileName(data, selectedFormat))
                }
                saveLauncher.launch(intent)
            }
        }
    }

    ResponsiveContainer {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Centro de Reportes",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    DemoBadge()
                }
                Text(
                    text = "Genera reportes trazables por rango y parcela. Los reportes incluyen lecturas, alertas, decisiones, agua, descarte y cambios de umbral.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f))
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.Top) {
                        Icon(Icons.Default.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Aviso metodológico: las metas del piloto (70% adherencia, 95% telemetría) son objetivos propuestos, no resultados validados. La línea base histórica de agua aún no está disponible.",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.primary,
                            lineHeight = 15.sp
                        )
                    }
                }
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Assessment, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Configurar reporte", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text("Rango", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ReportRange.entries.forEach { range ->
                                FilterChip(
                                    selected = selectedRange == range,
                                    onClick = { selectedRange = range },
                                    label = { Text(range.label, fontSize = 11.sp) }
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Parcelas", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            visiblePlots.forEach { plot ->
                                FilterChip(
                                    selected = plot.id in effectivePlotIds,
                                    onClick = {
                                        selectedPlotIds = if (plot.id in effectivePlotIds) {
                                            effectivePlotIds - plot.id
                                        } else {
                                            effectivePlotIds + plot.id
                                        }
                                    },
                                    label = { Text(plot.id, fontSize = 11.sp) }
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Formato", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ReportFormat.entries.forEach { format ->
                                FilterChip(
                                    selected = selectedFormat == format,
                                    onClick = { selectedFormat = format },
                                    label = { Text(format.label, fontSize = 11.sp) }
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { generate(shareAfter = false, previewOnly = true) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Vista previa", fontSize = 11.sp)
                            }
                            Button(
                                onClick = { generate(shareAfter = false) },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                            ) {
                                Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Guardar", fontSize = 11.sp)
                            }
                            OutlinedButton(
                                onClick = { generate(shareAfter = true) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Compartir", fontSize = 11.sp)
                            }
                        }
                        feedback?.let {
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(it, fontSize = 11.sp, color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            item {
                Text("Indicadores del piloto", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    IndicatorCard(
                        title = "Adherencia < 24 h",
                        subtitle = "Meta propuesta ≥ 70%",
                        value = adherence,
                        target = 70.0,
                        color = if (adherence >= 70.0) SuccessGreen else WarningOrange,
                        modifier = Modifier.weight(1f)
                    )
                    IndicatorCard(
                        title = "Telemetría",
                        subtitle = "Meta propuesta ≥ 95%",
                        value = availability,
                        target = 95.0,
                        color = if (availability >= 95.0) MaterialTheme.colorScheme.secondary else WarningOrange,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("Consumo de agua (m³/ha)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text("Sin línea base histórica: no se dibuja una meta arbitraria.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Button(
                                onClick = { showAddWaterDialog = true },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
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
                            targetVal = null,
                            barColor = MaterialTheme.colorScheme.secondary
                        )
                        if (chartItems.isEmpty()) {
                            Text("Sin registros de consumo. No se muestra un valor estimado.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Descarte de fruta", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("Indicador exploratorio · sin meta porcentual inventada", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.height(10.dp))
                        if (fruitDiscards.isEmpty()) {
                            Text("No hay registros de descarte.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else {
                            fruitDiscards.take(8).forEach { disc ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${disc.plotId} · ${when (disc.reason) {
                                            "WATER_STRESS" -> "Estrés hídrico"
                                            "FRUIT_CRACKING" -> "Rajado"
                                            else -> "Otro"
                                        }}",
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text("${disc.discardPercent}%", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = WarningOrange)
                                }
                            }
                        }
                    }
                }
            }

            item {
                val active = allAlerts.count { it.status in setOf("DETECTED", "PENDING", "IN_REVIEW") }
                Text(
                    text = "Alertas totales: ${allAlerts.size} · activas: $active · registros de agua: ${waterUsages.size}",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                AgronomicDisclaimerCard()
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    reportPreview?.let { data ->
        AlertDialog(
            onDismissRequest = { reportPreview = null },
            title = { Text("Vista previa del reporte", fontWeight = FontWeight.Bold) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text("Rango: ${data.rangeLabel}", fontSize = 12.sp)
                    Text("Parcelas: ${data.plots.joinToString { it.id }}", fontSize = 12.sp)
                    Text("Lecturas: ${data.readings.size}", fontSize = 12.sp)
                    Text("Alertas: ${data.alerts.size} (activas: ${data.activeAlerts})", fontSize = 12.sp)
                    Text("Decisiones: ${data.actions.size}", fontSize = 12.sp)
                    Text("Consumo de agua: ${data.waterUsage.size} registros", fontSize = 12.sp)
                    Text("Descarte: ${data.discards.size} registros", fontSize = 12.sp)
                    Text("Cambios de umbral: ${data.thresholdChanges.size}", fontSize = 12.sp)
                    Text("Humedad promedio: ${data.averageMoisture?.let { "$it%" } ?: "Sin datos"}", fontSize = 12.sp)
                    Text("Adherencia decisiva: ${data.adherencePercent}%", fontSize = 12.sp)
                    Text("Fuentes: ${data.telemetrySources.joinToString().ifBlank { "Sin lecturas" }}", fontSize = 12.sp)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "La vista previa es un resumen de los datos incluidos. El archivo ${selectedFormat.label} se genera sólo al guardar o compartir.",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = { TextButton(onClick = { reportPreview = null }) { Text("Cerrar") } }
        )
    }

    if (showAddWaterDialog) {
        AddWaterDialog(
            plots = visiblePlots,
            onDismiss = { showAddWaterDialog = false },
            onSave = { plotId, volume, hectares, notes, cost, flow, duration ->
                viewModel.addWaterUsageRecord(
                    plotId = plotId,
                    volumeM3 = volume,
                    areaHectares = hectares,
                    notes = notes,
                    costPerM3 = cost,
                    flowRateM3h = flow,
                    durationHours = duration
                ) { ok ->
                    feedback = if (ok) "Consumo de agua registrado." else "Datos inválidos: verifica volumen y superficie."
                }
                showAddWaterDialog = false
            }
        )
    }
}

@Composable
private fun IndicatorCard(
    title: String,
    subtitle: String,
    value: Double,
    target: Double,
    color: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(title, fontWeight = FontWeight.Bold, fontSize = 12.sp, textAlign = TextAlign.Center)
            Text(subtitle, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
            Spacer(modifier = Modifier.height(8.dp))
            Box(contentAlignment = Alignment.Center) {
                MetricGauge(currentValue = value, targetValue = target, label = title, color = color, modifier = Modifier.size(82.dp))
                Text("$value%", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
        }
    }
}

@Composable
private fun AddWaterDialog(
    plots: List<com.agrosmart.field.data.local.entity.PlotEntity>,
    onDismiss: () -> Unit,
    onSave: (String, Double, Double, String, Double?, Double?, Double?) -> Unit
) {
    var selectedPlotId by remember { mutableStateOf(plots.firstOrNull()?.id ?: "") }
    var volumeText by remember { mutableStateOf("") }
    var hectaresText by remember { mutableStateOf(plots.firstOrNull()?.areaHectares?.toString() ?: "") }
    var costText by remember { mutableStateOf("") }
    var flowText by remember { mutableStateOf("") }
    var durationText by remember { mutableStateOf("") }
    var notesText by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    fun parse(raw: String): Double? = raw.trim().replace(',', '.').toDoubleOrNull()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Registrar consumo de agua", fontWeight = FontWeight.Bold) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text("Parcela", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                plots.chunked(3).forEach { rowPlots ->
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(vertical = 2.dp)) {
                        rowPlots.forEach { plot ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (selectedPlotId == plot.id) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier.clickable {
                                    selectedPlotId = plot.id
                                    hectaresText = plot.areaHectares.toString()
                                }
                            ) {
                                Text(
                                    text = plot.id,
                                    color = if (selectedPlotId == plot.id) Color.White else MaterialTheme.colorScheme.onSurface,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(volumeText, { volumeText = it }, label = { Text("Volumen aplicado (m³)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(hectaresText, { hectaresText = it }, label = { Text("Superficie regada (ha)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(costText, { costText = it }, label = { Text("Costo/m³ (opcional)") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(flowText, { flowText = it }, label = { Text("Caudal m³/h") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(durationText, { durationText = it }, label = { Text("Duración (h)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(notesText, { notesText = it }, label = { Text("Observaciones") }, modifier = Modifier.fillMaxWidth())
                error?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 11.sp, modifier = Modifier.padding(top = 4.dp)) }
            }
        },
        confirmButton = {
            Button(onClick = {
                val volume = parse(volumeText)
                val hectares = parse(hectaresText)
                val cost = costText.trim().let { if (it.isEmpty()) null else parse(it) }
                val flow = flowText.trim().let { if (it.isEmpty()) null else parse(it) }
                val duration = durationText.trim().let { if (it.isEmpty()) null else parse(it) }
                if (selectedPlotId.isEmpty() || volume == null || hectares == null || volume <= 0 || hectares <= 0) {
                    error = "Ingresa valores numéricos positivos y selecciona una parcela."
                    return@Button
                }
                if ((costText.isNotBlank() && cost == null) || (flowText.isNotBlank() && flow == null) || (durationText.isNotBlank() && duration == null)) {
                    error = "Revisa los campos opcionales: deben ser números válidos."
                    return@Button
                }
                onSave(selectedPlotId, volume, hectares, notesText.trim(), cost, flow, duration)
            }) { Text("Guardar registro") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}
