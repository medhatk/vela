package org.medhatk.vela

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.medhatk.vela.core.input.VelaTab
import org.medhatk.vela.domain.AppCatalogNormalizer
import org.medhatk.vela.domain.AppMetadata
import org.medhatk.vela.domain.AppSearchFilter
import org.medhatk.vela.domain.CatalogBuildRequest
import org.medhatk.vela.domain.HomeCatalogBuilder
import org.medhatk.vela.domain.HomeRowCard
import org.medhatk.vela.domain.LaunchItem

/**
 * Phase 10 QA regression tests covering high-scale catalogs (1,200+ apps),
 * stale pinned metadata for uninstalled apps, and work-profile isolation.
 */
class EdgeCaseQaTest {

    @Test
    fun thousandPlusApps_normalizesBuildsAndSearchesQuickly() {
        val raw = (1..1_200).map { i ->
            LaunchItem(
                packageName = "org.bulk.pkg$i",
                activityName = "org.bulk.pkg$i.Main",
                label = if (i == 987) "Vela Benchmark Target" else "Bulk App $i",
                userSerialNumber = 0L,
                isWorkProfile = false,
                isSystemGame = i % 3 == 0,
                firstInstallTimeMillis = i.toLong() * 1_000L,
            )
        }

        val normalized = AppCatalogNormalizer.normalize(raw, excludedPackageName = "org.medhatk.vela")
        assertEquals(1_200, normalized.size)

        val library = HomeCatalogBuilder.buildRow(
            CatalogBuildRequest(VelaTab.LIBRARY, normalized, emptyMap(), showAllGamesOnHome = false),
        )
        assertEquals(1_200, library.size)

        val gamesDefault = HomeCatalogBuilder.buildRow(
            CatalogBuildRequest(VelaTab.GAMES, normalized, emptyMap(), showAllGamesOnHome = false),
        )
        // 8 recent games + trailing Library shortcut card
        assertEquals(9, gamesDefault.size)

        val searchHits = AppSearchFilter.filter(normalized, "benchmark")
        assertEquals(listOf("Vela Benchmark Target"), searchHits.map { it.label })
    }

    @Test
    fun uninstalledPinnedApp_isIgnoredGracefullyWithoutCrash() {
        val installed = LaunchItem(
            packageName = "org.example.live",
            activityName = "org.example.live.Main",
            label = "Live Game",
            userSerialNumber = 0L,
            isWorkProfile = false,
            isSystemGame = true,
            firstInstallTimeMillis = 1_000L,
        )
        val staleKey = "0:org.example.removed/org.example.removed.Main"
        val meta = mapOf(
            staleKey to AppMetadata(staleKey, isPinned = true, pinOrder = 0),
        )

        val row = HomeCatalogBuilder.buildRow(
            CatalogBuildRequest(VelaTab.GAMES, listOf(installed), meta, showAllGamesOnHome = false),
        )
        assertEquals(listOf(installed.key, HomeRowCard.LIBRARY_CARD_KEY), row.map { it.cardKey })
    }

    @Test
    fun workProfileAndPersonalProfile_samePackageStayDistinctAndIndependentlyPinnable() {
        val personal = LaunchItem("org.mail.client", "org.mail.client.Main", "Mail", 0L, false, false, 100L)
        val work = LaunchItem("org.mail.client", "org.mail.client.Main", "Mail", 10L, true, false, 200L)
        val meta = mapOf(work.key to AppMetadata(work.key, isPinned = true, pinOrder = 0))

        val appsRow = HomeCatalogBuilder.buildRow(
            CatalogBuildRequest(VelaTab.APPS, listOf(personal, work), meta, showAllGamesOnHome = false),
        )
        assertEquals(2, appsRow.size)
        assertEquals(work.key, appsRow[0].cardKey)
        assertEquals(personal.key, appsRow[1].cardKey)
        assertTrue((appsRow[0] as HomeRowCard.AppCard).item.isWorkProfile)
    }
}
