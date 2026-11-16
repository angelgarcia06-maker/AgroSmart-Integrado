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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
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
import com.agrosmart.field.data.local.entity.IrrigationActionEntity
import com.agrosmart.field.data.local.entity.IrrigationAlertEntity
import com.agrosmart.field.domain.model.ActionType
import com.agrosmart.field.presentation.viewmodel.AgroSmartViewModel
import com.agrosmart.field.ui.components.AgronomicDisclaimerCard
import com.agrosmart.field.ui.components.DemoBadge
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
fun AlertsScreen(
    viewModel: AgroSmartViewModel
) {
    val pendingAlerts by viewModel.pendingAlerts.collectAsState()
    val allAlerts by viewModel.allAlerts.collectAsState()
    val actions by viewModel.actions.collectAsState()

    var selectedTabIndex by remember { mutableIntStateOf(0) }
    var selectedAlertForAction by remember { mutableStateOf<IrrigationAlertEntity?>(null) }
    var savedDecisionFeedback by remember { mutableStateOf<String?>(null) }

    val reviewedAlerts = allAlerts.filter { it.status == "REVIEWED" }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CreamBackground)
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        // --- Top Bar ---
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp, bottom = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Motor de Alertas",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = DarkText
            )
            DemoBadge()
        }

        Text(
            text = "Alertas de riego generadas por reglas de umbral en tiempo real.",
            style = MaterialTheme.typography.bodyMedium,
            color = MutedText
        )

        Spacer(modifier = Modifier.height(14.dp))

        // --- Tabs: Pendientes vs Historial ---
        TabRow(
            selectedTabIndex = selectedTabIndex,
            containerColor = Color.Transparent,
            contentColor = ForestGreen,
            indicator = { tabPositions ->
                TabRowDefaults.SecondaryIndicator(
                    modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTabIndex]),
                    color = ForestGreen
                )
            }
        ) {
            Tab(
                selected = selectedTabIndex == 0,
                onClick = { selectedTabIndex = 0 },
                text = {
                    Text(
                        text = "Pendientes (${pendingAlerts.size})",
                        fontWeight = if (selectedTabIndex == 0) FontWeight.Bold else FontWeight.Medium,
                        color = if (selectedTabIndex == 0) ForestGreen else MutedText
                    )
                }
            )
            Tab(
                selected = selectedTabIndex == 1,
                onClick = { selectedTabIndex = 1 },
                text = {
                    Text(
                        text = "Historial (${reviewedAlerts.size})",
                        fontWeight = if (selectedTabIndex == 1) FontWeight.Bold else FontWeight.Medium,
                        color = if (selectedTabIndex == 1) ForestGreen else MutedText
                    )
                }
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (selectedTabIndex == 0) {
            // Pending Alerts List
            if (pendingAlerts.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(SuccessLight),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(32.dp))
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "No hay alertas pendientes",
                            fontWeight = FontWeight.Bold,
                            color = DarkText,
                            fontSize = 16.sp
                        )
                        Text(
                            text = "Todas las parcelas están dentro del rango hídrico programado.",
                            color = MutedText,
                            fontSize = 13.sp
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(pendingAlerts, key = { it.id }) { alert ->
                        AlertItemCard(
                            alert = alert,
                            isPending = true,
                            onClick = { selectedAlertForAction = alert }
                        )
                    }
                    item {
                        Spacer(modifier = Modifier.height(8.dp))
                        AgronomicDisclaimerCard()
                    }
                }
            }
        } else {
            // Historial List
            if (reviewedAlerts.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Aún no hay alertas revisadas en el historial.", color = MutedText)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    savedDecisionFeedback?.let { feedback ->
                        item {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = SuccessLight,
                                border = BorderStroke(1.dp, SuccessGreen),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = SuccessGreen,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = feedback,
                                        fontSize = 12.sp,
                                        color = DarkText,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }

                    items(reviewedAlerts, key = { it.id }) { alert ->
                        val action = actions.firstOrNull { it.alertId == alert.id }
                        AlertItemCard(
                            alert = alert,
                            isPending = false,
                            action = action,
                            onClick = {}
                        )
                    }
                    item {
                        Spacer(modifier = Modifier.height(8.dp))
                        AgronomicDisclaimerCard()
                    }
                }
            }
        }
    }

    // --- Decision Modal / Dialog ---
    selectedAlertForAction?.let { alert ->
        var selectedActionType by remember { mutableStateOf(ActionType.IRRIGATED) }
        var notesText by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { selectedAlertForAction = null },
            title = {
                Text(
                    text = "Registrar Decisión de Riego",
                    fontWeight = FontWeight.Bold,
                    color = DarkText
                )
            },
            text = {
                Column {
                    Text(
                        text = alert.plotName,
                        fontWeight = FontWeight.Bold,
                        color = ForestGreen,
                        fontSize = 14.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = alert.message,
                        fontSize = 12.sp,
                        color = MutedText
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "Acción realizada por el productor/técnico:",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        color = DarkText
                    )
                    Spacer(modifier = Modifier.height(6.dp))

                    ActionType.values().forEach { actionType ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedActionType = actionType }
                                .padding(vertical = 4.dp)
                        ) {
                            RadioButton(
                                selected = selectedActionType == actionType,
                                onClick = { selectedActionType = actionType },
                                colors = RadioButtonDefaults.colors(selectedColor = ForestGreen)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = actionType.label,
                                fontSize = 14.sp,
                                color = DarkText
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = notesText,
                        onValueChange = { notesText = it },
                        label = { Text("Observaciones (opcional)") },
                        placeholder = { Text("Ej. Turno de agua aplicado por 3 horas.") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.registerIrrigationDecision(
                            alertId = alert.id,
                            plotId = alert.plotId,
                            actionType = selectedActionType,
                            notes = notesText.trim()
                        )
                        savedDecisionFeedback = "✓ Decisión guardada: ${alert.plotName} (${selectedActionType.label}). Se actualizó el historial y reportes."
                        selectedAlertForAction = null
                        selectedTabIndex = 1 // Switch to Historial to immediately show updated status
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ForestGreen)
                ) {
                    Text("Guardar Decisión")
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedAlertForAction = null }) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
private fun AlertItemCard(
    alert: IrrigationAlertEntity,
    isPending: Boolean,
    action: IrrigationActionEntity? = null,
    onClick: () -> Unit
) {
    val isCritical = alert.severity == "CRITICAL"
    val timeFormatted = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date(alert.createdEpochMs))

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(enabled = isPending, onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = CardWhite),
        border = BorderStroke(
            1.dp,
            if (isCritical) CriticalRed.copy(alpha = 0.5f) else if (isPending) WarningOrange.copy(alpha = 0.5f) else BorderSubtle
        )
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
                            .background(
                                if (isCritical) CriticalLight else if (isPending) WarningLight else SuccessLight
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isCritical) Icons.Default.Warning else if (isPending) Icons.Default.WaterDrop else Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = if (isCritical) CriticalRed else if (isPending) WarningOrange else SuccessGreen,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Column {
                        Text(
                            text = alert.plotName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = DarkText
                        )
                        Text(
                            text = "$timeFormatted · ${alert.depthCm} cm",
                            style = MaterialTheme.typography.labelSmall,
                            color = MutedText
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (isPending) WarningLight else SuccessLight
                ) {
                    Text(
                        text = if (isPending) "PENDIENTE" else "ATENDIDA",
                        color = if (isPending) WarningOrange else SuccessGreen,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = alert.message,
                style = MaterialTheme.typography.bodyMedium,
                color = DarkText,
                lineHeight = 18.sp
            )

            if (!isPending && action != null) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CreamBackground,
                    border = BorderStroke(1.dp, BorderSubtle),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Decisión: ${when (action.actionType) {
                                    "IRRIGATED" -> "Regué"
                                    "NOT_IRRIGATED" -> "No regué"
                                    else -> "Pendiente de revisión"
                                }}",
                                fontWeight = FontWeight.Bold,
                                color = ForestGreen,
                                fontSize = 12.sp
                            )
                            if (action.attendedWithin24h) {
                                Text(
                                    text = "✓ Atendida < 24h",
                                    color = SuccessGreen,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                        if (action.observations.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Obs: ${action.observations}",
                                fontSize = 11.sp,
                                color = MutedText
                            )
                        }
                        Text(
                            text = "Por: ${action.userName}",
                            fontSize = 10.sp,
                            color = MutedText
                        )
                    }
                }
            }

            if (isPending) {
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = onClick,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ForestGreen)
                ) {
                    Text("Registrar Decisión (Regué / No regué)")
                }
            }
        }
    }
}

