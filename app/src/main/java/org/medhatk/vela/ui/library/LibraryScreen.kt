package org.medhatk.vela.ui.library

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.medhatk.vela.R
import org.medhatk.vela.core.theme.VelaTheme
import org.medhatk.vela.core.ui.VelaActionGlyph
import org.medhatk.vela.core.ui.VelaGlyphBadge
import org.medhatk.vela.core.ui.velaCardHalo
import org.medhatk.vela.core.ui.velaPressScale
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

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val compact = maxHeight < 380.dp
        Column(modifier = Modifier.fillMaxSize()) {
            LibraryHeaderRow(
                header = header,
                compact = compact,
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
                    val columns = libraryGridColumns(maxWidth, maxHeight)
                    LazyVerticalGrid(
                        state = gridState,
                        columns = GridCells.Fixed(columns),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            horizontal = if (compact) 16.dp else 20.dp,
                            vertical = if (compact) 6.dp else 12.dp,
                        ),
                        horizontalArrangement = Arrangement.spacedBy(if (compact) 10.dp else 12.dp),
                        verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 12.dp),
                    ) {
                        itemsIndexed(items = appCards, key = { _, card -> card.cardKey }) { index, card ->
                            LibraryGridTile(
                                card = card,
                                focused = index == selectedIndex,
                                compact = compact,
                                loadIcon = callbacks.loadIcon,
                                loadCardArtwork = callbacks.loadCardArtwork,
                                onTap = { callbacks.onSelectIndex(index); callbacks.onActivateCard(card) },
                                onOptions = { callbacks.onSelectIndex(index); callbacks.onOpenOptions() },
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun libraryGridColumns(maxWidth: androidx.compose.ui.unit.Dp, maxHeight: androidx.compose.ui.unit.Dp): Int =
    when {
        maxWidth >= 960.dp -> 6
        maxWidth >= 800.dp && maxHeight < 340.dp -> 6
        maxWidth >= 700.dp -> 5
        maxWidth > maxHeight -> 4
        else -> 3
    }

@Composable
private fun LibraryHeaderRow(
    header: LibraryHeaderState,
    compact: Boolean,
    onOpenCategories: () -> Unit,
    onToggleSort: () -> Unit,
) {
    val sortLabel = if (header.sortMode == LibrarySortMode.NAME) {
        stringResource(R.string.sort_name)
    } else {
        stringResource(R.string.sort_recent)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                horizontal = if (compact) 16.dp else 20.dp,
                vertical = if (compact) 4.dp else 8.dp,
            ),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LibraryCategoryHeaderButton(header = header, compact = compact, onClick = onOpenCategories)
        LibrarySortHeaderButton(
            label = stringResource(R.string.sort_prefix, sortLabel),
            compact = compact,
            onClick = onToggleSort,
        )
    }
}

@Composable
private fun LibraryCategoryHeaderButton(
    header: LibraryHeaderState,
    compact: Boolean,
    onClick: () -> Unit,
) {
    val theme = VelaTheme.spec
    val interaction = remember { MutableInteractionSource() }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 10.dp),
        modifier = Modifier
            .defaultMinSize(minHeight = if (compact) 34.dp else 46.dp)
            .velaPressScale(interaction)
            .clip(RoundedCornerShape(if (compact) 12.dp else 16.dp))
            .background(theme.surface.panel.copy(alpha = 0.68f))
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = if (compact) 12.dp else 14.dp, vertical = if (compact) 5.dp else 8.dp),
    ) {
        VelaGlyphBadge(glyph = VelaActionGlyph.CATEGORIES, size = if (compact) 18.dp else 22.dp)
        Text(
            text = header.categoryName ?: stringResource(R.string.category_all),
            color = theme.ink.textPrimary,
            style = if (compact) VelaTheme.typography.label else VelaTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = header.itemCount.toString(),
            color = theme.ink.pillInk,
            style = VelaTheme.typography.badge.copy(fontFeatureSettings = "tnum"),
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(theme.ink.pillFill)
                .padding(horizontal = 8.dp, vertical = 3.dp),
        )
    }
}

@Composable
private fun LibrarySortHeaderButton(label: String, compact: Boolean, onClick: () -> Unit) {
    val theme = VelaTheme.spec
    val interaction = remember { MutableInteractionSource() }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .defaultMinSize(minHeight = if (compact) 34.dp else 46.dp)
            .velaPressScale(interaction)
            .clip(RoundedCornerShape(if (compact) 12.dp else 16.dp))
            .background(theme.surface.panel.copy(alpha = 0.68f))
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = if (compact) 12.dp else 16.dp, vertical = if (compact) 5.dp else 10.dp),
    ) {
        Text(text = label, color = theme.ink.textPrimary, style = VelaTheme.typography.label)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Suppress("LongParameterList")
@Composable
private fun LibraryGridTile(
    card: HomeRowCard.AppCard,
    focused: Boolean,
    compact: Boolean,
    loadIcon: (LaunchItem) -> ImageBitmap?,
    loadCardArtwork: (String) -> ImageBitmap?,
    onTap: () -> Unit,
    onOptions: () -> Unit,
) {
    val theme = VelaTheme.spec
    val corner = if (compact) 12.dp else 16.dp
    val shape = RoundedCornerShape(corner)
    val interaction = remember { MutableInteractionSource() }
    val artworkUri = card.metadata.customArtworkUri ?: card.item.emulatedGame?.coverArtworkUri
    val customBitmap by produceState<ImageBitmap?>(initialValue = null, key1 = artworkUri) {
        value = artworkUri?.let { uri -> withContext(Dispatchers.IO) { loadCardArtwork(uri) } }
    }
    val iconBitmap by produceState<ImageBitmap?>(initialValue = null, key1 = card.item.key) {
        value = withContext(Dispatchers.IO) { loadIcon(card.item) }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(if (compact) 1.45f else 1.25f)
            .velaPressScale(interaction)
            .velaCardHalo(focused = focused, cornerRadius = corner)
            .clip(shape)
            .background(if (focused) theme.ink.selectionFill else theme.surface.panel.copy(alpha = 0.72f))
            .combinedClickable(
                interactionSource = interaction,
                indication = null,
                onClick = onTap,
                onLongClick = onOptions,
            ),
    ) {
        LibraryTileBody(
            card = card,
            focused = focused,
            compact = compact,
            customBitmap = customBitmap,
            iconBitmap = iconBitmap,
        )
        LibraryTileOverlays(
            card = card,
            focused = focused,
            hasCustomArtwork = customBitmap != null,
            onOptions = onOptions,
        )
    }
}

@Composable
private fun LibraryTileBody(
    card: HomeRowCard.AppCard,
    focused: Boolean,
    compact: Boolean,
    customBitmap: ImageBitmap?,
    iconBitmap: ImageBitmap?,
) {
    if (customBitmap != null) {
        LibraryArtworkTileBody(card = card, compact = compact, customBitmap = customBitmap)
    } else {
        LibraryIconTileBody(card = card, focused = focused, compact = compact, iconBitmap = iconBitmap)
    }
}

@Composable
private fun LibraryArtworkTileBody(
    card: HomeRowCard.AppCard,
    compact: Boolean,
    customBitmap: ImageBitmap,
) {
    Box(modifier = Modifier.fillMaxSize()) {
        Image(
            bitmap = customBitmap,
            contentDescription = stringResource(R.string.home_app_icon_cd, card.item.label),
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f)))),
        )
        Text(
            text = card.item.label,
            color = Color.White,
            style = VelaTheme.typography.label,
            maxLines = if (compact) 1 else 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 8.dp, vertical = if (compact) 5.dp else 8.dp),
        )
    }
}

@Composable
private fun LibraryIconTileBody(
    card: HomeRowCard.AppCard,
    focused: Boolean,
    compact: Boolean,
    iconBitmap: ImageBitmap?,
) {
    val theme = VelaTheme.spec
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(if (compact) 6.dp else 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        if (iconBitmap != null) {
            Image(
                bitmap = iconBitmap,
                contentDescription = stringResource(R.string.home_app_icon_cd, card.item.label),
                modifier = Modifier
                    .size(if (compact) 36.dp else 48.dp)
                    .clip(RoundedCornerShape(if (compact) 9.dp else 12.dp)),
            )
        }
        Spacer(modifier = Modifier.height(if (compact) 4.dp else 8.dp))
        Text(
            text = card.item.label,
            color = if (focused) theme.ink.selectionInk else theme.ink.textPrimary,
            style = VelaTheme.typography.label,
            maxLines = if (compact) 1 else 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun androidx.compose.foundation.layout.BoxScope.LibraryTileOverlays(
    card: HomeRowCard.AppCard,
    focused: Boolean,
    hasCustomArtwork: Boolean,
    onOptions: () -> Unit,
) {
    val theme = VelaTheme.spec
    val optInteraction = remember { MutableInteractionSource() }
    val optionsCd = stringResource(R.string.home_hint_options)
    if (card.metadata.isPinned) {
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(8.dp)
                .size(18.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.65f)),
            contentAlignment = Alignment.Center,
        ) {
            Text(text = "•", color = theme.ink.accent, style = VelaTheme.typography.badge)
        }
    }
    Box(
        modifier = Modifier
            .align(Alignment.TopEnd)
            .padding(6.dp)
            .defaultMinSize(minWidth = 36.dp, minHeight = 36.dp)
            .velaPressScale(optInteraction)
            .semantics {
                contentDescription = "$optionsCd: ${card.item.label}"
                role = Role.Button
            }
            .clip(CircleShape)
            .background(theme.surface.panelDeep.copy(alpha = 0.78f))
            .clickable(interactionSource = optInteraction, indication = null, onClick = onOptions),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Rounded.MoreHoriz,
            contentDescription = null,
            tint = if (focused && !hasCustomArtwork) theme.ink.selectionInk else theme.ink.textPrimary,
            modifier = Modifier.size(18.dp),
        )
    }
}
