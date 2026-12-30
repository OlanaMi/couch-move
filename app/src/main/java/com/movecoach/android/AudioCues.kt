package com.movecoach.android

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.Handler
import android.os.Looper
import com.movecoach.core.AudioCue
import com.movecoach.core.ChimeSynth

/**
 * Zero-asset gentle chime playback via API 21 [AudioTrack] (`MODE_STATIC`).
 * Respects ringer mode and pads speaker wake latency via [ChimeSynth.LEAD_SILENCE_MS].
 */
object AudioCues {
    private const val RELEASE_DELAY_MS = 1_900L
    private val handler = Handler(Looper.getMainLooper())

    fun play(context: Context, cue: AudioCue) {
        try {
            val audio = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            if (audio != null && audio.ringerMode != AudioManager.RINGER_MODE_NORMAL) {
                return
            }

            val pcm = ChimeSynth.synthesize(cue)
            val byteSize = pcm.size * 2

            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()

            val format = AudioFormat.Builder()
                .setSampleRate(ChimeSynth.SAMPLE_RATE)
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                .build()

            val track = AudioTrack(
                attrs,
                format,
                byteSize,
                AudioTrack.MODE_STATIC,
                AudioManager.AUDIO_SESSION_ID_GENERATE
            )
            track.write(pcm, 0, pcm.size)
            track.play()

            handler.postDelayed({
                try {
                    track.stop()
                } catch (_: Throwable) {
                }
                try {
                    track.release()
                } catch (_: Throwable) {
                }
            }, RELEASE_DELAY_MS)
        } catch (_: Throwable) {
            // Silently ignore if audio output is unavailable
        }
    }
}
