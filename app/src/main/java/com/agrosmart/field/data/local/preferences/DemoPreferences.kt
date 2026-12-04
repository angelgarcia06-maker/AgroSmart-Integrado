package com.agrosmart.field.data.local.preferences

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "agrosmart_demo_prefs")

/** Configuración MQTT editable. Nunca se versionan credenciales en el repositorio. */
data class MqttSettings(
    val brokerUri: String = DEFAULT_BROKER,
    val tlsEnabled: Boolean = false,
    val username: String = "",
    val password: String = ""
) {
    companion object {
        const val DEFAULT_BROKER = "tcp://broker.hivemq.com:1883"
        const val DEFAULT_TLS_BROKER = "ssl://broker.hivemq.com:8883"
    }
}

enum class ThemeMode { SYSTEM, LIGHT, DARK }

class DemoPreferences(private val context: Context) {

    companion object {
        val KEY_ACTIVE_USER_ID = stringPreferencesKey("active_user_id")
        val KEY_WOKWI_PLOT = stringPreferencesKey("wokwi_plot")
        val KEY_WOKWI_ACTIVE = booleanPreferencesKey("wokwi_active")
        val KEY_SIMULATOR_ACTIVE = booleanPreferencesKey("simulator_active")
        val KEY_SIMULATED_SMS_LOG = stringPreferencesKey("simulated_sms_log")
        val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
        val KEY_MQTT_BROKER = stringPreferencesKey("mqtt_broker")
        val KEY_MQTT_TLS = booleanPreferencesKey("mqtt_tls")
        val KEY_MQTT_USERNAME = stringPreferencesKey("mqtt_username")
        val KEY_MQTT_PASSWORD = stringPreferencesKey("mqtt_password")
        val KEY_LAST_BACKUP_AT = stringPreferencesKey("last_backup_at")
    }

    val activeUserIdFlow: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[KEY_ACTIVE_USER_ID] ?: "USR-02"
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

    val themeModeFlow: Flow<ThemeMode> = context.dataStore.data.map { prefs ->
        runCatching { ThemeMode.valueOf(prefs[KEY_THEME_MODE] ?: ThemeMode.SYSTEM.name) }
            .getOrDefault(ThemeMode.SYSTEM)
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[KEY_THEME_MODE] = mode.name }
    }

    val mqttSettingsFlow: Flow<MqttSettings> = context.dataStore.data.map { prefs ->
        MqttSettings(
            brokerUri = prefs[KEY_MQTT_BROKER] ?: MqttSettings.DEFAULT_BROKER,
            tlsEnabled = prefs[KEY_MQTT_TLS] ?: false,
            username = prefs[KEY_MQTT_USERNAME] ?: "",
            password = prefs[KEY_MQTT_PASSWORD] ?: ""
        )
    }

    suspend fun setMqttSettings(settings: MqttSettings) {
        context.dataStore.edit { prefs ->
            prefs[KEY_MQTT_BROKER] = settings.brokerUri.trim()
            prefs[KEY_MQTT_TLS] = settings.tlsEnabled
            prefs[KEY_MQTT_USERNAME] = settings.username.trim()
            prefs[KEY_MQTT_PASSWORD] = settings.password
        }
    }

    val lastBackupAtFlow: Flow<Long?> = context.dataStore.data.map { prefs ->
        prefs[KEY_LAST_BACKUP_AT]?.toLongOrNull()
    }

    suspend fun setLastBackupAt(epochMs: Long) {
        context.dataStore.edit { it[KEY_LAST_BACKUP_AT] = epochMs.toString() }
    }
}
