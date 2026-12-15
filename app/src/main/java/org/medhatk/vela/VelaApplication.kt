package org.medhatk.vela

import android.app.Application
import androidx.room.Room
import org.medhatk.vela.core.audio.VelaSoundEngine
import org.medhatk.vela.core.input.ControllerMonitor
import org.medhatk.vela.core.network.NetworkConnectivityMonitor
import org.medhatk.vela.data.DataStoreSettingsRepository
import org.medhatk.vela.data.IconAccentExtractor
import org.medhatk.vela.data.LauncherAppIconProvider
import org.medhatk.vela.data.LauncherAppsRepository
import org.medhatk.vela.data.RoomAppMetadataRepository
import org.medhatk.vela.data.RoomCategoryRepository
import org.medhatk.vela.data.RoomEmulatedGameRepository
import org.medhatk.vela.data.RoomVideoProgressRepository
import org.medhatk.vela.data.SystemControlRepository
import org.medhatk.vela.data.SystemStatusRepository
import org.medhatk.vela.data.db.VelaDatabase
import org.medhatk.vela.data.media.MediaArtworkLoader
import org.medhatk.vela.data.media.MediaStoreRepository
import org.medhatk.vela.domain.AppMetadataRepository
import org.medhatk.vela.domain.AppRepository
import org.medhatk.vela.domain.CategoryRepository
import org.medhatk.vela.domain.EmulatedGameRepository
import org.medhatk.vela.domain.LauncherSettingsRepository
import org.medhatk.vela.domain.MediaLibraryRepository
import org.medhatk.vela.domain.VideoProgressRepository
import org.medhatk.vela.emulation.BiosSyncManager
import org.medhatk.vela.emulation.EmulatorSaveStorage
import org.medhatk.vela.emulation.OnlineCoverArtFetcher
import org.medhatk.vela.emulation.OnlineGameMetadataFetcher
import org.medhatk.vela.emulation.PspMediaAssetsExtractor
import org.medhatk.vela.emulation.RomCoverExtractor
import org.medhatk.vela.emulation.RomLibraryScanner
import org.medhatk.vela.emulation.RomMetadataReader
import org.medhatk.vela.emulation.TouchLayoutStorage
import org.medhatk.vela.extras.ExternalMediaMonitor
import org.medhatk.vela.extras.SafFileRepository
import org.medhatk.vela.media.Media3MusicController
import org.medhatk.vela.media.MusicPlayerController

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

    lateinit var systemControlRepository: SystemControlRepository
        private set

    lateinit var settingsRepository: LauncherSettingsRepository
        private set

    lateinit var metadataRepository: AppMetadataRepository
        private set

    lateinit var categoryRepository: CategoryRepository
        private set

    lateinit var mediaLibraryRepository: MediaLibraryRepository
        private set

    lateinit var videoProgressRepository: VideoProgressRepository
        private set

    lateinit var mediaArtworkLoader: MediaArtworkLoader
        private set

    lateinit var musicController: MusicPlayerController
        private set

    lateinit var soundEngine: VelaSoundEngine
        private set

    lateinit var controllerMonitor: ControllerMonitor
        private set

    lateinit var networkMonitor: NetworkConnectivityMonitor
        private set

    lateinit var externalMediaMonitor: ExternalMediaMonitor
        private set

    lateinit var safFileRepository: SafFileRepository
        private set

    lateinit var emulatedGameRepository: EmulatedGameRepository
        private set

    lateinit var biosSyncManager: BiosSyncManager
        private set

    lateinit var romLibraryScanner: RomLibraryScanner
        private set

    lateinit var romCoverExtractor: RomCoverExtractor
        private set

    lateinit var onlineCoverArtFetcher: OnlineCoverArtFetcher
        private set

    lateinit var onlineMetadataFetcher: OnlineGameMetadataFetcher
        private set

    lateinit var pspMediaExtractor: PspMediaAssetsExtractor
        private set

    lateinit var emulatorSaveStorage: EmulatorSaveStorage
        private set

    lateinit var touchLayoutStorage: TouchLayoutStorage
        private set

    lateinit var romMetadataReader: RomMetadataReader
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
        systemControlRepository = SystemControlRepository(this)
        settingsRepository = DataStoreSettingsRepository(this)
        database = Room.databaseBuilder(this, VelaDatabase::class.java, "vela.db")
            .addMigrations(
                VelaDatabase.MIGRATION_1_2,
                VelaDatabase.MIGRATION_2_3,
                VelaDatabase.MIGRATION_3_4,
                VelaDatabase.MIGRATION_4_5,
                VelaDatabase.MIGRATION_5_6,
            )
            .build()
        metadataRepository = RoomAppMetadataRepository(database.appMetadataDao())
        categoryRepository = RoomCategoryRepository(database.categoryDao())
        videoProgressRepository = RoomVideoProgressRepository(database.videoProgressDao())
        emulatedGameRepository = RoomEmulatedGameRepository(database.emulatedGameDao())
        biosSyncManager = BiosSyncManager(this)
        romCoverExtractor = RomCoverExtractor(this)
        onlineCoverArtFetcher = OnlineCoverArtFetcher(this)
        onlineMetadataFetcher = OnlineGameMetadataFetcher(this)
        pspMediaExtractor = PspMediaAssetsExtractor(this)
        romLibraryScanner = RomLibraryScanner(this, romCoverExtractor)
        emulatorSaveStorage = EmulatorSaveStorage(this)
        touchLayoutStorage = TouchLayoutStorage(this)
        networkMonitor = NetworkConnectivityMonitor(this)
        romMetadataReader = RomMetadataReader(this, emulatorSaveStorage, onlineMetadataFetcher, networkMonitor)
        mediaLibraryRepository = MediaStoreRepository(this)
        mediaArtworkLoader = MediaArtworkLoader(this)
        musicController = Media3MusicController(this)
        soundEngine = VelaSoundEngine()
        controllerMonitor = ControllerMonitor(this)
        externalMediaMonitor = ExternalMediaMonitor(this)
        safFileRepository = SafFileRepository(this)
        launcherAppsRepository = LauncherAppsRepository(
            context = this,
            onPackageTopologyChanged = {
                iconProvider.clearCache()
                accentExtractor.clearCache()
            },
        )
    }

    override fun onTerminate() {
        networkMonitor.close()
        controllerMonitor.close()
        soundEngine.release()
        musicController.release()
        mediaArtworkLoader.clearCache()
        launcherAppsRepository.close()
        database.close()
        super.onTerminate()
    }
}
