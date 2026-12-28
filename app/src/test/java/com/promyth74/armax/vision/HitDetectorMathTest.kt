package com.promyth74.armax.vision

import com.promyth74.armax.data.GameMode
import com.promyth74.armax.data.TeamPreference
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HitDetectorMathTest {

    private val sampleTarget = PoseTarget(
        headCenter = Point2D(0.5f, 0.25f),
        headRadius = 0.08f,
        torsoQuad = listOf(
            Point2D(0.38f, 0.36f),
            Point2D(0.62f, 0.36f),
            Point2D(0.60f, 0.68f),
            Point2D(0.40f, 0.68f),
        ),
        landmarks = emptyList(),
        detectedTeam = DetectedTeam.RED,
    )

    @Test
    fun pointInQuadDetectsInteriorAndExteriorPoints() {
        val quad = listOf(
            Point2D(100f, 100f),
            Point2D(200f, 100f),
            Point2D(200f, 300f),
            Point2D(100f, 300f),
        )
        assertTrue(OfflinePoseHitDetector.pointInQuad(150f, 200f, quad))
        assertFalse(OfflinePoseHitDetector.pointInQuad(50f, 200f, quad))
    }

    @Test
    fun evaluateTargetsReturnsHeadBodyFriendlyAndMiss() {
        // Use matching 1:1 viewport/image for exact coordinate verification
        val headHit = OfflinePoseHitDetector.evaluateTargets(
            targets = listOf(sampleTarget),
            imageWidth = 1000, imageHeight = 1000,
            screenWidth = 1000f, screenHeight = 1000f,
            crosshairX = 500f, crosshairY = 250f,
            spreadRadius = 0f, pellets = 1,
            gameMode = GameMode.FFA, shooterTeam = TeamPreference.RED,
        )
        assertEquals(ShotHitResult.HEAD, headHit)

        val bodyHit = OfflinePoseHitDetector.evaluateTargets(
            targets = listOf(sampleTarget),
            imageWidth = 1000, imageHeight = 1000,
            screenWidth = 1000f, screenHeight = 1000f,
            crosshairX = 500f, crosshairY = 500f,
            spreadRadius = 0f, pellets = 1,
            gameMode = GameMode.TDM, shooterTeam = TeamPreference.BLUE,
        )
        assertEquals(ShotHitResult.BODY, bodyHit)

        val friendlyBlock = OfflinePoseHitDetector.evaluateTargets(
            targets = listOf(sampleTarget),
            imageWidth = 1000, imageHeight = 1000,
            screenWidth = 1000f, screenHeight = 1000f,
            crosshairX = 500f, crosshairY = 500f,
            spreadRadius = 0f, pellets = 1,
            gameMode = GameMode.TDM, shooterTeam = TeamPreference.RED,
        )
        assertEquals(ShotHitResult.FRIENDLY, friendlyBlock)

        val miss = OfflinePoseHitDetector.evaluateTargets(
            targets = listOf(sampleTarget),
            imageWidth = 1000, imageHeight = 1000,
            screenWidth = 1000f, screenHeight = 1000f,
            crosshairX = 100f, crosshairY = 100f,
            spreadRadius = 10f, pellets = 8,
            gameMode = GameMode.SOLO, shooterTeam = TeamPreference.AUTO,
        )
        assertEquals(ShotHitResult.NONE, miss)
    }

    @Test
    fun shotgunSpreadHitsNearbyTarget() {
        val hitViaSpread = OfflinePoseHitDetector.evaluateTargets(
            targets = listOf(sampleTarget),
            imageWidth = 1000, imageHeight = 1000,
            screenWidth = 1000f, screenHeight = 1000f,
            crosshairX = 330f, crosshairY = 500f, // slightly left of torso edge (380)
            spreadRadius = 90f, pellets = 10,
            gameMode = GameMode.SOLO, shooterTeam = TeamPreference.AUTO,
        )
        assertEquals(ShotHitResult.BODY, hitViaSpread)
    }
}
