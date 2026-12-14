package org.medhatk.vela.ui.home

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.medhatk.vela.core.input.VelaAction
import org.medhatk.vela.core.theme.VelaThemeId
import org.medhatk.vela.domain.AppRepository
import org.medhatk.vela.domain.LaunchItem

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun uiState_reflectsLiveRepositoryUpdatesWhenAppsAreInstalledOrRemoved() = runTest {
        val repo = FakeAppRepository()
        val viewModel = HomeViewModel(repo)
        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }

        val camera = sampleItem("org.example.camera", "Camera")
        val notes = sampleItem("org.example.notes", "Notes")

        repo.emitApps(listOf(camera, notes))
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.isLoading)
        assertEquals(listOf(camera, notes), viewModel.uiState.value.apps)

        repo.emitApps(listOf(notes))
        advanceUntilIdle()
        assertEquals(listOf(notes), viewModel.uiState.value.apps)

        collectJob.cancel()
    }

    @Test
    fun launchApp_setsAndClearsErrorOnlyWhenLaunchFails() = runTest {
        val repo = FakeAppRepository(launchSucceeds = false)
        val viewModel = HomeViewModel(repo)
        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }

        val brokenApp = sampleItem("org.example.broken", "Broken App")
        viewModel.launchApp(brokenApp)
        advanceUntilIdle()
        assertEquals("Broken App", viewModel.uiState.value.failedLaunchLabel)

        viewModel.clearLaunchError()
        advanceUntilIdle()
        assertNull(viewModel.uiState.value.failedLaunchLabel)

        repo.launchSucceeds = true
        viewModel.launchApp(brokenApp)
        advanceUntilIdle()
        assertNull(viewModel.uiState.value.failedLaunchLabel)

        collectJob.cancel()
    }

    @Test
    fun onHomePressed_incrementsHomeResetCount() = runTest {
        val repo = FakeAppRepository()
        val viewModel = HomeViewModel(repo)
        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }

        viewModel.onHomePressed()
        advanceUntilIdle()
        assertEquals(1L, viewModel.uiState.value.homeResetCount)

        collectJob.cancel()
    }

    @Test
    fun actions_moveFocusSwitchThemesAndLaunchSelectedItem() = runTest {
        val repo = FakeAppRepository()
        val viewModel = HomeViewModel(repo)
        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }
        val first = sampleItem("org.example.first", "First")
        val second = sampleItem("org.example.second", "Second")
        repo.emitApps(listOf(first, second))
        advanceUntilIdle()

        viewModel.onAction(VelaAction.Move(VelaAction.Direction.DOWN))
        viewModel.onAction(VelaAction.TabNext)
        advanceUntilIdle()

        assertEquals(1, viewModel.uiState.value.focusState.selectedIndex)
        assertEquals(VelaThemeId.OBSIDIAN, viewModel.uiState.value.themeId)

        viewModel.onAction(VelaAction.Confirm)
        assertEquals(second, repo.lastLaunched)

        collectJob.cancel()
    }

    private fun sampleItem(packageName: String, label: String): LaunchItem = LaunchItem(
        packageName = packageName,
        activityName = "$packageName.MainActivity",
        label = label,
        userSerialNumber = 0L,
        isWorkProfile = false,
        isSystemGame = false,
        firstInstallTimeMillis = 1_000L,
    )

    private class FakeAppRepository(
        var launchSucceeds: Boolean = true,
    ) : AppRepository {
        private val _apps = MutableStateFlow<List<LaunchItem>>(emptyList())
        private val _isLoading = MutableStateFlow(true)

        override val apps: StateFlow<List<LaunchItem>> = _apps
        override val isLoading: StateFlow<Boolean> = _isLoading

        fun emitApps(items: List<LaunchItem>) {
            _apps.value = items
            _isLoading.value = false
        }

        var lastLaunched: LaunchItem? = null
            private set

        override fun refresh() = Unit

        override fun launch(item: LaunchItem): Boolean {
            lastLaunched = item
            return launchSucceeds
        }
    }
}
