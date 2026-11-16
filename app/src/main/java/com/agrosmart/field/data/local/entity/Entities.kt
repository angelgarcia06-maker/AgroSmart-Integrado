package com.agrosmart.field.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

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
    val monitoringStatus: String // ACTIVE, IN_REVIEW, INACTIVE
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
    val receivedReadingsCount: Int = 47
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
    indices = [Index(value = ["sensorId"]), Index(value = ["plotId"]), Index(value = ["timestampEpochMs"])]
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
    val isSimulated: Boolean = true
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
    val reason: String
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
    indices = [Index(value = ["plotId"]), Index(value = ["status"]), Index(value = ["createdEpochMs"])]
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
    val status: String, // PENDING, REVIEWED, DISMISSED
    val createdEpochMs: Long,
    val reviewedEpochMs: Long? = null,
    val reviewedBy: String? = null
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
    val attendedWithin24h: Boolean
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
    indices = [Index(value = ["plotId"])]
)
data class WaterUsageRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val plotId: String,
    val dateEpochMs: Long,
    val volumeM3: Double,
    val areaHectares: Double,
    val m3PerHectare: Double, // Calculated: volumeM3 / areaHectares
    val notes: String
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
    indices = [Index(value = ["plotId"])]
)
data class FruitDiscardRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val plotId: String,
    val dateEpochMs: Long,
    val discardPercent: Double,
    val reason: String, // WATER_STRESS, FRUIT_CRACKING, OTHER
    val notes: String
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
    val incidentDetails: String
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

