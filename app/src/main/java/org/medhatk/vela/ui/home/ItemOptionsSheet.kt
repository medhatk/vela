package org.medhatk.vela.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.medhatk.vela.R
import org.medhatk.vela.core.theme.VelaTheme
import org.medhatk.vela.core.ui.velaPressScale
import org.medhatk.vela.domain.HomeRowCard
import org.medhatk.vela.domain.LibrarySortMode
import org.medhatk.vela.ui.media.TransportButton

enum class ItemOptionAction {
    TOGGLE_PIN,
    START_MOVE,
    CHANGE_CARD_IMAGE,
    RESET_CARD_IMAGE,
    ADD_TO_CATEGORY,
    TOGGLE_LIBRARY_SORT,
    TOGGLE_GAME_OVERRIDE,
    TOGGLE_ALL_GAMES,
    APP_INFO,
    UNINSTALL,
    REMOVE_EMULATED_GAME,
}

data class OptionsSheetState(
    val card: HomeRowCard.AppCard,
    val options: List<ItemOptionAction>,
    val selectedOptionIndex: Int,
    val showAllGamesOnHome: Boolean,
    val librarySortMode: LibrarySortMode = LibrarySortMode.NAME,
)

@Composable
internal fun ItemOptionsSheet(
    state: OptionsSheetState,
    onSelectOption: (ItemOptionAction) -> Unit,
    onDismiss: () -> Unit,
) {
    val theme = VelaTheme.spec
    val shape = RoundedCornerShape(20.dp)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.56f))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .padding(24.dp)
                .widthIn(min = 300.dp, max = 420.dp)
                .fillMaxWidth()
                .clip(shape)
                .background(theme.surface.panelDeep.copy(alpha = 0.97f))
                .border(1.dp, theme.surface.borderHighlight, shape)
                .clickable(enabled = false) {}
                .verticalScroll(rememberScrollState())
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = state.card.item.label,
                    color = theme.ink.textPrimary,
                    style = VelaTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(end = 12.dp),
                )
                TransportButton(label = stringResource(R.string.media_close), onClick = onDismiss)
            }
            Spacer(modifier = Modifier.height(2.dp))
            state.options.forEachIndexed { index, option ->
                val focused = index == state.selectedOptionIndex
                OptionRow(
                    label = optionLabel(option, state),
                    focused = focused,
                    isDestructive = option == ItemOptionAction.UNINSTALL ||
                        option == ItemOptionAction.REMOVE_EMULATED_GAME,
                    onClick = { onSelectOption(option) },
                )
            }
        }
    }
}

@Composable
private fun OptionRow(
    label: String,
    focused: Boolean,
    isDestructive: Boolean,
    onClick: () -> Unit,
) {
    val theme = VelaTheme.spec
    val rowShape = RoundedCornerShape(12.dp)
    val interaction = remember { MutableInteractionSource() }
    val bg = if (focused) theme.ink.selectionFill else theme.surface.panel.copy(alpha = 0.65f)
    val fg = when {
        isDestructive -> theme.ink.danger
        focused -> theme.ink.selectionInk
        else -> theme.ink.textPrimary
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .velaPressScale(interaction)
            .clip(rowShape)
            .background(bg)
            .border(
                width = 1.dp,
                color = if (focused) theme.ink.selectionEdge else theme.surface.border,
                shape = rowShape,
            )
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(
            text = label,
            color = fg,
            style = VelaTheme.typography.titleMedium,
        )
    }
}

@Composable
private fun optionLabel(
    option: ItemOptionAction,
    state: OptionsSheetState,
): String = stringResource(optionLabelRes(option, state))

private fun optionLabelRes(
    option: ItemOptionAction,
    state: OptionsSheetState,
): Int = STATIC_OPTION_LABELS[option] ?: dynamicOptionLabelRes(option, state)

private fun dynamicOptionLabelRes(
    option: ItemOptionAction,
    state: OptionsSheetState,
): Int = when (option) {
    ItemOptionAction.TOGGLE_PIN -> if (state.card.metadata.isPinned) R.string.option_unpin else R.string.option_pin
    ItemOptionAction.TOGGLE_LIBRARY_SORT -> if (state.librarySortMode == LibrarySortMode.NAME) {
        R.string.option_sort_by_recent
    } else {
        R.string.option_sort_by_name
    }

    ItemOptionAction.TOGGLE_GAME_OVERRIDE -> if (state.card.isGameEffective) {
        R.string.option_mark_as_app
    } else {
        R.string.option_mark_as_game
    }

    else -> if (state.showAllGamesOnHome) R.string.option_recent_games_only else R.string.option_show_all_games
}

private val STATIC_OPTION_LABELS: Map<ItemOptionAction, Int> = mapOf(
    ItemOptionAction.START_MOVE to R.string.option_move,
    ItemOptionAction.CHANGE_CARD_IMAGE to R.string.option_change_card_image,
    ItemOptionAction.RESET_CARD_IMAGE to R.string.option_reset_card_image,
    ItemOptionAction.ADD_TO_CATEGORY to R.string.option_add_to_category,
    ItemOptionAction.APP_INFO to R.string.option_app_info,
    ItemOptionAction.UNINSTALL to R.string.option_uninstall,
    ItemOptionAction.REMOVE_EMULATED_GAME to R.string.option_remove_emulated_game,
)
