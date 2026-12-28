package com.promyth74.armax.arsenal

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WeaponRegistryTest {

    @Test
    fun containsAllSevenRequestedWeapons() {
        assertEquals(7, WeaponRegistry.WEAPONS.size)
        val ids = WeaponRegistry.WEAPONS.map { it.id }.toSet()
        assertEquals(setOf("mp5", "ump45", "deagle", "shotgun", "rpg7", "awm", "m416"), ids)
    }

    @Test
    fun shotgunRpgAndAwmHaveExpectedSpecialTraits() {
        val shotgun = WeaponRegistry.weaponById("shotgun")
        assertEquals(8, shotgun.pellets)

        val rpg = WeaponRegistry.weaponById("rpg7")
        assertTrue(rpg.isExplosive)
        assertTrue(rpg.blastRadiusPx > 100f)

        val awm = WeaponRegistry.weaponById("awm")
        assertTrue(awm.supportsScope)
        assertEquals(listOf(4, 8), awm.scopeZoomLevels)
    }

    @Test
    fun legacyWeaponIdsMapCleanly() {
        assertEquals("m416", WeaponRegistry.weaponById("rifle").id)
        assertEquals("mp5", WeaponRegistry.weaponById("smg").id)
        assertEquals("deagle", WeaponRegistry.weaponById("pistol").id)
        assertEquals("awm", WeaponRegistry.weaponById("sniper").id)
    }
}
