package org.medhatk.vela

import android.app.Application
import org.medhatk.vela.data.LauncherAppIconProvider
import org.medhatk.vela.data.LauncherAppsRepository
import org.medhatk.vela.domain.AppRepository

/**
 * Lightweight manual dependency container for the launcher process.
 */
class VelaApplication : Application() {

    lateinit var iconProvider: LauncherAppIconProvider
        private set

    private lateinit var launcherAppsRepository: LauncherAppsRepository

    val appRepository: AppRepository
        get() = launcherAppsRepository

    override fun onCreate() {
        super.onCreate()
        iconProvider = LauncherAppIconProvider(this)
        launcherAppsRepository = LauncherAppsRepository(
            context = this,
            onPackageTopologyChanged = { iconProvider.clearCache() },
        )
    }

    override fun onTerminate() {
        launcherAppsRepository.close()
        super.onTerminate()
    }
}
