package org.medhatk.vela.ui.home

import org.medhatk.vela.core.input.FocusNavigationBounds
import org.medhatk.vela.core.input.FocusReducer
import org.medhatk.vela.core.input.FocusState
import org.medhatk.vela.core.input.VelaAction
import org.medhatk.vela.core.input.VelaTab
import org.medhatk.vela.data.SystemStatusSnapshot
import org.medhatk.vela.domain.AppMetadata
import org.medhatk.vela.domain.HomeCatalogBuilder
import org.medhatk.vela.domain.HomeRowCard
import org.medhatk.vela.domain.LaunchItem
import org.medhatk.vela.domain.LauncherSettings

internal data class HomeInteractionState(
    val failedLaunchLabel: String? = null,
    val focusState: FocusState = FocusState(),
    val selectionByTab: Map<VelaTab, Int> = emptyMap(),
    val isMoveMode: Boolean = false,
    val isOptionsOpen: Boolean = false,
    val selectedOptionIndex: Int = 0,
    val showThemeStrip: Boolean = false,
    val homeResetCount: Long = 0L,
)

internal data class HomeStateInputs(
    val apps: List<LaunchItem>,
    val isLoading: Boolean,
    val metadata: Map<String, AppMetadata>,
    val settings: LauncherSettings,
    val status: SystemStatusSnapshot,
    val ui: HomeInteractionState,
)

/**
 * Pure assembler deriving [HomeUiState] and contextual option lists from repository flows.
 */
internal object HomeStateAssembler {

    fun assemble(inputs: HomeStateInputs): HomeUiState {
        val tab = inputs.ui.focusState.tab
        val cards = HomeCatalogBuilder.buildRow(
            tab = tab,
            allApps = inputs.apps,
            metadataByKey = inputs.metadata,
            showAllGamesOnHome = inputs.settings.showAllGamesOnHome,
        )
        val clamped = if (cards.isEmpty()) 0 else inputs.ui.focusState.selectedIndex.coerceIn(0, cards.lastIndex)
        val syncedFocus = inputs.ui.focusState.copy(
            selectedIndex = clamped,
            confirmSwapped = inputs.settings.confirmSwapped,
        )
        val selectedCard = cards.getOrNull(clamped) as? HomeRowCard.AppCard
        val sheet = if (inputs.ui.isOptionsOpen && selectedCard != null) {
            val options = buildOptions(selectedCard, tab, inputs.settings.showAllGamesOnHome)
            OptionsSheetState(
                card = selectedCard,
                options = options,
                selectedOptionIndex = inputs.ui.selectedOptionIndex.coerceIn(0, (options.size - 1).coerceAtLeast(0)),
                showAllGamesOnHome = inputs.settings.showAllGamesOnHome,
            )
        } else {
            null
        }
        return HomeUiState(
            cards = cards,
            isLoading = inputs.isLoading,
            failedLaunchLabel = inputs.ui.failedLaunchLabel,
            settings = inputs.settings,
            systemStatus = inputs.status,
            focusState = syncedFocus,
            isMoveMode = inputs.ui.isMoveMode && selectedCard != null,
            optionsSheet = sheet,
            showThemeStrip = inputs.ui.showThemeStrip,
            homeResetCount = inputs.ui.homeResetCount,
        )
    }

    fun applyMainMove(
        current: HomeInteractionState,
        state: HomeUiState,
        action: VelaAction.Move,
        libraryColumns: Int,
    ): HomeInteractionState {
        val cols = if (state.focusState.tab == VelaTab.LIBRARY) libraryColumns else 1
        val next = FocusReducer.reduce(
            state = state.focusState,
            action = action,
            bounds = FocusNavigationBounds(itemCount = state.cards.size, columns = cols),
        )
        return current.copy(
            focusState = next,
            selectionByTab = current.selectionByTab + (next.tab to next.selectedIndex),
        )
    }

    fun openOptionsIfApp(
        current: HomeInteractionState,
        state: HomeUiState,
    ): HomeInteractionState {
        val selected = state.cards.getOrNull(state.focusState.selectedIndex)
        return if (selected is HomeRowCard.AppCard) {
            current.copy(isOptionsOpen = true, selectedOptionIndex = 0, isMoveMode = false)
        } else {
            current
        }
    }

    private fun buildOptions(
        card: HomeRowCard.AppCard,
        tab: VelaTab,
        showAllGamesOnHome: Boolean,
    ): List<ItemOptionAction> = buildList {
        add(ItemOptionAction.TOGGLE_PIN)
        if ((tab == VelaTab.GAMES || tab == VelaTab.APPS) && HomeCatalogBuilder.canMoveCard(card, showAllGamesOnHome)) {
            add(ItemOptionAction.START_MOVE)
        }
        add(ItemOptionAction.TOGGLE_GAME_OVERRIDE)
        if (tab == VelaTab.GAMES) {
            add(ItemOptionAction.TOGGLE_ALL_GAMES)
        }
        add(ItemOptionAction.APP_INFO)
        add(ItemOptionAction.UNINSTALL)
    }
}
