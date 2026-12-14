package org.medhatk.vela.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import org.medhatk.vela.R
import org.medhatk.vela.core.theme.VelaTheme
import org.medhatk.vela.domain.LauncherSettings
import org.medhatk.vela.emulation.EmulatorCoreRegistry
import org.medhatk.vela.emulation.EmulatorCoreSpec
import org.medhatk.vela.ui.media.TransportButton

@Composable
internal fun EmulationSettingsPage(
    settings: LauncherSettings,
    status: EmulationStatus,
    onIntent: (SettingsIntent) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        BiosFolderCard(
            hasFolder = settings.biosFolderUri != null,
            syncedBiosCount = status.syncedBiosCount,
            onPick = { onIntent(SettingsIntent.PickBiosFolder) },
            onClear = { onIntent(SettingsIntent.ClearBiosFolder) },
        )
        TouchControlsToggleCard(
            enabled = settings.showTouchControls,
            onToggle = { onIntent(SettingsIntent.SetShowTouchControls(!settings.showTouchControls)) },
        )
        EmulatorCoreRegistry.allCores.forEach { spec ->
            SystemCoreCard(
                spec = spec,
                hasRomFolder = status.romFolderBySystem[spec.systemId] != null,
                gameCount = status.gameCountBySystem[spec.systemId] ?: 0,
                onIntent = onIntent,
            )
        }
    }
}

@Composable
private fun BiosFolderCard(
    hasFolder: Boolean,
    syncedBiosCount: Int,
    onPick: () -> Unit,
    onClear: () -> Unit,
) {
    val theme = VelaTheme.spec
    val shape = RoundedCornerShape(14.dp)
    val subtitle = when {
        syncedBiosCount > 0 -> stringResource(R.string.emu_bios_synced_count, syncedBiosCount)
        hasFolder -> stringResource(R.string.emu_bios_folder_empty)
        else -> stringResource(R.string.emu_bios_hle_fallback)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(theme.surface.panel)
            .border(1.dp, theme.surface.border, shape)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = stringResource(R.string.emu_bios_title),
            color = theme.ink.textPrimary,
            style = VelaTheme.typography.titleMedium,
        )
        Text(text = subtitle, color = theme.ink.textSecondary, style = VelaTheme.typography.label)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            TransportButton(label = stringResource(R.string.emu_bios_select_folder), active = true, onClick = onPick)
            if (hasFolder || syncedBiosCount > 0) {
                TransportButton(label = stringResource(R.string.emu_reset), onClick = onClear)
            }
        }
    }
}

@Composable
private fun TouchControlsToggleCard(enabled: Boolean, onToggle: () -> Unit) {
    val theme = VelaTheme.spec
    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(theme.surface.panel)
            .border(1.dp, theme.surface.border, shape)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.emu_touch_controls),
            color = theme.ink.textPrimary,
            style = VelaTheme.typography.titleMedium,
            modifier = Modifier.weight(1f).padding(end = 12.dp),
        )
        TransportButton(
            label = stringResource(if (enabled) R.string.settings_on else R.string.settings_off),
            active = enabled,
            onClick = onToggle,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SystemCoreCard(
    spec: EmulatorCoreSpec,
    hasRomFolder: Boolean,
    gameCount: Int,
    onIntent: (SettingsIntent) -> Unit,
) {
    val theme = VelaTheme.spec
    val shape = RoundedCornerShape(14.dp)
    val exts = spec.supportedExtensions.joinToString(", ") { ".$it" }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(theme.surface.panel)
            .border(1.dp, theme.surface.border, shape)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = "${spec.shortBadge} · ${spec.coreDisplayName}",
            color = theme.ink.textPrimary,
            style = VelaTheme.typography.titleMedium,
        )
        Text(
            text = stringResource(R.string.emu_core_meta, gameCount, exts),
            color = theme.ink.textSecondary,
            style = VelaTheme.typography.label,
        )
        Text(
            text = "${spec.coreAuthors} (${spec.coreLicense})",
            color = theme.ink.textSecondary,
            style = VelaTheme.typography.badge,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            TransportButton(
                label = stringResource(R.string.emu_rom_select_folder),
                active = true,
                onClick = { onIntent(SettingsIntent.PickRomFolder(spec.systemId)) },
            )
            TransportButton(
                label = stringResource(R.string.emu_rom_add_file),
                onClick = { onIntent(SettingsIntent.AddSingleRom(spec.systemId)) },
            )
            if (hasRomFolder) {
                TransportButton(
                    label = stringResource(R.string.emu_rom_rescan),
                    onClick = { onIntent(SettingsIntent.RescanRomFolder(spec.systemId)) },
                )
            }
        }
    }
}
