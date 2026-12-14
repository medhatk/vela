package org.medhatk.vela.ui.standby

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.text.format.DateFormat
import android.view.WindowManager
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import org.medhatk.vela.R
import org.medhatk.vela.core.theme.VelaTheme
import org.medhatk.vela.data.SystemStatusSnapshot
import org.medhatk.vela.domain.ClockFormatMode
import org.medhatk.vela.domain.NowPlayingState
import org.medhatk.vela.ui.media.TransportButton

data class StandbyUiState(
    val status: SystemStatusSnapshot,
    val nowPlaying: NowPlayingState,
    val clockFormatMode: ClockFormatMode,
    val lowPowerMode: Boolean,
    val showLockOption: Boolean = false,
)

data class StandbyCallbacks(
    val onWake: () -> Unit,
    val onToggleLowPower: () -> Unit,
    val onTogglePlayPause: () -> Unit,
    val onSkipPrevious: () -> Unit,
    val onSkipNext: () -> Unit,
    val onLockScreen: () -> Unit = {},
)

@Composable
internal fun StandbyScreen(
    state: StandbyUiState,
    callbacks: StandbyCallbacks,
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val systemIs24Hour = remember(context) { DateFormat.is24HourFormat(context) }
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    StandbyWindowEffect(activity = activity, lowPowerMode = state.lowPowerMode)

    // Minute-aligned clock tick: wakes only once per minute for low thermal/battery impact.
    LaunchedEffect(Unit) {
        while (true) {
            delay(StandbyHelpers.millisUntilNextMinute(nowMillis))
            nowMillis = System.currentTimeMillis()
        }
    }

    val minuteIndex = nowMillis / 60_000L
    val (shiftX, shiftY) = StandbyHelpers.burnInOffsetDp(minuteIndex)
    val clockText = StandbyHelpers.formatClock(nowMillis, state.clockFormatMode, systemIs24Hour)
    val dateText = StandbyHelpers.formatDate(nowMillis)

    StandbyContent(
        state = state,
        clockText = clockText,
        dateText = dateText,
        shiftX = shiftX,
        shiftY = shiftY,
        callbacks = callbacks,
    )
}

@Composable
private fun StandbyWindowEffect(activity: Activity?, lowPowerMode: Boolean) {
    DisposableEffect(activity) {
        val window = activity?.window
        val priorBrightness = window?.attributes?.screenBrightness
            ?: WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            if (window != null) {
                window.attributes = window.attributes.apply { screenBrightness = priorBrightness }
            }
        }
    }
    LaunchedEffect(activity, lowPowerMode) {
        val window = activity?.window ?: return@LaunchedEffect
        val target = StandbyHelpers.targetWindowBrightness(lowPowerMode)
        window.attributes = window.attributes.apply { screenBrightness = target }
    }
}

@Suppress("LongParameterList")
@Composable
private fun StandbyContent(
    state: StandbyUiState,
    clockText: String,
    dateText: String,
    shiftX: Float,
    shiftY: Float,
    callbacks: StandbyCallbacks,
) {
    val theme = VelaTheme.spec
    val bgModifier = if (state.lowPowerMode) {
        Modifier.background(Color.Black)
    } else {
        Modifier.background(
            Brush.verticalGradient(
                listOf(theme.backdrop.top.copy(alpha = 0.98f), theme.backdrop.bottom.copy(alpha = 0.98f)),
            ),
        )
    }
    val primaryInk = if (state.lowPowerMode) Color.White.copy(alpha = 0.56f) else theme.ink.textPrimary
    val secondaryInk = if (state.lowPowerMode) Color.White.copy(alpha = 0.36f) else theme.ink.textSecondary

    Box(
        modifier = Modifier
            .fillMaxSize()
            .then(bgModifier)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = callbacks.onWake,
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(24.dp),
    ) {
        StandbyClockCluster(
            state = state,
            clockText = clockText,
            dateText = dateText,
            primaryInk = primaryInk,
            secondaryInk = secondaryInk,
            callbacks = callbacks,
            modifier = Modifier
                .align(Alignment.Center)
                .offset(x = shiftX.dp, y = shiftY.dp),
        )
        StandbyBottomBar(
            lowPowerMode = state.lowPowerMode,
            showLockOption = state.showLockOption,
            secondaryInk = secondaryInk,
            callbacks = callbacks,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}

@Suppress("LongParameterList")
@Composable
private fun StandbyClockCluster(
    state: StandbyUiState,
    clockText: String,
    dateText: String,
    primaryInk: Color,
    secondaryInk: Color,
    callbacks: StandbyCallbacks,
    modifier: Modifier = Modifier,
) {
    val theme = VelaTheme.spec
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = clockText,
            color = primaryInk,
            style = VelaTheme.typography.titleLarge.copy(
                fontSize = 64.sp,
                lineHeight = 70.sp,
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = "tnum",
            ),
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(text = dateText, color = secondaryInk, style = VelaTheme.typography.titleLarge)
        if (state.status.batteryPercent >= 0) {
            Spacer(modifier = Modifier.height(8.dp))
            val batteryLabel = if (state.status.isCharging) {
                stringResource(R.string.standby_charging, state.status.batteryPercent)
            } else {
                stringResource(R.string.standby_battery, state.status.batteryPercent)
            }
            Text(
                text = batteryLabel,
                color = if (state.status.isCharging && !state.lowPowerMode) theme.ink.ok else secondaryInk,
                style = VelaTheme.typography.label,
            )
        }
        state.nowPlaying.currentTrack?.let {
            Spacer(modifier = Modifier.height(22.dp))
            StandbyMusicControls(
                nowPlaying = state.nowPlaying,
                lowPowerMode = state.lowPowerMode,
                callbacks = callbacks,
            )
        }
    }
}

@Composable
private fun StandbyMusicControls(
    nowPlaying: NowPlayingState,
    lowPowerMode: Boolean,
    callbacks: StandbyCallbacks,
) {
    val track = nowPlaying.currentTrack ?: return
    val theme = VelaTheme.spec
    val shape = RoundedCornerShape(14.dp)
    val panelBg = if (lowPowerMode) Color(0xFF0E0E10) else theme.surface.panel.copy(alpha = 0.85f)

    Row(
        modifier = Modifier
            .widthIn(max = 360.dp)
            .clip(shape)
            .background(panelBg)
            .border(1.dp, theme.surface.border, shape)
            .clickable(enabled = false) {}
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = track.title,
                color = if (lowPowerMode) Color.White.copy(alpha = 0.65f) else theme.ink.textPrimary,
                style = VelaTheme.typography.label,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = track.artist,
                color = if (lowPowerMode) Color.White.copy(alpha = 0.40f) else theme.ink.textSecondary,
                style = VelaTheme.typography.badge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        TransportButton(label = "⏮", onClick = callbacks.onSkipPrevious)
        TransportButton(
            label = if (nowPlaying.isPlaying) "⏸" else "▶",
            active = !lowPowerMode,
            onClick = callbacks.onTogglePlayPause,
        )
        TransportButton(label = "⏭", onClick = callbacks.onSkipNext)
    }
}

@Composable
private fun StandbyBottomBar(
    lowPowerMode: Boolean,
    showLockOption: Boolean,
    secondaryInk: Color,
    callbacks: StandbyCallbacks,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TransportButton(
            label = stringResource(R.string.standby_low_power),
            active = lowPowerMode,
            onClick = callbacks.onToggleLowPower,
        )
        if (showLockOption) {
            TransportButton(
                label = stringResource(R.string.control_center_lock),
                onClick = callbacks.onLockScreen,
            )
        }
        Text(
            text = stringResource(R.string.standby_wake_hint),
            color = secondaryInk,
            style = VelaTheme.typography.badge,
        )
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
