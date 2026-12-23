package com.themarto.chessclock.select_theme

import com.themarto.chessclock.select_theme.models.ThemeKey
import org.junit.Assert.*
import org.junit.Test

class ThemeUtilsTest {
    @Test fun legacyKeys() {
        for (id in 1..6) assertEquals(ThemeKey.Preset(id), ThemeUtils.presetKey(id))
        for (id in listOf(-1, 0, 7, Int.MAX_VALUE)) assertEquals(1, ThemeUtils.presetKey(id).id)
        assertNotEquals(ThemeKey.Custom(1), ThemeKey.Preset(1))
    }

    @Test fun opaqueHex() {
        assertEquals("#0060A8", ThemeUtils.hex(0xFF0060A8.toInt()))
    }
}
