package com.example.nightshift.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.nightshift.service.ScreenDimmerService
import com.example.nightshift.util.NightModeObserver
import com.example.nightshift.util.OverlayPermissionHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "dimmer_preferences")

/**
 * State manager and repository to store, update, and observe screen dimmer configuration.
 */
class DimmerRepository internal constructor(
    private val dataStore: DataStore<Preferences>,
    val nightModeObserver: NightModeObserver? = null,
    externalScope: CoroutineScope? = null,
    private val appContext: Context? = null,
) {
    private val scope = externalScope ?: CoroutineScope(Dispatchers.IO + SupervisorJob())

    object PreferencesKeys {
        val INTENSITY = floatPreferencesKey("dimmer_intensity")
        val RED = intPreferencesKey("dimmer_red")
        val GREEN = intPreferencesKey("dimmer_green")
        val BLUE = intPreferencesKey("dimmer_blue")
        val SERVICE_ENABLED = booleanPreferencesKey("dimmer_service_enabled")
        val IS_ENABLED = booleanPreferencesKey("dimmer_is_enabled")
        val AUTO_NIGHT_MODE = booleanPreferencesKey("dimmer_auto_night_mode")
        val NIGHT_MODE_MULTIPLIER = floatPreferencesKey("dimmer_night_mode_multiplier")
    }

    /**
     * Raw configuration flow directly from DataStore preferences.
     */
    val rawConfigFlow: Flow<DimmerConfig> = dataStore.data.map { preferences ->
        val enabled = preferences[PreferencesKeys.IS_ENABLED]
            ?: preferences[PreferencesKeys.SERVICE_ENABLED]
            ?: false
        DimmerConfig(
            intensity = preferences[PreferencesKeys.INTENSITY] ?: 0.3f,
            red = preferences[PreferencesKeys.RED] ?: 0,
            green = preferences[PreferencesKeys.GREEN] ?: 0,
            blue = preferences[PreferencesKeys.BLUE] ?: 0,
            isServiceEnabled = enabled,
            isAutoNightModeEnabled = preferences[PreferencesKeys.AUTO_NIGHT_MODE] ?: false,
            nightModeMultiplier = preferences[PreferencesKeys.NIGHT_MODE_MULTIPLIER] ?: 1.25f
        )
    }

    /**
     * Combined config flow combining DataStore settings with real-time system night mode observer state.
     */
    val configFlow: Flow<DimmerConfig> = if (nightModeObserver != null) {
        rawConfigFlow.combine(nightModeObserver.isNightModeActive) { config, isNightMode ->
            config.copy(isSystemNightModeActive = isNightMode)
        }
    } else {
        rawConfigFlow
    }

    val configState: StateFlow<DimmerConfig> = configFlow.stateIn(
        scope = scope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = DimmerConfig()
    )

    init {
        // Auto-trigger listener monitoring config changes for auto night mode service launch
        if (appContext != null) {
            scope.launch {
                configState.collect { config ->
                    if (config.isOverlayActive && OverlayPermissionHelper.hasOverlayPermission(appContext)) {
                        try {
                            ScreenDimmerService.startService(appContext)
                        } catch (e: Exception) {
                            e.printStackTrace()
                        }
                    }
                }
            }
        }
    }

    suspend fun updateIntensity(intensity: Float) {
        val clamped = intensity.coerceIn(0.0f, 0.8f)
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.INTENSITY] = clamped
        }
    }

    suspend fun updateRgb(red: Int, green: Int, blue: Int) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.RED] = red.coerceIn(0, 255)
            preferences[PreferencesKeys.GREEN] = green.coerceIn(0, 255)
            preferences[PreferencesKeys.BLUE] = blue.coerceIn(0, 255)
        }
    }

    suspend fun setEnabled(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.IS_ENABLED] = enabled
            preferences[PreferencesKeys.SERVICE_ENABLED] = enabled
        }
    }

    suspend fun setServiceEnabled(enabled: Boolean) {
        setEnabled(enabled)
    }

    suspend fun setAutoNightModeEnabled(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.AUTO_NIGHT_MODE] = enabled
        }
    }

    suspend fun updateNightModeMultiplier(multiplier: Float) {
        val clamped = multiplier.coerceIn(1.0f, 2.0f)
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.NIGHT_MODE_MULTIPLIER] = clamped
        }
    }

    suspend fun updateConfig(config: DimmerConfig) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.INTENSITY] = config.intensity.coerceIn(0.0f, 0.8f)
            preferences[PreferencesKeys.RED] = config.red.coerceIn(0, 255)
            preferences[PreferencesKeys.GREEN] = config.green.coerceIn(0, 255)
            preferences[PreferencesKeys.BLUE] = config.blue.coerceIn(0, 255)
            preferences[PreferencesKeys.IS_ENABLED] = config.isEnabled
            preferences[PreferencesKeys.SERVICE_ENABLED] = config.isEnabled
            preferences[PreferencesKeys.AUTO_NIGHT_MODE] = config.isAutoNightModeEnabled
            preferences[PreferencesKeys.NIGHT_MODE_MULTIPLIER] = config.nightModeMultiplier.coerceIn(1.0f, 2.0f)
        }
    }

    companion object {
        @Volatile
        private var INSTANCE: DimmerRepository? = null

        fun getInstance(context: Context): DimmerRepository {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: run {
                    val appContext = context.applicationContext
                    val observer = NightModeObserver(appContext).apply { startObserving() }
                    DimmerRepository(
                        dataStore = appContext.dataStore,
                        nightModeObserver = observer,
                        appContext = appContext
                    ).also { INSTANCE = it }
                }
            }
        }
    }
}
