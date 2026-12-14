package org.medhatk.vela.ui.controlcenter

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.medhatk.vela.R
import org.medhatk.vela.core.theme.VelaMotionTokens
import org.medhatk.vela.core.theme.VelaTheme
import org.medhatk.vela.core.ui.velaPressScale
import org.medhatk.vela.data.SystemControlMath
import org.medhatk.vela.data.SystemControlSnapshot
import org.medhatk.vela.data.SystemPanelTarget
import org.medhatk.vela.domain.NowPlayingState
import org.medhatk.vela.ui.media.TransportButton
import kotlin.math.roundToInt

@Composable
internal fun ControlCenterSheet(
    state: ControlCenterState,
    callbacks: ControlCenterCallbacks,
) {
    val theme = VelaTheme.spec
    val shape = RoundedCornerShape(22.dp)
    var dragAccum by remember { mutableFloatStateOf(0f) }
    val animatedDragY by animateFloatAsState(
        targetValue = dragAccum.coerceAtMost(0f),
        animationSpec = VelaMotionTokens.fluidSpring(stiffness = 520f),
        label = "ccDragY",
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.56f))
            .clickable(onClick = callbacks.onDismiss)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .padding(horizontal = 20.dp, vertical = 14.dp)
                .widthIn(max = 600.dp)
                .fillMaxWidth()
                .graphicsLayer { translationY = animatedDragY }
                .clip(shape)
                .background(theme.surface.panelDeep.copy(alpha = 0.96f))
                .border(1.dp, theme.surface.borderHighlight, shape)
                .clickable(enabled = false) {}
                .pointerInput(callbacks.onDismiss) {
                    detectVerticalDragGestures(
                        onDragStart = { dragAccum = 0f },
                        onVerticalDrag = { _, delta -> dragAccum = (dragAccum + delta).coerceAtMost(0f) },
                        onDragEnd = {
                            if (dragAccum < -DISMISS_SWIPE_PX) callbacks.onDismiss()
                            dragAccum = 0f
                        },
                        onDragCancel = { dragAccum = 0f },
                    )
                }
                .verticalScroll(rememberScrollState())
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            ControlCenterHeader(onDismiss = callbacks.onDismiss)
            ControlCenterMusicCard(nowPlaying = state.nowPlaying, callbacks = callbacks)
            ControlCenterSlidersCard(snapshot = state.snapshot, callbacks = callbacks)
            ControlCenterActionsGrid(capabilities = state.capabilities, callbacks = callbacks)
        }
    }
}

@Composable
private fun ControlCenterHeader(onDismiss: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.control_center_title),
            color = VelaTheme.spec.ink.textPrimary,
            style = VelaTheme.typography.titleLarge,
        )
        TransportButton(label = stringResource(R.string.media_close), onClick = onDismiss)
    }
}

@Composable
private fun ControlCenterMusicCard(
    nowPlaying: NowPlayingState,
    callbacks: ControlCenterCallbacks,
) {
    val theme = VelaTheme.spec
    val shape = RoundedCornerShape(12.dp)
    val track = nowPlaying.currentTrack

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(theme.surface.panel)
            .border(1.dp, theme.surface.border, shape)
            .padding(12.dp),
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
private fun ControlCenterSlidersCard(
    snapshot: SystemControlSnapshot,
    callbacks: ControlCenterCallbacks,
) {
    val theme = VelaTheme.spec
    val shape = RoundedCornerShape(12.dp)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(theme.surface.panel)
            .border(1.dp, theme.surface.border, shape)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        LabeledSlider(
            label = stringResource(R.string.control_center_volume),
            valueText = "${snapshot.volumePercent}%",
            value = snapshot.volumeFraction,
            valueRange = 0f..1f,
            onValueChange = callbacks.onSetVolume,
        )
        LabeledSlider(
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

@Composable
private fun LabeledSlider(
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
        ) {
            Text(text = label, color = theme.ink.textPrimary, style = VelaTheme.typography.label)
            Text(
                text = valueText,
                color = theme.ink.textSecondary,
                style = VelaTheme.typography.label.copy(fontFeatureSettings = "tnum"),
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            valueRange = valueRange,
            onValueChange = onValueChange,
            colors = SliderDefaults.colors(
                thumbColor = theme.ink.accent,
                activeTrackColor = theme.ink.accent,
                inactiveTrackColor = theme.surface.border,
            ),
            modifier = Modifier.height(42.dp),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ControlCenterActionsGrid(
    capabilities: ControlCenterCapabilities,
    callbacks: ControlCenterCallbacks,
) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ActionTile(
            label = stringResource(R.string.control_center_wifi),
            onClick = { callbacks.onOpenSystemPanel(SystemPanelTarget.WIFI) },
        )
        ActionTile(
            label = stringResource(R.string.control_center_bluetooth),
            onClick = { callbacks.onOpenSystemPanel(SystemPanelTarget.BLUETOOTH) },
        )
        ActionTile(
            label = stringResource(R.string.control_center_sound_panel),
            onClick = { callbacks.onOpenSystemPanel(SystemPanelTarget.VOLUME) },
        )
        ActionTile(
            label = stringResource(R.string.control_center_themes),
            onClick = callbacks.onOpenThemes,
        )
        ActionTile(
            label = stringResource(R.string.control_center_system_settings),
            onClick = { callbacks.onOpenSystemPanel(SystemPanelTarget.SYSTEM_SETTINGS) },
        )
        if (capabilities.showStandby) {
            ActionTile(label = stringResource(R.string.control_center_standby), onClick = callbacks.onOpenStandby)
        }
        if (capabilities.showLauncherSettings) {
            ActionTile(
                label = stringResource(R.string.control_center_launcher_settings),
                onClick = callbacks.onOpenLauncherSettings,
            )
        }
        if (capabilities.showLockScreen) {
            ActionTile(label = stringResource(R.string.control_center_lock), onClick = callbacks.onLockScreen)
        }
        if (capabilities.showScreenshot) {
            ActionTile(
                label = stringResource(R.string.control_center_screenshot),
                onClick = callbacks.onTakeScreenshot,
            )
        }
    }
}

@Composable
private fun ActionTile(
    label: String,
    onClick: () -> Unit,
) {
    val theme = VelaTheme.spec
    val shape = RoundedCornerShape(14.dp)
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .defaultMinSize(minWidth = 136.dp, minHeight = 52.dp)
            .velaPressScale(interaction)
            .clip(shape)
            .background(theme.surface.panel)
            .border(1.dp, theme.surface.border, shape)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = theme.ink.textPrimary,
            style = VelaTheme.typography.label,
        )
    }
}

private const val DISMISS_SWIPE_PX = 72f
