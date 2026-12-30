package com.movecoach

import com.movecoach.core.ProximityGestureDetector
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProximityGestureDetectorTest {

    @Test
    fun acceptsValidWaveAcrossDifferentSensorRanges() {
        for (maxRange in listOf(1f, 5f, 8f)) {
            val d = ProximityGestureDetector()
            assertFalse(d.onSample(maxRange, maxRange, 0L))
            assertFalse(d.onSample(0f, maxRange, 100L))
            assertTrue("Should detect wave for maxRange=$maxRange", d.onSample(maxRange, maxRange, 350L))
        }
    }

    @Test
    fun rejectsGlitchesAndSustainedOcclusionAndStickyBaseline() {
        val d = ProximityGestureDetector()
        // Starts occluded (notebook resting on sensor) -> removing it must NOT fire
        assertFalse(d.onSample(0f, 5f, 0L))
        assertFalse(d.onSample(5f, 5f, 200L))

        // Sub-40ms glitch
        assertFalse(d.onSample(0f, 5f, 1000L))
        assertFalse(d.onSample(5f, 5f, 1020L))

        // Sustained occlusion (> 900ms)
        assertFalse(d.onSample(0f, 5f, 2000L))
        assertFalse(d.onSample(5f, 5f, 3100L))
    }

    @Test
    fun enforcesCooldownBetweenWaves() {
        val d = ProximityGestureDetector()
        assertFalse(d.onSample(5f, 5f, 0L))
        assertFalse(d.onSample(0f, 5f, 100L))
        assertTrue(d.onSample(5f, 5f, 300L))

        // Second wave inside 1200ms cooldown -> ignored
        assertFalse(d.onSample(0f, 5f, 700L))
        assertFalse(d.onSample(5f, 5f, 900L))

        // Third wave after cooldown -> accepted
        assertFalse(d.onSample(0f, 5f, 1600L))
        assertTrue(d.onSample(5f, 5f, 1800L))
    }

    @Test
    fun ignoresInvalidSensorValues() {
        val d = ProximityGestureDetector()
        assertFalse(d.onSample(Float.NaN, 5f, 0L))
        assertFalse(d.onSample(0f, 0f, 10L))
        assertFalse(d.onSample(0f, Float.POSITIVE_INFINITY, 20L))
    }
}
