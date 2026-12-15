package org.medhatk.vela.ui.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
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
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.medhatk.vela.R
import org.medhatk.vela.core.audio.VelaSoundId
import org.medhatk.vela.core.backdrop.VelaBackdrop
import org.medhatk.vela.core.input.VelaTab
import org.medhatk.vela.core.theme.VelaMotionTokens
import org.medhatk.vela.core.theme.VelaTheme
import org.medhatk.vela.core.theme.VelaTransitions
import org.medhatk.vela.core.ui.VelaActionGlyph
import org.medhatk.vela.core.ui.VelaTouchPill
import org.medhatk.vela.data.SystemControlSnapshot
import org.medhatk.vela.domain.HomeRowCard
import org.medhatk.vela.ui.library.LibraryScreen
import org.medhatk.vela.ui.media.MediaHubScreen
import org.medhatk.vela.ui.media.MediaHubUiState
import org.medhatk.vela.ui.startup.StartupOverlay

@Suppress("LongParameterList")
@Composable
fun HomeScreen(
    uiState: HomeUiState,
    mediaState: MediaHubUiState,
    controlSnapshot: SystemControlSnapshot,
    extrasState: HomeExtraOverlaysState,
    showStartupOverlay: Boolean,
    onStartupFinished: () -> Unit,
    callbacks: HomeCallbacks,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val launchFailedText = uiState.failedLaunchLabel?.let { stringResource(R.string.home_launch_failed, it) }

    LaunchedEffect(launchFailedText) {
        if (launchFailedText != null) {
            snackbarHostState.showSnackbar(launchFailedText)
            callbacks.onDismissError()
        }
    }

    val selectedCard = uiState.cards.getOrNull(uiState.focusState.selectedIndex) as? HomeRowCard.AppCard
    val selectedGameMedia = rememberSelectedGameMedia(
        uiState = uiState,
        selectedCard = selectedCard,
        loadGameMedia = callbacks.loadGameMedia,
    )
    LaunchedEffect(uiState.settings.enableGamePreviews, selectedCard?.cardKey) {
        if (uiState.settings.enableGamePreviews && selectedCard?.isGameEffective == true) {
            delay(GAME_PREVIEW_DWELL_MS)
            callbacks.onPlaySound(VelaSoundId.DETAIL_IN)
        }
    }

    val accentTint = rememberSelectedAccentTint(uiState = uiState, loadAccent = callbacks.loadAccent)
    val effectiveBackdropUri = selectedGameMedia.backdropUri
        ?: uiState.activeCategoryBackgroundUri
        ?: uiState.settings.launcherWallpaperUri

    Box(modifier = Modifier.fillMaxSize()) {
        VelaBackdrop()
        CategoryBackgroundLayer(
            uri = effectiveBackdropUri,
            isGameBackdrop = selectedGameMedia.backdropUri != null,
            loadBitmap = callbacks.loadBackgroundBitmap,
        )
        SelectedAccentWash(accent = accentTint)
        HomeScaffoldBody(
            uiState = uiState,
            mediaState = mediaState,
            nowPlaying = extrasState.mergedNowPlaying,
            snackbarHostState = snackbarHostState,
            callbacks = callbacks,
        )
        HomeOverlays(
            uiState = uiState,
            mediaState = mediaState,
            controlSnapshot = controlSnapshot,
            extrasState = extrasState,
            callbacks = callbacks,
        )
        if (showStartupOverlay && uiState.settings.showStartupSequence) {
            StartupOverlay(
                reduceMotion = uiState.settings.reduceMotion,
                onPlayBootSound = { callbacks.onPlaySound(VelaSoundId.BOOT) },
                onFinished = onStartupFinished,
            )
        }
    }
}

@Composable
private fun rememberSelectedAccentTint(
    uiState: HomeUiState,
    loadAccent: (org.medhatk.vela.domain.LaunchItem) -> Color?,
): Color? {
    val selectedApp = (uiState.cards.getOrNull(uiState.focusState.selectedIndex) as? HomeRowCard.AppCard)?.item
    val accentTint by produceState<Color?>(initialValue = null, key1 = selectedApp?.key) {
        if (selectedApp == null) {
            value = null
            return@produceState
        }
        delay(VelaMotionTokens.BACKDROP_DELAY_MS.toLong())
        value = withContext(Dispatchers.IO) { loadAccent(selectedApp) }
    }
    return accentTint
}

@Composable
private fun HomeScaffoldBody(
    uiState: HomeUiState,
    mediaState: MediaHubUiState,
    nowPlaying: org.medhatk.vela.domain.NowPlayingState,
    snackbarHostState: SnackbarHostState,
    callbacks: HomeCallbacks,
) {
    Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            val compact = maxHeight < COMPACT_HEIGHT_BREAKPOINT
            Column(modifier = Modifier.fillMaxSize()) {
                SwipeableTopBar(uiState = uiState, nowPlaying = nowPlaying, compact = compact, callbacks = callbacks)
                Box(modifier = Modifier.weight(1f)) {
                    HomeTabContent(
                        uiState = uiState,
                        mediaState = mediaState,
                        callbacks = callbacks,
                    )
                }
                HomeFooter(uiState = uiState, compact = compact, callbacks = callbacks)
            }
        }
    }
}

@Composable
private fun CategoryBackgroundLayer(
    uri: String?,
    isGameBackdrop: Boolean,
    loadBitmap: (String) -> ImageBitmap?,
) {
    val fadeMs = VelaMotionTokens.durationMillis(VelaMotionTokens.BACKDROP_FADE_MS, VelaTheme.reduceMotion)
    val backdropTop = VelaTheme.spec.backdrop.top
    Crossfade(
        targetState = uri,
        animationSpec = tween(durationMillis = fadeMs, easing = VelaMotionTokens.EaseOut),
        label = "homeBackdropCrossfade",
    ) { activeUri ->
        if (activeUri != null) {
            val bitmap by produceState<ImageBitmap?>(initialValue = null, key1 = activeUri) {
                value = withContext(Dispatchers.IO) { loadBitmap(activeUri) }
            }
            bitmap?.let { img ->
                Box(modifier = Modifier.fillMaxSize()) {
                    Image(
                        bitmap = img,
                        contentDescription = stringResource(R.string.home_category_bg_cd),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    val scrim = if (isGameBackdrop) {
                        Brush.verticalGradient(
                            listOf(
                                Color.Black.copy(alpha = 0.44f),
                                Color.Black.copy(alpha = 0.24f),
                                Color.Black.copy(alpha = 0.62f),
                            ),
                        )
                    } else {
                        Brush.verticalGradient(listOf(backdropTop.copy(alpha = 0.52f), backdropTop.copy(alpha = 0.52f)))
                    }
                    Box(modifier = Modifier.fillMaxSize().background(scrim))
                }
            }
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
                    Brush.radialGradient(colors = listOf(animated, Color.Transparent)),
                ),
        )
    }
}

@Composable
private fun SwipeableTopBar(
    uiState: HomeUiState,
    nowPlaying: org.medhatk.vela.domain.NowPlayingState,
    compact: Boolean,
    callbacks: HomeCallbacks,
) {
    var dragX by remember { mutableFloatStateOf(0f) }
    var dragY by remember { mutableFloatStateOf(0f) }
    val tabs = VelaTab.entries
    val currentTab = uiState.focusState.tab

    HomeTopBar(
        activeTab = currentTab,
        activeCategoryName = uiState.activeCategoryName,
        status = uiState.systemStatus,
        batteryMode = uiState.settings.batteryDisplayMode,
        nowPlaying = nowPlaying,
        onSelectTab = callbacks.onSelectTab,
        onClickNowPlaying = callbacks.onClickNowPlaying,
        onOpenControlCenter = callbacks.onOpenControlCenter,
        onOpenSearch = callbacks.onOpenSearch,
        onOpenSettings = callbacks.onOpenSettings,
        compact = compact,
        modifier = Modifier.pointerInput(currentTab) {
            detectDragGestures(
                onDragStart = {
                    dragX = 0f
                    dragY = 0f
                },
                onDrag = { _, dragAmount ->
                    dragX += dragAmount.x
                    dragY += dragAmount.y
                },
                onDragEnd = {
                    if (dragY > CONTROL_CENTER_SWIPE_PX && dragY > kotlin.math.abs(dragX)) {
                        callbacks.onOpenControlCenter()
                    } else {
                        val idx = tabs.indexOf(currentTab)
                        if (dragX > TAB_SWIPE_THRESHOLD_PX && idx > 0) {
                            callbacks.onSelectTab(tabs[idx - 1])
                        } else if (dragX < -TAB_SWIPE_THRESHOLD_PX && idx < tabs.lastIndex) {
                            callbacks.onSelectTab(tabs[idx + 1])
                        }
                    }
                    dragX = 0f
                    dragY = 0f
                },
            )
        },
    )
}

@Composable
private fun HomeTabContent(
    uiState: HomeUiState,
    mediaState: MediaHubUiState,
    callbacks: HomeCallbacks,
) {
    val theme = VelaTheme.spec
    val reduceMotion = VelaTheme.reduceMotion
    AnimatedContent(
        targetState = uiState.focusState.tab,
        transitionSpec = { VelaTransitions.tabContentTransform(reduceMotion) },
        label = "homeTabContent",
    ) { activeTab ->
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

            activeTab == VelaTab.MEDIA -> MediaHubScreen(
                state = mediaState,
                artCallbacks = callbacks.mediaArt,
                onIntent = callbacks.onMediaIntent,
            )

            activeTab == VelaTab.LIBRARY -> LibraryScreen(
                cards = uiState.cards,
                selectedIndex = uiState.focusState.selectedIndex,
                header = uiState.libraryHeader,
                callbacks = callbacks,
            )

            uiState.cards.isEmpty() -> {
                if (activeTab is VelaTab.System) {
                    EmptySystemTabView(systemId = activeTab.systemId, onSettingsIntent = callbacks.onSettingsIntent)
                } else {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = stringResource(R.string.home_empty),
                            color = theme.ink.textSecondary,
                            style = VelaTheme.typography.body,
                        )
                    }
                }
            }

            else -> HeroCardRow(
                cards = uiState.cards,
                selectedIndex = uiState.focusState.selectedIndex,
                isMoveMode = uiState.isMoveMode,
                callbacks = callbacks,
            )
        }
    }
}

@Composable
private fun HomeFooter(
    uiState: HomeUiState,
    compact: Boolean,
    callbacks: HomeCallbacks,
) {
    val theme = VelaTheme.spec
    val selectedCard = uiState.cards.getOrNull(uiState.focusState.selectedIndex)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(theme.surface.footerBackground.copy(alpha = 0.55f))
            .padding(
                horizontal = if (compact) 16.dp else 24.dp,
                vertical = if (compact) 6.dp else 10.dp,
            ),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HomeFooterStartGroup(uiState = uiState, compact = compact, callbacks = callbacks)
        HomeFooterEndGroup(uiState = uiState, selectedCard = selectedCard, compact = compact, callbacks = callbacks)
    }
}

@Composable
private fun HomeFooterStartGroup(
    uiState: HomeUiState,
    compact: Boolean,
    callbacks: HomeCallbacks,
) {
    val tab = uiState.focusState.tab
    Row(
        horizontalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (uiState.isMoveMode) {
            VelaTouchPill(label = "◀", compact = compact, onClick = callbacks.onMoveLeft)
            VelaTouchPill(label = "▶", compact = compact, onClick = callbacks.onMoveRight)
        } else {
            if (tab == VelaTab.GAMES || tab == VelaTab.LIBRARY) {
                VelaTouchPill(
                    label = stringResource(R.string.home_hint_categories),
                    glyph = VelaActionGlyph.CATEGORIES,
                    compact = compact,
                    onClick = callbacks.onOpenCategories,
                )
            }
            VelaTouchPill(
                label = stringResource(R.string.settings_title),
                glyph = VelaActionGlyph.SETTINGS,
                compact = compact,
                onClick = callbacks.onOpenSettings,
            )
        }
    }
}

@Composable
private fun HomeFooterEndGroup(
    uiState: HomeUiState,
    selectedCard: HomeRowCard?,
    compact: Boolean,
    callbacks: HomeCallbacks,
) {
    val tab = uiState.focusState.tab
    Row(
        horizontalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (uiState.isMoveMode) {
            VelaTouchPill(
                label = stringResource(R.string.home_hint_done),
                glyph = VelaActionGlyph.CONFIRM,
                primary = true,
                compact = compact,
                onClick = callbacks.onExitMoveMode,
            )
        } else {
            if (selectedCard is HomeRowCard.AppCard && tab != VelaTab.MEDIA) {
                VelaTouchPill(
                    label = stringResource(R.string.home_hint_options),
                    glyph = VelaActionGlyph.OPTIONS,
                    compact = compact,
                    onClick = callbacks.onOpenOptions,
                )
            }
            if (selectedCard != null && tab != VelaTab.MEDIA) {
                VelaTouchPill(
                    label = stringResource(R.string.home_hint_launch),
                    glyph = VelaActionGlyph.CONFIRM,
                    primary = true,
                    compact = compact,
                    onClick = { callbacks.onActivateCard(selectedCard) },
                )
            }
        }
    }
}

@Composable
private fun EmptySystemTabView(
    systemId: org.medhatk.vela.emulation.EmulatedSystemId,
    onSettingsIntent: (org.medhatk.vela.ui.settings.SettingsIntent) -> Unit,
) {
    val theme = VelaTheme.spec
    val spec = org.medhatk.vela.emulation.EmulatorCoreRegistry.bySystem(systemId)
    val exts = spec.supportedExtensions.joinToString(", ") { ".$it" }
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "${spec.shortBadge} · ${spec.coreDisplayName}",
                color = theme.ink.textPrimary,
                style = VelaTheme.typography.headline,
            )
            Text(
                text = stringResource(R.string.emu_core_meta, 0, exts),
                color = theme.ink.textSecondary,
                style = VelaTheme.typography.body,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                VelaTouchPill(
                    label = stringResource(R.string.emu_rom_select_folder),
                    glyph = VelaActionGlyph.CATEGORIES,
                    primary = true,
                    onClick = { onSettingsIntent(org.medhatk.vela.ui.settings.SettingsIntent.PickRomFolder(systemId)) },
                )
                VelaTouchPill(
                    label = stringResource(R.string.emu_rom_add_file),
                    glyph = VelaActionGlyph.CONFIRM,
                    onClick = { onSettingsIntent(org.medhatk.vela.ui.settings.SettingsIntent.AddSingleRom(systemId)) },
                )
            }
        }
    }
}

private const val TAB_SWIPE_THRESHOLD_PX = 96f
private const val CONTROL_CENTER_SWIPE_PX = 64f
private const val GAME_PREVIEW_DWELL_MS = 900L
private val COMPACT_HEIGHT_BREAKPOINT = 500.dp
