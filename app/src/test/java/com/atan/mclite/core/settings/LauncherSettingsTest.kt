package com.atan.mclite.core.settings

import org.junit.Assert.assertEquals
import org.junit.Test

class LauncherSettingsTest {
    @Test
    fun accentColor_fromKey_defaultsToGreen() {
        assertEquals(AccentColor.GREEN, AccentColor.fromKey(null))
        assertEquals(AccentColor.GREEN, AccentColor.fromKey("unknown"))
    }

    @Test
    fun accentColor_fromKey_supportsMonochrome() {
        assertEquals(AccentColor.MONOCHROME, AccentColor.fromKey("monochrome"))
        assertEquals(AccentColor.AMBER, AccentColor.fromKey("amber"))
    }
}
