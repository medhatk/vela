package org.medhatk.vela.ui.media

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.medhatk.vela.R
import org.medhatk.vela.core.theme.VelaTheme
import org.medhatk.vela.domain.PictureItem

@Composable
internal fun PicturesSectionView(
    pictures: List<PictureItem>,
    launcherWallpaperUri: String?,
    loadThumb: (String) -> ImageBitmap?,
    onOpenPicture: (Int) -> Unit,
) {
    if (pictures.isEmpty()) {
        MediaEmptyMessage(text = stringResource(R.string.media_pictures_empty))
        return
    }
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val columns = if (maxWidth > maxHeight) 4 else 3
        LazyVerticalGrid(
            columns = GridCells.Fixed(columns),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            itemsIndexed(pictures, key = { _, item -> item.id }) { index, picture ->
                PictureGridTile(
                    picture = picture,
                    isWallpaper = picture.contentUri == launcherWallpaperUri,
                    loadThumb = loadThumb,
                    onClick = { onOpenPicture(index) },
                )
            }
        }
    }
}

@Composable
private fun PictureGridTile(
    picture: PictureItem,
    isWallpaper: Boolean,
    loadThumb: (String) -> ImageBitmap?,
    onClick: () -> Unit,
) {
    val theme = VelaTheme.spec
    val shape = RoundedCornerShape(10.dp)
    val thumb by produceState<ImageBitmap?>(initialValue = null, key1 = picture.contentUri) {
        value = withContext(Dispatchers.IO) { loadThumb(picture.contentUri) }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1.25f)
            .clip(shape)
            .background(theme.surface.cardPlaceholder)
            .border(1.dp, if (isWallpaper) theme.ink.accent else theme.surface.border, shape)
            .clickable(onClick = onClick),
    ) {
        thumb?.let { bmp ->
            Image(
                bitmap = bmp,
                contentDescription = picture.displayName,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
        if (isWallpaper) {
            Text(
                text = stringResource(R.string.media_wallpaper_badge),
                color = theme.ink.pillInk,
                style = VelaTheme.typography.badge,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(theme.ink.pillFill)
                    .padding(horizontal = 6.dp, vertical = 2.dp),
            )
        }
    }
}

@Composable
internal fun PictureViewerOverlay(
    pictures: List<PictureItem>,
    activeIndex: Int,
    launcherWallpaperUri: String?,
    loadFullPicture: (String) -> ImageBitmap?,
    onIntent: (MediaHubIntent) -> Unit,
) {
    val picture = pictures.getOrNull(activeIndex) ?: return
    val isCurrentWallpaper = picture.contentUri == launcherWallpaperUri
    var dragAccum by remember { mutableFloatStateOf(0f) }
    val bitmap by produceState<ImageBitmap?>(initialValue = null, key1 = picture.contentUri) {
        value = withContext(Dispatchers.IO) { loadFullPicture(picture.contentUri) }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.94f))
            .pointerInput(activeIndex) {
                detectHorizontalDragGestures(
                    onDragStart = { dragAccum = 0f },
                    onHorizontalDrag = { _, delta -> dragAccum += delta },
                    onDragEnd = {
                        if (dragAccum > PICTURE_SWIPE_PX) onIntent(MediaHubIntent.StepPicture(-1))
                        else if (dragAccum < -PICTURE_SWIPE_PX) onIntent(MediaHubIntent.StepPicture(1))
                        dragAccum = 0f
                    },
                )
            },
    ) {
        bitmap?.let { img ->
            Image(
                bitmap = img,
                contentDescription = picture.displayName,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(vertical = 56.dp),
            )
        }
        PictureViewerTopBar(
            picture = picture,
            counterText = "${activeIndex + 1} / ${pictures.size}",
            onClose = { onIntent(MediaHubIntent.ClosePicture) },
            modifier = Modifier.align(Alignment.TopCenter),
        )
        PictureViewerBottomBar(
            canPrev = activeIndex > 0,
            canNext = activeIndex < pictures.lastIndex,
            isWallpaper = isCurrentWallpaper,
            onPrev = { onIntent(MediaHubIntent.StepPicture(-1)) },
            onNext = { onIntent(MediaHubIntent.StepPicture(1)) },
            onToggleWallpaper = {
                val nextUri = if (isCurrentWallpaper) null else picture.contentUri
                onIntent(MediaHubIntent.SetLauncherWallpaper(nextUri))
            },
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}

@Composable
private fun PictureViewerTopBar(
    picture: PictureItem,
    counterText: String,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val theme = VelaTheme.spec
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(Color.Black.copy(alpha = 0.65f))
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = picture.displayName,
                color = theme.ink.textPrimary,
                style = VelaTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(text = counterText, color = theme.ink.textSecondary, style = VelaTheme.typography.label)
        }
        TransportButton(label = stringResource(R.string.media_close), onClick = onClose)
    }
}

@Suppress("LongParameterList")
@Composable
private fun PictureViewerBottomBar(
    canPrev: Boolean,
    canNext: Boolean,
    isWallpaper: Boolean,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onToggleWallpaper: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(Color.Black.copy(alpha = 0.65f))
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TransportButton(label = "◀", active = canPrev, onClick = onPrev)
        TransportButton(
            label = stringResource(
                if (isWallpaper) R.string.media_clear_wallpaper else R.string.media_set_wallpaper,
            ),
            active = true,
            onClick = onToggleWallpaper,
        )
        TransportButton(label = "▶", active = canNext, onClick = onNext)
    }
}

private const val PICTURE_SWIPE_PX = 80f
