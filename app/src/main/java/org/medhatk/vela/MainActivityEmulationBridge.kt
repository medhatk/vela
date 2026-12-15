package org.medhatk.vela

import android.net.Uri
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.medhatk.vela.domain.EmulatedGame
import org.medhatk.vela.emulation.EmulatedSystemId
import org.medhatk.vela.emulation.EmulatorCoreRegistry
import org.medhatk.vela.ui.settings.EmulationStatus
import java.io.File
import java.util.concurrent.ConcurrentHashMap

internal enum class TreePickerPurpose {
    SAF_FILE_MANAGER,
    BIOS_FOLDER,
    ROM_FOLDER,
}

internal object MainActivityEmulationBridge {

    private val activeCoverJobs = ConcurrentHashMap.newKeySet<String>()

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
            velaApp.onlineCoverArtFetcher.clearAttempted(discovered.map { it.id })
            backfillMissingCovers(scope, velaApp, discovered)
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
            velaApp.onlineCoverArtFetcher.clearAttempted(discovered.map { it.id })
            backfillMissingCovers(scope, velaApp, discovered)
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
            backfillMissingCovers(scope, velaApp, listOf(game))
        }
    }

    fun backfillMissingCovers(
        scope: CoroutineScope,
        velaApp: VelaApplication,
        games: List<EmulatedGame>,
    ) {
        val pending = games.filter { game ->
            needsCoverBackfill(game) &&
                velaApp.onlineCoverArtFetcher.tryClaimAttempt(game.id) &&
                activeCoverJobs.add(game.id)
        }
        if (pending.isEmpty()) return
        scope.launch(Dispatchers.IO) {
            pending.forEach { game ->
                try {
                    val uri = velaApp.romCoverExtractor.extractCoverToFileUri(
                        game.id,
                        game.contentUri,
                        game.fileName,
                    ) ?: velaApp.onlineCoverArtFetcher.fetchCoverToFileUri(game)
                    if (uri != null) {
                        velaApp.emulatedGameRepository.updateCoverArtwork(game.id, uri)
                    }
                } finally {
                    activeCoverJobs.remove(game.id)
                }
            }
        }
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
