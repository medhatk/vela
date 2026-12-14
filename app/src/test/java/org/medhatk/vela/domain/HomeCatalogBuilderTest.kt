package org.medhatk.vela.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.medhatk.vela.core.input.VelaTab

class HomeCatalogBuilderTest {

    @Test
    fun gamesRow_pinsFirstThenCapsRecentToEightAndAppendsLibraryCard() {
        val games = (1..12).map { index ->
            sampleItem("org.game.g$index", "Game $index", isSystemGame = true)
        }
        val meta = mapOf(
            games[10].key to AppMetadata(games[10].key, isPinned = true, pinOrder = 1),
            games[2].key to AppMetadata(games[2].key, isPinned = true, pinOrder = 0),
            games[5].key to AppMetadata(games[5].key, lastLaunchedAtMillis = 9_000L),
        )

        val cappedRow = HomeCatalogBuilder.buildRow(
            CatalogBuildRequest(VelaTab.GAMES, games, meta, showAllGamesOnHome = false),
        )
        // 2 pinned + 8 unpinned + 1 trailing LibraryShortcutCard = 11 cards
        assertEquals(11, cappedRow.size)
        assertEquals(games[2].key, cappedRow[0].cardKey)
        assertEquals(games[10].key, cappedRow[1].cardKey)
        assertEquals(games[5].key, cappedRow[2].cardKey)
        assertTrue(cappedRow.last() is HomeRowCard.LibraryShortcutCard)

        val allRow = HomeCatalogBuilder.buildRow(
            CatalogBuildRequest(VelaTab.GAMES, games, meta, showAllGamesOnHome = true),
        )
        assertEquals(13, allRow.size)
    }

    @Test
    fun activeCategoryOnGamesTab_filtersAndRemovesEightItemCap() {
        val games = (1..10).map { index ->
            sampleItem("org.game.rpg$index", "RPG $index", isSystemGame = true)
        }
        val other = sampleItem("org.game.puzzle", "Puzzle", isSystemGame = true)
        val rpgKeys = games.mapTo(HashSet()) { it.key }

        val filtered = HomeCatalogBuilder.buildRow(
            CatalogBuildRequest(
                tab = VelaTab.GAMES,
                allApps = games + other,
                metadataByKey = emptyMap(),
                showAllGamesOnHome = false,
                activeCategoryItemKeys = rpgKeys,
            ),
        )
        // All 10 matching games shown (no 8-item cap) + trailing Library card
        assertEquals(11, filtered.size)
        assertTrue(filtered.none { it.cardKey == other.key })
    }

    @Test
    fun libraryTab_supportsNameAndRecentlyAddedSortPlusCategoryFilter() {
        val oldBeta = sampleItem("org.app.b", "Beta", isSystemGame = false, installTime = 1_000L)
        val newAlpha = sampleItem("org.app.a", "Alpha", isSystemGame = true, installTime = 5_000L)
        val newestZeta = sampleItem("org.app.z", "Zeta", isSystemGame = false, installTime = 9_000L)
        val all = listOf(oldBeta, newAlpha, newestZeta)

        val byName = HomeCatalogBuilder.buildRow(
            CatalogBuildRequest(VelaTab.LIBRARY, all, emptyMap(), false, librarySortMode = LibrarySortMode.NAME),
        )
        assertEquals(listOf(newAlpha.key, oldBeta.key, newestZeta.key), byName.map { it.cardKey })

        val byRecent = HomeCatalogBuilder.buildRow(
            CatalogBuildRequest(
                VelaTab.LIBRARY,
                all,
                emptyMap(),
                false,
                librarySortMode = LibrarySortMode.RECENTLY_ADDED,
            ),
        )
        assertEquals(listOf(newestZeta.key, newAlpha.key, oldBeta.key), byRecent.map { it.cardKey })

        val filtered = HomeCatalogBuilder.buildRow(
            CatalogBuildRequest(
                VelaTab.LIBRARY,
                all,
                emptyMap(),
                false,
                activeCategoryItemKeys = setOf(oldBeta.key, newestZeta.key),
                librarySortMode = LibrarySortMode.NAME,
            ),
        )
        assertEquals(listOf(oldBeta.key, newestZeta.key), filtered.map { it.cardKey })
    }

    @Test
    fun manualTabOverride_movesAppsBetweenGamesAndAppsTabs() {
        val browser = sampleItem("org.example.browser", "Browser", isSystemGame = false)
        val puzzle = sampleItem("org.example.puzzle", "Puzzle", isSystemGame = true)
        val meta = mapOf(
            browser.key to AppMetadata(browser.key, tabOverride = TabOverride.GAMES),
            puzzle.key to AppMetadata(puzzle.key, tabOverride = TabOverride.APPS),
        )

        val gamesRow = HomeCatalogBuilder.buildRow(
            CatalogBuildRequest(VelaTab.GAMES, listOf(browser, puzzle), meta, false),
        )
        val appsRow = HomeCatalogBuilder.buildRow(
            CatalogBuildRequest(VelaTab.APPS, listOf(browser, puzzle), meta, false),
        )

        assertEquals(listOf(browser.key, HomeRowCard.LIBRARY_CARD_KEY), gamesRow.map { it.cardKey })
        assertEquals(listOf(puzzle.key), appsRow.map { it.cardKey })
    }

    @Test
    fun reorderAppKeys_movesOnlyWithinMovableRangeAndNeverCrossesLibraryCard() {
        val g1 = sampleItem("org.game.one", "One", isSystemGame = true)
        val g2 = sampleItem("org.game.two", "Two", isSystemGame = true)
        val g3 = sampleItem("org.game.three", "Three", isSystemGame = true)
        val meta = mapOf(
            g1.key to AppMetadata(g1.key, isPinned = true, pinOrder = 0),
            g2.key to AppMetadata(g2.key, isPinned = true, pinOrder = 1),
        )
        val cards = HomeCatalogBuilder.buildRow(
            CatalogBuildRequest(VelaTab.GAMES, listOf(g1, g2, g3), meta, false),
        )

        assertEquals(
            listOf(g2.key, g1.key),
            HomeCatalogBuilder.reorderAppKeys(cards, fromIndex = 0, delta = 1, showAllGamesOnHome = false),
        )
        assertNull(HomeCatalogBuilder.reorderAppKeys(cards, fromIndex = 1, delta = 1, showAllGamesOnHome = false))
        assertEquals(
            listOf(g1.key, g3.key, g2.key),
            HomeCatalogBuilder.reorderAppKeys(cards, fromIndex = 1, delta = 1, showAllGamesOnHome = true),
        )
        assertNull(HomeCatalogBuilder.reorderAppKeys(cards, fromIndex = 2, delta = 1, showAllGamesOnHome = true))
    }

    private fun sampleItem(
        packageName: String,
        label: String,
        isSystemGame: Boolean,
        installTime: Long = 1_000L,
    ): LaunchItem = LaunchItem(
        packageName = packageName,
        activityName = "$packageName.MainActivity",
        label = label,
        userSerialNumber = 0L,
        isWorkProfile = false,
        isSystemGame = isSystemGame,
        firstInstallTimeMillis = installTime,
    )
}
