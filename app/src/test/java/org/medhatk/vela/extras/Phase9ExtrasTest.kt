package org.medhatk.vela.extras

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.medhatk.vela.domain.AudioTrack
import org.medhatk.vela.domain.NowPlayingState

class Phase9ExtrasTest {

    @Test
    fun nowPlayingMerger_prefersActivePlayingSourceAndFallsBackCleanly() {
        val internalTrack = AudioTrack(1L, "Local Song", "Artist", "Album", 1L, 120_000L, "u1", null, null)
        val externalTrack = AudioTrack(2L, "External Song", "Band", "LP", 0L, 180_000L, "", null, null)

        val internalPlaying = NowPlayingState(currentTrack = internalTrack, isPlaying = true)
        val internalPaused = NowPlayingState(currentTrack = internalTrack, isPlaying = false)
        val externalPlaying = NowPlayingState(currentTrack = externalTrack, isPlaying = true)

        assertEquals(internalPlaying, NowPlayingMerger.merge(internalPlaying, externalPlaying))
        assertFalse(NowPlayingMerger.isExternalSourceActive(internalPlaying, externalPlaying))

        assertEquals(externalPlaying, NowPlayingMerger.merge(internalPaused, externalPlaying))
        assertTrue(NowPlayingMerger.isExternalSourceActive(internalPaused, externalPlaying))

        assertEquals(internalPaused, NowPlayingMerger.merge(internalPaused, null))
        assertFalse(NowPlayingMerger.isExternalSourceActive(internalPaused, null))
    }

    @Test
    fun safConflictResolver_appendsIncrementingSuffixPreservingExtension() {
        val existing = setOf("save.bin", "save (1).bin", "notes")
        assertEquals("fresh.bin", SafConflictResolver.resolveUniqueName("fresh.bin", existing))
        assertEquals("save (2).bin", SafConflictResolver.resolveUniqueName("save.bin", existing))
        assertEquals("notes (1)", SafConflictResolver.resolveUniqueName("notes", existing))
    }

    @Test
    fun safConflictResolver_formatsByteSizesHumanReadably() {
        assertEquals("512 B", SafConflictResolver.formatBytes(512L))
        assertEquals("2 KB", SafConflictResolver.formatBytes(2_048L))
        assertEquals("1.5 MB", SafConflictResolver.formatBytes(1_572_864L))
    }
}
