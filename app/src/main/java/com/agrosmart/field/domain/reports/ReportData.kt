package com.agrosmart.field.domain.reports

import com.agrosmart.field.data.local.entity.FruitDiscardRecordEntity
import com.agrosmart.field.data.local.entity.IrrigationActionEntity
import com.agrosmart.field.data.local.entity.IrrigationAlertEntity
import com.agrosmart.field.data.local.entity.PlotEntity
import com.agrosmart.field.data.local.entity.SensorReadingEntity
import com.agrosmart.field.data.local.entity.ThresholdAuditLogEntity
import com.agrosmart.field.data.local.entity.WaterUsageRecordEntity
import java.util.Calendar

/** Rangos de reporte disponibles en el centro de reportes. */
enum class ReportRange(val label: String, private val days: Int?) {
    TODAY("Hoy", 1),
    LAST_7_DAYS("7 días", 7),
    LAST_30_DAYS("30 días", 30),
    LAST_90_DAYS("90 días", 90),
    ALL("Todo el historial", null);

    fun toEpochMs(): Long = System.currentTimeMillis()

    fun fromEpochMs(now: Long = System.currentTimeMillis()): Long {
        val d = days ?: return 0L
        return if (d == 1) {
            Calendar.getInstance().apply {
                timeInMillis = now
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
        } else {
            now - d * 24L * 60L * 60L * 1000L
        }
    }
}

data class ReportData(
    val rangeLabel: String,
    val fromEpochMs: Long,
    val toEpochMs: Long,
    val generatedAtEpochMs: Long,
    val plots: List<PlotEntity>,
    val readings: List<SensorReadingEntity>,
    val alerts: List<IrrigationAlertEntity>,
    val actions: List<IrrigationActionEntity>,
    val waterUsage: List<WaterUsageRecordEntity>,
    val discards: List<FruitDiscardRecordEntity>,
    val thresholdChanges: List<ThresholdAuditLogEntity>,
    val telemetrySources: List<String>
) {
    val latestReadings: List<SensorReadingEntity>
        get() = readings.groupBy { "${it.plotId}_${it.depthCm}" }
            .values
            .mapNotNull { list -> list.maxByOrNull { it.timestampEpochMs } }

    val averageMoisture: Double?
        get() {
            val latest = latestReadings.filter { it.soilMoisturePercent in 0.0..100.0 }
            if (latest.isEmpty()) return null
            return roundOne(latest.map { it.soilMoisturePercent }.average())
        }

    val totalWaterM3: Double get() = waterUsage.sumOf { it.volumeM3 }

    val decisiveActions: List<IrrigationActionEntity>
        get() = actions.filter { it.actionType == "IRRIGATED" || it.actionType == "NOT_IRRIGATED" }

    val adherencePercent: Double
        get() = if (decisiveActions.isEmpty()) 0.0
        else roundOne(decisiveActions.count { it.attendedWithin24h } * 100.0 / decisiveActions.size)

    val activeAlerts: Int
        get() = alerts.count { it.status in setOf("DETECTED", "PENDING", "IN_REVIEW") }

    val readingsBySource: Map<String, Int>
        get() = readings.groupingBy { it.source ?: "DEMO_SEED" }.eachCount()

    companion object {
        fun roundOne(value: Double): Double = (value * 10).toInt() / 10.0
    }
}
