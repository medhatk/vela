package org.medhatk.vela.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.medhatk.vela.data.db.EmulatedGameDao
import org.medhatk.vela.data.db.EmulatedGameEntity
import org.medhatk.vela.data.db.EmulatorFolderEntity
import org.medhatk.vela.domain.EmulatedGame
import org.medhatk.vela.domain.EmulatedGameRepository
import org.medhatk.vela.emulation.EmulatedSystemId

class RoomEmulatedGameRepository(
    private val dao: EmulatedGameDao,
) : EmulatedGameRepository {

    override val games: Flow<List<EmulatedGame>> = dao.observeGames().map { entities ->
        entities.mapNotNull { entity ->
            val sys = EmulatedSystemId.fromCode(entity.systemCode) ?: return@mapNotNull null
            EmulatedGame(
                id = entity.id,
                systemId = sys,
                title = entity.title,
                contentUri = entity.contentUri,
                fileName = entity.fileName,
                folderUri = entity.folderUri,
                addedAtMillis = entity.addedAtMillis,
                coverArtworkUri = entity.coverArtworkUri,
            )
        }
    }

    override val folders: Flow<Map<EmulatedSystemId, String>> = dao.observeFolders().map { list ->
        buildMap {
            list.forEach { entity ->
                val sys = EmulatedSystemId.fromCode(entity.systemCode)
                if (sys != null) put(sys, entity.folderUri)
            }
        }
    }

    override suspend fun upsertGame(game: EmulatedGame) {
        dao.upsertGame(game.toEntity())
    }

    override suspend fun replaceGamesForFolder(
        systemId: EmulatedSystemId,
        folderUri: String,
        games: List<EmulatedGame>,
    ) {
        dao.deleteByFolder(systemId.code, folderUri)
        if (games.isNotEmpty()) dao.upsertGames(games.map { it.toEntity() })
    }

    override suspend fun removeGame(gameId: String) {
        dao.deleteById(gameId)
    }

    override suspend fun updateCoverArtwork(gameId: String, coverArtworkUri: String?) {
        dao.updateCoverArtwork(gameId, coverArtworkUri)
    }

    override suspend fun setRomFolder(systemId: EmulatedSystemId, folderUri: String?) {
        if (folderUri.isNullOrBlank()) {
            dao.deleteFolder(systemId.code)
        } else {
            dao.upsertFolder(EmulatorFolderEntity(systemId.code, folderUri))
        }
    }

    private fun EmulatedGame.toEntity(): EmulatedGameEntity = EmulatedGameEntity(
        id = id,
        systemCode = systemId.code,
        title = title,
        contentUri = contentUri,
        fileName = fileName,
        folderUri = folderUri,
        addedAtMillis = addedAtMillis,
        coverArtworkUri = coverArtworkUri,
    )
}
