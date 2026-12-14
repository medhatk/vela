package org.medhatk.vela.data

import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import kotlin.math.roundToInt

enum class SystemPanelTarget {
    WIFI,
    BLUETOOTH,
    VOLUME,
    SYSTEM_SETTINGS,
    WRITE_SETTINGS_PERMISSION,
}

data class SystemControlSnapshot(
    val volumeFraction: Float = 0.5f,
    val volumePercent: Int = 50,
    val brightnessFraction: Float = 0.5f,
    val canWriteSystemBrightness: Boolean = false,
)

/**
 * Pure math and SDK-version routing helpers for Android system controls.
 */
object SystemControlMath {

    private const val MIN_BRIGHTNESS_BYTE = 12
    private const val MAX_BRIGHTNESS_BYTE = 255
    const val MIN_BRIGHTNESS_FRACTION = 0.05f

    fun volumeIndexFromFraction(fraction: Float, maxIndex: Int): Int {
        if (maxIndex <= 0) return 0
        return (fraction.coerceIn(0f, 1f) * maxIndex).roundToInt().coerceIn(0, maxIndex)
    }

    fun fractionFromVolumeIndex(index: Int, maxIndex: Int): Float {
        if (maxIndex <= 0) return 0f
        return (index.toFloat() / maxIndex.toFloat()).coerceIn(0f, 1f)
    }

    fun brightnessByteFromFraction(fraction: Float): Int {
        val clamped = fraction.coerceIn(MIN_BRIGHTNESS_FRACTION, 1f)
        return (clamped * MAX_BRIGHTNESS_BYTE).roundToInt().coerceIn(MIN_BRIGHTNESS_BYTE, MAX_BRIGHTNESS_BYTE)
    }

    fun fractionFromBrightnessByte(raw: Int): Float =
        (raw.toFloat() / MAX_BRIGHTNESS_BYTE.toFloat()).coerceIn(MIN_BRIGHTNESS_FRACTION, 1f)

    fun panelActionForTarget(target: SystemPanelTarget, sdkInt: Int = Build.VERSION.SDK_INT): String = when (target) {
        SystemPanelTarget.WIFI -> if (sdkInt >= Build.VERSION_CODES.Q) {
            Settings.Panel.ACTION_INTERNET_CONNECTIVITY
        } else {
            Settings.ACTION_WIFI_SETTINGS
        }

        SystemPanelTarget.BLUETOOTH -> Settings.ACTION_BLUETOOTH_SETTINGS
        SystemPanelTarget.VOLUME -> if (sdkInt >= Build.VERSION_CODES.Q) {
            Settings.Panel.ACTION_VOLUME
        } else {
            Settings.ACTION_SOUND_SETTINGS
        }

        SystemPanelTarget.SYSTEM_SETTINGS -> Settings.ACTION_SETTINGS
        SystemPanelTarget.WRITE_SETTINGS_PERMISSION -> Settings.ACTION_MANAGE_WRITE_SETTINGS
    }

    fun fallbackActionForTarget(target: SystemPanelTarget): String = when (target) {
        SystemPanelTarget.WIFI -> Settings.ACTION_WIFI_SETTINGS
        SystemPanelTarget.BLUETOOTH -> Settings.ACTION_BLUETOOTH_SETTINGS
        SystemPanelTarget.VOLUME -> Settings.ACTION_SOUND_SETTINGS
        SystemPanelTarget.SYSTEM_SETTINGS -> Settings.ACTION_SETTINGS
        SystemPanelTarget.WRITE_SETTINGS_PERMISSION -> Settings.ACTION_SETTINGS
    }
}

/**
 * Real Android system controls using [AudioManager], [Settings.System], and [Settings.Panel].
 * Never fakes toggles that Android restricts to system apps.
 */
class SystemControlRepository(
    context: Context,
) {
    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(AudioManager::class.java)

    fun readSnapshot(windowBrightness: Float): SystemControlSnapshot {
        val maxVol = audioManager?.getStreamMaxVolume(AudioManager.STREAM_MUSIC) ?: 0
        val curVol = audioManager?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: 0
        val volFrac = SystemControlMath.fractionFromVolumeIndex(curVol, maxVol)
        val canWrite = Settings.System.canWrite(appContext)
        val brightnessFrac = if (windowBrightness in 0f..1f) {
            windowBrightness.coerceIn(SystemControlMath.MIN_BRIGHTNESS_FRACTION, 1f)
        } else {
            readSystemBrightnessFraction()
        }
        return SystemControlSnapshot(
            volumeFraction = volFrac,
            volumePercent = (volFrac * 100f).roundToInt(),
            brightnessFraction = brightnessFrac,
            canWriteSystemBrightness = canWrite,
        )
    }

    fun setMediaVolume(fraction: Float, windowBrightness: Float): SystemControlSnapshot {
        val am = audioManager
        if (am != null) {
            val maxVol = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
            val target = SystemControlMath.volumeIndexFromFraction(fraction, maxVol)
            am.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
        }
        return readSnapshot(windowBrightness)
    }

    fun setBrightness(
        fraction: Float,
        applyWindowBrightness: (Float) -> Unit,
    ): SystemControlSnapshot {
        val clamped = fraction.coerceIn(SystemControlMath.MIN_BRIGHTNESS_FRACTION, 1f)
        val canWrite = Settings.System.canWrite(appContext)
        if (canWrite) {
            runCatching {
                Settings.System.putInt(
                    appContext.contentResolver,
                    Settings.System.SCREEN_BRIGHTNESS_MODE,
                    Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL,
                )
                Settings.System.putInt(
                    appContext.contentResolver,
                    Settings.System.SCREEN_BRIGHTNESS,
                    SystemControlMath.brightnessByteFromFraction(clamped),
                )
            }
            applyWindowBrightness(-1f)
        } else {
            applyWindowBrightness(clamped)
        }
        return readSnapshot(if (canWrite) -1f else clamped)
    }

    fun buildPanelIntent(target: SystemPanelTarget): Intent {
        val action = SystemControlMath.panelActionForTarget(target)
        return if (target == SystemPanelTarget.WRITE_SETTINGS_PERMISSION) {
            Intent(action, Uri.parse("package:${appContext.packageName}"))
        } else {
            Intent(action)
        }
    }

    private fun readSystemBrightnessFraction(): Float {
        val raw = runCatching {
            Settings.System.getInt(appContext.contentResolver, Settings.System.SCREEN_BRIGHTNESS)
        }.getOrDefault(128)
        return SystemControlMath.fractionFromBrightnessByte(raw)
    }
}
