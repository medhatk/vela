package org.medhatk.vela.ui.search

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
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
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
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
import org.medhatk.vela.domain.LaunchItem
import org.medhatk.vela.emulation.EmulatorCoreRegistry

data class SearchUiState(
    val query: String = "",
    val results: List<LaunchItem> = emptyList(),
    val selectedIndex: Int = 0,
)

data class SearchCallbacks(
    val loadIcon: (LaunchItem) -> ImageBitmap?,
    val onQueryChange: (String) -> Unit,
    val onLaunch: (LaunchItem) -> Unit,
    val onClose: () -> Unit,
)

@Composable
internal fun SearchScreen(
    state: SearchUiState,
    callbacks: SearchCallbacks,
) {
    val theme = VelaTheme.spec
    val listState = rememberLazyListState()
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    LaunchedEffect(state.selectedIndex, state.results.size) {
        if (state.results.isNotEmpty()) {
            val target = state.selectedIndex.coerceIn(0, state.results.lastIndex)
            listState.scrollToItem(target)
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
                .widthIn(max = 760.dp)
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SearchBarRow(
                query = state.query,
                resultCount = state.results.size,
                focusRequester = focusRequester,
                onQueryChange = callbacks.onQueryChange,
                onClose = callbacks.onClose,
            )
            SearchResultsList(state = state, listState = listState, callbacks = callbacks)
        }
    }
}

@Composable
private fun SearchResultsList(
    state: SearchUiState,
    listState: androidx.compose.foundation.lazy.LazyListState,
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
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            itemsIndexed(items = state.results, key = { _, item -> item.key }) { index, item ->
                SearchResultRow(
                    item = item,
                    focused = index == state.selectedIndex,
                    loadIcon = callbacks.loadIcon,
                    onClick = { callbacks.onLaunch(item) },
                )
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
            Text(
                text = "×",
                color = theme.ink.textSecondary,
                style = VelaTheme.typography.titleLarge,
                modifier = Modifier
                    .clickable { onQueryChange("") }
                    .padding(horizontal = 4.dp),
            )
        }
        Text(
            text = resultCount.toString(),
            color = theme.ink.textSecondary,
            style = VelaTheme.typography.label,
        )
    }
}

@Composable
private fun SearchResultRow(
    item: LaunchItem,
    focused: Boolean,
    loadIcon: (LaunchItem) -> ImageBitmap?,
    onClick: () -> Unit,
) {
    val theme = VelaTheme.spec
    val shape = RoundedCornerShape(12.dp)
    val iconBitmap by produceState<ImageBitmap?>(initialValue = null, key1 = item.key) {
        value = withContext(Dispatchers.IO) { loadIcon(item) }
    }

    val emuSpec = item.emulatedGame?.let { EmulatorCoreRegistry.bySystem(it.systemId) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .velaCardHalo(focused = focused, cornerRadius = 12.dp)
            .clip(shape)
            .background(if (focused) theme.ink.selectionFill else theme.surface.panel.copy(alpha = 0.72f))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SearchResultThumbnail(item = item, iconBitmap = iconBitmap, badge = emuSpec?.shortBadge)
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.label,
                color = if (focused) theme.ink.selectionInk else theme.ink.textPrimary,
                style = VelaTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = item.emulatedGame?.fileName ?: item.packageName,
                color = theme.ink.textSecondary,
                style = VelaTheme.typography.label,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(
            text = emuSpec?.shortBadge
                ?: stringResource(if (item.isSystemGame) R.string.home_badge_game else R.string.home_badge_app),
            color = theme.ink.pillInk,
            style = VelaTheme.typography.badge,
            modifier = Modifier
                .clip(RoundedCornerShape(5.dp))
                .background(theme.ink.pillFill)
                .padding(horizontal = 6.dp, vertical = 2.dp),
        )
    }
}

@Composable
private fun SearchResultThumbnail(
    item: LaunchItem,
    iconBitmap: ImageBitmap?,
    badge: String?,
) {
    val theme = VelaTheme.spec
    if (iconBitmap != null) {
        Image(
            bitmap = iconBitmap,
            contentDescription = stringResource(R.string.home_app_icon_cd, item.label),
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(9.dp)),
        )
    } else {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(if (badge != null) theme.ink.pillFill else theme.surface.cardPlaceholder),
            contentAlignment = Alignment.Center,
        ) {
            if (badge != null) {
                Text(text = badge, color = theme.ink.pillInk, style = VelaTheme.typography.badge)
            }
        }
    }
}
