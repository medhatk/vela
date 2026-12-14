package org.medhatk.vela.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.medhatk.vela.data.db.VideoProgressDao
import org.medhatk.vela.data.db.VideoProgressEntity
import org.medhatk.vela.domain.MediaHelpers
import org.medhatk.vela.domain.VideoProgress
import org.medhatk.vela.domain.VideoProgressRepository

class RoomVideoProgressRepository(
    private val dao: VideoProgressDao,
) : VideoProgressRepository {

    override val progressByUri: Flow<Map<String, VideoProgress>> = dao.observeAll().map { entities ->
        entities.associate { entity ->
            entity.videoUri to VideoProgress(
                videoUri = entity.videoUri,
                positionMs = entity.positionMs,
                durationMs = entity.durationMs,
                updatedAtMillis = entity.updatedAtMillis,
            )
        }
    }

    override suspend fun saveProgress(videoUri: String, positionMs: Long, durationMs: Long) {
        val normalized = MediaHelpers.normalizeResumePosition(positionMs, durationMs)
        if (normalized == 0L) {
            dao.deleteByUri(videoUri)
        } else {
            dao.upsert(
                VideoProgressEntity(
                    videoUri = videoUri,
                    positionMs = normalized,
                    durationMs = durationMs,
                    updatedAtMillis = System.currentTimeMillis(),
                ),
            )
        }
    }

    override suspend fun clearProgress(videoUri: String) {
        dao.deleteByUri(videoUri)
    }
}
