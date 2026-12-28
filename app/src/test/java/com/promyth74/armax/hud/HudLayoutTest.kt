package com.promyth74.armax.hud

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HudLayoutTest {

    @Test
    fun allThreePresetsContainAllThirteenElementsWithinBounds() {
        HudPresetSlot.entries.forEach { slot ->
            val profile = HudLayoutPresets.defaultFor(slot)
            assertEquals(HudElementId.entries.size, profile.elements.size)
            val ids = profile.elements.map { it.id }.toSet()
            assertEquals(HudElementId.entries.toSet(), ids)
            profile.elements.forEach { cfg ->
                assertTrue("xNorm out of bounds for ${cfg.id}", cfg.xNorm in 0.05f..0.95f)
                assertTrue("yNorm out of bounds for ${cfg.id}", cfg.yNorm in 0.05f..0.95f)
                assertTrue("scale out of bounds for ${cfg.id}", cfg.scale in 0.50f..1.80f)
                assertTrue("opacity out of bounds for ${cfg.id}", cfg.opacity in 0.20f..1.00f)
            }
        }
    }

    @Test
    fun elementClampingEnforcesScaleOpacityAndPositionLimits() {
        val extreme = HudElementConfig(
            id = HudElementId.FIRE_RIGHT,
            xNorm = -2.0f,
            yNorm = 3.5f,
            scale = 4.0f,
            opacity = 0.01f,
        ).clamped()

        assertEquals(0.05f, extreme.xNorm, 0.001f)
        assertEquals(0.95f, extreme.yNorm, 0.001f)
        assertEquals(1.80f, extreme.scale, 0.001f)
        assertEquals(0.20f, extreme.opacity, 0.001f)
    }

    @Test
    fun jsonRoundTripPreservesCustomizationsAcrossPresets() {
        val base = AllHudPresets()
        val updatedClaw = base.profileFor(HudPresetSlot.THREE_FINGER_CLAW).withUpdated(
            HudElementConfig(
                id = HudElementId.FIRE_LEFT,
                xNorm = 0.18f,
                yNorm = 0.31f,
                scale = 1.45f,
                opacity = 0.77f,
            ),
        )
        val encoded = HudLayoutPresets.encodeAll(base.withProfile(updatedClaw))
        val decoded = HudLayoutPresets.decodeAll(encoded)
        val fireLeft = decoded.profileFor(HudPresetSlot.THREE_FINGER_CLAW).configFor(HudElementId.FIRE_LEFT)

        assertEquals(0.18f, fireLeft.xNorm, 0.001f)
        assertEquals(0.31f, fireLeft.yNorm, 0.001f)
        assertEquals(1.45f, fireLeft.scale, 0.001f)
        assertEquals(0.77f, fireLeft.opacity, 0.001f)
    }

    @Test
    fun decodeInvalidJsonFallsBackToDefaults() {
        val fallback = HudLayoutPresets.decodeAll("{broken json")
        assertEquals(HudElementId.entries.size, fallback.twoFinger.elements.size)
        assertEquals(HudElementId.entries.size, fallback.threeFingerClaw.elements.size)
        assertEquals(HudElementId.entries.size, fallback.fourFingerClaw.elements.size)
    }
}
