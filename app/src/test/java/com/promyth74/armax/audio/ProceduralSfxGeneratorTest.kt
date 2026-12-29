package com.promyth74.armax.audio

import com.promyth74.armax.assets.SfxEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ProceduralSfxGeneratorTest {

    @Test
    fun everySfxEventSynthesizesValidRiffWaveBytes() {
        SfxEvent.entries.forEach { event ->
            val wav = ProceduralSfxGenerator.synthesizeWav(event)
            assertTrue("WAV too short for $event", wav.size > 44)
            assertEquals('R'.code.toByte(), wav[0])
            assertEquals('I'.code.toByte(), wav[1])
            assertEquals('F'.code.toByte(), wav[2])
            assertEquals('F'.code.toByte(), wav[3])
            assertEquals('W'.code.toByte(), wav[8])
            assertEquals('A'.code.toByte(), wav[9])
            assertEquals('V'.code.toByte(), wav[10])
            assertEquals('E'.code.toByte(), wav[11])
            assertEquals('d'.code.toByte(), wav[36])
            assertEquals('a'.code.toByte(), wav[37])
            assertEquals('t'.code.toByte(), wav[38])
            assertEquals('a'.code.toByte(), wav[39])
        }
    }
}
