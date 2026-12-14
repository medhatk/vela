package org.medhatk.vela.data

import android.os.Build
import android.provider.Settings
import org.junit.Assert.assertEquals
import org.junit.Test

class SystemControlMathTest {

    @Test
    fun volumeConversions_clampAndRoundAccurately() {
        assertEquals(0, SystemControlMath.volumeIndexFromFraction(-0.5f, maxIndex = 15))
        assertEquals(8, SystemControlMath.volumeIndexFromFraction(0.5f, maxIndex = 15))
        assertEquals(15, SystemControlMath.volumeIndexFromFraction(1.4f, maxIndex = 15))
        assertEquals(0f, SystemControlMath.fractionFromVolumeIndex(3, maxIndex = 0), 0.001f)
        assertEquals(0.5f, SystemControlMath.fractionFromVolumeIndex(5, maxIndex = 10), 0.001f)
    }

    @Test
    fun brightnessConversions_neverDropToBlackAndClampMax() {
        assertEquals(13, SystemControlMath.brightnessByteFromFraction(0.0f))
        assertEquals(255, SystemControlMath.brightnessByteFromFraction(1.5f))
        assertEquals(SystemControlMath.MIN_BRIGHTNESS_FRACTION, SystemControlMath.fractionFromBrightnessByte(0), 0.001f)
        assertEquals(1.0f, SystemControlMath.fractionFromBrightnessByte(255), 0.001f)
    }

    @Test
    fun panelRouting_usesSettingsPanelOnApi29PlusAndSettingsIntentsBelow() {
        assertEquals(
            Settings.Panel.ACTION_INTERNET_CONNECTIVITY,
            SystemControlMath.panelActionForTarget(SystemPanelTarget.WIFI, sdkInt = Build.VERSION_CODES.Q),
        )
        assertEquals(
            Settings.ACTION_WIFI_SETTINGS,
            SystemControlMath.panelActionForTarget(SystemPanelTarget.WIFI, sdkInt = Build.VERSION_CODES.P),
        )
        assertEquals(
            Settings.Panel.ACTION_VOLUME,
            SystemControlMath.panelActionForTarget(SystemPanelTarget.VOLUME, sdkInt = Build.VERSION_CODES.Q),
        )
        assertEquals(
            Settings.ACTION_SOUND_SETTINGS,
            SystemControlMath.panelActionForTarget(SystemPanelTarget.VOLUME, sdkInt = Build.VERSION_CODES.P),
        )
        assertEquals(
            Settings.ACTION_BLUETOOTH_SETTINGS,
            SystemControlMath.panelActionForTarget(SystemPanelTarget.BLUETOOTH, sdkInt = Build.VERSION_CODES.Q),
        )
    }
}
