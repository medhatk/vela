package org.medhatk.vela.ui.home

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.medhatk.vela.R
import org.medhatk.vela.core.theme.VelaTheme
import org.medhatk.vela.core.ui.VelaActionGlyph
import org.medhatk.vela.core.ui.VelaGlyphBadge
import org.medhatk.vela.domain.HomeRowCard
import org.medhatk.vela.domain.LaunchItem

@Composable
internal fun LibraryGridPreview(
    cards: List<HomeRowCard>,
    selectedIndex: Int,
    callbacks: HomeCallbacks,
) {
    val appCards = cards.filterIsInstance<HomeRowCard.AppCard>()
    val gridState = rememberLazyGridState()
    val reduceMotion = VelaTheme.reduceMotion

    LaunchedEffect(selectedIndex, appCards.size) {
        if (appCards.isNotEmpty()) {
            val target = selectedIndex.coerceIn(0, appCards.lastIndex)
            if (reduceMotion) gridState.scrollToItem(target) else gridState.animateScrollToItem(target)
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val columns = if (maxWidth > maxHeight) 4 else 3
        LazyVerticalGrid(
            state = gridState,
            columns = GridCells.Fixed(columns),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            itemsIndexed(items = appCards, key = { _, card -> card.cardKey }) { index, card ->
                val focused = index == selectedIndex
                LibraryTile(
                    card = card,
                    focused = focused,
                    loadIcon = callbacks.loadIcon,
                    onTap = {
                        if (focused) callbacks.onActivateCard(card) else callbacks.onSelectIndex(index)
                    },
                    onLongPress = {
                        callbacks.onSelectIndex(index)
                        callbacks.onOpenOptions()
                    },
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LibraryTile(
    card: HomeRowCard.AppCard,
    focused: Boolean,
    loadIcon: (LaunchItem) -> ImageBitmap?,
    onTap: () -> Unit,
    onLongPress: () -> Unit,
) {
    val theme = VelaTheme.spec
    val shape = RoundedCornerShape(12.dp)
    val iconBitmap by produceState<ImageBitmap?>(initialValue = null, key1 = card.item.key) {
        value = withContext(Dispatchers.IO) { loadIcon(card.item) }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1.35f)
            .clip(shape)
            .background(if (focused) theme.ink.selectionFill else theme.surface.panel)
            .border(
                width = if (focused) 2.dp else 1.dp,
                color = if (focused) theme.ink.selectionEdge else theme.surface.border,
                shape = shape,
            )
            .combinedClickable(onClick = onTap, onLongClick = onLongPress)
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        if (iconBitmap != null) {
            Image(
                bitmap = iconBitmap!!,
                contentDescription = stringResource(R.string.home_app_icon_cd, card.item.label),
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(9.dp)),
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = card.item.label,
            color = if (focused) theme.ink.selectionInk else theme.ink.textPrimary,
            style = VelaTheme.typography.label,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
internal fun MediaHubPreview() {
    val theme = VelaTheme.spec
    val items = listOf(
        stringResource(R.string.media_music),
        stringResource(R.string.media_pictures),
        stringResource(R.string.media_videos),
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items.forEach { title ->
                val shape = RoundedCornerShape(14.dp)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .height(110.dp)
                        .clip(shape)
                        .background(theme.surface.panel)
                        .border(1.dp, theme.surface.border, shape)
                        .padding(14.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    VelaGlyphBadge(glyph = VelaActionGlyph.VELA_MARK, size = 28.dp)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = title,
                        color = theme.ink.textPrimary,
                        style = VelaTheme.typography.titleMedium,
                    )
                }
            }
        }
        Text(
            text = stringResource(R.string.media_coming_soon),
            color = theme.ink.textSecondary,
            style = VelaTheme.typography.body,
        )
    }
}
