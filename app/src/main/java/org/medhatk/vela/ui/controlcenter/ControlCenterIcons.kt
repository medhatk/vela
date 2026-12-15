@file:Suppress("MatchingDeclarationName")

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

internal enum class QuickTileIcon(val vector: ImageVector) {
    WIFI(Icons.Rounded.Wifi),
    BLUETOOTH(Icons.Rounded.Bluetooth),
    SOUND(Icons.AutoMirrored.Rounded.VolumeUp),
    THEMES(Icons.Rounded.Palette),
    STANDBY(Icons.Rounded.Bedtime),
    LAUNCHER_SETTINGS(Icons.Rounded.Settings),
    SYSTEM_SETTINGS(Icons.Rounded.Tune),
    LOCK(Icons.Rounded.Lock),
    SCREENSHOT(Icons.Rounded.Screenshot),
    BRIGHTNESS(Icons.Rounded.LightMode),
}

@Composable
internal fun QuickTileGlyph(
    icon: QuickTileIcon,
    tint: Color,
    size: Dp = 20.dp,
) {
    Icon(
        imageVector = icon.vector,
        contentDescription = null,
        tint = tint,
        modifier = Modifier.size(size),
    )
}
