package org.medhatk.vela.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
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
    onIntent: (SettingsIntent) -> Unit,
    onDismiss: () -> Unit,
) {
    val theme = VelaTheme.spec
    var selectedPage by remember { mutableStateOf(SettingsPage.SYSTEM) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(theme.backdrop.top.copy(alpha = 0.96f))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.settings_title),
                color = theme.ink.textPrimary,
                style = VelaTheme.typography.titleLarge,
            )
            TransportButton(label = stringResource(R.string.media_close), onClick = onDismiss)
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SettingsPage.entries.forEach { page ->
                SectionChip(
                    label = pageLabel(page),
                    selected = page == selectedPage,
                    onClick = { selectedPage = page },
                )
            }
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(theme.surface.panelDeep.copy(alpha = 0.72f))
                .border(1.dp, theme.surface.border, RoundedCornerShape(14.dp))
                .verticalScroll(rememberScrollState())
                .padding(14.dp),
        ) {
            when (selectedPage) {
                SettingsPage.SYSTEM -> SystemSettingsPage(settings = settings, onIntent = onIntent)
                SettingsPage.LAUNCHER -> LauncherSettingsPage(settings = settings, onIntent = onIntent)
                SettingsPage.THEME -> ThemeSettingsPage(settings = settings, onIntent = onIntent)
                SettingsPage.LANGUAGE -> LanguageSettingsPage(settings = settings, onIntent = onIntent)
                SettingsPage.ABOUT -> AboutSettingsPage()
            }
        }
    }
}

@Composable
private fun pageLabel(page: SettingsPage): String = when (page) {
    SettingsPage.SYSTEM -> stringResource(R.string.settings_page_system)
    SettingsPage.LAUNCHER -> stringResource(R.string.settings_page_launcher)
    SettingsPage.THEME -> stringResource(R.string.settings_page_theme)
    SettingsPage.LANGUAGE -> stringResource(R.string.settings_page_language)
    SettingsPage.ABOUT -> stringResource(R.string.settings_page_about)
}
