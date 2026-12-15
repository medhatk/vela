package org.medhatk.vela.ui.home

import org.medhatk.vela.core.input.FocusNavigationBounds
import org.medhatk.vela.core.input.FocusReducer
import org.medhatk.vela.core.input.VelaAction
import org.medhatk.vela.core.input.VelaTab
import org.medhatk.vela.domain.AppMetadata
import org.medhatk.vela.domain.HomeCatalogBuilder
import org.medhatk.vela.domain.HomeRowCard
import org.medhatk.vela.ui.search.SearchUiState
import org.medhatk.vela.ui.settings.SettingsPage

internal sealed interface HomeActionSideEffect {
    data class ActivateCard(val card: HomeRowCard) : HomeActionSideEffect
    data class ExecuteOption(val option: ItemOptionAction) : HomeActionSideEffect
    data class SelectTab(val tab: VelaTab) : HomeActionSideEffect
    data class PersistPosition(val tab: VelaTab, val selectedKey: String?) : HomeActionSideEffect
    data class ReorderPinned(val orderedKeys: List<String>, val newIndex: Int) : HomeActionSideEffect
    data object ToggleStandbyLowPower : HomeActionSideEffect
}

internal data class HomeActionOutcome(
    val updated: HomeInteractionState,
    val sideEffect: HomeActionSideEffect? = null,
    val markUserNavigated: Boolean = false,
)

/**
 * Pure reducer turning a [VelaAction] and current [HomeUiState] into updated interaction state
 * plus an optional side-effect for [HomeViewModel].
 */
internal object HomeActionReducer {

    private const val SEARCH_GRID_COLUMNS = 4

    fun reduce(
        current: HomeInteractionState,
        state: HomeUiState,
        action: VelaAction,
        libraryColumns: Int,
    ): HomeActionOutcome = reduceDismissibleOverlay(current, state, action)
        ?: when {
            state.searchState != null -> reduceSearch(current, state.searchState, action)
            state.optionsSheet != null -> reduceOptions(current, state.optionsSheet, action)
            state.isMoveMode -> reduceMoveMode(current, state, action)
            else -> reduceMain(current, state, action, libraryColumns)
        }

    private fun reduceDismissibleOverlay(
        current: HomeInteractionState,
        state: HomeUiState,
        action: VelaAction,
    ): HomeActionOutcome? = when {
        state.isStandbyOpen -> reduceStandbyAction(current, action)
        state.isSettingsOpen -> reduceSettingsOverlayAction(current, action)
        state.isControlCenterOpen -> reduceControlCenterAction(current, action)
        state.aboutGameTarget != null -> reduceGameAboutAction(current, action)
        state.categoryAssign != null || state.categoryPicker != null ->
            reduceCategoryOverlayAction(current, state, action)

        else -> null
    }

    private fun reduceSearch(
        current: HomeInteractionState,
        search: SearchUiState,
        action: VelaAction,
    ): HomeActionOutcome = when (action) {
        is VelaAction.Move -> HomeActionOutcome(
            updated = current.copy(
                searchSelectedIndex = stepGridIndex(
                    currentIndex = search.selectedIndex,
                    size = search.results.size,
                    columns = SEARCH_GRID_COLUMNS,
                    direction = action.direction,
                ),
            ),
        )

        VelaAction.Confirm -> {
            val item = search.results.getOrNull(search.selectedIndex)
            val effect = item?.let {
                HomeActionSideEffect.ActivateCard(
                    HomeRowCard.AppCard(it, AppMetadata(it.key), it.isSystemGame),
                )
            }
            HomeActionOutcome(updated = current, sideEffect = effect)
        }

        VelaAction.Back, VelaAction.Search -> HomeActionOutcome(
            updated = current.copy(isSearchOpen = false, searchQuery = "", searchSelectedIndex = 0),
        )

        else -> HomeActionOutcome(updated = current)
    }

    private fun reduceOptions(
        current: HomeInteractionState,
        sheet: OptionsSheetState,
        action: VelaAction,
    ): HomeActionOutcome = when (action) {
        is VelaAction.Move -> HomeActionOutcome(
            updated = current.copy(
                selectedOptionIndex = stepListIndex(sheet.selectedOptionIndex, sheet.options.size, action.direction),
            ),
        )

        VelaAction.Confirm -> HomeActionOutcome(
            updated = current,
            sideEffect = sheet.options.getOrNull(sheet.selectedOptionIndex)
                ?.let(HomeActionSideEffect::ExecuteOption),
        )

        VelaAction.Back, VelaAction.Options -> HomeActionOutcome(updated = current.copy(isOptionsOpen = false))
        else -> HomeActionOutcome(updated = current)
    }

    private fun reduceMoveMode(
        current: HomeInteractionState,
        state: HomeUiState,
        action: VelaAction,
    ): HomeActionOutcome = when (action) {
        is VelaAction.Move -> {
            val delta = when (action.direction) {
                VelaAction.Direction.LEFT -> -1
                VelaAction.Direction.RIGHT -> 1
                else -> 0
            }
            val from = state.focusState.selectedIndex
            val reordered = if (delta != 0) {
                HomeCatalogBuilder.reorderAppKeys(state.cards, from, delta, state.settings.showAllGamesOnHome)
            } else {
                null
            }
            HomeActionOutcome(
                updated = current,
                sideEffect = reordered?.let { HomeActionSideEffect.ReorderPinned(it, from + delta) },
            )
        }

        VelaAction.Confirm, VelaAction.Back, VelaAction.Options -> HomeActionOutcome(
            updated = current.copy(isMoveMode = false),
        )

        else -> HomeActionOutcome(updated = current)
    }

    private fun reduceMain(
        current: HomeInteractionState,
        state: HomeUiState,
        action: VelaAction,
        libraryColumns: Int,
    ): HomeActionOutcome = when (action) {
        is VelaAction.Move -> reduceMainMove(current, state, action, libraryColumns)
        VelaAction.TabPrev, VelaAction.TabNext -> {
            val next = FocusReducer.reduce(current.focusState, action, FocusNavigationBounds(0))
            HomeActionOutcome(updated = current, sideEffect = HomeActionSideEffect.SelectTab(next.tab))
        }

        VelaAction.Confirm -> HomeActionOutcome(
            updated = current,
            sideEffect = state.cards.getOrNull(state.focusState.selectedIndex)
                ?.let(HomeActionSideEffect::ActivateCard),
        )

        else -> reduceMainOverlayTriggers(current, state, action)
    }

    private fun reduceMainMove(
        current: HomeInteractionState,
        state: HomeUiState,
        action: VelaAction.Move,
        libraryColumns: Int,
    ): HomeActionOutcome {
        val cols = if (state.focusState.tab == VelaTab.LIBRARY) libraryColumns else 1
        val next = FocusReducer.reduce(
            state = state.focusState,
            action = action,
            bounds = FocusNavigationBounds(itemCount = state.cards.size, columns = cols),
        )
        val key = state.cards.getOrNull(next.selectedIndex)?.cardKey
        return HomeActionOutcome(
            updated = current.copy(
                focusState = next,
                selectionByTab = current.selectionByTab + (next.tab to next.selectedIndex),
            ),
            sideEffect = HomeActionSideEffect.PersistPosition(next.tab, key),
            markUserNavigated = true,
        )
    }

    private fun reduceMainOverlayTriggers(
        current: HomeInteractionState,
        state: HomeUiState,
        action: VelaAction,
    ): HomeActionOutcome = when (action) {
        VelaAction.Options -> openOptionsOutcome(current, state)
        VelaAction.Categories -> openCategoriesOutcome(current, state.focusState.tab)
        VelaAction.Search -> HomeActionOutcome(
            updated = current.copy(
                isSearchOpen = true,
                searchQuery = "",
                searchSelectedIndex = 0,
                isMoveMode = false,
            ),
        )

        VelaAction.Back -> HomeActionOutcome(
            updated = current,
            sideEffect = HomeActionSideEffect.SelectTab(VelaTab.GAMES).takeIf { state.focusState.tab != VelaTab.GAMES },
        )

        VelaAction.QuickSettings -> HomeActionOutcome(
            updated = current.copy(
                isSettingsOpen = true,
                initialSettingsPage = SettingsPage.THEME,
                isControlCenterOpen = false,
                isMoveMode = false,
            ),
        )

        VelaAction.ControlCenter -> HomeActionOutcome(
            updated = current.copy(isControlCenterOpen = true, isMoveMode = false),
        )

        VelaAction.Standby -> HomeActionOutcome(
            updated = current.copy(
                isStandbyOpen = true,
                isControlCenterOpen = false,
                isMoveMode = false,
            ),
        )

        VelaAction.Settings -> HomeActionOutcome(
            updated = current.copy(
                isSettingsOpen = true,
                initialSettingsPage = SettingsPage.SYSTEM,
                isControlCenterOpen = false,
                isMoveMode = false,
            ),
        )

        else -> HomeActionOutcome(updated = current)
    }

    private fun openOptionsOutcome(
        current: HomeInteractionState,
        state: HomeUiState,
    ): HomeActionOutcome {
        val selected = state.cards.getOrNull(state.focusState.selectedIndex)
        val updated = if (selected is HomeRowCard.AppCard) {
            current.copy(isOptionsOpen = true, selectedOptionIndex = 0, isMoveMode = false)
        } else {
            current
        }
        return HomeActionOutcome(updated = updated)
    }

    private fun openCategoriesOutcome(
        current: HomeInteractionState,
        tab: VelaTab,
    ): HomeActionOutcome {
        val canFilter = tab == VelaTab.GAMES || tab == VelaTab.LIBRARY
        return HomeActionOutcome(
            updated = if (canFilter) current.copy(isCategoryPickerOpen = true, isMoveMode = false) else current,
        )
    }

    private fun stepListIndex(currentIndex: Int, size: Int, direction: VelaAction.Direction): Int {
        val delta = when (direction) {
            VelaAction.Direction.UP -> -1
            VelaAction.Direction.DOWN -> 1
            else -> 0
        }
        return if (delta == 0 || size <= 0) {
            currentIndex
        } else {
            ((currentIndex + delta) % size + size) % size
        }
    }
}

private fun reduceStandbyAction(
    current: HomeInteractionState,
    action: VelaAction,
): HomeActionOutcome = if (action == VelaAction.ToggleStandbyLowPower) {
    HomeActionOutcome(updated = current, sideEffect = HomeActionSideEffect.ToggleStandbyLowPower)
} else {
    HomeActionOutcome(updated = current.copy(isStandbyOpen = false))
}

private fun reduceSettingsOverlayAction(
    current: HomeInteractionState,
    action: VelaAction,
): HomeActionOutcome = HomeActionOutcome(
    updated = if (action == VelaAction.Back || action == VelaAction.Settings) {
        current.copy(isSettingsOpen = false)
    } else {
        current
    },
)

private fun reduceCategoryOverlayAction(
    current: HomeInteractionState,
    state: HomeUiState,
    action: VelaAction,
): HomeActionOutcome = when {
    state.categoryAssign != null && action == VelaAction.Back ->
        HomeActionOutcome(updated = current.copy(assignTargetItemKey = null))

    state.categoryPicker != null && (action == VelaAction.Back || action == VelaAction.Categories) ->
        HomeActionOutcome(updated = current.copy(isCategoryPickerOpen = false))

    else -> HomeActionOutcome(updated = current)
}

private fun reduceControlCenterAction(
    current: HomeInteractionState,
    action: VelaAction,
): HomeActionOutcome = when (action) {
    VelaAction.Back, VelaAction.ControlCenter -> HomeActionOutcome(updated = current.copy(isControlCenterOpen = false))
    VelaAction.Standby -> HomeActionOutcome(
        updated = current.copy(isControlCenterOpen = false, isStandbyOpen = true),
    )

    VelaAction.Settings -> HomeActionOutcome(
        updated = current.copy(
            isControlCenterOpen = false,
            isSettingsOpen = true,
            initialSettingsPage = SettingsPage.SYSTEM,
        ),
    )

    VelaAction.QuickSettings -> HomeActionOutcome(
        updated = current.copy(
            isControlCenterOpen = false,
            isSettingsOpen = true,
            initialSettingsPage = SettingsPage.THEME,
        ),
    )

    else -> HomeActionOutcome(updated = current)
}

private fun reduceGameAboutAction(
    current: HomeInteractionState,
    action: VelaAction,
): HomeActionOutcome = HomeActionOutcome(
    updated = if (action == VelaAction.Back || action == VelaAction.Options) {
        current.copy(aboutGameTarget = null)
    } else {
        current
    },
)

private fun stepGridIndex(
    currentIndex: Int,
    size: Int,
    columns: Int,
    direction: VelaAction.Direction,
): Int {
    if (size <= 0) return 0
    val clamped = currentIndex.coerceIn(0, size - 1)
    val delta = when (direction) {
        VelaAction.Direction.LEFT -> -1
        VelaAction.Direction.RIGHT -> 1
        VelaAction.Direction.UP -> -columns
        VelaAction.Direction.DOWN -> columns
    }
    val next = clamped + delta
    return if (next in 0 until size) next else clamped
}
