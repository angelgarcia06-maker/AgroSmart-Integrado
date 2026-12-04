package com.agrosmart.field.domain.rules

import com.agrosmart.field.data.local.entity.AlertLifecycleStatus
import com.agrosmart.field.data.local.entity.IrrigationAlertEntity
import com.agrosmart.field.data.local.entity.IrrigationThresholdEntity
import com.agrosmart.field.data.local.entity.SensorReadingEntity

/**
 * Motor puro de reglas de riego. No conoce Android ni Room para poder probarse
 * con JUnit sin emulador.
 */
class IrrigationRulesEngine {

    data class EvaluationResult(
        val shouldGenerateAlert: Boolean,
        val alertToCreate: IrrigationAlertEntity? = null,
        val shouldRecover: Boolean = false,
        val reason: String
    )

    /**
     * Evalúa una lectura contra el umbral configurado.
     *
     * @param consecutiveReadingsBelow lecturas consecutivas por debajo del umbral,
     * incluyendo la actual. Se usa para el parámetro de persistencia.
     */
    fun evaluateReading(
        reading: SensorReadingEntity,
        threshold: IrrigationThresholdEntity?,
        plotName: String,
        existingPendingAlert: IrrigationAlertEntity?,
        consecutiveReadingsBelow: Int = 1
    ): EvaluationResult {
        if (threshold == null) {
            return EvaluationResult(
                shouldGenerateAlert = false,
                reason = "No existe umbral configurado para parcela ${reading.plotId} y profundidad ${reading.depthCm} cm."
            )
        }

        val moisture = reading.soilMoisturePercent
        if (moisture < 0.0 || moisture > 100.0 || moisture.isNaN()) {
            return EvaluationResult(
                shouldGenerateAlert = false,
                reason = "Lectura inválida: porcentaje de humedad fuera del rango 0-100% ($moisture%)."
            )
        }

        val minThreshold = threshold.minMoisturePercent
        val hysteresis = (threshold.hysteresisPercent ?: 1.0).coerceIn(0.0, 10.0)
        val persistence = (threshold.persistenceReadings ?: 1).coerceAtLeast(1)

        // Recuperación: la humedad vuelve por encima del mínimo + histéresis.
        if (existingPendingAlert != null && moisture >= minThreshold + hysteresis) {
            return EvaluationResult(
                shouldGenerateAlert = false,
                shouldRecover = true,
                reason = "Humedad recuperada ($moisture% ≥ ${minThreshold + hysteresis}%). La alerta activa puede cerrarse como RECOVERED."
            )
        }

        if (moisture < minThreshold) {
            if (existingPendingAlert != null) {
                return EvaluationResult(
                    shouldGenerateAlert = false,
                    reason = "Alerta omitida: ya existe una alerta activa para ${plotName} a ${reading.depthCm} cm. Se actualizará su última lectura sin duplicar notificación."
                )
            }
            if (consecutiveReadingsBelow < persistence) {
                return EvaluationResult(
                    shouldGenerateAlert = false,
                    reason = "Lectura baja ($moisture%) pero se requieren $persistence lecturas consecutivas para confirmar la alerta."
                )
            }

            val severity = if (moisture < minThreshold - 4.0) "CRITICAL" else "WARNING"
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
                status = AlertLifecycleStatus.DETECTED,
                createdEpochMs = reading.timestampEpochMs,
                updatedEpochMs = reading.timestampEpochMs,
                lastReadingEpochMs = reading.timestampEpochMs,
                readingSource = reading.source,
                groupKey = "${reading.plotId}-${reading.depthCm}",
                statusReason = "Lectura por debajo del umbral mínimo configurado."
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
     * Adherencia: alertas decisivas atendidas dentro de 24 h / alertas decisivas.
     * Las decisiones PENDING_REVIEW no cuentan como atención.
     */
    fun calculateAdherence(
        actionsCount: Int,
        actionsWithin24hCount: Int
    ): Double {
        if (actionsCount <= 0) return 0.0
        val percentage = (actionsWithin24hCount.toDouble() / actionsCount.toDouble()) * 100.0
        return (percentage * 10).toInt() / 10.0
    }

    /**
     * Disponibilidad de telemetría: lecturas recibidas / esperadas * 100.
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
     * Valida que los umbrales estén dentro de límites físicos (0-100%) y min < max.
     */
    fun isValidThreshold(min: Double, max: Double): Boolean {
        return !min.isNaN() && !max.isNaN() && min in 0.0..100.0 && max in 0.0..100.0 && min < max
    }

    /**
     * Calcula el volumen de riego recomendado a partir de la lámina y superficie.
     * Devuelve null si los datos no son válidos; nunca inventa un valor.
     */
    fun calculateWaterVolume(litersPerPlant: Double?, plants: Int?, areaHectares: Double?): Double? {
        if (litersPerPlant == null || plants == null || areaHectares == null) return null
        if (litersPerPlant <= 0.0 || plants <= 0 || areaHectares <= 0.0) return null
        return litersPerPlant * plants / 1000.0
    }
}
