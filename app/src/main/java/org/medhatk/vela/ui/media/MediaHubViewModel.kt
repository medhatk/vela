package org.medhatk.vela.ui.media

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.medhatk.vela.core.input.VelaAction
import org.medhatk.vela.domain.AudioAlbum
import org.medhatk.vela.domain.AudioFolder
import org.medhatk.vela.domain.AudioTrack
import org.medhatk.vela.domain.LauncherSettingsRepository
import org.medhatk.vela.domain.MediaHelpers
import org.medhatk.vela.domain.MediaLibraryRepository
import org.medhatk.vela.domain.MediaSection
import org.medhatk.vela.domain.PictureItem
import org.medhatk.vela.domain.VideoItem
import org.medhatk.vela.domain.VideoProgressRepository
import org.medhatk.vela.media.MusicPlayerController

private data class MediaInternalState(
    val selectedSection: MediaSection = MediaSection.MUSIC,
    val permissions: MediaPermissionStatus = MediaPermissionStatus(),
    val isLoading: Boolean = false,
    val musicSubTab: MusicSubTab = MusicSubTab.TRACKS,
    val tracks: List<AudioTrack> = emptyList(),
    val albums: List<AudioAlbum> = emptyList(),
    val selectedAlbumId: Long? = null,
    val folders: List<AudioFolder> = emptyList(),
    val selectedFolderKey: String? = null,
    val pictures: List<PictureItem> = emptyList(),
    val activePictureIndex: Int? = null,
    val videos: List<VideoItem> = emptyList(),
    val activeVideo: VideoItem? = null,
)

class MediaHubViewModel(
    private val mediaRepository: MediaLibraryRepository,
    private val videoProgressRepository: VideoProgressRepository,
    private val settingsRepository: LauncherSettingsRepository,
    private val musicController: MusicPlayerController,
) : ViewModel() {

    private val internal = MutableStateFlow(MediaInternalState())
    private val _permissionRequests = MutableSharedFlow<MediaSection>(extraBufferCapacity = 4)
    val permissionRequests: SharedFlow<MediaSection> = _permissionRequests.asSharedFlow()

    val uiState: StateFlow<MediaHubUiState> = combine(
        internal,
        musicController.nowPlaying,
        videoProgressRepository.progressByUri,
        settingsRepository.settings,
    ) { state, nowPlaying, progressMap, settings ->
        MediaHubUiState(
            selectedSection = state.selectedSection,
            permissions = state.permissions,
            isLoading = state.isLoading,
            musicSubTab = state.musicSubTab,
            tracks = state.tracks,
            albums = state.albums,
            selectedAlbumId = state.selectedAlbumId,
            folders = state.folders,
            selectedFolderKey = state.selectedFolderKey,
            nowPlaying = nowPlaying,
            pictures = state.pictures,
            activePictureIndex = state.activePictureIndex,
            launcherWallpaperUri = settings.launcherWallpaperUri,
            videos = state.videos,
            videoProgressByUri = progressMap,
            activeVideo = state.activeVideo,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = MediaHubUiState(),
    )

    fun updatePermissions(status: MediaPermissionStatus) {
        val prev = internal.value.permissions
        internal.update { it.copy(permissions = status) }
        val active = internal.value.selectedSection
        val activeNewlyGranted = !prev.isGranted(active) && status.isGranted(active)
        if (activeNewlyGranted || status.isGranted(active)) {
            refreshSection(active)
        }
    }

    fun refreshSection(section: MediaSection) {
        if (!internal.value.permissions.isGranted(section)) return
        viewModelScope.launch {
            internal.update { it.copy(isLoading = true) }
            when (section) {
                MediaSection.MUSIC -> {
                    val tracks = mediaRepository.loadAudioTracks()
                    internal.update {
                        it.copy(
                            tracks = tracks,
                            albums = MediaHelpers.groupByAlbum(tracks),
                            folders = MediaHelpers.groupByFolder(tracks),
                            isLoading = false,
                        )
                    }
                }

                MediaSection.PICTURES -> {
                    val pics = mediaRepository.loadPictures()
                    internal.update { it.copy(pictures = pics, isLoading = false) }
                }

                MediaSection.VIDEOS -> {
                    val vids = mediaRepository.loadVideos()
                    internal.update { it.copy(videos = vids, isLoading = false) }
                }
            }
        }
    }

    fun onIntent(intent: MediaHubIntent) {
        val handledPlayback = dispatchMusicIntent(intent, musicController)
        if (handledPlayback) return
        when (intent) {
            is MediaHubIntent.SelectSection -> {
                internal.update {
                    it.copy(selectedSection = intent.section, selectedAlbumId = null, selectedFolderKey = null)
                }
                refreshSection(intent.section)
            }

            is MediaHubIntent.RequestPermission -> _permissionRequests.tryEmit(intent.section)
            is MediaHubIntent.SelectMusicSubTab -> internal.update {
                it.copy(musicSubTab = intent.subTab, selectedAlbumId = null, selectedFolderKey = null)
            }

            is MediaHubIntent.SelectAlbum -> internal.update { it.copy(selectedAlbumId = intent.albumId) }
            is MediaHubIntent.SelectFolder -> internal.update { it.copy(selectedFolderKey = intent.folderKey) }
            is MediaHubIntent.SetLauncherWallpaper -> viewModelScope.launch {
                settingsRepository.update { it.copy(launcherWallpaperUri = intent.uri) }
            }

            else -> dispatchMediaOverlayIntent(intent)
        }
    }

    fun handleBackAction(): Boolean {
        val cur = internal.value
        val hasMusicDrillDown = cur.selectedAlbumId != null || cur.selectedFolderKey != null
        val consumed = cur.activeVideo != null || cur.activePictureIndex != null || hasMusicDrillDown
        when {
            cur.activeVideo != null -> internal.update { it.copy(activeVideo = null) }
            cur.activePictureIndex != null -> internal.update { it.copy(activePictureIndex = null) }
            cur.selectedAlbumId != null -> internal.update { it.copy(selectedAlbumId = null) }
            cur.selectedFolderKey != null -> internal.update { it.copy(selectedFolderKey = null) }
        }
        return consumed
    }

    fun handleDirectionAction(direction: VelaAction.Direction): Boolean {
        val cur = internal.value
        val hasPictureOverlay = cur.activePictureIndex != null
        if (hasPictureOverlay) {
            when (direction) {
                VelaAction.Direction.LEFT -> onIntent(MediaHubIntent.StepPicture(-1))
                VelaAction.Direction.RIGHT -> onIntent(MediaHubIntent.StepPicture(1))
                else -> Unit
            }
        }
        return hasPictureOverlay
    }

    private fun dispatchMediaOverlayIntent(intent: MediaHubIntent) {
        when (intent) {
            is MediaHubIntent.OpenPicture -> internal.update { cur ->
                val nextIndex = intent.index.takeIf { cur.pictures.isNotEmpty() }
                    ?.coerceIn(0, cur.pictures.lastIndex)
                cur.copy(activePictureIndex = nextIndex)
            }

            is MediaHubIntent.StepPicture -> internal.update { cur -> stepPictureIndex(cur, intent.delta) }
            MediaHubIntent.ClosePicture -> internal.update { it.copy(activePictureIndex = null) }
            is MediaHubIntent.OpenVideo -> {
                musicController.pauseForVideo()
                internal.update { it.copy(activeVideo = intent.video) }
            }

            is MediaHubIntent.SaveVideoProgress -> viewModelScope.launch {
                videoProgressRepository.saveProgress(intent.videoUri, intent.positionMs, intent.durationMs)
            }

            MediaHubIntent.CloseVideo -> internal.update { it.copy(activeVideo = null) }
            else -> Unit
        }
    }

    companion object {
        private const val STOP_TIMEOUT_MILLIS = 5_000L

        fun factory(
            mediaRepository: MediaLibraryRepository,
            videoProgressRepository: VideoProgressRepository,
            settingsRepository: LauncherSettingsRepository,
            musicController: MusicPlayerController,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                require(modelClass == MediaHubViewModel::class.java) {
                    "Unsupported ViewModel class: ${modelClass.name}"
                }
                return MediaHubViewModel(
                    mediaRepository = mediaRepository,
                    videoProgressRepository = videoProgressRepository,
                    settingsRepository = settingsRepository,
                    musicController = musicController,
                ) as T
            }
        }
    }
}

private fun dispatchMusicIntent(
    intent: MediaHubIntent,
    musicController: MusicPlayerController,
): Boolean {
    when (intent) {
        is MediaHubIntent.PlayTracks -> musicController.playQueue(intent.tracks, intent.startIndex)
        MediaHubIntent.TogglePlayPause -> musicController.togglePlayPause()
        MediaHubIntent.SkipNext -> musicController.skipNext()
        MediaHubIntent.SkipPrevious -> musicController.skipPrevious()
        is MediaHubIntent.SeekMusicBy -> musicController.seekBy(intent.deltaMs)
        is MediaHubIntent.SeekMusicTo -> musicController.seekTo(intent.positionMs)
        MediaHubIntent.ToggleShuffle -> musicController.toggleShuffle()
        else -> return false
    }
    return true
}

private fun stepPictureIndex(state: MediaInternalState, delta: Int): MediaInternalState {
    val active = state.activePictureIndex
    val canStep = active != null && state.pictures.isNotEmpty()
    return if (canStep) {
        state.copy(activePictureIndex = (active + delta).coerceIn(0, state.pictures.lastIndex))
    } else {
        state
    }
}
