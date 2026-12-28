package com.promyth74.armax.data

import org.junit.Assert.assertEquals
import org.junit.Test

class SettingsValidationTest {

    @Test
    fun callsignSanitizerStripsInvalidCharsAndCapsLength() {
        assertEquals("PROMYTH_74", SettingsSanitizer.sanitizeCallsign("  promyth_74!!  "))
        assertEquals("OPERATOR-74", SettingsSanitizer.sanitizeCallsign("   "))
        assertEquals(16, SettingsSanitizer.sanitizeCallsign("ABCDEFGHIJKLMNOPQRSTUVWXYZ").length)
    }

    @Test
    fun numericClampersEnforceSafeBounds() {
        assertEquals(60, SettingsSanitizer.clampFpsCap(62))
        assertEquals(120, SettingsSanitizer.clampFpsCap(240))
        assertEquals(0.2f, SettingsSanitizer.clampSensitivity(-1f), 0.001f)
        assertEquals(2.5f, SettingsSanitizer.clampSensitivity(9f), 0.001f)
        assertEquals(0.05f, SettingsSanitizer.clampColorTolerance(0.0f), 0.001f)
        assertEquals(0.60f, SettingsSanitizer.clampColorTolerance(1.0f), 0.001f)
        assertEquals(1.0f, SettingsSanitizer.clampNormalized(1.5f), 0.001f)
    }

    @Test
    fun gameModeFromIdFallsBackToSolo() {
        assertEquals(GameMode.TDM, GameMode.fromId("TDM"))
        assertEquals(GameMode.SOLO, GameMode.fromId("UNKNOWN"))
    }
}
