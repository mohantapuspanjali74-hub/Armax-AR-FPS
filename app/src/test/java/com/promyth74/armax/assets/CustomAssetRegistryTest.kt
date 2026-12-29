package com.promyth74.armax.assets

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CustomAssetRegistryTest {

    @Test
    fun allTenCustomModelSlotsAreRegisteredIncludingSupplyCrate() {
        assertEquals(10, ModelCatalog.ALL_CUSTOM_ENTRIES.size)
        val ids = ModelCatalog.ALL_CUSTOM_ENTRIES.map { it.id }.toSet()
        assertTrue(
            ids.containsAll(
                listOf("mp5", "ump45", "deagle", "shotgun", "rpg7", "awm", "m416", "drone", "zombie", "supply_crate"),
            ),
        )
    }

    @Test
    fun audioSlotsCoverAllThreeBgmAndNineteenSfxEvents() {
        assertEquals(3, BgmSlot.entries.size)
        assertEquals(19, SfxEvent.entries.size)
        assertEquals(SfxEvent.FIRE_MP5, SfxEvent.forWeaponFire("mp5"))
        assertEquals(SfxEvent.FIRE_UMP45, SfxEvent.forWeaponFire("ump45"))
        assertEquals(SfxEvent.FIRE_DEAGLE, SfxEvent.forWeaponFire("deagle"))
        assertEquals(SfxEvent.FIRE_SHOTGUN, SfxEvent.forWeaponFire("shotgun"))
        assertEquals(SfxEvent.FIRE_RPG7, SfxEvent.forWeaponFire("rpg7"))
        assertEquals(SfxEvent.FIRE_AWM, SfxEvent.forWeaponFire("awm"))
        assertEquals(SfxEvent.FIRE_M416, SfxEvent.forWeaponFire("m416"))
    }

    @Test
    fun modelTransformClampingAndJsonRoundTripWork() {
        val extreme = ModelTransform(
            scale = 10f,
            offsetX = -9f,
            offsetY = 9f,
            offsetZ = 5f,
            yawDeg = 360f,
            pitchDeg = -360f,
            rollDeg = 250f,
        ).clamped()

        assertEquals(ModelTransform.MAX_SCALE, extreme.scale, 0.001f)
        assertEquals(ModelTransform.MIN_OFFSET, extreme.offsetX, 0.001f)
        assertEquals(ModelTransform.MAX_OFFSET, extreme.offsetY, 0.001f)
        assertEquals(ModelTransform.MAX_OFFSET_Z, extreme.offsetZ, 0.001f)
        assertEquals(180f, extreme.yawDeg, 0.001f)
        assertEquals(-180f, extreme.pitchDeg, 0.001f)
        assertEquals(180f, extreme.rollDeg, 0.001f)

        val encoded = CustomAssetRegistry.encodeTransforms(mapOf("m416" to extreme))
        val decoded = CustomAssetRegistry.decodeTransforms(encoded)
        assertEquals(extreme.scale, decoded["m416"]?.scale ?: 0f, 0.001f)
        assertEquals(extreme.offsetX, decoded["m416"]?.offsetX ?: 0f, 0.001f)
    }

    @Test
    fun formatBytesProducesHumanReadableStrings() {
        assertEquals("0 B", CustomAssetRegistry.formatBytes(0))
        assertEquals("512 B", CustomAssetRegistry.formatBytes(512))
        assertEquals("2.0 KB", CustomAssetRegistry.formatBytes(2048))
        assertEquals("1.50 MB", CustomAssetRegistry.formatBytes(1_572_864))
    }
}
