package org.medhatk.vela.ui.home

import androidx.compose.ui.graphics.ImageBitmap
import org.medhatk.vela.core.theme.VelaThemeId
import org.medhatk.vela.domain.LaunchItem

data class HomeCallbacks(
    val loadIcon: (LaunchItem) -> ImageBitmap?,
    val onSelectIndex: (Int) -> Unit,
    val onLaunch: (LaunchItem) -> Unit,
    val onSelectTheme: (VelaThemeId) -> Unit,
    val onToggleReduceMotion: () -> Unit,
    val onToggleConfirmSwap: () -> Unit,
    val onDismissError: () -> Unit,
)
