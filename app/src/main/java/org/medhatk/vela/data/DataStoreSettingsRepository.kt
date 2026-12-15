package org.medhatk.vela.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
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
import org.medhatk.vela.emulation.EmulatorGraphicsQuality
import org.medhatk.vela.emulation.EmulatorShaderPreset

private val Context.velaSettingsStore: DataStore<Preferences> by preferencesDataStore(name = "vela_settings")

class DataStoreSettingsRepository(
    context: Context,
) : LauncherSettingsRepository {

    private val store = context.applicationContext.velaSettingsStore

    override val settings: Flow<LauncherSettings> = store.data.map(::readSettings)

    override suspend fun update(transform: (LauncherSettings) -> LauncherSettings) {
        store.edit { prefs ->
            val updated = transform(readSettings(prefs))
            writeSettings(prefs, updated)
        }
    }

    private fun readSettings(prefs: Preferences): LauncherSettings {
        val themeCode = prefOr(prefs, KEY_THEME_CODE, VelaThemeId.VELA_DEEP.code)
        val savedTabName = prefs[KEY_LAST_TAB]
        val resolvedTab = VelaTab.fromStorageKey(savedTabName)
        return LauncherSettings(
            themeId = VelaThemeRegistry.byCode(themeCode).id,
            reduceMotion = prefOr(prefs, KEY_REDUCE_MOTION, false),
            confirmSwapped = prefOr(prefs, KEY_CONFIRM_SWAPPED, false),
            showAllGamesOnHome = prefOr(prefs, KEY_SHOW_ALL_GAMES, false),
            batteryDisplayMode = BatteryDisplayMode.fromRaw(
                prefOr(prefs, KEY_BATTERY_MODE, BatteryDisplayMode.PERCENT.rawValue),
            ),
            clockFormatMode = ClockFormatMode.fromRaw(
                prefOr(prefs, KEY_CLOCK_FORMAT, ClockFormatMode.SYSTEM.rawValue),
            ),
            standbyLowPower = prefOr(prefs, KEY_STANDBY_LOW_POWER, false),
            soundVolumeLevel = prefOr(prefs, KEY_SOUND_VOLUME, DEFAULT_SOUND_LEVEL).coerceIn(0, MAX_SOUND_LEVEL),
            showStartupSequence = prefOr(prefs, KEY_SHOW_STARTUP, true),
            hideDuplicateApps = prefOr(prefs, KEY_HIDE_DUPLICATES, false),
            enableGamePreviews = prefOr(prefs, KEY_GAME_PREVIEWS, false),
            languageTag = prefOr(prefs, KEY_LANGUAGE_TAG, ""),
            librarySortMode = LibrarySortMode.fromRaw(
                prefOr(prefs, KEY_LIBRARY_SORT, LibrarySortMode.NAME.rawValue),
            ),
            lastTab = resolvedTab,
            lastSelectedKey = prefs[KEY_LAST_SELECTED_KEY],
            gamesCategoryId = prefs[KEY_GAMES_CATEGORY_ID],
            libraryCategoryId = prefs[KEY_LIBRARY_CATEGORY_ID],
            launcherWallpaperUri = prefs[KEY_LAUNCHER_WALLPAPER_URI],
            biosFolderUri = prefs[KEY_BIOS_FOLDER_URI],
            showTouchControls = prefOr(prefs, KEY_SHOW_TOUCH_CONTROLS, true),
            emulatorGraphicsQuality = EmulatorGraphicsQuality.fromRaw(
                prefOr(prefs, KEY_EMU_GRAPHICS_QUALITY, EmulatorGraphicsQuality.BALANCED.rawValue),
            ),
            emulatorShaderPreset = EmulatorShaderPreset.fromRaw(
                prefOr(prefs, KEY_EMU_SHADER_PRESET, EmulatorShaderPreset.DEFAULT.rawValue),
            ),
        )
    }

    private fun <T> prefOr(prefs: Preferences, key: Preferences.Key<T>, fallback: T): T = prefs[key] ?: fallback

    private fun writeSettings(prefs: MutablePreferences, value: LauncherSettings) {
        prefs[KEY_THEME_CODE] = value.themeId.code
        prefs[KEY_REDUCE_MOTION] = value.reduceMotion
        prefs[KEY_CONFIRM_SWAPPED] = value.confirmSwapped
        prefs[KEY_SHOW_ALL_GAMES] = value.showAllGamesOnHome
        prefs[KEY_BATTERY_MODE] = value.batteryDisplayMode.rawValue
        prefs[KEY_CLOCK_FORMAT] = value.clockFormatMode.rawValue
        prefs[KEY_STANDBY_LOW_POWER] = value.standbyLowPower
        prefs[KEY_SOUND_VOLUME] = value.soundVolumeLevel.coerceIn(0, MAX_SOUND_LEVEL)
        prefs[KEY_SHOW_STARTUP] = value.showStartupSequence
        prefs[KEY_HIDE_DUPLICATES] = value.hideDuplicateApps
        prefs[KEY_GAME_PREVIEWS] = value.enableGamePreviews
        prefs[KEY_LIBRARY_SORT] = value.librarySortMode.rawValue
        prefs[KEY_LAST_TAB] = value.lastTab.storageKey
        prefs[KEY_SHOW_TOUCH_CONTROLS] = value.showTouchControls
        prefs[KEY_EMU_GRAPHICS_QUALITY] = value.emulatorGraphicsQuality.rawValue
        prefs[KEY_EMU_SHADER_PRESET] = value.emulatorShaderPreset.rawValue
        setOrRemove(prefs, KEY_LANGUAGE_TAG, value.languageTag.ifBlank { null })
        setOrRemove(prefs, KEY_LAST_SELECTED_KEY, value.lastSelectedKey)
        setOrRemove(prefs, KEY_GAMES_CATEGORY_ID, value.gamesCategoryId)
        setOrRemove(prefs, KEY_LIBRARY_CATEGORY_ID, value.libraryCategoryId)
        setOrRemove(prefs, KEY_LAUNCHER_WALLPAPER_URI, value.launcherWallpaperUri)
        setOrRemove(prefs, KEY_BIOS_FOLDER_URI, value.biosFolderUri)
    }

    private fun setOrRemove(prefs: MutablePreferences, key: Preferences.Key<String>, value: String?) {
        if (value != null) prefs[key] = value else prefs.remove(key)
    }

    private companion object {
        const val DEFAULT_SOUND_LEVEL = 7
        const val MAX_SOUND_LEVEL = 10
        val KEY_THEME_CODE = stringPreferencesKey("theme_code")
        val KEY_REDUCE_MOTION = booleanPreferencesKey("reduce_motion")
        val KEY_CONFIRM_SWAPPED = booleanPreferencesKey("confirm_swapped")
        val KEY_SHOW_ALL_GAMES = booleanPreferencesKey("show_all_games")
        val KEY_BATTERY_MODE = intPreferencesKey("battery_display_mode")
        val KEY_CLOCK_FORMAT = intPreferencesKey("clock_format_mode")
        val KEY_STANDBY_LOW_POWER = booleanPreferencesKey("standby_low_power")
        val KEY_SOUND_VOLUME = intPreferencesKey("sound_volume_level")
        val KEY_SHOW_STARTUP = booleanPreferencesKey("show_startup_sequence")
        val KEY_HIDE_DUPLICATES = booleanPreferencesKey("hide_duplicate_apps")
        val KEY_GAME_PREVIEWS = booleanPreferencesKey("enable_game_previews")
        val KEY_LANGUAGE_TAG = stringPreferencesKey("language_tag")
        val KEY_LIBRARY_SORT = intPreferencesKey("library_sort_mode")
        val KEY_LAST_TAB = stringPreferencesKey("last_tab")
        val KEY_LAST_SELECTED_KEY = stringPreferencesKey("last_selected_key")
        val KEY_GAMES_CATEGORY_ID = stringPreferencesKey("games_category_id")
        val KEY_LIBRARY_CATEGORY_ID = stringPreferencesKey("library_category_id")
        val KEY_LAUNCHER_WALLPAPER_URI = stringPreferencesKey("launcher_wallpaper_uri")
        val KEY_BIOS_FOLDER_URI = stringPreferencesKey("bios_folder_uri")
        val KEY_SHOW_TOUCH_CONTROLS = booleanPreferencesKey("show_touch_controls")
        val KEY_EMU_GRAPHICS_QUALITY = intPreferencesKey("emu_graphics_quality")
        val KEY_EMU_SHADER_PRESET = intPreferencesKey("emu_shader_preset")
    }
}
