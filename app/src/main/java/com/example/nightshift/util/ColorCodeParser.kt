package com.example.nightshift.util

import java.util.Locale

/**
 * Utility for parsing and formatting RGB/Hex color codes entered by the user.
 *
 * Supported input formats:
 * - 6-digit hex with or without `#` (e.g. `#FFBF00`, `ffbf00`)
 * - 3-digit hex with `#` (e.g. `#F90`)
 * - Comma- or space-separated decimal RGB values, optionally wrapped in `rgb(...)`
 *   (e.g. `255, 191, 0`, `255 191 0`, `rgb(255, 191, 0)`)
 */
object ColorCodeParser {

    private val HEX_6_REGEX = Regex("^#?([0-9a-fA-F]{6})$")
    private val HEX_3_REGEX = Regex("^#([0-9a-fA-F]{3})$")
    private val RGB_REGEX = Regex("^(?:rgb\\s*\\(\\s*)?(\\d{1,3})\\s*[,\\s]\\s*(\\d{1,3})\\s*[,\\s]\\s*(\\d{1,3})\\s*\\)?$", RegexOption.IGNORE_CASE)

    /**
     * Parses [input] into an `(R, G, B)` triple where each channel is in `0..255`,
     * or returns `null` if the input is not a valid color code.
     */
    fun parseColorCode(input: String): Triple<Int, Int, Int>? {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return null

        HEX_6_REGEX.matchEntire(trimmed)?.let { match ->
            val hex = match.groupValues[1]
            val r = hex.substring(0, 2).toInt(16)
            val g = hex.substring(2, 4).toInt(16)
            val b = hex.substring(4, 6).toInt(16)
            return Triple(r, g, b)
        }

        HEX_3_REGEX.matchEntire(trimmed)?.let { match ->
            val hex = match.groupValues[1]
            val r = "${hex[0]}${hex[0]}".toInt(16)
            val g = "${hex[1]}${hex[1]}".toInt(16)
            val b = "${hex[2]}${hex[2]}".toInt(16)
            return Triple(r, g, b)
        }

        RGB_REGEX.matchEntire(trimmed)?.let { match ->
            val r = match.groupValues[1].toIntOrNull() ?: return null
            val g = match.groupValues[2].toIntOrNull() ?: return null
            val b = match.groupValues[3].toIntOrNull() ?: return null
            if (r in 0..255 && g in 0..255 && b in 0..255) {
                return Triple(r, g, b)
            }
        }

        return null
    }

    /**
     * Formats `(red, green, blue)` into uppercase `#RRGGBB` hex notation.
     */
    fun formatHex(red: Int, green: Int, blue: Int): String {
        return String.format(
            Locale.US,
            "#%02X%02X%02X",
            red.coerceIn(0, 255),
            green.coerceIn(0, 255),
            blue.coerceIn(0, 255),
        )
    }
}
