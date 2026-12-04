package com.agrosmart.field.domain.tools

import com.agrosmart.field.data.local.entity.AlertLifecycleStatus
import com.agrosmart.field.data.local.entity.IrrigationAlertEntity
import com.agrosmart.field.data.local.entity.IrrigationThresholdEntity
import com.agrosmart.field.data.local.entity.PlotEntity
import com.agrosmart.field.data.local.entity.SensorReadingEntity
import com.agrosmart.field.data.local.entity.WaterUsageRecordEntity

/**
 * Motor local de observaciones. Es deliberadamente simple y explicable: no usa
 * modelos remotos ni inventa lecturas. Cada conclusión se deriva de datos ya
 * almacenados y muestra la evidencia usada.
 */
object InsightsEngine {

    enum class Severity { INFO, WARNING, CRITICAL }

    data class Insight(
        val title: String,
        val detail: String,
        val severity: Severity,
        val evidenceIds: List<String> = emptyList()
    )

    fun generate(
        plots: List<PlotEntity>,
        readings: List<SensorReadingEntity>,
        thresholds: List<IrrigationThresholdEntity>,
        alerts: List<IrrigationAlertEntity>,
        waterUsage: List<WaterUsageRecordEntity>
    ): List<Insight> {
        if (plots.isEmpty()) return listOf(
            Insight(
                title = "Sin parcelas visibles",
                detail = "No hay parcelas asignadas al perfil activo. Cambia de perfil o revisa la configuración.",
                severity = Severity.INFO
            )
        )

        val result = mutableListOf<Insight>()
        val validReadings = readings.filter { it.soilMoisturePercent in 0.0..100.0 }
        val latestByPlotDepth = validReadings
            .groupBy { it.plotId to it.depthCm }
            .mapValues { (_, list) -> list.maxByOrNull { it.timestampEpochMs }!! }

        plots.forEach { plot ->
            listOf(30, 60).forEach { depth ->
                val reading = latestByPlotDepth[plot.id to depth]
                val threshold = thresholds.firstOrNull { it.plotId == plot.id && it.depthCm == depth }
                when {
                    reading == null -> result += Insight(
                        title = "${plot.name}: sin lectura a $depth cm",
                        detail = "No se ha recibido telemetría válida para esta profundidad. No se asume 0 %.",
                        severity = Severity.INFO,
                        evidenceIds = listOf(plot.id)
                    )
                    threshold == null -> result += Insight(
                        title = "${plot.name}: umbral no configurado a $depth cm",
                        detail = "Hay lectura (${reading.soilMoisturePercent} %) pero falta el umbral; el motor no puede evaluar el riego.",
                        severity = Severity.WARNING,
                        evidenceIds = listOf(plot.id)
                    )
                    reading.soilMoisturePercent < threshold.minMoisturePercent - 4.0 -> result += Insight(
                        title = "${plot.name}: humedad crítica a $depth cm",
                        detail = "Última lectura ${reading.soilMoisturePercent} % frente al mínimo ${threshold.minMoisturePercent} %. Verifica en campo antes de regar.",
                        severity = Severity.CRITICAL,
                        evidenceIds = listOf(plot.id)
                    )
                    reading.soilMoisturePercent < threshold.minMoisturePercent -> result += Insight(
                        title = "${plot.name}: humedad baja a $depth cm",
                        detail = "Última lectura ${reading.soilMoisturePercent} %; mínimo ${threshold.minMoisturePercent} %. Programa una inspección.",
                        severity = Severity.WARNING,
                        evidenceIds = listOf(plot.id)
                    )
                    reading.soilMoisturePercent > threshold.maxMoisturePercent -> result += Insight(
                        title = "${plot.name}: humedad alta a $depth cm",
                        detail = "Última lectura ${reading.soilMoisturePercent} % por encima del máximo ${threshold.maxMoisturePercent} %. Evita riegos innecesarios.",
                        severity = Severity.WARNING,
                        evidenceIds = listOf(plot.id)
                    )
                }
            }
        }

        val activeAlerts = alerts.filter { AlertLifecycleStatus.isActive(it.status) }
        if (activeAlerts.isNotEmpty()) {
            result += Insight(
                title = "${activeAlerts.size} alerta(s) activa(s)",
                detail = "Prioriza las alertas críticas y documenta la decisión tomada en cada parcela.",
                severity = if (activeAlerts.any { it.severity == "CRITICAL" }) Severity.CRITICAL else Severity.WARNING,
                evidenceIds = activeAlerts.map { it.plotId }.distinct()
            )
        }

        if (waterUsage.isNotEmpty()) {
            val average = waterUsage.map { it.m3PerHectare }.average()
            result += Insight(
                title = "Consumo medio registrado: ${roundOne(average)} m³/ha",
                detail = "Calculado con ${waterUsage.size} registro(s). No se compara con una línea base histórica porque aún no existe una campaña previa completa.",
                severity = Severity.INFO
            )
        } else {
            result += Insight(
                title = "Sin registros de consumo de agua",
                detail = "Registra volumen y superficie para poder calcular m³/ha. No se muestra una meta inventada.",
                severity = Severity.INFO
            )
        }

        return result.sortedBy {
            when (it.severity) {
                Severity.CRITICAL -> 0
                Severity.WARNING -> 1
                Severity.INFO -> 2
            }
        }
    }

    private fun roundOne(value: Double): Double = (value * 10).toInt() / 10.0
}
