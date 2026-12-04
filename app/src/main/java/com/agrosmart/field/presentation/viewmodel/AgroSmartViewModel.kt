package com.agrosmart.field.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.agrosmart.field.data.local.entity.AlertEventEntity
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
import com.agrosmart.field.data.local.entity.WaterUsageRecordEntity
import com.agrosmart.field.data.local.preferences.MqttSettings
import com.agrosmart.field.data.local.preferences.ThemeMode
import com.agrosmart.field.data.repository.AgroSmartRepository
import com.agrosmart.field.domain.model.ActionType
import com.agrosmart.field.domain.reports.ReportData
import com.agrosmart.field.domain.reports.ReportRange
import com.agrosmart.field.simulation.WokwiScenarioStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AgroSmartViewModel(
    private val repository: AgroSmartRepository
) : ViewModel() {

    val activeUser: StateFlow<UserEntity?> = repository.getActiveUserFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val allUsers: StateFlow<List<UserEntity>> = repository.getAllUsers()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val visiblePlots: StateFlow<List<PlotEntity>> = repository.getVisiblePlotsFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allPlots: StateFlow<List<PlotEntity>> = repository.getAllPlotsFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val pendingAlerts: StateFlow<List<IrrigationAlertEntity>> = repository.getPendingAlertsFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allAlerts: StateFlow<List<IrrigationAlertEntity>> = repository.getAllAlertsFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val actions: StateFlow<List<IrrigationActionEntity>> = repository.getAllActionsFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val sensors: StateFlow<List<SensorEntity>> = repository.getAllSensorsFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val connectivityIncidents: StateFlow<List<ConnectivityIncidentEntity>> = repository.getAllConnectivityIncidentsFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val waterUsages: StateFlow<List<WaterUsageRecordEntity>> = repository.getAllWaterUsageFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val fruitDiscards: StateFlow<List<FruitDiscardRecordEntity>> = repository.getAllFruitDiscardFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allReadings: StateFlow<List<SensorReadingEntity>> = repository.getAllReadingsFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val telemetrySessions: StateFlow<List<TelemetrySessionEntity>> = repository.getTelemetrySessionsFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val calendarEvents: StateFlow<List<CalendarEventEntity>> = repository.getAllCalendarEventsFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /**
     * Promedio de la última lectura válida por parcela y profundidad visible.
     * null = sin datos. Nunca se sustituye por un valor inventado.
     */
    val averageMoisture: StateFlow<Double?> = combine(allReadings, visiblePlots) { readings, plots ->
        val visiblePlotIds = plots.map { it.id }.toSet()
        val latest = readings
            .filter { it.plotId in visiblePlotIds && it.soilMoisturePercent in 0.0..100.0 }
            .groupBy { "${it.plotId}_${it.depthCm}" }
            .values
            .mapNotNull { it.maxByOrNull { reading -> reading.timestampEpochMs } }
        if (latest.isEmpty()) null
        else roundOne(latest.map { it.soilMoisturePercent }.average())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val allThresholds: StateFlow<List<IrrigationThresholdEntity>> = repository.getAllThresholdsFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val auditLogs: StateFlow<List<ThresholdAuditLogEntity>> = repository.getAllAuditLogsFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val simulatedSmsLog: StateFlow<String> = repository.simulatedSmsLogFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")

    val themeMode: StateFlow<ThemeMode> = repository.themeModeFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ThemeMode.SYSTEM)

    val mqttSettings: StateFlow<MqttSettings> = repository.mqttSettingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), MqttSettings())

    val lastBackupAt: StateFlow<Long?> = repository.lastBackupAtFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val isWokwiActive: StateFlow<Boolean> = repository.isWokwiActiveFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)
    val wokwiStatus = repository.wokwiStatus
    val wokwiScenarioStatus: StateFlow<WokwiScenarioStatus> = repository.wokwiScenarioStatus
    val wokwiPlotId = repository.wokwiPlotIdFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    fun selectWokwiPlot(plotId: String) {
        viewModelScope.launch { repository.setWokwiPlot(plotId) }
    }

    fun toggleWokwi(active: Boolean) {
        viewModelScope.launch { repository.setWokwiActive(active) }
    }

    fun requestWokwiScenario(mode: String): String? {
        val user = activeUser.value?.name ?: "Usuario local"
        return repository.requestWokwiScenario(mode, user)
    }

    val isSimulatorActive: StateFlow<Boolean> = repository.isSimulatorActiveFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    /** Adherencia: solo decisiones decisivas (Regué / No regué) cuentan. */
    val adherencePercentage: StateFlow<Double> = actions
        .combine(allAlerts) { actionList, _ ->
            val decisive = actionList.filter {
                it.actionType == ActionType.IRRIGATED.name || it.actionType == ActionType.NOT_IRRIGATED.name
            }
            if (decisive.isEmpty()) 0.0
            else roundOne(decisive.count { it.attendedWithin24h } * 100.0 / decisive.size)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    /** Disponibilidad real; 0 cuando no hay lecturas esperadas. */
    val telemetryAvailability: StateFlow<Double> = sensors.combine(connectivityIncidents) { sensorList, _ ->
        if (sensorList.isEmpty()) 0.0
        else roundOne(
            minOf(
                100.0,
                sensorList.sumOf { it.receivedReadingsCount } * 100.0 /
                    sensorList.sumOf { it.expectedReadingsCount }.coerceAtLeast(1)
            )
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    val avgWaterConsumptionM3Ha: StateFlow<Double?> = waterUsages.combine(visiblePlots) { records, plots ->
        val ids = plots.map { it.id }.toSet()
        val visibleRecords = records.filter { it.plotId in ids && it.m3PerHectare.isFinite() }
        if (visibleRecords.isEmpty()) null
        else roundOne(visibleRecords.map { it.m3PerHectare }.average())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    fun getPlotFlow(plotId: String): Flow<PlotEntity?> = repository.getPlotByIdFlow(plotId)

    fun getReadingsHistory(plotId: String, depthCm: Int): Flow<List<SensorReadingEntity>> =
        repository.getHistoryForPlotAndDepthFlow(plotId, depthCm)

    fun getReadingsInRange(
        plotId: String,
        depthCm: Int,
        fromEpochMs: Long,
        toEpochMs: Long
    ): Flow<List<SensorReadingEntity>> =
        repository.getReadingsInRangeFlow(plotId, depthCm, fromEpochMs, toEpochMs)

    fun getLatestReading(plotId: String, depthCm: Int): Flow<SensorReadingEntity?> =
        repository.getLatestReadingForPlotAndDepthFlow(plotId, depthCm)

    fun getThresholdsForPlot(plotId: String): Flow<List<IrrigationThresholdEntity>> =
        repository.getThresholdsForPlotFlow(plotId)

    fun getSensorsForPlot(plotId: String): Flow<List<SensorEntity>> =
        repository.getSensorsForPlotFlow(plotId)

    fun getAlertsForPlot(plotId: String): Flow<List<IrrigationAlertEntity>> =
        repository.getAlertsForPlotFlow(plotId)

    fun getAlertEvents(alertId: Long): Flow<List<AlertEventEntity>> =
        repository.getAlertEventsFlow(alertId)

    fun getWaterUsageForPlot(plotId: String): Flow<List<WaterUsageRecordEntity>> =
        repository.getWaterUsageForPlotFlow(plotId)

    fun getDiscardRecordsForPlot(plotId: String): Flow<List<FruitDiscardRecordEntity>> =
        repository.getDiscardRecordsForPlotFlow(plotId)

    fun switchUser(userId: String) {
        viewModelScope.launch { repository.switchActiveUser(userId) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { repository.setThemeMode(mode) }
    }

    fun setMqttSettings(settings: MqttSettings) {
        viewModelScope.launch { repository.setMqttSettings(settings) }
    }

    fun triggerRealisticReading(plotId: String, depthCm: Int) {
        viewModelScope.launch { repository.triggerRealisticReading(plotId, depthCm) }
    }

    fun simulateCustomMoisture(plotId: String, depthCm: Int, moisture: Double) {
        viewModelScope.launch { repository.simulateCustomMoisture(plotId, depthCm, moisture) }
    }

    fun simulateLowMoisture(plotId: String, depthCm: Int, moisture: Double = 22.0) {
        viewModelScope.launch { repository.simulateLowMoisture(plotId, depthCm, moisture) }
    }

    fun restoreNormalMoisture(plotId: String, depthCm: Int, moisture: Double = 32.5) {
        viewModelScope.launch { repository.restoreNormalMoisture(plotId, depthCm, moisture) }
    }

    fun simulateSensorDisconnect(sensorId: String, plotId: String) {
        viewModelScope.launch { repository.simulateSensorDisconnect(sensorId, plotId) }
    }

    fun restoreSensorConnection(sensorId: String, plotId: String) {
        viewModelScope.launch { repository.restoreSensorConnection(sensorId, plotId) }
    }

    fun updatePlotLocation(
        plotId: String,
        latitude: Double?,
        longitude: Double?,
        source: String,
        onResult: (Boolean) -> Unit = {}
    ) {
        viewModelScope.launch {
            onResult(repository.updatePlotLocation(plotId, latitude, longitude, source))
        }
    }

    fun registerIrrigationDecision(
        alertId: Long,
        plotId: String,
        actionType: ActionType,
        notes: String
    ) {
        viewModelScope.launch {
            val user = activeUser.value ?: return@launch
            repository.registerIrrigationDecision(
                alertId = alertId,
                plotId = plotId,
                actionType = actionType,
                observations = notes,
                user = user
            )
        }
    }

    fun markAlertInReview(alertId: Long, observations: String = "") {
        viewModelScope.launch {
            val user = activeUser.value ?: return@launch
            repository.markAlertInReview(alertId, user, observations)
        }
    }

    fun closeAlert(alertId: Long, recovered: Boolean, observations: String = "") {
        viewModelScope.launch {
            val user = activeUser.value ?: return@launch
            repository.closeAlert(
                alertId = alertId,
                status = if (recovered) {
                    com.agrosmart.field.data.local.entity.AlertLifecycleStatus.RECOVERED
                } else {
                    com.agrosmart.field.data.local.entity.AlertLifecycleStatus.CLOSED
                },
                user = user,
                observations = observations
            )
        }
    }

    fun setAlertReminder(alertId: Long, enabled: Boolean, intervalHours: Int) {
        viewModelScope.launch { repository.setAlertReminder(alertId, enabled, intervalHours) }
    }

    fun sendAlertReminder(alertId: Long) {
        viewModelScope.launch { repository.sendAlertReminder(alertId) }
    }

    fun updateThreshold(
        plotId: String,
        depthCm: Int,
        newMin: Double,
        newMax: Double,
        reason: String
    ) {
        viewModelScope.launch {
            val user = activeUser.value
            repository.updateThreshold(
                plotId = plotId,
                depthCm = depthCm,
                newMin = newMin,
                newMax = newMax,
                reason = reason,
                changedBy = user?.name ?: "Usuario Demo"
            )
        }
    }

    fun addWaterUsageRecord(
        plotId: String,
        volumeM3: Double,
        areaHectares: Double,
        notes: String,
        costPerM3: Double? = null,
        flowRateM3h: Double? = null,
        durationHours: Double? = null,
        onResult: (Boolean) -> Unit = {}
    ) {
        viewModelScope.launch {
            val result = repository.addWaterUsageRecord(
                plotId = plotId,
                volumeM3 = volumeM3,
                areaHectares = areaHectares,
                notes = notes,
                costPerM3 = costPerM3,
                flowRateM3h = flowRateM3h,
                durationHours = durationHours,
                createdBy = activeUser.value?.name ?: "Usuario local"
            )
            onResult(result)
        }
    }

    fun addFruitDiscardRecord(
        plotId: String,
        discardPercent: Double,
        reason: String,
        notes: String,
        harvestedKg: Double?,
        discardedKg: Double?,
        onResult: (Boolean) -> Unit = {}
    ) {
        viewModelScope.launch {
            val result = repository.addFruitDiscardRecord(
                plotId = plotId,
                discardPercent = discardPercent,
                reason = reason,
                notes = notes,
                harvestedKg = harvestedKg,
                discardedKg = discardedKg,
                responsible = activeUser.value?.name ?: "Usuario local"
            )
            onResult(result)
        }
    }

    fun addCalendarEvent(
        plotId: String,
        title: String,
        type: String,
        dateEpochMs: Long,
        notes: String,
        reminderEpochMs: Long?,
        onResult: (Long?) -> Unit = {}
    ) {
        viewModelScope.launch {
            val id = repository.addCalendarEvent(
                plotId = plotId,
                title = title,
                type = type,
                dateEpochMs = dateEpochMs,
                notes = notes,
                createdBy = activeUser.value?.name ?: "Usuario local",
                reminderEpochMs = reminderEpochMs
            )
            onResult(id)
        }
    }

    fun updateCalendarStatus(eventId: Long, status: String) {
        viewModelScope.launch { repository.updateCalendarStatus(eventId, status) }
    }

    fun deleteCalendarEvent(eventId: Long) {
        viewModelScope.launch { repository.deleteCalendarEvent(eventId) }
    }

    fun resetDemoData() {
        viewModelScope.launch { repository.resetDemoData() }
    }

    fun toggleSimulator(active: Boolean) {
        viewModelScope.launch { repository.setSimulatorActive(active) }
    }

    suspend fun buildReport(
        range: ReportRange,
        plotIds: List<String>
    ): ReportData {
        val plots = repository.getAllPlotsFlow().first().filter { it.id in plotIds }
        val from = range.fromEpochMs()
        val to = range.toEpochMs()
        return ReportData(
            rangeLabel = range.label,
            fromEpochMs = from,
            toEpochMs = to,
            generatedAtEpochMs = System.currentTimeMillis(),
            plots = plots,
            readings = repository.getReadingsForReport(from, to, plotIds),
            alerts = repository.getAllAlertsFlow().first().filter {
                it.plotId in plotIds && it.createdEpochMs in from..to
            },
            actions = repository.getAllActionsFlow().first().filter {
                it.plotId in plotIds && it.timestampEpochMs in from..to
            },
            waterUsage = repository.getAllWaterUsageFlow().first().filter {
                it.plotId in plotIds && it.dateEpochMs in from..to
            },
            discards = repository.getAllFruitDiscardFlow().first().filter {
                it.plotId in plotIds && it.dateEpochMs in from..to
            },
            thresholdChanges = repository.getAllAuditLogsFlow().first().filter {
                it.plotId in plotIds && it.timestampEpochMs in from..to
            },
            telemetrySources = repository.getAllReadingsFlow().first()
                .filter { it.plotId in plotIds }
                .map { it.source ?: ReadingSource.DEMO_SEED }
                .distinct()
        )
    }

    suspend fun buildBackupJson(): String = repository.buildBackupJson()

    fun confirmBackupSaved(epochMs: Long = System.currentTimeMillis()) {
        viewModelScope.launch { repository.markBackupSaved(epochMs) }
    }

    fun pruneReadings(keepDays: Int, onResult: (Int) -> Unit = {}) {
        viewModelScope.launch { onResult(repository.pruneReadings(keepDays)) }
    }

    private fun roundOne(value: Double): Double = (value * 10).toInt() / 10.0
}

class AgroSmartViewModelFactory(
    private val repository: AgroSmartRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(AgroSmartViewModel::class.java)) {
            return AgroSmartViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}