package com.example.nightshift.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.view.WindowManager
import androidx.core.app.NotificationCompat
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
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

/**
 * Foreground Service that manages the dimmer lifecycle, notification, and fallback
 * [WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY] when [DimmerAccessibilityService]
 * is not enabled.
 */
class ScreenDimmerService : Service() {

    private var fallbackOverlayController: DimmerOverlayController? = null

    private val serviceScope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private var configCollectJob: Job? = null

    private var lastConfig: DimmerConfig? = null
    private lateinit var dimmerRepository: DimmerRepository

    override fun onCreate() {
        super.onCreate()
        dimmerRepository = DimmerRepository.getInstance(applicationContext)
        val windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        fallbackOverlayController = DimmerOverlayController(
            context = this,
            windowManager = windowManager,
            windowType = WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            // Keep window alpha strictly below Android 12+'s 0.8f untrusted-touch threshold
            // when falling back to TYPE_APPLICATION_OVERLAY.
            windowAlpha = FALLBACK_WINDOW_ALPHA,
        )
        createNotificationChannel()
        startForegroundServiceInternal()
        observeConfigChanges()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                serviceScope.launch {
                    dimmerRepository.setServiceEnabled(enabled = false)
                }
                stopForegroundAndSelf()
                return START_NOT_STICKY
            }
            ACTION_START -> {
                startForegroundServiceInternal()
            }
        }
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun startForegroundServiceInternal() {
        val notification = createNotification()
        startForeground(
            NOTIFICATION_ID,
            notification,
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE,
        )
    }

    private fun observeConfigChanges() {
        configCollectJob?.cancel()
        configCollectJob = serviceScope.launch {
            combine(
                dimmerRepository.configFlow.distinctUntilChanged(),
                DimmerAccessibilityService.isConnected,
            ) { config, isAccessibilityConnected ->
                config to isAccessibilityConnected
            }.collectLatest { (config, isAccessibilityConnected) ->
                val isNightModeTransition = lastConfig != null && (
                    lastConfig?.isSystemNightModeActive != config.isSystemNightModeActive ||
                        lastConfig?.isAutoNightModeEnabled != config.isAutoNightModeEnabled
                    )
                lastConfig = config
                if (!config.isOverlayActive) {
                    fallbackOverlayController?.remove(smooth = true)
                    stopForegroundAndSelf()
                } else if (isAccessibilityConnected) {
                    // DimmerAccessibilityService renders the trusted TYPE_ACCESSIBILITY_OVERLAY,
                    // so remove the untrusted fallback overlay to avoid double-dimming and
                    // FLAG_WINDOW_IS_OBSCURED touch blocking.
                    fallbackOverlayController?.remove(smooth = false)
                } else if (OverlayPermissionHelper.hasOverlayPermission(this@ScreenDimmerService)) {
                    val durationMs = if (isNightModeTransition) 800L else 200L
                    fallbackOverlayController?.showOrUpdate(config.overlayColorInt, durationMs)
                } else {
                    fallbackOverlayController?.remove(smooth = false)
                }
            }
        }
    }

    private fun stopForegroundAndSelf() {
        fallbackOverlayController?.remove(smooth = false)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } else {
            @Suppress("DEPRECATION")
            stopForeground(true)
        }
        stopSelf()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Screen Dimmer Service",
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = "Keeps the screen dimmer overlay active"
                setSound(null, null)
                enableVibration(false)
            }
            val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }

    private fun createNotification(): Notification {
        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingOpenAppIntent = PendingIntent.getActivity(
            this,
            0,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val stopIntent = Intent(this, ScreenDimmerService::class.java).apply {
            action = ACTION_STOP
        }
        val pendingStopIntent = PendingIntent.getService(
            this,
            1,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Night Shift Dimmer Active")
            .setContentText("Screen dimmer is filtering your display.")
            .setSmallIcon(R.mipmap.ic_launcher)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(pendingOpenAppIntent)
            .addAction(
                android.R.drawable.ic_menu_close_clear_cancel,
                "Turn Off",
                pendingStopIntent,
            )
            .build()
    }

    override fun onDestroy() {
        fallbackOverlayController?.destroy()
        fallbackOverlayController = null
        configCollectJob?.cancel()
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val CHANNEL_ID = "screen_dimmer_channel"
        const val NOTIFICATION_ID = 1001
        private const val FALLBACK_WINDOW_ALPHA = 0.79f

        const val ACTION_START = "com.example.nightshift.action.START_DIMMER"
        const val ACTION_STOP = "com.example.nightshift.action.STOP_DIMMER"

        fun startService(context: Context) {
            val intent = Intent(context, ScreenDimmerService::class.java).apply {
                action = ACTION_START
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stopService(context: Context) {
            val intent = Intent(context, ScreenDimmerService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }
    }
}
