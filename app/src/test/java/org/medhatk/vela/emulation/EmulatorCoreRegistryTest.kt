package org.medhatk.vela.emulation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.medhatk.vela.core.input.VelaTab
import org.medhatk.vela.domain.CatalogBuildRequest
import org.medhatk.vela.domain.EmulatedGame
import org.medhatk.vela.domain.HomeCatalogBuilder
import org.medhatk.vela.domain.HomeRowCard
import org.medhatk.vela.domain.LaunchItem

class EmulatorCoreRegistryTest {

    @Test
    fun cleanRomTitle_stripsExtensionAndRegionTags() {
        assertEquals("Crash Bandicoot", EmulatorCoreRegistry.cleanRomTitle("Crash Bandicoot (USA) [Rev 1].chd"))
        assertEquals("Spyro the Dragon", EmulatorCoreRegistry.cleanRomTitle("Spyro the Dragon (Europe).pbp"))
        assertEquals("Metal Gear Solid", EmulatorCoreRegistry.cleanRomTitle("Metal Gear Solid (Disc 1).cue"))
    }

    @Test
    fun detectSystemForFileName_recognizesPs1AndN64FormatsAndRejectsUnknown() {
        assertEquals(EmulatedSystemId.PS1, EmulatorCoreRegistry.detectSystemForFileName("game.chd"))
        assertEquals(EmulatedSystemId.PS1, EmulatorCoreRegistry.detectSystemForFileName("game.PBP"))
        assertEquals(EmulatedSystemId.PS1, EmulatorCoreRegistry.detectSystemForFileName("game.cue"))
        assertEquals(EmulatedSystemId.N64, EmulatorCoreRegistry.detectSystemForFileName("Super Mario 64.z64"))
        assertEquals(EmulatedSystemId.N64, EmulatorCoreRegistry.detectSystemForFileName("Ocarina.N64"))
        assertEquals(EmulatedSystemId.N64, EmulatorCoreRegistry.detectSystemForFileName("Banjo.v64"))
        assertEquals(EmulatedSystemId.GBA, EmulatorCoreRegistry.detectSystemForFileName("Metroid Fusion.gba"))
        assertEquals(EmulatedSystemId.PSP, EmulatorCoreRegistry.detectSystemForFileName("God of War.cso"))
        assertEquals(EmulatedSystemId.SNES, EmulatorCoreRegistry.detectSystemForFileName("Chrono Trigger.sfc"))
        assertEquals(EmulatedSystemId.SNES, EmulatorCoreRegistry.detectSystemForFileName("Super Metroid.smc"))
        assertTrue(EmulatorCoreRegistry.isSupportedFor(EmulatorCoreRegistry.PSP_CORE, "Crisis Core.iso"))
        assertNull(EmulatorCoreRegistry.detectSystemForFileName("readme.txt"))
    }

    @Test
    fun extractCueTrackFileNames_parsesQuotedTrackFiles() {
        val cue = """
            FILE "Tekken 3 (Track 1).bin" BINARY
              TRACK 01 MODE2/2352
                INDEX 01 00:00:00
            FILE "Tekken 3 (Track 2).bin" BINARY
              TRACK 02 AUDIO
                INDEX 01 00:00:00
        """.trimIndent()
        assertEquals(
            listOf("Tekken 3 (Track 1).bin", "Tekken 3 (Track 2).bin"),
            RomLibraryScanner.extractCueTrackFileNames(cue),
        )
    }

    @Test
    fun filterPlayableEntries_prefersCueOverRawImgAndSortsByTitle() {
        val entries = listOf(
            SafRomEntry("Zelda.txt", "content://1"),
            SafRomEntry("Wipeout (USA).chd", "content://2"),
            SafRomEntry("Castlevania (USA).cue", "content://3"),
            SafRomEntry("Castlevania (USA).img", "content://4"),
        )
        val filtered = RomLibraryScanner.filterPlayableEntries(EmulatorCoreRegistry.PS1_CORE, entries)
        assertEquals(listOf("Castlevania (USA).cue", "Wipeout (USA).chd"), filtered.map { it.displayName })
    }

    @Test
    fun emulatedGame_convertsToFirstClassGameLaunchItem() {
        val game = EmulatedGame(
            id = "ps1_abc123",
            systemId = EmulatedSystemId.PS1,
            title = "Ridge Racer",
            contentUri = "content://roms/ridge.chd",
            fileName = "Ridge Racer.chd",
            folderUri = "content://roms",
            addedAtMillis = 42L,
        )
        val item = game.toLaunchItem()
        assertTrue(item.isSystemGame)
        assertEquals("Ridge Racer", item.label)
        assertEquals(game, item.emulatedGame)
    }

    @Test
    fun dynamicSystemTabs_appearAlongsideGamesAndFilterPerConsole() {
        val tabs = VelaTab.entries
        assertEquals(
            listOf(
                VelaTab.GAMES,
                VelaTab.System(EmulatedSystemId.PS1),
                VelaTab.System(EmulatedSystemId.N64),
                VelaTab.System(EmulatedSystemId.GBA),
                VelaTab.System(EmulatedSystemId.PSP),
                VelaTab.System(EmulatedSystemId.SNES),
                VelaTab.APPS,
                VelaTab.LIBRARY,
                VelaTab.MEDIA,
            ),
            tabs,
        )
        assertEquals(VelaTab.System(EmulatedSystemId.N64), VelaTab.fromStorageKey("SYSTEM:n64"))
        assertEquals(VelaTab.System(EmulatedSystemId.GBA), VelaTab.fromStorageKey("SYSTEM:gba"))
        assertEquals(VelaTab.System(EmulatedSystemId.PSP), VelaTab.fromStorageKey("SYSTEM:psp"))
        assertEquals(VelaTab.System(EmulatedSystemId.SNES), VelaTab.fromStorageKey("SYSTEM:snes"))

        val androidGame = LaunchItem("com.android.game", "Main", "Android Racer", 0L, false, true, 1L)
        val ps1Game = EmulatedGame("ps1_1", EmulatedSystemId.PS1, "Tekken 3", "u1", "t3.chd", null, 2L).toLaunchItem()
        val n64Game = EmulatedGame("n64_1", EmulatedSystemId.N64, "Mario 64", "u2", "m64.z64", null, 3L).toLaunchItem()
        val gbaGame = EmulatedGame("gba_1", EmulatedSystemId.GBA, "Minish Cap", "u3", "mc.gba", null, 4L).toLaunchItem()
        val pspGame = EmulatedGame("psp_1", EmulatedSystemId.PSP, "Lumines", "u4", "lumines.cso", null, 5L)
            .toLaunchItem()
        val snesGame = EmulatedGame("snes_1", EmulatedSystemId.SNES, "Chrono Trigger", "u5", "ct.sfc", null, 6L)
            .toLaunchItem()
        val all = listOf(androidGame, ps1Game, n64Game, gbaGame, pspGame, snesGame)

        val gamesCards = HomeCatalogBuilder.buildRow(CatalogBuildRequest(VelaTab.GAMES, all, emptyMap(), true))
            .filterIsInstance<HomeRowCard.AppCard>().map { it.item.label }
        val ps1Cards = HomeCatalogBuilder.buildRow(
            CatalogBuildRequest(VelaTab.System(EmulatedSystemId.PS1), all, emptyMap(), true),
        ).filterIsInstance<HomeRowCard.AppCard>().map { it.item.label }
        val n64Cards = HomeCatalogBuilder.buildRow(
            CatalogBuildRequest(VelaTab.System(EmulatedSystemId.N64), all, emptyMap(), true),
        ).filterIsInstance<HomeRowCard.AppCard>().map { it.item.label }
        val gbaCards = HomeCatalogBuilder.buildRow(
            CatalogBuildRequest(VelaTab.System(EmulatedSystemId.GBA), all, emptyMap(), true),
        ).filterIsInstance<HomeRowCard.AppCard>().map { it.item.label }
        val pspCards = HomeCatalogBuilder.buildRow(
            CatalogBuildRequest(VelaTab.System(EmulatedSystemId.PSP), all, emptyMap(), true),
        ).filterIsInstance<HomeRowCard.AppCard>().map { it.item.label }
        val snesCards = HomeCatalogBuilder.buildRow(
            CatalogBuildRequest(VelaTab.System(EmulatedSystemId.SNES), all, emptyMap(), true),
        ).filterIsInstance<HomeRowCard.AppCard>().map { it.item.label }

        assertEquals(
            setOf("Android Racer", "Tekken 3", "Mario 64", "Minish Cap", "Lumines", "Chrono Trigger"),
            gamesCards.toSet(),
        )
        assertEquals(listOf("Tekken 3"), ps1Cards)
        assertEquals(listOf("Mario 64"), n64Cards)
        assertEquals(listOf("Minish Cap"), gbaCards)
        assertEquals(listOf("Lumines"), pspCards)
        assertEquals(listOf("Chrono Trigger"), snesCards)
    }

    @Test
    fun subfolderFilteringAndCueTrackResolution_keepPerFolderIsolation() {
        val entries = listOf(
            SafRomEntry("GameA.cue", "content://a/cue", parentDocId = "dirA"),
            SafRomEntry("GameA.img", "content://a/img", parentDocId = "dirA"),
            SafRomEntry("Track 1.bin", "content://a/track1", parentDocId = "dirA"),
            SafRomEntry("GameB.img", "content://b/img", parentDocId = "dirB"),
            SafRomEntry("Track 1.bin", "content://b/track1", parentDocId = "dirB"),
        )
        val filtered = RomLibraryScanner.filterPlayableEntries(EmulatorCoreRegistry.PS1_CORE, entries)
        assertEquals(listOf("GameA.cue", "GameB.img"), filtered.map { it.displayName })

        val resolved = RomLibraryScanner.resolveCueTrackEntries(
            cueContentUri = "content://a/cue",
            referencedNames = listOf("Track 1.bin"),
            allEntries = entries,
        )
        assertEquals(listOf("Track 1.bin" to "content://a/track1"), resolved.map { it.first to it.second.contentUri })
    }
}
