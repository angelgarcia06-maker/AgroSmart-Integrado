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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import com.agrosmart.field.data.local.entity.AlertEventEntity
import com.agrosmart.field.data.local.entity.AlertLifecycleStatus
import com.agrosmart.field.data.local.entity.IrrigationActionEntity
import com.agrosmart.field.data.local.entity.IrrigationAlertEntity
import com.agrosmart.field.domain.model.ActionType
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

private enum class AlertFilter(val label: String) {
    ACTIVE("Activas"),
    ATTENDED("Atendidas"),
    CLOSED("Cerradas"),
    ALL("Todas")
}

@Composable
fun AlertsScreen(viewModel: AgroSmartViewModel) {
    val allAlerts by viewModel.allAlerts.collectAsState()
    val actions by viewModel.actions.collectAsState()

    var filter by remember { mutableStateOf(AlertFilter.ACTIVE) }
    var selectedAlert by remember { mutableStateOf<IrrigationAlertEntity?>(null) }
    var feedback by remember { mutableStateOf<String?>(null) }

    val activeAlerts = allAlerts.filter { AlertLifecycleStatus.isActive(it.status) }
    val attendedAlerts = allAlerts.filter { AlertLifecycleStatus.isAttended(it.status) }
    val closedAlerts = allAlerts.filter { it.status in AlertLifecycleStatus.closedStates }

    val visibleAlerts = when (filter) {
        AlertFilter.ACTIVE -> activeAlerts
        AlertFilter.ATTENDED -> attendedAlerts
        AlertFilter.CLOSED -> closedAlerts
        AlertFilter.ALL -> allAlerts
    }.sortedWith(
        compareByDescending<IrrigationAlertEntity> { it.severity == "CRITICAL" }
            .thenByDescending { it.createdEpochMs }
    )

    ResponsiveContainer {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(top = 16.dp, bottom = 24.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Motor de alertas",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    DemoBadge()
                }
                Text(
                    text = "Ciclo de vida: detección, revisión, atención y cierre. La telemetría actualiza la lectura sin duplicar la alerta.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(selected = filter == AlertFilter.ACTIVE, onClick = { filter = AlertFilter.ACTIVE }, label = { Text("Activas ${activeAlerts.size}", fontSize = 11.sp) })
                    FilterChip(selected = filter == AlertFilter.ATTENDED, onClick = { filter = AlertFilter.ATTENDED }, label = { Text("Atendidas ${attendedAlerts.size}", fontSize = 11.sp) })
                    FilterChip(selected = filter == AlertFilter.CLOSED, onClick = { filter = AlertFilter.CLOSED }, label = { Text("Cerradas ${closedAlerts.size}", fontSize = 11.sp) })
                    FilterChip(selected = filter == AlertFilter.ALL, onClick = { filter = AlertFilter.ALL }, label = { Text("Todas ${allAlerts.size}", fontSize = 11.sp) })
                }
                feedback?.let {
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SuccessGreen.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, SuccessGreen)
                    ) {
                        Text(it, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.padding(10.dp))
                    }
                }
            }

            if (visibleAlerts.isEmpty()) {
                item {
                    Box(modifier = Modifier.fillMaxWidth().height(280.dp), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                modifier = Modifier.size(56.dp).clip(CircleShape).background(SuccessGreen.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(32.dp))
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = when (filter) {
                                    AlertFilter.ACTIVE -> "No hay alertas activas"
                                    AlertFilter.ATTENDED -> "Aún no hay alertas atendidas"
                                    AlertFilter.CLOSED -> "Aún no hay alertas cerradas"
                                    AlertFilter.ALL -> "Sin alertas registradas"
                                },
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontSize = 16.sp
                            )
                            Text(
                                "Las parcelas sin lectura se muestran como “sin dato”, no como normales.",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            } else {
                items(visibleAlerts, key = { it.id }) { alert ->
                    AlertItemCard(
                        alert = alert,
                        action = actions.filter { it.alertId == alert.id }.maxByOrNull { it.timestampEpochMs },
                        onClick = { selectedAlert = alert }
                    )
                }
            }

            item {
                AgronomicDisclaimerCard()
            }
        }
    }

    selectedAlert?.let { alert ->
        AlertDetailDialog(
            alert = alert,
            action = actions.filter { it.alertId == alert.id }.maxByOrNull { it.timestampEpochMs },
            viewModel = viewModel,
            onDismiss = { selectedAlert = null },
            onFeedback = { message ->
                feedback = message
                selectedAlert = null
            }
        )
    }
}

@Composable
private fun AlertItemCard(
    alert: IrrigationAlertEntity,
    action: IrrigationActionEntity?,
    onClick: () -> Unit
) {
    val isCritical = alert.severity == "CRITICAL"
    val isActive = AlertLifecycleStatus.isActive(alert.status)
    val timeFormatted = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date(alert.createdEpochMs))
    val statusColor = when {
        isCritical && isActive -> CriticalRed
        isActive -> WarningOrange
        AlertLifecycleStatus.isAttended(alert.status) -> MaterialTheme.colorScheme.primary
        else -> SuccessGreen
    }
    val statusLabel = statusLabel(alert.status)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, statusColor.copy(alpha = 0.5f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier.size(36.dp).clip(CircleShape).background(statusColor.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = when {
                                isActive && isCritical -> Icons.Default.Warning
                                isActive -> Icons.Default.WaterDrop
                                else -> Icons.Default.CheckCircle
                            },
                            contentDescription = null,
                            tint = statusColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(alert.plotName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                        Text("$timeFormatted · ${alert.depthCm} cm · ${alert.severity}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Surface(shape = RoundedCornerShape(8.dp), color = statusColor.copy(alpha = 0.14f)) {
                    Text(
                        text = statusLabel,
                        color = statusColor,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text(alert.message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface, lineHeight = 18.sp)

            if (action != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    "Decisión: ${actionLabel(action.actionType)} · ${action.userName}" +
                        if (action.attendedWithin24h) " · ✓ < 24 h" else "",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
            }
            if (alert.reminderEnabled == true) {
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = WarningOrange, modifier = Modifier.size(12.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Recordatorio cada ${alert.reminderIntervalHours ?: 12} h", fontSize = 10.sp, color = WarningOrange)
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text("Toca para ver el historial y gestionar el ciclo de vida.", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun AlertDetailDialog(
    alert: IrrigationAlertEntity,
    action: IrrigationActionEntity?,
    viewModel: AgroSmartViewModel,
    onDismiss: () -> Unit,
    onFeedback: (String) -> Unit
) {
    val eventsFlow = remember(alert.id) { viewModel.getAlertEvents(alert.id) }
    val events by eventsFlow.collectAsState(initial = emptyList())
    val isActive = AlertLifecycleStatus.isActive(alert.status)

    var selectedActionType by remember(alert.id) { mutableStateOf(ActionType.IRRIGATED) }
    var notesText by remember(alert.id) { mutableStateOf(alert.observations ?: "") }
    var reminderEnabled by remember(alert.id) { mutableStateOf(alert.reminderEnabled == true) }
    var reminderHours by remember(alert.id) { mutableIntStateOf(alert.reminderIntervalHours ?: 12) }
    var error by remember(alert.id) { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text("Alerta · ${alert.plotName}", fontWeight = FontWeight.Bold)
                Text("${alert.depthCm} cm · ${alert.severity} · ${statusLabel(alert.status)}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(alert.message, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "Lectura: ${alert.currentMoisturePercent}% · mínimo: ${alert.thresholdPercent}% · creada: " +
                                SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date(alert.createdEpochMs)),
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        alert.statusReason?.let {
                            Text(it, fontSize = 10.sp, color = MaterialTheme.colorScheme.secondary)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text("Historial del ciclo de vida", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                if (events.isEmpty()) {
                    Text("Sin eventos registrados.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    events.forEach { event ->
                        AlertEventRow(event)
                    }
                }

                if (alert.reminderEnabled == true || isActive) {
                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider()
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Recordatorio local", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            Text("Se repite mientras la alerta siga activa.", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = reminderEnabled, onCheckedChange = {
                            reminderEnabled = it
                            viewModel.setAlertReminder(alert.id, it, reminderHours)
                        })
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        listOf(6, 12, 24, 48).forEach { hours ->
                            FilterChip(
                                selected = reminderHours == hours,
                                onClick = {
                                    reminderHours = hours
                                    viewModel.setAlertReminder(alert.id, reminderEnabled, hours)
                                },
                                label = { Text("${hours} h", fontSize = 10.sp) }
                            )
                        }
                    }
                    TextButton(onClick = {
                        viewModel.sendAlertReminder(alert.id)
                        onFeedback("Recordatorio enviado como notificación y SMS simulado.")
                    }) { Text("Enviar recordatorio ahora", fontSize = 11.sp) }
                }

                if (isActive) {
                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider()
                    Text("Registrar decisión", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    ActionType.values().forEach { type ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth().clickable { selectedActionType = type }.padding(vertical = 2.dp)
                        ) {
                            RadioButton(
                                selected = selectedActionType == type,
                                onClick = { selectedActionType = type },
                                colors = RadioButtonDefaults.colors(selectedColor = MaterialTheme.colorScheme.primary)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(type.label, fontSize = 13.sp)
                        }
                    }
                    OutlinedTextField(
                        value = notesText,
                        onValueChange = { notesText = it },
                        label = { Text("Observaciones") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    error?.let { Text(it, color = CriticalRed, fontSize = 11.sp) }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = {
                                viewModel.markAlertInReview(alert.id, notesText.trim())
                                onFeedback("Alerta marcada en revisión.")
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("En revisión", fontSize = 11.sp) }
                        Button(
                            onClick = {
                                viewModel.registerIrrigationDecision(alert.id, alert.plotId, selectedActionType, notesText.trim())
                                onFeedback("Decisión guardada: ${alert.plotName} · ${selectedActionType.label}.")
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Guardar decisión", fontSize = 11.sp) }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = {
                                viewModel.closeAlert(alert.id, recovered = true, observations = notesText.trim())
                                onFeedback("Alerta cerrada como recuperada.")
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Recuperada", fontSize = 11.sp) }
                        OutlinedButton(
                            onClick = {
                                viewModel.closeAlert(alert.id, recovered = false, observations = notesText.trim())
                                onFeedback("Alerta cerrada.")
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Cerrar alerta", fontSize = 11.sp) }
                    }
                } else {
                    if (action != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Decisión registrada: ${actionLabel(action.actionType)} por ${action.userName}", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                        if (action.observations.isNotBlank()) {
                            Text("Observaciones: ${action.observations}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Cerrar") } }
    )
}

@Composable
private fun AlertEventRow(event: AlertEventEntity) {
    val color = when {
        AlertLifecycleStatus.isActive(event.toStatus) -> WarningOrange
        AlertLifecycleStatus.isAttended(event.toStatus) -> MaterialTheme.colorScheme.primary
        else -> SuccessGreen
    }
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.Top) {
        Box(modifier = Modifier.padding(top = 4.dp).size(7.dp).clip(CircleShape).background(color))
        Spacer(modifier = Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                "${statusLabel(event.fromStatus ?: "—")} → ${statusLabel(event.toStatus)}",
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = color
            )
            Text(
                SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date(event.timestampEpochMs)) +
                    (event.userName?.let { " · $it" } ?: ""),
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (event.observations.isNotBlank()) {
                Text(event.observations, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

private fun statusLabel(status: String?): String = when (status) {
    null -> "—"
    AlertLifecycleStatus.DETECTED -> "Detectada"
    AlertLifecycleStatus.PENDING -> "Pendiente"
    AlertLifecycleStatus.IN_REVIEW -> "En revisión"
    AlertLifecycleStatus.ATTENDED -> "Atendida"
    AlertLifecycleStatus.RECOVERED -> "Recuperada"
    AlertLifecycleStatus.CLOSED -> "Cerrada"
    AlertLifecycleStatus.LEGACY_REVIEWED -> "Revisada"
    AlertLifecycleStatus.LEGACY_DISMISSED -> "Descartada"
    else -> status
}

private fun actionLabel(actionType: String): String = when (actionType) {
    "IRRIGATED" -> "Regué"
    "NOT_IRRIGATED" -> "No regué"
    else -> "Pendiente de revisión"
}
