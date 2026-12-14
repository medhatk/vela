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
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.medhatk.vela.core.input.FocusNavigationBounds
import org.medhatk.vela.core.input.FocusReducer
import org.medhatk.vela.core.input.FocusState
import org.medhatk.vela.core.input.VelaAction
import org.medhatk.vela.core.input.VelaTab
import org.medhatk.vela.core.theme.VelaThemeId
import org.medhatk.vela.data.SystemStatusSnapshot
import org.medhatk.vela.domain.AppMetadataRepository
import org.medhatk.vela.domain.AppRepository
import org.medhatk.vela.domain.HomeCatalogBuilder
import org.medhatk.vela.domain.HomeRowCard
import org.medhatk.vela.domain.LauncherSettings
import org.medhatk.vela.domain.LauncherSettingsRepository
import org.medhatk.vela.domain.TabOverride

sealed interface HomeExternalEvent {
    data class OpenAppInfo(val packageName: String) : HomeExternalEvent
    data class RequestUninstall(val packageName: String) : HomeExternalEvent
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
    val homeResetCount: Long = 0L,
)

class HomeViewModel(
    private val appRepository: AppRepository,
    private val metadataRepository: AppMetadataRepository,
    private val settingsRepository: LauncherSettingsRepository,
    systemStatusFlow: Flow<SystemStatusSnapshot>,
) : ViewModel() {

    private val interaction = MutableStateFlow(HomeInteractionState())
    private val _externalEvents = MutableSharedFlow<HomeExternalEvent>(extraBufferCapacity = 4)
    val externalEvents: SharedFlow<HomeExternalEvent> = _externalEvents.asSharedFlow()

    val uiState: StateFlow<HomeUiState> = combine(
        appRepository.apps,
        appRepository.isLoading,
        metadataRepository.metadataByKey,
        settingsRepository.settings,
        combine(systemStatusFlow, interaction) { status, ui -> status to ui },
    ) { apps, isLoading, metadata, settings, (status, ui) ->
        HomeStateAssembler.assemble(HomeStateInputs(apps, isLoading, metadata, settings, status, ui))
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = HomeUiState(),
    )

    fun onAction(action: VelaAction) {
        val state = uiState.value
        when {
            state.optionsSheet != null -> handleOptionsAction(action, state.optionsSheet)
            state.isMoveMode -> handleMoveModeAction(action, state)
            else -> handleMainAction(action, state)
        }
    }

    fun selectTab(tab: VelaTab) {
        interaction.update { current ->
            val remembered = current.selectionByTab[tab] ?: 0
            current.copy(
                focusState = current.focusState.copy(tab = tab, selectedIndex = remembered, lastWrapped = false),
                isMoveMode = false,
                isOptionsOpen = false,
            )
        }
    }

    fun selectIndex(index: Int) {
        val cards = uiState.value.cards
        if (cards.isEmpty()) return
        val clamped = index.coerceIn(0, cards.lastIndex)
        interaction.update { current ->
            val tab = current.focusState.tab
            current.copy(
                focusState = current.focusState.copy(selectedIndex = clamped, lastWrapped = false),
                selectionByTab = current.selectionByTab + (tab to clamped),
            )
        }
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
                interaction.update { it.copy(failedLaunchLabel = if (launched) null else card.item.label) }
            }
        }
    }

    fun executeOption(option: ItemOptionAction) {
        val sheet = uiState.value.optionsSheet ?: return
        val card = sheet.card
        interaction.update { it.copy(isOptionsOpen = false) }
        when (option) {
            ItemOptionAction.TOGGLE_PIN -> viewModelScope.launch {
                metadataRepository.setPinned(card.item.key, !card.metadata.isPinned)
            }

            ItemOptionAction.START_MOVE -> interaction.update { it.copy(isMoveMode = true) }

            ItemOptionAction.TOGGLE_GAME_OVERRIDE -> viewModelScope.launch {
                val target = if (card.isGameEffective) TabOverride.APPS else TabOverride.GAMES
                metadataRepository.setTabOverride(card.item.key, target)
            }

            ItemOptionAction.TOGGLE_ALL_GAMES -> viewModelScope.launch {
                settingsRepository.setShowAllGamesOnHome(!sheet.showAllGamesOnHome)
            }

            ItemOptionAction.APP_INFO -> _externalEvents.tryEmit(HomeExternalEvent.OpenAppInfo(card.item.packageName))
            ItemOptionAction.UNINSTALL -> _externalEvents.tryEmit(
                HomeExternalEvent.RequestUninstall(card.item.packageName),
            )
        }
    }

    fun selectTheme(themeId: VelaThemeId) {
        viewModelScope.launch { settingsRepository.setThemeId(themeId) }
    }

    fun clearLaunchError() {
        interaction.update { it.copy(failedLaunchLabel = null) }
    }

    fun onHomePressed() {
        interaction.update { state ->
            state.copy(
                focusState = state.focusState.copy(tab = VelaTab.GAMES, selectedIndex = 0, lastWrapped = false),
                selectionByTab = state.selectionByTab + (VelaTab.GAMES to 0),
                isMoveMode = false,
                isOptionsOpen = false,
                homeResetCount = state.homeResetCount + 1L,
            )
        }
    }

    private fun handleMainAction(action: VelaAction, state: HomeUiState) {
        when (action) {
            is VelaAction.Move -> interaction.update { cur ->
                HomeStateAssembler.applyMainMove(cur, state, action, LIBRARY_COLUMNS)
            }

            VelaAction.TabPrev, VelaAction.TabNext -> {
                val next = FocusReducer.reduce(interaction.value.focusState, action, FocusNavigationBounds(0))
                selectTab(next.tab)
            }

            VelaAction.Confirm -> state.cards.getOrNull(state.focusState.selectedIndex)?.let(::activateCard)
            VelaAction.Options -> interaction.update { cur -> HomeStateAssembler.openOptionsIfApp(cur, state) }
            VelaAction.Back -> if (state.focusState.tab != VelaTab.GAMES) selectTab(VelaTab.GAMES)
            VelaAction.QuickSettings -> interaction.update { it.copy(showThemeStrip = !it.showThemeStrip) }
            else -> Unit
        }
    }

    private fun handleOptionsAction(action: VelaAction, sheet: OptionsSheetState) {
        when (action) {
            is VelaAction.Move -> {
                val delta = when (action.direction) {
                    VelaAction.Direction.UP -> -1
                    VelaAction.Direction.DOWN -> 1
                    else -> 0
                }
                if (delta != 0 && sheet.options.isNotEmpty()) {
                    val size = sheet.options.size
                    val next = ((sheet.selectedOptionIndex + delta) % size + size) % size
                    interaction.update { it.copy(selectedOptionIndex = next) }
                }
            }

            VelaAction.Confirm -> sheet.options.getOrNull(sheet.selectedOptionIndex)?.let(::executeOption)
            VelaAction.Back, VelaAction.Options -> interaction.update { it.copy(isOptionsOpen = false) }
            else -> Unit
        }
    }

    private fun handleMoveModeAction(action: VelaAction, state: HomeUiState) {
        when (action) {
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
                if (reordered != null) {
                    selectIndex(from + delta)
                    viewModelScope.launch { metadataRepository.updatePinOrders(reordered) }
                }
            }

            VelaAction.Confirm, VelaAction.Back, VelaAction.Options -> {
                interaction.update { it.copy(isMoveMode = false) }
            }
            else -> Unit
        }
    }

    companion object {
        private const val STOP_TIMEOUT_MILLIS = 5_000L
        private const val LIBRARY_COLUMNS = 4

        fun factory(
            appRepository: AppRepository,
            metadataRepository: AppMetadataRepository,
            settingsRepository: LauncherSettingsRepository,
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
                    systemStatusFlow = systemStatusFlow,
                ) as T
            }
        }
    }
}
