package org.medhatk.vela.domain

import kotlinx.coroutines.flow.StateFlow

/**
 * Source of truth for installed launchable applications across active Android user profiles.
 */
interface AppRepository {
    val apps: StateFlow<List<LaunchItem>>
    val isLoading: StateFlow<Boolean>

    fun refresh()

    /** Launches the target activity; returns false when Android rejects or cannot resolve it. */
    fun launch(item: LaunchItem): Boolean
}
