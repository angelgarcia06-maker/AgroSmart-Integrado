package com.agrosmart.field.domain.rules

import com.agrosmart.field.data.local.entity.IrrigationAlertEntity
import com.agrosmart.field.data.local.entity.IrrigationThresholdEntity
import com.agrosmart.field.data.local.entity.SensorReadingEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class IrrigationRulesEngineTest {

    private lateinit var rulesEngine: IrrigationRulesEngine

    @Before
    fun setUp() {
        rulesEngine = IrrigationRulesEngine()
    }

    @Test
    fun readingBelowThreshold_generatesWarningAlert() {
        val threshold = IrrigationThresholdEntity(
            plotId = "P-01",
            depthCm = 30,
            minMoisturePercent = 28.0,
            maxMoisturePercent = 42.0,
            updatedEpochMs = System.currentTimeMillis(),
            updatedBy = "Ing. Carlos Mendoza",
            reason = "Test"
        )
        val reading = SensorReadingEntity(
            sensorId = "SE-TB-01",
            plotId = "P-01",
            depthCm = 30,
            soilMoisturePercent = 26.5,
            ambientTempCelsius = 29.0,
            ambientHumidityPercent = 55.0,
            timestampEpochMs = System.currentTimeMillis()
        )

        val result = rulesEngine.evaluateReading(
            reading = reading,
            threshold = threshold,
            plotName = "Parcela 01 - El Algarrobo",
            existingPendingAlert = null
        )

        assertTrue(result.shouldGenerateAlert)
        assertNotNull(result.alertToCreate)
        assertEquals("WARNING", result.alertToCreate?.severity)
        assertEquals("PENDING", result.alertToCreate?.status)
        assertTrue(result.alertToCreate?.message?.contains("26.5%") == true)
    }

    @Test
    fun readingSeverelyBelowThreshold_generatesCriticalAlert() {
        val threshold = IrrigationThresholdEntity(
            plotId = "P-01",
            depthCm = 30,
            minMoisturePercent = 28.0,
            maxMoisturePercent = 42.0,
            updatedEpochMs = System.currentTimeMillis(),
            updatedBy = "Ing. Carlos Mendoza",
            reason = "Test"
        )
        val reading = SensorReadingEntity(
            sensorId = "SE-TB-01",
            plotId = "P-01",
            depthCm = 30,
            soilMoisturePercent = 22.0, // < 28.0 - 4.0
            ambientTempCelsius = 31.0,
            ambientHumidityPercent = 45.0,
            timestampEpochMs = System.currentTimeMillis()
        )

        val result = rulesEngine.evaluateReading(
            reading = reading,
            threshold = threshold,
            plotName = "Parcela 01 - El Algarrobo",
            existingPendingAlert = null
        )

        assertTrue(result.shouldGenerateAlert)
        assertEquals("CRITICAL", result.alertToCreate?.severity)
    }

    @Test
    fun readingAboveThreshold_doesNotGenerateAlert() {
        val threshold = IrrigationThresholdEntity(
            plotId = "P-01",
            depthCm = 30,
            minMoisturePercent = 28.0,
            maxMoisturePercent = 42.0,
            updatedEpochMs = System.currentTimeMillis(),
            updatedBy = "Ing. Carlos Mendoza",
            reason = "Test"
        )
        val reading = SensorReadingEntity(
            sensorId = "SE-TB-01",
            plotId = "P-01",
            depthCm = 30,
            soilMoisturePercent = 31.5,
            ambientTempCelsius = 28.0,
            ambientHumidityPercent = 60.0,
            timestampEpochMs = System.currentTimeMillis()
        )

        val result = rulesEngine.evaluateReading(
            reading = reading,
            threshold = threshold,
            plotName = "Parcela 01 - El Algarrobo",
            existingPendingAlert = null
        )

        assertFalse(result.shouldGenerateAlert)
        assertNull(result.alertToCreate)
    }

    @Test
    fun duplicateAlertPrevention_doesNotCreateDuplicateWhenPendingExists() {
        val threshold = IrrigationThresholdEntity(
            plotId = "P-01",
            depthCm = 30,
            minMoisturePercent = 28.0,
            maxMoisturePercent = 42.0,
            updatedEpochMs = System.currentTimeMillis(),
            updatedBy = "Ing. Carlos Mendoza",
            reason = "Test"
        )
        val reading = SensorReadingEntity(
            sensorId = "SE-TB-01",
            plotId = "P-01",
            depthCm = 30,
            soilMoisturePercent = 25.0,
            ambientTempCelsius = 29.0,
            ambientHumidityPercent = 50.0,
            timestampEpochMs = System.currentTimeMillis()
        )
        val existingAlert = IrrigationAlertEntity(
            id = 10,
            plotId = "P-01",
            plotName = "Parcela 01 - El Algarrobo",
            depthCm = 30,
            currentMoisturePercent = 25.5,
            thresholdPercent = 28.0,
            message = "Existing",
            severity = "WARNING",
            status = "PENDING",
            createdEpochMs = System.currentTimeMillis() - 3600_000L
        )

        val result = rulesEngine.evaluateReading(
            reading = reading,
            threshold = threshold,
            plotName = "Parcela 01 - El Algarrobo",
            existingPendingAlert = existingAlert
        )

        assertFalse("Should prevent duplicate alert", result.shouldGenerateAlert)
        assertNull(result.alertToCreate)
        assertTrue(result.reason.contains("ya existe una alerta PENDIENTE"))
    }

    @Test
    fun calculateAdherence_accurateCalculation() {
        // 7 attended within 24h out of 10 total reviewed
        val adherence = rulesEngine.calculateAdherence(
            actionsCount = 10,
            actionsWithin24hCount = 7
        )
        assertEquals(70.0, adherence, 0.01)

        // 0 actions
        val zeroAdherence = rulesEngine.calculateAdherence(0, 0)
        assertEquals(0.0, zeroAdherence, 0.01)
    }

    @Test
    fun readingBelowThreshold_generatesAuditCompliantMessageFormat() {
        val threshold = IrrigationThresholdEntity(
            plotId = "P-02",
            depthCm = 30,
            minMoisturePercent = 28.0,
            maxMoisturePercent = 42.0,
            updatedEpochMs = System.currentTimeMillis(),
            updatedBy = "Ing. Carlos Mendoza",
            reason = "Test"
        )
        val reading = SensorReadingEntity(
            sensorId = "SE-TB-03",
            plotId = "P-02",
            depthCm = 30,
            soilMoisturePercent = 25.4,
            ambientTempCelsius = 29.0,
            ambientHumidityPercent = 55.0,
            timestampEpochMs = System.currentTimeMillis()
        )

        val result = rulesEngine.evaluateReading(
            reading = reading,
            threshold = threshold,
            plotName = "Parcela 02 - Los Mangos",
            existingPendingAlert = null
        )

        assertTrue(result.shouldGenerateAlert)
        val msg = result.alertToCreate?.message ?: ""
        assertTrue("Debe iniciar con Humedad baja", msg.startsWith("Humedad baja — Parcela 02"))
        assertTrue("Debe contener porcentaje actual", msg.contains("25.4%"))
        assertTrue("Debe contener umbral mínimo", msg.contains("28.0%"))
        assertTrue("Debe incluir recomendación prudente", msg.contains("Revisa las condiciones de la parcela antes de decidir si corresponde regar."))
    }

    @Test
    fun readingOutOfBounds_rejectedGracefully() {
        val threshold = IrrigationThresholdEntity(
            plotId = "P-01",
            depthCm = 30,
            minMoisturePercent = 28.0,
            maxMoisturePercent = 42.0,
            updatedEpochMs = System.currentTimeMillis(),
            updatedBy = "Ing. Carlos Mendoza",
            reason = "Test"
        )
        val negativeReading = SensorReadingEntity(
            sensorId = "SE-TB-01",
            plotId = "P-01",
            depthCm = 30,
            soilMoisturePercent = -5.0,
            ambientTempCelsius = 29.0,
            ambientHumidityPercent = 55.0,
            timestampEpochMs = System.currentTimeMillis()
        )

        val result = rulesEngine.evaluateReading(
            reading = negativeReading,
            threshold = threshold,
            plotName = "Parcela 01",
            existingPendingAlert = null
        )

        assertFalse("Humedad negativa no debe generar alerta", result.shouldGenerateAlert)
        assertTrue(result.reason.contains("fuera del rango 0-100%"))
    }

    @Test
    fun thresholdValidation_correctlyValidatesRanges() {
        assertTrue(rulesEngine.isValidThreshold(28.0, 42.0))
        assertFalse(rulesEngine.isValidThreshold(42.0, 28.0)) // min >= max
        assertFalse(rulesEngine.isValidThreshold(30.0, 30.0)) // min == max
        assertFalse(rulesEngine.isValidThreshold(-1.0, 30.0)) // min < 0
        assertFalse(rulesEngine.isValidThreshold(30.0, 105.0)) // max > 100
    }

    @Test
    fun calculateTelemetryAvailability_accurateCalculation() {
        // 47 received of 48 expected -> 97.9%
        val avail = rulesEngine.calculateTelemetryAvailability(47, 48)
        assertEquals(97.9, avail, 0.05)
    }
}

