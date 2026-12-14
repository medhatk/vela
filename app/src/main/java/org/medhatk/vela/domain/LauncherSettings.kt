package org.medhatk.vela.domain

import kotlinx.coroutines.flow.Flow
import org.medhatk.vela.core.input.VelaTab
import org.medhatk.vela.core.theme.VelaThemeId

enum class BatteryDisplayMode(val rawValue: Int) {
    ICON_ONLY(0),
    PERCENT(1),
    ;

    companion object {
        fun fromRaw(raw: Int): BatteryDisplayMode = entries.firstOrNull { it.rawValue == raw } ?: PERCENT
    }
}

data class LauncherSettings(
    val themeId: VelaThemeId = VelaThemeId.VELA_DEEP,
    val reduceMotion: Boolean = false,
    val confirmSwapped: Boolean = false,
    val showAllGamesOnHome: Boolean = false,
    val batteryDisplayMode: BatteryDisplayMode = BatteryDisplayMode.PERCENT,
    val librarySortMode: LibrarySortMode = LibrarySortMode.NAME,
    val lastTab: VelaTab = VelaTab.GAMES,
    val lastSelectedKey: String? = null,
    val gamesCategoryId: String? = null,
    val libraryCategoryId: String? = null,
    val launcherWallpaperUri: String? = null,
)

interface LauncherSettingsRepository {
    val settings: Flow<LauncherSettings>

    suspend fun setThemeId(themeId: VelaThemeId)
    suspend fun setReduceMotion(enabled: Boolean)
    suspend fun setConfirmSwapped(swapped: Boolean)
    suspend fun setShowAllGamesOnHome(showAll: Boolean)
    suspend fun setLibrarySortMode(mode: LibrarySortMode)
    suspend fun setLastPosition(tab: VelaTab, selectedKey: String?)
    suspend fun setTabCategory(tab: VelaTab, categoryId: String?)
    suspend fun setLauncherWallpaperUri(uri: String?)
}
