package org.medhatk.vela.core.audio

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin

private data class HarmonicPartial(
    val mult: Double,
    val relAmp: Double,
    val decayTauSec: Double,
)

private data class ToneVoice(
    val startSec: Double,
    val freqStartHz: Double,
    val freqEndHz: Double = freqStartHz,
    val amp: Double = 1.0,
    val attackSec: Double = 0.004,
    val partials: List<HarmonicPartial>,
)

/**
 * Pure Kotlin 44.1 kHz 16-bit mono PCM synthesizer for all 25 Vela UI sound cues.
 *
 * Zero proprietary audio assets are bundled. [VelaSoundId.CHARGE] implements the exact
 * GPL-3.0 E5 -> B5 warm harmonic chime formula from PSP5 REMAKE (`tools/make_sounds.py`).
 */
object VelaSoundSynthesizer {

    const val SAMPLE_RATE = 44_100
    private const val CHARGE_PEAK = 28_000.0
    private const val DEFAULT_PEAK = 26_000.0

    fun gainForVolumeLevel(level: Int): Float {
        val clamped = level.coerceIn(0, 10)
        return if (clamped == 0) 0f else (clamped / 10.0).pow(1.6).toFloat()
    }

    fun synthesize(soundId: VelaSoundId): ShortArray = when (soundId) {
        VelaSoundId.CHARGE -> renderVoices(durationSec = 0.58, voices = CHARGE_VOICES, peak = CHARGE_PEAK)
        VelaSoundId.BOOT -> renderVoices(durationSec = 1.95, voices = BOOT_VOICES, peak = DEFAULT_PEAK)
        VelaSoundId.LAUNCH -> renderVoices(durationSec = 0.95, voices = LAUNCH_VOICES, peak = DEFAULT_PEAK)
        else -> {
            val spec = CUE_SPECS.getValue(soundId)
            renderVoices(durationSec = spec.first, voices = spec.second, peak = DEFAULT_PEAK)
        }
    }

    private fun renderVoices(
        durationSec: Double,
        voices: List<ToneVoice>,
        peak: Double,
    ): ShortArray {
        val sampleCount = (durationSec * SAMPLE_RATE).toInt().coerceAtLeast(1)
        val mix = DoubleArray(sampleCount)
        for (voice in voices) {
            mixVoice(mix, voice, durationSec)
        }
        var maxAbs = 1e-9
        for (v in mix) {
            val a = abs(v)
            if (a > maxAbs) maxAbs = a
        }
        val scale = peak / maxAbs
        return ShortArray(sampleCount) { idx ->
            (mix[idx] * scale).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
    }

    private fun mixVoice(mix: DoubleArray, voice: ToneVoice, totalDur: Double) {
        val startSample = (voice.startSec * SAMPLE_RATE).toInt().coerceAtLeast(0)
        val activeDur = (totalDur - voice.startSec).coerceAtLeast(0.001)
        for (i in startSample until mix.size) {
            val t = (i - startSample).toDouble() / SAMPLE_RATE
            val env = if (t < voice.attackSec && voice.attackSec > 0.0) {
                0.5 * (1.0 - cos(PI * t / voice.attackSec))
            } else {
                1.0
            }
            val progress = (t / activeDur).coerceIn(0.0, 1.0)
            val instFreq = voice.freqStartHz + (voice.freqEndHz - voice.freqStartHz) * progress
            var sample = 0.0
            for (p in voice.partials) {
                val decay = exp(-t / p.decayTauSec)
                sample += p.relAmp * decay * sin(2.0 * PI * instFreq * p.mult * t)
            }
            mix[i] += voice.amp * env * sample
        }
    }

    private fun softTone(
        freqStart: Double,
        freqEnd: Double = freqStart,
        tau: Double = 0.035,
        startSec: Double = 0.0,
        amp: Double = 1.0,
    ): ToneVoice = ToneVoice(
        startSec = startSec,
        freqStartHz = freqStart,
        freqEndHz = freqEnd,
        amp = amp,
        partials = listOf(
            HarmonicPartial(1.0, 1.0, tau),
            HarmonicPartial(2.0, 0.22, tau * 0.55),
        ),
    )

    // Exact GPL-3.0 synth_charge_chime formula (E5 -> B5)
    private val CHARGE_VOICES = listOf(
        ToneVoice(
            startSec = 0.0,
            freqStartHz = 659.25,
            amp = 0.72,
            attackSec = 0.006,
            partials = listOf(
                HarmonicPartial(0.5, 0.08, 0.14),
                HarmonicPartial(1.0, 1.00, 0.16),
                HarmonicPartial(2.0, 0.26, 0.085),
                HarmonicPartial(3.0, 0.06, 0.045),
            ),
        ),
        ToneVoice(
            startSec = 0.092,
            freqStartHz = 987.77,
            amp = 1.00,
            attackSec = 0.006,
            partials = listOf(
                HarmonicPartial(0.5, 0.10, 0.22),
                HarmonicPartial(1.0, 1.00, 0.21),
                HarmonicPartial(2.0, 0.22, 0.095),
                HarmonicPartial(3.0, 0.04, 0.040),
            ),
        ),
    )

    private val BOOT_VOICES = listOf(
        ToneVoice(
            0.00,
            220.0,
            amp = 0.65,
            attackSec = 0.12,
            partials = listOf(HarmonicPartial(1.0, 1.0, 0.95), HarmonicPartial(2.0, 0.25, 0.5)),
        ),
        ToneVoice(
            0.14,
            329.63,
            amp = 0.72,
            attackSec = 0.14,
            partials = listOf(HarmonicPartial(1.0, 1.0, 0.85), HarmonicPartial(2.0, 0.2, 0.45)),
        ),
        ToneVoice(
            0.32,
            440.0,
            amp = 0.80,
            attackSec = 0.16,
            partials = listOf(HarmonicPartial(1.0, 1.0, 0.75), HarmonicPartial(2.0, 0.18, 0.4)),
        ),
        ToneVoice(0.52, 659.25, amp = 0.55, attackSec = 0.18, partials = listOf(HarmonicPartial(1.0, 1.0, 0.65))),
    )

    private val LAUNCH_VOICES = listOf(
        ToneVoice(
            startSec = 0.00,
            freqStartHz = 329.63,
            amp = 0.62,
            attackSec = 0.018,
            partials = listOf(
                HarmonicPartial(0.5, 0.14, 0.48),
                HarmonicPartial(1.0, 1.00, 0.42),
                HarmonicPartial(2.0, 0.24, 0.24),
            ),
        ),
        ToneVoice(
            startSec = 0.08,
            freqStartHz = 493.88,
            amp = 0.78,
            attackSec = 0.018,
            partials = listOf(
                HarmonicPartial(1.0, 1.00, 0.44),
                HarmonicPartial(2.0, 0.22, 0.25),
            ),
        ),
        ToneVoice(
            startSec = 0.17,
            freqStartHz = 739.99,
            amp = 0.86,
            attackSec = 0.020,
            partials = listOf(
                HarmonicPartial(1.0, 1.00, 0.46),
                HarmonicPartial(2.0, 0.20, 0.22),
            ),
        ),
        ToneVoice(
            startSec = 0.26,
            freqStartHz = 987.77,
            amp = 0.64,
            attackSec = 0.025,
            partials = listOf(
                HarmonicPartial(1.0, 1.00, 0.50),
                HarmonicPartial(1.5, 0.12, 0.28),
            ),
        ),
    )

    private val CUE_SPECS: Map<VelaSoundId, Pair<Double, List<ToneVoice>>> = mapOf(
        VelaSoundId.MOVE to (0.036 to listOf(softTone(420.0, 310.0, tau = 0.014))),
        VelaSoundId.TILE to (0.045 to listOf(softTone(520.0, 440.0, tau = 0.018))),
        VelaSoundId.BUMPER to (0.062 to listOf(softTone(180.0, 95.0, tau = 0.025))),
        VelaSoundId.SWIPE to (0.110 to listOf(softTone(290.0, 520.0, tau = 0.042))),
        VelaSoundId.SELECT to (
            0.095 to listOf(softTone(523.25, 523.25, 0.035), softTone(783.99, 783.99, 0.042, 0.024))
        ),
        VelaSoundId.BACK to (0.085 to listOf(softTone(587.33, 440.0, tau = 0.032))),
        VelaSoundId.TOGGLE to (0.058 to listOf(softTone(480.0, 720.0, tau = 0.022))),
        VelaSoundId.TOGGLE_OFF to (0.058 to listOf(softTone(680.0, 420.0, tau = 0.022))),
        VelaSoundId.SLIDER_UP to (0.032 to listOf(softTone(740.0, 800.0, tau = 0.012))),
        VelaSoundId.SLIDER_DN to (0.032 to listOf(softTone(540.0, 480.0, tau = 0.012))),
        VelaSoundId.OPEN to (0.140 to listOf(softTone(360.0, 540.0, 0.050), softTone(540.0, 720.0, 0.055, 0.03))),
        VelaSoundId.CLOSE to (0.130 to listOf(softTone(620.0, 380.0, tau = 0.048))),
        VelaSoundId.SIDE_IN to (0.175 to listOf(softTone(260.0, 480.0, 0.065), softTone(390.0, 620.0, 0.060, 0.03))),
        VelaSoundId.SIDE_OUT to (0.155 to listOf(softTone(480.0, 260.0, tau = 0.060))),
        VelaSoundId.DETAIL_IN to (0.145 to listOf(softTone(440.0, 659.25, tau = 0.055))),
        VelaSoundId.DETAIL_OUT to (0.135 to listOf(softTone(587.33, 392.0, tau = 0.050))),
        VelaSoundId.TYPE to (0.026 to listOf(softTone(820.0, 640.0, tau = 0.009))),
        VelaSoundId.TOAST to (0.140 to listOf(softTone(587.33, 587.33, 0.04), softTone(880.0, 880.0, 0.055, 0.04))),
        VelaSoundId.MSG_TOAST to (0.160 to listOf(softTone(698.46, 698.46, tau = 0.062))),
        VelaSoundId.VOLUME to (0.042 to listOf(softTone(600.0, 600.0, tau = 0.016))),
        VelaSoundId.MUSIC_ACT to (0.070 to listOf(softTone(523.25, 659.25, tau = 0.026))),
        VelaSoundId.ERROR to (0.130 to listOf(softTone(220.0, 175.0, 0.035), softTone(185.0, 150.0, 0.040, 0.055))),
    )
}
