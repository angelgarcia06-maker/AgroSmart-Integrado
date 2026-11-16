package com.agrosmart.field.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.agrosmart.field.data.local.entity.ConnectivityIncidentEntity
import com.agrosmart.field.data.local.entity.FruitDiscardRecordEntity
import com.agrosmart.field.data.local.entity.IrrigationActionEntity
import com.agrosmart.field.data.local.entity.IrrigationAlertEntity
import com.agrosmart.field.data.local.entity.IrrigationThresholdEntity
import com.agrosmart.field.data.local.entity.PlotEntity
import com.agrosmart.field.data.local.entity.SensorEntity
import com.agrosmart.field.data.local.entity.SensorReadingEntity
import com.agrosmart.field.data.local.entity.ThresholdAuditLogEntity
import com.agrosmart.field.data.local.entity.UserEntity
import com.agrosmart.field.data.local.entity.WaterUsageRecordEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface UserDao {
    @Query("SELECT * FROM users")
    fun getAllUsers(): Flow<List<UserEntity>>

    @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
    suspend fun getUserById(id: String): UserEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUsers(users: List<UserEntity>)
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

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlots(plots: List<PlotEntity>)

    @Update
    suspend fun updatePlot(plot: PlotEntity)
}

@Dao
interface SensorDao {
    @Query("SELECT * FROM sensors ORDER BY id ASC")
    fun getAllSensors(): Flow<List<SensorEntity>>

    @Query("SELECT * FROM sensors WHERE plotId = :plotId ORDER BY depthCm ASC")
    fun getSensorsForPlot(plotId: String): Flow<List<SensorEntity>>

    @Query("SELECT * FROM sensors WHERE id = :sensorId LIMIT 1")
    suspend fun getSensorById(sensorId: String): SensorEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSensors(sensors: List<SensorEntity>)

    @Update
    suspend fun updateSensor(sensor: SensorEntity)
}

@Dao
interface SensorReadingDao {
    @Query("SELECT * FROM sensor_readings ORDER BY timestampEpochMs DESC")
    fun getAllReadings(): Flow<List<SensorReadingEntity>>

    @Query("SELECT * FROM sensor_readings WHERE plotId = :plotId ORDER BY timestampEpochMs DESC LIMIT :limit")
    fun getLatestReadingsForPlot(plotId: String, limit: Int = 30): Flow<List<SensorReadingEntity>>

    @Query("SELECT * FROM sensor_readings WHERE plotId = :plotId AND depthCm = :depthCm ORDER BY timestampEpochMs DESC LIMIT 1")
    fun getLatestReadingForPlotAndDepth(plotId: String, depthCm: Int): Flow<SensorReadingEntity?>

    @Query("SELECT * FROM sensor_readings WHERE plotId = :plotId AND depthCm = :depthCm ORDER BY timestampEpochMs ASC")
    fun getReadingsHistoryForPlotAndDepth(plotId: String, depthCm: Int): Flow<List<SensorReadingEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReading(reading: SensorReadingEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReadings(readings: List<SensorReadingEntity>)

    @Query("DELETE FROM sensor_readings")
    suspend fun clearAll()
}

@Dao
interface IrrigationThresholdDao {
    @Query("SELECT * FROM irrigation_thresholds")
    fun getAllThresholds(): Flow<List<IrrigationThresholdEntity>>

    @Query("SELECT * FROM irrigation_thresholds WHERE plotId = :plotId")
    fun getThresholdsForPlot(plotId: String): Flow<List<IrrigationThresholdEntity>>

    @Query("SELECT * FROM irrigation_thresholds WHERE plotId = :plotId AND depthCm = :depthCm LIMIT 1")
    suspend fun getThreshold(plotId: String, depthCm: Int): IrrigationThresholdEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertThresholds(thresholds: List<IrrigationThresholdEntity>)

    @Update
    suspend fun updateThreshold(threshold: IrrigationThresholdEntity)
}

@Dao
interface IrrigationAlertDao {
    @Query("SELECT * FROM irrigation_alerts ORDER BY createdEpochMs DESC")
    fun getAllAlerts(): Flow<List<IrrigationAlertEntity>>

    @Query("SELECT * FROM irrigation_alerts WHERE status = 'PENDING' ORDER BY createdEpochMs DESC")
    fun getPendingAlerts(): Flow<List<IrrigationAlertEntity>>

    @Query("SELECT * FROM irrigation_alerts WHERE plotId = :plotId ORDER BY createdEpochMs DESC")
    fun getAlertsForPlot(plotId: String): Flow<List<IrrigationAlertEntity>>

    @Query("SELECT * FROM irrigation_alerts WHERE plotId = :plotId AND depthCm = :depthCm AND status = 'PENDING' LIMIT 1")
    suspend fun findPendingAlertForPlotAndDepth(plotId: String, depthCm: Int): IrrigationAlertEntity?

    @Query("SELECT * FROM irrigation_alerts WHERE id = :alertId LIMIT 1")
    suspend fun getAlertById(alertId: Long): IrrigationAlertEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAlert(alert: IrrigationAlertEntity): Long

    @Update
    suspend fun updateAlert(alert: IrrigationAlertEntity)

    @Query("UPDATE irrigation_alerts SET status = :status, reviewedEpochMs = :reviewedEpochMs, reviewedBy = :reviewedBy WHERE id = :alertId")
    suspend fun updateAlertStatus(alertId: Long, status: String, reviewedEpochMs: Long, reviewedBy: String)
}

@Dao
interface IrrigationActionDao {
    @Query("SELECT * FROM irrigation_actions ORDER BY timestampEpochMs DESC")
    fun getAllActions(): Flow<List<IrrigationActionEntity>>

    @Query("SELECT * FROM irrigation_actions WHERE alertId = :alertId LIMIT 1")
    suspend fun getActionForAlert(alertId: Long): IrrigationActionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAction(action: IrrigationActionEntity): Long
}

@Dao
interface WaterUsageDao {
    @Query("SELECT * FROM water_usage_records ORDER BY dateEpochMs DESC")
    fun getAllWaterUsage(): Flow<List<WaterUsageRecordEntity>>

    @Query("SELECT * FROM water_usage_records WHERE plotId = :plotId ORDER BY dateEpochMs DESC")
    fun getWaterUsageForPlot(plotId: String): Flow<List<WaterUsageRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecord(record: WaterUsageRecordEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecords(records: List<WaterUsageRecordEntity>)
}

@Dao
interface FruitDiscardDao {
    @Query("SELECT * FROM fruit_discard_records ORDER BY dateEpochMs DESC")
    fun getAllDiscardRecords(): Flow<List<FruitDiscardRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecord(record: FruitDiscardRecordEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecords(records: List<FruitDiscardRecordEntity>)
}

@Dao
interface ConnectivityIncidentDao {
    @Query("SELECT * FROM connectivity_incidents ORDER BY startedEpochMs DESC")
    fun getAllIncidents(): Flow<List<ConnectivityIncidentEntity>>

    @Query("SELECT * FROM connectivity_incidents WHERE sensorId = :sensorId AND isResolved = 0 LIMIT 1")
    suspend fun getActiveIncidentForSensor(sensorId: String): ConnectivityIncidentEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertIncident(incident: ConnectivityIncidentEntity): Long

    @Update
    suspend fun updateIncident(incident: ConnectivityIncidentEntity)
}

@Dao
interface ThresholdAuditLogDao {
    @Query("SELECT * FROM threshold_audit_logs ORDER BY timestampEpochMs DESC")
    fun getAllAuditLogs(): Flow<List<ThresholdAuditLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAuditLog(log: ThresholdAuditLogEntity): Long
}

