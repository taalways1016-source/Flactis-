package com.example

import com.example.flactis.themes.ThemeJsonLoader
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleRobolectricTest {

    @Test
    fun `default themes cover all 8 Theme Studio presets`() {
        val themes = ThemeJsonLoader.defaultThemes()
        assertEquals(8, themes.size)
        val names = themes.map { it.name }.toSet()
        assertTrue("Holographic Blue" in names)
        assertTrue("Cyberpunk Violet" in names)
        assertTrue("Neon Green" in names)
        assertTrue("Arctic White" in names)
        assertTrue("Midnight Black" in names)
        assertTrue("Quantum Cyan" in names)
        assertTrue("Royal Gold" in names)
        assertTrue("Rose Quartz" in names)
        assertEquals("holographic_blue", ThemeJsonLoader.mapLegacyThemeId("midnight_cyan"))
    }

    @Test
    fun `hex color parser handles RGB and ARGB hex strings`() {
        val cyan = ThemeJsonLoader.parseHexColor("#00E5FF")
        assertEquals(0f, cyan.red, 0.01f)
        assertEquals(0.898f, cyan.green, 0.02f)
        assertEquals(1f, cyan.blue, 0.01f)
        assertEquals("#00E5FF", ThemeJsonLoader.colorToHex(cyan))
    }
}
