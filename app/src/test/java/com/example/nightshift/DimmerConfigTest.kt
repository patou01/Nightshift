package com.example.nightshift

import com.example.nightshift.data.DimmerConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DimmerConfigTest {

    @Test
    fun defaultValues_areCorrect() {
        val config = DimmerConfig()
        assertEquals(0.3f, config.intensity, 0.001f)
        assertEquals(0, config.red)
        assertEquals(0, config.green)
        assertEquals(0, config.blue)
        assertFalse(config.isServiceEnabled)
        assertFalse(config.isEnabled)
        assertFalse(config.isAutoNightModeEnabled)
        assertEquals(1.25f, config.nightModeMultiplier, 0.001f)
        assertFalse(config.isSystemNightModeActive)
    }

    @Test
    fun intensityClamping_worksForOverlayColorInt() {
        val configOver = DimmerConfig(intensity = 0.95f, red = 255, green = 100, blue = 50)
        // Intensity is clamped to 0.8f max -> alpha = (0.8 * 255) = 204
        val expectedAlpha = (0.8f * 255).toInt()
        val colorInt = configOver.overlayColorInt
        val alpha = (colorInt ushr 24) and 0xFF
        val red = (colorInt ushr 16) and 0xFF
        val green = (colorInt ushr 8) and 0xFF
        val blue = colorInt and 0xFF

        assertEquals(expectedAlpha, alpha)
        assertEquals(255, red)
        assertEquals(100, green)
        assertEquals(50, blue)

        val configUnder = DimmerConfig(intensity = -0.5f, red = 0, green = 0, blue = 0)
        // Intensity clamped to 0.0f -> alpha = 0
        assertEquals(0, (configUnder.overlayColorInt ushr 24) and 0xFF)
    }

    @Test
    fun customConfig_preservesToggles() {
        val config = DimmerConfig(
            intensity = 0.5f,
            red = 120,
            green = 80,
            blue = 40,
            isServiceEnabled = true,
            isAutoNightModeEnabled = true,
            nightModeMultiplier = 1.4f
        )
        assertTrue(config.isServiceEnabled)
        assertTrue(config.isEnabled)
        assertTrue(config.isAutoNightModeEnabled)
        assertEquals(0.5f, config.intensity, 0.001f)
        assertEquals(1.4f, config.nightModeMultiplier, 0.001f)
    }

    @Test
    fun autoNightMode_effectiveIntensity_calculatesCorrectAutoRamp() {
        // Base intensity 0.3f, multiplier 1.5f -> ramped = 0.45f
        val config = DimmerConfig(
            intensity = 0.3f,
            isAutoNightModeEnabled = true,
            nightModeMultiplier = 1.5f
        )

        // When system night mode is NOT active -> returns base intensity (0.3f)
        assertEquals(0.3f, config.calculateEffectiveIntensity(systemNightModeActive = false), 0.001f)

        // When system night mode IS active -> returns ramped intensity (0.45f)
        assertEquals(0.45f, config.calculateEffectiveIntensity(systemNightModeActive = true), 0.001f)

        // Test max clamp (0.8f max)
        val highConfig = DimmerConfig(
            intensity = 0.6f,
            isAutoNightModeEnabled = true,
            nightModeMultiplier = 1.8f
        )
        // 0.6 * 1.8 = 1.08 -> clamped to 0.8f
        assertEquals(0.8f, highConfig.calculateEffectiveIntensity(systemNightModeActive = true), 0.001f)
    }

    @Test
    fun autoNightMode_isOverlayActive_triggersCorrectly() {
        // 1. Manual OFF, Auto OFF, System Light -> inactive
        val c1 = DimmerConfig(isServiceEnabled = false, isAutoNightModeEnabled = false, isSystemNightModeActive = false)
        assertFalse(c1.isOverlayActive)

        // 2. Manual ON, Auto OFF, System Light -> active
        val c2 = DimmerConfig(isServiceEnabled = true, isAutoNightModeEnabled = false, isSystemNightModeActive = false)
        assertTrue(c2.isOverlayActive)

        // 3. Manual OFF, Auto ON, System Light -> inactive
        val c3 = DimmerConfig(isServiceEnabled = false, isAutoNightModeEnabled = true, isSystemNightModeActive = false)
        assertFalse(c3.isOverlayActive)

        // 4. Manual OFF, Auto ON, System Dark -> active (Auto trigger!)
        val c4 = DimmerConfig(isServiceEnabled = false, isAutoNightModeEnabled = true, isSystemNightModeActive = true)
        assertTrue(c4.isOverlayActive)

        // 5. Manual ON, Auto ON, System Dark -> active
        val c5 = DimmerConfig(isServiceEnabled = true, isAutoNightModeEnabled = true, isSystemNightModeActive = true)
        assertTrue(c5.isOverlayActive)
    }

    @Test
    fun overlayColorInt_usesEffectiveIntensityWhenAutoNightModeActive() {
        val configLight = DimmerConfig(
            intensity = 0.4f,
            red = 100,
            green = 100,
            blue = 100,
            isAutoNightModeEnabled = true,
            nightModeMultiplier = 1.5f,
            isSystemNightModeActive = false
        )
        val alphaLight = (configLight.overlayColorInt ushr 24) and 0xFF
        assertEquals((0.4f * 255).toInt(), alphaLight)

        val configDark = configLight.copy(isSystemNightModeActive = true)
        val alphaDark = (configDark.overlayColorInt ushr 24) and 0xFF
        // Ramped intensity = 0.4f * 1.5f = 0.6f
        assertEquals((0.6f * 255).toInt(), alphaDark)
    }
}
