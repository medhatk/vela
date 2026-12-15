package org.medhatk.vela.ui.home

import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Gamepad
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.PermMedia
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.StayCurrentLandscape
import androidx.compose.material.icons.rounded.VideogameAsset
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.medhatk.vela.core.input.VelaTab
import org.medhatk.vela.emulation.EmulatedSystemId

@Composable
internal fun TopBarTabIcon(
    tab: VelaTab,
    tint: Color,
    size: Dp = 18.dp,
) {
    Icon(
        imageVector = tab.toRoundedIcon(),
        contentDescription = null,
        tint = tint,
        modifier = Modifier.size(size),
    )
}

private fun VelaTab.toRoundedIcon(): ImageVector = when (this) {
    VelaTab.GAMES -> Icons.Rounded.SportsEsports
    is VelaTab.System -> systemId.toSystemTabIcon()
    VelaTab.APPS -> Icons.Rounded.Apps
    VelaTab.LIBRARY -> Icons.Rounded.GridView
    VelaTab.MEDIA -> Icons.Rounded.PermMedia
}

private fun EmulatedSystemId.toSystemTabIcon(): ImageVector = when (this) {
    EmulatedSystemId.PS1 -> Icons.Rounded.Album
    EmulatedSystemId.N64 -> Icons.Rounded.VideogameAsset
    EmulatedSystemId.GBA -> Icons.Rounded.Gamepad
    EmulatedSystemId.PSP -> Icons.Rounded.StayCurrentLandscape
    EmulatedSystemId.SNES -> Icons.Rounded.SportsEsports
}
