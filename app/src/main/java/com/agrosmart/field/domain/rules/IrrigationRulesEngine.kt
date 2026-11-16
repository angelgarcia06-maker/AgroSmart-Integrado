package com.agrosmart.field.domain.rules

import com.agrosmart.field.data.local.entity.IrrigationAlertEntity
import com.agrosmart.field.data.local.entity.IrrigationThresholdEntity
import com.agrosmart.field.data.local.entity.SensorReadingEntity

class IrrigationRulesEngine {

    data class EvaluationResult(
        val shouldGenerateAlert: Boolean,
        val alertToCreate: IrrigationAlertEntity? = null,
        val reason: String
    )

    /**
     * Evaluates a sensor reading against configured irrigation threshold.
     * Prevents duplicate alerts if an active PENDING alert already exists for the same plot and depth.
     */
    fun evaluateReading(
        reading: SensorReadingEntity,
        threshold: IrrigationThresholdEntity?,
        plotName: String,
        existingPendingAlert: IrrigationAlertEntity?
    ): EvaluationResult {
        if (threshold == null) {
            return EvaluationResult(
                shouldGenerateAlert = false,
                reason = "No existe umbral configurado para parcela ${reading.plotId} y profundidad ${reading.depthCm} cm."
            )
        }

        val moisture = reading.soilMoisturePercent
        if (moisture < 0.0 || moisture > 100.0) {
            return EvaluationResult(
                shouldGenerateAlert = false,
                reason = "Lectura inválida: porcentaje de humedad fuera del rango 0-100% ($moisture%)."
            )
        }

        val minThreshold = threshold.minMoisturePercent

        // Check if moisture is strictly below minimum threshold
        if (moisture < minThreshold) {
            // Check for duplicate pending alert
            if (existingPendingAlert != null) {
                return EvaluationResult(
                    shouldGenerateAlert = false,
                    reason = "Alerta omitida: ya existe una alerta PENDIENTE activa para ${plotName} a ${reading.depthCm} cm."
                )
            }

            val severity = if (moisture < minThreshold - 4.0) {
                "CRITICAL"
            } else {
                "WARNING"
            }

            val alertPrefix = if (severity == "CRITICAL") "Humedad crítica" else "Humedad baja"
            val message = "$alertPrefix — $plotName. El suelo registra ${moisture}% a ${reading.depthCm} cm; mínimo configurado: ${minThreshold}%. Revisa las condiciones de la parcela antes de decidir si corresponde regar."

            val alert = IrrigationAlertEntity(
                plotId = reading.plotId,
                plotName = plotName,
                depthCm = reading.depthCm,
                currentMoisturePercent = moisture,
                thresholdPercent = minThreshold,
                message = message,
                severity = severity,
                status = "PENDING",
                createdEpochMs = reading.timestampEpochMs
            )

            return EvaluationResult(
                shouldGenerateAlert = true,
                alertToCreate = alert,
                reason = "Humedad ($moisture%) inferior al umbral mínimo ($minThreshold%)."
            )
        }

        return EvaluationResult(
            shouldGenerateAlert = false,
            reason = "Humedad ($moisture%) dentro de los rangos operativos esperados."
        )
    }

    /**
     * Calculates adherence proportion:
     * (alerts attended within 24 hours / total reviewed alerts) * 100
     */
    fun calculateAdherence(
        actionsCount: Int,
        actionsWithin24hCount: Int
    ): Double {
        if (actionsCount == 0) return 0.0
        val percentage = (actionsWithin24hCount.toDouble() / actionsCount.toDouble()) * 100.0
        return (percentage * 10).toInt() / 10.0
    }

    /**
     * Calculates telemetry availability:
     * (received readings / expected readings) * 100
     */
    fun calculateTelemetryAvailability(
        receivedReadings: Int,
        expectedReadings: Int
    ): Double {
        if (expectedReadings == 0) return 0.0
        val ratio = (receivedReadings.toDouble() / expectedReadings.toDouble()) * 100.0
        return minOf(100.0, (ratio * 10).toInt() / 10.0)
    }

    /**
     * Validates that thresholds are within physical limits (0-100%) and min < max.
     */
    fun isValidThreshold(min: Double, max: Double): Boolean {
        return min in 0.0..100.0 && max in 0.0..100.0 && min < max
    }
}

