package com.example.nightshift.service

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import com.example.nightshift.data.DimmerConfig
import com.example.nightshift.data.DimmerRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

/**
 * AccessibilityService that renders the screen dimmer using [WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY].
 *
 * Unlike [WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY], an accessibility overlay is treated as
 * a trusted overlay by Android's InputDispatcher, so it does not trigger `FLAG_WINDOW_IS_OBSCURED`
 * and does not block touches on protected windows (e.g., 2FA approvals, permission dialogs).
 */
class DimmerAccessibilityService : AccessibilityService() {

    private var overlayController: DimmerOverlayController? = null
    private val serviceScope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private var configCollectJob: Job? = null
    private var lastConfig: DimmerConfig? = null

    override fun onServiceConnected() {
        super.onServiceConnected()
        val windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        overlayController = DimmerOverlayController(
            context = this,
            windowManager = windowManager,
            windowType = WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
        )
        _isConnected.value = true
        observeConfigChanges()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // No accessibility events are needed; this service only hosts the trusted dimmer overlay.
    }

    override fun onInterrupt() {
        overlayController?.remove(smooth = false)
    }

    override fun onUnbind(intent: Intent?): Boolean {
        _isConnected.value = false
        configCollectJob?.cancel()
        overlayController?.destroy()
        overlayController = null
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        _isConnected.value = false
        configCollectJob?.cancel()
        overlayController?.destroy()
        overlayController = null
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun observeConfigChanges() {
        val repository = DimmerRepository.getInstance(applicationContext)
        configCollectJob?.cancel()
        configCollectJob = serviceScope.launch {
            repository.configFlow
                .distinctUntilChanged()
                .collectLatest { config ->
                    val isNightModeTransition = lastConfig != null && (
                        lastConfig?.isSystemNightModeActive != config.isSystemNightModeActive ||
                            lastConfig?.isAutoNightModeEnabled != config.isAutoNightModeEnabled
                        )
                    lastConfig = config
                    if (!config.isOverlayActive) {
                        overlayController?.remove(smooth = true)
                    } else {
                        val durationMs = if (isNightModeTransition) 800L else 200L
                        overlayController?.showOrUpdate(config.overlayColorInt, durationMs)
                    }
                }
        }
    }

    companion object {
        private val _isConnected = MutableStateFlow(false)
        val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()
    }
}
