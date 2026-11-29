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
import androidx.compose.material.icons.filled.Engineering
import androidx.compose.material.icons.filled.Grass
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Message
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.SwitchAccount
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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
import com.agrosmart.field.data.local.entity.ThresholdAuditLogEntity
import com.agrosmart.field.presentation.viewmodel.AgroSmartViewModel
import com.agrosmart.field.ui.components.AgronomicDisclaimerCard
import com.agrosmart.field.ui.components.DemoBadge
import com.agrosmart.field.ui.theme.BorderSubtle
import com.agrosmart.field.ui.theme.CardWhite
import com.agrosmart.field.ui.theme.CreamBackground
import com.agrosmart.field.ui.theme.DarkText
import com.agrosmart.field.ui.theme.ForestGreen
import com.agrosmart.field.ui.theme.LeafGreen
import com.agrosmart.field.ui.theme.MutedText
import com.agrosmart.field.ui.theme.WarningOrange
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SettingsScreen(
    viewModel: AgroSmartViewModel,
    onNavigateToLogin: () -> Unit,
    onNavigateToSensors: () -> Unit = {}
) {
    val activeUser by viewModel.activeUser.collectAsState()
    val isWokwiActive by viewModel.isWokwiActive.collectAsState()
    val visiblePlots by viewModel.visiblePlots.collectAsState()
    val wokwiPlotId by viewModel.wokwiPlotId.collectAsState()
    var showWokwiPlots by remember { mutableStateOf(false) }
    val wokwiStatus by viewModel.wokwiStatus.collectAsState()
    val isSimulatorActive by viewModel.isSimulatorActive.collectAsState()
    val smsLog by viewModel.simulatedSmsLog.collectAsState()
    val auditLogs by viewModel.auditLogs.collectAsState()

    var showResetConfirmDialog by remember { mutableStateOf(false) }
    var resetFeedbackMsg by remember { mutableStateOf<String?>(null) }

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
                    text = "Ajustes y Configuración",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = DarkText
                )
                DemoBadge()
            }

            Text(
                text = "Control de perfiles demostrativos, simulador de telemetría y auditoría técnica.",
                style = MaterialTheme.typography.bodyMedium,
                color = MutedText
            )
        }

        // --- Active Profile Card ---
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = CardWhite),
                border = BorderStroke(1.dp, BorderSubtle)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Perfil de Demostración Activo",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = DarkText
                        )
                        Icon(Icons.Default.SwitchAccount, contentDescription = null, tint = ForestGreen)
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(ForestGreen.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (activeUser?.role == "TECHNICIAN") Icons.Default.Engineering else Icons.Default.Grass,
                                contentDescription = null,
                                tint = ForestGreen,
                                modifier = Modifier.size(24.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = activeUser?.name ?: "Usuario Demo",
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = DarkText
                            )
                            Text(
                                text = "${if (activeUser?.role == "TECHNICIAN") "Técnico de Asociación (5 parcelas)" else "Productor Agrícola (2 parcelas)"} · ${activeUser?.organization}",
                                fontSize = 12.sp,
                                color = MutedText
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                val targetId = if (activeUser?.id == "USR-02") "USR-01" else "USR-02"
                                viewModel.switchUser(targetId)
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = if (activeUser?.id == "USR-02") "Cambiar a Productor" else "Cambiar a Técnico",
                                fontSize = 12.sp,
                                color = ForestGreen
                            )
                        }

                        Button(
                            onClick = onNavigateToLogin,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = ForestGreen)
                        ) {
                            Text("Pantalla Inicial", fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.fillMaxWidth().padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Wokwi por MQTT", style = MaterialTheme.typography.titleMedium)
                            Text(wokwiStatus, color = MutedText, fontSize = 12.sp)
                        }
                        Switch(checked = isWokwiActive, onCheckedChange = viewModel::toggleWokwi)
                    }
                    Text("Parcela vinculada", color = MutedText)
                    Box {
                        OutlinedButton(
                            onClick = { showWokwiPlots = true },
                            enabled = visiblePlots.isNotEmpty()
                        ) {
                            Text(visiblePlots.firstOrNull { it.id == wokwiPlotId }?.name ?: "Elegir parcela")
                        }
                        DropdownMenu(expanded = showWokwiPlots, onDismissRequest = { showWokwiPlots = false }) {
                            visiblePlots.forEach { plot ->
                                DropdownMenuItem(text = { Text(plot.name) }, onClick = {
                                    showWokwiPlots = false
                                    viewModel.selectWokwiPlot(plot.id)
                                })
                            }
                        }
                    }
                }
            }
        }

        // --- Simulator Controls Card ---
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = CardWhite),
                border = BorderStroke(1.dp, BorderSubtle)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Simulador de Telemetría IoT",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = DarkText
                            )
                            Text(
                                text = "Generación de datos locales en StateFlow",
                                fontSize = 11.sp,
                                color = MutedText
                            )
                        }

                        Switch(
                            checked = isSimulatorActive,
                            onCheckedChange = { viewModel.toggleSimulator(it) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = LeafGreen
                            )
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Button(
                        onClick = { showResetConfirmDialog = true },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ForestGreen)
                    ) {
                        Icon(Icons.Default.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Restablecer Datos Demo (Nueva Grabación)")
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedButton(
                        onClick = onNavigateToSensors,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Sensors, contentDescription = null, modifier = Modifier.size(18.dp), tint = ForestGreen)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Ver Sensores Demostrativos", color = ForestGreen, fontSize = 13.sp)
                    }

                    resetFeedbackMsg?.let { msg ->
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = msg,
                            fontSize = 11.sp,
                            color = LeafGreen,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        // --- Simulated SMS Log Section ---
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = CardWhite),
                border = BorderStroke(1.dp, BorderSubtle)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Bandeja SMS Simulada",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = DarkText
                        )
                        Icon(Icons.Default.Message, contentDescription = null, tint = LeafGreen)
                    }

                    Text(
                        text = "SMS es el canal mínimo acordado para productores con telefonía básica. Los mensajes mostrados son una simulación local previa a integración con pasarela.",
                        fontSize = 11.sp,
                        color = MutedText
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    if (smsLog.isEmpty()) {
                        Text(
                            text = "No hay mensajes SMS enviados aún. Provoque una alerta para ver la simulación de despacho.",
                            fontSize = 12.sp,
                            color = MutedText
                        )
                    } else {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = CreamBackground,
                            border = BorderStroke(1.dp, BorderSubtle),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = smsLog,
                                fontSize = 11.sp,
                                color = DarkText,
                                lineHeight = 16.sp,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
            }
        }

        // --- Threshold Audit Log History ---
        item {
            Text(
                text = "Bitácora de Auditoría de Umbrales",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = DarkText
            )
        }

        if (auditLogs.isEmpty()) {
            item {
                Text(
                    text = "No se registran cambios de umbral aún. Modifique los umbrales de una parcela para ver el registro.",
                    fontSize = 12.sp,
                    color = MutedText
                )
            }
        } else {
            items(auditLogs, key = { it.id }) { log ->
                AuditLogItemCard(log = log)
            }
        }

        // Project Info & Agronomic Disclaimer
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = CardWhite),
                border = BorderStroke(1.dp, BorderSubtle)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Acerca de AgroSmart Field",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = DarkText
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Versión: v1.0.2 (Demostración Técnica MVP · Piloto Tambogrande)\n" +
                                "Ámbito: Tambogrande, Piura · Valle San Lorenzo\n" +
                                "Datos: Telemetría simulada (sin sensores físicos en esta fase piloto)\n" +
                                "Integraciones futuras: Spring Boot, PostgreSQL, Sensores IoT (LoRaWAN/MQTT), Pasarela SMS/WhatsApp.",
                        fontSize = 11.sp,
                        color = MutedText,
                        lineHeight = 16.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            AgronomicDisclaimerCard()
            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (showResetConfirmDialog) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showResetConfirmDialog = false },
            title = {
                Text("¿Restablecer Datos Demo?", fontWeight = FontWeight.Bold, color = DarkText)
            },
            text = {
                Text(
                    text = "Esta acción devolverá las 5 parcelas, umbrales y sensores a su estado inicial para comenzar una nueva toma de grabación del video.",
                    fontSize = 13.sp,
                    color = MutedText
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.resetDemoData()
                        showResetConfirmDialog = false
                        resetFeedbackMsg = "✓ Datos restablecidos correctamente a su estado inicial."
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ForestGreen)
                ) {
                    Text("Restablecer Ahora")
                }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { showResetConfirmDialog = false }) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
private fun AuditLogItemCard(log: ThresholdAuditLogEntity) {
    val dateStr = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date(log.timestampEpochMs))

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = CardWhite),
        border = BorderStroke(1.dp, BorderSubtle)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${log.plotId} · ${log.depthCm} cm",
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = ForestGreen
                )
                Text(
                    text = dateStr,
                    fontSize = 11.sp,
                    color = MutedText
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Umbral mín: ${log.oldMin}% → ${log.newMin}% | Umbral máx: ${log.oldMax}% → ${log.newMax}%",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = DarkText
            )
            Text(
                text = "Motivo: \"${log.reason}\"",
                fontSize = 11.sp,
                color = MutedText
            )
            Text(
                text = "Modificado por: ${log.changedBy}",
                fontSize = 10.sp,
                color = LeafGreen
            )
        }
    }
}

