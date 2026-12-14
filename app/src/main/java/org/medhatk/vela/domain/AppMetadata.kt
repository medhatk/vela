package org.medhatk.vela.domain

import kotlinx.coroutines.flow.Flow

enum class TabOverride(val rawValue: Int) {
    AUTO(0),
    APPS(1),
    GAMES(2),
    ;

    companion object {
        fun fromRaw(raw: Int): TabOverride = entries.firstOrNull { it.rawValue == raw } ?: AUTO
    }
}

data class AppMetadata(
    val itemKey: String,
    val isPinned: Boolean = false,
    val pinOrder: Int = Int.MAX_VALUE,
    val tabOverride: TabOverride = TabOverride.AUTO,
    val lastLaunchedAtMillis: Long = 0L,
    val isHidden: Boolean = false,
    val customArtworkUri: String? = null,
)

interface AppMetadataRepository {
    val metadataByKey: Flow<Map<String, AppMetadata>>

    suspend fun setPinned(itemKey: String, pinned: Boolean)
    suspend fun updatePinOrders(orderedKeys: List<String>)
    suspend fun setTabOverride(itemKey: String, override: TabOverride)
    suspend fun recordLaunch(itemKey: String, timestampMillis: Long)
    suspend fun setCustomArtwork(itemKey: String, artworkUri: String?)
}
