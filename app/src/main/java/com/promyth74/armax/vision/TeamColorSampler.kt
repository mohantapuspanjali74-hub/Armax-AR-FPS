package com.promyth74.armax.vision

import android.graphics.Bitmap
import com.promyth74.armax.data.TeamPreference
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

enum class DetectedTeam(val label: String) {
    RED("RED"),
    BLUE("BLUE"),
    UNKNOWN("NEUTRAL"),
}

data class Point2D(
    val x: Float,
    val y: Float,
)

data class TeamSampleResult(
    val team: DetectedTeam,
    val redVotes: Int,
    val blueVotes: Int,
    val validSamples: Int,
)

/**
 * Lighting-stable Team Deathmatch (Red/Blue) torso classifier.
 *
 * Samples a **5×5 pixel grid** inside the detected torso quad via bilinear interpolation,
 * converts RGB to HSV to isolate hue from brightness changes, and blocks friendly fire
 * when torso hue matches the shooter's team within the Settings tolerance slider.
 */
object TeamColorSampler {
    const val GRID_SIZE = 5
    private const val BLUE_CENTER_HUE = 220f
    private const val MIN_SATURATION = 0.22f
    private const val MIN_VALUE = 0.15f

    /**
     * Samples a 5×5 grid inside the normalized `[0..1]` torso quad
     * ordered `[leftShoulder, rightShoulder, rightHip, leftHip]`.
     */
    fun sampleTorsoTeam(
        bitmap: Bitmap,
        normalizedTorsoQuad: List<Point2D>,
        tolerance: Float,
    ): TeamSampleResult {
        if (normalizedTorsoQuad.size < 4 || bitmap.width <= 0 || bitmap.height <= 0) {
            return TeamSampleResult(DetectedTeam.UNKNOWN, 0, 0, 0)
        }

        val tl = normalizedTorsoQuad[0]
        val tr = normalizedTorsoQuad[1]
        val br = normalizedTorsoQuad[2]
        val bl = normalizedTorsoQuad[3]

        val colors = ArrayList<Int>(GRID_SIZE * GRID_SIZE)
        for (row in 0 until GRID_SIZE) {
            val v = (row + 0.5f) / GRID_SIZE.toFloat()
            for (col in 0 until GRID_SIZE) {
                val u = (col + 0.5f) / GRID_SIZE.toFloat()
                // Bilinear interpolation inside torso quad
                val topX = tl.x + (tr.x - tl.x) * u
                val topY = tl.y + (tr.y - tl.y) * u
                val botX = bl.x + (br.x - bl.x) * u
                val botY = bl.y + (br.y - bl.y) * u
                val nx = (topX + (botX - topX) * v).coerceIn(0f, 1f)
                val ny = (topY + (botY - topY) * v).coerceIn(0f, 1f)

                val px = (nx * (bitmap.width - 1)).toInt().coerceIn(0, bitmap.width - 1)
                val py = (ny * (bitmap.height - 1)).toInt().coerceIn(0, bitmap.height - 1)
                colors.add(bitmap.getPixel(px, py))
            }
        }
        return classifyRgbSamples(colors, tolerance)
    }

    /**
     * Pure Kotlin RGB batch classifier (unit-testable without Android Bitmap stubs).
     */
    fun classifyRgbSamples(
        argbPixels: List<Int>,
        tolerance: Float,
    ): TeamSampleResult {
        val hueWindowDeg = (tolerance.coerceIn(0.05f, 0.60f) * 120f)
        var redVotes = 0
        var blueVotes = 0
        var valid = 0

        for (pixel in argbPixels) {
            val r = (pixel shr 16) and 0xFF
            val g = (pixel shr 8) and 0xFF
            val b = pixel and 0xFF
            val hsv = rgbToHsv(r, g, b)
            val hue = hsv[0]
            val sat = hsv[1]
            val value = hsv[2]

            if (sat < MIN_SATURATION || value < MIN_VALUE) continue
            valid++

            val distRed = circularHueDistance(hue, 0f)
            val distBlue = circularHueDistance(hue, BLUE_CENTER_HUE)
            when {
                distRed <= hueWindowDeg && distRed < distBlue -> redVotes++
                distBlue <= hueWindowDeg && distBlue < distRed -> blueVotes++
            }
        }

        val team = when {
            valid == 0 -> DetectedTeam.UNKNOWN
            redVotes >= 4 && redVotes > blueVotes -> DetectedTeam.RED
            blueVotes >= 4 && blueVotes > redVotes -> DetectedTeam.BLUE
            else -> DetectedTeam.UNKNOWN
        }
        return TeamSampleResult(
            team = team,
            redVotes = redVotes,
            blueVotes = blueVotes,
            validSamples = valid,
        )
    }

    /**
     * Pure Kotlin RGB [0..255] -> HSV (`H` in `[0..360)`, `S` in `[0..1]`, `V` in `[0..1]`).
     */
    fun rgbToHsv(r: Int, g: Int, b: Int): FloatArray {
        val rf = r / 255f
        val gf = g / 255f
        val bf = b / 255f
        val cMax = max(rf, max(gf, bf))
        val cMin = min(rf, min(gf, bf))
        val delta = cMax - cMin

        val hue = when {
            delta == 0f -> 0f
            cMax == rf -> 60f * (((gf - bf) / delta) % 6f)
            cMax == gf -> 60f * (((bf - rf) / delta) + 2f)
            else -> 60f * (((rf - gf) / delta) + 4f)
        }.let { if (it < 0f) it + 360f else it }

        val sat = if (cMax == 0f) 0f else delta / cMax
        return floatArrayOf(hue, sat, cMax)
    }

    fun circularHueDistance(a: Float, b: Float): Float {
        val diff = abs(a - b) % 360f
        return min(diff, 360f - diff)
    }

    fun isFriendlyFire(
        shooterTeam: TeamPreference,
        detectedTeam: DetectedTeam,
    ): Boolean = when (shooterTeam) {
        TeamPreference.RED -> detectedTeam == DetectedTeam.RED
        TeamPreference.BLUE -> detectedTeam == DetectedTeam.BLUE
        TeamPreference.AUTO -> false
    }
}
