package org.medhatk.vela.ui.home

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import org.medhatk.vela.core.input.VelaTab
import org.medhatk.vela.core.theme.VelaThemeId
import org.medhatk.vela.domain.HomeRowCard
import org.medhatk.vela.domain.LaunchItem

data class HomeCallbacks(
    val loadIcon: (LaunchItem) -> ImageBitmap?,
    val loadAccent: (LaunchItem) -> Color?,
    val onSelectTab: (VelaTab) -> Unit,
    val onSelectIndex: (Int) -> Unit,
    val onActivateCard: (HomeRowCard) -> Unit,
    val onOpenOptions: () -> Unit,
    val onSelectOption: (ItemOptionAction) -> Unit,
    val onDismissOptions: () -> Unit,
    val onExitMoveMode: () -> Unit,
    val onSelectTheme: (VelaThemeId) -> Unit,
    val onToggleThemeStrip: () -> Unit,
    val onDismissError: () -> Unit,
)
