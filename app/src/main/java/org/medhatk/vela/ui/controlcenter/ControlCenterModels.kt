package org.medhatk.vela.ui.controlcenter

import org.medhatk.vela.data.SystemControlSnapshot
import org.medhatk.vela.data.SystemPanelTarget
import org.medhatk.vela.domain.NowPlayingState

/**
 * Controls which optional Control Center entries are shown.
 * Every visible entry must perform a real action; entries whose screens or opt-in
 * services are not yet active stay hidden.
 */
data class ControlCenterCapabilities(
    val showStandby: Boolean = false,
    val showLauncherSettings: Boolean = false,
    val showLockScreen: Boolean = false,
    val showScreenshot: Boolean = false,
)

data class ControlCenterState(
    val snapshot: SystemControlSnapshot = SystemControlSnapshot(),
    val nowPlaying: NowPlayingState = NowPlayingState(),
    val capabilities: ControlCenterCapabilities = ControlCenterCapabilities(),
)

data class ControlCenterCallbacks(
    val onDismiss: () -> Unit,
    val onSetVolume: (Float) -> Unit,
    val onSetBrightness: (Float) -> Unit,
    val onOpenSystemPanel: (SystemPanelTarget) -> Unit,
    val onOpenThemes: () -> Unit,
    val onOpenMusic: () -> Unit,
    val onTogglePlayPause: () -> Unit,
    val onSkipPrevious: () -> Unit,
    val onSkipNext: () -> Unit,
    val onOpenStandby: () -> Unit = {},
    val onOpenLauncherSettings: () -> Unit = {},
    val onLockScreen: () -> Unit = {},
    val onTakeScreenshot: () -> Unit = {},
)
