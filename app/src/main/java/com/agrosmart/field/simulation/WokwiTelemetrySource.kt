package com.agrosmart.field.simulation

import com.agrosmart.field.data.local.preferences.MqttSettings
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withTimeoutOrNull
import org.eclipse.paho.client.mqttv3.MqttClient
import org.eclipse.paho.client.mqttv3.MqttConnectOptions
import org.eclipse.paho.client.mqttv3.MqttException
import org.eclipse.paho.client.mqttv3.persist.MemoryPersistence
import org.json.JSONException
import org.json.JSONObject
import java.util.UUID
import javax.net.ssl.SSLContext

/**
 * Fuente MQTT del prototipo Wokwi. Mantiene el protocolo v2 existente y añade
 * un canal opcional de escenarios con confirmación por telemetría.
 */
internal class WokwiTelemetrySource {
    private val _status = MutableStateFlow("Desactivado")
    val status = _status.asStateFlow()

    private val _scenarioStatus = MutableStateFlow(WokwiScenarioStatus.idle())
    val scenarioStatus = _scenarioStatus.asStateFlow()

    private val pendingScenario = MutableStateFlow<WokwiScenarioRequest?>(null)

    fun requestScenario(mode: String, requestedBy: String): String? {
        val normalized = mode.trim().uppercase()
        if (normalized !in MODES) return null
        val commandId = UUID.randomUUID().toString().replace("-", "").take(16)
        pendingScenario.value = WokwiScenarioRequest(
            commandId = commandId,
            mode = normalized,
            requestedAtEpochMs = System.currentTimeMillis()
        )
        _scenarioStatus.value = WokwiScenarioStatus(
            commandId = commandId,
            mode = normalized,
            status = ScenarioState.SENDING,
            message = "Comando de escenario enviado. Esperando confirmación del firmware…",
            requestedBy = requestedBy,
            updatedAtEpochMs = System.currentTimeMillis()
        )
        return commandId
    }

    // Llamar en Dispatchers.IO. La cancelación cierra la sesión MQTT.
    suspend fun receive(
        configuration: WokwiConfiguration,
        onReading: suspend (WokwiReading) -> Unit,
        onInvalid: suspend (reason: String) -> Unit = {}
    ) {
        val revision = UUID.randomUUID().toString().replace("-", "")
        val command = with(configuration) {
            "$revision|$binding|$plotId|$min30|$max30|$min60|$max60|$initial30|$initial60".toByteArray()
        }
        val broker = normalizeBroker(configuration.mqtt)
        var lastPublishedScenarioCommand: String? = null

        try {
            while (currentCoroutineContext().isActive) {
                _status.value = "Conectando con broker MQTT…"
                val incoming = Channel<WokwiReading>(Channel.CONFLATED)
                val client = MqttClient(broker, "agro-" + UUID.randomUUID().toString().take(18), MemoryPersistence())
                client.setTimeToWait(6_000)
                try {
                    val options = MqttConnectOptions().apply {
                        connectionTimeout = 6
                        keepAliveInterval = 15
                        isCleanSession = true
                        isAutomaticReconnect = false
                        if (configuration.mqtt.username.isNotBlank()) {
                            userName = configuration.mqtt.username
                            password = configuration.mqtt.password.toCharArray()
                        }
                        if (configuration.mqtt.tlsEnabled) {
                            socketFactory = SSLContext.getInstance("TLS").apply {
                                init(null, null, null)
                            }.socketFactory
                        }
                    }
                    client.connect(options)
                    client.subscribe(TOPIC, 1) { _, message ->
                        if (!message.isRetained) {
                            val decoded = WokwiReading.decode(message.payload, configuration.plotId, revision)
                            if (decoded != null) {
                                incoming.trySend(decoded)
                            } else {
                                // No se bloquea el callback MQTT; el repositorio
                                // contabiliza el mensaje inválido de forma segura.
                                incoming.trySend(WokwiReading.invalid())
                            }
                        }
                    }
                    _status.value = "Esperando confirmación de Wokwi · ${configuration.plotId}"
                    client.publish(CONFIG_TOPIC, command, 1, false)
                    var lastConfigPublish = System.currentTimeMillis()

                    while (client.isConnected && currentCoroutineContext().isActive) {
                        val pending = pendingScenario.value
                        if (pending != null && pending.commandId != lastPublishedScenarioCommand) {
                            val payload = "$revision|$configuration.binding|${configuration.plotId}|${pending.mode}|${pending.commandId}"
                            client.publish(SCENARIO_TOPIC, payload.toByteArray(), 1, false)
                            lastPublishedScenarioCommand = pending.commandId
                            _status.value = "Escenario ${pending.mode} enviado · esperando ACK"
                        }

                        val reading = withTimeoutOrNull(2_000) { incoming.receive() }
                        if (reading == null) {
                            if (System.currentTimeMillis() - lastConfigPublish >= 5_000) {
                                client.publish(CONFIG_TOPIC, command, 1, false)
                                lastConfigPublish = System.currentTimeMillis()
                            }
                            val waiting = pendingScenario.value
                            if (waiting != null && System.currentTimeMillis() - waiting.requestedAtEpochMs > 20_000) {
                                _scenarioStatus.value = WokwiScenarioStatus(
                                    commandId = waiting.commandId,
                                    mode = waiting.mode,
                                    status = ScenarioState.NO_ACK,
                                    message = "Sin ACK del firmware en 20 s. Verifica que el sketch de Wokwi incluya el canal de escenarios.",
                                    requestedBy = _scenarioStatus.value.requestedBy,
                                    updatedAtEpochMs = System.currentTimeMillis()
                                )
                            }
                        } else if (!reading.isValid) {
                            onInvalid("Mensaje MQTT descartado: firma, revisión, parcela o valores inválidos.")
                        } else {
                            val waiting = pendingScenario.value
                            if (waiting != null &&
                                reading.scenarioCommandId == waiting.commandId &&
                                reading.mode == waiting.mode
                            ) {
                                pendingScenario.value = null
                                _scenarioStatus.value = WokwiScenarioStatus(
                                    commandId = waiting.commandId,
                                    mode = waiting.mode,
                                    status = ScenarioState.CONFIRMED,
                                    message = "Escenario ${waiting.mode} confirmado por telemetría válida.",
                                    requestedBy = _scenarioStatus.value.requestedBy,
                                    updatedAtEpochMs = System.currentTimeMillis()
                                )
                                _status.value = "Escenario confirmado · ${reading.mode}"
                            } else if (waiting == null) {
                                _status.value = "Telemetría válida · ${reading.mode}"
                            }
                            onReading(reading)
                        }
                    }
                } catch (error: MqttException) {
                    _status.value = "MQTT no disponible (código ${error.reasonCode}) · reintentando…"
                } catch (error: Exception) {
                    _status.value = "Error MQTT: ${error.message ?: "desconocido"} · reintentando…"
                } finally {
                    incoming.cancel()
                    runCatching { client.disconnectForcibly(0, 0, false) }
                    runCatching { client.close(true) }
                }
                delay(3_000)
            }
        } finally {
            _status.value = "Desactivado"
            _scenarioStatus.value = WokwiScenarioStatus.idle()
        }
    }

    private fun normalizeBroker(settings: MqttSettings): String {
        val raw = settings.brokerUri.trim().ifEmpty { MqttSettings.DEFAULT_BROKER }
        if (!settings.tlsEnabled) return raw
        return when {
            raw.startsWith("ssl://") -> raw
            raw.startsWith("tcp://") -> "ssl://" + raw.removePrefix("tcp://").replace(":1883", ":8883")
            raw.contains("://") -> raw
            else -> "ssl://$raw"
        }
    }

    companion object {
        private const val TOPIC = "agrosmart/480870245162689537/telemetry/v2"
        private const val CONFIG_TOPIC = "agrosmart/480870245162689537/config/v2"
        private const val SCENARIO_TOPIC = "agrosmart/480870245162689537/scenario/v2"

        val MODES = setOf("MANUAL", "NORMAL", "BAJA", "CRITICA")

        // Room's existing columns are non-null. Wokwi sends no ambient readings.
        const val AMBIENT_UNAVAILABLE = -1.0
    }
}

enum class ScenarioState { IDLE, SENDING, CONFIRMED, NO_ACK }

data class WokwiScenarioStatus(
    val commandId: String?,
    val mode: String?,
    val status: ScenarioState,
    val message: String,
    val requestedBy: String?,
    val updatedAtEpochMs: Long
) {
    companion object {
        fun idle() = WokwiScenarioStatus(
            commandId = null,
            mode = null,
            status = ScenarioState.IDLE,
            message = "Sin comando de escenario.",
            requestedBy = null,
            updatedAtEpochMs = System.currentTimeMillis()
        )
    }
}

internal data class WokwiScenarioRequest(
    val commandId: String,
    val mode: String,
    val requestedAtEpochMs: Long
)

internal data class WokwiReading(
    val h30: Double,
    val h60: Double,
    val mode: String,
    val station: String,
    val revision: String,
    val scenarioCommandId: String?,
    val simulated: Boolean,
    val valid: Boolean = true
) {
    val isValid: Boolean
        get() = valid && h30 in 0.0..100.0 && h60 in 0.0..100.0 && mode in WokwiTelemetrySource.MODES

    companion object {
        fun invalid() = WokwiReading(
            h30 = -1.0,
            h60 = -1.0,
            mode = "INVALID",
            station = "",
            revision = "",
            scenarioCommandId = null,
            simulated = false,
            valid = false
        )

        fun decode(payload: ByteArray, plotId: String, revision: String): WokwiReading? {
            if (payload.isEmpty() || payload.size > 512) return null
            return try {
                val json = JSONObject(payload.toString(Charsets.UTF_8))
                val h30 = json.getDouble("h30")
                val h60 = json.getDouble("h60")
                val mode = json.getString("mode")
                if (
                    json.optString("station") == "AGROSMART-DEMO-01" &&
                    json.optBoolean("simulated") &&
                    json.optString("plotId") == plotId &&
                    json.optString("revision") == revision &&
                    h30 in 0.0..100.0 && h60 in 0.0..100.0 &&
                    mode in WokwiTelemetrySource.MODES
                ) {
                    WokwiReading(
                        h30 = h30,
                        h60 = h60,
                        mode = mode,
                        station = json.optString("station"),
                        revision = json.optString("revision"),
                        scenarioCommandId = json.optString("scenarioCommandId").takeIf { it.isNotBlank() },
                        simulated = true
                    )
                } else {
                    null
                }
            } catch (_: JSONException) {
                null
            }
        }
    }
}

internal data class WokwiConfiguration(
    val plotId: String,
    val binding: String,
    val min30: Double,
    val max30: Double,
    val min60: Double,
    val max60: Double,
    val initial30: Double,
    val initial60: Double,
    val mqtt: MqttSettings
)
