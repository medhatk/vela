package org.medhatk.vela.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import org.medhatk.vela.core.input.FocusNavigationBounds
import org.medhatk.vela.core.input.FocusReducer
import org.medhatk.vela.core.input.FocusState
import org.medhatk.vela.core.input.VelaAction
import org.medhatk.vela.core.theme.VelaThemeId
import org.medhatk.vela.core.theme.VelaThemeRegistry
import org.medhatk.vela.domain.AppRepository
import org.medhatk.vela.domain.LaunchItem

data class HomeUiState(
    val apps: List<LaunchItem> = emptyList(),
    val isLoading: Boolean = true,
    val failedLaunchLabel: String? = null,
    val themeId: VelaThemeId = VelaThemeId.VELA_DEEP,
    val reduceMotion: Boolean = false,
    val focusState: FocusState = FocusState(),
    val homeResetCount: Long = 0L,
)

private data class HomeInteractionState(
    val failedLaunchLabel: String? = null,
    val themeId: VelaThemeId = VelaThemeId.VELA_DEEP,
    val reduceMotion: Boolean = false,
    val focusState: FocusState = FocusState(),
    val homeResetCount: Long = 0L,
)

class HomeViewModel(
    private val appRepository: AppRepository,
) : ViewModel() {

    private val interaction = MutableStateFlow(HomeInteractionState())

    val uiState: StateFlow<HomeUiState> = combine(
        appRepository.apps,
        appRepository.isLoading,
        interaction,
    ) { apps, isLoading, state ->
        val clampedIndex = if (apps.isEmpty()) 0 else state.focusState.selectedIndex.coerceIn(0, apps.lastIndex)
        HomeUiState(
            apps = apps,
            isLoading = isLoading,
            failedLaunchLabel = state.failedLaunchLabel,
            themeId = state.themeId,
            reduceMotion = state.reduceMotion,
            focusState = state.focusState.copy(selectedIndex = clampedIndex),
            homeResetCount = state.homeResetCount,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = HomeUiState(),
    )

    fun onAction(action: VelaAction) {
        when (action) {
            is VelaAction.Move -> moveFocus(action)
            VelaAction.Confirm -> launchSelected()
            VelaAction.TabPrev -> stepTheme(delta = -1)
            VelaAction.TabNext -> stepTheme(delta = 1)
            else -> Unit
        }
    }

    fun selectIndex(index: Int) {
        val apps = appRepository.apps.value
        if (apps.isEmpty()) return
        val clamped = index.coerceIn(0, apps.lastIndex)
        interaction.update { it.copy(focusState = it.focusState.copy(selectedIndex = clamped, lastWrapped = false)) }
    }

    fun launchApp(item: LaunchItem) {
        val launched = appRepository.launch(item)
        interaction.update { it.copy(failedLaunchLabel = if (launched) null else item.label) }
    }

    fun selectTheme(themeId: VelaThemeId) {
        interaction.update { it.copy(themeId = themeId) }
    }

    fun toggleReduceMotion() {
        interaction.update { it.copy(reduceMotion = !it.reduceMotion) }
    }

    fun toggleConfirmSwapped() {
        interaction.update { state ->
            state.copy(focusState = state.focusState.copy(confirmSwapped = !state.focusState.confirmSwapped))
        }
    }

    fun clearLaunchError() {
        interaction.update { it.copy(failedLaunchLabel = null) }
    }

    fun onHomePressed() {
        interaction.update { state ->
            state.copy(
                focusState = state.focusState.copy(selectedIndex = 0, lastWrapped = false),
                homeResetCount = state.homeResetCount + 1L,
            )
        }
    }

    private fun moveFocus(action: VelaAction.Move) {
        val count = appRepository.apps.value.size
        interaction.update { state ->
            val next = FocusReducer.reduce(
                state = state.focusState,
                action = action,
                bounds = FocusNavigationBounds(itemCount = count, columns = 1),
            )
            state.copy(focusState = next)
        }
    }

    private fun launchSelected() {
        val apps = appRepository.apps.value
        if (apps.isEmpty()) return
        val index = interaction.value.focusState.selectedIndex.coerceIn(0, apps.lastIndex)
        launchApp(apps[index])
    }

    private fun stepTheme(delta: Int) {
        val themes = VelaThemeRegistry.all
        interaction.update { state ->
            val cur = themes.indexOfFirst { it.id == state.themeId }.coerceAtLeast(0)
            val next = ((cur + delta) % themes.size + themes.size) % themes.size
            state.copy(themeId = themes[next].id)
        }
    }

    companion object {
        private const val STOP_TIMEOUT_MILLIS = 5_000L

        fun factory(appRepository: AppRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    require(modelClass == HomeViewModel::class.java) {
                        "Unsupported ViewModel class: ${modelClass.name}"
                    }
                    return HomeViewModel(appRepository) as T
                }
            }
    }
}
