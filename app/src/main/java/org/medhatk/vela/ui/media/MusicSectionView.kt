package org.medhatk.vela.ui.media

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.medhatk.vela.R
import org.medhatk.vela.core.theme.VelaTheme
import org.medhatk.vela.core.ui.velaPressScale
import org.medhatk.vela.domain.AudioAlbum
import org.medhatk.vela.domain.AudioTrack
import org.medhatk.vela.domain.MediaHelpers
import org.medhatk.vela.domain.NowPlayingState

@Composable
internal fun MusicSectionView(
    state: MediaHubUiState,
    artCallbacks: MediaArtCallbacks,
    onIntent: (MediaHubIntent) -> Unit,
) {
    val activeAlbum = state.selectedAlbumId?.let { id -> state.albums.firstOrNull { it.albumId == id } }

    Column(modifier = Modifier.fillMaxSize()) {
        MusicSubTabBar(
            subTab = state.musicSubTab,
            activeAlbum = activeAlbum,
            onSelectSubTab = { onIntent(MediaHubIntent.SelectMusicSubTab(it)) },
            onBackFromAlbum = { onIntent(MediaHubIntent.SelectAlbum(null)) },
        )
        Box(modifier = Modifier.weight(1f)) {
            MusicLibraryBody(
                state = state,
                activeAlbum = activeAlbum,
                loadTrackArt = artCallbacks.loadTrackArt,
                onIntent = onIntent,
            )
        }
        state.nowPlaying.currentTrack?.let {
            NowPlayingDeck(
                nowPlaying = state.nowPlaying,
                loadTrackArt = artCallbacks.loadTrackArt,
                onIntent = onIntent,
            )
        }
    }
}

@Composable
private fun MusicSubTabBar(
    subTab: MusicSubTab,
    activeAlbum: AudioAlbum?,
    onSelectSubTab: (MusicSubTab) -> Unit,
    onBackFromAlbum: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (activeAlbum != null) {
            SectionChip(
                label = stringResource(R.string.media_back_albums),
                selected = false,
                onClick = onBackFromAlbum,
            )
            Text(
                text = activeAlbum.name,
                color = VelaTheme.spec.ink.textPrimary,
                style = VelaTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        } else {
            SectionChip(
                label = stringResource(R.string.media_music_tracks),
                selected = subTab == MusicSubTab.TRACKS,
                onClick = { onSelectSubTab(MusicSubTab.TRACKS) },
            )
            SectionChip(
                label = stringResource(R.string.media_music_albums),
                selected = subTab == MusicSubTab.ALBUMS,
                onClick = { onSelectSubTab(MusicSubTab.ALBUMS) },
            )
        }
    }
}

@Composable
private fun MusicLibraryBody(
    state: MediaHubUiState,
    activeAlbum: AudioAlbum?,
    loadTrackArt: (AudioTrack) -> ImageBitmap?,
    onIntent: (MediaHubIntent) -> Unit,
) {
    if (state.tracks.isEmpty()) {
        MediaEmptyMessage(text = stringResource(R.string.media_music_empty))
        return
    }
    if (state.musicSubTab == MusicSubTab.ALBUMS && activeAlbum == null) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            itemsIndexed(state.albums, key = { _, album -> album.albumId }) { _, album ->
                AlbumRow(
                    album = album,
                    loadTrackArt = loadTrackArt,
                    onClick = { onIntent(MediaHubIntent.SelectAlbum(album.albumId)) },
                )
            }
        }
        return
    }
    val visibleTracks = activeAlbum?.tracks ?: state.tracks
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        itemsIndexed(visibleTracks, key = { _, track -> track.id }) { index, track ->
            TrackRow(
                track = track,
                isCurrent = state.nowPlaying.currentTrack?.id == track.id,
                loadTrackArt = loadTrackArt,
                onClick = { onIntent(MediaHubIntent.PlayTracks(visibleTracks, index)) },
            )
        }
    }
}

@Composable
private fun AlbumRow(
    album: AudioAlbum,
    loadTrackArt: (AudioTrack) -> ImageBitmap?,
    onClick: () -> Unit,
) {
    val theme = VelaTheme.spec
    val shape = RoundedCornerShape(12.dp)
    val sampleTrack = album.tracks.firstOrNull()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(theme.surface.panel)
            .border(1.dp, theme.surface.border, shape)
            .clickable(onClick = onClick)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TrackArtThumb(track = sampleTrack, sizeDp = 44, loadTrackArt = loadTrackArt)
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = album.name,
                color = theme.ink.textPrimary,
                style = VelaTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "${album.artist} · ${album.trackCount}",
                color = theme.ink.textSecondary,
                style = VelaTheme.typography.label,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun TrackRow(
    track: AudioTrack,
    isCurrent: Boolean,
    loadTrackArt: (AudioTrack) -> ImageBitmap?,
    onClick: () -> Unit,
) {
    val theme = VelaTheme.spec
    val shape = RoundedCornerShape(11.dp)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (isCurrent) theme.ink.selectionFill else theme.surface.panel)
            .border(1.dp, if (isCurrent) theme.ink.selectionEdge else theme.surface.border, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TrackArtThumb(track = track, sizeDp = 38, loadTrackArt = loadTrackArt)
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = track.title,
                color = if (isCurrent) theme.ink.selectionInk else theme.ink.textPrimary,
                style = VelaTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "${track.artist} · ${track.album}",
                color = theme.ink.textSecondary,
                style = VelaTheme.typography.label,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(
            text = MediaHelpers.formatDuration(track.durationMs),
            color = theme.ink.textSecondary,
            style = VelaTheme.typography.label,
        )
    }
}

@Composable
private fun NowPlayingDeck(
    nowPlaying: NowPlayingState,
    loadTrackArt: (AudioTrack) -> ImageBitmap?,
    onIntent: (MediaHubIntent) -> Unit,
) {
    val track = nowPlaying.currentTrack ?: return
    val theme = VelaTheme.spec
    val shape = RoundedCornerShape(14.dp)
    val duration = nowPlaying.durationMs.coerceAtLeast(1L)
    val progress = (nowPlaying.positionMs.toFloat() / duration.toFloat()).coerceIn(0f, 1f)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clip(shape)
            .background(theme.surface.panelDeep.copy(alpha = 0.92f))
            .border(1.dp, theme.surface.borderHighlight, shape)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TrackArtThumb(track = track, sizeDp = 46, loadTrackArt = loadTrackArt)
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
            val timeText = "${MediaHelpers.formatDuration(nowPlaying.positionMs)} / " +
                MediaHelpers.formatDuration(duration)
            Text(
                text = timeText,
                color = theme.ink.textSecondary,
                style = VelaTheme.typography.badge,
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
            modifier = Modifier.height(22.dp),
        )
        NowPlayingTransportRow(nowPlaying = nowPlaying, onIntent = onIntent)
    }
}

@Composable
private fun NowPlayingTransportRow(
    nowPlaying: NowPlayingState,
    onIntent: (MediaHubIntent) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TransportButton(
            label = stringResource(R.string.media_shuffle),
            active = nowPlaying.shuffleEnabled,
            onClick = { onIntent(MediaHubIntent.ToggleShuffle) },
        )
        TransportButton(label = "⏮", onClick = { onIntent(MediaHubIntent.SkipPrevious) })
        HoldSeekButton(label = "-10s", onStep = { onIntent(MediaHubIntent.SeekMusicBy(-MediaHelpers.SEEK_STEP_MS)) })
        TransportButton(
            label = if (nowPlaying.isPlaying) "⏸" else "▶",
            active = true,
            onClick = { onIntent(MediaHubIntent.TogglePlayPause) },
        )
        HoldSeekButton(label = "+10s", onStep = { onIntent(MediaHubIntent.SeekMusicBy(MediaHelpers.SEEK_STEP_MS)) })
        TransportButton(label = "⏭", onClick = { onIntent(MediaHubIntent.SkipNext) })
    }
}

@Composable
private fun HoldSeekButton(
    label: String,
    onStep: () -> Unit,
) {
    val theme = VelaTheme.spec
    val scope = rememberCoroutineScope()
    val shape = RoundedCornerShape(8.dp)

    Text(
        text = label,
        color = theme.ink.textPrimary,
        style = VelaTheme.typography.label,
        modifier = Modifier
            .clip(shape)
            .background(theme.surface.panel)
            .border(1.dp, theme.surface.border, shape)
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
            .padding(horizontal = 10.dp, vertical = 6.dp),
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
    val interaction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    Box(
        modifier = Modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 44.dp)
            .velaPressScale(interaction)
            .clip(shape)
            .background(if (active) theme.ink.pillFill else theme.surface.panel)
            .border(1.dp, if (active) theme.ink.selectionEdge else theme.surface.border, shape)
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
private fun TrackArtThumb(
    track: AudioTrack?,
    sizeDp: Int,
    loadTrackArt: (AudioTrack) -> ImageBitmap?,
) {
    val theme = VelaTheme.spec
    val shape = RoundedCornerShape(8.dp)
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
            Text(text = "♪", color = theme.ink.textSecondary, style = VelaTheme.typography.titleMedium)
        }
    }
}

private const val HOLD_SEEK_INITIAL_DELAY_MS = 380L
private const val HOLD_SEEK_REPEAT_MS = 300L
