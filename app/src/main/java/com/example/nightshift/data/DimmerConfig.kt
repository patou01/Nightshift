package com.example.nightshift.data

import androidx.annotation.FloatRange
import androidx.annotation.IntRange

/**
 * Data model representing the configuration for the screen dimmer overlay.
 *
 * @property intensity Intensity of dimming overlay, range 0.0f (no dim) to 0.8f (max dim).
 * @property red Red component of tint color, 0 to 255.
 * @property green Green component of tint color, 0 to 255.
 * @property blue Blue component of tint color, 0 to 255.
 * @property isServiceEnabled Whether the dimmer overlay service is manually turned on.
 * @property isAutoNightModeEnabled Whether night mode should automatically activate / ramp up dimmer.
 * @property nightModeMultiplier Multiplier applied to intensity when system Night Mode is auto-active (1.0f to 2.0f).
 * @property isSystemNightModeActive Current real-time state of system Dark Theme / Night Mode.
 */
data class DimmerConfig(
    @param:FloatRange(from = 0.0, to = 0.8)
    val intensity: Float = 0.3f,
    @param:IntRange(from = 0, to = 255)
    val red: Int = 0,
    @param:IntRange(from = 0, to = 255)
    val green: Int = 0,
    @param:IntRange(from = 0, to = 255)
    val blue: Int = 0,
    val isServiceEnabled: Boolean = false,
    val isAutoNightModeEnabled: Boolean = false,
    @param:FloatRange(from = 1.0, to = 2.0)
    val nightModeMultiplier: Float = 1.25f,
    val isSystemNightModeActive: Boolean = false
) {
    /**
     * Alias getter for service enabled state.
     */
    val isEnabled: Boolean
        get() = isServiceEnabled

    /**
     * Calculates the effective dimming intensity considering auto night mode and night mode multiplier.
     * When auto night mode is enabled and system Night Mode is active, the base intensity is multiplied
     * by nightModeMultiplier and clamped to [0.0f, 0.8f].
     */
    val effectiveIntensity: Float
        get() = calculateEffectiveIntensity(isSystemNightModeActive)

    /**
     * Determines whether the dimming overlay should be active on screen.
     * Overlay is active if either manual isServiceEnabled is true OR auto night mode is enabled and system Night Mode is active.
     */
    val isOverlayActive: Boolean
        get() = isServiceEnabled || (isAutoNightModeEnabled && isSystemNightModeActive)

    /**
     * Computes the ARGB color integer for the overlay view using effective intensity and RGB colors.
     */
    val overlayColorInt: Int
        get() {
            val alpha = (effectiveIntensity.coerceIn(0.0f, 0.8f) * 255).toInt().coerceIn(0, 255)
            val r = red.coerceIn(0, 255)
            val g = green.coerceIn(0, 255)
            val b = blue.coerceIn(0, 255)
            return (alpha shl 24) or (r shl 16) or (g shl 8) or b
        }

    /**
     * Helper calculation method for calculating ramped intensity given custom night mode active state.
     */
    fun calculateEffectiveIntensity(systemNightModeActive: Boolean = isSystemNightModeActive): Float {
        val base = intensity.coerceIn(0.0f, 0.8f)
        return if (isAutoNightModeEnabled && systemNightModeActive) {
            (base * nightModeMultiplier.coerceAtLeast(1.0f)).coerceIn(0.0f, 0.8f)
        } else {
            base
        }
    }
}
