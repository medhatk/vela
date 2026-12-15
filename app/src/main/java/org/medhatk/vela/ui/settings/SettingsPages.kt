package org.medhatk.vela.ui.settings

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import org.medhatk.vela.BuildConfig
import org.medhatk.vela.R
import org.medhatk.vela.core.AppLocaleHelper
import org.medhatk.vela.core.theme.VelaTheme
import org.medhatk.vela.core.theme.VelaThemeRegistry
import org.medhatk.vela.core.ui.velaCardHalo
import org.medhatk.vela.domain.BatteryDisplayMode
import org.medhatk.vela.domain.ClockFormatMode
import org.medhatk.vela.domain.LauncherSettings
import org.medhatk.vela.ui.media.TransportButton
import kotlin.math.roundToInt

@Composable
internal fun SystemSettingsPage(
    settings: LauncherSettings,
    extrasStatus: ExtrasStatus,
    onIntent: (SettingsIntent) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SettingsChoiceRow(
            title = stringResource(R.string.settings_clock_format),
            options = listOf(
                ClockFormatMode.SYSTEM to stringResource(R.string.settings_clock_system),
                ClockFormatMode.HOUR_12 to stringResource(R.string.settings_clock_12h),
                ClockFormatMode.HOUR_24 to stringResource(R.string.settings_clock_24h),
            ),
            selected = settings.clockFormatMode,
            onSelect = { onIntent(SettingsIntent.SetClockFormat(it)) },
        )
        SoundVolumeCard(
            level = settings.soundVolumeLevel,
            onChange = { onIntent(SettingsIntent.SetSoundVolume(it)) },
        )
        SettingsToggleRow(
            title = stringResource(R.string.settings_confirm_swap),
            subtitle = stringResource(R.string.settings_confirm_swap_desc),
            checked = settings.confirmSwapped,
            onToggle = { onIntent(SettingsIntent.SetConfirmSwapped(!settings.confirmSwapped)) },
        )
        SettingsToggleRow(
            title = stringResource(R.string.settings_reduce_motion),
            subtitle = stringResource(R.string.settings_reduce_motion_desc),
            checked = settings.reduceMotion,
            onToggle = { onIntent(SettingsIntent.SetReduceMotion(!settings.reduceMotion)) },
        )
        SettingsToggleRow(
            title = stringResource(R.string.settings_extra_accessibility),
            subtitle = stringResource(R.string.settings_extra_accessibility_desc),
            checked = extrasStatus.accessibilityActive,
            onToggle = { onIntent(SettingsIntent.OpenAccessibilitySettings) },
        )
        SettingsToggleRow(
            title = stringResource(R.string.settings_extra_media_listener),
            subtitle = stringResource(R.string.settings_extra_media_listener_desc),
            checked = extrasStatus.notificationListenerActive,
            onToggle = { onIntent(SettingsIntent.OpenNotificationListenerSettings) },
        )
    }
}

@Composable
internal fun LauncherSettingsPage(
    settings: LauncherSettings,
    onIntent: (SettingsIntent) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SettingsToggleRow(
            title = stringResource(R.string.settings_all_games),
            subtitle = stringResource(R.string.settings_all_games_desc),
            checked = settings.showAllGamesOnHome,
            onToggle = { onIntent(SettingsIntent.SetShowAllGames(!settings.showAllGamesOnHome)) },
        )
        SettingsChoiceRow(
            title = stringResource(R.string.settings_battery_style),
            options = listOf(
                BatteryDisplayMode.PERCENT to stringResource(R.string.settings_battery_percent),
                BatteryDisplayMode.ICON_ONLY to stringResource(R.string.settings_battery_icon),
            ),
            selected = settings.batteryDisplayMode,
            onSelect = { onIntent(SettingsIntent.SetBatteryDisplayMode(it)) },
        )
        SettingsToggleRow(
            title = stringResource(R.string.settings_hide_duplicates),
            subtitle = stringResource(R.string.settings_hide_duplicates_desc),
            checked = settings.hideDuplicateApps,
            onToggle = { onIntent(SettingsIntent.SetHideDuplicateApps(!settings.hideDuplicateApps)) },
        )
        SettingsToggleRow(
            title = stringResource(R.string.settings_game_previews),
            subtitle = stringResource(R.string.settings_game_previews_desc),
            checked = settings.enableGamePreviews,
            onToggle = { onIntent(SettingsIntent.SetEnableGamePreviews(!settings.enableGamePreviews)) },
        )
        SettingsToggleRow(
            title = stringResource(R.string.settings_startup_anim),
            subtitle = stringResource(R.string.settings_startup_anim_desc),
            checked = settings.showStartupSequence,
            onToggle = { onIntent(SettingsIntent.SetShowStartupSequence(!settings.showStartupSequence)) },
        )
        TransportButton(
            label = stringResource(R.string.settings_open_files),
            active = true,
            onClick = { onIntent(SettingsIntent.OpenFileManager) },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ThemeSettingsPage(
    settings: LauncherSettings,
    onIntent: (SettingsIntent) -> Unit,
) {
    val theme = VelaTheme.spec
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            VelaThemeRegistry.all.forEach { spec ->
                val selected = spec.id == settings.themeId
                val shape = RoundedCornerShape(12.dp)
                Row(
                    modifier = Modifier
                        .velaCardHalo(focused = selected, cornerRadius = 12.dp)
                        .clip(shape)
                        .background(if (selected) theme.ink.selectionFill else theme.surface.panel.copy(alpha = 0.78f))
                        .clickable { onIntent(SettingsIntent.SelectTheme(spec.id)) }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(spec.backdrop.top)
                            .border(1.5.dp, spec.ink.accent, CircleShape),
                    )
                    Text(
                        text = spec.displayName,
                        color = if (selected) theme.ink.selectionInk else theme.ink.textPrimary,
                        style = VelaTheme.typography.label,
                    )
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            TransportButton(
                label = stringResource(R.string.settings_pick_wallpaper),
                active = true,
                onClick = { onIntent(SettingsIntent.PickWallpaper) },
            )
            if (settings.launcherWallpaperUri != null) {
                TransportButton(
                    label = stringResource(R.string.media_clear_wallpaper),
                    onClick = { onIntent(SettingsIntent.ClearWallpaper) },
                )
            }
        }
    }
}

@Composable
internal fun LanguageSettingsPage(
    settings: LauncherSettings,
    onIntent: (SettingsIntent) -> Unit,
) {
    val theme = VelaTheme.spec
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        AppLocaleHelper.SUPPORTED_LANGUAGES.forEach { lang ->
            val selected = lang.tag == settings.languageTag
            val shape = RoundedCornerShape(10.dp)
            val label = if (lang.tag.isEmpty()) stringResource(R.string.settings_lang_system) else lang.nativeName
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(if (selected) theme.ink.selectionFill else theme.surface.panel)
                    .border(1.dp, if (selected) theme.ink.selectionEdge else theme.surface.border, shape)
                    .clickable { onIntent(SettingsIntent.SelectLanguage(lang.tag)) }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = label,
                    color = if (selected) theme.ink.selectionInk else theme.ink.textPrimary,
                    style = VelaTheme.typography.titleMedium,
                )
                if (selected) {
                    Text(text = "✓", color = theme.ink.ok, style = VelaTheme.typography.titleMedium)
                }
            }
        }
    }
}

@Composable
internal fun AboutSettingsPage() {
    val theme = VelaTheme.spec
    val shape = RoundedCornerShape(12.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(theme.surface.panel)
            .border(1.dp, theme.surface.border, shape)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Image(
                painter = painterResource(R.drawable.ic_vela_brand),
                contentDescription = stringResource(R.string.app_name),
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(13.dp)),
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "${stringResource(R.string.app_name)} ${BuildConfig.VERSION_NAME}",
                    color = theme.ink.textPrimary,
                    style = VelaTheme.typography.titleLarge,
                )
                Text(
                    text = stringResource(R.string.settings_about_license),
                    color = theme.ink.accent,
                    style = VelaTheme.typography.label,
                )
            }
        }
        Text(
            text = stringResource(R.string.settings_about_privacy),
            color = theme.ink.textPrimary,
            style = VelaTheme.typography.body,
        )
        Text(
            text = stringResource(R.string.settings_about_credits),
            color = theme.ink.textSecondary,
            style = VelaTheme.typography.label,
        )
        Text(
            text = "https://github.com/medhatk/vela",
            color = theme.ink.accent,
            style = VelaTheme.typography.label,
        )
    }
}

@Composable
private fun SoundVolumeCard(level: Int, onChange: (Int) -> Unit) {
    val theme = VelaTheme.spec
    val shape = RoundedCornerShape(12.dp)
    val label = if (level == 0) stringResource(R.string.settings_sound_off) else "${level * 10}%"
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(theme.surface.panel)
            .border(1.dp, theme.surface.border, shape)
            .padding(12.dp),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                text = stringResource(R.string.settings_ui_sounds),
                color = theme.ink.textPrimary,
                style = VelaTheme.typography.titleMedium,
            )
            Text(text = label, color = theme.ink.textSecondary, style = VelaTheme.typography.label)
        }
        Spacer(modifier = Modifier.height(4.dp))
        Slider(
            value = level.toFloat(),
            valueRange = 0f..10f,
            steps = 9,
            onValueChange = { onChange(it.roundToInt()) },
            colors = SliderDefaults.colors(
                thumbColor = theme.ink.accent,
                activeTrackColor = theme.ink.accent,
                inactiveTrackColor = theme.surface.border,
            ),
            modifier = Modifier.height(26.dp),
        )
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onToggle: () -> Unit,
) {
    val theme = VelaTheme.spec
    val shape = RoundedCornerShape(12.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(theme.surface.panel)
            .border(1.dp, theme.surface.border, shape)
            .clickable(onClick = onToggle)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(text = title, color = theme.ink.textPrimary, style = VelaTheme.typography.titleMedium)
            Text(text = subtitle, color = theme.ink.textSecondary, style = VelaTheme.typography.label)
        }
        TransportButton(
            label = stringResource(if (checked) R.string.settings_on else R.string.settings_off),
            active = checked,
            onClick = onToggle,
        )
    }
}

@Composable
private fun <T> SettingsChoiceRow(
    title: String,
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
) {
    val theme = VelaTheme.spec
    val shape = RoundedCornerShape(12.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(theme.surface.panel)
            .border(1.dp, theme.surface.border, shape)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(text = title, color = theme.ink.textPrimary, style = VelaTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            options.forEach { (value, label) ->
                TransportButton(label = label, active = value == selected, onClick = { onSelect(value) })
            }
        }
    }
}
