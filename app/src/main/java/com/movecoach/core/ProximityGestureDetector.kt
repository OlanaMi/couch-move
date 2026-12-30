package com.movecoach.core

import kotlin.math.min

/**
 * Pure-Kotlin proximity hand-wave detector.
 *
 * Accepts a `FAR -> NEAR (40..900ms) -> FAR` pulse with a 1200ms cooldown.
 * Ignores initial sticky sensor baseline, sub-40ms glitches, and sustained
 * occlusion (> 900ms, e.g. resting a notebook or cable over the bezel).
 */
class ProximityGestureDetector {
    private var initialized: Boolean = false
    private var isNear: Boolean = false
    private var nearStartMs: Long = 0L
    private var lastWaveMs: Long = Long.MIN_VALUE / 2

    fun onSample(distanceCm: Float, maxRangeCm: Float, nowMs: Long): Boolean {
        if (!distanceCm.isFinite() || !maxRangeCm.isFinite() || maxRangeCm <= 0f) {
            return false
        }
        val threshold = min(maxRangeCm, 5.0f) * 0.5f
        val sampleNear = distanceCm < threshold

        if (!initialized) {
            initialized = true
            isNear = sampleNear
            if (sampleNear) {
                // Start occluded so removing a baseline cover never fires a false wave
                nearStartMs = nowMs - MAX_WAVE_MS - 1L
            }
            return false
        }

        if (sampleNear && !isNear) {
            isNear = true
            nearStartMs = nowMs
            return false
        }

        if (!sampleNear && isNear) {
            isNear = false
            val durationMs = nowMs - nearStartMs
            val validPulse = durationMs in MIN_WAVE_MS..MAX_WAVE_MS
            val cooledDown = nowMs - lastWaveMs >= COOLDOWN_MS
            if (validPulse && cooledDown) {
                lastWaveMs = nowMs
                return true
            }
            return false
        }

        return false
    }

    fun reset() {
        initialized = false
        isNear = false
        nearStartMs = 0L
        lastWaveMs = Long.MIN_VALUE / 2
    }

    companion object {
        const val MIN_WAVE_MS = 40L
        const val MAX_WAVE_MS = 900L
        const val COOLDOWN_MS = 1_200L
    }
}
