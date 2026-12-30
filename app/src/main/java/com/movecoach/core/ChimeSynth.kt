package com.movecoach.core

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Pure-Kotlin PCM felt-mallet / soft-bell synthesizer for [AudioCue] alerts.
 *
 * Prepends [LEAD_SILENCE_MS] of zero samples so slow mobile speaker amps
 * power up cleanly before the first note arrives.
 */
object ChimeSynth {
    const val SAMPLE_RATE = 22_050
    const val LEAD_SILENCE_MS = 180

    private const val ATTACK_MS = 20
    private const val RELEASE_MS = 38
    private const val HARMONIC_WEIGHT = 0.12
    private const val HARMONIC_TAU_SEC = 0.06
    private const val NOTE_AMPLITUDE_SCALE = 0.36

    private data class Note(val offsetMs: Int, val durationMs: Int, val freqHz: Double, val tauSec: Double)

    fun leadSilenceSamples(): Int = SAMPLE_RATE * LEAD_SILENCE_MS / 1000

    fun synthesize(cue: AudioCue): ShortArray {
        val notes = when (cue) {
            AudioCue.ALERT -> listOf(
                Note(0, 750, 392.00, 0.28),   // G4
                Note(220, 850, 493.88, 0.32)  // B4
            )
            AudioCue.START -> listOf(
                Note(0, 480, 440.00, 0.18),   // A4
                Note(130, 560, 587.33, 0.22)  // D5
            )
            AudioCue.SWITCH -> listOf(
                Note(0, 620, 523.25, 0.24)    // C5 single soft tap
            )
            AudioCue.COMPLETE -> listOf(
                Note(0, 520, 392.00, 0.24),   // G4
                Note(140, 560, 493.88, 0.26), // B4
                Note(280, 820, 587.33, 0.36)  // D5
            )
        }

        val leadSamples = leadSilenceSamples()
        val endMs = notes.maxOf { it.offsetMs + it.durationMs }
        val totalSamples = leadSamples + SAMPLE_RATE * endMs / 1000
        val mix = DoubleArray(totalSamples)

        for (note in notes) {
            val offset = leadSamples + SAMPLE_RATE * note.offsetMs / 1000
            val length = SAMPLE_RATE * note.durationMs / 1000
            mixSoftNote(mix, offset, length, note.freqHz, note.tauSec)
        }

        val out = ShortArray(totalSamples)
        val maxAmp = Short.MAX_VALUE.toDouble()
        for (i in 0 until totalSamples) {
            out[i] = (mix[i] * maxAmp).roundToInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
        }
        return out
    }

    private fun mixSoftNote(
        mix: DoubleArray,
        offset: Int,
        length: Int,
        freqHz: Double,
        tauSec: Double
    ) {
        val attackSamples = (SAMPLE_RATE * ATTACK_MS / 1000).coerceAtLeast(1)
        val releaseSamples = (SAMPLE_RATE * RELEASE_MS / 1000).coerceAtLeast(1)

        for (i in 0 until length) {
            val dst = offset + i
            if (dst >= mix.size) break
            val tSec = i.toDouble() / SAMPLE_RATE.toDouble()
            val attackEnv = if (i < attackSamples) {
                0.5 * (1.0 - cos(PI * i.toDouble() / attackSamples.toDouble()))
            } else {
                1.0
            }
            val decayEnv = exp(-tSec / tauSec)
            val remaining = length - 1 - i
            val releaseEnv = if (remaining < releaseSamples) {
                remaining.toDouble() / releaseSamples.toDouble()
            } else {
                1.0
            }
            val phase = 2.0 * PI * freqHz * tSec
            val shimmer = HARMONIC_WEIGHT * sin(2.0 * phase) * exp(-tSec / HARMONIC_TAU_SEC)
            mix[dst] += (sin(phase) + shimmer) * attackEnv * decayEnv * releaseEnv * NOTE_AMPLITUDE_SCALE
        }
    }
}
