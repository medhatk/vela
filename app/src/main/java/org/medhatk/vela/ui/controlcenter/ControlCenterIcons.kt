package org.medhatk.vela.ui.controlcenter

import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Screenshot
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

internal enum class QuickTileIcon {
    WIFI,
    BLUETOOTH,
    SOUND,
    THEMES,
    STANDBY,
    LAUNCHER_SETTINGS,
    SYSTEM_SETTINGS,
    LOCK,
    SCREENSHOT,
    BRIGHTNESS,
}

@Composable
internal fun QuickTileGlyph(
    icon: QuickTileIcon,
    tint: Color,
    size: Dp = 20.dp,
) {
    Icon(
        imageVector = icon.toRoundedVector(),
        contentDescription = null,
        tint = tint,
        modifier = Modifier.size(size),
    )
}

private fun QuickTileIcon.toRoundedVector(): ImageVector = when (this) {
    QuickTileIcon.WIFI -> Icons.Rounded.Wifi
    QuickTileIcon.BLUETOOTH -> Icons.Rounded.Bluetooth
    QuickTileIcon.SOUND -> Icons.AutoMirrored.Rounded.VolumeUp
    QuickTileIcon.THEMES -> Icons.Rounded.Palette
    QuickTileIcon.STANDBY -> Icons.Rounded.Bedtime
    QuickTileIcon.LAUNCHER_SETTINGS -> Icons.Rounded.Settings
    QuickTileIcon.SYSTEM_SETTINGS -> Icons.Rounded.Tune
    QuickTileIcon.LOCK -> Icons.Rounded.Lock
    QuickTileIcon.SCREENSHOT -> Icons.Rounded.Screenshot
    QuickTileIcon.BRIGHTNESS -> Icons.Rounded.LightMode
}
