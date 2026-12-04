package com.agrosmart.field.data.repository

import android.content.Context
import com.agrosmart.field.data.local.AgroSmartDatabase
import com.agrosmart.field.data.local.entity.AlertEventEntity
import com.agrosmart.field.data.local.entity.AlertLifecycleStatus
import com.agrosmart.field.data.local.entity.CalendarEventEntity
import com.agrosmart.field.data.local.entity.ConnectivityIncidentEntity
import com.agrosmart.field.data.local.entity.FruitDiscardRecordEntity
import com.agrosmart.field.data.local.entity.IrrigationActionEntity
import com.agrosmart.field.data.local.entity.IrrigationAlertEntity
import com.agrosmart.field.data.local.entity.IrrigationThresholdEntity
import com.agrosmart.field.data.local.entity.PlotEntity
import com.agrosmart.field.data.local.entity.ReadingSource
import com.agrosmart.field.data.local.entity.SensorEntity
import com.agrosmart.field.data.local.entity.SensorReadingEntity
import com.agrosmart.field.data.local.entity.TelemetrySessionEntity
import com.agrosmart.field.data.local.entity.ThresholdAuditLogEntity
import com.agrosmart.field.data.local.entity.UserEntity
import com.agrosmart.field.data.local.entity.WaterSource
import com.agrosmart.field.data.local.entity.WaterUsageRecordEntity
import com.agrosmart.field.data.local.preferences.DemoPreferences
import com.agrosmart.field.data.local.preferences.MqttSettings
import com.agrosmart.field.data.local.preferences.ThemeMode
import com.agrosmart.field.domain.model.ActionType
import com.agrosmart.field.domain.model.UserRole
import com.agrosmart.field.domain.rules.IrrigationRulesEngine
import com.agrosmart.field.notification.LocalNotificationHelper
import com.agrosmart.field.simulation.LocalTelemetrySimulator
import com.agrosmart.field.simulation.ScenarioState
import com.agrosmart.field.simulation.WokwiConfiguration
import com.agrosmart.field.simulation.WokwiScenarioStatus
import com.agrosmart.field.simulation.WokwiTelemetrySource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * Fuente única de verdad de AgroSmart Field. Las escrituras de telemetría pasan
 * por un Mutex para evitar alertas duplicadas y carreras entre simulador y MQTT.
 */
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
    val themeModeFlow: Flow<ThemeMode> = preferences.themeModeFlow
    val mqttSettingsFlow: Flow<MqttSettings> = preferences.mqttSettingsFlow
    val lastBackupAtFlow: Flow<Long?> = preferences.lastBackupAtFlow

    private val wokwi = WokwiTelemetrySource()
    private val telemetryMutex = Mutex()
    private val belowCounts = mutableMapOf<String, Int>()

    @Volatile
    private var activeWokwiSession: String? = null

    val isWokwiActiveFlow = preferences.isWokwiActiveFlow
    val wokwiStatus: StateFlow<String> = wokwi.status
    val wokwiScenarioStatus: StateFlow<WokwiScenarioStatus> = wokwi.scenarioStatus
    val wokwiPlotIdFlow = combine(preferences.wokwiPlotIdFlow, getVisiblePlotsFlow()) { selected, plots ->
        plots.firstOrNull { it.id == selected }?.id ?: plots.firstOrNull()?.id
    }

    init {
        scope.launch(Dispatchers.IO) {
            if (database.plotDao().getPlotByIdSync("P-01") == null) {
                AgroSmartDatabase.populateInitialPilotData(database)
            }
        }

        // Lecturas del simulador local. Se ignoran solo para la parcela que está
        // vinculada a Wokwi mientras esa fuente está activa.
        scope.launch(Dispatchers.IO) {
            simulator.incomingReadingsFlow.collect { reading ->
                telemetryMutex.withLock {
                    val wokwiPlot = wokwiPlotIdFlow.first()
                    val wokwiActive = isWokwiActiveFlow.first()
                    if (!(wokwiActive && reading.plotId == wokwiPlot)) {
                        processIncomingReading(reading, ReadingSource.LOCAL_SIMULATOR)
                    }
                }
            }
        }

        // Sesión Wokwi: una por parcela/configuración. Al cambiar de parcela se
        // cancela la corrutina anterior y se invalida su sesión antes de aceptar
        // telemetría nueva.
        scope.launch(Dispatchers.IO) {
            combine(
                isWokwiActiveFlow,
                wokwiPlotIdFlow,
                mqttSettingsFlow
            ) { active, plotId, mqtt ->
                WokwiSelection(plotId = if (active) plotId else null, mqtt = mqtt)
            }.distinctUntilChanged().collectLatest { selection ->
                val plotId = selection.plotId ?: return@collectLatest
                activeWokwiSession = null

                val thresholds = getThresholdsForPlotFlow(plotId).first()
                val at30 = thresholds.firstOrNull { it.depthCm == 30 }
                val at60 = thresholds.firstOrNull { it.depthCm == 60 }
                if (at30 == null || at60 == null) return@collectLatest

                val latest30 = getLatestReadingForPlotAndDepthFlow(plotId, 30).first()
                val latest60 = getLatestReadingForPlotAndDepthFlow(plotId, 60).first()
                // Valor inicial de la simulación: última lectura válida o punto
                // medio del rango. Nunca se persiste como lectura real.
                val initial30 = latest30?.soilMoisturePercent?.takeIf { it in 0.0..100.0 }
                    ?: ((at30.minMoisturePercent + at30.maxMoisturePercent) / 2.0)
                val initial60 = latest60?.soilMoisturePercent?.takeIf { it in 0.0..100.0 }
                    ?: ((at60.minMoisturePercent + at60.maxMoisturePercent) / 2.0)

                val sessionId = UUID.randomUUID().toString().replace("-", "")
                val binding = UUID.randomUUID().toString().replace("-", "")
                activeWokwiSession = sessionId

                var session = TelemetrySessionEntity(
                    plotId = plotId,
                    sessionId = sessionId,
                    source = ReadingSource.WOKWI,
                    stationId = "AGROSMART-DEMO-01",
                    startedEpochMs = System.currentTimeMillis(),
                    status = "CONNECTING"
                )
                val sessionDbId = database.telemetrySessionDao().insertSession(session)
                session = session.copy(id = sessionDbId)

                val configuration = WokwiConfiguration(
                    plotId = plotId,
                    binding = binding,
                    min30 = at30.minMoisturePercent,
                    max30 = at30.maxMoisturePercent,
                    min60 = at60.minMoisturePercent,
                    max60 = at60.maxMoisturePercent,
                    initial30 = initial30,
                    initial60 = initial60,
                    mqtt = selection.mqtt
                )

                try {
                    wokwi.receive(
                        configuration = configuration,
                        onReading = { sample ->
                            telemetryMutex.withLock {
                                if (activeWokwiSession != sessionId) return@withLock
                                if (wokwiPlotIdFlow.first() != plotId || !isWokwiActiveFlow.first()) return@withLock

                                val sensors = getSensorsForPlotFlow(plotId).first()
                                val sensor30 = sensors.firstOrNull { it.depthCm == 30 } ?: return@withLock
                                val sensor60 = sensors.firstOrNull { it.depthCm == 60 } ?: return@withLock
                                val now = System.currentTimeMillis()

                                processIncomingReading(
                                    SensorReadingEntity(
                                        sensorId = sensor30.id,
                                        plotId = plotId,
                                        depthCm = 30,
                                        soilMoisturePercent = sample.h30,
                                        ambientTempCelsius = WokwiTelemetrySource.AMBIENT_UNAVAILABLE,
                                        ambientHumidityPercent = WokwiTelemetrySource.AMBIENT_UNAVAILABLE,
                                        timestampEpochMs = now,
                                        isSimulated = true,
                                        source = ReadingSource.WOKWI,
                                        quality = "VALID"
                                    ),
                                    ReadingSource.WOKWI
                                )
                                processIncomingReading(
                                    SensorReadingEntity(
                                        sensorId = sensor60.id,
                                        plotId = plotId,
                                        depthCm = 60,
                                        soilMoisturePercent = sample.h60,
                                        ambientTempCelsius = WokwiTelemetrySource.AMBIENT_UNAVAILABLE,
                                        ambientHumidityPercent = WokwiTelemetrySource.AMBIENT_UNAVAILABLE,
                                        timestampEpochMs = now,
                                        isSimulated = true,
                                        source = ReadingSource.WOKWI,
                                        quality = "VALID"
                                    ),
                                    ReadingSource.WOKWI
                                )

                                session = session.copy(
                                    status = "ACTIVE",
                                    validMessages = session.validMessages + 1,
                                    lastTelemetryEpochMs = now
                                )
                                database.telemetrySessionDao().updateSession(session)
                            }
                        },
                        onInvalid = { reason ->
                            if (activeWokwiSession == sessionId) {
                                session = session.copy(
                                    status = "ACTIVE",
                                    invalidMessages = session.invalidMessages + 1,
                                    droppedMessages = session.droppedMessages + 1
                                )
                                database.telemetrySessionDao().updateSession(session)
                                preferences.appendSimulatedSms("MQTT Wokwi: $reason")
                            }
                        }
                    )
                } finally {
                    if (activeWokwiSession == sessionId) activeWokwiSession = null
                    database.telemetrySessionDao().updateSession(
                        session.copy(
                            endedEpochMs = System.currentTimeMillis(),
                            status = "STOPPED"
                        )
                    )
                }
            }
        }

        // Recordatorios locales de alertas activas. No se notifica dos veces el
        // mismo evento: el recordatorio actualiza lastReminderEpochMs.
        scope.launch(Dispatchers.IO) {
            while (true) {
                delay(15 * 60_000L)
                val now = System.currentTimeMillis()
                database.irrigationAlertDao().getAllAlertsSync()
                    .filter { AlertLifecycleStatus.isActive(it.status) }
                    .filter { it.reminderEnabled == true }
                    .filter { (it.reminderIntervalHours ?: 12) > 0 }
                    .forEach { alert ->
                        val intervalMs = (alert.reminderIntervalHours ?: 12) * 3600_000L
                        val last = alert.lastReminderEpochMs ?: alert.createdEpochMs
                        if (now - last >= intervalMs) {
                            val updated = alert.copy(lastReminderEpochMs = now, updatedEpochMs = now)
                            database.irrigationAlertDao().updateAlert(updated)
                            notificationHelper.showIrrigationAlertNotification(updated, isReminder = true)
                        }
                    }
            }
        }
    }

    // --- Users and plots ---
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

    fun getVisiblePlotsFlow(): Flow<List<PlotEntity>> = combine(
        database.plotDao().getAllPlots(),
        getActiveUserFlow()
    ) { allPlots, activeUser ->
        if (activeUser == null || activeUser.role == UserRole.TECHNICIAN.name) {
            allPlots
        } else {
            val assigned = activeUser.assignedPlotsCsv.split(",").map { it.trim() }
            allPlots.filter { assigned.contains(it.id) }
        }
    }

    fun getAllPlotsFlow(): Flow<List<PlotEntity>> = database.plotDao().getAllPlots()

    fun getPlotByIdFlow(plotId: String): Flow<PlotEntity?> = database.plotDao().getPlotById(plotId)

    /** Registra GPS solo cuando el usuario lo captura o lo ingresa. */
    suspend fun updatePlotLocation(
        plotId: String,
        latitude: Double?,
        longitude: Double?,
        locationSource: String
    ): Boolean {
        if (latitude != null && latitude !in -90.0..90.0) return false
        if (longitude != null && longitude !in -180.0..180.0) return false
        if ((latitude == null) != (longitude == null)) return false
        val plot = database.plotDao().getPlotByIdSync(plotId) ?: return false
        database.plotDao().updatePlot(
            plot.copy(
                latitude = latitude,
                longitude = longitude,
                locationSource = locationSource
            )
        )
        return true
    }

    // --- Sensors and readings ---
    fun getAllSensorsFlow(): Flow<List<SensorEntity>> = database.sensorDao().getAllSensors()

    fun getSensorsForPlotFlow(plotId: String): Flow<List<SensorEntity>> =
        database.sensorDao().getSensorsForPlot(plotId)

    fun getAllReadingsFlow(): Flow<List<SensorReadingEntity>> =
        database.sensorReadingDao().getAllReadings()

    fun getLatestReadingsForPlotFlow(plotId: String): Flow<List<SensorReadingEntity>> =
        database.sensorReadingDao().getLatestReadingsForPlot(plotId)

    fun getLatestReadingForPlotAndDepthFlow(plotId: String, depthCm: Int): Flow<SensorReadingEntity?> =
        database.sensorReadingDao().getLatestReadingForPlotAndDepth(plotId, depthCm)

    fun getHistoryForPlotAndDepthFlow(
        plotId: String,
        depthCm: Int,
        limit: Int = 1000
    ): Flow<List<SensorReadingEntity>> =
        database.sensorReadingDao().getReadingsHistoryForPlotAndDepth(plotId, depthCm, limit)

    fun getReadingsInRangeFlow(
        plotId: String,
        depthCm: Int,
        fromEpochMs: Long,
        toEpochMs: Long,
        limit: Int = 2000
    ): Flow<List<SensorReadingEntity>> =
        database.sensorReadingDao().getReadingsInRange(plotId, depthCm, fromEpochMs, toEpochMs, limit)

    suspend fun getReadingsForReport(
        fromEpochMs: Long,
        toEpochMs: Long,
        plotIds: List<String>
    ): List<SensorReadingEntity> =
        database.sensorReadingDao().getReadingsForReport(fromEpochMs, toEpochMs, plotIds).first()

    fun getTelemetrySessionsFlow(): Flow<List<TelemetrySessionEntity>> =
        database.telemetrySessionDao().getRecentSessions()

    // --- Thresholds ---
    fun getAllThresholdsFlow(): Flow<List<IrrigationThresholdEntity>> =
        database.irrigationThresholdDao().getAllThresholds()

    fun getThresholdsForPlotFlow(plotId: String): Flow<List<IrrigationThresholdEntity>> =
        database.irrigationThresholdDao().getThresholdsForPlot(plotId)

    suspend fun updateThreshold(
        plotId: String,
        depthCm: Int,
        newMin: Double,
        newMax: Double,
        reason: String,
        changedBy: String
    ): Boolean {
        if (!rulesEngine.isValidThreshold(newMin, newMax)) return false
        if (reason.trim().isEmpty()) return false
        val existing = database.irrigationThresholdDao().getThreshold(plotId, depthCm) ?: return false
        val now = System.currentTimeMillis()
        database.irrigationThresholdDao().updateThreshold(
            existing.copy(
                minMoisturePercent = newMin,
                maxMoisturePercent = newMax,
                updatedEpochMs = now,
                updatedBy = changedBy,
                reason = reason.trim()
            )
        )
        database.thresholdAuditLogDao().insertAuditLog(
            ThresholdAuditLogEntity(
                plotId = plotId,
                depthCm = depthCm,
                oldMin = existing.minMoisturePercent,
                newMin = newMin,
                oldMax = existing.maxMoisturePercent,
                newMax = newMax,
                reason = reason.trim(),
                changedBy = changedBy,
                timestampEpochMs = now
            )
        )
        return true
    }

    fun getAllAuditLogsFlow(): Flow<List<ThresholdAuditLogEntity>> =
        database.thresholdAuditLogDao().getAllAuditLogs()

    // --- Alerts and lifecycle ---
    fun getAllAlertsFlow(): Flow<List<IrrigationAlertEntity>> = database.irrigationAlertDao().getAllAlerts()

    fun getPendingAlertsFlow(): Flow<List<IrrigationAlertEntity>> = database.irrigationAlertDao().getPendingAlerts()

    fun getAlertsForPlotFlow(plotId: String): Flow<List<IrrigationAlertEntity>> =
        database.irrigationAlertDao().getAlertsForPlot(plotId)

    fun getAlertEventsFlow(alertId: Long): Flow<List<AlertEventEntity>> =
        database.alertEventDao().getEventsForAlert(alertId)

    fun getAllActionsFlow(): Flow<List<IrrigationActionEntity>> = database.irrigationActionDao().getAllActions()

    /**
     * Decisión del productor/técnico. Solo IRRIGATED y NOT_IRRIGATED cuentan como
     * atención para adherencia; PENDING_REVIEW pasa a IN_REVIEW y no cuenta.
     */
    suspend fun registerIrrigationDecision(
        alertId: Long,
        plotId: String,
        actionType: ActionType,
        observations: String,
        user: UserEntity
    ): Boolean {
        val alert = database.irrigationAlertDao().getAlertById(alertId) ?: return false
        if (!AlertLifecycleStatus.isActive(alert.status) && alert.status != AlertLifecycleStatus.LEGACY_REVIEWED) {
            return false
        }
        val now = System.currentTimeMillis()
        val decisive = actionType == ActionType.IRRIGATED || actionType == ActionType.NOT_IRRIGATED
        val newStatus = when (actionType) {
            ActionType.PENDING_REVIEW -> AlertLifecycleStatus.IN_REVIEW
            else -> AlertLifecycleStatus.ATTENDED
        }
        val attendedWithin24h = decisive && (now - alert.createdEpochMs) <= 24 * 3600_000L

        database.irrigationActionDao().insertAction(
            IrrigationActionEntity(
                alertId = alertId,
                plotId = plotId,
                actionType = actionType.name,
                timestampEpochMs = now,
                userId = user.id,
                userName = user.name,
                observations = observations.trim(),
                attendedWithin24h = attendedWithin24h,
                previousStatus = alert.status,
                newStatus = newStatus
            )
        )

        database.irrigationAlertDao().updateAlert(
            alert.copy(
                status = newStatus,
                reviewedEpochMs = now,
                reviewedBy = user.name,
                updatedEpochMs = now,
                attendedEpochMs = if (decisive) now else alert.attendedEpochMs,
                responsible = user.name,
                observations = observations.trim().ifEmpty { alert.observations },
                statusReason = when (actionType) {
                    ActionType.IRRIGATED -> "Riego aplicado por el usuario."
                    ActionType.NOT_IRRIGATED -> "El usuario decidió no regar; requiere seguimiento."
                    ActionType.PENDING_REVIEW -> "Pendiente de inspección en campo."
                }
            )
        )
        database.alertEventDao().insertEvent(
            AlertEventEntity(
                alertId = alertId,
                fromStatus = alert.status,
                toStatus = newStatus,
                timestampEpochMs = now,
                userId = user.id,
                userName = user.name,
                observations = observations.trim().ifEmpty { actionType.label }
            )
        )
        return true
    }

    suspend fun markAlertInReview(alertId: Long, user: UserEntity, observations: String): Boolean {
        val alert = database.irrigationAlertDao().getAlertById(alertId) ?: return false
        if (!AlertLifecycleStatus.isActive(alert.status)) return false
        val now = System.currentTimeMillis()
        database.irrigationAlertDao().updateAlert(
            alert.copy(
                status = AlertLifecycleStatus.IN_REVIEW,
                reviewedEpochMs = now,
                reviewedBy = user.name,
                updatedEpochMs = now,
                observations = observations.trim().ifEmpty { alert.observations },
                statusReason = "En revisión por ${user.name}."
            )
        )
        database.alertEventDao().insertEvent(
            AlertEventEntity(
                alertId = alertId,
                fromStatus = alert.status,
                toStatus = AlertLifecycleStatus.IN_REVIEW,
                timestampEpochMs = now,
                userId = user.id,
                userName = user.name,
                observations = observations.ifBlank { "Alerta en revisión." }
            )
        )
        return true
    }

    suspend fun closeAlert(
        alertId: Long,
        status: String,
        user: UserEntity,
        observations: String
    ): Boolean {
        if (status !in setOf(AlertLifecycleStatus.CLOSED, AlertLifecycleStatus.RECOVERED, AlertLifecycleStatus.LEGACY_DISMISSED)) {
            return false
        }
        val alert = database.irrigationAlertDao().getAlertById(alertId) ?: return false
        val now = System.currentTimeMillis()
        database.irrigationAlertDao().updateAlert(
            alert.copy(
                status = status,
                closedEpochMs = now,
                updatedEpochMs = now,
                observations = observations.trim().ifEmpty { alert.observations },
                statusReason = observations.trim().ifEmpty { "Cerrada por ${user.name}." }
            )
        )
        database.alertEventDao().insertEvent(
            AlertEventEntity(
                alertId = alertId,
                fromStatus = alert.status,
                toStatus = status,
                timestampEpochMs = now,
                userId = user.id,
                userName = user.name,
                observations = observations.ifBlank { "Cierre de alerta." }
            )
        )
        return true
    }

    suspend fun setAlertReminder(alertId: Long, enabled: Boolean, intervalHours: Int): Boolean {
        if (intervalHours !in 1..168) return false
        val alert = database.irrigationAlertDao().getAlertById(alertId) ?: return false
        database.irrigationAlertDao().updateAlert(
            alert.copy(
                reminderEnabled = enabled,
                reminderIntervalHours = intervalHours,
                updatedEpochMs = System.currentTimeMillis()
            )
        )
        return true
    }

    suspend fun sendAlertReminder(alertId: Long): Boolean {
        val alert = database.irrigationAlertDao().getAlertById(alertId) ?: return false
        if (!AlertLifecycleStatus.isActive(alert.status)) return false
        val now = System.currentTimeMillis()
        val updated = alert.copy(lastReminderEpochMs = now, updatedEpochMs = now)
        database.irrigationAlertDao().updateAlert(updated)
        notificationHelper.showIrrigationAlertNotification(updated, isReminder = true)
        preferences.appendSimulatedSms("Recordatorio de alerta: ${updated.message}")
        return true
    }

    // --- Water usage and fruit discard ---
    fun getAllWaterUsageFlow(): Flow<List<WaterUsageRecordEntity>> = database.waterUsageDao().getAllWaterUsage()

    fun getWaterUsageForPlotFlow(plotId: String): Flow<List<WaterUsageRecordEntity>> =
        database.waterUsageDao().getWaterUsageForPlot(plotId)

    suspend fun addWaterUsageRecord(
        plotId: String,
        volumeM3: Double,
        areaHectares: Double,
        notes: String,
        dateEpochMs: Long = System.currentTimeMillis(),
        source: String = WaterSource.MANUAL,
        costPerM3: Double? = null,
        flowRateM3h: Double? = null,
        durationHours: Double? = null,
        createdBy: String = "Usuario local"
    ): Boolean {
        if (volumeM3 <= 0.0 || !volumeM3.isFinite()) return false
        if (areaHectares <= 0.0 || !areaHectares.isFinite()) return false
        if (costPerM3 != null && costPerM3 < 0.0) return false
        if (flowRateM3h != null && flowRateM3h <= 0.0) return false
        if (durationHours != null && durationHours <= 0.0) return false
        val m3PerHa = volumeM3 / areaHectares
        val totalCost = costPerM3?.let { it * volumeM3 }
        database.waterUsageDao().insertRecord(
            WaterUsageRecordEntity(
                plotId = plotId,
                dateEpochMs = dateEpochMs,
                volumeM3 = volumeM3,
                areaHectares = areaHectares,
                m3PerHectare = m3PerHa,
                notes = notes.trim(),
                source = source,
                costPerM3 = costPerM3,
                totalCost = totalCost,
                flowRateM3h = flowRateM3h,
                durationHours = durationHours,
                createdBy = createdBy
            )
        )
        return true
    }

    fun getDiscardRecordsForPlotFlow(plotId: String): Flow<List<FruitDiscardRecordEntity>> =
        database.fruitDiscardDao().getDiscardRecordsForPlot(plotId)

    fun getAllFruitDiscardFlow(): Flow<List<FruitDiscardRecordEntity>> =
        database.fruitDiscardDao().getAllDiscardRecords()

    suspend fun addFruitDiscardRecord(
        plotId: String,
        discardPercent: Double,
        reason: String,
        notes: String,
        dateEpochMs: Long = System.currentTimeMillis(),
        harvestedKg: Double? = null,
        discardedKg: Double? = null,
        responsible: String = "Usuario local"
    ): Boolean {
        if (discardPercent !in 0.0..100.0) return false
        if (harvestedKg != null && harvestedKg < 0.0) return false
        if (discardedKg != null && discardedKg < 0.0) return false
        if (harvestedKg != null && discardedKg != null && discardedKg > harvestedKg) return false
        val now = System.currentTimeMillis()
        database.fruitDiscardDao().insertRecord(
            FruitDiscardRecordEntity(
                plotId = plotId,
                dateEpochMs = dateEpochMs,
                discardPercent = discardPercent,
                reason = reason,
                notes = notes.trim(),
                harvestedKg = harvestedKg,
                discardedKg = discardedKg,
                responsible = responsible,
                createdAtEpochMs = now,
                updatedAtEpochMs = now
            )
        )
        return true
    }

    // --- Calendar ---
    fun getAllCalendarEventsFlow(): Flow<List<CalendarEventEntity>> = database.calendarEventDao().getAllEvents()

    fun getCalendarEventsForPlotFlow(plotId: String): Flow<List<CalendarEventEntity>> =
        database.calendarEventDao().getEventsForPlot(plotId)

    suspend fun addCalendarEvent(
        plotId: String,
        title: String,
        type: String,
        dateEpochMs: Long,
        notes: String,
        createdBy: String,
        reminderEpochMs: Long? = null
    ): Long? {
        if (title.trim().isEmpty() || dateEpochMs <= 0L) return null
        return database.calendarEventDao().insertEvent(
            CalendarEventEntity(
                plotId = plotId,
                title = title.trim(),
                type = type,
                dateEpochMs = dateEpochMs,
                notes = notes.trim(),
                status = "SCHEDULED",
                createdEpochMs = System.currentTimeMillis(),
                createdBy = createdBy,
                reminderEpochMs = reminderEpochMs
            )
        )
    }

    suspend fun updateCalendarStatus(eventId: Long, status: String): Boolean {
        if (status !in setOf("SCHEDULED", "DONE", "CANCELLED")) return false
        val events = database.calendarEventDao().getAllEventsSync()
        val event = events.firstOrNull { it.id == eventId } ?: return false
        database.calendarEventDao().updateEvent(event.copy(status = status))
        return true
    }

    suspend fun deleteCalendarEvent(eventId: Long) {
        database.calendarEventDao().deleteEvent(eventId)
    }

    // --- Connectivity incidents ---
    fun getAllConnectivityIncidentsFlow(): Flow<List<ConnectivityIncidentEntity>> =
        database.connectivityIncidentDao().getAllIncidents()

    // --- Telemetry ingestion ---
    private suspend fun processIncomingReading(reading: SensorReadingEntity, source: String) {
        if (reading.soilMoisturePercent !in 0.0..100.0 || reading.soilMoisturePercent.isNaN()) return

        val normalized = reading.copy(source = reading.source ?: source)
        database.sensorReadingDao().insertReading(normalized)

        val sensor = database.sensorDao().getSensorById(normalized.sensorId)
        if (sensor != null) {
            database.sensorDao().updateSensor(
                sensor.copy(
                    lastTransmissionEpochMs = normalized.timestampEpochMs,
                    receivedReadingsCount = sensor.receivedReadingsCount + 1,
                    status = "ACTIVE"
                )
            )
        }

        val threshold = database.irrigationThresholdDao().getThreshold(normalized.plotId, normalized.depthCm) ?: return
        val plot = database.plotDao().getPlotByIdSync(normalized.plotId)
        val plotName = plot?.name ?: normalized.plotId
        val existingActive = database.irrigationAlertDao()
            .findActiveAlertForPlotAndDepth(normalized.plotId, normalized.depthCm)

        val key = "${normalized.plotId}-${normalized.depthCm}"
        val belowCount = if (normalized.soilMoisturePercent < threshold.minMoisturePercent) {
            (belowCounts[key] ?: 0) + 1
        } else {
            belowCounts.remove(key)
            0
        }
        if (belowCount > 0) belowCounts[key] = belowCount

        val evaluation = rulesEngine.evaluateReading(
            reading = normalized,
            threshold = threshold,
            plotName = plotName,
            existingPendingAlert = existingActive,
            consecutiveReadingsBelow = belowCount.coerceAtLeast(1)
        )

        when {
            evaluation.shouldGenerateAlert && evaluation.alertToCreate != null -> {
                val alertId = database.irrigationAlertDao().insertAlert(evaluation.alertToCreate)
                val fullAlert = evaluation.alertToCreate.copy(id = alertId)
                database.alertEventDao().insertEvent(
                    AlertEventEntity(
                        alertId = alertId,
                        fromStatus = null,
                        toStatus = AlertLifecycleStatus.DETECTED,
                        timestampEpochMs = normalized.timestampEpochMs,
                        userId = null,
                        userName = "Motor de reglas",
                        observations = evaluation.reason
                    )
                )
                notificationHelper.showIrrigationAlertNotification(fullAlert)
                preferences.appendSimulatedSms("AGROSMART SMS -> ${fullAlert.message}")
            }

            evaluation.shouldRecover && existingActive != null -> {
                val now = System.currentTimeMillis()
                database.irrigationAlertDao().updateAlert(
                    existingActive.copy(
                        status = AlertLifecycleStatus.RECOVERED,
                        currentMoisturePercent = normalized.soilMoisturePercent,
                        lastReadingEpochMs = normalized.timestampEpochMs,
                        updatedEpochMs = now,
                        closedEpochMs = now,
                        statusReason = evaluation.reason
                    )
                )
                database.alertEventDao().insertEvent(
                    AlertEventEntity(
                        alertId = existingActive.id,
                        fromStatus = existingActive.status,
                        toStatus = AlertLifecycleStatus.RECOVERED,
                        timestampEpochMs = now,
                        userId = null,
                        userName = "Motor de reglas",
                        observations = evaluation.reason
                    )
                )
            }

            existingActive != null && normalized.soilMoisturePercent < threshold.minMoisturePercent -> {
                // Actualiza la lectura y el mensaje, pero conserva createdEpochMs y
                // no vuelve a notificar para evitar duplicados.
                database.irrigationAlertDao().updateAlert(
                    existingActive.copy(
                        currentMoisturePercent = normalized.soilMoisturePercent,
                        lastReadingEpochMs = normalized.timestampEpochMs,
                        updatedEpochMs = normalized.timestampEpochMs,
                        readingSource = normalized.source,
                        message = "${if (normalized.soilMoisturePercent < threshold.minMoisturePercent - 4.0) "Humedad crítica" else "Humedad baja"} — $plotName. El suelo registra ${normalized.soilMoisturePercent}% a ${normalized.depthCm} cm; mínimo configurado: ${threshold.minMoisturePercent}%. Revisa las condiciones de la parcela antes de decidir si corresponde regar."
                    )
                )
            }
        }
    }

    // --- Simulator actions ---
    suspend fun triggerRealisticReading(plotId: String, depthCm: Int) {
        simulator.generateRealisticReading(plotId, depthCm)
    }

    suspend fun simulateCustomMoisture(plotId: String, depthCm: Int, moisture: Double) {
        if (moisture in 0.0..100.0) simulator.setCustomMoistureReading(plotId, depthCm, moisture)
    }

    suspend fun simulateLowMoisture(plotId: String, depthCm: Int, moisture: Double = 22.0) {
        if (moisture in 0.0..100.0) simulator.forceLowMoistureReading(plotId, depthCm, moisture)
    }

    suspend fun restoreNormalMoisture(plotId: String, depthCm: Int, moisture: Double = 32.5) {
        if (moisture in 0.0..100.0) simulator.restoreNormalMoistureReading(plotId, depthCm, moisture)
    }

    suspend fun simulateSensorDisconnect(sensorId: String, plotId: String) {
        val sensor = database.sensorDao().getSensorById(sensorId) ?: return
        database.sensorDao().updateSensor(sensor.copy(status = "DISCONNECTED"))
        database.connectivityIncidentDao().insertIncident(
            ConnectivityIncidentEntity(
                sensorId = sensorId,
                plotId = plotId,
                startedEpochMs = System.currentTimeMillis(),
                isResolved = false,
                incidentDetails = "Pérdida de señal de telemetría LoRaWAN/NB-IoT. Intervalo excedido.",
                sensorDepthCm = sensor.depthCm,
                cause = "SIMULATED_DISCONNECT"
            )
        )
    }

    suspend fun restoreSensorConnection(sensorId: String, plotId: String) {
        val sensor = database.sensorDao().getSensorById(sensorId) ?: return
        database.sensorDao().updateSensor(
            sensor.copy(status = "ACTIVE", lastTransmissionEpochMs = System.currentTimeMillis())
        )
        val incident = database.connectivityIncidentDao().getActiveIncidentForSensor(sensorId)
        if (incident != null) {
            database.connectivityIncidentDao().updateIncident(
                incident.copy(
                    resolvedEpochMs = System.currentTimeMillis(),
                    isResolved = true,
                    cause = "SIMULATED_RESTORE"
                )
            )
        }
    }

    // --- Wokwi ---
    suspend fun setWokwiPlot(plotId: String) {
        if (getVisiblePlotsFlow().first().any { it.id == plotId }) {
            preferences.setWokwiPlot(plotId)
        }
    }

    suspend fun setWokwiActive(active: Boolean) = preferences.setWokwiActive(active)

    fun requestWokwiScenario(mode: String, requestedBy: String): String? =
        wokwi.requestScenario(mode, requestedBy)

    // --- Preferences ---
    suspend fun setSimulatorActive(active: Boolean) = preferences.setSimulatorActive(active)

    suspend fun setThemeMode(mode: ThemeMode) = preferences.setThemeMode(mode)

    suspend fun setMqttSettings(settings: MqttSettings) = preferences.setMqttSettings(settings)

    suspend fun resetDemoData() {
        telemetryMutex.withLock {
            database.clearAllTables()
            AgroSmartDatabase.populateInitialPilotData(database)
        }
        belowCounts.clear()
        preferences.clearSmsLog()
        preferences.setActiveUserId("USR-02")
    }

    suspend fun pruneReadings(keepDays: Int = 90): Int {
        if (keepDays < 1) return 0
        val cutoff = System.currentTimeMillis() - keepDays * 24 * 3600_000L
        return database.sensorReadingDao().pruneOlderThan(cutoff)
    }

    suspend fun markBackupSaved(epochMs: Long = System.currentTimeMillis()) {
        preferences.setLastBackupAt(epochMs)
    }

    /**
     * Respaldo portable en JSON de todas las tablas. Se genera una copia de
     * lectura: no modifica ni elimina datos. La restauración automática no se
     * expone para evitar sobrescrituras accidentales.
     */
    suspend fun buildBackupJson(): String = withContext(Dispatchers.IO) {
        val tables = listOf(
            "users", "plots", "sensors", "sensor_readings", "irrigation_thresholds",
            "irrigation_alerts", "alert_events", "irrigation_actions", "water_usage_records",
            "fruit_discard_records", "connectivity_incidents", "threshold_audit_logs",
            "calendar_events", "telemetry_sessions"
        )
        val root = JSONObject()
        root.put("format", "agrosmart-field-backup")
        root.put("formatVersion", 1)
        root.put("schemaVersion", AgroSmartDatabase.DATABASE_VERSION)
        root.put("exportedAtEpochMs", System.currentTimeMillis())
        val tablesJson = JSONObject()
        tables.forEach { table ->
            val rows = JSONArray()
            database.openHelper.readableDatabase.query("SELECT * FROM `$table`").use { cursor ->
                while (cursor.moveToNext()) {
                    val row = JSONObject()
                    cursor.columnNames.forEachIndexed { index, column ->
                        when (cursor.getType(index)) {
                            android.database.Cursor.FIELD_TYPE_NULL -> row.put(column, JSONObject.NULL)
                            android.database.Cursor.FIELD_TYPE_INTEGER -> row.put(column, cursor.getLong(index))
                            android.database.Cursor.FIELD_TYPE_FLOAT -> row.put(column, cursor.getDouble(index))
                            android.database.Cursor.FIELD_TYPE_BLOB ->
                                row.put(column, android.util.Base64.encodeToString(cursor.getBlob(index), android.util.Base64.NO_WRAP))
                            else -> row.put(column, cursor.getString(index))
                        }
                    }
                    rows.put(row)
                }
            }
            tablesJson.put(table, rows)
        }
        root.put("tables", tablesJson)
        root.toString(2)
    }

    private data class WokwiSelection(val plotId: String?, val mqtt: MqttSettings)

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
