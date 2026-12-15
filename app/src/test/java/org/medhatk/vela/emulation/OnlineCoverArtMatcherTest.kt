package org.medhatk.vela.emulation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OnlineCoverArtMatcherTest {

    @Test
    fun sanitizeLibretroName_replacesForbiddenCharactersWithUnderscores() {
        assertEquals(
            "Ratchet _ Clank_ Size Matters",
            OnlineCoverArtMatcher.sanitizeLibretroName("Ratchet & Clank: Size Matters"),
        )
    }

    @Test
    fun buildThumbnailUrl_encodesSystemAndTitleSegments() {
        val url = OnlineCoverArtMatcher.buildThumbnailUrl(
            EmulatedSystemId.PSP,
            OnlineCoverArtMatcher.CATEGORY_BOXARTS,
            "God of War - Chains of Olympus (USA)",
        )
        assertEquals(
            "https://thumbnails.libretro.com/Sony%20-%20PlayStation%20Portable/" +
                "Named_Boxarts/God%20of%20War%20-%20Chains%20of%20Olympus%20%28USA%29.png",
            url,
        )
    }

    @Test
    fun parseDirectoryIndexHtml_extractsDecodedPngEntriesOnly() {
        val html = """
            <a href="../">../</a>
            <a href="Crash%20Bandicoot%20%28USA%29.png">Crash Bandicoot (USA).png</a>
            <a href="Tekken%203%20%28USA%29.png">Tekken 3 (USA).png</a>
            <a href="readme.txt">readme.txt</a>
        """.trimIndent()
        val parsed = OnlineCoverArtMatcher.parseDirectoryIndexHtml(html)
        assertEquals(listOf("Crash Bandicoot (USA)", "Tekken 3 (USA)"), parsed)
    }

    @Test
    fun findBestIndexMatch_prefersExactGameAndRegionOverSequels() {
        val index = listOf(
            "Crash Bandicoot (Europe)",
            "Crash Bandicoot (USA)",
            "Crash Bandicoot 2 - Cortex Strikes Back (USA)",
            "Crash Bandicoot - Warped (USA)",
            "Pokemon - Emerald Version (USA, Europe)",
            "Pokemon - FireRed Version (USA, Europe)",
            "Tekken 2 (USA)",
            "Tekken 3 (USA)",
        )

        assertEquals(
            "Crash Bandicoot (USA)",
            OnlineCoverArtMatcher.findBestIndexMatch("Crash Bandicoot", "Crash Bandicoot.chd", index),
        )
        assertEquals(
            "Pokemon - Emerald Version (USA, Europe)",
            OnlineCoverArtMatcher.findBestIndexMatch("Pokemon Emerald", "Pokemon_Emerald.gba", index),
        )
        assertEquals(
            "Tekken 3 (USA)",
            OnlineCoverArtMatcher.findBestIndexMatch("Tekken 3", "Tekken_3.bin", index),
        )
        assertNull(
            OnlineCoverArtMatcher.findBestIndexMatch("Totally Unknown Homebrew", "homebrew.gba", index),
        )
    }

    @Test
    fun buildDirectCandidates_includesRawStemAndRegionVariants() {
        val candidates = OnlineCoverArtMatcher.buildDirectCandidates("Super Mario 64", "Super Mario 64.z64")
        assertTrue("Super Mario 64 (USA)" in candidates)
        assertTrue("Super Mario 64 (Europe)" in candidates)
    }

    @Test
    fun buildDirectCandidates_prioritizesCanonicalPreferredTitleAndStripsTrademarks() {
        val candidates = OnlineCoverArtMatcher.buildDirectCandidates(
            cleanTitle = "ULUS10391",
            fileName = "ULUS10391.iso",
            preferredTitles = listOf(
                "God of War - Chains of Olympus (USA)",
                "God of War®: Chains of Olympus",
            ),
        )
        assertEquals("God of War - Chains of Olympus (USA)", candidates.first())
        assertTrue("God of War_ Chains of Olympus (USA)" in candidates)
    }
}
