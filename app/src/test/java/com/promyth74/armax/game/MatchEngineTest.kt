package com.promyth74.armax.game

import com.promyth74.armax.data.GameMode
import com.promyth74.armax.data.TeamPreference
import com.promyth74.armax.vision.ShotHitResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MatchEngineTest {

    @Test
    fun soloModeEscalatesWavesAndProjectsOffscreenAngles() {
        var state = MatchEngine.startMatch(GameMode.SOLO)
        assertEquals(1, state.wave)
        assertTrue(state.enemies.isNotEmpty())

        // Verify zombie depth scaling increases as distance shrinks
        val farZombie = state.enemies.first { it.kind == EnemyKind.ZOMBIE }
        val closeZombie = farZombie.copy(distanceNorm = 0.15f)
        assertTrue(closeZombie.approachScale > farZombie.approachScale)

        // Eliminate every enemy in wave 1 -> wave 2 spawns automatically
        val ids = state.enemies.map { it.id }
        ids.forEach { id ->
            state = MatchEngine.registerShot(state, ShotHitResult.HEAD, 100, 300, TeamPreference.AUTO, id)
        }
        assertEquals(2, state.wave)
        assertTrue(state.enemies.isNotEmpty())

        // Projection check
        assertNotNull(MatchEngine.projectEnemyScreenX(10f, 0f))
        assertNull(MatchEngine.projectEnemyScreenX(90f, 0f))
        assertTrue(MatchEngine.offscreenThreatAngles(listOf(farZombie.copy(worldYawDeg = 120f)), 0f).isNotEmpty())
    }

    @Test
    fun headshotsOnlyRuleBlocksBodyDamageAndFiringCancelsHeal() {
        var state = MatchEngine.startMatch(GameMode.FFA, customRule = CustomMatchRule.HEADSHOTS_ONLY)
        state = state.copy(survival = SurvivalSystem.startHealCast(state.survival, HealingItem.MEDKIT))

        state = MatchEngine.registerShot(state, ShotHitResult.BODY, 50, 120, TeamPreference.RED)
        assertNull(state.survival.activeCast)
        assertEquals(0, state.damageDealt)
        assertEquals(0, state.kills)

        state = MatchEngine.registerShot(state, ShotHitResult.HEAD, 50, 120, TeamPreference.RED)
        assertEquals(120, state.damageDealt)
        assertEquals(1, state.headshots)
        assertEquals(1, state.kills)
    }

    @Test
    fun battleRoyaleShrinksSafeZoneDealsBlueZoneDamageAndAwardsBooyah() {
        val acc = FloatArray(1)
        var state = MatchEngine.startMatch(GameMode.BR)
        assertEquals(16, state.aliveCount)

        // Advance past phase 1 -> shrinks to phase 2 with airdrop
        state = MatchEngine.tick(state, 29f, gpsDistanceFromZoneCenterMeters = 200f, blueZoneAccumulator = acc)
        assertEquals(2, state.safeZone.phase)
        assertTrue(state.safeZone.isOutsideSafeZone)
        assertTrue(state.pendingDamageToPlayer > 0)
        assertNotNull(state.availableLoot)

        val (looted, type) = MatchEngine.collectLoot(state)
        assertNotNull(type)
        assertNull(looted.availableLoot)

        // Force last enemy eliminated -> Booyah #1 summary
        val nearWin = looted.copy(aliveCount = 2)
        val won = MatchEngine.registerShot(nearWin, ShotHitResult.HEAD, 120, 300, TeamPreference.RED)
        assertTrue(won.isFinished)
        assertEquals("BOOYAH! #1", won.summary?.headline)
        assertTrue(won.summary?.isVictory == true)
    }

    @Test
    fun tdmTracksRedBlueScoreAndBlocksFriendlyFire() {
        var state = MatchEngine.startMatch(GameMode.TDM, playerTeam = TeamPreference.RED)
        state = MatchEngine.registerShot(state, ShotHitResult.FRIENDLY, 34, 78, TeamPreference.RED)
        assertEquals(0, state.redScore)
        assertEquals(0, state.damageDealt)

        state = MatchEngine.registerShot(state, ShotHitResult.HEAD, 34, 78, TeamPreference.RED)
        assertEquals(1, state.redScore)
        assertFalse(state.isFinished)
    }
}
