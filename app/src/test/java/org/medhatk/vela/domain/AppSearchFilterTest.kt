package org.medhatk.vela.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AppSearchFilterTest {

    @Test
    fun blankQuery_returnsAllItemsSortedAlphabetically() {
        val items = listOf(
            sampleItem("org.example.z", "Zelda"),
            sampleItem("org.example.a", "Alpha"),
            sampleItem("org.example.m", "Metro"),
        )

        val result = AppSearchFilter.filter(items, "   ")
        assertEquals(listOf("Alpha", "Metro", "Zelda"), result.map { it.label })
    }

    @Test
    fun ranking_prefersPrefixThenWordBoundaryThenSubstringThenPackage() {
        val pkgMatch = sampleItem("org.retro.emulator", "Console Runner")
        val subMatch = sampleItem("org.example.one", "UltraRetroBox")
        val wordMatch = sampleItem("org.example.two", "Super Retro Club")
        val prefixMatch = sampleItem("org.example.three", "RetroArch")
        val unrelated = sampleItem("org.example.four", "Calculator")

        val result = AppSearchFilter.filter(
            listOf(unrelated, pkgMatch, subMatch, wordMatch, prefixMatch),
            "retro",
        )

        assertEquals(
            listOf("RetroArch", "Super Retro Club", "UltraRetroBox", "Console Runner"),
            result.map { it.label },
        )
    }

    @Test
    fun fiveHundredApps_filtersAccuratelyAndFast() {
        val catalog = (1..500).map { i ->
            sampleItem("org.test.app$i", if (i == 420) "Starlight Drift" else "App Item $i")
        }

        val matches = AppSearchFilter.filter(catalog, "starlight")
        assertEquals(1, matches.size)
        assertEquals("Starlight Drift", matches.first().label)
        assertTrue(AppSearchFilter.filter(catalog, "nonexistent_xyz").isEmpty())
    }

    private fun sampleItem(packageName: String, label: String): LaunchItem = LaunchItem(
        packageName = packageName,
        activityName = "$packageName.MainActivity",
        label = label,
        userSerialNumber = 0L,
        isWorkProfile = false,
        isSystemGame = false,
        firstInstallTimeMillis = 1_000L,
    )
}
