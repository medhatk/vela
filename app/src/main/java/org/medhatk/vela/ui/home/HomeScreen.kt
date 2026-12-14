package org.medhatk.vela.ui.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.medhatk.vela.R
import org.medhatk.vela.core.backdrop.VelaBackdrop
import org.medhatk.vela.core.input.VelaTab
import org.medhatk.vela.core.theme.VelaMotionTokens
import org.medhatk.vela.core.theme.VelaTheme
import org.medhatk.vela.core.ui.VelaActionGlyph
import org.medhatk.vela.core.ui.VelaActionHint
import org.medhatk.vela.core.ui.VelaKeyCap
import org.medhatk.vela.domain.HomeRowCard

@Composable
fun HomeScreen(
    uiState: HomeUiState,
    callbacks: HomeCallbacks,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val failedLabel = uiState.failedLaunchLabel
    val launchFailedText = failedLabel?.let { stringResource(R.string.home_launch_failed, it) }

    LaunchedEffect(launchFailedText) {
        if (launchFailedText != null) {
            snackbarHostState.showSnackbar(launchFailedText)
            callbacks.onDismissError()
        }
    }

    val selectedApp = (uiState.cards.getOrNull(uiState.focusState.selectedIndex) as? HomeRowCard.AppCard)?.item
    val accentTint by produceState<Color?>(initialValue = null, key1 = selectedApp?.key) {
        if (selectedApp == null) {
            value = null
            return@produceState
        }
        delay(VelaMotionTokens.BACKDROP_DELAY_MS.toLong())
        value = withContext(Dispatchers.IO) { callbacks.loadAccent(selectedApp) }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        VelaBackdrop()
        SelectedAccentWash(accent = accentTint)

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
                SwipeableTopBar(uiState = uiState, callbacks = callbacks)
                AnimatedVisibility(visible = uiState.showThemeStrip) {
                    ThemeSwatchStrip(
                        selectedThemeId = uiState.settings.themeId,
                        onSelectTheme = callbacks.onSelectTheme,
                    )
                }
                Box(modifier = Modifier.weight(1f)) {
                    HomeTabContent(uiState = uiState, callbacks = callbacks)
                }
                HomeFooter(uiState = uiState, callbacks = callbacks)
            }
        }

        uiState.optionsSheet?.let { sheetState ->
            ItemOptionsSheet(
                state = sheetState,
                onSelectOption = callbacks.onSelectOption,
                onDismiss = callbacks.onDismissOptions,
            )
        }
    }
}

@Composable
private fun SelectedAccentWash(accent: Color?) {
    val theme = VelaTheme.spec
    if (theme.artTintPercent <= 0 || theme.noGlow) return
    val targetAlpha = (theme.artTintPercent / 100f).coerceIn(0f, 0.25f)
    val dur = VelaMotionTokens.durationMillis(VelaMotionTokens.BACKDROP_FADE_MS, VelaTheme.reduceMotion)
    val animated by animateColorAsState(
        targetValue = accent?.copy(alpha = targetAlpha) ?: Color.Transparent,
        animationSpec = tween(durationMillis = dur),
        label = "accentWash",
    )
    if (animated.alpha > 0.005f) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(animated, Color.Transparent),
                    ),
                ),
        )
    }
}

@Composable
private fun SwipeableTopBar(
    uiState: HomeUiState,
    callbacks: HomeCallbacks,
) {
    var accumulatedDrag by remember { mutableFloatStateOf(0f) }
    val tabs = VelaTab.entries
    val currentTab = uiState.focusState.tab

    HomeTopBar(
        activeTab = currentTab,
        status = uiState.systemStatus,
        batteryMode = uiState.settings.batteryDisplayMode,
        onSelectTab = callbacks.onSelectTab,
        modifier = Modifier.pointerInput(currentTab) {
            detectHorizontalDragGestures(
                onDragStart = { accumulatedDrag = 0f },
                onHorizontalDrag = { _, dragAmount -> accumulatedDrag += dragAmount },
                onDragEnd = {
                    val idx = tabs.indexOf(currentTab)
                    if (accumulatedDrag > TAB_SWIPE_THRESHOLD_PX && idx > 0) {
                        callbacks.onSelectTab(tabs[idx - 1])
                    } else if (accumulatedDrag < -TAB_SWIPE_THRESHOLD_PX && idx < tabs.lastIndex) {
                        callbacks.onSelectTab(tabs[idx + 1])
                    }
                    accumulatedDrag = 0f
                },
            )
        },
    )
}

@Composable
private fun HomeTabContent(
    uiState: HomeUiState,
    callbacks: HomeCallbacks,
) {
    val theme = VelaTheme.spec
    when {
        uiState.isLoading -> Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                CircularProgressIndicator(color = theme.ink.accent)
                Text(
                    text = stringResource(R.string.home_loading),
                    color = theme.ink.textSecondary,
                    style = VelaTheme.typography.body,
                    modifier = Modifier.padding(top = 12.dp),
                )
            }
        }

        uiState.focusState.tab == VelaTab.MEDIA -> MediaHubPreview()

        uiState.cards.isEmpty() -> Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                text = stringResource(R.string.home_empty),
                color = theme.ink.textSecondary,
                style = VelaTheme.typography.body,
            )
        }

        uiState.focusState.tab == VelaTab.LIBRARY -> LibraryGridPreview(
            cards = uiState.cards,
            selectedIndex = uiState.focusState.selectedIndex,
            callbacks = callbacks,
        )

        else -> HeroCardRow(
            cards = uiState.cards,
            selectedIndex = uiState.focusState.selectedIndex,
            isMoveMode = uiState.isMoveMode,
            callbacks = callbacks,
        )
    }
}

@Composable
private fun HomeFooter(
    uiState: HomeUiState,
    callbacks: HomeCallbacks,
) {
    val theme = VelaTheme.spec
    val selectedCard = uiState.cards.getOrNull(uiState.focusState.selectedIndex)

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
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            HomeFooterLeft(uiState = uiState, selectedCard = selectedCard, callbacks = callbacks)
            HomeFooterRight(uiState = uiState, selectedCard = selectedCard, callbacks = callbacks)
        }
    }
}

@Composable
private fun HomeFooterLeft(
    uiState: HomeUiState,
    selectedCard: HomeRowCard?,
    callbacks: HomeCallbacks,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (uiState.isMoveMode) {
            VelaActionHint(
                glyph = VelaActionGlyph.CONFIRM,
                label = stringResource(R.string.home_hint_done),
                modifier = Modifier.clickable(onClick = callbacks.onExitMoveMode),
            )
        } else if (selectedCard is HomeRowCard.AppCard) {
            VelaActionHint(
                glyph = VelaActionGlyph.OPTIONS,
                label = stringResource(R.string.home_hint_options),
                modifier = Modifier.clickable(onClick = callbacks.onOpenOptions),
            )
        }
        VelaActionHint(
            glyph = VelaActionGlyph.SETTINGS,
            label = stringResource(R.string.home_hint_themes),
            modifier = Modifier.clickable(onClick = callbacks.onToggleThemeStrip),
        )
    }
}

@Composable
private fun HomeFooterRight(
    uiState: HomeUiState,
    selectedCard: HomeRowCard?,
    callbacks: HomeCallbacks,
) {
    val theme = VelaTheme.spec
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (selectedCard != null && !uiState.isMoveMode) {
            VelaActionHint(
                glyph = VelaActionGlyph.CONFIRM,
                label = stringResource(R.string.home_hint_launch),
                modifier = Modifier.clickable { callbacks.onActivateCard(selectedCard) },
            )
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            VelaKeyCap(label = "L")
            VelaKeyCap(label = "R")
            Text(
                text = stringResource(R.string.home_hint_tabs),
                color = theme.ink.textSecondary,
                style = VelaTheme.typography.label,
            )
        }
    }
}

private const val TAB_SWIPE_THRESHOLD_PX = 96f
