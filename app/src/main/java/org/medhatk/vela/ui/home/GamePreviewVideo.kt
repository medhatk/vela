package org.medhatk.vela.ui.home

import android.net.Uri
import android.view.TextureView
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.medhatk.vela.core.input.VelaTab
import org.medhatk.vela.core.theme.VelaMotionTokens
import org.medhatk.vela.domain.EmulatedGame
import org.medhatk.vela.domain.HomeRowCard
import org.medhatk.vela.emulation.PspGameMedia
import org.medhatk.vela.ui.media.MediaHubUiState

@Composable
internal fun rememberSelectedGameMedia(
    uiState: HomeUiState,
    selectedCard: HomeRowCard.AppCard?,
    loadGameMedia: (EmulatedGame) -> PspGameMedia,
): PspGameMedia {
    val isRowTab = uiState.focusState.tab != VelaTab.MEDIA && uiState.focusState.tab != VelaTab.LIBRARY
    val emuGame = if (isRowTab) selectedCard?.item?.emulatedGame else null
    val media by produceState(initialValue = PspGameMedia(), key1 = emuGame?.id) {
        if (emuGame == null) {
            value = PspGameMedia()
            return@produceState
        }
        delay(VelaMotionTokens.BACKDROP_DELAY_MS.toLong())
        value = withContext(Dispatchers.IO) { loadGameMedia(emuGame) }
    }
    return media
}

internal fun resolveActivePreviewVideoUri(
    media: PspGameMedia,
    uiState: HomeUiState,
    mediaState: MediaHubUiState,
    showStartupOverlay: Boolean,
): String? {
    val blocked = listOf(
        showStartupOverlay,
        uiState.settings.reduceMotion,
        uiState.isSettingsOpen,
        uiState.isControlCenterOpen,
        uiState.isStandbyOpen,
        uiState.searchState != null,
        uiState.optionsSheet != null,
        uiState.aboutGameTarget != null,
        mediaState.activeVideo != null,
        mediaState.activePictureIndex != null,
    ).any { it }
    return if (blocked) null else media.previewVideoUri
}

/**
 * Hardware-accelerated silent looping video preview rendered into a [TextureView]
 * so it clips smoothly to the focused Hero Card's rounded corners and fades in cleanly
 * once the first video frame renders (used for PSP `ICON1.PMF` animated game previews).
 */
@Composable
internal fun CardVideoPreview(
    videoUri: String,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var firstFrameRendered by remember(videoUri) { mutableStateOf(false) }
    val exoPlayer = remember(videoUri) {
        ExoPlayer.Builder(context).build().apply {
            volume = 0f
            repeatMode = Player.REPEAT_MODE_ONE
            setMediaItem(MediaItem.fromUri(Uri.parse(videoUri)))
            playWhenReady = true
            prepare()
        }
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onRenderedFirstFrame() {
                firstFrameRendered = true
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            exoPlayer.removeListener(listener)
            exoPlayer.clearVideoSurface()
            exoPlayer.release()
        }
    }

    val fadeAlpha by animateFloatAsState(
        targetValue = if (firstFrameRendered) 1f else 0f,
        animationSpec = tween(durationMillis = 220, easing = VelaMotionTokens.EaseOut),
        label = "cardVideoFade",
    )

    AndroidView(
        modifier = modifier.graphicsLayer { alpha = fadeAlpha },
        factory = { ctx ->
            TextureView(ctx).apply {
                isOpaque = false
                exoPlayer.setVideoTextureView(this)
            }
        },
        update = { view ->
            exoPlayer.setVideoTextureView(view)
        },
    )
}
