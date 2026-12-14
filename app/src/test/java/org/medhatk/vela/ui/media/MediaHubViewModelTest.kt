package org.medhatk.vela.ui.media

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.medhatk.vela.core.input.VelaAction
import org.medhatk.vela.core.input.VelaTab
import org.medhatk.vela.core.theme.VelaThemeId
import org.medhatk.vela.domain.AudioTrack
import org.medhatk.vela.domain.ClockFormatMode
import org.medhatk.vela.domain.LauncherSettings
import org.medhatk.vela.domain.LauncherSettingsRepository
import org.medhatk.vela.domain.LibrarySortMode
import org.medhatk.vela.domain.MediaHelpers
import org.medhatk.vela.domain.MediaLibraryRepository
import org.medhatk.vela.domain.MediaSection
import org.medhatk.vela.domain.NowPlayingState
import org.medhatk.vela.domain.PictureItem
import org.medhatk.vela.domain.VideoItem
import org.medhatk.vela.domain.VideoProgress
import org.medhatk.vela.domain.VideoProgressRepository
import org.medhatk.vela.media.MusicPlayerController

@OptIn(ExperimentalCoroutinesApi::class)
class MediaHubViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun permissionDenied_skipsQueriesUntilGrantedWithoutCrashing() = runTest {
        val repo = FakeMediaRepository()
        val viewModel = createViewModel(repo = repo)
        val job = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect() }

        viewModel.updatePermissions(MediaPermissionStatus(musicGranted = false))
        advanceUntilIdle()
        assertEquals(0, repo.audioLoadCalls)
        assertTrue(viewModel.uiState.value.tracks.isEmpty())

        viewModel.updatePermissions(MediaPermissionStatus(musicGranted = true))
        advanceUntilIdle()
        assertEquals(1, repo.audioLoadCalls)
        assertEquals(2, viewModel.uiState.value.tracks.size)
        assertEquals(1, viewModel.uiState.value.albums.size)

        job.cancel()
    }

    @Test
    fun videoOpen_pausesBackgroundMusicAndRestoresSavedResumePosition() = runTest {
        val music = FakeMusicController()
        val progress = FakeVideoProgressRepository()
        val repo = FakeMediaRepository()
        val viewModel = createViewModel(repo = repo, progress = progress, music = music)
        val job = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect() }

        viewModel.updatePermissions(MediaPermissionStatus(musicGranted = true, videosGranted = true))
        advanceUntilIdle()

        viewModel.onIntent(MediaHubIntent.PlayTracks(repo.sampleTracks, 0))
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.nowPlaying.isPlaying)

        val video = repo.sampleVideos.first()
        viewModel.onIntent(MediaHubIntent.SaveVideoProgress(video.contentUri, 42_000L, video.durationMs))
        advanceUntilIdle()

        viewModel.onIntent(MediaHubIntent.SelectSection(MediaSection.VIDEOS))
        viewModel.onIntent(MediaHubIntent.OpenVideo(video))
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.nowPlaying.isPlaying)
        assertEquals(1, music.pauseForVideoCalls)
        assertEquals(42_000L, viewModel.uiState.value.activeVideoResumeMs)

        assertTrue(viewModel.handleBackAction())
        advanceUntilIdle()
        assertNull(viewModel.uiState.value.activeVideo)

        job.cancel()
    }

    @Test
    fun picturesViewer_stepsWithDpadAndSetsInternalLauncherWallpaper() = runTest {
        val settings = FakeMediaSettingsRepository()
        val repo = FakeMediaRepository()
        val viewModel = createViewModel(repo = repo, settings = settings)
        val job = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect() }

        viewModel.updatePermissions(MediaPermissionStatus(picturesGranted = true))
        viewModel.onIntent(MediaHubIntent.SelectSection(MediaSection.PICTURES))
        advanceUntilIdle()

        viewModel.onIntent(MediaHubIntent.OpenPicture(0))
        advanceUntilIdle()
        assertEquals(0, viewModel.uiState.value.activePictureIndex)

        assertTrue(viewModel.handleDirectionAction(VelaAction.Direction.RIGHT))
        advanceUntilIdle()
        assertEquals(1, viewModel.uiState.value.activePictureIndex)

        val secondUri = repo.samplePictures[1].contentUri
        viewModel.onIntent(MediaHubIntent.SetLauncherWallpaper(secondUri))
        advanceUntilIdle()
        assertEquals(secondUri, viewModel.uiState.value.launcherWallpaperUri)

        viewModel.onIntent(MediaHubIntent.SetLauncherWallpaper(null))
        advanceUntilIdle()
        assertNull(viewModel.uiState.value.launcherWallpaperUri)

        job.cancel()
    }

    private fun createViewModel(
        repo: FakeMediaRepository = FakeMediaRepository(),
        progress: FakeVideoProgressRepository = FakeVideoProgressRepository(),
        settings: FakeMediaSettingsRepository = FakeMediaSettingsRepository(),
        music: FakeMusicController = FakeMusicController(),
    ): MediaHubViewModel = MediaHubViewModel(
        mediaRepository = repo,
        videoProgressRepository = progress,
        settingsRepository = settings,
        musicController = music,
    )

    private class FakeMediaRepository : MediaLibraryRepository {
        var audioLoadCalls = 0
        val sampleTracks = listOf(
            AudioTrack(1L, "Track One", "Artist", "Album X", 10L, 180_000L, "content://audio/1", null, null),
            AudioTrack(2L, "Track Two", "Artist", "Album X", 10L, 210_000L, "content://audio/2", null, null),
        )
        val samplePictures = listOf(
            PictureItem(1L, "Sunset.jpg", "Camera", "content://img/1", 100L, 1920, 1080),
            PictureItem(2L, "Coast.jpg", "Camera", "content://img/2", 200L, 1920, 1080),
        )
        val sampleVideos = listOf(
            VideoItem(1L, "Clip.mp4", 120_000L, "content://vid/1", 300L, 1920, 1080),
        )

        override suspend fun loadAudioTracks(): List<AudioTrack> {
            audioLoadCalls++
            return sampleTracks
        }

        override suspend fun loadPictures(): List<PictureItem> = samplePictures
        override suspend fun loadVideos(): List<VideoItem> = sampleVideos
    }

    private class FakeVideoProgressRepository : VideoProgressRepository {
        private val state = MutableStateFlow<Map<String, VideoProgress>>(emptyMap())
        override val progressByUri: Flow<Map<String, VideoProgress>> = state

        override suspend fun saveProgress(videoUri: String, positionMs: Long, durationMs: Long) {
            val normalized = MediaHelpers.normalizeResumePosition(positionMs, durationMs)
            state.update { map ->
                if (normalized == 0L) {
                    map - videoUri
                } else {
                    map + (videoUri to VideoProgress(videoUri, normalized, durationMs))
                }
            }
        }

        override suspend fun clearProgress(videoUri: String) {
            state.update { it - videoUri }
        }
    }

    private class FakeMusicController : MusicPlayerController {
        private val state = MutableStateFlow(NowPlayingState())
        override val nowPlaying: StateFlow<NowPlayingState> = state
        var pauseForVideoCalls = 0

        override fun playQueue(tracks: List<AudioTrack>, startIndex: Int) {
            val track = tracks.getOrNull(startIndex) ?: return
            state.value = NowPlayingState(
                currentTrack = track,
                isPlaying = true,
                positionMs = 0L,
                durationMs = track.durationMs,
                queue = tracks,
                currentIndex = startIndex,
            )
        }

        override fun togglePlayPause() = state.update { it.copy(isPlaying = !it.isPlaying) }
        override fun skipNext() = Unit
        override fun skipPrevious() = Unit
        override fun seekBy(deltaMs: Long) = state.update {
            it.copy(positionMs = (it.positionMs + deltaMs).coerceAtLeast(0L))
        }

        override fun seekTo(positionMs: Long) = state.update { it.copy(positionMs = positionMs) }
        override fun toggleShuffle() = state.update { it.copy(shuffleEnabled = !it.shuffleEnabled) }
        override fun pauseForVideo() {
            pauseForVideoCalls++
            state.update { it.copy(isPlaying = false) }
        }

        override fun release() = Unit
    }

    private class FakeMediaSettingsRepository : LauncherSettingsRepository {
        private val state = MutableStateFlow(LauncherSettings())
        override val settings: Flow<LauncherSettings> = state

        override suspend fun setThemeId(themeId: VelaThemeId) = Unit
        override suspend fun setReduceMotion(enabled: Boolean) = Unit
        override suspend fun setConfirmSwapped(swapped: Boolean) = Unit
        override suspend fun setShowAllGamesOnHome(showAll: Boolean) = Unit
        override suspend fun setClockFormatMode(mode: ClockFormatMode) = Unit
        override suspend fun setStandbyLowPower(enabled: Boolean) = Unit
        override suspend fun setLibrarySortMode(mode: LibrarySortMode) = Unit
        override suspend fun setLastPosition(tab: VelaTab, selectedKey: String?) = Unit
        override suspend fun setTabCategory(tab: VelaTab, categoryId: String?) = Unit
        override suspend fun setLauncherWallpaperUri(uri: String?) {
            state.update { it.copy(launcherWallpaperUri = uri) }
        }
    }
}
