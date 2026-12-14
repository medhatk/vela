package org.medhatk.vela.ui.media

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.medhatk.vela.R
import org.medhatk.vela.core.theme.VelaTheme
import org.medhatk.vela.domain.MediaHelpers
import org.medhatk.vela.domain.VideoItem
import org.medhatk.vela.domain.VideoProgress

@Composable
internal fun VideosSectionView(
    videos: List<VideoItem>,
    progressByUri: Map<String, VideoProgress>,
    loadThumb: (String) -> ImageBitmap?,
    onOpenVideo: (VideoItem) -> Unit,
) {
    if (videos.isEmpty()) {
        MediaEmptyMessage(text = stringResource(R.string.media_videos_empty))
        return
    }
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val columns = if (maxWidth > maxHeight) 3 else 2
        LazyVerticalGrid(
            columns = GridCells.Fixed(columns),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(videos, key = { it.id }) { video ->
                VideoGridTile(
                    video = video,
                    resumeMs = progressByUri[video.contentUri]?.positionMs ?: 0L,
                    loadThumb = loadThumb,
                    onClick = { onOpenVideo(video) },
                )
            }
        }
    }
}

@Composable
private fun VideoGridTile(
    video: VideoItem,
    resumeMs: Long,
    loadThumb: (String) -> ImageBitmap?,
    onClick: () -> Unit,
) {
    val theme = VelaTheme.spec
    val shape = RoundedCornerShape(12.dp)
    val thumb by produceState<ImageBitmap?>(initialValue = null, key1 = video.contentUri) {
        value = withContext(Dispatchers.IO) { loadThumb(video.contentUri) }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(theme.surface.panel)
            .border(1.dp, theme.surface.border, shape)
            .clickable(onClick = onClick),
    ) {
        VideoThumbnailBox(video = video, resumeMs = resumeMs, thumb = thumb)
        Text(
            text = video.displayName,
            color = theme.ink.textPrimary,
            style = VelaTheme.typography.label,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
        )
    }
}

@Composable
private fun VideoThumbnailBox(
    video: VideoItem,
    resumeMs: Long,
    thumb: ImageBitmap?,
) {
    val theme = VelaTheme.spec
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(16f / 9f)
            .background(theme.surface.cardPlaceholder),
    ) {
        thumb?.let { bmp ->
            Image(
                bitmap = bmp,
                contentDescription = video.displayName,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
        Text(
            text = MediaHelpers.formatDuration(video.durationMs),
            color = Color.White,
            style = VelaTheme.typography.badge,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(6.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(Color.Black.copy(alpha = 0.72f))
                .padding(horizontal = 6.dp, vertical = 2.dp),
        )
        if (resumeMs > 0L) {
            Text(
                text = stringResource(R.string.media_video_resume_badge, MediaHelpers.formatDuration(resumeMs)),
                color = theme.ink.pillInk,
                style = VelaTheme.typography.badge,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(6.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(theme.ink.pillFill)
                    .padding(horizontal = 6.dp, vertical = 2.dp),
            )
        }
    }
}
