package org.medhatk.vela.ui.standby

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.medhatk.vela.R
import org.medhatk.vela.core.theme.VelaTheme
import org.medhatk.vela.core.ui.velaCardHalo
import org.medhatk.vela.core.ui.velaPressScale
import org.medhatk.vela.domain.MediaHelpers
import org.medhatk.vela.domain.NowPlayingState
import org.medhatk.vela.ui.media.TrackArtThumb

@Composable
internal fun StandbyMusicCard(
    nowPlaying: NowPlayingState,
    lowPowerMode: Boolean,
    wideLayout: Boolean,
    callbacks: StandbyCallbacks,
    modifier: Modifier = Modifier,
) {
    val track = nowPlaying.currentTrack ?: return
    val theme = VelaTheme.spec
    val shape = RoundedCornerShape(22.dp)
    val panelBg = if (lowPowerMode) Color(0xFF0A0A0D) else theme.surface.panelDeep.copy(alpha = 0.82f)
    val primaryInk = if (lowPowerMode) Color.White.copy(alpha = 0.72f) else theme.ink.textPrimary
    val secondaryInk = if (lowPowerMode) Color.White.copy(alpha = 0.44f) else theme.ink.textSecondary
    val subtitle = listOf(track.artist, track.album).filter { it.isNotBlank() }.joinToString(" · ")

    Column(
        modifier = modifier
            .widthIn(max = if (wideLayout) 390.dp else 440.dp)
            .fillMaxWidth()
            .then(if (!lowPowerMode) Modifier.velaCardHalo(focused = true, cornerRadius = 22.dp) else Modifier)
            .clip(shape)
            .background(panelBg)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) {}
            .padding(horizontal = 20.dp, vertical = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        StandbyTrackHeader(
            track = track,
            subtitle = subtitle,
            wideLayout = wideLayout,
            lowPowerMode = lowPowerMode,
            primaryInk = primaryInk,
            secondaryInk = secondaryInk,
            callbacks = callbacks,
        )
        if (nowPlaying.durationMs > 0L) {
            StandbyMusicProgress(
                nowPlaying = nowPlaying,
                lowPowerMode = lowPowerMode,
                secondaryInk = secondaryInk,
                onSeekTo = callbacks.onSeekTo,
            )
        }
        StandbyTransportRow(
            isPlaying = nowPlaying.isPlaying,
            lowPowerMode = lowPowerMode,
            callbacks = callbacks,
        )
    }
}

@Suppress("LongParameterList")
@Composable
private fun StandbyTrackHeader(
    track: org.medhatk.vela.domain.AudioTrack,
    subtitle: String,
    wideLayout: Boolean,
    lowPowerMode: Boolean,
    primaryInk: Color,
    secondaryInk: Color,
    callbacks: StandbyCallbacks,
) {
    if (wideLayout) {
        StandbyWideTrackHeader(track, subtitle, 116, lowPowerMode, primaryInk, secondaryInk, callbacks)
    } else {
        StandbyCompactTrackHeader(track, subtitle, 72, lowPowerMode, primaryInk, secondaryInk, callbacks)
    }
}

@Suppress("LongParameterList")
@Composable
private fun StandbyWideTrackHeader(
    track: org.medhatk.vela.domain.AudioTrack,
    subtitle: String,
    artSize: Int,
    lowPowerMode: Boolean,
    primaryInk: Color,
    secondaryInk: Color,
    callbacks: StandbyCallbacks,
) {
    val artInteraction = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .velaPressScale(artInteraction)
            .graphicsLayer { alpha = if (lowPowerMode) 0.68f else 1f }
            .clickable(interactionSource = artInteraction, indication = null, onClick = callbacks.onOpenMusic),
    ) {
        TrackArtThumb(track = track, sizeDp = artSize, cornerDp = 18, loadTrackArt = callbacks.loadTrackArt)
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = track.title,
            color = primaryInk,
            style = VelaTheme.typography.titleLarge,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
        if (subtitle.isNotBlank()) {
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = subtitle,
                color = secondaryInk,
                style = VelaTheme.typography.label,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Suppress("LongParameterList")
@Composable
private fun StandbyCompactTrackHeader(
    track: org.medhatk.vela.domain.AudioTrack,
    subtitle: String,
    artSize: Int,
    lowPowerMode: Boolean,
    primaryInk: Color,
    secondaryInk: Color,
    callbacks: StandbyCallbacks,
) {
    val artInteraction = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            modifier = Modifier
                .velaPressScale(artInteraction)
                .graphicsLayer { alpha = if (lowPowerMode) 0.68f else 1f }
                .clickable(interactionSource = artInteraction, indication = null, onClick = callbacks.onOpenMusic),
        ) {
            TrackArtThumb(track = track, sizeDp = artSize, cornerDp = 14, loadTrackArt = callbacks.loadTrackArt)
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = track.title,
                color = primaryInk,
                style = VelaTheme.typography.titleMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle.isNotBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    color = secondaryInk,
                    style = VelaTheme.typography.label,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun StandbyMusicProgress(
    nowPlaying: NowPlayingState,
    lowPowerMode: Boolean,
    secondaryInk: Color,
    onSeekTo: (Long) -> Unit,
) {
    val theme = VelaTheme.spec
    val duration = nowPlaying.durationMs.coerceAtLeast(1L)
    val progress = (nowPlaying.positionMs.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
    val accent = if (lowPowerMode) Color.White.copy(alpha = 0.50f) else theme.ink.accent

    Column(modifier = Modifier.fillMaxWidth()) {
        Slider(
            value = progress,
            onValueChange = { frac -> onSeekTo((frac * duration).toLong()) },
            colors = SliderDefaults.colors(
                thumbColor = accent,
                activeTrackColor = accent,
                inactiveTrackColor = if (lowPowerMode) Color.White.copy(alpha = 0.14f) else theme.surface.panel,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(24.dp),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = MediaHelpers.formatDuration(nowPlaying.positionMs),
                color = secondaryInk,
                style = VelaTheme.typography.badge.copy(fontFeatureSettings = "tnum"),
            )
            Text(
                text = MediaHelpers.formatDuration(duration),
                color = secondaryInk,
                style = VelaTheme.typography.badge.copy(fontFeatureSettings = "tnum"),
            )
        }
    }
}

@Composable
private fun StandbyTransportRow(
    isPlaying: Boolean,
    lowPowerMode: Boolean,
    callbacks: StandbyCallbacks,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StandbyTransportIconButton(
            icon = Icons.Rounded.SkipPrevious,
            contentDescription = stringResource(R.string.media_prev),
            size = 46.dp,
            primary = false,
            lowPowerMode = lowPowerMode,
            onClick = callbacks.onSkipPrevious,
        )
        StandbyTransportIconButton(
            icon = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
            contentDescription = stringResource(if (isPlaying) R.string.media_pause else R.string.media_play),
            size = 56.dp,
            primary = true,
            lowPowerMode = lowPowerMode,
            onClick = callbacks.onTogglePlayPause,
        )
        StandbyTransportIconButton(
            icon = Icons.Rounded.SkipNext,
            contentDescription = stringResource(R.string.media_next),
            size = 46.dp,
            primary = false,
            lowPowerMode = lowPowerMode,
            onClick = callbacks.onSkipNext,
        )
    }
}

@Suppress("LongParameterList")
@Composable
private fun StandbyTransportIconButton(
    icon: ImageVector,
    contentDescription: String,
    size: Dp,
    primary: Boolean,
    lowPowerMode: Boolean,
    onClick: () -> Unit,
) {
    val theme = VelaTheme.spec
    val interaction = remember { MutableInteractionSource() }
    val bg = when {
        lowPowerMode && primary -> Color.White.copy(alpha = 0.16f)
        lowPowerMode -> Color.White.copy(alpha = 0.08f)
        primary -> theme.ink.accent.copy(alpha = 0.28f)
        else -> theme.surface.panel.copy(alpha = 0.72f)
    }
    val tint = if (lowPowerMode) Color.White.copy(alpha = 0.72f) else theme.ink.textPrimary

    Box(
        modifier = Modifier
            .size(size)
            .velaPressScale(interaction)
            .clip(CircleShape)
            .background(bg)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(if (primary) 28.dp else 22.dp),
        )
    }
}
