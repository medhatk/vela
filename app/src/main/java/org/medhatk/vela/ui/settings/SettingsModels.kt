package org.medhatk.vela.ui.settings

import org.medhatk.vela.core.theme.VelaThemeId
import org.medhatk.vela.domain.BatteryDisplayMode
import org.medhatk.vela.domain.ClockFormatMode

enum class SettingsPage {
    SYSTEM,
    LAUNCHER,
    THEME,
    LANGUAGE,
    ABOUT,
}

data class ExtrasStatus(
    val accessibilityActive: Boolean = false,
    val notificationListenerActive: Boolean = false,
)

sealed interface SettingsIntent {
    data class SetClockFormat(val mode: ClockFormatMode) : SettingsIntent
    data class SetSoundVolume(val level: Int) : SettingsIntent
    data class SetConfirmSwapped(val swapped: Boolean) : SettingsIntent
    data class SetReduceMotion(val enabled: Boolean) : SettingsIntent
    data class SetShowAllGames(val showAll: Boolean) : SettingsIntent
    data class SetBatteryDisplayMode(val mode: BatteryDisplayMode) : SettingsIntent
    data class SetShowStartupSequence(val enabled: Boolean) : SettingsIntent
    data class SetHideDuplicateApps(val enabled: Boolean) : SettingsIntent
    data class SetEnableGamePreviews(val enabled: Boolean) : SettingsIntent
    data class SelectTheme(val themeId: VelaThemeId) : SettingsIntent
    data object PickWallpaper : SettingsIntent
    data object ClearWallpaper : SettingsIntent
    data class SelectLanguage(val tag: String) : SettingsIntent
    data object OpenAccessibilitySettings : SettingsIntent
    data object OpenNotificationListenerSettings : SettingsIntent
    data object OpenFileManager : SettingsIntent
}
