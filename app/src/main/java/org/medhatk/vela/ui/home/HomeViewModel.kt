package org.medhatk.vela.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import org.medhatk.vela.domain.AppRepository
import org.medhatk.vela.domain.LaunchItem

data class HomeUiState(
    val apps: List<LaunchItem> = emptyList(),
    val isLoading: Boolean = true,
    val failedLaunchLabel: String? = null,
    val homeResetCount: Long = 0L,
)

class HomeViewModel(
    private val appRepository: AppRepository,
) : ViewModel() {

    private val failedLaunchLabel = MutableStateFlow<String?>(null)
    private val homeResetCount = MutableStateFlow(0L)

    val uiState: StateFlow<HomeUiState> = combine(
        appRepository.apps,
        appRepository.isLoading,
        failedLaunchLabel,
        homeResetCount,
    ) { apps, isLoading, failedLabel, resetCount ->
        HomeUiState(
            apps = apps,
            isLoading = isLoading,
            failedLaunchLabel = failedLabel,
            homeResetCount = resetCount,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = HomeUiState(),
    )

    fun launchApp(item: LaunchItem) {
        val launched = appRepository.launch(item)
        failedLaunchLabel.value = if (launched) null else item.label
    }

    fun clearLaunchError() {
        failedLaunchLabel.value = null
    }

    fun onHomePressed() {
        homeResetCount.value += 1L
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
