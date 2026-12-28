package com.promyth74.armax.radar

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OfflineGpsRadarMathTest {

    @Test
    fun haversineMatchesKnownEarthDistance() {
        // ~111.195 km per degree of latitude along a meridian
        val dist = OfflineGpsRadar.haversineDistanceMeters(0.0, 0.0, 1.0, 0.0)
        assertEquals(111_195.0, dist, 200.0)
        assertEquals(0.0, OfflineGpsRadar.haversineDistanceMeters(20.0, 85.0, 20.0, 85.0), 0.01)
    }

    @Test
    fun bearingsMatchCardinalDirectionsAndRelativeWrap() {
        val north = OfflineGpsRadar.bearingDegrees(0.0, 0.0, 1.0, 0.0)
        val east = OfflineGpsRadar.bearingDegrees(0.0, 0.0, 0.0, 1.0)
        val south = OfflineGpsRadar.bearingDegrees(1.0, 0.0, 0.0, 0.0)
        val west = OfflineGpsRadar.bearingDegrees(0.0, 1.0, 0.0, 0.0)

        assertEquals(0f, north, 0.5f)
        assertEquals(90f, east, 0.5f)
        assertEquals(180f, south, 0.5f)
        assertEquals(270f, west, 0.5f)

        assertEquals(-10f, OfflineGpsRadar.relativeBearingDegrees(350f, 0f), 0.01f)
        assertEquals(20f, OfflineGpsRadar.relativeBearingDegrees(10f, 350f), 0.01f)
    }

    @Test
    fun computeRadarBlipsProducesDistanceAndRelativeBearing() {
        val blips = OfflineGpsRadar.computeRadarBlips(
            myLat = 20.0,
            myLon = 85.0,
            myHeadingDeg = 90f, // facing East
            points = listOf(
                RadarGeoPoint("drop", "AIRDROP", RadarBlipType.AIRDROP, 20.0, 85.001),
            ),
        )
        assertEquals(1, blips.size)
        assertTrue(blips[0].distanceMeters in 90.0..120.0)
        assertEquals(0f, blips[0].relativeBearingDeg, 2f) // Due East while facing East = straight ahead
    }
}
