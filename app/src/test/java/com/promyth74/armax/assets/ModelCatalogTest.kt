package com.promyth74.armax.assets

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ModelCatalogTest {

    @Test
    fun allBasicModelsHaveValidProceduralFallback() {
        assertEquals(9, ModelCatalog.BASIC_ENTRIES.size)
        val ids = ModelCatalog.BASIC_ENTRIES.map { it.id }.toSet()
        assertTrue(
            ids.containsAll(
                listOf("mp5", "ump45", "deagle", "shotgun", "rpg7", "awm", "m416", "drone", "zombie"),
            ),
        )
        ModelCatalog.BASIC_ENTRIES.forEach { entry ->
            assertTrue("Missing layers for ${entry.id}", entry.fallback25D.layers.isNotEmpty())
            entry.fallback25D.layers.forEach { layer ->
                assertTrue("Polygon needs >= 3 vertices for ${entry.id}", layer.points.size >= 3)
            }
        }
    }

    @Test
    fun glbMagicHeaderValidationAcceptsGltfAndRejectsCorruptBytes() {
        assertTrue(ModelCatalog.isValidGlbHeader(byteArrayOf(0x67, 0x6C, 0x54, 0x46)))
        assertFalse(ModelCatalog.isValidGlbHeader(byteArrayOf(0x00, 0x00, 0x00, 0x00)))
        assertFalse(ModelCatalog.isValidGlbHeader(byteArrayOf(0x67, 0x6C)))
    }
}
