package org.medhatk.vela

import android.net.Uri
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.medhatk.vela.domain.EmulatedGame
import org.medhatk.vela.emulation.CoverFetchOutcome
import org.medhatk.vela.emulation.EmulatedSystemId
import org.medhatk.vela.emulation.EmulatorCoreRegistry
import org.medhatk.vela.emulation.MetadataFetchOutcome
import org.medhatk.vela.emulation.OnlineGameMetadata
import org.medhatk.vela.emulation.ParsedRomHeader
import org.medhatk.vela.ui.settings.EmulationStatus
import java.io.File
import java.util.concurrent.ConcurrentHashMap

internal enum class TreePickerPurpose {
    SAF_FILE_MANAGER,
    BIOS_FOLDER,
    ROM_FOLDER,
}

internal object MainActivityEmulationBridge {

    private val activeSyncJobs = ConcurrentHashMap.newKeySet<String>()

    fun syncBiosFolder(
        scope: CoroutineScope,
        velaApp: VelaApplication,
        folderUri: Uri,
        onSynced: (Int) -> Unit,
    ) {
        scope.launch {
            val uriString = folderUri.toString()
            velaApp.settingsRepository.update { it.copy(biosFolderUri = uriString) }
            val count = withContext(Dispatchers.IO) {
                velaApp.biosSyncManager.syncFromSafFolder(uriString)
                velaApp.biosSyncManager.inspectStatus(EmulatorCoreRegistry.PS1_CORE).syncedFileNames.size
            }
            onSynced(count)
        }
    }

    fun clearBiosFolder(
        scope: CoroutineScope,
        velaApp: VelaApplication,
        onCleared: () -> Unit,
    ) {
        scope.launch {
            withContext(Dispatchers.IO) { velaApp.biosSyncManager.clearSyncedBios() }
            onCleared()
        }
    }

    fun scanAndStoreRomFolder(
        scope: CoroutineScope,
        velaApp: VelaApplication,
        systemId: EmulatedSystemId,
        folderUri: Uri,
    ) {
        scope.launch {
            val uriString = folderUri.toString()
            velaApp.emulatedGameRepository.setRomFolder(systemId, uriString)
            val discovered = withContext(Dispatchers.IO) {
                velaApp.romLibraryScanner.scanFolder(systemId, uriString)
            }
            velaApp.emulatedGameRepository.replaceGamesForFolder(systemId, uriString, discovered)
            val ids = discovered.map { it.id }
            velaApp.onlineCoverArtFetcher.clearAttempted(ids)
            velaApp.onlineMetadataFetcher.clearConfirmedMisses(ids)
            syncMissingGameAssets(scope, velaApp, discovered)
        }
    }

    fun rescanExistingRomFolder(
        scope: CoroutineScope,
        velaApp: VelaApplication,
        systemId: EmulatedSystemId,
    ) {
        scope.launch {
            val folderUri = velaApp.emulatedGameRepository.folders.first()[systemId] ?: return@launch
            val discovered = withContext(Dispatchers.IO) {
                velaApp.romLibraryScanner.scanFolder(systemId, folderUri)
            }
            velaApp.emulatedGameRepository.replaceGamesForFolder(systemId, folderUri, discovered)
            val ids = discovered.map { it.id }
            velaApp.onlineCoverArtFetcher.clearAttempted(ids)
            velaApp.onlineMetadataFetcher.clearConfirmedMisses(ids)
            syncMissingGameAssets(scope, velaApp, discovered)
        }
    }

    fun importSingleRom(
        scope: CoroutineScope,
        velaApp: VelaApplication,
        systemId: EmulatedSystemId,
        documentUri: Uri,
    ) {
        scope.launch {
            val game = withContext(Dispatchers.IO) {
                velaApp.romLibraryScanner.buildSingleGame(systemId, documentUri)
            } ?: return@launch
            velaApp.emulatedGameRepository.upsertGame(game)
            velaApp.onlineCoverArtFetcher.clearAttempted(listOf(game.id))
            velaApp.onlineMetadataFetcher.clearConfirmedMisses(listOf(game.id))
            syncMissingGameAssets(scope, velaApp, listOf(game))
        }
    }

    fun syncMissingGameAssets(
        scope: CoroutineScope,
        velaApp: VelaApplication,
        games: List<EmulatedGame>,
    ) {
        val online = velaApp.networkMonitor.isCurrentlyOnline()
        val pending = games.filter { game ->
            val needLocalCover = needsCoverBackfill(game)
            val needOnlineCover = online && needLocalCover && velaApp.onlineCoverArtFetcher.needsFetch(game.id)
            val needOnlineMeta = online && velaApp.onlineMetadataFetcher.needsFetch(game.id)
            (needLocalCover || needOnlineCover || needOnlineMeta) && activeSyncJobs.add(game.id)
        }
        if (pending.isEmpty()) return
        scope.launch(Dispatchers.IO) {
            for (game in pending) {
                try {
                    syncSingleGameAssets(velaApp, game)
                } finally {
                    activeSyncJobs.remove(game.id)
                }
            }
        }
    }

    private suspend fun syncSingleGameAssets(velaApp: VelaApplication, game: EmulatedGame) {
        val coverResolved = !needsCoverBackfill(game) || tryExtractEmbeddedCover(velaApp, game)
        if (!velaApp.networkMonitor.isCurrentlyOnline()) return
        val needMeta = velaApp.onlineMetadataFetcher.needsFetch(game.id)
        val needCover = !coverResolved && velaApp.onlineCoverArtFetcher.needsFetch(game.id)
        if (!needMeta && !needCover) return

        val embeddedHeader = velaApp.romMetadataReader.readEmbeddedHeader(game)
        val onlineMeta = fetchOrReadOnlineMetadata(velaApp, game, embeddedHeader, needMeta)
        if (needCover && velaApp.networkMonitor.isCurrentlyOnline()) {
            val preferred = listOfNotNull(onlineMeta?.canonicalTitle, embeddedHeader?.internalTitle)
            val coverOutcome = velaApp.onlineCoverArtFetcher.fetchCover(game, preferred)
            if (coverOutcome is CoverFetchOutcome.Found) {
                velaApp.emulatedGameRepository.updateCoverArtwork(game.id, coverOutcome.fileUri)
            }
        }
    }

    private suspend fun tryExtractEmbeddedCover(velaApp: VelaApplication, game: EmulatedGame): Boolean {
        val embeddedCover = velaApp.romCoverExtractor.extractCoverToFileUri(
            game.id,
            game.contentUri,
            game.fileName,
        )
        if (embeddedCover != null) {
            velaApp.emulatedGameRepository.updateCoverArtwork(game.id, embeddedCover)
        }
        return embeddedCover != null
    }

    private fun fetchOrReadOnlineMetadata(
        velaApp: VelaApplication,
        game: EmulatedGame,
        embeddedHeader: ParsedRomHeader?,
        needFetch: Boolean,
    ): OnlineGameMetadata? = if (needFetch) {
        (velaApp.onlineMetadataFetcher.fetchMetadata(game, embeddedHeader) as? MetadataFetchOutcome.Found)?.metadata
    } else {
        velaApp.onlineMetadataFetcher.readCached(game.id)
    }

    fun buildEmulationStatus(
        syncedBiosCount: Int,
        games: List<EmulatedGame>,
        folders: Map<EmulatedSystemId, String>,
    ): EmulationStatus = EmulationStatus(
        syncedBiosCount = syncedBiosCount,
        romFolderBySystem = folders,
        gameCountBySystem = games.groupingBy { it.systemId }.eachCount(),
    )
}

private fun needsCoverBackfill(game: EmulatedGame): Boolean = when {
    game.coverArtworkUri == null -> true
    !game.coverArtworkUri.startsWith("file://") -> false
    else -> {
        val path = runCatching { Uri.parse(game.coverArtworkUri).path }.getOrNull()
        path == null || !File(path).isFile
    }
}
