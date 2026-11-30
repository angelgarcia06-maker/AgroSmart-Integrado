package com.agrosmart.field.data.repository

import android.content.Context
import com.agrosmart.field.data.local.AgroSmartDatabase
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
import com.agrosmart.field.data.local.preferences.DemoPreferences
import com.agrosmart.field.domain.model.ActionType
import com.agrosmart.field.domain.model.UserRole
import com.agrosmart.field.domain.rules.IrrigationRulesEngine
import com.agrosmart.field.notification.LocalNotificationHelper
import com.agrosmart.field.simulation.LocalTelemetrySimulator
import com.agrosmart.field.simulation.WokwiConfiguration
import com.agrosmart.field.simulation.WokwiTelemetrySource
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.util.UUID

class AgroSmartRepository(
    private val database: AgroSmartDatabase,
    private val preferences: DemoPreferences,
    private val rulesEngine: IrrigationRulesEngine,
    private val simulator: LocalTelemetrySimulator,
    private val notificationHelper: LocalNotificationHelper,
    private val scope: CoroutineScope
) {

    val activeUserIdFlow: Flow<String> = preferences.activeUserIdFlow
    val isSimulatorActiveFlow: Flow<Boolean> = preferences.isSimulatorActiveFlow
    val simulatedSmsLogFlow: Flow<String> = preferences.simulatedSmsLogFlow

    private val wokwi = WokwiTelemetrySource()
    private val telemetryMutex = Mutex()
    val isWokwiActiveFlow = preferences.isWokwiActiveFlow
    val wokwiStatus = wokwi.status
    val wokwiPlotIdFlow = combine(preferences.wokwiPlotIdFlow, getVisiblePlotsFlow()) { selected, plots ->
        plots.firstOrNull { it.id == selected }?.id ?: plots.firstOrNull()?.id
    }

    suspend fun setWokwiPlot(plotId: String) {
        if (getVisiblePlotsFlow().first().any { it.id == plotId }) {
            preferences.setWokwiPlot(plotId)
        }
    }

    suspend fun setWokwiActive(active: Boolean) = preferences.setWokwiActive(active)

    init {
        // Guarantee database is seeded if newly opened or empty
        scope.launch(Dispatchers.IO) {
            if (database.plotDao().getPlotByIdSync("P-01") == null) {
                AgroSmartDatabase.populateInitialPilotData(database)
            }
        }
        // Observe simulator incoming readings
        scope.launch(Dispatchers.IO) {
            simulator.incomingReadingsFlow.collect { reading ->
                telemetryMutex.withLock {
                    if (reading.plotId != wokwiPlotIdFlow.first() || !isWokwiActiveFlow.first()) {
                        processIncomingReading(reading)
                    }
                }
            }
        }
        scope.launch(Dispatchers.IO) {
            combine(isWokwiActiveFlow, wokwiPlotIdFlow) { active, plotId ->
                plotId.takeIf { active }
            }.distinctUntilChanged().collectLatest { plotId ->
                if (plotId != null) {
                    val binding = UUID.randomUUID().toString().replace("-", "")
                    // Snapshot once per selection, before accepting any telemetry for this plot.
                    val initial30 = getLatestReadingForPlotAndDepthFlow(plotId, 30).first()
                        ?.soilMoisturePercent?.takeIf { it in 0.0..100.0 } ?: 30.0
                    val initial60 = getLatestReadingForPlotAndDepthFlow(plotId, 60).first()
                        ?.soilMoisturePercent?.takeIf { it in 0.0..100.0 } ?: 30.0
                    getThresholdsForPlotFlow(plotId).map { thresholds ->
                        val at30 = thresholds.firstOrNull { it.depthCm == 30 }
                        val at60 = thresholds.firstOrNull { it.depthCm == 60 }
                        if (at30 == null || at60 == null) null else WokwiConfiguration(
                            plotId = plotId,
                            binding = binding,
                            min30 = at30.minMoisturePercent,
                            max30 = at30.maxMoisturePercent,
                            min60 = at60.minMoisturePercent,
                            max60 = at60.maxMoisturePercent,
                            initial30 = initial30,
                            initial60 = initial60
                        )
                    }.distinctUntilChanged().collectLatest { configuration ->
                        if (configuration != null) {
                            wokwi.receive(configuration) { sample ->
                                telemetryMutex.withLock {
                                    val sensors = getSensorsForPlotFlow(plotId).first()
                                    val sensor30 = sensors.firstOrNull { it.depthCm == 30 } ?: return@withLock
                                    val sensor60 = sensors.firstOrNull { it.depthCm == 60 } ?: return@withLock

                                    val reading30 = SensorReadingEntity(
                                        sensorId = sensor30.id,
                                        plotId = plotId,
                                        depthCm = 30,
                                        soilMoisturePercent = sample.h30,
                                        ambientTempCelsius = WokwiTelemetrySource.AMBIENT_UNAVAILABLE,
                                        ambientHumidityPercent = WokwiTelemetrySource.AMBIENT_UNAVAILABLE,
                                        timestampEpochMs = System.currentTimeMillis(),
                                        isSimulated = true
                                    )
                                    processIncomingReading(reading30)
                                    processIncomingReading(reading30.copy(
                                        sensorId = sensor60.id,
                                        depthCm = 60,
                                        soilMoisturePercent = sample.h60
                                    ))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // --- Users ---
    fun getAllUsers(): Flow<List<UserEntity>> = database.userDao().getAllUsers()

    fun getActiveUserFlow(): Flow<UserEntity?> = combine(
        database.userDao().getAllUsers(),
        activeUserIdFlow
    ) { users, activeId ->
        users.firstOrNull { it.id == activeId } ?: users.firstOrNull()
    }

    suspend fun switchActiveUser(userId: String) {
        preferences.setActiveUserId(userId)
    }

    // --- Plots ---
    fun getVisiblePlotsFlow(): Flow<List<PlotEntity>> = combine(
        database.plotDao().getAllPlots(),
        getActiveUserFlow()
    ) { allPlots, activeUser ->
        if (activeUser == null) {
            allPlots
        } else if (activeUser.role == UserRole.TECHNICIAN.name) {
            allPlots // Technician views all 5 plots
        } else {
            // Producer views only their assigned plots
            val assigned = activeUser.assignedPlotsCsv.split(",").map { it.trim() }
            allPlots.filter { assigned.contains(it.id) }
        }
    }

    fun getAllPlotsFlow(): Flow<List<PlotEntity>> = database.plotDao().getAllPlots()

    fun getPlotByIdFlow(plotId: String): Flow<PlotEntity?> = database.plotDao().getPlotById(plotId)

    // --- Sensors ---
    fun getAllSensorsFlow(): Flow<List<SensorEntity>> = database.sensorDao().getAllSensors()

    fun getSensorsForPlotFlow(plotId: String): Flow<List<SensorEntity>> =
        database.sensorDao().getSensorsForPlot(plotId)

    // --- Readings ---
    fun getAllReadingsFlow(): Flow<List<SensorReadingEntity>> =
        database.sensorReadingDao().getAllReadings()

    fun getLatestReadingsForPlotFlow(plotId: String): Flow<List<SensorReadingEntity>> =
        database.sensorReadingDao().getLatestReadingsForPlot(plotId)

    fun getLatestReadingForPlotAndDepthFlow(plotId: String, depthCm: Int): Flow<SensorReadingEntity?> =
        database.sensorReadingDao().getLatestReadingForPlotAndDepth(plotId, depthCm)

    fun getHistoryForPlotAndDepthFlow(plotId: String, depthCm: Int): Flow<List<SensorReadingEntity>> =
        database.sensorReadingDao().getReadingsHistoryForPlotAndDepth(plotId, depthCm)

    // --- Thresholds ---
    fun getThresholdsForPlotFlow(plotId: String): Flow<List<IrrigationThresholdEntity>> =
        database.irrigationThresholdDao().getThresholdsForPlot(plotId)

    suspend fun updateThreshold(
        plotId: String,
        depthCm: Int,
        newMin: Double,
        newMax: Double,
        reason: String,
        changedBy: String
    ) {
        if (newMin !in 0.0..100.0 || newMax !in 0.0..100.0 || newMin >= newMax) return
        val existing = database.irrigationThresholdDao().getThreshold(plotId, depthCm)
        if (existing != null) {
            val updated = existing.copy(
                minMoisturePercent = newMin,
                maxMoisturePercent = newMax,
                updatedEpochMs = System.currentTimeMillis(),
                updatedBy = changedBy,
                reason = reason
            )
            database.irrigationThresholdDao().updateThreshold(updated)

            // Register audit log
            database.thresholdAuditLogDao().insertAuditLog(
                ThresholdAuditLogEntity(
                    plotId = plotId,
                    depthCm = depthCm,
                    oldMin = existing.minMoisturePercent,
                    newMin = newMin,
                    oldMax = existing.maxMoisturePercent,
                    newMax = newMax,
                    reason = reason,
                    changedBy = changedBy,
                    timestampEpochMs = System.currentTimeMillis()
                )
            )
        }
    }

    fun getAllAuditLogsFlow(): Flow<List<ThresholdAuditLogEntity>> =
        database.thresholdAuditLogDao().getAllAuditLogs()

    // --- Alerts ---
    fun getAllAlertsFlow(): Flow<List<IrrigationAlertEntity>> = database.irrigationAlertDao().getAllAlerts()

    fun getPendingAlertsFlow(): Flow<List<IrrigationAlertEntity>> = database.irrigationAlertDao().getPendingAlerts()

    fun getAlertsForPlotFlow(plotId: String): Flow<List<IrrigationAlertEntity>> =
        database.irrigationAlertDao().getAlertsForPlot(plotId)

    // --- Actions ---
    fun getAllActionsFlow(): Flow<List<IrrigationActionEntity>> = database.irrigationActionDao().getAllActions()

    suspend fun registerIrrigationDecision(
        alertId: Long,
        plotId: String,
        actionType: ActionType,
        observations: String,
        user: UserEntity
    ) {
        val now = System.currentTimeMillis()
        val alert = database.irrigationAlertDao().getAlertById(alertId)
        val attendedWithin24h = if (alert != null) {
            (now - alert.createdEpochMs) <= (24 * 3600_000L)
        } else {
            true
        }

        val action = IrrigationActionEntity(
            alertId = alertId,
            plotId = plotId,
            actionType = actionType.name,
            timestampEpochMs = now,
            userId = user.id,
            userName = user.name,
            observations = observations,
            attendedWithin24h = attendedWithin24h
        )
        database.irrigationActionDao().insertAction(action)

        // Mark alert reviewed
        database.irrigationAlertDao().updateAlertStatus(
            alertId = alertId,
            status = "REVIEWED",
            reviewedEpochMs = now,
            reviewedBy = user.name
        )
    }

    // --- Water Usage & Fruit Discard ---
    fun getAllWaterUsageFlow(): Flow<List<WaterUsageRecordEntity>> = database.waterUsageDao().getAllWaterUsage()

    fun getWaterUsageForPlotFlow(plotId: String): Flow<List<WaterUsageRecordEntity>> =
        database.waterUsageDao().getWaterUsageForPlot(plotId)

    suspend fun addWaterUsageRecord(
        plotId: String,
        volumeM3: Double,
        areaHectares: Double,
        notes: String
    ) {
        val m3PerHa = if (areaHectares > 0) volumeM3 / areaHectares else 0.0
        database.waterUsageDao().insertRecord(
            WaterUsageRecordEntity(
                plotId = plotId,
                dateEpochMs = System.currentTimeMillis(),
                volumeM3 = volumeM3,
                areaHectares = areaHectares,
                m3PerHectare = (m3PerHa * 10).toInt() / 10.0,
                notes = notes
            )
        )
    }

    fun getAllFruitDiscardFlow(): Flow<List<FruitDiscardRecordEntity>> =
        database.fruitDiscardDao().getAllDiscardRecords()

    // --- Connectivity Incidents ---
    fun getAllConnectivityIncidentsFlow(): Flow<List<ConnectivityIncidentEntity>> =
        database.connectivityIncidentDao().getAllIncidents()

    // --- Telemetry Ingestion Processing ---
    private suspend fun processIncomingReading(reading: SensorReadingEntity) {
        // 1. Persist reading
        database.sensorReadingDao().insertReading(reading)

        // 2. Update sensor metadata (last transmission & count)
        val sensor = database.sensorDao().getSensorById(reading.sensorId)
        if (sensor != null) {
            database.sensorDao().updateSensor(
                sensor.copy(
                    lastTransmissionEpochMs = reading.timestampEpochMs,
                    receivedReadingsCount = sensor.receivedReadingsCount + 1,
                    status = "ACTIVE"
                )
            )
        }

        // 3. Evaluate Irrigation Rules
        val threshold = database.irrigationThresholdDao().getThreshold(reading.plotId, reading.depthCm)
        val plot = database.plotDao().getPlotByIdSync(reading.plotId)
        val plotName = plot?.name ?: reading.plotId
        val existingPending = database.irrigationAlertDao().findPendingAlertForPlotAndDepth(reading.plotId, reading.depthCm)

        val eval = rulesEngine.evaluateReading(reading, threshold, plotName, existingPending)
        if (eval.shouldGenerateAlert && eval.alertToCreate != null) {
            val alertId = database.irrigationAlertDao().insertAlert(eval.alertToCreate)
            val fullAlert = eval.alertToCreate.copy(id = alertId)

            // Local Notification
            notificationHelper.showIrrigationAlertNotification(fullAlert)

            // Simulated SMS Log
            preferences.appendSimulatedSms("AGROSMART SMS -> ${fullAlert.message}")
        } else if (
            existingPending != null &&
            reading.soilMoisturePercent < (threshold?.minMoisturePercent ?: 28.0) &&
            (reading.ambientHumidityPercent != WokwiTelemetrySource.AMBIENT_UNAVAILABLE ||
                existingPending.currentMoisturePercent != reading.soilMoisturePercent)
        ) {
            // Update existing pending alert to reflect the newly simulated low moisture
            val updated = existingPending.copy(
                currentMoisturePercent = reading.soilMoisturePercent,
                createdEpochMs = reading.timestampEpochMs,
                message = "$plotName: la humedad a ${reading.depthCm} cm (${reading.soilMoisturePercent}%) está por debajo del umbral configurado (${threshold?.minMoisturePercent ?: 28.0}%). Revise las condiciones del suelo antes de decidir el riego."
            )
            database.irrigationAlertDao().updateAlert(updated)
            notificationHelper.showIrrigationAlertNotification(updated)
            preferences.appendSimulatedSms("AGROSMART SMS (Actualizado) -> ${updated.message}")
        }
    }

    // --- Simulator Actions ---
    suspend fun triggerRealisticReading(plotId: String, depthCm: Int) {
        simulator.generateRealisticReading(plotId, depthCm)
    }

    suspend fun simulateCustomMoisture(plotId: String, depthCm: Int, moisture: Double) {
        simulator.setCustomMoistureReading(plotId, depthCm, moisture)
    }

    suspend fun simulateLowMoisture(plotId: String, depthCm: Int, moisture: Double = 22.0) {
        simulator.forceLowMoistureReading(plotId, depthCm, moisture)
    }

    suspend fun restoreNormalMoisture(plotId: String, depthCm: Int, moisture: Double = 32.5) {
        simulator.restoreNormalMoistureReading(plotId, depthCm, moisture)
    }

    suspend fun simulateSensorDisconnect(sensorId: String, plotId: String) {
        val sensor = database.sensorDao().getSensorById(sensorId)
        if (sensor != null) {
            database.sensorDao().updateSensor(sensor.copy(status = "DISCONNECTED"))
            database.connectivityIncidentDao().insertIncident(
                ConnectivityIncidentEntity(
                    sensorId = sensorId,
                    plotId = plotId,
                    startedEpochMs = System.currentTimeMillis(),
                    isResolved = false,
                    incidentDetails = "Pérdida de señal de telemetría LoRaWAN/NB-IoT. Intervalo excedido."
                )
            )
        }
    }

    suspend fun restoreSensorConnection(sensorId: String, plotId: String) {
        val sensor = database.sensorDao().getSensorById(sensorId)
        if (sensor != null) {
            database.sensorDao().updateSensor(
                sensor.copy(
                    status = "ACTIVE",
                    lastTransmissionEpochMs = System.currentTimeMillis()
                )
            )
            val incident = database.connectivityIncidentDao().getActiveIncidentForSensor(sensorId)
            if (incident != null) {
                database.connectivityIncidentDao().updateIncident(
                    incident.copy(
                        resolvedEpochMs = System.currentTimeMillis(),
                        isResolved = true
                    )
                )
            }
        }
    }

    suspend fun setSimulatorActive(active: Boolean) {
        preferences.setSimulatorActive(active)
    }

    suspend fun resetDemoData() {
        telemetryMutex.withLock {
            database.clearAllTables()
            AgroSmartDatabase.populateInitialPilotData(database)
        }
        preferences.clearSmsLog()
        preferences.setActiveUserId("USR-02")
    }

    companion object {
        @Volatile
        private var INSTANCE: AgroSmartRepository? = null

        fun getInstance(context: Context, scope: CoroutineScope): AgroSmartRepository {
            return INSTANCE ?: synchronized(this) {
                val db = AgroSmartDatabase.getDatabase(context, scope)
                val prefs = DemoPreferences(context)
                val rules = IrrigationRulesEngine()
                val sim = LocalTelemetrySimulator()
                val notify = LocalNotificationHelper(context)
                val instance = AgroSmartRepository(db, prefs, rules, sim, notify, scope)
                INSTANCE = instance
                instance
            }
        }
    }
}

