package com.agrosmart.field.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Origen de una lectura. Permite distinguir datos sembrados de demostración,
 * simulador local, prototipo Wokwi, registros manuales y sensores físicos futuros.
 */
object ReadingSource {
    const val DEMO_SEED = "DEMO_SEED"
    const val LOCAL_SIMULATOR = "LOCAL_SIMULATOR"
    const val WOKWI = "WOKWI"
    const val MANUAL = "MANUAL"
    const val PHYSICAL_SENSOR = "PHYSICAL_SENSOR"
}

/** Origen de un registro de consumo de agua. */
object WaterSource {
    const val MANUAL = "MANUAL"
    const val ESTIMATED = "ESTIMATED"
    const val MEASURED = "MEASURED"
}

/** Ciclo de vida de una alerta. Los valores históricos PENDING/REVIEWED/DISMISSED se conservan. */
object AlertLifecycleStatus {
    const val DETECTED = "DETECTED"
    const val PENDING = "PENDING"
    const val IN_REVIEW = "IN_REVIEW"
    const val ATTENDED = "ATTENDED"
    const val RECOVERED = "RECOVERED"
    const val CLOSED = "CLOSED"

    // Compatibilidad con datos de versiones anteriores.
    const val LEGACY_REVIEWED = "REVIEWED"
    const val LEGACY_DISMISSED = "DISMISSED"

    val activeStates = setOf(DETECTED, PENDING, IN_REVIEW)
    val attentionStates = setOf(ATTENDED, LEGACY_REVIEWED)
    val closedStates = setOf(RECOVERED, CLOSED, LEGACY_DISMISSED)

    fun isActive(status: String): Boolean = status in activeStates
    fun isAttended(status: String): Boolean = status in attentionStates
}

@Entity(tableName = "users")
data class UserEntity(
    @PrimaryKey val id: String,
    val name: String,
    val role: String, // PRODUCER, TECHNICIAN
    val organization: String,
    val phone: String,
    val assignedPlotsCsv: String // e.g. "P-01,P-02"
)

@Entity(tableName = "plots")
data class PlotEntity(
    @PrimaryKey val id: String,
    val name: String,
    val sector: String, // e.g. "Tambogrande, Piura"
    val cropType: String, // MANGO_KENT, MANGO_EDWARD
    val areaHectares: Double,
    val irrigationType: String, // DRIP, GRAVITY
    val producerId: String,
    val producerName: String,
    val monitoringStatus: String, // ACTIVE, IN_REVIEW, INACTIVE
    // Coordenadas opcionales: nunca se inventan. Solo se guardan si el técnico las registra.
    val latitude: Double? = null,
    val longitude: Double? = null,
    val photoPath: String? = null,
    val notes: String? = null,
    val locationSource: String? = null
)

@Entity(
    tableName = "sensors",
    foreignKeys = [
        ForeignKey(
            entity = PlotEntity::class,
            parentColumns = ["id"],
            childColumns = ["plotId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["plotId"])]
)
data class SensorEntity(
    @PrimaryKey val id: String,
    val plotId: String,
    val depthCm: Int, // 30 or 60
    val status: String, // ACTIVE, DISCONNECTED
    val lastTransmissionEpochMs: Long,
    val expectedIntervalMinutes: Int = 30,
    val expectedReadingsCount: Int = 48,
    val receivedReadingsCount: Int = 47,
    val deviceType: String? = null,
    val stationId: String? = null,
    val lastErrorAtEpochMs: Long? = null,
    val lastErrorDetail: String? = null
)

@Entity(
    tableName = "sensor_readings",
    foreignKeys = [
        ForeignKey(
            entity = SensorEntity::class,
            parentColumns = ["id"],
            childColumns = ["sensorId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["sensorId"]),
        Index(value = ["plotId"]),
        Index(value = ["timestampEpochMs"]),
        Index(value = ["plotId", "depthCm", "timestampEpochMs"])
    ]
)
data class SensorReadingEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sensorId: String,
    val plotId: String,
    val depthCm: Int,
    val soilMoisturePercent: Double,
    val ambientTempCelsius: Double,
    val ambientHumidityPercent: Double,
    val timestampEpochMs: Long,
    val isSimulated: Boolean = true,
    val source: String? = null, // null = lectura histórica previa, tratar como DEMO_SEED
    val quality: String? = null
)

@Entity(
    tableName = "irrigation_thresholds",
    foreignKeys = [
        ForeignKey(
            entity = PlotEntity::class,
            parentColumns = ["id"],
            childColumns = ["plotId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["plotId", "depthCm"], unique = true)]
)
data class IrrigationThresholdEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val plotId: String,
    val depthCm: Int,
    val minMoisturePercent: Double,
    val maxMoisturePercent: Double,
    val updatedEpochMs: Long,
    val updatedBy: String,
    val reason: String,
    val hysteresisPercent: Double? = null,
    val persistenceReadings: Int? = null
)

@Entity(
    tableName = "irrigation_alerts",
    foreignKeys = [
        ForeignKey(
            entity = PlotEntity::class,
            parentColumns = ["id"],
            childColumns = ["plotId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["plotId"]),
        Index(value = ["status"]),
        Index(value = ["createdEpochMs"]),
        Index(value = ["plotId", "depthCm", "status"])
    ]
)
data class IrrigationAlertEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val plotId: String,
    val plotName: String,
    val depthCm: Int,
    val currentMoisturePercent: Double,
    val thresholdPercent: Double,
    val message: String,
    val severity: String, // INFO, WARNING, CRITICAL
    val status: String, // DETECTED, PENDING, IN_REVIEW, ATTENDED, RECOVERED, CLOSED (+ legacy)
    val createdEpochMs: Long,
    val reviewedEpochMs: Long? = null,
    val reviewedBy: String? = null,
    val updatedEpochMs: Long? = null,
    val attendedEpochMs: Long? = null,
    val closedEpochMs: Long? = null,
    val responsible: String? = null,
    val observations: String? = null,
    val lastReadingEpochMs: Long? = null,
    val statusReason: String? = null,
    val readingSource: String? = null,
    val groupKey: String? = null,
    val reminderEnabled: Boolean? = null,
    val reminderIntervalHours: Int? = null,
    val lastReminderEpochMs: Long? = null
)

@Entity(
    tableName = "irrigation_actions",
    foreignKeys = [
        ForeignKey(
            entity = IrrigationAlertEntity::class,
            parentColumns = ["id"],
            childColumns = ["alertId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["alertId"]), Index(value = ["plotId"])]
)
data class IrrigationActionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val alertId: Long,
    val plotId: String,
    val actionType: String, // IRRIGATED, NOT_IRRIGATED, PENDING_REVIEW
    val timestampEpochMs: Long,
    val userId: String,
    val userName: String,
    val observations: String,
    val attendedWithin24h: Boolean,
    val previousStatus: String? = null,
    val newStatus: String? = null
)

@Entity(
    tableName = "alert_events",
    foreignKeys = [
        ForeignKey(
            entity = IrrigationAlertEntity::class,
            parentColumns = ["id"],
            childColumns = ["alertId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["alertId"])]
)
data class AlertEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val alertId: Long,
    val fromStatus: String?,
    val toStatus: String,
    val timestampEpochMs: Long,
    val userId: String?,
    val userName: String?,
    val observations: String
)

@Entity(
    tableName = "water_usage_records",
    foreignKeys = [
        ForeignKey(
            entity = PlotEntity::class,
            parentColumns = ["id"],
            childColumns = ["plotId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["plotId"]), Index(value = ["dateEpochMs"])]
)
data class WaterUsageRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val plotId: String,
    val dateEpochMs: Long,
    val volumeM3: Double,
    val areaHectares: Double,
    val m3PerHectare: Double, // Calculated: volumeM3 / areaHectares
    val notes: String,
    val source: String? = null, // MANUAL, ESTIMATED, MEASURED
    val costPerM3: Double? = null,
    val totalCost: Double? = null,
    val flowRateM3h: Double? = null,
    val durationHours: Double? = null,
    val createdBy: String? = null
)

@Entity(
    tableName = "fruit_discard_records",
    foreignKeys = [
        ForeignKey(
            entity = PlotEntity::class,
            parentColumns = ["id"],
            childColumns = ["plotId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["plotId"]), Index(value = ["dateEpochMs"])]
)
data class FruitDiscardRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val plotId: String,
    val dateEpochMs: Long,
    val discardPercent: Double,
    val reason: String, // WATER_STRESS, FRUIT_CRACKING, OTHER
    val notes: String,
    // null = dato no informado (no equivale a 0 kg).
    val harvestedKg: Double? = null,
    val discardedKg: Double? = null,
    val responsible: String? = null,
    val evidencePath: String? = null,
    val createdAtEpochMs: Long? = null,
    val updatedAtEpochMs: Long? = null
)

@Entity(
    tableName = "connectivity_incidents",
    foreignKeys = [
        ForeignKey(
            entity = SensorEntity::class,
            parentColumns = ["id"],
            childColumns = ["sensorId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["sensorId"]), Index(value = ["plotId"])]
)
data class ConnectivityIncidentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sensorId: String,
    val plotId: String,
    val startedEpochMs: Long,
    val resolvedEpochMs: Long? = null,
    val isResolved: Boolean = false,
    val incidentDetails: String,
    val sensorDepthCm: Int? = null,
    val cause: String? = null
)

@Entity(tableName = "threshold_audit_logs")
data class ThresholdAuditLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val plotId: String,
    val depthCm: Int,
    val oldMin: Double,
    val newMin: Double,
    val oldMax: Double,
    val newMax: Double,
    val reason: String,
    val changedBy: String,
    val timestampEpochMs: Long
)

@Entity(
    tableName = "calendar_events",
    foreignKeys = [
        ForeignKey(
            entity = PlotEntity::class,
            parentColumns = ["id"],
            childColumns = ["plotId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["plotId"]), Index(value = ["dateEpochMs"])]
)
data class CalendarEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val plotId: String,
    val title: String,
    val type: String, // IRRIGATION, INSPECTION, OBSERVATION, ALERT, REMINDER
    val dateEpochMs: Long,
    val notes: String,
    val status: String, // SCHEDULED, DONE, CANCELLED
    val createdEpochMs: Long,
    val createdBy: String,
    val reminderEpochMs: Long? = null,
    val notificationId: Int = 0
)

@Entity(
    tableName = "telemetry_sessions",
    indices = [Index(value = ["plotId"]), Index(value = ["startedEpochMs"])]
)
data class TelemetrySessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val plotId: String,
    val sessionId: String,
    val source: String,
    val stationId: String,
    val startedEpochMs: Long,
    val endedEpochMs: Long? = null,
    val status: String,
    val validMessages: Int = 0,
    val invalidMessages: Int = 0,
    val droppedMessages: Int = 0,
    val lastTelemetryEpochMs: Long? = null
)
