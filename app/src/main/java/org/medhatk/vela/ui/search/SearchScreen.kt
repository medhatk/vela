package org.medhatk.vela.ui.search

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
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
import org.medhatk.vela.core.ui.VelaIconPillButton
import org.medhatk.vela.core.ui.velaCardHalo
import org.medhatk.vela.core.ui.velaPressScale
import org.medhatk.vela.domain.LaunchItem
import org.medhatk.vela.emulation.EmulatorCoreRegistry

private const val SEARCH_GRID_COLUMNS_WIDE = 4
private const val SEARCH_GRID_COLUMNS_COMPACT = 2
private val SEARCH_WIDE_BREAKPOINT = 480.dp

data class SearchUiState(
    val query: String = "",
    val results: List<LaunchItem> = emptyList(),
    val selectedIndex: Int = 0,
    val artworkByKey: Map<String, String> = emptyMap(),
)

data class SearchCallbacks(
    val loadIcon: (LaunchItem) -> ImageBitmap?,
    val onQueryChange: (String) -> Unit,
    val onLaunch: (LaunchItem) -> Unit,
    val onClose: () -> Unit,
    val loadCardArtwork: (String) -> ImageBitmap? = { null },
)

@Composable
internal fun SearchScreen(
    state: SearchUiState,
    callbacks: SearchCallbacks,
) {
    val theme = VelaTheme.spec
    val gridState = rememberLazyGridState()
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    LaunchedEffect(state.selectedIndex, state.results.size) {
        if (state.results.isNotEmpty()) {
            val target = state.selectedIndex.coerceIn(0, state.results.lastIndex)
            gridState.scrollToItem(target)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(theme.backdrop.top.copy(alpha = 0.90f)),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 1080.dp)
                .padding(horizontal = 24.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            SearchBarRow(
                query = state.query,
                resultCount = state.results.size,
                focusRequester = focusRequester,
                onQueryChange = callbacks.onQueryChange,
                onClose = callbacks.onClose,
            )
            SearchResultsGrid(state = state, gridState = gridState, callbacks = callbacks)
        }
    }
}

@Composable
private fun SearchResultsGrid(
    state: SearchUiState,
    gridState: LazyGridState,
    callbacks: SearchCallbacks,
) {
    val theme = VelaTheme.spec
    if (state.results.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                text = stringResource(R.string.search_no_results),
                color = theme.ink.textSecondary,
                style = VelaTheme.typography.titleMedium,
            )
        }
    } else {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val columns = if (maxWidth >= SEARCH_WIDE_BREAKPOINT) {
                SEARCH_GRID_COLUMNS_WIDE
            } else {
                SEARCH_GRID_COLUMNS_COMPACT
            }
            LazyVerticalGrid(
                columns = GridCells.Fixed(columns),
                state = gridState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = 4.dp, bottom = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                itemsIndexed(items = state.results, key = { _, item -> item.key }) { index, item ->
                    SearchResultCard(
                        item = item,
                        artworkUri = state.artworkByKey[item.key],
                        focused = index == state.selectedIndex,
                        callbacks = callbacks,
                    )
                }
            }
        }
    }
}

@Composable
private fun SearchBarRow(
    query: String,
    resultCount: Int,
    focusRequester: FocusRequester,
    onQueryChange: (String) -> Unit,
    onClose: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        VelaIconPillButton(
            glyph = VelaActionGlyph.BACK,
            contentDesc = stringResource(R.string.media_close),
            onClick = onClose,
        )
        SearchInputBox(
            query = query,
            resultCount = resultCount,
            focusRequester = focusRequester,
            onQueryChange = onQueryChange,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun SearchInputBox(
    query: String,
    resultCount: Int,
    focusRequester: FocusRequester,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val theme = VelaTheme.spec
    val barShape = RoundedCornerShape(14.dp)

    Row(
        modifier = modifier
            .velaCardHalo(focused = true, cornerRadius = 14.dp)
            .clip(barShape)
            .background(theme.surface.panel.copy(alpha = 0.80f))
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        VelaGlyphBadge(glyph = VelaActionGlyph.SEARCH, size = 20.dp)
        Box(modifier = Modifier.weight(1f)) {
            if (query.isEmpty()) {
                Text(
                    text = stringResource(R.string.search_placeholder),
                    color = theme.ink.textMuted,
                    style = VelaTheme.typography.titleMedium,
                )
            }
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = VelaTheme.typography.titleMedium.copy(color = theme.ink.textPrimary),
                cursorBrush = SolidColor(theme.ink.accent),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester),
            )
        }
        if (query.isNotEmpty()) {
            SearchClearButton(onClick = { onQueryChange("") })
        }
        Text(
            text = resultCount.toString(),
            color = theme.ink.textSecondary,
            style = VelaTheme.typography.label.copy(fontFeatureSettings = "tnum"),
        )
    }
}

@Composable
private fun SearchClearButton(onClick: () -> Unit) {
    val theme = VelaTheme.spec
    Box(
        modifier = Modifier
            .size(28.dp)
            .clip(CircleShape)
            .background(theme.surface.panelDeep.copy(alpha = 0.7f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Rounded.Close,
            contentDescription = stringResource(R.string.media_close),
            tint = theme.ink.textSecondary,
            modifier = Modifier.size(16.dp),
        )
    }
}

@Composable
private fun SearchResultCard(
    item: LaunchItem,
    artworkUri: String?,
    focused: Boolean,
    callbacks: SearchCallbacks,
) {
    val theme = VelaTheme.spec
    val shape = RoundedCornerShape(16.dp)
    val interaction = remember { MutableInteractionSource() }
    val artworkBitmap by produceState<ImageBitmap?>(initialValue = null, key1 = artworkUri) {
        value = artworkUri?.let { uri -> withContext(Dispatchers.IO) { callbacks.loadCardArtwork(uri) } }
    }
    val iconBitmap by produceState<ImageBitmap?>(initialValue = null, key1 = item.key) {
        value = withContext(Dispatchers.IO) { callbacks.loadIcon(item) }
    }
    val emuSpec = item.emulatedGame?.let { EmulatorCoreRegistry.bySystem(it.systemId) }
    val badgeText = emuSpec?.shortBadge
        ?: stringResource(if (item.isSystemGame) R.string.home_badge_game else R.string.home_badge_app)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1.28f)
            .velaPressScale(interaction)
            .velaCardHalo(focused = focused, cornerRadius = 16.dp)
            .clip(shape)
            .background(if (focused) theme.ink.selectionFill else theme.surface.panel.copy(alpha = 0.72f))
            .clickable(interactionSource = interaction, indication = null) { callbacks.onLaunch(item) },
    ) {
        SearchResultCardBody(
            item = item,
            focused = focused,
            artworkBitmap = artworkBitmap,
            iconBitmap = iconBitmap,
            consoleBadge = emuSpec?.shortBadge,
        )
        Text(
            text = badgeText,
            color = if (artworkBitmap != null) Color.White else theme.ink.pillInk,
            style = VelaTheme.typography.badge,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(8.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(if (artworkBitmap != null) Color.Black.copy(alpha = 0.62f) else theme.ink.pillFill)
                .padding(horizontal = 7.dp, vertical = 2.dp),
        )
    }
}

@Composable
private fun SearchResultCardBody(
    item: LaunchItem,
    focused: Boolean,
    artworkBitmap: ImageBitmap?,
    iconBitmap: ImageBitmap?,
    consoleBadge: String?,
) {
    val theme = VelaTheme.spec
    if (artworkBitmap != null) {
        Box(modifier = Modifier.fillMaxSize()) {
            Image(
                bitmap = artworkBitmap,
                contentDescription = stringResource(R.string.home_app_icon_cd, item.label),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.78f)))),
            )
            Text(
                text = item.label,
                color = Color.White,
                style = VelaTheme.typography.label,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
            )
        }
    } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            SearchCardArtFallback(item = item, iconBitmap = iconBitmap, consoleBadge = consoleBadge)
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = item.label,
                color = if (focused) theme.ink.selectionInk else theme.ink.textPrimary,
                style = VelaTheme.typography.label,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun SearchCardArtFallback(
    item: LaunchItem,
    iconBitmap: ImageBitmap?,
    consoleBadge: String?,
) {
    val theme = VelaTheme.spec
    if (iconBitmap != null) {
        Image(
            bitmap = iconBitmap,
            contentDescription = stringResource(R.string.home_app_icon_cd, item.label),
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(12.dp)),
        )
    } else {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(
                    if (consoleBadge != null) {
                        theme.ink.accent.copy(alpha = 0.22f)
                    } else {
                        theme.surface.cardPlaceholder
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (consoleBadge != null) {
                Text(
                    text = consoleBadge,
                    color = theme.ink.textPrimary,
                    style = VelaTheme.typography.titleMedium,
                )
            }
        }
    }
}
