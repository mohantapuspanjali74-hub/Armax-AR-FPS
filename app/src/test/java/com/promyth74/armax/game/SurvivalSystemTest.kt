package com.promyth74.armax.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SurvivalSystemTest {

    @Test
    fun medkitHealsToFullAfterSixSecondsAndCancelStopsCast() {
        val injured = SurvivalState(hp = 20, medkits = 2)
        val casting = SurvivalSystem.startHealCast(injured, HealingItem.MEDKIT)
        assertNotNull(casting.activeCast)

        val cancelled = SurvivalSystem.cancelHealCast(casting)
        assertNull(cancelled.activeCast)
        assertEquals(2, cancelled.medkits)

        val half = SurvivalSystem.tick(casting, 3.0f)
        assertEquals(20, half.hp)
        assertEquals(0.5f, half.activeCast!!.progress, 0.01f)

        val done = SurvivalSystem.tick(half, 3.1f)
        assertEquals(100, done.hp)
        assertEquals(1, done.medkits)
        assertNull(done.activeCast)
    }

    @Test
    fun bandageCapsAt75Hp() {
        val state = SurvivalState(hp = 60, bandages = 3)
        val casting = SurvivalSystem.startHealCast(state, HealingItem.BANDAGE)
        val done = SurvivalSystem.tick(casting, 3.1f)
        assertEquals(75, done.hp)
        assertEquals(2, done.bandages)

        // Cannot start another bandage at 75 HP
        val blocked = SurvivalSystem.startHealCast(done, HealingItem.BANDAGE)
        assertNull(blocked.activeCast)
    }

    @Test
    fun energyDrinkAddsBoostAndRegeneratesHp() {
        val acc = FloatArray(1)
        val start = SurvivalState(hp = 50, energyDrinks = 2)
        val casting = SurvivalSystem.startHealCast(start, HealingItem.ENERGY_DRINK)
        val boosted = SurvivalSystem.tick(casting, 3.6f, acc)
        assertTrue(boosted.boost > 35f)
        assertEquals(1.20f, boosted.speedAndReloadMultiplier, 0.001f)
        val regenerated = SurvivalSystem.tick(boosted, 2.0f, acc)
        assertTrue(regenerated.hp > 50)
    }

    @Test
    fun dbnoTriggers30sBleedOutReviveAndRecallBeacon() {
        val alive = SurvivalState(hp = 20, recallBeacons = 1)
        val knocked = SurvivalSystem.applyDamage(alive, 50, allowDbno = true)
        assertEquals(PlayerLifeState.KNOCKED_DBNO, knocked.lifeState)
        assertTrue(knocked.sosBeaconActive)
        assertEquals(30f, knocked.bleedOutRemainingSec, 0.01f)

        // 5s revive restores to 35 HP
        val revived = SurvivalSystem.advanceRevive(knocked, 5.1f)
        assertEquals(PlayerLifeState.ALIVE, revived.lifeState)
        assertEquals(35, revived.hp)
        assertFalse(revived.sosBeaconActive)

        // Bleed-out eliminates, Recall Beacon respawns
        val dead = SurvivalSystem.tick(knocked, 30.5f)
        assertEquals(PlayerLifeState.ELIMINATED, dead.lifeState)
        val recalling = SurvivalSystem.triggerRecallBeacon(dead)
        assertEquals(0, recalling.recallBeacons)
        val respawned = SurvivalSystem.tick(recalling, 10.5f)
        assertEquals(PlayerLifeState.ALIVE, respawned.lifeState)
        assertEquals(100, respawned.hp)
    }
}
