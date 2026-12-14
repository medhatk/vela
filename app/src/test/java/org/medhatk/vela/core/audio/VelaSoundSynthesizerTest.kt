package org.medhatk.vela.core.audio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class VelaSoundSynthesizerTest {

    @Test
    fun synthesize_producesNonEmptyNormalizedPcmForAll25Cues() {
        assertEquals(25, VelaSoundId.entries.size)
        for (cue in VelaSoundId.entries) {
            val pcm = VelaSoundSynthesizer.synthesize(cue)
            assertTrue("Expected non-empty PCM for $cue", pcm.isNotEmpty())
            val maxPeak = pcm.maxOf { abs(it.toInt()) }
            assertTrue("Expected audible peak for $cue, got $maxPeak", maxPeak >= 20_000)
        }
    }

    @Test
    fun chargeChime_matchesExactDurationAndPeakNormalization() {
        val pcm = VelaSoundSynthesizer.synthesize(VelaSoundId.CHARGE)
        val expectedSamples = (0.58 * VelaSoundSynthesizer.SAMPLE_RATE).toInt()
        assertEquals(expectedSamples, pcm.size)
        val maxPeak = pcm.maxOf { abs(it.toInt()) }
        assertTrue(maxPeak in 27_900..28_001)
    }

    @Test
    fun volumeCurve_isMonotonicZeroAtMuteAndOneAtMax() {
        assertEquals(0f, VelaSoundSynthesizer.gainForVolumeLevel(0), 0.0001f)
        assertEquals(1f, VelaSoundSynthesizer.gainForVolumeLevel(10), 0.0001f)
        var prev = 0f
        for (level in 1..10) {
            val gain = VelaSoundSynthesizer.gainForVolumeLevel(level)
            assertTrue(gain > prev)
            prev = gain
        }
    }
}
