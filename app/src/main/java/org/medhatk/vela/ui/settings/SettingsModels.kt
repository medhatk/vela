package org.medhatk.vela.ui.settings

import org.medhatk.vela.core.theme.VelaThemeId
import org.medhatk.vela.domain.BatteryDisplayMode
import org.medhatk.vela.domain.ClockFormatMode
import org.medhatk.vela.emulation.EmulatedSystemId
import org.medhatk.vela.emulation.EmulatorGraphicsQuality
import org.medhatk.vela.emulation.EmulatorShaderPreset

enum class SettingsPage {
    SYSTEM,
    LAUNCHER,
    EMULATION,
    THEME,
    LANGUAGE,
    ABOUT,
}

data class EmulationStatus(
    val syncedBiosCount: Int = 0,
    val romFolderBySystem: Map<EmulatedSystemId, String> = emptyMap(),
    val gameCountBySystem: Map<EmulatedSystemId, Int> = emptyMap(),
)

data class ExtrasStatus(
    val accessibilityActive: Boolean = false,
    val notificationListenerActive: Boolean = false,
    val emulation: EmulationStatus = EmulationStatus(),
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
    data object PickBiosFolder : SettingsIntent
    data object ClearBiosFolder : SettingsIntent
    data class PickRomFolder(val systemId: EmulatedSystemId) : SettingsIntent
    data class RescanRomFolder(val systemId: EmulatedSystemId) : SettingsIntent
    data class AddSingleRom(val systemId: EmulatedSystemId) : SettingsIntent
    data class SetShowTouchControls(val enabled: Boolean) : SettingsIntent
    data class SetEmulatorGraphicsQuality(val quality: EmulatorGraphicsQuality) : SettingsIntent
    data class SetEmulatorShaderPreset(val shader: EmulatorShaderPreset) : SettingsIntent
}
