package org.medhatk.vela.ui.media

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.medhatk.vela.R
import org.medhatk.vela.core.theme.VelaTheme
import org.medhatk.vela.core.ui.velaCardHalo
import org.medhatk.vela.domain.AudioAlbum
import org.medhatk.vela.domain.AudioFolder
import org.medhatk.vela.domain.AudioTrack
import org.medhatk.vela.domain.MediaHelpers

private val SPLIT_PANE_MIN_WIDTH = 640.dp

@Composable
internal fun MusicSectionView(
    state: MediaHubUiState,
    artCallbacks: MediaArtCallbacks,
    onIntent: (MediaHubIntent) -> Unit,
) {
    val activeAlbum = state.selectedAlbumId?.let { id -> state.albums.firstOrNull { it.albumId == id } }
    val activeFolder = state.selectedFolderKey?.let { key -> state.folders.firstOrNull { it.folderKey == key } }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isSplitPane = maxWidth >= SPLIT_PANE_MIN_WIDTH
        if (isSplitPane) {
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                MusicBrowserPane(
                    state = state,
                    activeAlbum = activeAlbum,
                    activeFolder = activeFolder,
                    loadTrackArt = artCallbacks.loadTrackArt,
                    onIntent = onIntent,
                    modifier = Modifier.weight(1.3f).fillMaxHeight(),
                )
                MusicNowPlayingPanel(
                    nowPlaying = state.nowPlaying,
                    hasTracks = state.tracks.isNotEmpty(),
                    onPlayFirst = {
                        if (state.tracks.isNotEmpty()) onIntent(MediaHubIntent.PlayTracks(state.tracks, 0))
                    },
                    loadTrackArt = artCallbacks.loadTrackArt,
                    onIntent = onIntent,
                    modifier = Modifier.weight(0.92f),
                )
            }
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                MusicBrowserPane(
                    state = state,
                    activeAlbum = activeAlbum,
                    activeFolder = activeFolder,
                    loadTrackArt = artCallbacks.loadTrackArt,
                    onIntent = onIntent,
                    modifier = Modifier.weight(1f),
                )
                state.nowPlaying.currentTrack?.let {
                    MusicCompactNowPlayingBar(
                        nowPlaying = state.nowPlaying,
                        loadTrackArt = artCallbacks.loadTrackArt,
                        onIntent = onIntent,
                    )
                }
            }
        }
    }
}

@Suppress("LongParameterList")
@Composable
private fun MusicBrowserPane(
    state: MediaHubUiState,
    activeAlbum: AudioAlbum?,
    activeFolder: AudioFolder?,
    loadTrackArt: (AudioTrack) -> ImageBitmap?,
    onIntent: (MediaHubIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        MusicSubTabBar(
            subTab = state.musicSubTab,
            activeAlbum = activeAlbum,
            activeFolder = activeFolder,
            onSelectSubTab = { onIntent(MediaHubIntent.SelectMusicSubTab(it)) },
            onBackFromAlbum = { onIntent(MediaHubIntent.SelectAlbum(null)) },
            onBackFromFolder = { onIntent(MediaHubIntent.SelectFolder(null)) },
        )
        Box(modifier = Modifier.weight(1f)) {
            MusicLibraryBody(
                state = state,
                activeAlbum = activeAlbum,
                activeFolder = activeFolder,
                loadTrackArt = loadTrackArt,
                onIntent = onIntent,
            )
        }
    }
}

@Suppress("LongParameterList")
@Composable
private fun MusicSubTabBar(
    subTab: MusicSubTab,
    activeAlbum: AudioAlbum?,
    activeFolder: AudioFolder?,
    onSelectSubTab: (MusicSubTab) -> Unit,
    onBackFromAlbum: () -> Unit,
    onBackFromFolder: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        when {
            activeAlbum != null -> {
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
            }

            activeFolder != null -> {
                SectionChip(
                    label = stringResource(R.string.media_back_folders),
                    selected = false,
                    onClick = onBackFromFolder,
                )
                Text(
                    text = activeFolder.name,
                    color = VelaTheme.spec.ink.textPrimary,
                    style = VelaTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            else -> {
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
                SectionChip(
                    label = stringResource(R.string.media_music_folders),
                    selected = subTab == MusicSubTab.FOLDERS,
                    onClick = { onSelectSubTab(MusicSubTab.FOLDERS) },
                )
            }
        }
    }
}

@Composable
private fun MusicLibraryBody(
    state: MediaHubUiState,
    activeAlbum: AudioAlbum?,
    activeFolder: AudioFolder?,
    loadTrackArt: (AudioTrack) -> ImageBitmap?,
    onIntent: (MediaHubIntent) -> Unit,
) {
    when {
        state.tracks.isEmpty() -> MediaEmptyMessage(text = stringResource(R.string.media_music_empty))
        state.musicSubTab == MusicSubTab.ALBUMS && activeAlbum == null -> AlbumsList(
            albums = state.albums,
            loadTrackArt = loadTrackArt,
            onSelectAlbum = { onIntent(MediaHubIntent.SelectAlbum(it)) },
        )

        state.musicSubTab == MusicSubTab.FOLDERS && activeFolder == null -> FoldersList(
            folders = state.folders,
            onSelectFolder = { onIntent(MediaHubIntent.SelectFolder(it)) },
        )

        else -> {
            val visibleTracks = activeAlbum?.tracks ?: activeFolder?.tracks ?: state.tracks
            TracksList(
                tracks = visibleTracks,
                currentTrackId = state.nowPlaying.currentTrack?.id,
                loadTrackArt = loadTrackArt,
                onPlayAt = { index -> onIntent(MediaHubIntent.PlayTracks(visibleTracks, index)) },
            )
        }
    }
}

@Composable
private fun AlbumsList(
    albums: List<AudioAlbum>,
    loadTrackArt: (AudioTrack) -> ImageBitmap?,
    onSelectAlbum: (Long) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        itemsIndexed(albums, key = { _, album -> album.albumId }) { _, album ->
            AlbumRow(album = album, loadTrackArt = loadTrackArt, onClick = { onSelectAlbum(album.albumId) })
        }
    }
}

@Composable
private fun FoldersList(
    folders: List<AudioFolder>,
    onSelectFolder: (String) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        itemsIndexed(folders, key = { _, folder -> folder.folderKey }) { _, folder ->
            FolderRow(folder = folder, onClick = { onSelectFolder(folder.folderKey) })
        }
    }
}

@Composable
private fun TracksList(
    tracks: List<AudioTrack>,
    currentTrackId: Long?,
    loadTrackArt: (AudioTrack) -> ImageBitmap?,
    onPlayAt: (Int) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        itemsIndexed(tracks, key = { _, track -> track.id }) { index, track ->
            TrackRow(
                track = track,
                isCurrent = currentTrackId == track.id,
                loadTrackArt = loadTrackArt,
                onClick = { onPlayAt(index) },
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
    val shape = RoundedCornerShape(14.dp)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(theme.surface.panel.copy(alpha = 0.68f))
            .clickable(onClick = onClick)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TrackArtThumb(track = album.tracks.firstOrNull(), sizeDp = 44, loadTrackArt = loadTrackArt)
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
private fun FolderRow(
    folder: AudioFolder,
    onClick: () -> Unit,
) {
    val theme = VelaTheme.spec
    val shape = RoundedCornerShape(14.dp)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(theme.surface.panel.copy(alpha = 0.68f))
            .clickable(onClick = onClick)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(theme.ink.accent.copy(alpha = if (theme.isDark) 0.18f else 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.Folder,
                contentDescription = null,
                tint = theme.ink.accent,
                modifier = Modifier.size(22.dp),
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = folder.name,
                color = theme.ink.textPrimary,
                style = VelaTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "${folder.pathDisplay} · ${folder.trackCount}",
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
    val shape = RoundedCornerShape(13.dp)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .velaCardHalo(focused = isCurrent, cornerRadius = 13.dp)
            .clip(shape)
            .background(
                if (isCurrent) {
                    theme.ink.accent.copy(alpha = if (theme.isDark) 0.22f else 0.16f)
                } else {
                    theme.surface.panel.copy(alpha = 0.64f)
                },
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TrackArtThumb(track = track, sizeDp = 40, loadTrackArt = loadTrackArt)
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
            style = VelaTheme.typography.label.copy(fontFeatureSettings = "tnum"),
        )
    }
}
