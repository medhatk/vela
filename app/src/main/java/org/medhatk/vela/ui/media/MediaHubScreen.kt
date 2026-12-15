package org.medhatk.vela.ui.media

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import org.medhatk.vela.R
import org.medhatk.vela.core.theme.VelaTheme
import org.medhatk.vela.core.ui.velaPressScale
import org.medhatk.vela.domain.MediaSection

@Composable
internal fun MediaHubScreen(
    state: MediaHubUiState,
    artCallbacks: MediaArtCallbacks,
    onIntent: (MediaHubIntent) -> Unit,
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val compact = maxHeight < 380.dp
        Column(modifier = Modifier.fillMaxSize()) {
            MediaSectionBar(
                selected = state.selectedSection,
                compact = compact,
                onSelect = { onIntent(MediaHubIntent.SelectSection(it)) },
            )
            val granted = state.permissions.isGranted(state.selectedSection)
            Box(modifier = Modifier.weight(1f)) {
                when {
                    !granted -> MediaPermissionCard(
                        section = state.selectedSection,
                        onRequest = { onIntent(MediaHubIntent.RequestPermission(state.selectedSection)) },
                    )

                    state.isLoading -> Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = VelaTheme.spec.ink.accent)
                    }

                    state.selectedSection == MediaSection.MUSIC -> MusicSectionView(
                        state = state,
                        artCallbacks = artCallbacks,
                        onIntent = onIntent,
                    )

                    state.selectedSection == MediaSection.PICTURES -> PicturesSectionView(
                        pictures = state.pictures,
                        launcherWallpaperUri = state.launcherWallpaperUri,
                        loadThumb = artCallbacks.loadPictureThumb,
                        onOpenPicture = { onIntent(MediaHubIntent.OpenPicture(it)) },
                    )

                    else -> VideosSectionView(
                        videos = state.videos,
                        progressByUri = state.videoProgressByUri,
                        loadThumb = artCallbacks.loadVideoThumb,
                        onOpenVideo = { onIntent(MediaHubIntent.OpenVideo(it)) },
                    )
                }
            }
        }
    }
}

@Composable
private fun MediaSectionBar(
    selected: MediaSection,
    compact: Boolean,
    onSelect: (MediaSection) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                horizontal = if (compact) 14.dp else 16.dp,
                vertical = if (compact) 4.dp else 6.dp,
            ),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        MediaSection.entries.forEach { section ->
            SectionChip(
                label = sectionTitle(section),
                selected = section == selected,
                compact = compact,
                onClick = { onSelect(section) },
            )
        }
    }
}

@Composable
private fun MediaPermissionCard(
    section: MediaSection,
    onRequest: () -> Unit,
) {
    val theme = VelaTheme.spec
    val shape = RoundedCornerShape(16.dp)

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            modifier = Modifier
                .padding(20.dp)
                .widthIn(max = 380.dp)
                .clip(shape)
                .background(theme.surface.panel.copy(alpha = 0.78f))
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(R.string.media_permission_title, sectionTitle(section)),
                color = theme.ink.textPrimary,
                style = VelaTheme.typography.titleLarge,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.media_permission_body),
                color = theme.ink.textSecondary,
                style = VelaTheme.typography.body,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(14.dp))
            TransportButton(
                label = stringResource(R.string.media_permission_grant),
                active = true,
                onClick = onRequest,
            )
        }
    }
}

@Composable
internal fun SectionChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    compact: Boolean = false,
) {
    val theme = VelaTheme.spec
    val shape = RoundedCornerShape(if (compact) 16.dp else 20.dp)
    val interaction = androidx.compose.runtime.remember {
        androidx.compose.foundation.interaction.MutableInteractionSource()
    }
    val bg = if (selected) {
        theme.ink.accent.copy(alpha = if (theme.isDark) 0.26f else 0.20f)
    } else {
        theme.ink.accent.copy(alpha = if (theme.isDark) 0.07f else 0.06f)
    }
    Box(
        modifier = Modifier
            .defaultMinSize(minWidth = if (compact) 40.dp else 48.dp, minHeight = if (compact) 34.dp else 44.dp)
            .velaPressScale(interaction)
            .clip(shape)
            .background(bg)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(
                horizontal = if (compact) 12.dp else 16.dp,
                vertical = if (compact) 6.dp else 10.dp,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = if (selected) theme.ink.textPrimary else theme.ink.textPrimary.copy(alpha = 0.76f),
            style = VelaTheme.typography.label,
        )
    }
}

@Composable
internal fun MediaEmptyMessage(text: String) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(
            text = text,
            color = VelaTheme.spec.ink.textSecondary,
            style = VelaTheme.typography.body,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(24.dp),
        )
    }
}

@Composable
private fun sectionTitle(section: MediaSection): String = when (section) {
    MediaSection.MUSIC -> stringResource(R.string.media_music)
    MediaSection.PICTURES -> stringResource(R.string.media_pictures)
    MediaSection.VIDEOS -> stringResource(R.string.media_videos)
}
