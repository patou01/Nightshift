package com.example.nightshift.service

import android.app.PendingIntent
import android.content.Intent
import android.graphics.drawable.Icon
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.example.nightshift.MainActivity
import com.example.nightshift.R
import com.example.nightshift.data.DimmerConfig
import com.example.nightshift.data.DimmerRepository
import com.example.nightshift.util.OverlayPermissionHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Quick Settings Tile for toggling the Night Shift screen dimmer from the notification shade.
 */
class NightShiftTileService : TileService() {

    private val tileScope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private var listenJob: Job? = null

    override fun onStartListening() {
        super.onStartListening()
        val repository = DimmerRepository.getInstance(applicationContext)
        listenJob?.cancel()
        listenJob = tileScope.launch {
            repository.configFlow.collectLatest { config ->
                updateTile(config)
            }
        }
    }

    override fun onStopListening() {
        listenJob?.cancel()
        listenJob = null
        super.onStopListening()
    }

    override fun onClick() {
        super.onClick()
        if (!OverlayPermissionHelper.canDimScreen(this)) {
            val intent = Intent(this, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            }
            val pendingIntent = PendingIntent.getActivity(
                this,
                0,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            startActivityAndCollapse(pendingIntent)
            return
        }

        val repository = DimmerRepository.getInstance(applicationContext)
        tileScope.launch {
            val current = repository.configFlow.first()
            val nextEnabled = !current.isServiceEnabled
            repository.setServiceEnabled(nextEnabled)
            if (nextEnabled) {
                ScreenDimmerService.startService(applicationContext)
            } else if (!current.isAutoNightModeEnabled || !current.isSystemNightModeActive) {
                ScreenDimmerService.stopService(applicationContext)
            }
            updateTile(current.copy(isServiceEnabled = nextEnabled))
        }
    }

    private fun updateTile(config: DimmerConfig) {
        val tile = qsTile ?: return
        val hasPermission = OverlayPermissionHelper.canDimScreen(this)
        tile.icon = Icon.createWithResource(this, R.mipmap.ic_launcher)
        tile.label = "Night Shift"
        if (!hasPermission) {
            tile.state = Tile.STATE_INACTIVE
            tile.subtitle = "Needs Permission"
        } else if (config.isOverlayActive) {
            tile.state = Tile.STATE_ACTIVE
            tile.subtitle = "${(config.effectiveIntensity * 100).roundToInt()}% dim"
        } else {
            tile.state = Tile.STATE_INACTIVE
            tile.subtitle = "Off"
        }
        tile.updateTile()
    }

    override fun onDestroy() {
        listenJob?.cancel()
        tileScope.cancel()
        super.onDestroy()
    }
}
