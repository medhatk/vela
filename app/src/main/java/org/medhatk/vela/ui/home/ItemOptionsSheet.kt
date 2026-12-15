package org.medhatk.vela.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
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
import org.medhatk.vela.core.ui.velaCardHalo
import org.medhatk.vela.core.ui.velaPressScale
import org.medhatk.vela.domain.HomeRowCard
import org.medhatk.vela.domain.LibrarySortMode
import org.medhatk.vela.ui.media.TransportButton

enum class ItemOptionAction {
    TOGGLE_PIN,
    START_MOVE,
    CHANGE_CARD_IMAGE,
    RESET_CARD_IMAGE,
    GAME_ABOUT,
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

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.56f))
            .clickable(onClick = onDismiss)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.Center,
    ) {
        val isCompactLandscape = maxWidth >= 600.dp && maxHeight < 500.dp
        Column(
            modifier = Modifier
                .padding(if (isCompactLandscape) 12.dp else 24.dp)
                .widthIn(min = 300.dp, max = if (isCompactLandscape) 640.dp else 420.dp)
                .fillMaxWidth()
                .velaCardHalo(focused = true, cornerRadius = 20.dp)
                .clip(shape)
                .background(theme.surface.panelDeep.copy(alpha = 0.95f))
                .clickable(enabled = false) {}
                .verticalScroll(rememberScrollState())
                .padding(if (isCompactLandscape) 14.dp else 18.dp),
            verticalArrangement = Arrangement.spacedBy(if (isCompactLandscape) 6.dp else 8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = state.card.item.label,
                    color = theme.ink.textPrimary,
                    style = if (isCompactLandscape) {
                        VelaTheme.typography.titleMedium
                    } else {
                        VelaTheme.typography.titleLarge
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(end = 12.dp),
                )
                TransportButton(label = stringResource(R.string.media_close), onClick = onDismiss)
            }
            Spacer(modifier = Modifier.height(2.dp))
            OptionsSheetItems(
                state = state,
                isCompactLandscape = isCompactLandscape,
                onSelectOption = onSelectOption,
            )
        }
    }
}

@Composable
private fun OptionsSheetItems(
    state: OptionsSheetState,
    isCompactLandscape: Boolean,
    onSelectOption: (ItemOptionAction) -> Unit,
) {
    if (isCompactLandscape && state.options.size > 4) {
        state.options.chunked(2).forEachIndexed { rowIdx, pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                pair.forEachIndexed { colIdx, option ->
                    val idx = rowIdx * 2 + colIdx
                    OptionRow(
                        label = optionLabel(option, state),
                        focused = idx == state.selectedOptionIndex,
                        isDestructive = isDestructiveOption(option),
                        compact = true,
                        modifier = Modifier.weight(1f),
                        onClick = { onSelectOption(option) },
                    )
                }
                if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
            }
        }
    } else {
        state.options.forEachIndexed { index, option ->
            OptionRow(
                label = optionLabel(option, state),
                focused = index == state.selectedOptionIndex,
                isDestructive = isDestructiveOption(option),
                compact = isCompactLandscape,
                onClick = { onSelectOption(option) },
            )
        }
    }
}

private fun isDestructiveOption(option: ItemOptionAction): Boolean =
    option == ItemOptionAction.UNINSTALL || option == ItemOptionAction.REMOVE_EMULATED_GAME

@Composable
private fun OptionRow(
    label: String,
    focused: Boolean,
    isDestructive: Boolean,
    compact: Boolean = false,
    modifier: Modifier = Modifier,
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
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = if (compact) 38.dp else 48.dp)
            .velaPressScale(interaction)
            .clip(rowShape)
            .background(bg)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(
                horizontal = if (compact) 12.dp else 16.dp,
                vertical = if (compact) 8.dp else 12.dp,
            ),
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(
            text = label,
            color = fg,
            style = if (compact) VelaTheme.typography.label else VelaTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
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
    ItemOptionAction.GAME_ABOUT to R.string.option_game_about,
    ItemOptionAction.ADD_TO_CATEGORY to R.string.option_add_to_category,
    ItemOptionAction.APP_INFO to R.string.option_app_info,
    ItemOptionAction.UNINSTALL to R.string.option_uninstall,
    ItemOptionAction.REMOVE_EMULATED_GAME to R.string.option_remove_emulated_game,
)
