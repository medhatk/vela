package org.medhatk.vela.ui.library

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.medhatk.vela.R
import org.medhatk.vela.core.theme.VelaTheme
import org.medhatk.vela.core.ui.VelaKeyCap
import org.medhatk.vela.domain.HomeRowCard
import org.medhatk.vela.domain.LaunchItem
import org.medhatk.vela.domain.LibrarySortMode
import org.medhatk.vela.ui.home.HomeCallbacks

@Composable
internal fun LibraryScreen(
    cards: List<HomeRowCard>,
    selectedIndex: Int,
    header: LibraryHeaderState,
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

    Column(modifier = Modifier.fillMaxSize()) {
        LibraryHeaderRow(
            header = header,
            onOpenCategories = callbacks.onOpenCategories,
            onToggleSort = callbacks.onToggleLibrarySort,
        )
        if (appCards.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = stringResource(R.string.home_empty),
                    color = VelaTheme.spec.ink.textSecondary,
                    style = VelaTheme.typography.body,
                )
            }
        } else {
            BoxWithConstraints(modifier = Modifier.weight(1f)) {
                val columns = if (maxWidth > maxHeight) 4 else 3
                LazyVerticalGrid(
                    state = gridState,
                    columns = GridCells.Fixed(columns),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    itemsIndexed(items = appCards, key = { _, card -> card.cardKey }) { index, card ->
                        val focused = index == selectedIndex
                        LibraryGridTile(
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
    }
}

@Composable
private fun LibraryHeaderRow(
    header: LibraryHeaderState,
    onOpenCategories: () -> Unit,
    onToggleSort: () -> Unit,
) {
    val theme = VelaTheme.spec
    val sortLabel = if (header.sortMode == LibrarySortMode.NAME) {
        stringResource(R.string.sort_name)
    } else {
        stringResource(R.string.sort_recent)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClick = onOpenCategories)
                .padding(horizontal = 4.dp, vertical = 4.dp),
        ) {
            Text(
                text = header.categoryName ?: stringResource(R.string.category_all),
                color = theme.ink.textPrimary,
                style = VelaTheme.typography.titleLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = header.itemCount.toString(),
                color = theme.ink.textPrimary,
                style = VelaTheme.typography.badge,
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(theme.surface.panel)
                    .border(1.dp, theme.surface.border, RoundedCornerShape(10.dp))
                    .padding(horizontal = 8.dp, vertical = 3.dp),
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .clip(RoundedCornerShape(16.dp))
                .background(theme.surface.panel)
                .border(1.dp, theme.surface.border, RoundedCornerShape(16.dp))
                .clickable(onClick = onToggleSort)
                .padding(horizontal = 10.dp, vertical = 6.dp),
        ) {
            VelaKeyCap(label = stringResource(R.string.sort_key_badge))
            Text(
                text = stringResource(R.string.sort_prefix, sortLabel),
                color = theme.ink.textPrimary,
                style = VelaTheme.typography.label,
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LibraryGridTile(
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

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1.38f)
            .clip(shape)
            .background(if (focused) theme.ink.selectionFill else theme.surface.panel)
            .border(
                width = if (focused) 2.dp else 1.dp,
                color = if (focused) theme.ink.selectionEdge else theme.surface.border,
                shape = shape,
            )
            .combinedClickable(onClick = onTap, onLongClick = onLongPress)
            .padding(8.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            if (iconBitmap != null) {
                Image(
                    bitmap = iconBitmap!!,
                    contentDescription = stringResource(R.string.home_app_icon_cd, card.item.label),
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(10.dp)),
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
        if (card.metadata.isPinned) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(14.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.65f)),
                contentAlignment = Alignment.Center,
            ) {
                Text(text = "•", color = theme.ink.accent, style = VelaTheme.typography.badge)
            }
        }
    }
}
