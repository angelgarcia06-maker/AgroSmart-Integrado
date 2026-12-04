package com.agrosmart.field.presentation.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.Warning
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
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.agrosmart.field.data.local.entity.CalendarEventEntity
import com.agrosmart.field.data.local.entity.FruitDiscardRecordEntity
import com.agrosmart.field.data.local.entity.PlotEntity
import com.agrosmart.field.data.local.entity.WaterUsageRecordEntity
import com.agrosmart.field.domain.tools.InsightsEngine
import com.agrosmart.field.domain.tools.WaterCalculator
import com.agrosmart.field.presentation.viewmodel.AgroSmartViewModel
import com.agrosmart.field.ui.ResponsiveContainer
import com.agrosmart.field.ui.components.AgronomicDisclaimerCard
import com.agrosmart.field.ui.components.DemoBadge
import com.agrosmart.field.ui.theme.CriticalRed
import com.agrosmart.field.ui.theme.SuccessGreen
import com.agrosmart.field.ui.theme.WarningOrange
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ToolsScreen(
    viewModel: AgroSmartViewModel,
    onNavigateToPlot: (String) -> Unit,
    onNavigateToDevices: () -> Unit = {}
) {
    val visiblePlots by viewModel.visiblePlots.collectAsState()
    val waterUsages by viewModel.waterUsages.collectAsState()
    val fruitDiscards by viewModel.fruitDiscards.collectAsState()
    val calendarEvents by viewModel.calendarEvents.collectAsState()
    val allReadings by viewModel.allReadings.collectAsState()
    val allThresholds by viewModel.allThresholds.collectAsState()
    val allAlerts by viewModel.allAlerts.collectAsState()

    var tabIndex by remember { mutableIntStateOf(0) }
    val tabs = listOf("Agua", "Descarte", "Calendario", "Insights", "Parcelas")

    ResponsiveContainer {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Herramientas de campo",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    DemoBadge()
                }
                Text(
                    text = "Cálculos, registros y observaciones locales con evidencia. Sin metas ni lecturas inventadas.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            ScrollableTabRow(
                selectedTabIndex = tabIndex,
                containerColor = Color.Transparent,
                contentColor = MaterialTheme.colorScheme.primary,
                edgePadding = 20.dp
            ) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = tabIndex == index,
                        onClick = { tabIndex = index },
                        text = {
                            Text(
                                text = title,
                                fontWeight = if (tabIndex == index) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 12.sp
                            )
                        }
                    )
                }
            }

            when (tabIndex) {
                0 -> WaterToolTab(viewModel, visiblePlots, waterUsages)
                1 -> DiscardToolTab(viewModel, visiblePlots, fruitDiscards)
                2 -> CalendarToolTab(viewModel, visiblePlots, calendarEvents)
                3 -> InsightsToolTab(visiblePlots, allReadings, allThresholds, allAlerts, waterUsages)
                else -> PlotLocationTab(visiblePlots, onNavigateToPlot, onNavigateToDevices)
            }
        }
    }
}

// --- Water calculator -------------------------------------------------------

@Composable
private fun WaterToolTab(
    viewModel: AgroSmartViewModel,
    plots: List<PlotEntity>,
    records: List<WaterUsageRecordEntity>
) {
    var selectedPlotId by remember(plots) { mutableStateOf(plots.firstOrNull()?.id ?: "") }
    var flowText by remember { mutableStateOf("") }
    var durationText by remember { mutableStateOf("") }
    var areaText by remember { mutableStateOf("") }
    var costText by remember { mutableStateOf("") }
    var notesText by remember { mutableStateOf("") }
    var feedback by remember { mutableStateOf<String?>(null) }

    val flow = WaterCalculator.parseDecimal(flowText)
    val duration = WaterCalculator.parseDecimal(durationText)
    val area = WaterCalculator.parseDecimal(areaText)
    val cost = costText.takeIf { it.isNotBlank() }?.let { WaterCalculator.parseDecimal(it) }
    val result = WaterCalculator.calculate(flow, duration, area, cost)

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(top = 14.dp, bottom = 24.dp)
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.WaterDrop, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Calculadora de riego", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    Text("Volumen = caudal × duración · m³/ha = volumen ÷ superficie.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.height(10.dp))
                    PlotChips(plots = plots, selected = selectedPlotId, onSelect = { selectedPlotId = it })
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(flowText, { flowText = it }, label = { Text("Caudal (m³/h)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(durationText, { durationText = it }, label = { Text("Duración (h)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(areaText, { areaText = it }, label = { Text("Superficie regada (ha)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(costText, { costText = it }, label = { Text("Costo por m³ (opcional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(notesText, { notesText = it }, label = { Text("Observaciones (opcional)") }, modifier = Modifier.fillMaxWidth())

                    Spacer(modifier = Modifier.height(12.dp))
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = if (result == null) MaterialTheme.colorScheme.surfaceVariant else SuccessGreen.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, if (result == null) MaterialTheme.colorScheme.outline else SuccessGreen.copy(alpha = 0.5f))
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            if (result == null) {
                                Text(
                                    "Completa caudal, duración y superficie con valores positivos para calcular. No se muestran resultados supuestos.",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    ResultValue("Volumen", "${result.volumeM3} m³")
                                    ResultValue("m³/ha", "${result.m3PerHectare}")
                                }
                                result.totalCost?.let {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text("Costo estimado: S/ ${result.totalCost}", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = {
                            val calc = WaterCalculator.calculate(flow, duration, area, cost)
                            if (calc == null || selectedPlotId.isBlank()) {
                                feedback = "Revisa los datos: parcela, caudal, duración y superficie deben ser válidos."
                                return@Button
                            }
                            viewModel.addWaterUsageRecord(
                                plotId = selectedPlotId,
                                volumeM3 = calc.volumeM3,
                                areaHectares = area ?: 0.0,
                                notes = notesText.trim(),
                                costPerM3 = cost,
                                flowRateM3h = flow,
                                durationHours = duration
                            ) { ok ->
                                feedback = if (ok) "Consumo registrado para $selectedPlotId." else "No se pudo registrar el consumo."
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        enabled = plots.isNotEmpty()
                    ) { Text("Registrar consumo calculado") }
                    feedback?.let {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(it, fontSize = 11.sp, color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        item {
            Text("Últimos registros de agua", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
        if (records.isEmpty()) {
            item { EmptyHint("Aún no hay consumo registrado. La app no estima un valor sin datos.") }
        } else {
            items(records.sortedByDescending { it.dateEpochMs }.take(10), key = { it.id }) { record ->
                WaterRecordCard(record)
            }
        }
        item { AgronomicDisclaimerCard() }
    }
}

@Composable
private fun ResultValue(label: String, value: String) {
    Column {
        Text(label, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun WaterRecordCard(record: WaterUsageRecordEntity) {
    val date = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date(record.dateEpochMs))
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("${record.plotId} · $date", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                Text("${(record.m3PerHectare * 10).toInt() / 10.0} m³/ha", fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
            Text(
                "${record.volumeM3} m³ sobre ${record.areaHectares} ha · ${record.source ?: "sin origen"}" +
                    (record.totalCost?.let { " · S/ $it" } ?: ""),
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (record.notes.isNotBlank()) {
                Text(record.notes, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

// --- Fruit discard ----------------------------------------------------------

@Composable
private fun DiscardToolTab(
    viewModel: AgroSmartViewModel,
    plots: List<PlotEntity>,
    records: List<FruitDiscardRecordEntity>
) {
    var showDialog by remember { mutableStateOf(false) }
    var feedback by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(top = 14.dp, bottom = 24.dp)
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Descarte de fruta", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        "Registro exploratorio. No se compara contra una meta porcentual inventada; sirve para documentar causas observadas en campo.",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = { showDialog = true },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        enabled = plots.isNotEmpty()
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Registrar descarte")
                    }
                    feedback?.let {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(it, fontSize = 11.sp, color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        item { Text("Registros recientes", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
        if (records.isEmpty()) {
            item { EmptyHint("Sin registros de descarte. No se asume 0 %.") }
        } else {
            items(records.sortedByDescending { it.dateEpochMs }.take(12), key = { it.id }) { record ->
                val reason = when (record.reason) {
                    "WATER_STRESS" -> "Estrés hídrico"
                    "FRUIT_CRACKING" -> "Rajado de fruto"
                    else -> "Otras causas"
                }
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${record.plotId} · $reason", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                            Text("${record.discardPercent}%", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = WarningOrange)
                        }
                        Text(
                            SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date(record.dateEpochMs)) +
                                (record.harvestedKg?.let { " · cosecha $it kg" } ?: " · cosecha no informada") +
                                (record.discardedKg?.let { " · descarte $it kg" } ?: ""),
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (record.notes.isNotBlank()) {
                            Text(record.notes, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
        item { AgronomicDisclaimerCard() }
    }

    if (showDialog) {
        AddDiscardDialog(
            plots = plots,
            onDismiss = { showDialog = false },
            onSave = { plotId, percent, reason, notes, harvested, discarded ->
                viewModel.addFruitDiscardRecord(plotId, percent, reason, notes, harvested, discarded) { ok ->
                    feedback = if (ok) "Descarte registrado." else "Datos inválidos: revisa porcentaje y kilogramos."
                }
                showDialog = false
            }
        )
    }
}

@Composable
private fun AddDiscardDialog(
    plots: List<PlotEntity>,
    onDismiss: () -> Unit,
    onSave: (String, Double, String, String, Double?, Double?) -> Unit
) {
    var selectedPlotId by remember { mutableStateOf(plots.firstOrNull()?.id ?: "") }
    var percentText by remember { mutableStateOf("") }
    var reason by remember { mutableStateOf("WATER_STRESS") }
    var harvestedText by remember { mutableStateOf("") }
    var discardedText by remember { mutableStateOf("") }
    var notesText by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Registrar descarte", fontWeight = FontWeight.Bold) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                PlotChips(plots = plots, selected = selectedPlotId, onSelect = { selectedPlotId = it })
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(percentText, { percentText = it }, label = { Text("Descarte (%)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    listOf(
                        "WATER_STRESS" to "Estrés hídrico",
                        "FRUIT_CRACKING" to "Rajado",
                        "OTHER" to "Otro"
                    ).forEach { (key, label) ->
                        FilterChip(selected = reason == key, onClick = { reason = key }, label = { Text(label, fontSize = 10.sp) })
                    }
                }
                OutlinedTextField(harvestedText, { harvestedText = it }, label = { Text("Cosecha total (kg, opcional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(discardedText, { discardedText = it }, label = { Text("Fruta descartada (kg, opcional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(notesText, { notesText = it }, label = { Text("Observaciones") }, modifier = Modifier.fillMaxWidth())
                error?.let { Text(it, color = CriticalRed, fontSize = 11.sp, modifier = Modifier.padding(top = 4.dp)) }
            }
        },
        confirmButton = {
            Button(onClick = {
                val percent = WaterCalculator.parseDecimal(percentText)
                val harvested = harvestedText.takeIf { it.isNotBlank() }?.let { WaterCalculator.parseDecimal(it) }
                val discarded = discardedText.takeIf { it.isNotBlank() }?.let { WaterCalculator.parseDecimal(it) }
                if (selectedPlotId.isBlank() || percent == null || percent !in 0.0..100.0) {
                    error = "Indica una parcela y un porcentaje entre 0 y 100."
                    return@Button
                }
                if (harvestedText.isNotBlank() && (harvested == null || harvested < 0.0)) {
                    error = "La cosecha debe ser un número mayor o igual a cero."
                    return@Button
                }
                if (discardedText.isNotBlank() && (discarded == null || discarded < 0.0)) {
                    error = "El descarte en kg debe ser un número mayor o igual a cero."
                    return@Button
                }
                if (harvested != null && discarded != null && discarded > harvested) {
                    error = "La fruta descartada no puede superar la cosecha total."
                    return@Button
                }
                onSave(selectedPlotId, percent, reason, notesText.trim(), harvested, discarded)
            }) { Text("Guardar registro") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

// --- Calendar ---------------------------------------------------------------

@Composable
private fun CalendarToolTab(
    viewModel: AgroSmartViewModel,
    plots: List<PlotEntity>,
    events: List<CalendarEventEntity>
) {
    var showDialog by remember { mutableStateOf(false) }
    var feedback by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(top = 14.dp, bottom = 24.dp)
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.CalendarMonth, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Calendario de labores", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    Text("Riegos, inspecciones y recordatorios. Las fechas se guardan tal como se ingresan.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = { showDialog = true },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        enabled = plots.isNotEmpty()
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Agregar evento")
                    }
                    feedback?.let {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(it, fontSize = 11.sp, color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        item { Text("Eventos programados", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
        if (events.isEmpty()) {
            item { EmptyHint("Sin eventos registrados.") }
        } else {
            items(events.sortedBy { it.dateEpochMs }, key = { it.id }) { event ->
                CalendarEventCard(
                    event = event,
                    onDone = { viewModel.updateCalendarStatus(event.id, "DONE") },
                    onCancel = { viewModel.updateCalendarStatus(event.id, "CANCELLED") },
                    onDelete = { viewModel.deleteCalendarEvent(event.id) }
                )
            }
        }
        item { AgronomicDisclaimerCard() }
    }

    if (showDialog) {
        AddCalendarEventDialog(
            plots = plots,
            onDismiss = { showDialog = false },
            onSave = { plotId, title, type, dateMs, notes, reminderMs ->
                viewModel.addCalendarEvent(plotId, title, type, dateMs, notes, reminderMs) { id ->
                    feedback = if (id != null) "Evento agregado al calendario." else "No se pudo agregar el evento."
                }
                showDialog = false
            }
        )
    }
}

@Composable
private fun CalendarEventCard(
    event: CalendarEventEntity,
    onDone: () -> Unit,
    onCancel: () -> Unit,
    onDelete: () -> Unit
) {
    val date = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date(event.dateEpochMs))
    val typeLabel = when (event.type) {
        "IRRIGATION" -> "Riego"
        "INSPECTION" -> "Inspección"
        "OBSERVATION" -> "Observación"
        "ALERT" -> "Alerta"
        "REMINDER" -> "Recordatorio"
        else -> event.type
    }
    val statusColor = when (event.status) {
        "DONE" -> SuccessGreen
        "CANCELLED" -> MaterialTheme.colorScheme.onSurfaceVariant
        else -> MaterialTheme.colorScheme.primary
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(event.title, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface)
                Surface(shape = RoundedCornerShape(8.dp), color = statusColor.copy(alpha = 0.12f)) {
                    Text(event.status, color = statusColor, fontSize = 9.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp))
                }
            }
            Text("${event.plotId} · $typeLabel · $date", fontSize = 11.sp, color = MaterialTheme.colorScheme.primary)
            if (event.notes.isNotBlank()) {
                Text(event.notes, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            event.reminderEpochMs?.let {
                Text("Recordatorio: ${SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date(it))}", fontSize = 10.sp, color = WarningOrange)
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (event.status == "SCHEDULED") {
                    TextButton(onClick = onDone) { Text("Completar", fontSize = 11.sp) }
                    TextButton(onClick = onCancel) { Text("Cancelar", fontSize = 11.sp) }
                }
                TextButton(onClick = onDelete) { Text("Eliminar", fontSize = 11.sp, color = CriticalRed) }
            }
        }
    }
}

@Composable
private fun AddCalendarEventDialog(
    plots: List<PlotEntity>,
    onDismiss: () -> Unit,
    onSave: (String, String, String, Long, String, Long?) -> Unit
) {
    var selectedPlotId by remember { mutableStateOf(plots.firstOrNull()?.id ?: "") }
    var titleText by remember { mutableStateOf("") }
    var type by remember { mutableStateOf("IRRIGATION") }
    var dateText by remember {
        mutableStateOf(SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date(System.currentTimeMillis() + 86_400_000L)))
    }
    var reminderText by remember { mutableStateOf("") }
    var notesText by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nuevo evento", fontWeight = FontWeight.Bold) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                PlotChips(plots = plots, selected = selectedPlotId, onSelect = { selectedPlotId = it })
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(titleText, { titleText = it }, label = { Text("Título") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    listOf(
                        "IRRIGATION" to "Riego",
                        "INSPECTION" to "Inspección",
                        "OBSERVATION" to "Observación",
                        "REMINDER" to "Recordatorio"
                    ).forEach { (key, label) ->
                        FilterChip(selected = type == key, onClick = { type = key }, label = { Text(label, fontSize = 10.sp) })
                    }
                }
                OutlinedTextField(dateText, { dateText = it }, label = { Text("Fecha y hora (yyyy-MM-dd HH:mm)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(reminderText, { reminderText = it }, label = { Text("Recordatorio (opcional, misma fecha)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(notesText, { notesText = it }, label = { Text("Notas") }, modifier = Modifier.fillMaxWidth())
                error?.let { Text(it, color = CriticalRed, fontSize = 11.sp, modifier = Modifier.padding(top = 4.dp)) }
            }
        },
        confirmButton = {
            Button(onClick = {
                if (selectedPlotId.isBlank() || titleText.trim().isEmpty()) {
                    error = "Selecciona una parcela y escribe un título."
                    return@Button
                }
                val parser = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).apply { isLenient = false }
                val dateMs = runCatching { parser.parse(dateText.trim())?.time }.getOrNull()
                if (dateMs == null) {
                    error = "Usa el formato yyyy-MM-dd HH:mm para la fecha."
                    return@Button
                }
                val reminderMs = if (reminderText.isBlank()) null else runCatching { parser.parse(reminderText.trim())?.time }.getOrNull()
                if (reminderText.isNotBlank() && reminderMs == null) {
                    error = "El recordatorio debe usar yyyy-MM-dd HH:mm."
                    return@Button
                }
                onSave(selectedPlotId, titleText.trim(), type, dateMs, notesText.trim(), reminderMs)
            }) { Text("Guardar evento") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

// --- Insights ---------------------------------------------------------------

@Composable
private fun InsightsToolTab(
    plots: List<PlotEntity>,
    readings: List<com.agrosmart.field.data.local.entity.SensorReadingEntity>,
    thresholds: List<com.agrosmart.field.data.local.entity.IrrigationThresholdEntity>,
    alerts: List<com.agrosmart.field.data.local.entity.IrrigationAlertEntity>,
    waterUsage: List<WaterUsageRecordEntity>
) {
    val plotIds = plots.map { it.id }.toSet()
    val insights = remember(plots, readings, thresholds, alerts, waterUsage) {
        InsightsEngine.generate(
            plots = plots,
            readings = readings.filter { it.plotId in plotIds },
            thresholds = thresholds.filter { it.plotId in plotIds },
            alerts = alerts.filter { it.plotId in plotIds },
            waterUsage = waterUsage.filter { it.plotId in plotIds }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(top = 14.dp, bottom = 24.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Insights, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Observaciones locales", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            Text(
                "Generadas con reglas locales sobre los datos almacenados. No son recomendaciones agronómicas validadas ni usan modelos remotos.",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        items(insights) { insight ->
            val color = when (insight.severity) {
                InsightsEngine.Severity.CRITICAL -> CriticalRed
                InsightsEngine.Severity.WARNING -> WarningOrange
                InsightsEngine.Severity.INFO -> MaterialTheme.colorScheme.primary
            }
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = color.copy(alpha = 0.08f)),
                border = BorderStroke(1.dp, color.copy(alpha = 0.4f))
            ) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.Top) {
                    Icon(
                        imageVector = if (insight.severity == InsightsEngine.Severity.INFO) Icons.Default.Info else Icons.Default.Warning,
                        contentDescription = null,
                        tint = color,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(insight.title, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface)
                        Text(insight.detail, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (insight.evidenceIds.isNotEmpty()) {
                            Text("Evidencia: ${insight.evidenceIds.joinToString()}", fontSize = 10.sp, color = color)
                        }
                    }
                }
            }
        }
        item { AgronomicDisclaimerCard() }
    }
}

// --- Plot list with real coordinates ---------------------------------------

@Composable
private fun PlotLocationTab(
    plots: List<PlotEntity>,
    onNavigateToPlot: (String) -> Unit,
    onNavigateToDevices: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(top = 14.dp, bottom = 24.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Parcelas y ubicación", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("Sólo se muestran coordenadas registradas por el usuario. Las parcelas sin GPS indican “sin coordenadas”.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                OutlinedButton(onClick = onNavigateToDevices) {
                    Icon(Icons.Default.Devices, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Dispositivos", fontSize = 11.sp)
                }
            }
        }
        items(plots, key = { it.id }) { plot ->
            Card(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable { onNavigateToPlot(plot.id) },
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Spa, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(plot.name, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface)
                        Text("${plot.sector} · ${plot.areaHectares} ha · ${plot.producerName}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.LocationOn, contentDescription = null, modifier = Modifier.size(12.dp), tint = MaterialTheme.colorScheme.secondary)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (plot.latitude != null && plot.longitude != null) {
                                    "${plot.latitude}, ${plot.longitude} · ${plot.locationSource ?: "registro"}"
                                } else {
                                    "Sin coordenadas registradas"
                                },
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Text("Ver", color = MaterialTheme.colorScheme.primary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        item { EmptyHint("No hay parcelas visibles para el perfil activo.") }
        item { AgronomicDisclaimerCard() }
    }
}

// --- Shared -----------------------------------------------------------------

@Composable
private fun PlotChips(plots: List<PlotEntity>, selected: String, onSelect: (String) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        plots.forEach { plot ->
            FilterChip(
                selected = selected == plot.id,
                onClick = { onSelect(plot.id) },
                label = { Text(plot.id, fontSize = 10.sp) }
            )
        }
    }
}

@Composable
private fun EmptyHint(text: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Cancel, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(text, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
