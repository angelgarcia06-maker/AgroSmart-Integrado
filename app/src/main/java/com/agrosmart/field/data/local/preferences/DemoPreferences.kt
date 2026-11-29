package com.agrosmart.field.data.local.preferences

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "agrosmart_demo_prefs")

class DemoPreferences(private val context: Context) {

    companion object {
        val KEY_ACTIVE_USER_ID = stringPreferencesKey("active_user_id")
        val KEY_WOKWI_PLOT = stringPreferencesKey("wokwi_plot")
        val KEY_WOKWI_ACTIVE = booleanPreferencesKey("wokwi_active")
        val KEY_SIMULATOR_ACTIVE = booleanPreferencesKey("simulator_active")
        val KEY_SIMULATED_SMS_LOG = stringPreferencesKey("simulated_sms_log")
    }

    val activeUserIdFlow: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[KEY_ACTIVE_USER_ID] ?: "USR-02" // default to Technician for full demo visibility
    }

    val wokwiPlotIdFlow = context.dataStore.data.map { it[KEY_WOKWI_PLOT] ?: "P-01" }

    suspend fun setWokwiPlot(plotId: String) {
        context.dataStore.edit { it[KEY_WOKWI_PLOT] = plotId }
    }

    val isWokwiActiveFlow: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_WOKWI_ACTIVE] ?: false
    }

    suspend fun setWokwiActive(active: Boolean) {
        context.dataStore.edit { prefs -> prefs[KEY_WOKWI_ACTIVE] = active }
    }

    val isSimulatorActiveFlow: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_SIMULATOR_ACTIVE] ?: true
    }

    val simulatedSmsLogFlow: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[KEY_SIMULATED_SMS_LOG] ?: ""
    }

    suspend fun setActiveUserId(userId: String) {
        context.dataStore.edit { prefs ->
            prefs[KEY_ACTIVE_USER_ID] = userId
        }
    }

    suspend fun setSimulatorActive(active: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_SIMULATOR_ACTIVE] = active
        }
    }

    suspend fun appendSimulatedSms(message: String) {
        context.dataStore.edit { prefs ->
            val existing = prefs[KEY_SIMULATED_SMS_LOG] ?: ""
            val entry = "[${java.text.SimpleDateFormat("dd/MM/yyyy HH:mm", java.util.Locale.getDefault()).format(java.util.Date())}]\n$message"
            prefs[KEY_SIMULATED_SMS_LOG] = if (existing.isEmpty()) entry else "$entry\n---\n$existing"
        }
    }

    suspend fun clearSmsLog() {
        context.dataStore.edit { prefs ->
            prefs[KEY_SIMULATED_SMS_LOG] = ""
        }
    }
}

