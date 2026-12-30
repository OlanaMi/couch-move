package com.movecoach

import com.movecoach.core.AudioCue
import com.movecoach.core.AutoDimController
import com.movecoach.core.ChimeSynth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChimeAndAutoDimTest {

    @Test
    fun allChimeMotifsHaveLeadSilenceAndAudibleBoundedSignal() {
        val leadSamples = ChimeSynth.leadSilenceSamples()
        assertTrue(leadSamples > 0)

        for (cue in AudioCue.values()) {
            val pcm = ChimeSynth.synthesize(cue)
            assertTrue("PCM too short for $cue", pcm.size > leadSamples + 1000)
            for (i in 0 until leadSamples) {
                assertEquals("Lead silence sample $i non-zero for $cue", 0, pcm[i].toInt())
            }
            var peak = 0
            for (i in leadSamples until pcm.size) {
                val v = kotlin.math.abs(pcm[i].toInt())
                if (v > peak) peak = v
            }
            assertTrue("Motif $cue is silent (peak=$peak)", peak > 2000)
            assertTrue("Motif $cue clipped (peak=$peak)", peak < Short.MAX_VALUE)
        }
    }

    @Test
    fun autoDimControllerSnapsFirstSampleThenRampsAndSettles() {
        val c = AutoDimController()
        assertTrue(c.isSettled())

        val initial = c.onLuxSample(10f, 0L)
        assertNotNull(initial)
        assertTrue(c.isSettled())

        c.onLuxSample(450f, 100L)
        var t = 100L
        var last = initial!!
        var updates = 0
        repeat(60) {
            t += 100L
            c.step(t)?.let {
                assertTrue("Brightness should increase", it >= last)
                last = it
                updates++
            }
        }
        assertTrue("Expected ramped updates, got $updates", updates > 0)
        assertTrue(last > initial)
    }
}
