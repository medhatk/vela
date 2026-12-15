package org.medhatk.vela.domain

import kotlinx.coroutines.flow.Flow
import org.medhatk.vela.core.input.VelaTab
import org.medhatk.vela.core.theme.VelaThemeId
import org.medhatk.vela.emulation.EmulatorGraphicsQuality
import org.medhatk.vela.emulation.EmulatorShaderPreset

enum class BatteryDisplayMode(val rawValue: Int) {
    ICON_ONLY(0),
    PERCENT(1),
    ;

    companion object {
        fun fromRaw(raw: Int): BatteryDisplayMode = entries.firstOrNull { it.rawValue == raw } ?: PERCENT
    }
}

enum class ClockFormatMode(val rawValue: Int) {
    SYSTEM(0),
    HOUR_12(1),
    HOUR_24(2),
    ;

    companion object {
        fun fromRaw(raw: Int): ClockFormatMode = entries.firstOrNull { it.rawValue == raw } ?: SYSTEM
    }
}

data class LauncherSettings(
    val themeId: VelaThemeId = VelaThemeId.VELA_DEEP,
    val reduceMotion: Boolean = false,
    val confirmSwapped: Boolean = false,
    val showAllGamesOnHome: Boolean = false,
    val batteryDisplayMode: BatteryDisplayMode = BatteryDisplayMode.PERCENT,
    val clockFormatMode: ClockFormatMode = ClockFormatMode.SYSTEM,
    val standbyLowPower: Boolean = false,
    val soundVolumeLevel: Int = 7,
    val showStartupSequence: Boolean = true,
    val hideDuplicateApps: Boolean = false,
    val enableGamePreviews: Boolean = false,
    val languageTag: String = "",
    val librarySortMode: LibrarySortMode = LibrarySortMode.NAME,
    val lastTab: VelaTab = VelaTab.GAMES,
    val lastSelectedKey: String? = null,
    val gamesCategoryId: String? = null,
    val libraryCategoryId: String? = null,
    val launcherWallpaperUri: String? = null,
    val biosFolderUri: String? = null,
    val showTouchControls: Boolean = true,
    val emulatorGraphicsQuality: EmulatorGraphicsQuality = EmulatorGraphicsQuality.BALANCED,
    val emulatorShaderPreset: EmulatorShaderPreset = EmulatorShaderPreset.DEFAULT,
)

interface LauncherSettingsRepository {
    val settings: Flow<LauncherSettings>

    suspend fun update(transform: (LauncherSettings) -> LauncherSettings)
}
