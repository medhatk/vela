package org.medhatk.vela.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import org.medhatk.vela.R
import org.medhatk.vela.core.theme.VelaTheme
import org.medhatk.vela.domain.LauncherSettings
import org.medhatk.vela.ui.media.SectionChip
import org.medhatk.vela.ui.media.TransportButton

@Composable
internal fun SettingsScreen(
    settings: LauncherSettings,
    extrasStatus: ExtrasStatus,
    initialPage: SettingsPage = SettingsPage.SYSTEM,
    onIntent: (SettingsIntent) -> Unit,
    onDismiss: () -> Unit,
) {
    val theme = VelaTheme.spec
    var selectedPage by remember(initialPage) { mutableStateOf(initialPage) }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(theme.backdrop.top.copy(alpha = 0.96f))
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.TopCenter,
    ) {
        val compact = maxHeight < 500.dp
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp)
                .padding(
                    horizontal = if (compact) 14.dp else 20.dp,
                    vertical = if (compact) 8.dp else 20.dp,
                ),
            verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 14.dp),
        ) {
            if (compact) {
                SettingsCompactTopBar(
                    selectedPage = selectedPage,
                    onSelectPage = { selectedPage = it },
                    onDismiss = onDismiss,
                )
            } else {
                SettingsHeaderRow(onDismiss = onDismiss)
                SettingsPageTabsRow(
                    selectedPage = selectedPage,
                    onSelectPage = { selectedPage = it },
                )
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(theme.surface.panelDeep.copy(alpha = 0.72f))
                    .border(1.dp, theme.surface.border, RoundedCornerShape(16.dp))
                    .verticalScroll(rememberScrollState())
                    .padding(if (compact) 12.dp else 16.dp),
            ) {
                SettingsPageBody(selectedPage, settings, extrasStatus, onIntent)
            }
        }
    }
}

@Composable
private fun SettingsCompactTopBar(
    selectedPage: SettingsPage,
    onSelectPage: (SettingsPage) -> Unit,
    onDismiss: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = stringResource(R.string.settings_title),
            color = VelaTheme.spec.ink.textPrimary,
            style = VelaTheme.typography.titleMedium,
        )
        Row(
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            SettingsPage.entries.forEach { page ->
                SectionChip(
                    label = pageLabel(page),
                    selected = page == selectedPage,
                    compact = true,
                    onClick = { onSelectPage(page) },
                )
            }
        }
        TransportButton(label = stringResource(R.string.media_close), onClick = onDismiss)
    }
}

@Composable
private fun SettingsPageTabsRow(
    selectedPage: SettingsPage,
    onSelectPage: (SettingsPage) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        SettingsPage.entries.forEach { page ->
            SectionChip(
                label = pageLabel(page),
                selected = page == selectedPage,
                onClick = { onSelectPage(page) },
            )
        }
    }
}

@Composable
private fun SettingsPageBody(
    selectedPage: SettingsPage,
    settings: LauncherSettings,
    extrasStatus: ExtrasStatus,
    onIntent: (SettingsIntent) -> Unit,
) {
    when (selectedPage) {
        SettingsPage.SYSTEM -> SystemSettingsPage(settings, extrasStatus, onIntent)
        SettingsPage.LAUNCHER -> LauncherSettingsPage(settings, onIntent)
        SettingsPage.EMULATION -> EmulationSettingsPage(settings, extrasStatus.emulation, onIntent)
        SettingsPage.THEME -> ThemeSettingsPage(settings, onIntent)
        SettingsPage.LANGUAGE -> LanguageSettingsPage(settings, onIntent)
        SettingsPage.ABOUT -> AboutSettingsPage()
    }
}

@Composable
private fun SettingsHeaderRow(onDismiss: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.settings_title),
            color = VelaTheme.spec.ink.textPrimary,
            style = VelaTheme.typography.titleLarge,
        )
        TransportButton(label = stringResource(R.string.media_close), onClick = onDismiss)
    }
}

@Composable
private fun pageLabel(page: SettingsPage): String = when (page) {
    SettingsPage.SYSTEM -> stringResource(R.string.settings_page_system)
    SettingsPage.LAUNCHER -> stringResource(R.string.settings_page_launcher)
    SettingsPage.EMULATION -> stringResource(R.string.settings_page_emulation)
    SettingsPage.THEME -> stringResource(R.string.settings_page_theme)
    SettingsPage.LANGUAGE -> stringResource(R.string.settings_page_language)
    SettingsPage.ABOUT -> stringResource(R.string.settings_page_about)
}
