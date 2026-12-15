package org.medhatk.vela.ui.controlcenter

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.medhatk.vela.R
import org.medhatk.vela.core.theme.VelaMotionTokens
import org.medhatk.vela.core.theme.VelaTheme
import org.medhatk.vela.core.ui.VelaActionGlyph
import org.medhatk.vela.core.ui.VelaControlSlider
import org.medhatk.vela.core.ui.VelaIconPillButton
import org.medhatk.vela.core.ui.velaCardHalo
import org.medhatk.vela.core.ui.velaPressScale
import org.medhatk.vela.data.SystemControlMath
import org.medhatk.vela.data.SystemControlSnapshot
import org.medhatk.vela.data.SystemPanelTarget
import org.medhatk.vela.domain.NowPlayingState
import org.medhatk.vela.ui.media.TransportButton
import kotlin.math.roundToInt

private data class QuickTileSpec(
    val icon: QuickTileIcon,
    val labelRes: Int,
    val accentTint: Boolean = false,
    val onClick: () -> Unit,
)

@Composable
internal fun ControlCenterSheet(
    visible: Boolean,
    state: ControlCenterState,
    callbacks: ControlCenterCallbacks,
) {
    val reduceMotion = VelaTheme.reduceMotion
    val openMs = VelaMotionTokens.durationMillis(VelaMotionTokens.DRAWER_OPEN_DURATION_MS, reduceMotion)
    val closeMs = VelaMotionTokens.durationMillis(VelaMotionTokens.DRAWER_CLOSE_DURATION_MS, reduceMotion)
    val scrimEnter = fadeIn(tween(openMs, easing = VelaMotionTokens.EaseDrawer))
    val scrimExit = fadeOut(tween(closeMs, easing = VelaMotionTokens.EaseOut))
    val origin = TransformOrigin(0.5f, 0f)
    val closeFloatSpec = tween<Float>(closeMs, easing = VelaMotionTokens.EaseOut)
    val panelEnter = if (reduceMotion) {
        scrimEnter
    } else {
        slideInVertically(VelaMotionTokens.iosOffsetSpring(stiffness = 480f)) { -it / 5 } +
            scaleIn(
                animationSpec = VelaMotionTokens.iosSnappySpring(stiffness = 500f),
                initialScale = 0.94f,
                transformOrigin = origin,
            ) +
            scrimEnter
    }
    val panelExit = if (reduceMotion) {
        scrimExit
    } else {
        slideOutVertically(tween(closeMs, easing = VelaMotionTokens.EaseOut)) { -it / 5 } +
            scaleOut(closeFloatSpec, targetScale = 0.96f, transformOrigin = origin) +
            scrimExit
    }

    var dragAccum by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(visible) { if (visible) dragAccum = 0f }
    val animatedDragY by animateFloatAsState(
        targetValue = dragAccum.coerceAtMost(0f),
        animationSpec = VelaMotionTokens.iosSnappySpring(stiffness = 580f),
        label = "ccDragY",
    )

    AnimatedVisibility(visible = visible, enter = scrimEnter, exit = scrimExit) {
        val dragFraction = (-animatedDragY / DRAG_FADE_RANGE_PX).coerceIn(0f, 0.7f)
        val backdropInteraction = remember { MutableInteractionSource() }
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = (0.56f * (1f - dragFraction)).coerceAtLeast(0.05f)))
                .clickable(interactionSource = backdropInteraction, indication = null, onClick = callbacks.onDismiss)
                .windowInsetsPadding(WindowInsets.safeDrawing),
            contentAlignment = Alignment.TopCenter,
        ) {
            val isCompactLandscape = maxWidth >= 600.dp && maxHeight < 500.dp
            ControlCenterPanelBody(
                state = state,
                callbacks = callbacks,
                isCompactLandscape = isCompactLandscape,
                animatedDragY = animatedDragY,
                onDragChange = { delta -> dragAccum = (dragAccum + delta).coerceAtMost(0f) },
                onDragFinish = {
                    if (dragAccum < -DISMISS_SWIPE_PX) callbacks.onDismiss()
                    dragAccum = 0f
                },
                modifier = Modifier.animateEnterExit(enter = panelEnter, exit = panelExit),
            )
        }
    }
}

@Composable
private fun ControlCenterPanelBody(
    state: ControlCenterState,
    callbacks: ControlCenterCallbacks,
    isCompactLandscape: Boolean,
    animatedDragY: Float,
    onDragChange: (Float) -> Unit,
    onDragFinish: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val theme = VelaTheme.spec
    val shape = RoundedCornerShape(if (isCompactLandscape) 20.dp else 24.dp)
    val panelInteraction = remember { MutableInteractionSource() }

    Column(
        modifier = modifier
            .padding(
                horizontal = if (isCompactLandscape) 16.dp else 20.dp,
                vertical = if (isCompactLandscape) 8.dp else 12.dp,
            )
            .widthIn(max = if (isCompactLandscape) 780.dp else 580.dp)
            .fillMaxWidth()
            .graphicsLayer { translationY = animatedDragY }
            .velaCardHalo(focused = true, cornerRadius = if (isCompactLandscape) 20.dp else 24.dp)
            .clip(shape)
            .background(theme.surface.panelDeep.copy(alpha = 0.94f))
            .clickable(interactionSource = panelInteraction, indication = null) {}
            .pointerInput(callbacks.onDismiss) {
                detectVerticalDragGestures(
                    onVerticalDrag = { _, delta -> onDragChange(delta) },
                    onDragEnd = onDragFinish,
                    onDragCancel = onDragFinish,
                )
            }
            .verticalScroll(rememberScrollState())
            .padding(
                horizontal = if (isCompactLandscape) 16.dp else 18.dp,
                vertical = if (isCompactLandscape) 10.dp else 16.dp,
            ),
        verticalArrangement = Arrangement.spacedBy(if (isCompactLandscape) 8.dp else 12.dp),
    ) {
        ControlCenterHeader(compact = isCompactLandscape, onDismiss = callbacks.onDismiss)
        if (isCompactLandscape) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Column(
                    modifier = Modifier.weight(1.15f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ControlCenterQuickTiles(capabilities = state.capabilities, callbacks = callbacks, compact = true)
                }
                Column(
                    modifier = Modifier.weight(0.85f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ControlCenterSlidersCard(snapshot = state.snapshot, callbacks = callbacks, compact = true)
                    ControlCenterMusicCard(nowPlaying = state.nowPlaying, callbacks = callbacks)
                }
            }
        } else {
            ControlCenterQuickTiles(capabilities = state.capabilities, callbacks = callbacks, compact = false)
            ControlCenterSlidersCard(snapshot = state.snapshot, callbacks = callbacks, compact = false)
            ControlCenterMusicCard(nowPlaying = state.nowPlaying, callbacks = callbacks)
        }
        ControlCenterDragHandle()
    }
}

@Composable
private fun ControlCenterHeader(compact: Boolean, onDismiss: () -> Unit) {
    val theme = VelaTheme.spec
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(theme.ink.accent),
            )
            Text(
                text = stringResource(R.string.control_center_title),
                color = theme.ink.textPrimary,
                style = if (compact) VelaTheme.typography.titleMedium else VelaTheme.typography.titleLarge,
            )
        }
        VelaIconPillButton(
            glyph = VelaActionGlyph.CLOSE,
            contentDesc = stringResource(R.string.media_close),
            compact = compact,
            onClick = onDismiss,
        )
    }
}

@Composable
private fun ControlCenterQuickTiles(
    capabilities: ControlCenterCapabilities,
    callbacks: ControlCenterCallbacks,
    compact: Boolean,
) {
    val connectivityRow = listOf(
        QuickTileSpec(QuickTileIcon.WIFI, R.string.control_center_wifi) {
            callbacks.onOpenSystemPanel(SystemPanelTarget.WIFI)
        },
        QuickTileSpec(QuickTileIcon.BLUETOOTH, R.string.control_center_bluetooth) {
            callbacks.onOpenSystemPanel(SystemPanelTarget.BLUETOOTH)
        },
        QuickTileSpec(QuickTileIcon.SOUND, R.string.control_center_sound_panel) {
            callbacks.onOpenSystemPanel(SystemPanelTarget.VOLUME)
        },
    )
    Column(verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp)) {
        UniformTileRow(tiles = connectivityRow, compact = compact)
        buildSecondaryQuickTileRows(capabilities, callbacks).forEach { row ->
            UniformTileRow(tiles = row, compact = compact)
        }
    }
}

private fun buildSecondaryQuickTileRows(
    capabilities: ControlCenterCapabilities,
    callbacks: ControlCenterCallbacks,
): List<List<QuickTileSpec>> {
    val launcherRow = buildList {
        add(QuickTileSpec(QuickTileIcon.THEMES, R.string.control_center_themes, true, callbacks.onOpenThemes))
        if (capabilities.showStandby) {
            add(QuickTileSpec(QuickTileIcon.STANDBY, R.string.control_center_standby, false, callbacks.onOpenStandby))
        }
        if (capabilities.showLauncherSettings) {
            add(
                QuickTileSpec(
                    QuickTileIcon.LAUNCHER_SETTINGS,
                    R.string.control_center_launcher_settings,
                    onClick = callbacks.onOpenLauncherSettings,
                ),
            )
        }
    }
    val deviceRow = buildList {
        add(
            QuickTileSpec(QuickTileIcon.SYSTEM_SETTINGS, R.string.control_center_system_settings) {
                callbacks.onOpenSystemPanel(SystemPanelTarget.SYSTEM_SETTINGS)
            },
        )
        if (capabilities.showLockScreen) {
            add(QuickTileSpec(QuickTileIcon.LOCK, R.string.control_center_lock, onClick = callbacks.onLockScreen))
        }
        if (capabilities.showScreenshot) {
            add(
                QuickTileSpec(
                    QuickTileIcon.SCREENSHOT,
                    R.string.control_center_screenshot,
                    onClick = callbacks.onTakeScreenshot,
                ),
            )
        }
    }
    return listOf(launcherRow, deviceRow)
}

@Composable
private fun UniformTileRow(tiles: List<QuickTileSpec>, compact: Boolean = false) {
    if (tiles.isEmpty()) return
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp),
    ) {
        tiles.forEach { tile ->
            QuickActionTile(spec = tile, compact = compact, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun QuickActionTile(
    spec: QuickTileSpec,
    compact: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val theme = VelaTheme.spec
    val shape = RoundedCornerShape(if (compact) 12.dp else 16.dp)
    val interaction = remember { MutableInteractionSource() }
    val bg = if (spec.accentTint) theme.ink.selectionFill else theme.surface.panel.copy(alpha = 0.72f)
    val fg = if (spec.accentTint) theme.ink.selectionInk else theme.ink.textPrimary

    Row(
        modifier = modifier
            .defaultMinSize(minHeight = if (compact) 40.dp else 56.dp)
            .velaPressScale(interaction)
            .clip(shape)
            .background(bg)
            .clickable(interactionSource = interaction, indication = null, onClick = spec.onClick)
            .padding(
                horizontal = if (compact) 10.dp else 12.dp,
                vertical = if (compact) 8.dp else 12.dp,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (compact) 7.dp else 10.dp),
    ) {
        QuickTileGlyph(
            icon = spec.icon,
            tint = if (spec.accentTint) fg else theme.ink.accent,
            size = if (compact) 16.dp else 19.dp,
        )
        Text(
            text = stringResource(spec.labelRes),
            color = fg,
            style = VelaTheme.typography.label,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ControlCenterSlidersCard(
    snapshot: SystemControlSnapshot,
    callbacks: ControlCenterCallbacks,
    compact: Boolean = false,
) {
    val theme = VelaTheme.spec
    val shape = RoundedCornerShape(if (compact) 14.dp else 16.dp)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(theme.surface.panel.copy(alpha = 0.72f))
            .padding(
                horizontal = if (compact) 12.dp else 14.dp,
                vertical = if (compact) 8.dp else 12.dp,
            ),
        verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 6.dp),
    ) {
        LabeledSlider(
            icon = QuickTileIcon.SOUND,
            label = stringResource(R.string.control_center_volume),
            valueText = "${snapshot.volumePercent}%",
            value = snapshot.volumeFraction,
            valueRange = 0f..1f,
            onValueChange = callbacks.onSetVolume,
        )
        LabeledSlider(
            icon = QuickTileIcon.BRIGHTNESS,
            label = stringResource(R.string.control_center_brightness),
            valueText = "${(snapshot.brightnessFraction * 100f).roundToInt()}%",
            value = snapshot.brightnessFraction,
            valueRange = SystemControlMath.MIN_BRIGHTNESS_FRACTION..1f,
            onValueChange = callbacks.onSetBrightness,
        )
        if (!snapshot.canWriteSystemBrightness) {
            Text(
                text = stringResource(R.string.control_center_brightness_window_hint),
                color = theme.ink.accent,
                style = VelaTheme.typography.badge,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { callbacks.onOpenSystemPanel(SystemPanelTarget.WRITE_SETTINGS_PERMISSION) }
                    .padding(vertical = 2.dp),
            )
        }
    }
}

@Suppress("LongParameterList")
@Composable
private fun LabeledSlider(
    icon: QuickTileIcon,
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
) {
    val theme = VelaTheme.spec
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                QuickTileGlyph(icon = icon, tint = theme.ink.textSecondary, size = 16.dp)
                Text(text = label, color = theme.ink.textPrimary, style = VelaTheme.typography.label)
            }
            Text(
                text = valueText,
                color = theme.ink.textSecondary,
                style = VelaTheme.typography.label.copy(fontFeatureSettings = "tnum"),
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        VelaControlSlider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            valueRange = valueRange,
            onValueChange = onValueChange,
            activeColor = theme.ink.accent,
            trackColor = theme.surface.border,
        )
    }
}

@Composable
private fun ControlCenterMusicCard(
    nowPlaying: NowPlayingState,
    callbacks: ControlCenterCallbacks,
) {
    val theme = VelaTheme.spec
    val shape = RoundedCornerShape(16.dp)
    val track = nowPlaying.currentTrack

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(theme.surface.panel.copy(alpha = 0.72f))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .clickable(onClick = callbacks.onOpenMusic),
        ) {
            Text(
                text = track?.title ?: stringResource(R.string.control_center_music_idle),
                color = theme.ink.textPrimary,
                style = VelaTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = track?.artist ?: stringResource(R.string.control_center_open_music),
                color = theme.ink.textSecondary,
                style = VelaTheme.typography.label,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (track != null) {
            TransportButton(label = "⏮", onClick = callbacks.onSkipPrevious)
            TransportButton(
                label = if (nowPlaying.isPlaying) "⏸" else "▶",
                active = true,
                onClick = callbacks.onTogglePlayPause,
            )
            TransportButton(label = "⏭", onClick = callbacks.onSkipNext)
        } else {
            TransportButton(
                label = stringResource(R.string.control_center_open_music),
                active = true,
                onClick = callbacks.onOpenMusic,
            )
        }
    }
}

@Composable
private fun ControlCenterDragHandle() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 2.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .width(42.dp)
                .height(4.dp)
                .clip(CircleShape)
                .background(VelaTheme.spec.surface.borderHighlight),
        )
    }
}

private const val DISMISS_SWIPE_PX = 72f
private const val DRAG_FADE_RANGE_PX = 260f
