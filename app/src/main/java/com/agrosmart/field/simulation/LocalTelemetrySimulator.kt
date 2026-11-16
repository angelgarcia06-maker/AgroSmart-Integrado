package com.agrosmart.field.simulation

import com.agrosmart.field.data.local.entity.SensorReadingEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlin.random.Random

class LocalTelemetrySimulator : ITelemetrySource {

    private val _incomingReadingsFlow = MutableSharedFlow<SensorReadingEntity>(extraBufferCapacity = 64)
    override val incomingReadingsFlow: Flow<SensorReadingEntity> = _incomingReadingsFlow.asSharedFlow()

    override suspend fun generateRealisticReading(plotId: String, depthCm: Int): SensorReadingEntity {
        val now = System.currentTimeMillis()
        val baseMoisture = if (depthCm == 30) {
            29.0 + Random.nextDouble(-1.5, 2.5)
        } else {
            32.0 + Random.nextDouble(-1.0, 2.0)
        }
        val roundedMoisture = (baseMoisture * 10).toInt() / 10.0
        val temp = ((28.0 + Random.nextDouble(-2.0, 3.5)) * 10).toInt() / 10.0
        val humidity = ((60.0 + Random.nextDouble(-5.0, 8.0)) * 10).toInt() / 10.0

        val sensorId = deriveSensorId(plotId, depthCm)

        val reading = SensorReadingEntity(
            sensorId = sensorId,
            plotId = plotId,
            depthCm = depthCm,
            soilMoisturePercent = roundedMoisture,
            ambientTempCelsius = temp,
            ambientHumidityPercent = humidity,
            timestampEpochMs = now,
            isSimulated = true
        )

        _incomingReadingsFlow.emit(reading)
        return reading
    }

    override suspend fun setCustomMoistureReading(plotId: String, depthCm: Int, moistureValue: Double): SensorReadingEntity {
        val now = System.currentTimeMillis()
        val temp = 29.5
        val humidity = 58.0
        val sensorId = deriveSensorId(plotId, depthCm)
        val roundedMoisture = (moistureValue * 10).toInt() / 10.0

        val reading = SensorReadingEntity(
            sensorId = sensorId,
            plotId = plotId,
            depthCm = depthCm,
            soilMoisturePercent = roundedMoisture,
            ambientTempCelsius = temp,
            ambientHumidityPercent = humidity,
            timestampEpochMs = now,
            isSimulated = true
        )

        _incomingReadingsFlow.emit(reading)
        return reading
    }

    override suspend fun forceLowMoistureReading(plotId: String, depthCm: Int, moistureValue: Double): SensorReadingEntity {
        val now = System.currentTimeMillis()
        val temp = 32.4
        val humidity = 51.0
        val sensorId = deriveSensorId(plotId, depthCm)

        val reading = SensorReadingEntity(
            sensorId = sensorId,
            plotId = plotId,
            depthCm = depthCm,
            soilMoisturePercent = moistureValue,
            ambientTempCelsius = temp,
            ambientHumidityPercent = humidity,
            timestampEpochMs = now,
            isSimulated = true
        )

        _incomingReadingsFlow.emit(reading)
        return reading
    }

    override suspend fun restoreNormalMoistureReading(plotId: String, depthCm: Int, moistureValue: Double): SensorReadingEntity {
        val now = System.currentTimeMillis()
        val temp = 29.1
        val humidity = 64.0
        val sensorId = deriveSensorId(plotId, depthCm)

        val reading = SensorReadingEntity(
            sensorId = sensorId,
            plotId = plotId,
            depthCm = depthCm,
            soilMoisturePercent = moistureValue,
            ambientTempCelsius = temp,
            ambientHumidityPercent = humidity,
            timestampEpochMs = now,
            isSimulated = true
        )

        _incomingReadingsFlow.emit(reading)
        return reading
    }

    override suspend fun simulateSensorDisconnect(sensorId: String, plotId: String) {
        // Will be handled in repository to update SensorEntity status and register incident
    }

    override suspend fun restoreSensorConnection(sensorId: String, plotId: String) {
        // Will be handled in repository to update SensorEntity status and resolve incident
    }

    private fun deriveSensorId(plotId: String, depthCm: Int): String {
        val plotIndex = when (plotId) {
            "P-01" -> 0
            "P-02" -> 1
            "P-03" -> 2
            "P-04" -> 3
            "P-05" -> 4
            else -> 0
        }
        val offset = if (depthCm == 30) 1 else 2
        return "SE-TB-${String.format("%02d", plotIndex * 2 + offset)}"
    }
}

