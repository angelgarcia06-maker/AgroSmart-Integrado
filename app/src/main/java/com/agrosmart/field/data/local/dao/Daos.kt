package com.agrosmart.field.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.agrosmart.field.data.local.entity.AlertEventEntity
import com.agrosmart.field.data.local.entity.CalendarEventEntity
import com.agrosmart.field.data.local.entity.ConnectivityIncidentEntity
import com.agrosmart.field.data.local.entity.FruitDiscardRecordEntity
import com.agrosmart.field.data.local.entity.IrrigationActionEntity
import com.agrosmart.field.data.local.entity.IrrigationAlertEntity
import com.agrosmart.field.data.local.entity.IrrigationThresholdEntity
import com.agrosmart.field.data.local.entity.PlotEntity
import com.agrosmart.field.data.local.entity.SensorEntity
import com.agrosmart.field.data.local.entity.SensorReadingEntity
import com.agrosmart.field.data.local.entity.TelemetrySessionEntity
import com.agrosmart.field.data.local.entity.ThresholdAuditLogEntity
import com.agrosmart.field.data.local.entity.UserEntity
import com.agrosmart.field.data.local.entity.WaterUsageRecordEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface UserDao {
    @Query("SELECT * FROM users")
    fun getAllUsers(): Flow<List<UserEntity>>

    @Query("SELECT * FROM users ORDER BY id ASC")
    suspend fun getAllUsersSync(): List<UserEntity>

    @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
    suspend fun getUserById(id: String): UserEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUsers(users: List<UserEntity>)

    @Query("DELETE FROM users")
    suspend fun clear()
}

@Dao
interface PlotDao {
    @Query("SELECT * FROM plots ORDER BY id ASC")
    fun getAllPlots(): Flow<List<PlotEntity>>

    @Query("SELECT * FROM plots WHERE id IN (:ids) ORDER BY id ASC")
    fun getPlotsByIds(ids: List<String>): Flow<List<PlotEntity>>

    @Query("SELECT * FROM plots WHERE id = :plotId LIMIT 1")
    fun getPlotById(plotId: String): Flow<PlotEntity?>

    @Query("SELECT * FROM plots WHERE id = :plotId LIMIT 1")
    suspend fun getPlotByIdSync(plotId: String): PlotEntity?

    @Query("SELECT * FROM plots ORDER BY id ASC")
    suspend fun getAllPlotsSync(): List<PlotEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlots(plots: List<PlotEntity>)

    @Update
    suspend fun updatePlot(plot: PlotEntity)

    @Query("DELETE FROM plots")
    suspend fun clear()
}

@Dao
interface SensorDao {
    @Query("SELECT * FROM sensors ORDER BY id ASC")
    fun getAllSensors(): Flow<List<SensorEntity>>

    @Query("SELECT * FROM sensors WHERE plotId = :plotId ORDER BY depthCm ASC")
    fun getSensorsForPlot(plotId: String): Flow<List<SensorEntity>>

    @Query("SELECT * FROM sensors WHERE plotId = :plotId ORDER BY depthCm ASC")
    suspend fun getSensorsForPlotSync(plotId: String): List<SensorEntity>

    @Query("SELECT * FROM sensors WHERE id = :sensorId LIMIT 1")
    suspend fun getSensorById(sensorId: String): SensorEntity?

    @Query("SELECT * FROM sensors ORDER BY id ASC")
    suspend fun getAllSensorsSync(): List<SensorEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSensors(sensors: List<SensorEntity>)

    @Update
    suspend fun updateSensor(sensor: SensorEntity)

    @Query("DELETE FROM sensors")
    suspend fun clear()
}

@Dao
interface SensorReadingDao {
    @Query("SELECT * FROM sensor_readings ORDER BY timestampEpochMs DESC LIMIT :limit")
    fun getAllReadings(limit: Int = 5000): Flow<List<SensorReadingEntity>>

    @Query("SELECT * FROM sensor_readings WHERE plotId = :plotId ORDER BY timestampEpochMs DESC LIMIT :limit")
    fun getLatestReadingsForPlot(plotId: String, limit: Int = 200): Flow<List<SensorReadingEntity>>

    @Query("SELECT * FROM sensor_readings WHERE plotId = :plotId AND depthCm = :depthCm ORDER BY timestampEpochMs DESC LIMIT 1")
    fun getLatestReadingForPlotAndDepth(plotId: String, depthCm: Int): Flow<SensorReadingEntity?>

    @Query("SELECT * FROM sensor_readings WHERE plotId = :plotId AND depthCm = :depthCm ORDER BY timestampEpochMs DESC LIMIT 1")
    suspend fun getLatestReadingForPlotAndDepthSync(plotId: String, depthCm: Int): SensorReadingEntity?

    @Query("SELECT * FROM sensor_readings WHERE plotId = :plotId AND depthCm = :depthCm AND timestampEpochMs BETWEEN :fromEpochMs AND :toEpochMs ORDER BY timestampEpochMs ASC LIMIT :limit")
    fun getReadingsInRange(
        plotId: String,
        depthCm: Int,
        fromEpochMs: Long,
        toEpochMs: Long,
        limit: Int = 2000
    ): Flow<List<SensorReadingEntity>>

    @Query("SELECT * FROM sensor_readings WHERE plotId = :plotId AND depthCm = :depthCm AND timestampEpochMs BETWEEN :fromEpochMs AND :toEpochMs ORDER BY timestampEpochMs ASC LIMIT :limit OFFSET :offset")
    fun getReadingsPaged(
        plotId: String,
        depthCm: Int,
        fromEpochMs: Long,
        toEpochMs: Long,
        limit: Int,
        offset: Int
    ): Flow<List<SensorReadingEntity>>

    @Query("SELECT * FROM sensor_readings WHERE plotId = :plotId AND depthCm = :depthCm ORDER BY timestampEpochMs DESC LIMIT :limit")
    fun getRecentReadingsForPlotAndDepth(plotId: String, depthCm: Int, limit: Int): Flow<List<SensorReadingEntity>>

    @Query("SELECT * FROM sensor_readings WHERE plotId = :plotId AND depthCm = :depthCm ORDER BY timestampEpochMs ASC LIMIT :limit")
    fun getReadingsHistoryForPlotAndDepth(plotId: String, depthCm: Int, limit: Int = 1000): Flow<List<SensorReadingEntity>>

    @Query("SELECT COUNT(*) FROM sensor_readings WHERE plotId = :plotId AND depthCm = :depthCm AND timestampEpochMs BETWEEN :fromEpochMs AND :toEpochMs")
    suspend fun countReadingsInRange(plotId: String, depthCm: Int, fromEpochMs: Long, toEpochMs: Long): Int

    @Query("SELECT MIN(soilMoisturePercent) AS minValue, MAX(soilMoisturePercent) AS maxValue, AVG(soilMoisturePercent) AS avgValue, COUNT(*) AS count FROM sensor_readings WHERE plotId = :plotId AND depthCm = :depthCm AND timestampEpochMs BETWEEN :fromEpochMs AND :toEpochMs")
    fun getAggregate(plotId: String, depthCm: Int, fromEpochMs: Long, toEpochMs: Long): Flow<ReadingAggregate>

    @Query("SELECT * FROM sensor_readings WHERE timestampEpochMs BETWEEN :fromEpochMs AND :toEpochMs AND plotId IN (:plotIds) ORDER BY timestampEpochMs DESC LIMIT :limit")
    fun getReadingsForReport(fromEpochMs: Long, toEpochMs: Long, plotIds: List<String>, limit: Int = 20000): Flow<List<SensorReadingEntity>>

    @Query("SELECT * FROM sensor_readings ORDER BY timestampEpochMs ASC")
    suspend fun getAllReadingsSync(): List<SensorReadingEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReading(reading: SensorReadingEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReadings(readings: List<SensorReadingEntity>)

    @Query("DELETE FROM sensor_readings WHERE timestampEpochMs < :cutoffEpochMs")
    suspend fun pruneOlderThan(cutoffEpochMs: Long): Int

    @Query("DELETE FROM sensor_readings")
    suspend fun clearAll()
}

data class ReadingAggregate(
    val minValue: Double?,
    val maxValue: Double?,
    val avgValue: Double?,
    val count: Int
)

@Dao
interface IrrigationThresholdDao {
    @Query("SELECT * FROM irrigation_thresholds")
    fun getAllThresholds(): Flow<List<IrrigationThresholdEntity>>

    @Query("SELECT * FROM irrigation_thresholds WHERE plotId = :plotId")
    fun getThresholdsForPlot(plotId: String): Flow<List<IrrigationThresholdEntity>>

    @Query("SELECT * FROM irrigation_thresholds WHERE plotId = :plotId AND depthCm = :depthCm LIMIT 1")
    suspend fun getThreshold(plotId: String, depthCm: Int): IrrigationThresholdEntity?

    @Query("SELECT * FROM irrigation_thresholds ORDER BY plotId, depthCm")
    suspend fun getAllThresholdsSync(): List<IrrigationThresholdEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertThresholds(thresholds: List<IrrigationThresholdEntity>)

    @Update
    suspend fun updateThreshold(threshold: IrrigationThresholdEntity)

    @Query("DELETE FROM irrigation_thresholds")
    suspend fun clear()
}

@Dao
interface IrrigationAlertDao {
    @Query("SELECT * FROM irrigation_alerts ORDER BY createdEpochMs DESC")
    fun getAllAlerts(): Flow<List<IrrigationAlertEntity>>

    @Query("SELECT * FROM irrigation_alerts WHERE status IN ('DETECTED','PENDING','IN_REVIEW') ORDER BY createdEpochMs DESC")
    fun getPendingAlerts(): Flow<List<IrrigationAlertEntity>>

    @Query("SELECT * FROM irrigation_alerts WHERE plotId = :plotId ORDER BY createdEpochMs DESC")
    fun getAlertsForPlot(plotId: String): Flow<List<IrrigationAlertEntity>>

    @Query("SELECT * FROM irrigation_alerts WHERE plotId = :plotId AND depthCm = :depthCm AND status IN ('DETECTED','PENDING','IN_REVIEW') ORDER BY createdEpochMs DESC LIMIT 1")
    suspend fun findActiveAlertForPlotAndDepth(plotId: String, depthCm: Int): IrrigationAlertEntity?

    @Query("SELECT * FROM irrigation_alerts WHERE id = :alertId LIMIT 1")
    suspend fun getAlertById(alertId: Long): IrrigationAlertEntity?

    @Query("SELECT * FROM irrigation_alerts ORDER BY createdEpochMs DESC")
    suspend fun getAllAlertsSync(): List<IrrigationAlertEntity>

    @Query("SELECT * FROM irrigation_alerts WHERE createdEpochMs BETWEEN :fromEpochMs AND :toEpochMs AND plotId IN (:plotIds) ORDER BY createdEpochMs DESC")
    fun getAlertsForReport(fromEpochMs: Long, toEpochMs: Long, plotIds: List<String>): Flow<List<IrrigationAlertEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAlert(alert: IrrigationAlertEntity): Long

    @Update
    suspend fun updateAlert(alert: IrrigationAlertEntity)

    @Query("UPDATE irrigation_alerts SET status = :status, reviewedEpochMs = :reviewedEpochMs, reviewedBy = :reviewedBy, updatedEpochMs = :reviewedEpochMs, attendedEpochMs = :attendedEpochMs WHERE id = :alertId")
    suspend fun updateAlertStatus(
        alertId: Long,
        status: String,
        reviewedEpochMs: Long,
        reviewedBy: String,
        attendedEpochMs: Long? = null
    )

    @Query("DELETE FROM irrigation_alerts")
    suspend fun clear()
}

@Dao
interface IrrigationActionDao {
    @Query("SELECT * FROM irrigation_actions ORDER BY timestampEpochMs DESC")
    fun getAllActions(): Flow<List<IrrigationActionEntity>>

    @Query("SELECT * FROM irrigation_actions WHERE alertId = :alertId ORDER BY timestampEpochMs DESC")
    suspend fun getActionsForAlert(alertId: Long): List<IrrigationActionEntity>

    @Query("SELECT * FROM irrigation_actions WHERE alertId = :alertId ORDER BY timestampEpochMs DESC LIMIT 1")
    suspend fun getActionForAlert(alertId: Long): IrrigationActionEntity?

    @Query("SELECT * FROM irrigation_actions ORDER BY timestampEpochMs ASC")
    suspend fun getAllActionsSync(): List<IrrigationActionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAction(action: IrrigationActionEntity): Long

    @Query("DELETE FROM irrigation_actions")
    suspend fun clear()
}

@Dao
interface AlertEventDao {
    @Query("SELECT * FROM alert_events WHERE alertId = :alertId ORDER BY timestampEpochMs ASC")
    fun getEventsForAlert(alertId: Long): Flow<List<AlertEventEntity>>

    @Query("SELECT * FROM alert_events ORDER BY timestampEpochMs DESC")
    suspend fun getAllEventsSync(): List<AlertEventEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEvent(event: AlertEventEntity): Long

    @Query("DELETE FROM alert_events")
    suspend fun clear()
}

@Dao
interface WaterUsageDao {
    @Query("SELECT * FROM water_usage_records ORDER BY dateEpochMs DESC")
    fun getAllWaterUsage(): Flow<List<WaterUsageRecordEntity>>

    @Query("SELECT * FROM water_usage_records WHERE plotId = :plotId ORDER BY dateEpochMs DESC")
    fun getWaterUsageForPlot(plotId: String): Flow<List<WaterUsageRecordEntity>>

    @Query("SELECT * FROM water_usage_records WHERE dateEpochMs BETWEEN :fromEpochMs AND :toEpochMs AND plotId IN (:plotIds) ORDER BY dateEpochMs DESC")
    fun getWaterUsageForReport(fromEpochMs: Long, toEpochMs: Long, plotIds: List<String>): Flow<List<WaterUsageRecordEntity>>

    @Query("SELECT * FROM water_usage_records ORDER BY dateEpochMs ASC")
    suspend fun getAllWaterUsageSync(): List<WaterUsageRecordEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecord(record: WaterUsageRecordEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecords(records: List<WaterUsageRecordEntity>)

    @Query("DELETE FROM water_usage_records")
    suspend fun clear()
}

@Dao
interface FruitDiscardDao {
    @Query("SELECT * FROM fruit_discard_records ORDER BY dateEpochMs DESC")
    fun getAllDiscardRecords(): Flow<List<FruitDiscardRecordEntity>>

    @Query("SELECT * FROM fruit_discard_records WHERE plotId = :plotId ORDER BY dateEpochMs DESC")
    fun getDiscardRecordsForPlot(plotId: String): Flow<List<FruitDiscardRecordEntity>>

    @Query("SELECT * FROM fruit_discard_records WHERE dateEpochMs BETWEEN :fromEpochMs AND :toEpochMs AND plotId IN (:plotIds) ORDER BY dateEpochMs DESC")
    fun getDiscardRecordsForReport(fromEpochMs: Long, toEpochMs: Long, plotIds: List<String>): Flow<List<FruitDiscardRecordEntity>>

    @Query("SELECT * FROM fruit_discard_records ORDER BY dateEpochMs ASC")
    suspend fun getAllDiscardRecordsSync(): List<FruitDiscardRecordEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecord(record: FruitDiscardRecordEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecords(records: List<FruitDiscardRecordEntity>)

    @Query("DELETE FROM fruit_discard_records")
    suspend fun clear()
}

@Dao
interface ConnectivityIncidentDao {
    @Query("SELECT * FROM connectivity_incidents ORDER BY startedEpochMs DESC")
    fun getAllIncidents(): Flow<List<ConnectivityIncidentEntity>>

    @Query("SELECT * FROM connectivity_incidents WHERE sensorId = :sensorId AND isResolved = 0 LIMIT 1")
    suspend fun getActiveIncidentForSensor(sensorId: String): ConnectivityIncidentEntity?

    @Query("SELECT * FROM connectivity_incidents ORDER BY startedEpochMs ASC")
    suspend fun getAllIncidentsSync(): List<ConnectivityIncidentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertIncident(incident: ConnectivityIncidentEntity): Long

    @Update
    suspend fun updateIncident(incident: ConnectivityIncidentEntity)

    @Query("DELETE FROM connectivity_incidents")
    suspend fun clear()
}

@Dao
interface ThresholdAuditLogDao {
    @Query("SELECT * FROM threshold_audit_logs ORDER BY timestampEpochMs DESC")
    fun getAllAuditLogs(): Flow<List<ThresholdAuditLogEntity>>

    @Query("SELECT * FROM threshold_audit_logs ORDER BY timestampEpochMs ASC")
    suspend fun getAllAuditLogsSync(): List<ThresholdAuditLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAuditLog(log: ThresholdAuditLogEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAuditLogs(logs: List<ThresholdAuditLogEntity>)

    @Query("DELETE FROM threshold_audit_logs")
    suspend fun clear()
}

@Dao
interface CalendarEventDao {
    @Query("SELECT * FROM calendar_events ORDER BY dateEpochMs ASC")
    fun getAllEvents(): Flow<List<CalendarEventEntity>>

    @Query("SELECT * FROM calendar_events WHERE plotId = :plotId ORDER BY dateEpochMs ASC")
    fun getEventsForPlot(plotId: String): Flow<List<CalendarEventEntity>>

    @Query("SELECT * FROM calendar_events WHERE dateEpochMs BETWEEN :fromEpochMs AND :toEpochMs ORDER BY dateEpochMs ASC")
    fun getEventsInRange(fromEpochMs: Long, toEpochMs: Long): Flow<List<CalendarEventEntity>>

    @Query("SELECT * FROM calendar_events WHERE dateEpochMs BETWEEN :fromEpochMs AND :toEpochMs AND plotId IN (:plotIds) ORDER BY dateEpochMs ASC")
    fun getEventsInRangeForPlots(fromEpochMs: Long, toEpochMs: Long, plotIds: List<String>): Flow<List<CalendarEventEntity>>

    @Query("SELECT * FROM calendar_events ORDER BY dateEpochMs ASC")
    suspend fun getAllEventsSync(): List<CalendarEventEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEvent(event: CalendarEventEntity): Long

    @Update
    suspend fun updateEvent(event: CalendarEventEntity)

    @Query("DELETE FROM calendar_events WHERE id = :eventId")
    suspend fun deleteEvent(eventId: Long)

    @Query("DELETE FROM calendar_events")
    suspend fun clear()
}

@Dao
interface TelemetrySessionDao {
    @Query("SELECT * FROM telemetry_sessions ORDER BY startedEpochMs DESC LIMIT :limit")
    fun getRecentSessions(limit: Int = 50): Flow<List<TelemetrySessionEntity>>

    @Query("SELECT * FROM telemetry_sessions ORDER BY startedEpochMs DESC LIMIT 1")
    suspend fun getLatestSession(): TelemetrySessionEntity?

    @Query("SELECT * FROM telemetry_sessions WHERE plotId = :plotId ORDER BY startedEpochMs DESC LIMIT 1")
    suspend fun getLatestSessionForPlot(plotId: String): TelemetrySessionEntity?

    @Query("SELECT * FROM telemetry_sessions ORDER BY startedEpochMs ASC")
    suspend fun getAllSessionsSync(): List<TelemetrySessionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: TelemetrySessionEntity): Long

    @Update
    suspend fun updateSession(session: TelemetrySessionEntity)

    @Query("DELETE FROM telemetry_sessions")
    suspend fun clear()
}
