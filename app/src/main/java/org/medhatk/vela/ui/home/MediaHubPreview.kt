package org.medhatk.vela.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import org.medhatk.vela.core.ui.VelaActionGlyph
import org.medhatk.vela.core.ui.VelaGlyphBadge

@Composable
internal fun MediaHubPreview() {
    val theme = VelaTheme.spec
    val items = listOf(
        stringResource(R.string.media_music),
        stringResource(R.string.media_pictures),
        stringResource(R.string.media_videos),
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items.forEach { title ->
                val shape = RoundedCornerShape(14.dp)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .height(110.dp)
                        .clip(shape)
                        .background(theme.surface.panel)
                        .border(1.dp, theme.surface.border, shape)
                        .padding(14.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    VelaGlyphBadge(glyph = VelaActionGlyph.VELA_MARK, size = 28.dp)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = title,
                        color = theme.ink.textPrimary,
                        style = VelaTheme.typography.titleMedium,
                    )
                }
            }
        }
        Text(
            text = stringResource(R.string.media_coming_soon),
            color = theme.ink.textSecondary,
            style = VelaTheme.typography.body,
        )
    }
}
