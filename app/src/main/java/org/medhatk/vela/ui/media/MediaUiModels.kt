package org.medhatk.vela.ui.media

import androidx.compose.ui.graphics.ImageBitmap
import org.medhatk.vela.domain.AudioAlbum
import org.medhatk.vela.domain.AudioFolder
import org.medhatk.vela.domain.AudioTrack
import org.medhatk.vela.domain.MediaSection
import org.medhatk.vela.domain.NowPlayingState
import org.medhatk.vela.domain.PictureItem
import org.medhatk.vela.domain.VideoItem
import org.medhatk.vela.domain.VideoProgress

enum class MusicSubTab {
    TRACKS,
    ALBUMS,
    FOLDERS,
}

data class MediaPermissionStatus(
    val musicGranted: Boolean = false,
    val picturesGranted: Boolean = false,
    val videosGranted: Boolean = false,
) {
    fun isGranted(section: MediaSection): Boolean = when (section) {
        MediaSection.MUSIC -> musicGranted
        MediaSection.PICTURES -> picturesGranted
        MediaSection.VIDEOS -> videosGranted
    }
}

data class MediaHubUiState(
    val selectedSection: MediaSection = MediaSection.MUSIC,
    val permissions: MediaPermissionStatus = MediaPermissionStatus(),
    val isLoading: Boolean = false,
    val musicSubTab: MusicSubTab = MusicSubTab.TRACKS,
    val tracks: List<AudioTrack> = emptyList(),
    val albums: List<AudioAlbum> = emptyList(),
    val selectedAlbumId: Long? = null,
    val folders: List<AudioFolder> = emptyList(),
    val selectedFolderKey: String? = null,
    val nowPlaying: NowPlayingState = NowPlayingState(),
    val pictures: List<PictureItem> = emptyList(),
    val activePictureIndex: Int? = null,
    val launcherWallpaperUri: String? = null,
    val videos: List<VideoItem> = emptyList(),
    val videoProgressByUri: Map<String, VideoProgress> = emptyMap(),
    val activeVideo: VideoItem? = null,
) {
    val activeVideoResumeMs: Long
        get() = activeVideo?.let { videoProgressByUri[it.contentUri]?.positionMs } ?: 0L

    val hasFullscreenOverlay: Boolean
        get() = activePictureIndex != null || activeVideo != null
}

sealed interface MediaHubIntent {
    data class SelectSection(val section: MediaSection) : MediaHubIntent
    data class RequestPermission(val section: MediaSection) : MediaHubIntent
    data class SelectMusicSubTab(val subTab: MusicSubTab) : MediaHubIntent
    data class SelectAlbum(val albumId: Long?) : MediaHubIntent
    data class SelectFolder(val folderKey: String?) : MediaHubIntent
    data class PlayTracks(val tracks: List<AudioTrack>, val startIndex: Int) : MediaHubIntent
    data object TogglePlayPause : MediaHubIntent
    data object SkipNext : MediaHubIntent
    data object SkipPrevious : MediaHubIntent
    data class SeekMusicBy(val deltaMs: Long) : MediaHubIntent
    data class SeekMusicTo(val positionMs: Long) : MediaHubIntent
    data object ToggleShuffle : MediaHubIntent
    data class OpenPicture(val index: Int) : MediaHubIntent
    data class StepPicture(val delta: Int) : MediaHubIntent
    data object ClosePicture : MediaHubIntent
    data class SetLauncherWallpaper(val uri: String?) : MediaHubIntent
    data class OpenVideo(val video: VideoItem) : MediaHubIntent
    data class SaveVideoProgress(val videoUri: String, val positionMs: Long, val durationMs: Long) : MediaHubIntent
    data object CloseVideo : MediaHubIntent
}

data class MediaArtCallbacks(
    val loadTrackArt: (AudioTrack) -> ImageBitmap?,
    val loadPictureThumb: (String) -> ImageBitmap?,
    val loadFullPicture: (String) -> ImageBitmap?,
    val loadVideoThumb: (String) -> ImageBitmap?,
)
