package org.medhatk.vela.domain

import kotlinx.coroutines.flow.Flow

enum class MediaSection {
    MUSIC,
    PICTURES,
    VIDEOS,
}

data class AudioTrack(
    val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val albumId: Long,
    val durationMs: Long,
    val contentUri: String,
    val albumArtUri: String?,
    val folderPath: String?,
)

data class AudioAlbum(
    val albumId: Long,
    val name: String,
    val artist: String,
    val trackCount: Int,
    val artUri: String?,
    val tracks: List<AudioTrack>,
)

data class AudioFolder(
    val folderKey: String,
    val name: String,
    val pathDisplay: String,
    val trackCount: Int,
    val tracks: List<AudioTrack>,
)

data class PictureItem(
    val id: Long,
    val displayName: String,
    val bucketName: String,
    val contentUri: String,
    val dateAddedSeconds: Long,
    val width: Int,
    val height: Int,
)

data class VideoItem(
    val id: Long,
    val displayName: String,
    val durationMs: Long,
    val contentUri: String,
    val dateAddedSeconds: Long,
    val width: Int,
    val height: Int,
)

data class VideoProgress(
    val videoUri: String,
    val positionMs: Long,
    val durationMs: Long,
    val updatedAtMillis: Long = 0L,
)

data class NowPlayingState(
    val currentTrack: AudioTrack? = null,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val queue: List<AudioTrack> = emptyList(),
    val currentIndex: Int = -1,
)

interface MediaLibraryRepository {
    suspend fun loadAudioTracks(): List<AudioTrack>
    suspend fun loadPictures(): List<PictureItem>
    suspend fun loadVideos(): List<VideoItem>
}

interface VideoProgressRepository {
    val progressByUri: Flow<Map<String, VideoProgress>>
    suspend fun saveProgress(videoUri: String, positionMs: Long, durationMs: Long)
    suspend fun clearProgress(videoUri: String)
}
