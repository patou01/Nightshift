package com.example.nightshift.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ColorCodeParserTest {

    @Test
    fun parseHex6WithAndWithoutHash() {
        assertEquals(Triple(255, 191, 0), ColorCodeParser.parseColorCode("#FFBF00"))
        assertEquals(Triple(255, 191, 0), ColorCodeParser.parseColorCode("  ffbf00 "))
        assertEquals(Triple(0, 0, 0), ColorCodeParser.parseColorCode("#000000"))
    }

    @Test
    fun parseHex3WithHash() {
        assertEquals(Triple(255, 0, 0), ColorCodeParser.parseColorCode("#F00"))
        assertEquals(Triple(17, 34, 51), ColorCodeParser.parseColorCode("#123"))
    }

    @Test
    fun parseDecimalRgbFormats() {
        assertEquals(Triple(255, 147, 41), ColorCodeParser.parseColorCode("255, 147, 41"))
        assertEquals(Triple(255, 147, 41), ColorCodeParser.parseColorCode("255,147,41"))
        assertEquals(Triple(255, 147, 41), ColorCodeParser.parseColorCode("255 147 41"))
        assertEquals(Triple(10, 20, 30), ColorCodeParser.parseColorCode("rgb(10, 20, 30)"))
    }

    @Test
    fun rejectOutOfRangeAndInvalidInputs() {
        assertNull(ColorCodeParser.parseColorCode(""))
        assertNull(ColorCodeParser.parseColorCode("#GGGGGG"))
        assertNull(ColorCodeParser.parseColorCode("256, 0, 0"))
        assertNull(ColorCodeParser.parseColorCode("255, 0"))
        assertNull(ColorCodeParser.parseColorCode("123"))
    }

    @Test
    fun formatHexClampsAndFormatsUppercase() {
        assertEquals("#FFBF00", ColorCodeParser.formatHex(255, 191, 0))
        assertEquals("#00FF00", ColorCodeParser.formatHex(-10, 300, 0))
    }
}
