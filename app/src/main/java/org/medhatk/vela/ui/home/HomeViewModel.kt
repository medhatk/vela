package org.medhatk.vela.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.medhatk.vela.core.input.FocusState
import org.medhatk.vela.core.input.VelaAction
import org.medhatk.vela.core.input.VelaTab
import org.medhatk.vela.core.theme.VelaThemeId
import org.medhatk.vela.data.SystemStatusSnapshot
import org.medhatk.vela.domain.AppMetadataRepository
import org.medhatk.vela.domain.AppRepository
import org.medhatk.vela.domain.CategoryRepository
import org.medhatk.vela.domain.HomeRowCard
import org.medhatk.vela.domain.LauncherSettings
import org.medhatk.vela.domain.LauncherSettingsRepository
import org.medhatk.vela.domain.LibrarySortMode
import org.medhatk.vela.domain.TabOverride
import org.medhatk.vela.ui.library.CategoryAssignState
import org.medhatk.vela.ui.library.CategoryPickerState
import org.medhatk.vela.ui.library.LibraryHeaderState
import org.medhatk.vela.ui.search.SearchUiState

sealed interface HomeExternalEvent {
    data class OpenAppInfo(val packageName: String) : HomeExternalEvent
    data class RequestUninstall(val packageName: String) : HomeExternalEvent
    data class PickCategoryBackground(val categoryId: String) : HomeExternalEvent
}

sealed interface CategoryIntent {
    data class Select(val categoryId: String?) : CategoryIntent
    data class Create(val name: String) : CategoryIntent
    data class Rename(val categoryId: String, val newName: String) : CategoryIntent
    data class Delete(val categoryId: String) : CategoryIntent
    data class RequestPickBackground(val categoryId: String) : CategoryIntent
    data class SetBackground(val categoryId: String, val uri: String?) : CategoryIntent
    data class ToggleAssign(val categoryId: String) : CategoryIntent
    data class CreateAndAssign(val name: String) : CategoryIntent
    data object ToggleLibrarySort : CategoryIntent
}

data class HomeUiState(
    val cards: List<HomeRowCard> = emptyList(),
    val isLoading: Boolean = true,
    val failedLaunchLabel: String? = null,
    val settings: LauncherSettings = LauncherSettings(),
    val systemStatus: SystemStatusSnapshot = SystemStatusSnapshot(),
    val focusState: FocusState = FocusState(),
    val isMoveMode: Boolean = false,
    val optionsSheet: OptionsSheetState? = null,
    val showThemeStrip: Boolean = false,
    val activeCategoryName: String? = null,
    val activeCategoryBackgroundUri: String? = null,
    val libraryHeader: LibraryHeaderState = LibraryHeaderState(null, 0, LibrarySortMode.NAME),
    val categoryPicker: CategoryPickerState? = null,
    val categoryAssign: CategoryAssignState? = null,
    val searchState: SearchUiState? = null,
    val isControlCenterOpen: Boolean = false,
    val isStandbyOpen: Boolean = false,
    val homeResetCount: Long = 0L,
)

class HomeViewModel(
    private val appRepository: AppRepository,
    private val metadataRepository: AppMetadataRepository,
    private val settingsRepository: LauncherSettingsRepository,
    private val categoryRepository: CategoryRepository,
    systemStatusFlow: Flow<SystemStatusSnapshot>,
) : ViewModel() {

    private val interaction = MutableStateFlow(HomeInteractionState())
    private val _externalEvents = MutableSharedFlow<HomeExternalEvent>(extraBufferCapacity = 4)
    val externalEvents: SharedFlow<HomeExternalEvent> = _externalEvents.asSharedFlow()

    private var hasUserNavigated = false

    private val categorySnapshotFlow = combine(
        categoryRepository.categories,
        categoryRepository.membershipsByCategory,
    ) { categories, memberships ->
        CategorySnapshot(categories = categories, membershipsByCategory = memberships)
    }

    private val assembledInputsFlow = combine(
        combine(appRepository.apps, appRepository.isLoading) { apps, loading -> apps to loading },
        metadataRepository.metadataByKey,
        settingsRepository.settings,
        categorySnapshotFlow,
        combine(systemStatusFlow, interaction) { status, ui -> status to ui },
    ) { (apps, isLoading), metadata, settings, catSnap, (status, ui) ->
        HomeStateInputs(
            apps = apps,
            isLoading = isLoading,
            metadata = metadata,
            settings = settings,
            categorySnapshot = catSnap,
            status = status,
            ui = ui,
        )
    }

    val uiState: StateFlow<HomeUiState> = combine(assembledInputsFlow, interaction) { inputs, _ ->
        HomeStateAssembler.assemble(inputs)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = HomeUiState(),
    )

    init {
        viewModelScope.launch {
            val firstLoaded = assembledInputsFlow.first { !it.isLoading }
            if (!hasUserNavigated) {
                val targetTab = firstLoaded.settings.lastTab
                val restoredIndex = HomeStateAssembler.resolveRestoredIndex(
                    inputs = firstLoaded,
                    targetTab = targetTab,
                    lastSelectedKey = firstLoaded.settings.lastSelectedKey,
                )
                interaction.update { cur ->
                    cur.copy(
                        focusState = cur.focusState.copy(tab = targetTab, selectedIndex = restoredIndex),
                        selectionByTab = cur.selectionByTab + (targetTab to restoredIndex),
                    )
                }
            }
        }
    }

    fun onAction(action: VelaAction) {
        val outcome = HomeActionReducer.reduce(
            current = interaction.value,
            state = uiState.value,
            action = action,
            libraryColumns = LIBRARY_COLUMNS,
        )
        if (outcome.markUserNavigated) hasUserNavigated = true
        interaction.value = outcome.updated
        when (val effect = outcome.sideEffect) {
            is HomeActionSideEffect.ActivateCard -> activateCard(effect.card)
            is HomeActionSideEffect.ExecuteOption -> executeOption(effect.option)
            is HomeActionSideEffect.SelectTab -> selectTab(effect.tab)
            is HomeActionSideEffect.PersistPosition -> viewModelScope.launch {
                settingsRepository.setLastPosition(effect.tab, effect.selectedKey)
            }

            is HomeActionSideEffect.ReorderPinned -> {
                selectIndex(effect.newIndex)
                viewModelScope.launch { metadataRepository.updatePinOrders(effect.orderedKeys) }
            }

            HomeActionSideEffect.ToggleStandbyLowPower -> viewModelScope.launch {
                settingsRepository.setStandbyLowPower(!uiState.value.settings.standbyLowPower)
            }

            null -> Unit
        }
    }

    fun selectTab(tab: VelaTab) {
        hasUserNavigated = true
        interaction.update { current ->
            val remembered = current.selectionByTab[tab] ?: 0
            current.copy(
                focusState = current.focusState.copy(tab = tab, selectedIndex = remembered, lastWrapped = false),
                isMoveMode = false,
                isOptionsOpen = false,
                isCategoryPickerOpen = false,
                assignTargetItemKey = null,
                isSearchOpen = false,
                isControlCenterOpen = false,
            )
        }
        viewModelScope.launch { settingsRepository.setLastPosition(tab, null) }
    }

    fun selectIndex(index: Int) {
        val cards = uiState.value.cards
        if (cards.isEmpty()) return
        hasUserNavigated = true
        val clamped = index.coerceIn(0, cards.lastIndex)
        val tab = uiState.value.focusState.tab
        interaction.update { current ->
            current.copy(
                focusState = current.focusState.copy(selectedIndex = clamped, lastWrapped = false),
                selectionByTab = current.selectionByTab + (tab to clamped),
            )
        }
        viewModelScope.launch { settingsRepository.setLastPosition(tab, cards[clamped].cardKey) }
    }

    fun activateCard(card: HomeRowCard) {
        when (card) {
            is HomeRowCard.LibraryShortcutCard -> selectTab(VelaTab.LIBRARY)
            is HomeRowCard.AppCard -> {
                val launched = appRepository.launch(card.item)
                if (launched) {
                    viewModelScope.launch {
                        metadataRepository.recordLaunch(card.item.key, System.currentTimeMillis())
                    }
                }
                interaction.update {
                    it.copy(
                        failedLaunchLabel = if (launched) null else card.item.label,
                        isSearchOpen = false,
                        searchQuery = "",
                        searchSelectedIndex = 0,
                    )
                }
            }
        }
    }

    fun executeOption(option: ItemOptionAction) {
        val sheet = uiState.value.optionsSheet ?: return
        val card = sheet.card
        interaction.update { it.copy(isOptionsOpen = false) }
        when (option) {
            ItemOptionAction.START_MOVE -> interaction.update { it.copy(isMoveMode = true) }
            ItemOptionAction.ADD_TO_CATEGORY -> interaction.update { it.copy(assignTargetItemKey = card.item.key) }
            ItemOptionAction.TOGGLE_LIBRARY_SORT -> onCategoryIntent(CategoryIntent.ToggleLibrarySort)
            ItemOptionAction.APP_INFO -> _externalEvents.tryEmit(HomeExternalEvent.OpenAppInfo(card.item.packageName))
            ItemOptionAction.UNINSTALL -> _externalEvents.tryEmit(
                HomeExternalEvent.RequestUninstall(card.item.packageName),
            )

            else -> viewModelScope.launch {
                applyPersistedOption(option, sheet, metadataRepository, settingsRepository)
            }
        }
    }

    fun onCategoryIntent(intent: CategoryIntent) {
        val currentState = uiState.value
        when (intent) {
            is CategoryIntent.Select -> {
                val tab = currentState.focusState.tab
                interaction.update {
                    it.copy(
                        isCategoryPickerOpen = false,
                        focusState = it.focusState.copy(selectedIndex = 0),
                        selectionByTab = it.selectionByTab + (tab to 0),
                    )
                }
                viewModelScope.launch { settingsRepository.setTabCategory(tab, intent.categoryId) }
            }

            is CategoryIntent.RequestPickBackground -> {
                _externalEvents.tryEmit(HomeExternalEvent.PickCategoryBackground(intent.categoryId))
            }

            CategoryIntent.ToggleLibrarySort -> viewModelScope.launch {
                settingsRepository.setLibrarySortMode(currentState.settings.librarySortMode.toggled())
            }

            else -> viewModelScope.launch {
                applyCategoryRepoIntent(
                    intent = intent,
                    assignTargetKey = interaction.value.assignTargetItemKey,
                    categoryRepository = categoryRepository,
                )
            }
        }
    }

    fun onSearchQueryChange(query: String) {
        interaction.update { it.copy(searchQuery = query, searchSelectedIndex = 0) }
    }

    fun selectTheme(themeId: VelaThemeId) {
        viewModelScope.launch { settingsRepository.setThemeId(themeId) }
    }

    fun clearLaunchError() {
        interaction.update { it.copy(failedLaunchLabel = null) }
    }

    fun onHomePressed() {
        hasUserNavigated = true
        interaction.update { state ->
            state.copy(
                focusState = state.focusState.copy(tab = VelaTab.GAMES, selectedIndex = 0, lastWrapped = false),
                selectionByTab = state.selectionByTab + (VelaTab.GAMES to 0),
                isMoveMode = false,
                isOptionsOpen = false,
                isCategoryPickerOpen = false,
                assignTargetItemKey = null,
                isSearchOpen = false,
                searchQuery = "",
                isControlCenterOpen = false,
                isStandbyOpen = false,
                homeResetCount = state.homeResetCount + 1L,
            )
        }
        viewModelScope.launch { settingsRepository.setLastPosition(VelaTab.GAMES, null) }
    }

    companion object {
        private const val STOP_TIMEOUT_MILLIS = 5_000L
        private const val LIBRARY_COLUMNS = 4

        fun factory(
            appRepository: AppRepository,
            metadataRepository: AppMetadataRepository,
            settingsRepository: LauncherSettingsRepository,
            categoryRepository: CategoryRepository,
            systemStatusFlow: Flow<SystemStatusSnapshot>,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                require(modelClass == HomeViewModel::class.java) {
                    "Unsupported ViewModel class: ${modelClass.name}"
                }
                return HomeViewModel(
                    appRepository = appRepository,
                    metadataRepository = metadataRepository,
                    settingsRepository = settingsRepository,
                    categoryRepository = categoryRepository,
                    systemStatusFlow = systemStatusFlow,
                ) as T
            }
        }
    }
}

private suspend fun applyPersistedOption(
    option: ItemOptionAction,
    sheet: OptionsSheetState,
    metadataRepository: AppMetadataRepository,
    settingsRepository: LauncherSettingsRepository,
) {
    val card = sheet.card
    when (option) {
        ItemOptionAction.TOGGLE_PIN -> metadataRepository.setPinned(card.item.key, !card.metadata.isPinned)
        ItemOptionAction.TOGGLE_GAME_OVERRIDE -> {
            val target = if (card.isGameEffective) TabOverride.APPS else TabOverride.GAMES
            metadataRepository.setTabOverride(card.item.key, target)
        }

        ItemOptionAction.TOGGLE_ALL_GAMES -> settingsRepository.setShowAllGamesOnHome(!sheet.showAllGamesOnHome)
        else -> Unit
    }
}

private suspend fun applyCategoryRepoIntent(
    intent: CategoryIntent,
    assignTargetKey: String?,
    categoryRepository: CategoryRepository,
) {
    when (intent) {
        is CategoryIntent.Create -> categoryRepository.createCategory(intent.name)
        is CategoryIntent.Rename -> categoryRepository.renameCategory(intent.categoryId, intent.newName)
        is CategoryIntent.Delete -> categoryRepository.deleteCategory(intent.categoryId)
        is CategoryIntent.SetBackground -> categoryRepository.setCategoryBackground(intent.categoryId, intent.uri)
        else -> applyCategoryAssignIntent(intent, assignTargetKey, categoryRepository)
    }
}

private suspend fun applyCategoryAssignIntent(
    intent: CategoryIntent,
    assignTargetKey: String?,
    categoryRepository: CategoryRepository,
) {
    val key = assignTargetKey ?: return
    when (intent) {
        is CategoryIntent.ToggleAssign -> categoryRepository.toggleMembership(intent.categoryId, key)
        is CategoryIntent.CreateAndAssign -> {
            val created = categoryRepository.createCategory(intent.name)
            if (created != null) categoryRepository.toggleMembership(created.id, key)
        }

        else -> Unit
    }
}
