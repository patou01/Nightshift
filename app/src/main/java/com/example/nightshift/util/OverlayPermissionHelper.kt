package com.example.nightshift.util

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import com.example.nightshift.service.DimmerAccessibilityService

/**
 * Permission utility for checking and requesting overlay permissions
 * (`SYSTEM_ALERT_WINDOW` and [DimmerAccessibilityService]).
 */
object OverlayPermissionHelper {

    /**
     * Checks whether the application has permission to draw overlays (`Settings.canDrawOverlays`).
     */
    fun hasOverlayPermission(context: Context): Boolean {
        return Settings.canDrawOverlays(context)
    }

    /**
     * Alias for [hasOverlayPermission].
     */
    fun hasPermission(context: Context): Boolean {
        return hasOverlayPermission(context)
    }

    /**
     * Checks whether [DimmerAccessibilityService] is enabled in system Accessibility settings
     * or currently connected.
     */
    fun isAccessibilityServiceEnabled(context: Context): Boolean {
        if (DimmerAccessibilityService.isConnected.value) {
            return true
        }
        val expectedComponent = ComponentName(context, DimmerAccessibilityService::class.java)
            .flattenToString()
        val enabledServices = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
        ) ?: return false
        return enabledServices.split(':').any { it.equals(expectedComponent, ignoreCase = true) }
    }

    /**
     * Returns true if either [DimmerAccessibilityService] is enabled or `SYSTEM_ALERT_WINDOW`
     * is granted.
     */
    fun canDimScreen(context: Context): Boolean {
        return isAccessibilityServiceEnabled(context) || hasOverlayPermission(context)
    }

    /**
     * Returns an [Intent] to open the system settings screen for granting overlay permission.
     */
    fun getOverlayPermissionIntent(context: Context): Intent {
        return Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:${context.packageName}"),
        ).apply {
            if (context !is android.app.Activity) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
    }

    /**
     * Launches the system settings screen for granting overlay permission.
     */
    fun requestOverlayPermission(context: Context) {
        context.startActivity(getOverlayPermissionIntent(context))
    }

    /**
     * Returns an [Intent] to open system Accessibility settings so the user can enable
     * [DimmerAccessibilityService] for trusted (non-touch-blocking) overlays.
     */
    fun getAccessibilitySettingsIntent(context: Context): Intent {
        return Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
            if (context !is android.app.Activity) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
    }

    /**
     * Launches system Accessibility settings.
     */
    fun requestAccessibilityPermission(context: Context) {
        context.startActivity(getAccessibilitySettingsIntent(context))
    }
}
