package org.medhatk.vela.media

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.medhatk.vela.domain.AudioTrack
import org.medhatk.vela.domain.NowPlayingState

interface MusicPlayerController {
    val nowPlaying: StateFlow<NowPlayingState>

    fun playQueue(tracks: List<AudioTrack>, startIndex: Int)
    fun togglePlayPause()
    fun skipNext()
    fun skipPrevious()
    fun seekBy(deltaMs: Long)
    fun seekTo(positionMs: Long)
    fun toggleShuffle()
    fun pauseForVideo()
    fun release()
}

/**
 * Media3 [MediaController] client bound to [VelaMusicService].
 * Polls playback position only while actively playing to avoid idle wakeups.
 */
class Media3MusicController(
    context: Context,
) : MusicPlayerController {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val _nowPlaying = MutableStateFlow(NowPlayingState())
    override val nowPlaying: StateFlow<NowPlayingState> = _nowPlaying.asStateFlow()

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var controller: MediaController? = null
    private var activeQueue: List<AudioTrack> = emptyList()
    private var pendingStart: Pair<List<AudioTrack>, Int>? = null
    private var positionTickerJob: Job? = null

    private val playerListener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            syncFromPlayer(player)
        }
    }

    init {
        connectIfNeeded()
    }

    override fun playQueue(tracks: List<AudioTrack>, startIndex: Int) {
        if (tracks.isEmpty()) return
        val safeIndex = startIndex.coerceIn(0, tracks.lastIndex)
        activeQueue = tracks
        val activeController = controller
        if (activeController == null) {
            pendingStart = tracks to safeIndex
            connectIfNeeded()
            return
        }
        activeController.setMediaItems(tracks.map(::buildMediaItem), safeIndex, 0L)
        activeController.prepare()
        activeController.play()
        syncFromPlayer(activeController)
    }

    override fun togglePlayPause() {
        val c = controller ?: return
        if (c.isPlaying) c.pause() else c.play()
        syncFromPlayer(c)
    }

    override fun skipNext() {
        val c = controller ?: return
        if (c.hasNextMediaItem()) c.seekToNextMediaItem()
        syncFromPlayer(c)
    }

    override fun skipPrevious() {
        val c = controller ?: return
        if (c.currentPosition > RESTART_THRESHOLD_MS) {
            c.seekTo(0L)
        } else if (c.hasPreviousMediaItem()) {
            c.seekToPreviousMediaItem()
        }
        syncFromPlayer(c)
    }

    override fun seekBy(deltaMs: Long) {
        val c = controller ?: return
        val maxDur = c.duration.coerceAtLeast(0L)
        val target = (c.currentPosition + deltaMs).coerceIn(0L, maxDur.takeIf { it > 0L } ?: Long.MAX_VALUE)
        c.seekTo(target)
        syncFromPlayer(c)
    }

    override fun seekTo(positionMs: Long) {
        val c = controller ?: return
        c.seekTo(positionMs.coerceAtLeast(0L))
        syncFromPlayer(c)
    }

    override fun toggleShuffle() {
        val c = controller ?: return
        c.shuffleModeEnabled = !c.shuffleModeEnabled
        syncFromPlayer(c)
    }

    override fun pauseForVideo() {
        val c = controller ?: return
        if (c.isPlaying) {
            c.pause()
            syncFromPlayer(c)
        }
    }

    override fun release() {
        positionTickerJob?.cancel()
        controller?.removeListener(playerListener)
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controller = null
        controllerFuture = null
        scope.cancel()
    }

    private fun connectIfNeeded() {
        if (controllerFuture != null) return
        val token = SessionToken(appContext, ComponentName(appContext, VelaMusicService::class.java))
        val future = MediaController.Builder(appContext, token).buildAsync()
        controllerFuture = future
        future.addListener(
            {
                runCatching { future.get() }
                    .onSuccess { built ->
                        controller = built
                        built.addListener(playerListener)
                        val pending = pendingStart
                        pendingStart = null
                        if (pending != null) playQueue(pending.first, pending.second) else syncFromPlayer(built)
                    }
                    .onFailure { ex ->
                        Log.w(TAG, "Unable to connect to VelaMusicService", ex)
                        controllerFuture = null
                    }
            },
            MoreExecutors.directExecutor(),
        )
    }

    private fun syncFromPlayer(player: Player) {
        val snapshot = snapshotFromPlayer(player, activeQueue)
        _nowPlaying.value = snapshot
        if (!snapshot.isPlaying) {
            positionTickerJob?.cancel()
            positionTickerJob = null
        } else if (positionTickerJob?.isActive != true) {
            positionTickerJob = launchPositionTicker(scope, { controller }, _nowPlaying)
        }
    }

    private companion object {
        const val TAG = "Media3MusicController"
        const val RESTART_THRESHOLD_MS = 3_000L
    }
}

private const val POSITION_TICK_MS = 500L

private fun snapshotFromPlayer(player: Player, queue: List<AudioTrack>): NowPlayingState {
    val index = player.currentMediaItemIndex
    val track = queue.getOrNull(index)
    val duration = player.duration.takeIf { it > 0L } ?: track?.durationMs ?: 0L
    return NowPlayingState(
        currentTrack = track,
        isPlaying = player.isPlaying,
        positionMs = player.currentPosition.coerceAtLeast(0L),
        durationMs = duration,
        shuffleEnabled = player.shuffleModeEnabled,
        queue = queue,
        currentIndex = index,
    )
}

private fun launchPositionTicker(
    scope: CoroutineScope,
    controllerProvider: () -> MediaController?,
    nowPlayingFlow: MutableStateFlow<NowPlayingState>,
): Job = scope.launch {
    while (isActive) {
        delay(POSITION_TICK_MS)
        val c = controllerProvider()
        if (c == null || !c.isPlaying) break
        nowPlayingFlow.value = nowPlayingFlow.value.copy(
            positionMs = c.currentPosition.coerceAtLeast(0L),
            durationMs = c.duration.takeIf { it > 0L } ?: nowPlayingFlow.value.durationMs,
        )
    }
}

private fun buildMediaItem(track: AudioTrack): MediaItem {
    val meta = MediaMetadata.Builder()
        .setTitle(track.title)
        .setArtist(track.artist)
        .setAlbumTitle(track.album)
        .apply { track.albumArtUri?.let { setArtworkUri(Uri.parse(it)) } }
        .build()
    return MediaItem.Builder()
        .setMediaId(track.id.toString())
        .setUri(Uri.parse(track.contentUri))
        .setMediaMetadata(meta)
        .build()
}
