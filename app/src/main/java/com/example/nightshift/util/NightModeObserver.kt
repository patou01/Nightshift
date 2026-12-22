package com.example.nightshift.util

import android.app.UiModeManager
import android.content.BroadcastReceiver
import android.content.ComponentCallbacks2
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Configuration
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Real-time system observer that detects when the system enters or exits Dark Theme / Night Mode.
 *
 * Uses system configuration (Configuration.UI_MODE_NIGHT_MASK), UiModeManager,
 * ComponentCallbacks2, and ACTION_CONFIGURATION_CHANGED broadcasts.
 */
class NightModeObserver(private val context: Context) {

    private val _isNightModeActive = MutableStateFlow(isSystemInNightMode(context))
    val isNightModeActive: StateFlow<Boolean> = _isNightModeActive.asStateFlow()

    private var isObserving = false

    private val componentCallbacks = object : ComponentCallbacks2 {
        override fun onConfigurationChanged(newConfig: Configuration) {
            val isNight = (newConfig.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
            _isNightModeActive.value = isNight
        }

        @Deprecated("Deprecated in Java", ReplaceWith("Unit"))
        @Suppress("DEPRECATION")
        override fun onLowMemory() {}
        override fun onTrimMemory(level: Int) {}
    }

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == Intent.ACTION_CONFIGURATION_CHANGED) {
                context?.let {
                    _isNightModeActive.value = isSystemInNightMode(it)
                }
            }
        }
    }

    fun startObserving() {
        if (isObserving) return
        isObserving = true

        _isNightModeActive.value = isSystemInNightMode(context)

        try {
            context.registerComponentCallbacks(componentCallbacks)
        } catch (e: Exception) {
            e.printStackTrace()
        }

        try {
            val filter = IntentFilter(Intent.ACTION_CONFIGURATION_CHANGED)
            context.registerReceiver(receiver, filter)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun stopObserving() {
        if (!isObserving) return
        isObserving = false

        try {
            context.unregisterComponentCallbacks(componentCallbacks)
        } catch (e: Exception) {
            e.printStackTrace()
        }

        try {
            context.unregisterReceiver(receiver)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    /**
     * Manually updates the night mode active state. Useful for unit testing or manual overrides.
     */
    fun updateNightModeState(isNight: Boolean) {
        _isNightModeActive.value = isNight
    }

    companion object {
        /**
         * Checks if system is currently in Dark Theme / Night Mode using Configuration and UiModeManager.
         */
        fun isSystemInNightMode(context: Context): Boolean {
            return try {
                val config = context.resources.configuration
                val nightModeFlags = config.uiMode and Configuration.UI_MODE_NIGHT_MASK
                if (nightModeFlags == Configuration.UI_MODE_NIGHT_YES) {
                    true
                } else {
                    val uiModeManager = context.getSystemService(Context.UI_MODE_SERVICE) as? UiModeManager
                    uiModeManager?.nightMode == UiModeManager.MODE_NIGHT_YES
                }
            } catch (_: Exception) {
                false
            }
        }
    }
}
