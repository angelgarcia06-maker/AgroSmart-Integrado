package com.agrosmart.field.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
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
import com.agrosmart.field.data.repository.AgroSmartRepository
import com.agrosmart.field.domain.model.ActionType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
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

    val averageMoisture: StateFlow<Double> = allReadings.combine(visiblePlots) { readings, plots ->
        val visiblePlotIds = plots.map { it.id }.toSet()
        val relevant = readings.filter { visiblePlotIds.contains(it.plotId) }
        if (relevant.isEmpty()) 31.2 else {
            val latestList = relevant.groupBy { "${it.plotId}_${it.depthCm}" }
                .values.mapNotNull { it.maxByOrNull { r -> r.timestampEpochMs } }
            if (latestList.isEmpty()) 31.2 else {
                val avg = latestList.map { it.soilMoisturePercent }.average()
                (avg * 10).toInt() / 10.0
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 31.2)

    val auditLogs: StateFlow<List<ThresholdAuditLogEntity>> = repository.getAllAuditLogsFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val simulatedSmsLog: StateFlow<String> = repository.simulatedSmsLogFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")

    val isWokwiActive: StateFlow<Boolean> = repository.isWokwiActiveFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)
    val wokwiStatus = repository.wokwiStatus
    val wokwiPlotId = repository.wokwiPlotIdFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    fun selectWokwiPlot(plotId: String) {
        viewModelScope.launch { repository.setWokwiPlot(plotId) }
    }

    fun toggleWokwi(active: Boolean) {
        viewModelScope.launch { repository.setWokwiActive(active) }
    }

    val isSimulatorActive: StateFlow<Boolean> = repository.isSimulatorActiveFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    // Calculated adherence percentage within 24 hours
    val adherencePercentage: StateFlow<Double> = actions.combine(allAlerts) { actionList, _ ->
        if (actionList.isEmpty()) {
            0.0
        } else {
            val attendedWithin24 = actionList.count { it.attendedWithin24h }
            val pct = (attendedWithin24.toDouble() / actionList.size.toDouble()) * 100.0
            (pct * 10).toInt() / 10.0
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    // Telemetry availability percentage
    val telemetryAvailability: StateFlow<Double> = sensors.combine(connectivityIncidents) { sensorList, _ ->
        if (sensorList.isEmpty()) {
            0.0
        } else {
            val totalExpected = sensorList.sumOf { it.expectedReadingsCount }
            val totalReceived = sensorList.sumOf { it.receivedReadingsCount }
            if (totalExpected == 0) 100.0 else {
                val ratio = (totalReceived.toDouble() / totalExpected.toDouble()) * 100.0
                minOf(100.0, (ratio * 10).toInt() / 10.0)
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 97.9)

    // Average water consumption m3/ha
    val avgWaterConsumptionM3Ha: StateFlow<Double?> = waterUsages.combine(visiblePlots) { records, _ ->
        if (records.isEmpty()) null else {
            val avg = records.map { it.m3PerHectare }.average()
            (avg * 10).toInt() / 10.0
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    fun getPlotFlow(plotId: String): Flow<PlotEntity?> = repository.getPlotByIdFlow(plotId)

    fun getReadingsHistory(plotId: String, depthCm: Int): Flow<List<SensorReadingEntity>> =
        repository.getHistoryForPlotAndDepthFlow(plotId, depthCm)

    fun getLatestReading(plotId: String, depthCm: Int): Flow<SensorReadingEntity?> =
        repository.getLatestReadingForPlotAndDepthFlow(plotId, depthCm)

    fun getThresholdsForPlot(plotId: String): Flow<List<IrrigationThresholdEntity>> =
        repository.getThresholdsForPlotFlow(plotId)

    fun switchUser(userId: String) {
        viewModelScope.launch {
            repository.switchActiveUser(userId)
        }
    }

    fun triggerRealisticReading(plotId: String, depthCm: Int) {
        viewModelScope.launch {
            repository.triggerRealisticReading(plotId, depthCm)
        }
    }

    fun simulateCustomMoisture(plotId: String, depthCm: Int, moisture: Double) {
        viewModelScope.launch {
            repository.simulateCustomMoisture(plotId, depthCm, moisture)
        }
    }

    fun simulateLowMoisture(plotId: String, depthCm: Int, moisture: Double = 22.0) {
        viewModelScope.launch {
            repository.simulateLowMoisture(plotId, depthCm, moisture)
        }
    }

    fun restoreNormalMoisture(plotId: String, depthCm: Int, moisture: Double = 32.5) {
        viewModelScope.launch {
            repository.restoreNormalMoisture(plotId, depthCm, moisture)
        }
    }

    fun simulateSensorDisconnect(sensorId: String, plotId: String) {
        viewModelScope.launch {
            repository.simulateSensorDisconnect(sensorId, plotId)
        }
    }

    fun restoreSensorConnection(sensorId: String, plotId: String) {
        viewModelScope.launch {
            repository.restoreSensorConnection(sensorId, plotId)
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

    fun updateThreshold(
        plotId: String,
        depthCm: Int,
        newMin: Double,
        newMax: Double,
        reason: String
    ) {
        viewModelScope.launch {
            val user = activeUser.value
            val userName = user?.name ?: "Usuario Demo"
            repository.updateThreshold(plotId, depthCm, newMin, newMax, reason, userName)
        }
    }

    fun addWaterUsageRecord(
        plotId: String,
        volumeM3: Double,
        areaHectares: Double,
        notes: String
    ) {
        viewModelScope.launch {
            repository.addWaterUsageRecord(plotId, volumeM3, areaHectares, notes)
        }
    }

    fun resetDemoData() {
        viewModelScope.launch {
            repository.resetDemoData()
        }
    }

    fun toggleSimulator(active: Boolean) {
        viewModelScope.launch {
            repository.setSimulatorActive(active)
        }
    }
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

