package com.agrosmart.field.presentation.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SettingsRemote
import androidx.compose.material.icons.filled.Stop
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.agrosmart.field.data.local.preferences.MqttSettings
import com.agrosmart.field.presentation.viewmodel.AgroSmartViewModel
import com.agrosmart.field.simulation.ScenarioState
import com.agrosmart.field.ui.ResponsiveContainer
import com.agrosmart.field.ui.components.AgronomicDisclaimerCard
import com.agrosmart.field.ui.components.DemoBadge
import com.agrosmart.field.ui.theme.SuccessGreen
import com.agrosmart.field.ui.theme.WarningOrange
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DeviceCenterScreen(
    viewModel: AgroSmartViewModel,
    onNavigateBack: () -> Unit
) {
    val visiblePlots by viewModel.visiblePlots.collectAsState()
    val isWokwiActive by viewModel.isWokwiActive.collectAsState()
    val wokwiStatus by viewModel.wokwiStatus.collectAsState()
    val wokwiPlotId by viewModel.wokwiPlotId.collectAsState()
    val scenario by viewModel.wokwiScenarioStatus.collectAsState()
    val mqtt by viewModel.mqttSettings.collectAsState()
    val sessions by viewModel.telemetrySessions.collectAsState()
    val isSimulatorActive by viewModel.isSimulatorActive.collectAsState()

    var broker by remember(mqtt) { mutableStateOf(mqtt.brokerUri) }
    var tls by remember(mqtt) { mutableStateOf(mqtt.tlsEnabled) }
    var username by remember(mqtt) { mutableStateOf(mqtt.username) }
    var password by remember(mqtt) { mutableStateOf(mqtt.password) }
    var feedback by remember { mutableStateOf<String?>(null) }
    var showPassword by remember { mutableStateOf(false) }

    ResponsiveContainer {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onNavigateBack) { Icon(Icons.Default.ArrowBack, contentDescription = "Volver") }
                        Column {
                            Text("Centro de dispositivos", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                            Text("MQTT, Wokwi y sesiones de telemetría", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    DemoBadge()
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
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Devices, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Wokwi por MQTT", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(wokwiStatus, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(checked = isWokwiActive, onCheckedChange = { viewModel.toggleWokwi(it) })
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text("Parcela vinculada", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            visiblePlots.forEach { plot ->
                                FilterChip(
                                    selected = wokwiPlotId == plot.id,
                                    onClick = { viewModel.selectWokwiPlot(plot.id) },
                                    label = { Text(plot.id, fontSize = 11.sp) }
                                )
                            }
                        }
                        Text(
                            "Al cambiar de parcela se descarta la sesión anterior y se exige una nueva revisión válida del firmware. No se aceptan lecturas de otra parcela.",
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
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
                            Icon(Icons.Default.SettingsRemote, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Escenarios del prototipo", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        Text(
                            "El comando sólo se considera confirmado cuando llega telemetría válida con el mismo commandId y modo. Sin ACK, la app muestra NO_ACK.",
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            listOf("NORMAL", "BAJA", "CRITICA", "MANUAL").forEach { mode ->
                                OutlinedButton(
                                    onClick = {
                                        val id = viewModel.requestWokwiScenario(mode)
                                        feedback = if (id == null) "Modo no válido."
                                        else "Comando $mode enviado ($id). Esperando ACK de telemetría."
                                    },
                                    enabled = isWokwiActive,
                                    modifier = Modifier.weight(1f),
                                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 4.dp)
                                ) { Text(mode, fontSize = 9.sp) }
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        val statusColor = when (scenario.status) {
                            ScenarioState.CONFIRMED -> SuccessGreen
                            ScenarioState.NO_ACK -> MaterialTheme.colorScheme.error
                            ScenarioState.SENDING -> WarningOrange
                            ScenarioState.IDLE -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = statusColor.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, statusColor.copy(alpha = 0.5f))
                        ) {
                            Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = when (scenario.status) {
                                        ScenarioState.CONFIRMED -> Icons.Default.CheckCircle
                                        ScenarioState.NO_ACK -> Icons.Default.Error
                                        else -> Icons.Default.Cloud
                                    },
                                    contentDescription = null,
                                    tint = statusColor,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text("${scenario.status} · ${scenario.mode ?: "sin modo"}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = statusColor)
                                    Text(scenario.message, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                        feedback?.let {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(it, fontSize = 10.sp, color = MaterialTheme.colorScheme.secondary)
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
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Broker MQTT", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        Text(
                            "Configuración local. No se incluyen credenciales en el repositorio. La contraseña se guarda en DataStore local sin cifrado adicional; usa TLS y un broker de prueba.",
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(broker, { broker = it }, label = { Text("URI del broker") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Switch(checked = tls, onCheckedChange = { tls = it })
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("TLS (puerto 8883 habitual)", fontSize = 12.sp)
                        }
                        OutlinedTextField(username, { username = it }, label = { Text("Usuario (opcional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(
                            value = password,
                            onValueChange = { password = it },
                            label = { Text("Contraseña (opcional)") },
                            singleLine = true,
                            visualTransformation = if (showPassword) androidx.compose.ui.text.input.VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                OutlinedButton(onClick = { showPassword = !showPassword }) {
                                    Text(if (showPassword) "Ocultar" else "Ver", fontSize = 9.sp)
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = {
                                if (broker.isBlank()) {
                                    feedback = "El broker no puede estar vacío."
                                    return@Button
                                }
                                viewModel.setMqttSettings(
                                    MqttSettings(
                                        brokerUri = broker.trim(),
                                        tlsEnabled = tls,
                                        username = username.trim(),
                                        password = password
                                    )
                                )
                                feedback = "Configuración MQTT guardada. Reinicia Wokwi para reconectar."
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Guardar configuración MQTT") }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Simulador local", modifier = Modifier.weight(1f), fontSize = 12.sp)
                            Switch(checked = isSimulatorActive, onCheckedChange = { viewModel.toggleSimulator(it) })
                        }
                    }
                }
            }

            item {
                Text("Sesiones de telemetría", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }

            if (sessions.isEmpty()) {
                item { Text("Sin sesiones registradas.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            } else {
                items(sessions, key = { it.id }) { session ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${session.plotId} · ${session.source}", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                                Text(session.status, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            }
                            Text(
                                "${SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date(session.startedEpochMs))} · válidas ${session.validMessages} · inválidas ${session.invalidMessages} · descartadas ${session.droppedMessages}",
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            item {
                AgronomicDisclaimerCard()
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}
