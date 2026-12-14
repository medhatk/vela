package org.medhatk.vela.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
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
import org.medhatk.vela.core.ui.VelaActionHint
import org.medhatk.vela.domain.HomeRowCard
import org.medhatk.vela.domain.LibrarySortMode

enum class ItemOptionAction {
    TOGGLE_PIN,
    START_MOVE,
    ADD_TO_CATEGORY,
    TOGGLE_LIBRARY_SORT,
    TOGGLE_GAME_OVERRIDE,
    TOGGLE_ALL_GAMES,
    APP_INFO,
    UNINSTALL,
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
    val shape = RoundedCornerShape(14.dp)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.50f))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.BottomStart,
    ) {
        Column(
            modifier = Modifier
                .padding(start = 18.dp, bottom = 58.dp, end = 18.dp)
                .widthIn(min = 240.dp, max = 320.dp)
                .clip(shape)
                .background(theme.surface.panelDeep.copy(alpha = 0.96f))
                .border(1.dp, theme.surface.borderHighlight, shape)
                .clickable(enabled = false) {}
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = state.card.item.label,
                color = theme.ink.textSecondary,
                style = VelaTheme.typography.label,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(2.dp))
            state.options.forEachIndexed { index, option ->
                val focused = index == state.selectedOptionIndex
                OptionRow(
                    label = optionLabel(option, state),
                    focused = focused,
                    isDestructive = option == ItemOptionAction.UNINSTALL,
                    onClick = { onSelectOption(option) },
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                VelaActionHint(
                    glyph = VelaActionGlyph.CONFIRM,
                    label = stringResource(R.string.options_select),
                )
                VelaActionHint(
                    glyph = VelaActionGlyph.BACK,
                    label = stringResource(R.string.options_back),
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
    val rowShape = RoundedCornerShape(9.dp)
    val bg = if (focused) theme.ink.selectionFill else Color.Transparent
    val fg = when {
        isDestructive -> theme.ink.danger
        focused -> theme.ink.selectionInk
        else -> theme.ink.textPrimary
    }

    Text(
        text = label,
        color = fg,
        style = VelaTheme.typography.titleMedium,
        modifier = Modifier
            .fillMaxWidth()
            .clip(rowShape)
            .background(bg)
            .then(
                if (focused) Modifier.border(1.dp, theme.ink.selectionEdge, rowShape)
                else Modifier,
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 9.dp),
    )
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
    ItemOptionAction.ADD_TO_CATEGORY to R.string.option_add_to_category,
    ItemOptionAction.APP_INFO to R.string.option_app_info,
    ItemOptionAction.UNINSTALL to R.string.option_uninstall,
)
