package org.medhatk.vela.data

import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.LauncherActivityInfo
import android.content.pm.LauncherApps
import android.content.pm.ShortcutInfo
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.os.UserHandle
import android.os.UserManager
import android.util.Log
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.medhatk.vela.domain.AppCatalogNormalizer
import org.medhatk.vela.domain.AppRepository
import org.medhatk.vela.domain.LaunchItem

/**
 * Android [LauncherApps]-backed repository listing personal and work-profile apps
 * without requiring QUERY_ALL_PACKAGES.
 */
class LauncherAppsRepository(
    context: Context,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val onPackageTopologyChanged: () -> Unit = {},
) : AppRepository, AutoCloseable {

    private val appContext = context.applicationContext
    private val launcherApps = appContext.getSystemService(LauncherApps::class.java)
    private val userManager = appContext.getSystemService(UserManager::class.java)
    private val selfPackageName = appContext.packageName
    private val primaryUser = Process.myUserHandle()

    private val scope = CoroutineScope(SupervisorJob() + ioDispatcher)
    private val _apps = MutableStateFlow<List<LaunchItem>>(emptyList())
    private val _isLoading = MutableStateFlow(true)

    override val apps: StateFlow<List<LaunchItem>> = _apps.asStateFlow()
    override val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val callback = object : LauncherApps.Callback() {
        override fun onPackageRemoved(packageName: String, user: UserHandle) = notifyAndRefresh()
        override fun onPackageAdded(packageName: String, user: UserHandle) = notifyAndRefresh()
        override fun onPackageChanged(packageName: String, user: UserHandle) = notifyAndRefresh()

        override fun onPackagesAvailable(
            packageNames: Array<out String>,
            user: UserHandle,
            replacing: Boolean,
        ) = notifyAndRefresh()

        override fun onPackagesUnavailable(
            packageNames: Array<out String>,
            user: UserHandle,
            replacing: Boolean,
        ) = notifyAndRefresh()

        override fun onShortcutsChanged(
            packageName: String,
            shortcuts: MutableList<ShortcutInfo>,
            user: UserHandle,
        ) = Unit
    }

    init {
        launcherApps?.registerCallback(callback, Handler(Looper.getMainLooper()))
        refresh()
    }

    override fun refresh() {
        scope.launch {
            val loaded = queryAllProfiles()
            _apps.value = AppCatalogNormalizer.normalize(loaded, selfPackageName)
            _isLoading.value = false
        }
    }

    override fun launch(item: LaunchItem): Boolean {
        val service = launcherApps
        val user = resolveUserHandle(item.userSerialNumber)
        if (service == null || user == null) return false

        val component = ComponentName(item.packageName, item.activityName)
        return try {
            service.startMainActivity(component, user, null, null)
            true
        } catch (ex: ActivityNotFoundException) {
            Log.w(TAG, "Activity not found for ${item.key}", ex)
            false
        } catch (ex: SecurityException) {
            Log.w(TAG, "Permission denied launching ${item.key}", ex)
            false
        }
    }

    override fun close() {
        launcherApps?.unregisterCallback(callback)
        scope.cancel()
    }

    private fun notifyAndRefresh() {
        onPackageTopologyChanged()
        refresh()
    }

    private fun queryAllProfiles(): List<LaunchItem> {
        val service = launcherApps ?: return emptyList()
        val profiles = userManager?.userProfiles.orEmpty().ifEmpty { listOf(primaryUser) }
        return profiles.flatMap { profile -> queryProfileActivities(service, profile) }
    }

    private fun queryProfileActivities(
        service: LauncherApps,
        profile: UserHandle,
    ): List<LaunchItem> {
        val activities = try {
            service.getActivityList(null, profile)
        } catch (ex: SecurityException) {
            Log.w(TAG, "Cannot query activities for profile $profile", ex)
            return emptyList()
        }
        val serial = userManager?.getSerialNumberForUser(profile) ?: 0L
        val isWork = profile != primaryUser
        return activities.map { activity -> activity.toLaunchItem(serial, isWork) }
    }

    private fun resolveUserHandle(serialNumber: Long): UserHandle? {
        val manager = userManager ?: return primaryUser
        return manager.getUserForSerialNumber(serialNumber)
    }

    private fun LauncherActivityInfo.toLaunchItem(
        userSerialNumber: Long,
        isWorkProfile: Boolean,
    ): LaunchItem {
        val info = applicationInfo
        return LaunchItem(
            packageName = componentName.packageName,
            activityName = componentName.className,
            label = label?.toString().orEmpty(),
            userSerialNumber = userSerialNumber,
            isWorkProfile = isWorkProfile,
            isSystemGame = isCategorizedAsGame(info),
            firstInstallTimeMillis = firstInstallTime,
        )
    }

    @Suppress("DEPRECATION")
    private fun isCategorizedAsGame(info: ApplicationInfo): Boolean {
        val flagIsGame = (info.flags and ApplicationInfo.FLAG_IS_GAME) != 0
        return info.category == ApplicationInfo.CATEGORY_GAME || flagIsGame
    }

    private companion object {
        const val TAG = "LauncherAppsRepo"
    }
}
