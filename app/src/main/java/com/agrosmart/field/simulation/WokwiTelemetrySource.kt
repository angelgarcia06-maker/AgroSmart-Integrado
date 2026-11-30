package com.agrosmart.field.simulation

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

internal class WokwiTelemetrySource {
    private val _status = MutableStateFlow("Desactivado")
    val status = _status.asStateFlow()

    // Call on Dispatchers.IO. Cancellation closes the MQTT session.
    suspend fun receive(configuration: WokwiConfiguration, onReading: suspend (WokwiReading) -> Unit) {
        val revision = UUID.randomUUID().toString().replace("-", "")
        val command = with(configuration) {
            "$revision|$binding|$plotId|$min30|$max30|$min60|$max60|$initial30|$initial60".toByteArray()
        }
        try {
            while (currentCoroutineContext().isActive) {
                _status.value = "Conectando con HiveMQ…"
                val incoming = Channel<WokwiReading>(Channel.CONFLATED)
                val client = MqttClient(BROKER, "agro-" + UUID.randomUUID().toString().take(18), MemoryPersistence())
                client.setTimeToWait(6_000)
                try {
                    client.connect(MqttConnectOptions().apply {
                        connectionTimeout = 5
                        keepAliveInterval = 15
                        isCleanSession = true
                    })
                    client.subscribe(TOPIC, 0) { _, message ->
                        if (!message.isRetained) {
                            WokwiReading.decode(message.payload, configuration.plotId, revision)
                                ?.let { incoming.trySend(it) }
                        }
                    }
                    _status.value = "Esperando confirmación de Wokwi · ${configuration.plotId}"
                    client.publish(CONFIG_TOPIC, command, 1, false)
                    while (client.isConnected && currentCoroutineContext().isActive) {
                        val reading = withTimeoutOrNull(5_000) { incoming.receive() }
                        if (reading == null) {
                            _status.value = "Esperando confirmación de Wokwi · ${configuration.plotId}"
                            client.publish(CONFIG_TOPIC, command, 1, false)
                        } else {
                            onReading(reading)
                            _status.value = "Umbrales sincronizados · ${reading.mode}"
                        }
                    }
                } catch (error: MqttException) {
                    _status.value = "MQTT no disponible (código ${error.reasonCode}) · reintentando…"
                } finally {
                    incoming.cancel()
                    runCatching { client.disconnectForcibly(0, 0, false) }
                    runCatching { client.close(true) }
                }
                delay(3_000)
            }
        } finally {
            _status.value = "Desactivado"
        }
    }

    companion object {
        private const val BROKER = "tcp://broker.hivemq.com:1883"
        private const val TOPIC = "agrosmart/480870245162689537/telemetry/v2"
        private const val CONFIG_TOPIC = "agrosmart/480870245162689537/config/v2"

        // Room's existing columns are non-null. Wokwi sends no ambient readings.
        const val AMBIENT_UNAVAILABLE = -1.0
    }
}

internal data class WokwiReading(val h30: Double, val h60: Double, val mode: String) {
    companion object {
        private val modes = setOf("MANUAL", "NORMAL", "BAJA", "CRITICA")

        fun decode(payload: ByteArray, plotId: String, revision: String): WokwiReading? {
            if (payload.size > 512) return null
            return try {
                val json = JSONObject(payload.toString(Charsets.UTF_8))
                val h30 = json.getDouble("h30")
                val h60 = json.getDouble("h60")
                val mode = json.getString("mode")
                if (
                    json.optString("station") == "AGROSMART-DEMO-01" &&
                    json.optBoolean("simulated") &&
                    json.optString("plotId") == plotId && json.optString("revision") == revision &&
                    h30 in 0.0..100.0 && h60 in 0.0..100.0 &&
                    mode in modes
                ) WokwiReading(h30, h60, mode) else null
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
    val initial60: Double
)
