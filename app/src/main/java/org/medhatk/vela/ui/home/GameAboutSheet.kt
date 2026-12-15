package org.medhatk.vela.ui.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.medhatk.vela.R
import org.medhatk.vela.core.theme.VelaTheme
import org.medhatk.vela.core.ui.VelaActionGlyph
import org.medhatk.vela.core.ui.VelaIconPillButton
import org.medhatk.vela.core.ui.velaCardHalo
import org.medhatk.vela.domain.EmulatedGame
import org.medhatk.vela.emulation.RomAboutInfo
import org.medhatk.vela.emulation.RomMetadataReader

@Composable
internal fun GameAboutSheet(
    target: GameAboutTarget,
    loadAboutInfo: (EmulatedGame) -> RomAboutInfo?,
    loadCardArtwork: (String) -> ImageBitmap?,
    onDismiss: () -> Unit,
) {
    val theme = VelaTheme.spec
    val shape = RoundedCornerShape(22.dp)
    val backdropInteraction = remember { MutableInteractionSource() }
    val panelInteraction = remember { MutableInteractionSource() }
    val aboutInfo by produceState<RomAboutInfo?>(initialValue = null, key1 = target.game.id) {
        value = withContext(Dispatchers.IO) { loadAboutInfo(target.game) }
    }
    val artwork by produceState<ImageBitmap?>(initialValue = null, key1 = target.artworkUri) {
        value = target.artworkUri?.let { uri -> withContext(Dispatchers.IO) { loadCardArtwork(uri) } }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.58f))
            .clickable(interactionSource = backdropInteraction, indication = null, onClick = onDismiss),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .padding(24.dp)
                .widthIn(min = 320.dp, max = 500.dp)
                .fillMaxWidth()
                .velaCardHalo(focused = true, cornerRadius = 22.dp)
                .clip(shape)
                .background(theme.surface.panelDeep.copy(alpha = 0.95f))
                .clickable(interactionSource = panelInteraction, indication = null) {}
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            GameAboutHeader(title = target.game.title, badge = aboutInfo?.systemBadge, onDismiss = onDismiss)
            artwork?.let { img ->
                Image(
                    bitmap = img,
                    contentDescription = target.game.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                        .clip(RoundedCornerShape(14.dp)),
                )
            }
            if (aboutInfo == null) {
                Box(modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = theme.ink.accent)
                }
            } else {
                GameAboutMetadataRows(info = aboutInfo!!)
            }
        }
    }
}

@Composable
private fun GameAboutHeader(title: String, badge: String?, onDismiss: () -> Unit) {
    val theme = VelaTheme.spec
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = title,
                color = theme.ink.textPrimary,
                style = VelaTheme.typography.titleLarge,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (badge != null) {
                Text(
                    text = "${stringResource(R.string.game_about_title)} · $badge",
                    color = theme.ink.accent,
                    style = VelaTheme.typography.label,
                )
            }
        }
        VelaIconPillButton(
            glyph = VelaActionGlyph.CLOSE,
            contentDesc = stringResource(R.string.media_close),
            onClick = onDismiss,
        )
    }
}

@Composable
private fun GameAboutMetadataRows(info: RomAboutInfo) {
    val theme = VelaTheme.spec
    val rows = buildOnlineMetadataRows(info) + buildHeaderMetadataRows(info) + buildFileMetadataRows(info)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(theme.surface.panel.copy(alpha = 0.72f))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (!info.hasAnyRichMetadata) {
            Text(
                text = stringResource(R.string.game_about_no_embedded),
                color = theme.ink.textSecondary,
                style = VelaTheme.typography.badge,
            )
        }
        rows.forEach { (label, value) ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Text(
                    text = label,
                    color = theme.ink.textSecondary,
                    style = VelaTheme.typography.label,
                    modifier = Modifier.padding(end = 12.dp),
                )
                Text(
                    text = value,
                    color = theme.ink.textPrimary,
                    style = VelaTheme.typography.label,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun buildOnlineMetadataRows(info: RomAboutInfo): List<Pair<String, String>> {
    val online = info.onlineMetadata ?: return emptyList()
    return buildList {
        online.developer?.let { add(stringResource(R.string.game_about_developer) to it) }
        online.publisher?.let { add(stringResource(R.string.game_about_publisher) to it) }
        online.releaseYear?.let { add(stringResource(R.string.game_about_release_year) to it.toString()) }
        online.genre?.let { add(stringResource(R.string.game_about_genre) to it) }
        online.franchise?.let { add(stringResource(R.string.game_about_franchise) to it) }
        online.maxPlayers?.let { add(stringResource(R.string.game_about_players) to it.toString()) }
    }
}

@Composable
private fun buildHeaderMetadataRows(info: RomAboutInfo): List<Pair<String, String>> {
    val hdr = info.header
    val online = info.onlineMetadata
    val serial = hdr?.serialCode ?: online?.serial
    val region = hdr?.region ?: online?.region
    return buildList {
        hdr?.internalTitle?.let { add(stringResource(R.string.game_about_internal_title) to it) }
        serial?.let { add(stringResource(R.string.game_about_serial) to it) }
        region?.let { add(stringResource(R.string.game_about_region) to it) }
        hdr?.version?.let { add(stringResource(R.string.game_about_version) to it) }
        hdr?.formatLabel?.let { add(stringResource(R.string.game_about_format) to it) }
    }
}

@Composable
private fun buildFileMetadataRows(info: RomAboutInfo): List<Pair<String, String>> = buildList {
    add(stringResource(R.string.game_about_file) to info.fileName)
    info.fileSizeBytes?.let { bytes ->
        add(stringResource(R.string.game_about_size) to RomMetadataReader.formatByteSize(bytes))
    }
    add(stringResource(R.string.game_about_core) to info.coreSummary)
    val saveSummary = stringResource(
        if (info.hasMemoryCardSave) R.string.game_about_saves_with_sram else R.string.game_about_saves_only,
        info.savedSlotsCount,
    )
    add(stringResource(R.string.game_about_saves) to saveSummary)
}
