package com.promyth74.armax.ar

import android.os.PowerManager
import org.junit.Assert.assertEquals
import org.junit.Test

class ThermalEcoGuardTest {

    @Test
    fun thermalStatusMapsToExpectedLevels() {
        assertEquals(ThermalStateLevel.COOL, ThermalEcoGuard.mapStatusToLevel(PowerManager.THERMAL_STATUS_NONE))
        assertEquals(ThermalStateLevel.COOL, ThermalEcoGuard.mapStatusToLevel(PowerManager.THERMAL_STATUS_LIGHT))
        assertEquals(ThermalStateLevel.WARM, ThermalEcoGuard.mapStatusToLevel(PowerManager.THERMAL_STATUS_MODERATE))
        assertEquals(ThermalStateLevel.HOT, ThermalEcoGuard.mapStatusToLevel(PowerManager.THERMAL_STATUS_SEVERE))
        assertEquals(ThermalStateLevel.CRITICAL, ThermalEcoGuard.mapStatusToLevel(PowerManager.THERMAL_STATUS_CRITICAL))
        assertEquals(ThermalStateLevel.CRITICAL, ThermalEcoGuard.mapStatusToLevel(PowerManager.THERMAL_STATUS_EMERGENCY))
    }

    @Test
    fun thermalStatusMapsToExpectedThrottleIntervals() {
        assertEquals(0L, ThermalEcoGuard.minIntervalForStatus(PowerManager.THERMAL_STATUS_NONE))
        assertEquals(66L, ThermalEcoGuard.minIntervalForStatus(PowerManager.THERMAL_STATUS_MODERATE))
        assertEquals(125L, ThermalEcoGuard.minIntervalForStatus(PowerManager.THERMAL_STATUS_SEVERE))
        assertEquals(250L, ThermalEcoGuard.minIntervalForStatus(PowerManager.THERMAL_STATUS_CRITICAL))
    }
}
