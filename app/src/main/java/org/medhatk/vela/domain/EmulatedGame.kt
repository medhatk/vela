package org.medhatk.vela.domain

import kotlinx.coroutines.flow.Flow
import org.medhatk.vela.emulation.EmulatedSystemId

data class EmulatedGame(
    val id: String,
    val systemId: EmulatedSystemId,
    val title: String,
    val contentUri: String,
    val fileName: String,
    val folderUri: String?,
    val addedAtMillis: Long,
    val coverArtworkUri: String? = null,
) {
    /** Converts into a first-class [LaunchItem] so emulated games appear directly in Games/Library/Search. */
    fun toLaunchItem(): LaunchItem = LaunchItem(
        packageName = "vela.emu.${systemId.code}",
        activityName = id,
        label = title,
        userSerialNumber = 0L,
        isWorkProfile = false,
        isSystemGame = true,
        firstInstallTimeMillis = addedAtMillis,
        emulatedGame = this,
    )
}

data class EmulatorFolder(
    val systemId: EmulatedSystemId,
    val folderUri: String,
)

interface EmulatedGameRepository {
    val games: Flow<List<EmulatedGame>>
    val folders: Flow<Map<EmulatedSystemId, String>>

    suspend fun upsertGame(game: EmulatedGame)
    suspend fun replaceGamesForFolder(systemId: EmulatedSystemId, folderUri: String, games: List<EmulatedGame>)
    suspend fun removeGame(gameId: String)
    suspend fun updateCoverArtwork(gameId: String, coverArtworkUri: String?) = Unit
    suspend fun setRomFolder(systemId: EmulatedSystemId, folderUri: String?)
}
