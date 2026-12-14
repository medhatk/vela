package org.medhatk.vela.domain

import kotlinx.coroutines.flow.Flow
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
)

interface LauncherSettingsRepository {
    val settings: Flow<LauncherSettings>

    suspend fun setThemeId(themeId: VelaThemeId)
    suspend fun setReduceMotion(enabled: Boolean)
    suspend fun setConfirmSwapped(swapped: Boolean)
    suspend fun setShowAllGamesOnHome(showAll: Boolean)
}
