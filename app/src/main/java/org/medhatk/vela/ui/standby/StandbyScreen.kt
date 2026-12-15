package org.medhatk.vela.ui.standby

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.text.format.DateFormat
import android.view.WindowManager
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import org.medhatk.vela.R
import org.medhatk.vela.core.theme.VelaTheme
import org.medhatk.vela.data.SystemStatusSnapshot
import org.medhatk.vela.domain.AudioTrack
import org.medhatk.vela.domain.ClockFormatMode
import org.medhatk.vela.domain.NowPlayingState
import org.medhatk.vela.ui.media.TransportButton

private val STANDBY_SPLIT_BREAKPOINT = 680.dp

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
    val onSeekTo: (Long) -> Unit = {},
    val onOpenMusic: () -> Unit = {},
    val loadTrackArt: (AudioTrack) -> ImageBitmap? = { null },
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
    val primaryInk = if (state.lowPowerMode) Color.White.copy(alpha = 0.62f) else theme.ink.textPrimary
    val secondaryInk = if (state.lowPowerMode) Color.White.copy(alpha = 0.38f) else theme.ink.textSecondary

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .then(bgModifier)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = callbacks.onWake,
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 28.dp, vertical = 22.dp),
    ) {
        val hasTrack = state.nowPlaying.currentTrack != null
        val wideSplit = maxWidth >= STANDBY_SPLIT_BREAKPOINT && hasTrack
        val driftModifier = Modifier
            .align(Alignment.Center)
            .offset(x = shiftX.dp, y = shiftY.dp)
            .padding(bottom = 44.dp)

        StandbyMainStage(
            state = state,
            clockText = clockText,
            dateText = dateText,
            primaryInk = primaryInk,
            secondaryInk = secondaryInk,
            hasTrack = hasTrack,
            wideSplit = wideSplit,
            callbacks = callbacks,
            modifier = driftModifier,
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
private fun StandbyMainStage(
    state: StandbyUiState,
    clockText: String,
    dateText: String,
    primaryInk: Color,
    secondaryInk: Color,
    hasTrack: Boolean,
    wideSplit: Boolean,
    callbacks: StandbyCallbacks,
    modifier: Modifier = Modifier,
) {
    if (wideSplit) {
        Row(
            modifier = modifier.widthIn(max = 900.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(44.dp),
        ) {
            StandbyClockInfo(
                state = state,
                clockText = clockText,
                dateText = dateText,
                primaryInk = primaryInk,
                secondaryInk = secondaryInk,
                wideLayout = true,
                modifier = Modifier.weight(1f),
            )
            StandbyMusicCard(
                nowPlaying = state.nowPlaying,
                lowPowerMode = state.lowPowerMode,
                wideLayout = true,
                callbacks = callbacks,
            )
        }
    } else {
        Column(
            modifier = modifier,
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(22.dp),
        ) {
            StandbyClockInfo(
                state = state,
                clockText = clockText,
                dateText = dateText,
                primaryInk = primaryInk,
                secondaryInk = secondaryInk,
                wideLayout = false,
            )
            if (hasTrack) {
                StandbyMusicCard(
                    nowPlaying = state.nowPlaying,
                    lowPowerMode = state.lowPowerMode,
                    wideLayout = false,
                    callbacks = callbacks,
                )
            }
        }
    }
}

@Suppress("LongParameterList")
@Composable
private fun StandbyClockInfo(
    state: StandbyUiState,
    clockText: String,
    dateText: String,
    primaryInk: Color,
    secondaryInk: Color,
    wideLayout: Boolean,
    modifier: Modifier = Modifier,
) {
    val alignment = if (wideLayout) Alignment.Start else Alignment.CenterHorizontally
    Column(modifier = modifier, horizontalAlignment = alignment) {
        Text(
            text = clockText,
            color = primaryInk,
            style = VelaTheme.typography.titleLarge.copy(
                fontSize = if (wideLayout) 74.sp else 64.sp,
                lineHeight = if (wideLayout) 80.sp else 70.sp,
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = "tnum",
            ),
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(text = dateText, color = secondaryInk, style = VelaTheme.typography.titleLarge)
        if (state.status.batteryPercent >= 0) {
            Spacer(modifier = Modifier.height(12.dp))
            StandbyBatteryPill(
                percent = state.status.batteryPercent,
                isCharging = state.status.isCharging,
                lowPowerMode = state.lowPowerMode,
                secondaryInk = secondaryInk,
            )
        }
    }
}

@Composable
private fun StandbyBatteryPill(
    percent: Int,
    isCharging: Boolean,
    lowPowerMode: Boolean,
    secondaryInk: Color,
) {
    val theme = VelaTheme.spec
    val batteryLabel = stringResource(if (isCharging) R.string.standby_charging else R.string.standby_battery, percent)
    val batteryTint = if (isCharging && !lowPowerMode) theme.ink.ok else secondaryInk
    val pillBg = if (lowPowerMode) Color.White.copy(alpha = 0.06f) else theme.surface.panel.copy(alpha = 0.60f)
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(pillBg)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(
            imageVector = if (isCharging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryStd,
            contentDescription = null,
            tint = batteryTint,
            modifier = Modifier.size(16.dp),
        )
        Text(
            text = batteryLabel,
            color = batteryTint,
            style = VelaTheme.typography.label.copy(fontFeatureSettings = "tnum"),
        )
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
