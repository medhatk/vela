package org.medhatk.vela.ui.home

import org.medhatk.vela.core.input.FocusState
import org.medhatk.vela.core.input.VelaTab
import org.medhatk.vela.data.SystemStatusSnapshot
import org.medhatk.vela.domain.AppMetadata
import org.medhatk.vela.domain.AppSearchFilter
import org.medhatk.vela.domain.CatalogBuildRequest
import org.medhatk.vela.domain.Category
import org.medhatk.vela.domain.EmulatedGame
import org.medhatk.vela.domain.HomeCatalogBuilder
import org.medhatk.vela.domain.HomeRowCard
import org.medhatk.vela.domain.LaunchItem
import org.medhatk.vela.domain.LauncherSettings
import org.medhatk.vela.ui.library.CategoryAssignState
import org.medhatk.vela.ui.library.CategoryPickerState
import org.medhatk.vela.ui.library.LibraryHeaderState
import org.medhatk.vela.ui.search.SearchUiState
import org.medhatk.vela.ui.settings.SettingsPage

data class GameAboutTarget(
    val game: EmulatedGame,
    val artworkUri: String? = null,
)

internal data class HomeInteractionState(
    val failedLaunchLabel: String? = null,
    val focusState: FocusState = FocusState(),
    val selectionByTab: Map<VelaTab, Int> = emptyMap(),
    val isMoveMode: Boolean = false,
    val isOptionsOpen: Boolean = false,
    val selectedOptionIndex: Int = 0,
    val aboutGameTarget: GameAboutTarget? = null,
    val isCategoryPickerOpen: Boolean = false,
    val assignTargetItemKey: String? = null,
    val isSearchOpen: Boolean = false,
    val searchQuery: String = "",
    val searchSelectedIndex: Int = 0,
    val isControlCenterOpen: Boolean = false,
    val isStandbyOpen: Boolean = false,
    val isSettingsOpen: Boolean = false,
    val initialSettingsPage: SettingsPage = SettingsPage.SYSTEM,
    val homeResetCount: Long = 0L,
)

internal data class CategorySnapshot(
    val categories: List<Category> = emptyList(),
    val membershipsByCategory: Map<String, Set<String>> = emptyMap(),
)

internal data class HomeStateInputs(
    val apps: List<LaunchItem>,
    val isLoading: Boolean,
    val metadata: Map<String, AppMetadata>,
    val settings: LauncherSettings,
    val categorySnapshot: CategorySnapshot,
    val status: SystemStatusSnapshot,
    val ui: HomeInteractionState,
)

/**
 * Pure assembler deriving [HomeUiState] and category/search overlay models from repository flows.
 */
internal object HomeStateAssembler {

    fun assemble(inputs: HomeStateInputs): HomeUiState {
        val tab = inputs.ui.focusState.tab
        val activeCategory = resolveActiveCategory(tab, inputs.settings, inputs.categorySnapshot.categories)
        val activeKeys = activeCategory?.let { inputs.categorySnapshot.membershipsByCategory[it.id].orEmpty() }
        val effectiveApps = if (inputs.settings.hideDuplicateApps) {
            inputs.apps.distinctBy { it.label.lowercase() }
        } else {
            inputs.apps
        }
        val cards = HomeCatalogBuilder.buildRow(
            CatalogBuildRequest(
                tab = tab,
                allApps = effectiveApps,
                metadataByKey = inputs.metadata,
                showAllGamesOnHome = inputs.settings.showAllGamesOnHome,
                activeCategoryItemKeys = activeKeys,
                librarySortMode = inputs.settings.librarySortMode,
            ),
        )
        val clamped = if (cards.isEmpty()) 0 else inputs.ui.focusState.selectedIndex.coerceIn(0, cards.lastIndex)
        val syncedFocus = inputs.ui.focusState.copy(
            selectedIndex = clamped,
            confirmSwapped = inputs.settings.confirmSwapped,
        )
        val selectedCard = cards.getOrNull(clamped) as? HomeRowCard.AppCard
        val visibleApps = effectiveApps.filterNot { inputs.metadata[it.key]?.isHidden == true }

        return HomeUiState(
            cards = cards,
            isLoading = inputs.isLoading,
            failedLaunchLabel = inputs.ui.failedLaunchLabel,
            settings = inputs.settings,
            systemStatus = inputs.status,
            focusState = syncedFocus,
            isMoveMode = inputs.ui.isMoveMode && selectedCard != null,
            optionsSheet = buildOptionsSheet(inputs.ui, selectedCard, tab, inputs.settings),
            aboutGameTarget = inputs.ui.aboutGameTarget,
            activeCategoryName = activeCategory?.name,
            activeCategoryBackgroundUri = activeCategory?.backgroundUri,
            libraryHeader = LibraryHeaderState(
                categoryName = activeCategory?.name,
                itemCount = cards.count { it is HomeRowCard.AppCard },
                sortMode = inputs.settings.librarySortMode,
            ),
            categoryPicker = buildCategoryPicker(inputs, tab, activeCategory, visibleApps),
            categoryAssign = buildCategoryAssign(inputs),
            searchState = buildSearchState(inputs.ui, visibleApps, inputs.metadata),
            isControlCenterOpen = inputs.ui.isControlCenterOpen,
            isStandbyOpen = inputs.ui.isStandbyOpen,
            isSettingsOpen = inputs.ui.isSettingsOpen,
            initialSettingsPage = inputs.ui.initialSettingsPage,
            homeResetCount = inputs.ui.homeResetCount,
        )
    }

    fun resolveRestoredIndex(inputs: HomeStateInputs, targetTab: VelaTab, lastSelectedKey: String?): Int {
        val activeCategory = resolveActiveCategory(targetTab, inputs.settings, inputs.categorySnapshot.categories)
        val activeKeys = activeCategory?.let { inputs.categorySnapshot.membershipsByCategory[it.id].orEmpty() }
        val cards = HomeCatalogBuilder.buildRow(
            CatalogBuildRequest(
                tab = targetTab,
                allApps = inputs.apps,
                metadataByKey = inputs.metadata,
                showAllGamesOnHome = inputs.settings.showAllGamesOnHome,
                activeCategoryItemKeys = activeKeys,
                librarySortMode = inputs.settings.librarySortMode,
            ),
        )
        val found = lastSelectedKey?.let { key -> cards.indexOfFirst { it.cardKey == key } } ?: -1
        return if (found >= 0) found else 0
    }

    private fun resolveActiveCategory(
        tab: VelaTab,
        settings: LauncherSettings,
        categories: List<Category>,
    ): Category? {
        val targetId = when (tab) {
            VelaTab.GAMES -> settings.gamesCategoryId
            VelaTab.LIBRARY -> settings.libraryCategoryId
            is VelaTab.System, VelaTab.APPS, VelaTab.MEDIA -> null
        }
        return targetId?.let { id -> categories.firstOrNull { it.id == id } }
    }

    private fun buildOptionsSheet(
        ui: HomeInteractionState,
        selectedCard: HomeRowCard.AppCard?,
        tab: VelaTab,
        settings: LauncherSettings,
    ): OptionsSheetState? {
        if (!ui.isOptionsOpen || selectedCard == null) return null
        val options = buildOptions(selectedCard, tab, settings.showAllGamesOnHome)
        return OptionsSheetState(
            card = selectedCard,
            options = options,
            selectedOptionIndex = ui.selectedOptionIndex.coerceIn(0, (options.size - 1).coerceAtLeast(0)),
            showAllGamesOnHome = settings.showAllGamesOnHome,
            librarySortMode = settings.librarySortMode,
        )
    }

    private fun buildCategoryPicker(
        inputs: HomeStateInputs,
        tab: VelaTab,
        activeCategory: Category?,
        visibleApps: List<LaunchItem>,
    ): CategoryPickerState? {
        if (!inputs.ui.isCategoryPickerOpen) return null
        val pool = if (tab == VelaTab.GAMES) {
            visibleApps.filter { item ->
                val meta = inputs.metadata[item.key] ?: AppMetadata(item.key)
                HomeCatalogBuilder.isEffectiveGame(item, meta)
            }
        } else {
            visibleApps
        }
        val poolKeys = pool.mapTo(HashSet()) { it.key }
        val counts = inputs.categorySnapshot.categories.associate { cat ->
            val members = inputs.categorySnapshot.membershipsByCategory[cat.id].orEmpty()
            cat.id to members.count { it in poolKeys }
        }
        return CategoryPickerState(
            categories = inputs.categorySnapshot.categories,
            countsByCategoryId = counts,
            totalCount = pool.size,
            activeCategoryId = activeCategory?.id,
        )
    }

    private fun buildCategoryAssign(inputs: HomeStateInputs): CategoryAssignState? {
        val targetKey = inputs.ui.assignTargetItemKey
        val targetApp = targetKey?.let { key -> inputs.apps.firstOrNull { it.key == key } }
        return targetApp?.let { app ->
            val assigned = inputs.categorySnapshot.membershipsByCategory
                .filterValues { app.key in it }
                .keys
            CategoryAssignState(
                targetApp = app,
                categories = inputs.categorySnapshot.categories,
                assignedCategoryIds = assigned,
            )
        }
    }

    private fun buildSearchState(
        ui: HomeInteractionState,
        visibleApps: List<LaunchItem>,
        metadata: Map<String, AppMetadata>,
    ): SearchUiState? {
        if (!ui.isSearchOpen) return null
        val results = AppSearchFilter.filter(visibleApps, ui.searchQuery)
        val clamped = if (results.isEmpty()) 0 else ui.searchSelectedIndex.coerceIn(0, results.lastIndex)
        val artworkByKey = buildMap {
            for (item in results) {
                val uri = metadata[item.key]?.customArtworkUri ?: item.emulatedGame?.coverArtworkUri
                if (uri != null) put(item.key, uri)
            }
        }
        return SearchUiState(
            query = ui.searchQuery,
            results = results,
            selectedIndex = clamped,
            artworkByKey = artworkByKey,
        )
    }

    private fun buildOptions(
        card: HomeRowCard.AppCard,
        tab: VelaTab,
        showAllGamesOnHome: Boolean,
    ): List<ItemOptionAction> = buildList {
        add(ItemOptionAction.TOGGLE_PIN)
        val isRowTab = tab == VelaTab.GAMES || tab == VelaTab.APPS || tab is VelaTab.System
        if (isRowTab && HomeCatalogBuilder.canMoveCard(card, showAllGamesOnHome)) {
            add(ItemOptionAction.START_MOVE)
        }
        add(ItemOptionAction.CHANGE_CARD_IMAGE)
        if (card.metadata.customArtworkUri != null) {
            add(ItemOptionAction.RESET_CARD_IMAGE)
        }
        add(ItemOptionAction.ADD_TO_CATEGORY)
        if (tab == VelaTab.LIBRARY) {
            add(ItemOptionAction.TOGGLE_LIBRARY_SORT)
        }
        val isEmulated = card.item.emulatedGame != null
        if (isEmulated) {
            add(ItemOptionAction.GAME_ABOUT)
        } else {
            add(ItemOptionAction.TOGGLE_GAME_OVERRIDE)
        }
        if (tab == VelaTab.GAMES) {
            add(ItemOptionAction.TOGGLE_ALL_GAMES)
        }
        if (isEmulated) {
            add(ItemOptionAction.REMOVE_EMULATED_GAME)
        } else {
            add(ItemOptionAction.APP_INFO)
            add(ItemOptionAction.UNINSTALL)
        }
    }
}
