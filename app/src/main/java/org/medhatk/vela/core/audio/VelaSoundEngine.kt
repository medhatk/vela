package org.medhatk.vela.core.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.SystemClock
import java.util.EnumMap
import java.util.concurrent.Executors

/**
 * Low-latency UI sound player backed by pure-Kotlin PCM buffers and Android [AudioTrack].
 * Enforces per-cue cooldowns, perceptual volume curve, and zero allocation when muted.
 */
class VelaSoundEngine {

    private val executor = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "vela-audio").apply { isDaemon = true }
    }
    private val bufferCache = EnumMap<VelaSoundId, ShortArray>(VelaSoundId::class.java)
    private val lastPlayedMs = EnumMap<VelaSoundId, Long>(VelaSoundId::class.java)

    @Volatile
    private var volumeLevel: Int = 7

    fun setVolumeLevel(level: Int) {
        volumeLevel = level.coerceIn(0, 10)
    }

    fun play(soundId: VelaSoundId) {
        val level = volumeLevel
        if (level <= 0) return
        val now = SystemClock.uptimeMillis()
        val prev = lastPlayedMs[soundId] ?: 0L
        if (soundId.cooldownMs > 0L && now - prev < soundId.cooldownMs) return
        lastPlayedMs[soundId] = now

        val gain = VelaSoundSynthesizer.gainForVolumeLevel(level) * soundId.targetPeak
        executor.execute {
            runCatching { playBlocking(soundId, gain) }
        }
    }

    fun release() {
        executor.shutdownNow()
        bufferCache.clear()
    }

    private fun playBlocking(soundId: VelaSoundId, gain: Float) {
        val pcm = bufferCache.getOrPut(soundId) { VelaSoundSynthesizer.synthesize(soundId) }
        val byteLen = pcm.size * 2
        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build(),
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setSampleRate(VelaSoundSynthesizer.SAMPLE_RATE)
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build(),
            )
            .setBufferSizeInBytes(byteLen)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()
        try {
            track.write(pcm, 0, pcm.size)
            track.setVolume(gain.coerceIn(0f, 1f))
            track.play()
            val durationMs = (pcm.size * 1_000L / VelaSoundSynthesizer.SAMPLE_RATE) + RELEASE_PAD_MS
            Thread.sleep(durationMs)
        } finally {
            runCatching { track.stop() }
            track.release()
        }
    }

    private companion object {
        const val RELEASE_PAD_MS = 20L
    }
}
