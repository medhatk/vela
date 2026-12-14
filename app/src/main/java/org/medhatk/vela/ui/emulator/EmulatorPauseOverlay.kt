package org.medhatk.vela.ui.emulator

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.medhatk.vela.R
import org.medhatk.vela.core.theme.VelaTheme
import org.medhatk.vela.core.ui.VelaActionGlyph
import org.medhatk.vela.core.ui.VelaTouchPill
import org.medhatk.vela.ui.media.TransportButton

internal data class EmulatorPauseState(
    val gameTitle: String,
    val coreSubtitle: String,
    val fastForward: Boolean,
    val showTouchControls: Boolean,
    val populatedSlots: Set<Int>,
    val statusNotice: String?,
)

internal data class EmulatorPauseCallbacks(
    val onResume: () -> Unit,
    val onSaveSlot: (Int) -> Unit,
    val onLoadSlot: (Int) -> Unit,
    val onToggleFastForward: () -> Unit,
    val onToggleTouchControls: () -> Unit,
    val onReset: () -> Unit,
    val onExit: () -> Unit,
)

@Composable
internal fun EmulatorPauseOverlay(
    state: EmulatorPauseState,
    callbacks: EmulatorPauseCallbacks,
) {
    val theme = VelaTheme.spec
    val shape = RoundedCornerShape(22.dp)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.70f))
            .clickable(onClick = callbacks.onResume),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .padding(20.dp)
                .widthIn(min = 320.dp, max = 560.dp)
                .fillMaxWidth()
                .clip(shape)
                .background(theme.surface.panelDeep.copy(alpha = 0.97f))
                .border(1.dp, theme.surface.borderHighlight, shape)
                .clickable(enabled = false) {}
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            PauseHeader(state = state, onResume = callbacks.onResume)
            state.statusNotice?.let { notice ->
                Text(text = notice, color = theme.ink.accent, style = VelaTheme.typography.label)
            }
            SaveLoadRow(
                title = stringResource(R.string.emu_save_state),
                populatedSlots = state.populatedSlots,
                onClickSlot = callbacks.onSaveSlot,
            )
            SaveLoadRow(
                title = stringResource(R.string.emu_load_state),
                populatedSlots = state.populatedSlots,
                onClickSlot = callbacks.onLoadSlot,
            )
            PauseActionsRow(state = state, callbacks = callbacks)
        }
    }
}

@Composable
private fun PauseHeader(state: EmulatorPauseState, onResume: () -> Unit) {
    val theme = VelaTheme.spec
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = state.gameTitle,
                color = theme.ink.textPrimary,
                style = VelaTheme.typography.titleLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = state.coreSubtitle,
                color = theme.ink.textSecondary,
                style = VelaTheme.typography.label,
            )
        }
        VelaTouchPill(
            label = stringResource(R.string.emu_resume),
            glyph = VelaActionGlyph.CONFIRM,
            primary = true,
            onClick = onResume,
        )
    }
}

@Composable
private fun SaveLoadRow(
    title: String,
    populatedSlots: Set<Int>,
    onClickSlot: (Int) -> Unit,
) {
    val theme = VelaTheme.spec
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = title, color = theme.ink.textPrimary, style = VelaTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(1, 2, 3).forEach { slot ->
                val badge = if (slot in populatedSlots) "$slot •" else "$slot"
                TransportButton(label = badge, active = slot in populatedSlots, onClick = { onClickSlot(slot) })
            }
        }
    }
}

@Composable
private fun PauseActionsRow(
    state: EmulatorPauseState,
    callbacks: EmulatorPauseCallbacks,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            val speedLabel = if (state.fastForward) {
                stringResource(R.string.emu_speed_2x)
            } else {
                stringResource(R.string.emu_speed_1x)
            }
            TransportButton(label = speedLabel, active = state.fastForward, onClick = callbacks.onToggleFastForward)
            TransportButton(
                label = stringResource(R.string.emu_touch_controls),
                active = state.showTouchControls,
                onClick = callbacks.onToggleTouchControls,
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            TransportButton(label = stringResource(R.string.emu_reset), onClick = callbacks.onReset)
            VelaTouchPill(
                label = stringResource(R.string.emu_exit),
                glyph = VelaActionGlyph.BACK,
                onClick = callbacks.onExit,
            )
        }
    }
}
