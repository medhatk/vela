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

        val cappedRow = HomeCatalogBuilder.buildRow(VelaTab.GAMES, games, meta, showAllGamesOnHome = false)
        // 2 pinned + 8 unpinned + 1 trailing LibraryShortcutCard = 11 cards
        assertEquals(11, cappedRow.size)
        assertEquals(games[2].key, cappedRow[0].cardKey)
        assertEquals(games[10].key, cappedRow[1].cardKey)
        assertEquals(games[5].key, cappedRow[2].cardKey)
        assertTrue(cappedRow.last() is HomeRowCard.LibraryShortcutCard)

        val allRow = HomeCatalogBuilder.buildRow(VelaTab.GAMES, games, meta, showAllGamesOnHome = true)
        // 12 games + 1 LibraryShortcutCard = 13 cards
        assertEquals(13, allRow.size)
    }

    @Test
    fun manualTabOverride_movesAppsBetweenGamesAndAppsTabs() {
        val browser = sampleItem("org.example.browser", "Browser", isSystemGame = false)
        val puzzle = sampleItem("org.example.puzzle", "Puzzle", isSystemGame = true)
        val meta = mapOf(
            browser.key to AppMetadata(browser.key, tabOverride = TabOverride.GAMES),
            puzzle.key to AppMetadata(puzzle.key, tabOverride = TabOverride.APPS),
        )

        val gamesRow = HomeCatalogBuilder.buildRow(VelaTab.GAMES, listOf(browser, puzzle), meta, false)
        val appsRow = HomeCatalogBuilder.buildRow(VelaTab.APPS, listOf(browser, puzzle), meta, false)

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
        val cards = HomeCatalogBuilder.buildRow(VelaTab.GAMES, listOf(g1, g2, g3), meta, false)

        assertEquals(
            listOf(g2.key, g1.key),
            HomeCatalogBuilder.reorderAppKeys(cards, fromIndex = 0, delta = 1, showAllGamesOnHome = false),
        )
        // Cannot move second pinned card into unpinned slot when showAllGamesOnHome == false
        assertNull(HomeCatalogBuilder.reorderAppKeys(cards, fromIndex = 1, delta = 1, showAllGamesOnHome = false))
        // When showAllGamesOnHome == true, all 3 games are movable, but not past Library card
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
    ): LaunchItem = LaunchItem(
        packageName = packageName,
        activityName = "$packageName.MainActivity",
        label = label,
        userSerialNumber = 0L,
        isWorkProfile = false,
        isSystemGame = isSystemGame,
        firstInstallTimeMillis = 1_000L,
    )
}
