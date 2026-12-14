package org.medhatk.vela.extras

import android.content.ComponentName
import android.content.Context
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.provider.Settings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.medhatk.vela.domain.AudioTrack
import org.medhatk.vela.domain.NowPlayingState

/**
 * Pure policy merging Vela's internal Media3 playback state with an optional external
 * system media session (from [VelaMediaListenerService]).
 */
object NowPlayingMerger {
    fun merge(internal: NowPlayingState, external: NowPlayingState?): NowPlayingState = when {
        internal.isPlaying && internal.currentTrack != null -> internal
        external != null && external.isPlaying && external.currentTrack != null -> external
        internal.currentTrack != null -> internal
        external != null && external.currentTrack != null -> external
        else -> internal
    }

    fun isExternalSourceActive(internal: NowPlayingState, external: NowPlayingState?): Boolean {
        val merged = merge(internal, external)
        return external != null && merged == external && merged.currentTrack != null
    }
}

/**
 * Opt-in monitor for active external media sessions (e.g., music/podcast players).
 * Safely does nothing unless the user explicitly enables [VelaMediaListenerService].
 */
class ExternalMediaMonitor(
    context: Context,
) {
    private val appContext = context.applicationContext
    private val sessionManager = appContext.getSystemService(MediaSessionManager::class.java)
    private val listenerComponent = ComponentName(appContext, VelaMediaListenerService::class.java)

    private val _externalNowPlaying = MutableStateFlow<NowPlayingState?>(null)
    val externalNowPlaying: StateFlow<NowPlayingState?> = _externalNowPlaying.asStateFlow()

    private var activeController: MediaController? = null

    fun isNotificationAccessGranted(): Boolean {
        val enabled = Settings.Secure.getString(
            appContext.contentResolver,
            "enabled_notification_listeners",
        ).orEmpty()
        return enabled.contains(listenerComponent.flattenToString()) ||
            enabled.contains(listenerComponent.flattenToShortString())
    }

    fun refresh() {
        if (!isNotificationAccessGranted()) {
            activeController = null
            _externalNowPlaying.value = null
            return
        }
        val controllers = runCatching {
            sessionManager?.getActiveSessions(listenerComponent).orEmpty()
        }.getOrDefault(emptyList())
            .filterNot { it.packageName == appContext.packageName }

        val chosen = controllers.firstOrNull { isPlayingState(it.playbackState?.state) }
            ?: controllers.firstOrNull { it.metadata != null }
        activeController = chosen
        _externalNowPlaying.value = chosen?.let(::toNowPlayingState)
    }

    fun togglePlayPause() {
        val c = activeController ?: return
        if (isPlayingState(c.playbackState?.state)) {
            c.transportControls.pause()
        } else {
            c.transportControls.play()
        }
        refresh()
    }

    fun skipNext() {
        activeController?.transportControls?.skipToNext()
        refresh()
    }

    fun skipPrevious() {
        activeController?.transportControls?.skipToPrevious()
        refresh()
    }

    private fun toNowPlayingState(controller: MediaController): NowPlayingState? {
        val meta = controller.metadata
        val title = meta?.getString(MediaMetadata.METADATA_KEY_TITLE).orEmpty()
        return if (meta == null || title.isBlank()) {
            null
        } else {
            val artist = meta.getString(MediaMetadata.METADATA_KEY_ARTIST).orEmpty()
            val album = meta.getString(MediaMetadata.METADATA_KEY_ALBUM).orEmpty()
            val duration = meta.getLong(MediaMetadata.METADATA_KEY_DURATION).coerceAtLeast(0L)
            val playing = isPlayingState(controller.playbackState?.state)
            val pos = controller.playbackState?.position?.coerceAtLeast(0L) ?: 0L
            val track = AudioTrack(
                id = title.hashCode().toLong(),
                title = title,
                artist = artist.ifBlank { controller.packageName },
                album = album,
                albumId = 0L,
                durationMs = duration,
                contentUri = "",
                albumArtUri = null,
                folderPath = null,
            )
            NowPlayingState(
                currentTrack = track,
                isPlaying = playing,
                positionMs = pos,
                durationMs = duration,
            )
        }
    }

    private fun isPlayingState(state: Int?): Boolean =
        state == PlaybackState.STATE_PLAYING || state == PlaybackState.STATE_BUFFERING
}
