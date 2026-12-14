package org.medhatk.vela

import android.app.Application
import androidx.room.Room
import org.medhatk.vela.data.DataStoreSettingsRepository
import org.medhatk.vela.data.IconAccentExtractor
import org.medhatk.vela.data.LauncherAppIconProvider
import org.medhatk.vela.data.LauncherAppsRepository
import org.medhatk.vela.data.RoomAppMetadataRepository
import org.medhatk.vela.data.RoomCategoryRepository
import org.medhatk.vela.data.SystemStatusRepository
import org.medhatk.vela.data.db.VelaDatabase
import org.medhatk.vela.domain.AppMetadataRepository
import org.medhatk.vela.domain.AppRepository
import org.medhatk.vela.domain.CategoryRepository
import org.medhatk.vela.domain.LauncherSettingsRepository

/**
 * Lightweight manual dependency container for the launcher process.
 */
class VelaApplication : Application() {

    lateinit var iconProvider: LauncherAppIconProvider
        private set

    lateinit var accentExtractor: IconAccentExtractor
        private set

    lateinit var systemStatusRepository: SystemStatusRepository
        private set

    lateinit var settingsRepository: LauncherSettingsRepository
        private set

    lateinit var metadataRepository: AppMetadataRepository
        private set

    lateinit var categoryRepository: CategoryRepository
        private set

    private lateinit var database: VelaDatabase
    private lateinit var launcherAppsRepository: LauncherAppsRepository

    val appRepository: AppRepository
        get() = launcherAppsRepository

    override fun onCreate() {
        super.onCreate()
        iconProvider = LauncherAppIconProvider(this)
        accentExtractor = IconAccentExtractor(iconProvider)
        systemStatusRepository = SystemStatusRepository(this)
        settingsRepository = DataStoreSettingsRepository(this)
        database = Room.databaseBuilder(this, VelaDatabase::class.java, "vela.db")
            .addMigrations(VelaDatabase.MIGRATION_1_2)
            .build()
        metadataRepository = RoomAppMetadataRepository(database.appMetadataDao())
        categoryRepository = RoomCategoryRepository(database.categoryDao())
        launcherAppsRepository = LauncherAppsRepository(
            context = this,
            onPackageTopologyChanged = {
                iconProvider.clearCache()
                accentExtractor.clearCache()
            },
        )
    }

    override fun onTerminate() {
        launcherAppsRepository.close()
        database.close()
        super.onTerminate()
    }
}
