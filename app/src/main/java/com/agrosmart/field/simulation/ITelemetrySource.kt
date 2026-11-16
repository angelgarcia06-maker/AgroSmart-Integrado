package com.agrosmart.field.simulation

import com.agrosmart.field.data.local.entity.SensorReadingEntity
import kotlinx.coroutines.flow.Flow

/**
 * Common abstraction for telemetry ingestion.
 * Can be implemented by local simulation, or in the future by MQTT/HTTP Spring Boot IoT backend.
 */
interface ITelemetrySource {
    val incomingReadingsFlow: Flow<SensorReadingEntity>

    suspend fun generateRealisticReading(plotId: String, depthCm: Int): SensorReadingEntity
    suspend fun setCustomMoistureReading(plotId: String, depthCm: Int, moistureValue: Double): SensorReadingEntity
    suspend fun forceLowMoistureReading(plotId: String, depthCm: Int, moistureValue: Double = 22.5): SensorReadingEntity
    suspend fun restoreNormalMoistureReading(plotId: String, depthCm: Int, moistureValue: Double = 33.0): SensorReadingEntity
    suspend fun simulateSensorDisconnect(sensorId: String, plotId: String)
    suspend fun restoreSensorConnection(sensorId: String, plotId: String)
}

