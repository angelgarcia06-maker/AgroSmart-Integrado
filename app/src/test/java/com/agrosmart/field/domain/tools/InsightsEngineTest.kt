package com.agrosmart.field.domain.tools

import com.agrosmart.field.data.local.entity.IrrigationAlertEntity
import com.agrosmart.field.data.local.entity.IrrigationThresholdEntity
import com.agrosmart.field.data.local.entity.PlotEntity
import com.agrosmart.field.data.local.entity.SensorReadingEntity
import com.agrosmart.field.data.local.entity.WaterUsageRecordEntity
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class InsightsEngineTest {

    private val plot = PlotEntity(
        id = "P-01",
        name = "Parcela 01",
        sector = "Tambogrande",
        cropType = "MANGO_KENT",
        areaHectares = 2.0,
        irrigationType = "DRIP",
        producerId = "USR-01",
        producerName = "Productor",
        monitoringStatus = "ACTIVE"
    )

    private fun reading(moisture: Double, depth: Int = 30, timestamp: Long = 1_000L) = SensorReadingEntity(
        sensorId = "S-01",
        plotId = "P-01",
        depthCm = depth,
        soilMoisturePercent = moisture,
        ambientTempCelsius = 28.0,
        ambientHumidityPercent = 55.0,
        timestampEpochMs = timestamp
    )

    private val threshold = IrrigationThresholdEntity(
        plotId = "P-01",
        depthCm = 30,
        minMoisturePercent = 28.0,
        maxMoisturePercent = 42.0,
        updatedEpochMs = 1_000L,
        updatedBy = "Técnico",
        reason = "Prueba"
    )

    @Test
    fun missingReadingIsReportedAsNoDataNotZero() {
        val insights = InsightsEngine.generate(
            plots = listOf(plot),
            readings = emptyList(),
            thresholds = listOf(threshold),
            alerts = emptyList(),
            waterUsage = emptyList()
        )
        assertTrue(insights.any { it.title.contains("sin lectura") })
        assertTrue(insights.any { it.detail.contains("No se asume 0 %") })
    }

    @Test
    fun criticalReadingProducesCriticalInsight() {
        val insights = InsightsEngine.generate(
            plots = listOf(plot),
            readings = listOf(reading(20.0)),
            thresholds = listOf(threshold),
            alerts = emptyList(),
            waterUsage = emptyList()
        )
        assertTrue(insights.any { it.severity == InsightsEngine.Severity.CRITICAL })
    }

    @Test
    fun activeAlertProducesWarningOrCriticalInsight() {
        val alert = IrrigationAlertEntity(
            id = 1,
            plotId = "P-01",
            plotName = "Parcela 01",
            depthCm = 30,
            currentMoisturePercent = 25.0,
            thresholdPercent = 28.0,
            message = "Humedad baja",
            severity = "CRITICAL",
            status = "DETECTED",
            createdEpochMs = 1_000L
        )
        val insights = InsightsEngine.generate(
            plots = listOf(plot),
            readings = listOf(reading(31.0)),
            thresholds = listOf(threshold),
            alerts = listOf(alert),
            waterUsage = emptyList()
        )
        assertTrue(insights.any { it.title.contains("alerta") })
    }

    @Test
    fun waterUsageCreatesInformationalInsight() {
        val usage = WaterUsageRecordEntity(
            id = 1,
            plotId = "P-01",
            dateEpochMs = 1_000L,
            volumeM3 = 100.0,
            areaHectares = 2.0,
            m3PerHectare = 50.0,
            notes = "Riego"
        )
        val insights = InsightsEngine.generate(
            plots = listOf(plot),
            readings = listOf(reading(31.0)),
            thresholds = listOf(threshold),
            alerts = emptyList(),
            waterUsage = listOf(usage)
        )
        assertTrue(insights.any { it.title.contains("Consumo medio") })
    }
}
