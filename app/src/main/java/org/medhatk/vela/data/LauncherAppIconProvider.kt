package org.medhatk.vela.data

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.graphics.drawable.Drawable
import android.os.Process
import android.os.UserHandle
import android.os.UserManager
import android.util.Log
import android.util.LruCache
import org.medhatk.vela.domain.LaunchItem

/**
 * Resolves badged app icons (including work-profile badges) via [LauncherApps]
 * with a bounded in-memory LRU cache.
 */
class LauncherAppIconProvider(context: Context) {

    private val appContext = context.applicationContext
    private val launcherApps = appContext.getSystemService(LauncherApps::class.java)
    private val userManager = appContext.getSystemService(UserManager::class.java)
    private val primaryUser = Process.myUserHandle()
    private val cache = LruCache<String, Drawable>(MAX_CACHED_ICONS)

    fun loadIcon(item: LaunchItem): Drawable? {
        return cache.get(item.key) ?: resolveBadgedIcon(item)?.also { cache.put(item.key, it) }
    }

    fun clearCache() {
        cache.evictAll()
    }

    private fun resolveBadgedIcon(item: LaunchItem): Drawable? {
        val service = launcherApps
        val user = resolveUserHandle(item.userSerialNumber)
        if (service == null || user == null) return null

        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
            component = ComponentName(item.packageName, item.activityName)
        }
        return try {
            service.resolveActivity(intent, user)?.getBadgedIcon(0)
        } catch (ex: SecurityException) {
            Log.w(TAG, "Cannot resolve icon for ${item.key}", ex)
            null
        }
    }

    private fun resolveUserHandle(serialNumber: Long): UserHandle? {
        val manager = userManager ?: return primaryUser
        return manager.getUserForSerialNumber(serialNumber)
    }

    private companion object {
        const val TAG = "LauncherAppIcons"
        const val MAX_CACHED_ICONS = 256
    }
}
