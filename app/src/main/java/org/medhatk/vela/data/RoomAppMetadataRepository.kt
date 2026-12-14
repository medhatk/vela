package org.medhatk.vela.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.medhatk.vela.data.db.AppMetadataDao
import org.medhatk.vela.data.db.AppMetadataEntity
import org.medhatk.vela.domain.AppMetadata
import org.medhatk.vela.domain.AppMetadataRepository
import org.medhatk.vela.domain.TabOverride

class RoomAppMetadataRepository(
    private val dao: AppMetadataDao,
) : AppMetadataRepository {

    override val metadataByKey: Flow<Map<String, AppMetadata>> = dao.observeAll().map { entities ->
        entities.associate { entity -> entity.itemKey to entity.toDomain() }
    }

    override suspend fun setPinned(itemKey: String, pinned: Boolean) {
        val existing = dao.findByKey(itemKey) ?: AppMetadataEntity(itemKey = itemKey)
        val nextOrder = if (pinned) {
            val currentMin = dao.minPinOrder() ?: INITIAL_PIN_ORDER
            if (existing.isPinned) existing.pinOrder else currentMin - 1
        } else {
            Int.MAX_VALUE
        }
        dao.upsert(existing.copy(isPinned = pinned, pinOrder = nextOrder))
    }

    override suspend fun updatePinOrders(orderedKeys: List<String>) {
        if (orderedKeys.isEmpty()) return
        val updated = orderedKeys.mapIndexed { index, key ->
            val existing = dao.findByKey(key) ?: AppMetadataEntity(itemKey = key)
            existing.copy(pinOrder = index)
        }
        dao.upsertAll(updated)
    }

    override suspend fun setTabOverride(itemKey: String, override: TabOverride) {
        val existing = dao.findByKey(itemKey) ?: AppMetadataEntity(itemKey = itemKey)
        dao.upsert(existing.copy(tabOverride = override.rawValue))
    }

    override suspend fun recordLaunch(itemKey: String, timestampMillis: Long) {
        val existing = dao.findByKey(itemKey) ?: AppMetadataEntity(itemKey = itemKey)
        dao.upsert(existing.copy(lastLaunchedAtMillis = timestampMillis))
    }

    override suspend fun setCustomArtwork(itemKey: String, artworkUri: String?) {
        val existing = dao.findByKey(itemKey) ?: AppMetadataEntity(itemKey = itemKey)
        dao.upsert(existing.copy(customArtworkUri = artworkUri))
    }

    private fun AppMetadataEntity.toDomain(): AppMetadata = AppMetadata(
        itemKey = itemKey,
        isPinned = isPinned,
        pinOrder = pinOrder,
        tabOverride = TabOverride.fromRaw(tabOverride),
        lastLaunchedAtMillis = lastLaunchedAtMillis,
        isHidden = isHidden,
        customArtworkUri = customArtworkUri,
    )

    private companion object {
        const val INITIAL_PIN_ORDER = 10_000
    }
}
