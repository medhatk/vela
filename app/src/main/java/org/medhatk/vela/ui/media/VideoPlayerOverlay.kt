package org.medhatk.vela.ui.media

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import kotlinx.coroutines.delay
import org.medhatk.vela.R
import org.medhatk.vela.core.theme.VelaTheme
import org.medhatk.vela.domain.MediaHelpers
import org.medhatk.vela.domain.VideoItem

@Composable
internal fun VideoPlayerOverlay(
    video: VideoItem,
    resumePositionMs: Long,
    onSaveProgress: (videoUri: String, positionMs: Long, durationMs: Long) -> Unit,
    onClose: () -> Unit,
) {
    var isPlaying by remember { mutableStateOf(true) }
    val exoPlayer = rememberVideoExoPlayer(video.contentUri, resumePositionMs)

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            val dur = exoPlayer.duration.takeIf { it > 0L } ?: video.durationMs
            onSaveProgress(video.contentUri, exoPlayer.currentPosition, dur)
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    LaunchedEffect(exoPlayer) {
        while (true) {
            delay(SAVE_PROGRESS_INTERVAL_MS)
            val dur = exoPlayer.duration.takeIf { it > 0L } ?: video.durationMs
            onSaveProgress(video.contentUri, exoPlayer.currentPosition, dur)
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        AndroidView(
            factory = { ctx -> PlayerView(ctx).apply { player = exoPlayer; useController = true } },
            update = { view -> view.player = exoPlayer },
            modifier = Modifier.fillMaxSize(),
        )
        VideoOverlayControls(
            title = video.displayName,
            isPlaying = isPlaying,
            onSeekBack = {
                exoPlayer.seekTo((exoPlayer.currentPosition - MediaHelpers.SEEK_STEP_MS).coerceAtLeast(0L))
            },
            onTogglePlay = { if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play() },
            onSeekForward = {
                val max = exoPlayer.duration.takeIf { it > 0L } ?: Long.MAX_VALUE
                exoPlayer.seekTo((exoPlayer.currentPosition + MediaHelpers.SEEK_STEP_MS).coerceAtMost(max))
            },
            onClose = onClose,
            modifier = Modifier.align(Alignment.TopCenter),
        )
    }
}

@Composable
private fun rememberVideoExoPlayer(contentUri: String, resumePositionMs: Long): ExoPlayer {
    val context = LocalContext.current
    return remember(contentUri) {
        val attrs = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
            .build()
        ExoPlayer.Builder(context)
            .setAudioAttributes(attrs, true)
            .setHandleAudioBecomingNoisy(true)
            .build()
            .apply {
                setMediaItem(MediaItem.fromUri(Uri.parse(contentUri)))
                prepare()
                if (resumePositionMs > 0L) seekTo(resumePositionMs)
                playWhenReady = true
            }
    }
}

@Suppress("LongParameterList")
@Composable
private fun VideoOverlayControls(
    title: String,
    isPlaying: Boolean,
    onSeekBack: () -> Unit,
    onTogglePlay: () -> Unit,
    onSeekForward: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(Color.Black.copy(alpha = 0.60f))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            color = Color.White,
            style = VelaTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        TransportButton(label = "-10s", onClick = onSeekBack)
        TransportButton(label = if (isPlaying) "⏸" else "▶", active = true, onClick = onTogglePlay)
        TransportButton(label = "+10s", onClick = onSeekForward)
        TransportButton(label = stringResource(R.string.media_close), onClick = onClose)
    }
}

private const val SAVE_PROGRESS_INTERVAL_MS = 5_000L
