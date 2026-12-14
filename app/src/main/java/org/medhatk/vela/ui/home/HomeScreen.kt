package org.medhatk.vela.ui.home

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.medhatk.vela.R
import org.medhatk.vela.core.AppIdentity
import org.medhatk.vela.core.backdrop.VelaBackdrop
import org.medhatk.vela.core.theme.VelaMotionTokens
import org.medhatk.vela.core.theme.VelaTheme
import org.medhatk.vela.core.ui.VelaActionGlyph
import org.medhatk.vela.core.ui.VelaActionHint
import org.medhatk.vela.core.ui.VelaGlyphBadge
import org.medhatk.vela.core.ui.VelaKeyCap
import org.medhatk.vela.domain.LaunchItem

@Composable
fun HomeScreen(
    uiState: HomeUiState,
    callbacks: HomeCallbacks,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val listState = rememberLazyListState()
    val failedLabel = uiState.failedLaunchLabel
    val launchFailedText = failedLabel?.let { stringResource(R.string.home_launch_failed, it) }

    LaunchedEffect(uiState.homeResetCount) {
        if (uiState.homeResetCount > 0L) {
            listState.scrollToItem(0)
        }
    }

    LaunchedEffect(uiState.focusState.selectedIndex, uiState.apps.size) {
        if (uiState.apps.isNotEmpty()) {
            val target = uiState.focusState.selectedIndex.coerceIn(0, uiState.apps.lastIndex)
            if (uiState.reduceMotion) {
                listState.scrollToItem(target)
            } else {
                listState.animateScrollToItem(target)
            }
        }
    }

    LaunchedEffect(launchFailedText) {
        if (launchFailedText != null) {
            snackbarHostState.showSnackbar(launchFailedText)
            callbacks.onDismissError()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        VelaBackdrop()

        Scaffold(
            containerColor = Color.Transparent,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .windowInsetsPadding(WindowInsets.safeDrawing),
            ) {
                HomeHeader(uiState = uiState, callbacks = callbacks)
                ThemeSwatchStrip(
                    selectedThemeId = uiState.themeId,
                    onSelectTheme = callbacks.onSelectTheme,
                )
                Box(modifier = Modifier.weight(1f)) {
                    HomeBody(
                        uiState = uiState,
                        listState = listState,
                        callbacks = callbacks,
                    )
                }
                HomeFooter(uiState = uiState)
            }
        }
    }
}

@Composable
private fun HomeHeader(
    uiState: HomeUiState,
    callbacks: HomeCallbacks,
) {
    val theme = VelaTheme.spec
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            VelaGlyphBadge(glyph = VelaActionGlyph.VELA_MARK, size = 24.dp)
            Column {
                Text(
                    text = AppIdentity.DISPLAY_NAME,
                    color = theme.ink.textPrimary,
                    style = VelaTheme.typography.headline,
                )
                val countText = pluralStringResource(
                    id = R.plurals.home_apps_count,
                    count = uiState.apps.size,
                    uiState.apps.size,
                )
                Text(
                    text = "${theme.displayName} · $countText",
                    color = theme.ink.textSecondary,
                    style = VelaTheme.typography.label,
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ToggleChip(
                label = stringResource(R.string.home_toggle_reduce_motion),
                active = uiState.reduceMotion,
                onClick = callbacks.onToggleReduceMotion,
            )
            ToggleChip(
                label = stringResource(R.string.home_toggle_swap_confirm),
                active = uiState.focusState.confirmSwapped,
                onClick = callbacks.onToggleConfirmSwap,
            )
        }
    }
}

@Composable
private fun ToggleChip(
    label: String,
    active: Boolean,
    onClick: () -> Unit,
) {
    val theme = VelaTheme.spec
    val bg = if (active) theme.ink.pillFill else theme.surface.panel
    val fg = if (active) theme.ink.pillInk else theme.ink.textSecondary
    val shape = RoundedCornerShape(16.dp)

    Text(
        text = label,
        color = fg,
        style = VelaTheme.typography.badge,
        modifier = Modifier
            .clip(shape)
            .background(bg)
            .border(1.dp, if (active) theme.ink.selectionEdge else theme.surface.border, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
    )
}

@Composable
private fun HomeBody(
    uiState: HomeUiState,
    listState: LazyListState,
    callbacks: HomeCallbacks,
) {
    val theme = VelaTheme.spec
    when {
        uiState.isLoading -> CenteredStatus {
            CircularProgressIndicator(color = theme.ink.accent)
            Text(
                text = stringResource(R.string.home_loading),
                color = theme.ink.textSecondary,
                style = VelaTheme.typography.body,
                modifier = Modifier.padding(top = 12.dp),
            )
        }

        uiState.apps.isEmpty() -> CenteredStatus {
            Text(
                text = stringResource(R.string.home_empty),
                color = theme.ink.textSecondary,
                style = VelaTheme.typography.body,
            )
        }

        else -> LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            itemsIndexed(items = uiState.apps, key = { _, item -> item.key }) { index, item ->
                val isFocused = index == uiState.focusState.selectedIndex
                AppListRow(
                    item = item,
                    focused = isFocused,
                    loadIcon = callbacks.loadIcon,
                    onClick = {
                        if (isFocused) callbacks.onLaunch(item) else callbacks.onSelectIndex(index)
                    },
                )
            }
        }
    }
}

@Composable
private fun CenteredStatus(content: @Composable () -> Unit) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            content()
        }
    }
}

@Composable
private fun AppListRow(
    item: LaunchItem,
    focused: Boolean,
    loadIcon: (LaunchItem) -> ImageBitmap?,
    onClick: () -> Unit,
) {
    val theme = VelaTheme.spec
    val reduceMotion = VelaTheme.reduceMotion
    val animDuration = VelaMotionTokens.durationMillis(VelaMotionTokens.LABEL_REVEAL_DURATION_MS, reduceMotion)
    val fill by animateColorAsState(
        targetValue = if (focused) theme.ink.selectionFill else theme.surface.panel,
        animationSpec = tween(durationMillis = animDuration),
        label = "rowFill",
    )
    val border by animateColorAsState(
        targetValue = if (focused) theme.ink.selectionEdge else theme.surface.border,
        animationSpec = tween(durationMillis = animDuration),
        label = "rowBorder",
    )
    val iconBitmap by produceState<ImageBitmap?>(initialValue = null, key1 = item.key) {
        value = withContext(Dispatchers.IO) { loadIcon(item) }
    }
    val shape = RoundedCornerShape(12.dp)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(fill)
            .border(if (focused) 1.5.dp else 1.dp, border, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppRowIcon(label = item.label, bitmap = iconBitmap)
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.label,
                color = if (focused) theme.ink.selectionInk else theme.ink.textPrimary,
                style = VelaTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = item.packageName,
                color = theme.ink.textSecondary,
                style = VelaTheme.typography.label,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        AppRowBadges(item = item)
    }
}

@Composable
private fun AppRowIcon(
    label: String,
    bitmap: ImageBitmap?,
) {
    val theme = VelaTheme.spec
    val shape = RoundedCornerShape(10.dp)
    if (bitmap != null) {
        Image(
            bitmap = bitmap,
            contentDescription = stringResource(R.string.home_app_icon_cd, label),
            modifier = Modifier
                .size(44.dp)
                .clip(shape),
        )
    } else {
        val initial = label.firstOrNull()?.uppercaseChar()?.toString().orEmpty()
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(shape)
                .background(theme.surface.cardPlaceholder),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = initial,
                color = theme.ink.textPrimary,
                style = VelaTheme.typography.titleLarge,
            )
        }
    }
}

@Composable
private fun AppRowBadges(item: LaunchItem) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        if (item.isSystemGame) {
            BadgePill(text = stringResource(R.string.home_badge_game))
        }
        if (item.isWorkProfile) {
            BadgePill(text = stringResource(R.string.home_badge_work))
        }
    }
}

@Composable
private fun BadgePill(text: String) {
    val theme = VelaTheme.spec
    Text(
        text = text,
        color = theme.ink.pillInk,
        style = VelaTheme.typography.badge,
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(theme.ink.pillFill)
            .padding(horizontal = 6.dp, vertical = 2.dp),
    )
}

@Composable
private fun HomeFooter(uiState: HomeUiState) {
    val theme = VelaTheme.spec
    Column(modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(theme.surface.border),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(theme.surface.footerBackground)
                .padding(horizontal = 18.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val count = uiState.apps.size
            val posText = if (count > 0) {
                stringResource(R.string.home_hint_focus_index, uiState.focusState.selectedIndex + 1, count)
            } else {
                ""
            }
            Text(
                text = posText,
                color = theme.ink.textSecondary,
                style = VelaTheme.typography.label,
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                VelaActionHint(
                    glyph = VelaActionGlyph.CONFIRM,
                    label = stringResource(R.string.home_hint_launch),
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    VelaKeyCap(label = "L")
                    VelaKeyCap(label = "R")
                    Text(
                        text = stringResource(R.string.home_hint_theme),
                        color = theme.ink.textSecondary,
                        style = VelaTheme.typography.label,
                    )
                }
            }
        }
    }
}
