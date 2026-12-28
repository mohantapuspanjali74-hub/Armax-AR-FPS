package com.promyth74.armax.vision

import com.promyth74.armax.data.TeamPreference
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TeamColorSamplerTest {

    private fun rgb(r: Int, g: Int, b: Int): Int =
        (0xFF shl 24) or ((r and 0xFF) shl 16) or ((g and 0xFF) shl 8) or (b and 0xFF)

    @Test
    fun rgbToHsvMatchesPrimaryRedAndBlue() {
        val redHsv = TeamColorSampler.rgbToHsv(220, 30, 30)
        assertTrue("Red hue near 0/360", TeamColorSampler.circularHueDistance(redHsv[0], 0f) < 10f)
        assertTrue(redHsv[1] > 0.7f)

        val blueHsv = TeamColorSampler.rgbToHsv(30, 90, 230)
        assertTrue("Blue hue near 220", TeamColorSampler.circularHueDistance(blueHsv[0], 220f) < 15f)
        assertTrue(blueHsv[1] > 0.7f)
    }

    @Test
    fun classifiesDarkAndBrightRedUniformsUnderLightingShift() {
        val brightRed = List(13) { rgb(240, 40, 45) }
        val shadedRed = List(12) { rgb(110, 20, 25) }
        val result = TeamColorSampler.classifyRgbSamples(brightRed + shadedRed, tolerance = 0.22f)
        assertEquals(DetectedTeam.RED, result.team)
        assertTrue(TeamColorSampler.isFriendlyFire(TeamPreference.RED, result.team))
        assertFalse(TeamColorSampler.isFriendlyFire(TeamPreference.BLUE, result.team))
    }

    @Test
    fun classifiesBlueUniformAndIgnoresNeutralWhiteBackground() {
        val bluePixels = List(10) { rgb(40, 100, 235) }
        val neutralGray = List(15) { rgb(200, 200, 200) }
        val result = TeamColorSampler.classifyRgbSamples(bluePixels + neutralGray, tolerance = 0.22f)
        assertEquals(DetectedTeam.BLUE, result.team)
        assertTrue(TeamColorSampler.isFriendlyFire(TeamPreference.BLUE, result.team))
        assertFalse(TeamColorSampler.isFriendlyFire(TeamPreference.AUTO, result.team))
    }

    @Test
    fun neutralSceneReturnsUnknown() {
        val grays = List(25) { rgb(140, 140, 145) }
        assertEquals(DetectedTeam.UNKNOWN, TeamColorSampler.classifyRgbSamples(grays, tolerance = 0.22f).team)
    }
}
