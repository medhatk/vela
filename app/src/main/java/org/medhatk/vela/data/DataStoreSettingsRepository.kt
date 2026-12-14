package org.medhatk.vela.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.medhatk.vela.core.input.VelaTab
import org.medhatk.vela.core.theme.VelaThemeId
import org.medhatk.vela.core.theme.VelaThemeRegistry
import org.medhatk.vela.domain.BatteryDisplayMode
import org.medhatk.vela.domain.ClockFormatMode
import org.medhatk.vela.domain.LauncherSettings
import org.medhatk.vela.domain.LauncherSettingsRepository
import org.medhatk.vela.domain.LibrarySortMode

private val Context.velaSettingsStore: DataStore<Preferences> by preferencesDataStore(name = "vela_settings")

class DataStoreSettingsRepository(
    context: Context,
) : LauncherSettingsRepository {

    private val store = context.applicationContext.velaSettingsStore

    override val settings: Flow<LauncherSettings> = store.data.map { prefs ->
        val themeCode = prefs[KEY_THEME_CODE] ?: VelaThemeId.VELA_DEEP.code
        val savedTabName = prefs[KEY_LAST_TAB]
        val resolvedTab = VelaTab.entries.firstOrNull { it.name == savedTabName } ?: VelaTab.GAMES
        LauncherSettings(
            themeId = VelaThemeRegistry.byCode(themeCode).id,
            reduceMotion = prefs[KEY_REDUCE_MOTION] ?: false,
            confirmSwapped = prefs[KEY_CONFIRM_SWAPPED] ?: false,
            showAllGamesOnHome = prefs[KEY_SHOW_ALL_GAMES] ?: false,
            batteryDisplayMode = BatteryDisplayMode.fromRaw(
                prefs[KEY_BATTERY_MODE] ?: BatteryDisplayMode.PERCENT.rawValue,
            ),
            clockFormatMode = ClockFormatMode.fromRaw(
                prefs[KEY_CLOCK_FORMAT] ?: ClockFormatMode.SYSTEM.rawValue,
            ),
            standbyLowPower = prefs[KEY_STANDBY_LOW_POWER] ?: false,
            librarySortMode = LibrarySortMode.fromRaw(
                prefs[KEY_LIBRARY_SORT] ?: LibrarySortMode.NAME.rawValue,
            ),
            lastTab = resolvedTab,
            lastSelectedKey = prefs[KEY_LAST_SELECTED_KEY],
            gamesCategoryId = prefs[KEY_GAMES_CATEGORY_ID],
            libraryCategoryId = prefs[KEY_LIBRARY_CATEGORY_ID],
            launcherWallpaperUri = prefs[KEY_LAUNCHER_WALLPAPER_URI],
        )
    }

    override suspend fun setThemeId(themeId: VelaThemeId) {
        store.edit { it[KEY_THEME_CODE] = themeId.code }
    }

    override suspend fun setReduceMotion(enabled: Boolean) {
        store.edit { it[KEY_REDUCE_MOTION] = enabled }
    }

    override suspend fun setConfirmSwapped(swapped: Boolean) {
        store.edit { it[KEY_CONFIRM_SWAPPED] = swapped }
    }

    override suspend fun setShowAllGamesOnHome(showAll: Boolean) {
        store.edit { it[KEY_SHOW_ALL_GAMES] = showAll }
    }

    override suspend fun setClockFormatMode(mode: ClockFormatMode) {
        store.edit { it[KEY_CLOCK_FORMAT] = mode.rawValue }
    }

    override suspend fun setStandbyLowPower(enabled: Boolean) {
        store.edit { it[KEY_STANDBY_LOW_POWER] = enabled }
    }

    override suspend fun setLibrarySortMode(mode: LibrarySortMode) {
        store.edit { it[KEY_LIBRARY_SORT] = mode.rawValue }
    }

    override suspend fun setLastPosition(tab: VelaTab, selectedKey: String?) {
        store.edit { prefs ->
            prefs[KEY_LAST_TAB] = tab.name
            if (selectedKey != null) {
                prefs[KEY_LAST_SELECTED_KEY] = selectedKey
            } else {
                prefs.remove(KEY_LAST_SELECTED_KEY)
            }
        }
    }

    override suspend fun setTabCategory(tab: VelaTab, categoryId: String?) {
        val key = when (tab) {
            VelaTab.GAMES -> KEY_GAMES_CATEGORY_ID
            VelaTab.LIBRARY -> KEY_LIBRARY_CATEGORY_ID
            else -> return
        }
        store.edit { prefs ->
            if (categoryId != null) prefs[key] = categoryId else prefs.remove(key)
        }
    }

    override suspend fun setLauncherWallpaperUri(uri: String?) {
        store.edit { prefs ->
            if (uri != null) prefs[KEY_LAUNCHER_WALLPAPER_URI] = uri else prefs.remove(KEY_LAUNCHER_WALLPAPER_URI)
        }
    }

    private companion object {
        val KEY_THEME_CODE = stringPreferencesKey("theme_code")
        val KEY_REDUCE_MOTION = booleanPreferencesKey("reduce_motion")
        val KEY_CONFIRM_SWAPPED = booleanPreferencesKey("confirm_swapped")
        val KEY_SHOW_ALL_GAMES = booleanPreferencesKey("show_all_games")
        val KEY_BATTERY_MODE = intPreferencesKey("battery_display_mode")
        val KEY_CLOCK_FORMAT = intPreferencesKey("clock_format_mode")
        val KEY_STANDBY_LOW_POWER = booleanPreferencesKey("standby_low_power")
        val KEY_LIBRARY_SORT = intPreferencesKey("library_sort_mode")
        val KEY_LAST_TAB = stringPreferencesKey("last_tab")
        val KEY_LAST_SELECTED_KEY = stringPreferencesKey("last_selected_key")
        val KEY_GAMES_CATEGORY_ID = stringPreferencesKey("games_category_id")
        val KEY_LIBRARY_CATEGORY_ID = stringPreferencesKey("library_category_id")
        val KEY_LAUNCHER_WALLPAPER_URI = stringPreferencesKey("launcher_wallpaper_uri")
    }
}
