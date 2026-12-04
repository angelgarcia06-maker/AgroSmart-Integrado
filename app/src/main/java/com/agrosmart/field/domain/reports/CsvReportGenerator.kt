package com.agrosmart.field.domain.reports

import com.agrosmart.field.domain.model.ActionType
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Generador CSV sin dependencias, con escape RFC 4180. */
object CsvReportGenerator {

    fun generate(data: ReportData): String {
        val out = StringBuilder()
        fun row(vararg values: Any?) {
            out.append(values.joinToString(",") { escape(it?.toString() ?: "") }).append("\r\n")
        }

        row("AgroSmart Field - Reporte técnico")
        row("Rango", data.rangeLabel)
        row("Desde", format(data.fromEpochMs))
        row("Hasta", format(data.toEpochMs))
        row("Generado", format(data.generatedAtEpochMs))
        row("Fuentes de telemetría", data.telemetrySources.joinToString(" / "))
        row("Humedad promedio de últimas lecturas (%)", data.averageMoisture ?: "Sin datos")
        row("Adherencia decisiva < 24 h (%)", data.adherencePercent)
        row("Alertas activas", data.activeAlerts)
        row("Consumo total registrado (m³)", data.totalWaterM3)
        row()

        row("RESUMEN POR PARCELA")
        row("Parcela", "Nombre", "Cultivo", "ha", "Última humedad 30 cm", "Última humedad 60 cm", "Alertas activas")
        data.plots.forEach { plot ->
            val r30 = data.latestReadings.firstOrNull { it.plotId == plot.id && it.depthCm == 30 }
            val r60 = data.latestReadings.firstOrNull { it.plotId == plot.id && it.depthCm == 60 }
            row(
                plot.id, plot.name, plot.cropType, plot.areaHectares,
                r30?.soilMoisturePercent ?: "Sin dato",
                r60?.soilMoisturePercent ?: "Sin dato",
                data.alerts.count { it.plotId == plot.id && it.status in activeStatuses }
            )
        }
        row()

        row("LECTURAS")
        row("Parcela", "Profundidad cm", "Humedad %", "Temp. °C", "HR %", "Fecha", "Origen", "Calidad")
        data.readings.forEach { r ->
            row(
                r.plotId, r.depthCm, r.soilMoisturePercent, r.ambientTempCelsius,
                r.ambientHumidityPercent, format(r.timestampEpochMs),
                r.source ?: "DEMO_SEED", r.quality ?: ""
            )
        }
        row()

        row("ALERTAS")
        row("Parcela", "Profundidad cm", "Humedad %", "Umbral %", "Severidad", "Estado", "Creada", "Atendida", "Responsable", "Observaciones")
        data.alerts.forEach { a ->
            row(
                a.plotId, a.depthCm, a.currentMoisturePercent, a.thresholdPercent,
                a.severity, a.status, format(a.createdEpochMs), format(a.attendedEpochMs),
                a.responsible ?: "", a.observations ?: a.statusReason ?: ""
            )
        }
        row()

        row("DECISIONES")
        row("Parcela", "Acción", "Fecha", "Usuario", "Dentro de 24 h", "Observaciones")
        data.actions.forEach { a ->
            val label = runCatching { ActionType.valueOf(a.actionType).label }.getOrDefault(a.actionType)
            row(a.plotId, label, format(a.timestampEpochMs), a.userName, if (a.attendedWithin24h) "Sí" else "No", a.observations)
        }
        row()

        row("CONSUMO DE AGUA")
        row("Parcela", "Fecha", "Volumen m³", "Área ha", "m³/ha", "Costo total", "Origen", "Notas")
        data.waterUsage.forEach { w ->
            row(
                w.plotId, format(w.dateEpochMs), w.volumeM3, w.areaHectares, w.m3PerHectare,
                w.totalCost ?: "", w.source ?: "", w.notes
            )
        }
        row()

        row("DESCARTE DE FRUTA")
        row("Parcela", "Fecha", "Descarte %", "Motivo", "kg cosechados", "kg descartados", "Responsable", "Notas")
        data.discards.forEach { d ->
            row(
                d.plotId, format(d.dateEpochMs), d.discardPercent, d.reason,
                d.harvestedKg ?: "Sin dato", d.discardedKg ?: "Sin dato",
                d.responsible ?: "", d.notes
            )
        }
        row()

        row("CAMBIOS DE UMBRAL")
        row("Parcela", "Profundidad cm", "Mínimo anterior", "Mínimo nuevo", "Máximo anterior", "Máximo nuevo", "Motivo", "Usuario", "Fecha")
        data.thresholdChanges.forEach { t ->
            row(
                t.plotId, t.depthCm, t.oldMin, t.newMin, t.oldMax, t.newMax,
                t.reason, t.changedBy, format(t.timestampEpochMs)
            )
        }
        return out.toString()
    }

    private val activeStatuses = setOf("DETECTED", "PENDING", "IN_REVIEW")

    private fun escape(value: String): String {
        val needsQuotes = value.any { it == ',' || it == '"' || it == '\n' || it == '\r' }
        val escaped = value.replace("\"", "\"\"")
        return if (needsQuotes) "\"$escaped\"" else escaped
    }

    fun format(epochMs: Long?): String {
        if (epochMs == null || epochMs <= 0L) return ""
        return SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date(epochMs))
    }
}
