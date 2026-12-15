package org.medhatk.vela.ui.media

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.medhatk.vela.R
import org.medhatk.vela.core.theme.VelaTheme
import org.medhatk.vela.core.ui.velaCardHalo
import org.medhatk.vela.core.ui.velaPressScale
import org.medhatk.vela.domain.AudioTrack
import org.medhatk.vela.domain.MediaHelpers
import org.medhatk.vela.domain.NowPlayingState

@Composable
internal fun MusicNowPlayingPanel(
    nowPlaying: NowPlayingState,
    hasTracks: Boolean,
    onPlayFirst: () -> Unit,
    loadTrackArt: (AudioTrack) -> ImageBitmap?,
    onIntent: (MediaHubIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val theme = VelaTheme.spec
    val shape = RoundedCornerShape(22.dp)
    val track = nowPlaying.currentTrack

    Box(
        modifier = modifier
            .fillMaxHeight()
            .padding(top = 6.dp, bottom = 12.dp, end = 20.dp)
            .velaCardHalo(focused = track != null, cornerRadius = 22.dp)
            .clip(shape)
            .background(theme.surface.panelDeep.copy(alpha = 0.84f))
            .padding(20.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (track == null) {
            MusicIdleCard(hasTracks = hasTracks, onPlayFirst = onPlayFirst)
        } else {
            val duration = nowPlaying.durationMs.coerceAtLeast(1L)
            val progress = (nowPlaying.positionMs.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                TrackArtThumb(track = track, sizeDp = 152, cornerDp = 18, loadTrackArt = loadTrackArt)
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = track.title,
                        color = theme.ink.textPrimary,
                        style = VelaTheme.typography.titleLarge,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${track.artist} · ${track.album}",
                        color = theme.ink.textSecondary,
                        style = VelaTheme.typography.label,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                    )
                }
                MusicSeekSection(
                    positionMs = nowPlaying.positionMs,
                    durationMs = duration,
                    progress = progress,
                    onSeekTo = { onIntent(MediaHubIntent.SeekMusicTo(it)) },
                )
                NowPlayingTransportRow(nowPlaying = nowPlaying, onIntent = onIntent)
            }
        }
    }
}

@Composable
private fun MusicIdleCard(hasTracks: Boolean, onPlayFirst: () -> Unit) {
    val theme = VelaTheme.spec
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(88.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(theme.ink.accent.copy(alpha = if (theme.isDark) 0.16f else 0.12f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.MusicNote,
                contentDescription = null,
                tint = theme.ink.accent,
                modifier = Modifier.size(40.dp),
            )
        }
        Text(
            text = stringResource(R.string.control_center_music_idle),
            color = theme.ink.textSecondary,
            style = VelaTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
        )
        if (hasTracks) {
            TransportButton(
                label = stringResource(R.string.media_music_play_all),
                active = true,
                onClick = onPlayFirst,
            )
        }
    }
}

@Composable
internal fun MusicCompactNowPlayingBar(
    nowPlaying: NowPlayingState,
    loadTrackArt: (AudioTrack) -> ImageBitmap?,
    onIntent: (MediaHubIntent) -> Unit,
) {
    val track = nowPlaying.currentTrack ?: return
    val theme = VelaTheme.spec
    val shape = RoundedCornerShape(18.dp)
    val duration = nowPlaying.durationMs.coerceAtLeast(1L)
    val progress = (nowPlaying.positionMs.toFloat() / duration.toFloat()).coerceIn(0f, 1f)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .velaCardHalo(focused = true, cornerRadius = 18.dp)
            .clip(shape)
            .background(theme.surface.panelDeep.copy(alpha = 0.90f))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TrackArtThumb(track = track, sizeDp = 44, loadTrackArt = loadTrackArt)
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = track.title,
                    color = theme.ink.textPrimary,
                    style = VelaTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = track.artist,
                    color = theme.ink.textSecondary,
                    style = VelaTheme.typography.label,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            val posText = MediaHelpers.formatDuration(nowPlaying.positionMs)
            val durText = MediaHelpers.formatDuration(duration)
            Text(
                text = "$posText / $durText",
                color = theme.ink.textSecondary,
                style = VelaTheme.typography.badge.copy(fontFeatureSettings = "tnum"),
            )
        }
        Slider(
            value = progress,
            onValueChange = { fraction -> onIntent(MediaHubIntent.SeekMusicTo((fraction * duration).toLong())) },
            colors = SliderDefaults.colors(
                thumbColor = theme.ink.accent,
                activeTrackColor = theme.ink.accent,
                inactiveTrackColor = theme.surface.border,
            ),
            modifier = Modifier.height(24.dp),
        )
        NowPlayingTransportRow(nowPlaying = nowPlaying, onIntent = onIntent)
    }
}

@Composable
private fun MusicSeekSection(
    positionMs: Long,
    durationMs: Long,
    progress: Float,
    onSeekTo: (Long) -> Unit,
) {
    val theme = VelaTheme.spec
    Column(modifier = Modifier.fillMaxWidth()) {
        Slider(
            value = progress,
            onValueChange = { fraction -> onSeekTo((fraction * durationMs).toLong()) },
            colors = SliderDefaults.colors(
                thumbColor = theme.ink.accent,
                activeTrackColor = theme.ink.accent,
                inactiveTrackColor = theme.surface.border,
            ),
            modifier = Modifier.height(34.dp),
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                text = MediaHelpers.formatDuration(positionMs),
                color = theme.ink.textSecondary,
                style = VelaTheme.typography.badge.copy(fontFeatureSettings = "tnum"),
            )
            Text(
                text = MediaHelpers.formatDuration(durationMs),
                color = theme.ink.textSecondary,
                style = VelaTheme.typography.badge.copy(fontFeatureSettings = "tnum"),
            )
        }
    }
}

@Composable
private fun NowPlayingTransportRow(
    nowPlaying: NowPlayingState,
    onIntent: (MediaHubIntent) -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TransportIconButton(
                icon = Icons.Rounded.Shuffle,
                active = nowPlaying.shuffleEnabled,
                onClick = { onIntent(MediaHubIntent.ToggleShuffle) },
            )
            TransportIconButton(
                icon = Icons.Rounded.SkipPrevious,
                onClick = { onIntent(MediaHubIntent.SkipPrevious) },
            )
            TransportIconButton(
                icon = if (nowPlaying.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                primary = true,
                onClick = { onIntent(MediaHubIntent.TogglePlayPause) },
            )
            TransportIconButton(
                icon = Icons.Rounded.SkipNext,
                onClick = { onIntent(MediaHubIntent.SkipNext) },
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            HoldSeekButton(
                label = "-10s",
                onStep = { onIntent(MediaHubIntent.SeekMusicBy(-MediaHelpers.SEEK_STEP_MS)) },
            )
            HoldSeekButton(
                label = "+10s",
                onStep = { onIntent(MediaHubIntent.SeekMusicBy(MediaHelpers.SEEK_STEP_MS)) },
            )
        }
    }
}

@Composable
private fun TransportIconButton(
    icon: ImageVector,
    active: Boolean = false,
    primary: Boolean = false,
    onClick: () -> Unit,
) {
    val theme = VelaTheme.spec
    val interaction = remember { MutableInteractionSource() }
    val sizeDp = if (primary) 54.dp else 44.dp
    val bg = when {
        primary -> theme.ink.pillFill
        active -> theme.ink.accent.copy(alpha = if (theme.isDark) 0.28f else 0.20f)
        else -> theme.surface.panel.copy(alpha = 0.72f)
    }
    val fg = when {
        primary -> theme.ink.pillInk
        active -> theme.ink.accent
        else -> theme.ink.textPrimary
    }
    Box(
        modifier = Modifier
            .size(sizeDp)
            .velaPressScale(interaction)
            .clip(CircleShape)
            .background(bg)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = fg,
            modifier = Modifier.size(if (primary) 28.dp else 21.dp),
        )
    }
}

@Composable
private fun HoldSeekButton(
    label: String,
    onStep: () -> Unit,
) {
    val theme = VelaTheme.spec
    val scope = rememberCoroutineScope()
    val shape = RoundedCornerShape(14.dp)

    Text(
        text = label,
        color = theme.ink.textSecondary,
        style = VelaTheme.typography.label.copy(fontFeatureSettings = "tnum"),
        modifier = Modifier
            .clip(shape)
            .background(theme.surface.panel.copy(alpha = 0.65f))
            .pointerInput(onStep) {
                detectTapGestures(
                    onPress = {
                        onStep()
                        val job = scope.launch {
                            delay(HOLD_SEEK_INITIAL_DELAY_MS)
                            while (isActive) {
                                onStep()
                                delay(HOLD_SEEK_REPEAT_MS)
                            }
                        }
                        tryAwaitRelease()
                        job.cancel()
                    },
                )
            }
            .padding(horizontal = 14.dp, vertical = 7.dp),
    )
}

@Composable
internal fun TransportButton(
    label: String,
    active: Boolean = false,
    onClick: () -> Unit,
) {
    val theme = VelaTheme.spec
    val shape = RoundedCornerShape(14.dp)
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 44.dp)
            .velaPressScale(interaction)
            .clip(shape)
            .background(if (active) theme.ink.pillFill else theme.surface.panel.copy(alpha = 0.72f))
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = if (active) theme.ink.pillInk else theme.ink.textPrimary,
            style = VelaTheme.typography.label,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
internal fun TrackArtThumb(
    track: AudioTrack?,
    sizeDp: Int,
    loadTrackArt: (AudioTrack) -> ImageBitmap?,
    cornerDp: Int = 10,
) {
    val theme = VelaTheme.spec
    val shape = RoundedCornerShape(cornerDp.dp)
    val art by produceState<ImageBitmap?>(initialValue = null, key1 = track?.id) {
        value = track?.let { withContext(Dispatchers.IO) { loadTrackArt(it) } }
    }
    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(shape)
            .background(theme.surface.cardPlaceholder),
        contentAlignment = Alignment.Center,
    ) {
        if (art != null) {
            Image(
                bitmap = art!!,
                contentDescription = track?.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.MusicNote,
                contentDescription = null,
                tint = theme.ink.textSecondary,
                modifier = Modifier.size((sizeDp * 0.42f).dp),
            )
        }
    }
}

private const val HOLD_SEEK_INITIAL_DELAY_MS = 380L
private const val HOLD_SEEK_REPEAT_MS = 300L
