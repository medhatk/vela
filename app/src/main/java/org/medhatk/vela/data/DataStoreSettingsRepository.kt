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
import org.medhatk.vela.core.theme.VelaThemeId
import org.medhatk.vela.core.theme.VelaThemeRegistry
import org.medhatk.vela.domain.BatteryDisplayMode
import org.medhatk.vela.domain.LauncherSettings
import org.medhatk.vela.domain.LauncherSettingsRepository

private val Context.velaSettingsStore: DataStore<Preferences> by preferencesDataStore(name = "vela_settings")

class DataStoreSettingsRepository(
    context: Context,
) : LauncherSettingsRepository {

    private val store = context.applicationContext.velaSettingsStore

    override val settings: Flow<LauncherSettings> = store.data.map { prefs ->
        val themeCode = prefs[KEY_THEME_CODE] ?: VelaThemeId.VELA_DEEP.code
        LauncherSettings(
            themeId = VelaThemeRegistry.byCode(themeCode).id,
            reduceMotion = prefs[KEY_REDUCE_MOTION] ?: false,
            confirmSwapped = prefs[KEY_CONFIRM_SWAPPED] ?: false,
            showAllGamesOnHome = prefs[KEY_SHOW_ALL_GAMES] ?: false,
            batteryDisplayMode = BatteryDisplayMode.fromRaw(
                prefs[KEY_BATTERY_MODE] ?: BatteryDisplayMode.PERCENT.rawValue,
            ),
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

    private companion object {
        val KEY_THEME_CODE = stringPreferencesKey("theme_code")
        val KEY_REDUCE_MOTION = booleanPreferencesKey("reduce_motion")
        val KEY_CONFIRM_SWAPPED = booleanPreferencesKey("confirm_swapped")
        val KEY_SHOW_ALL_GAMES = booleanPreferencesKey("show_all_games")
        val KEY_BATTERY_MODE = intPreferencesKey("battery_display_mode")
    }
}
