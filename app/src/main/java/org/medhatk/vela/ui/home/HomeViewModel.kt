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
import org.medhatk.vela.data.SystemStatusSnapshot
import org.medhatk.vela.domain.AppMetadataRepository
import org.medhatk.vela.domain.AppRepository
import org.medhatk.vela.domain.CategoryRepository
import org.medhatk.vela.domain.EmulatedGame
import org.medhatk.vela.domain.EmulatedGameRepository
import org.medhatk.vela.domain.HomeRowCard
import org.medhatk.vela.domain.LaunchItem
import org.medhatk.vela.domain.LauncherSettings
import org.medhatk.vela.domain.LauncherSettingsRepository
import org.medhatk.vela.domain.LibrarySortMode
import org.medhatk.vela.domain.TabOverride
import org.medhatk.vela.emulation.EmulatedSystemId
import org.medhatk.vela.ui.library.CategoryAssignState
import org.medhatk.vela.ui.library.CategoryPickerState
import org.medhatk.vela.ui.library.LibraryHeaderState
import org.medhatk.vela.ui.search.SearchUiState
import org.medhatk.vela.ui.settings.SettingsIntent
import org.medhatk.vela.ui.settings.SettingsPage

sealed interface HomeExternalEvent {
    data class OpenAppInfo(val packageName: String) : HomeExternalEvent
    data class RequestUninstall(val packageName: String) : HomeExternalEvent
    data class PickCategoryBackground(val categoryId: String) : HomeExternalEvent
    data class PickAppArtwork(val itemKey: String) : HomeExternalEvent
    data object PickLauncherWallpaper : HomeExternalEvent
    data class ApplyLanguage(val languageTag: String) : HomeExternalEvent
    data object OpenAccessibilitySettings : HomeExternalEvent
    data object OpenNotificationListenerSettings : HomeExternalEvent
    data object OpenSafFileManager : HomeExternalEvent
    data class LaunchEmulatedGame(val game: EmulatedGame, val artworkUri: String? = null) : HomeExternalEvent
    data class LaunchAndroidGame(val item: LaunchItem, val artworkUri: String? = null) : HomeExternalEvent
    data object PickBiosFolder : HomeExternalEvent
    data object ClearBiosFolder : HomeExternalEvent
    data class PickRomFolder(val systemId: EmulatedSystemId) : HomeExternalEvent
    data class RescanRomFolder(val systemId: EmulatedSystemId) : HomeExternalEvent
    data class AddSingleRom(val systemId: EmulatedSystemId) : HomeExternalEvent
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
    val aboutGameTarget: GameAboutTarget? = null,
    val activeCategoryName: String? = null,
    val activeCategoryBackgroundUri: String? = null,
    val libraryHeader: LibraryHeaderState = LibraryHeaderState(null, 0, LibrarySortMode.NAME),
    val categoryPicker: CategoryPickerState? = null,
    val categoryAssign: CategoryAssignState? = null,
    val searchState: SearchUiState? = null,
    val isControlCenterOpen: Boolean = false,
    val isStandbyOpen: Boolean = false,
    val isSettingsOpen: Boolean = false,
    val initialSettingsPage: SettingsPage = SettingsPage.SYSTEM,
    val homeResetCount: Long = 0L,
)

class HomeViewModel(
    private val appRepository: AppRepository,
    private val metadataRepository: AppMetadataRepository,
    private val settingsRepository: LauncherSettingsRepository,
    private val categoryRepository: CategoryRepository,
    systemStatusFlow: Flow<SystemStatusSnapshot>,
    private val emulatedGameRepository: EmulatedGameRepository = EmptyEmulatedGameRepository,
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

    private val unifiedAppsFlow = combine(
        appRepository.apps,
        emulatedGameRepository.games,
        appRepository.isLoading,
    ) { apps, emulatedGames, loading ->
        (apps + emulatedGames.map { it.toLaunchItem() }) to loading
    }

    private val assembledInputsFlow = combine(
        unifiedAppsFlow,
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
                settingsRepository.update { it.copy(lastTab = effect.tab, lastSelectedKey = effect.selectedKey) }
            }

            is HomeActionSideEffect.ReorderPinned -> {
                selectIndex(effect.newIndex)
                viewModelScope.launch { metadataRepository.updatePinOrders(effect.orderedKeys) }
            }

            HomeActionSideEffect.ToggleStandbyLowPower -> viewModelScope.launch {
                settingsRepository.update { it.copy(standbyLowPower = !it.standbyLowPower) }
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
                aboutGameTarget = null,
                isCategoryPickerOpen = false,
                assignTargetItemKey = null,
                isSearchOpen = false,
                isControlCenterOpen = false,
            )
        }
        viewModelScope.launch { settingsRepository.update { it.copy(lastTab = tab, lastSelectedKey = null) } }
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
        val key = cards[clamped].cardKey
        viewModelScope.launch { settingsRepository.update { it.copy(lastTab = tab, lastSelectedKey = key) } }
    }

    fun activateCard(card: HomeRowCard, bypassGameSplash: Boolean = false) {
        if (card is HomeRowCard.LibraryShortcutCard) {
            selectTab(VelaTab.LIBRARY)
            return
        }
        val appCard = card as? HomeRowCard.AppCard ?: return
        val outcome = dispatchAppCardLaunch(
            card = appCard,
            searchArtworkByKey = uiState.value.searchState?.artworkByKey.orEmpty(),
            bypassGameSplash = bypassGameSplash,
            emitEvent = _externalEvents::tryEmit,
            launchAndroidApp = appRepository::launch,
        )
        if (outcome.recordLaunch) {
            viewModelScope.launch {
                metadataRepository.recordLaunch(appCard.item.key, System.currentTimeMillis())
            }
        }
        interaction.update {
            it.copy(
                failedLaunchLabel = if (outcome.launched) null else appCard.item.label,
                isSearchOpen = false,
                searchQuery = "",
                searchSelectedIndex = 0,
            )
        }
    }

    fun executeOption(option: ItemOptionAction) {
        val sheet = uiState.value.optionsSheet ?: return
        val card = sheet.card
        interaction.update { it.copy(isOptionsOpen = false) }
        val external = externalEventForOption(option, card)
        when {
            external != null -> _externalEvents.tryEmit(external)
            option == ItemOptionAction.START_MOVE -> interaction.update { it.copy(isMoveMode = true) }
            option == ItemOptionAction.GAME_ABOUT -> openGameAbout(card, interaction)
            option == ItemOptionAction.ADD_TO_CATEGORY ->
                interaction.update { it.copy(assignTargetItemKey = card.item.key) }

            option == ItemOptionAction.TOGGLE_LIBRARY_SORT -> onCategoryIntent(CategoryIntent.ToggleLibrarySort)
            else -> viewModelScope.launch {
                applyPersistedOption(option, sheet, metadataRepository, settingsRepository, emulatedGameRepository)
            }
        }
    }

    fun setCustomArtwork(itemKey: String, artworkUri: String?) {
        viewModelScope.launch {
            metadataRepository.setCustomArtwork(itemKey, artworkUri)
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
                viewModelScope.launch {
                    settingsRepository.update { cur ->
                        when (tab) {
                            VelaTab.GAMES -> cur.copy(gamesCategoryId = intent.categoryId)
                            VelaTab.LIBRARY -> cur.copy(libraryCategoryId = intent.categoryId)
                            else -> cur
                        }
                    }
                }
            }

            is CategoryIntent.RequestPickBackground -> {
                _externalEvents.tryEmit(HomeExternalEvent.PickCategoryBackground(intent.categoryId))
            }

            CategoryIntent.ToggleLibrarySort -> viewModelScope.launch {
                settingsRepository.update { it.copy(librarySortMode = it.librarySortMode.toggled()) }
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

    fun onSettingsIntent(intent: SettingsIntent) {
        val external = mapExternalSettingsEvent(intent)
        if (external != null) {
            _externalEvents.tryEmit(external)
            if (intent is SettingsIntent.SelectLanguage) {
                viewModelScope.launch { settingsRepository.update { it.copy(languageTag = intent.tag) } }
            }
            if (intent is SettingsIntent.ClearBiosFolder) {
                viewModelScope.launch { settingsRepository.update { it.copy(biosFolderUri = null) } }
            }
        } else {
            viewModelScope.launch { settingsRepository.update { transformSettings(it, intent) } }
        }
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
                aboutGameTarget = null,
                isCategoryPickerOpen = false,
                assignTargetItemKey = null,
                isSearchOpen = false,
                searchQuery = "",
                isControlCenterOpen = false,
                isStandbyOpen = false,
                isSettingsOpen = false,
                homeResetCount = state.homeResetCount + 1L,
            )
        }
        viewModelScope.launch {
            settingsRepository.update { it.copy(lastTab = VelaTab.GAMES, lastSelectedKey = null) }
        }
    }

    companion object {
        private const val STOP_TIMEOUT_MILLIS = 5_000L
        private const val LIBRARY_COLUMNS = 4

        @Suppress("LongParameterList")
        fun factory(
            appRepository: AppRepository,
            metadataRepository: AppMetadataRepository,
            settingsRepository: LauncherSettingsRepository,
            categoryRepository: CategoryRepository,
            systemStatusFlow: Flow<SystemStatusSnapshot>,
            emulatedGameRepository: EmulatedGameRepository = EmptyEmulatedGameRepository,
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
                    emulatedGameRepository = emulatedGameRepository,
                ) as T
            }
        }
    }
}

private object EmptyEmulatedGameRepository : EmulatedGameRepository {
    override val games: Flow<List<EmulatedGame>> = kotlinx.coroutines.flow.flowOf(emptyList())
    override val folders: Flow<Map<EmulatedSystemId, String>> = kotlinx.coroutines.flow.flowOf(emptyMap())
    override suspend fun upsertGame(game: EmulatedGame) = Unit
    override suspend fun replaceGamesForFolder(
        systemId: EmulatedSystemId,
        folderUri: String,
        games: List<EmulatedGame>,
    ) = Unit

    override suspend fun removeGame(gameId: String) = Unit
    override suspend fun setRomFolder(systemId: EmulatedSystemId, folderUri: String?) = Unit
}

private fun mapExternalSettingsEvent(intent: SettingsIntent): HomeExternalEvent? =
    mapEmulationSettingsEvent(intent) ?: when (intent) {
        SettingsIntent.PickWallpaper -> HomeExternalEvent.PickLauncherWallpaper
        SettingsIntent.OpenAccessibilitySettings -> HomeExternalEvent.OpenAccessibilitySettings
        SettingsIntent.OpenNotificationListenerSettings -> HomeExternalEvent.OpenNotificationListenerSettings
        SettingsIntent.OpenFileManager -> HomeExternalEvent.OpenSafFileManager
        is SettingsIntent.SelectLanguage -> HomeExternalEvent.ApplyLanguage(intent.tag)
        else -> null
    }

private fun mapEmulationSettingsEvent(intent: SettingsIntent): HomeExternalEvent? = when (intent) {
    SettingsIntent.PickBiosFolder -> HomeExternalEvent.PickBiosFolder
    SettingsIntent.ClearBiosFolder -> HomeExternalEvent.ClearBiosFolder
    is SettingsIntent.PickRomFolder -> HomeExternalEvent.PickRomFolder(intent.systemId)
    is SettingsIntent.RescanRomFolder -> HomeExternalEvent.RescanRomFolder(intent.systemId)
    is SettingsIntent.AddSingleRom -> HomeExternalEvent.AddSingleRom(intent.systemId)
    else -> null
}

private suspend fun applyPersistedOption(
    option: ItemOptionAction,
    sheet: OptionsSheetState,
    metadataRepository: AppMetadataRepository,
    settingsRepository: LauncherSettingsRepository,
    emulatedGameRepository: EmulatedGameRepository,
) {
    val card = sheet.card
    when (option) {
        ItemOptionAction.TOGGLE_PIN -> metadataRepository.setPinned(card.item.key, !card.metadata.isPinned)
        ItemOptionAction.RESET_CARD_IMAGE -> metadataRepository.setCustomArtwork(card.item.key, null)
        ItemOptionAction.REMOVE_EMULATED_GAME -> card.item.emulatedGame?.let {
            emulatedGameRepository.removeGame(it.id)
        }

        ItemOptionAction.TOGGLE_GAME_OVERRIDE -> {
            val target = if (card.isGameEffective) TabOverride.APPS else TabOverride.GAMES
            metadataRepository.setTabOverride(card.item.key, target)
        }

        ItemOptionAction.TOGGLE_ALL_GAMES -> settingsRepository.update {
            it.copy(showAllGamesOnHome = !sheet.showAllGamesOnHome)
        }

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

private fun transformSettings(current: LauncherSettings, intent: SettingsIntent): LauncherSettings = when (intent) {
    is SettingsIntent.SetClockFormat -> current.copy(clockFormatMode = intent.mode)
    is SettingsIntent.SetSoundVolume -> current.copy(soundVolumeLevel = intent.level)
    is SettingsIntent.SetConfirmSwapped -> current.copy(confirmSwapped = intent.swapped)
    is SettingsIntent.SetReduceMotion -> current.copy(reduceMotion = intent.enabled)
    else -> transformAppearanceSetting(current, intent)
}

private data class CardLaunchOutcome(
    val launched: Boolean,
    val recordLaunch: Boolean,
)

private fun dispatchAppCardLaunch(
    card: HomeRowCard.AppCard,
    searchArtworkByKey: Map<String, String>,
    bypassGameSplash: Boolean,
    emitEvent: (HomeExternalEvent) -> Unit,
    launchAndroidApp: (LaunchItem) -> Boolean,
): CardLaunchOutcome {
    val emuGame = card.item.emulatedGame
    val artworkUri = card.metadata.customArtworkUri
        ?: searchArtworkByKey[card.item.key]
        ?: emuGame?.coverArtworkUri
    return when {
        emuGame != null -> {
            emitEvent(HomeExternalEvent.LaunchEmulatedGame(emuGame, artworkUri))
            CardLaunchOutcome(launched = true, recordLaunch = true)
        }

        card.isGameEffective && !bypassGameSplash -> {
            emitEvent(HomeExternalEvent.LaunchAndroidGame(card.item, artworkUri))
            CardLaunchOutcome(launched = true, recordLaunch = false)
        }

        else -> {
            val ok = launchAndroidApp(card.item)
            CardLaunchOutcome(launched = ok, recordLaunch = ok)
        }
    }
}

private fun externalEventForOption(option: ItemOptionAction, card: HomeRowCard.AppCard): HomeExternalEvent? =
    when (option) {
        ItemOptionAction.CHANGE_CARD_IMAGE -> HomeExternalEvent.PickAppArtwork(card.item.key)
        ItemOptionAction.APP_INFO -> HomeExternalEvent.OpenAppInfo(card.item.packageName)
        ItemOptionAction.UNINSTALL -> HomeExternalEvent.RequestUninstall(card.item.packageName)
        else -> null
    }

private fun openGameAbout(
    card: HomeRowCard.AppCard,
    interaction: MutableStateFlow<HomeInteractionState>,
) {
    val emu = card.item.emulatedGame ?: return
    val artUri = card.metadata.customArtworkUri ?: emu.coverArtworkUri
    interaction.update { it.copy(aboutGameTarget = GameAboutTarget(emu, artUri)) }
}

private fun transformAppearanceSetting(
    current: LauncherSettings,
    intent: SettingsIntent,
): LauncherSettings = when (intent) {
    is SettingsIntent.SetShowAllGames -> current.copy(showAllGamesOnHome = intent.showAll)
    is SettingsIntent.SetBatteryDisplayMode -> current.copy(batteryDisplayMode = intent.mode)
    is SettingsIntent.SetShowStartupSequence -> current.copy(showStartupSequence = intent.enabled)
    is SettingsIntent.SetHideDuplicateApps -> current.copy(hideDuplicateApps = intent.enabled)
    is SettingsIntent.SetEnableGamePreviews -> current.copy(enableGamePreviews = intent.enabled)
    is SettingsIntent.SelectTheme -> current.copy(themeId = intent.themeId)
    SettingsIntent.ClearWallpaper -> current.copy(launcherWallpaperUri = null)
    else -> transformEmulationSetting(current, intent)
}

private fun transformEmulationSetting(
    current: LauncherSettings,
    intent: SettingsIntent,
): LauncherSettings = when (intent) {
    is SettingsIntent.SetShowTouchControls -> current.copy(showTouchControls = intent.enabled)
    is SettingsIntent.SetEmulatorGraphicsQuality -> current.copy(emulatorGraphicsQuality = intent.quality)
    is SettingsIntent.SetEmulatorShaderPreset -> current.copy(emulatorShaderPreset = intent.shader)
    else -> current
}
