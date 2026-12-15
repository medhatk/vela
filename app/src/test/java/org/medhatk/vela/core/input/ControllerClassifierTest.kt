package org.medhatk.vela.core.input

import org.junit.Assert.assertEquals
import org.junit.Test

class ControllerClassifierTest {

    @Test
    fun classify_recognizesPlayStationByVendorAndName() {
        assertEquals(ControllerFamily.PLAYSTATION, ControllerClassifier.classify(0x054C, "Wireless Controller"))
        assertEquals(ControllerFamily.PLAYSTATION, ControllerClassifier.classify(0, "DualSense Wireless Controller"))
        assertEquals(ControllerFamily.PLAYSTATION, ControllerClassifier.classify(0, "Sony DualShock 4"))
    }

    @Test
    fun classify_recognizesNintendoControllers() {
        assertEquals(ControllerFamily.NINTENDO, ControllerClassifier.classify(0x057E, "Pro Controller"))
        assertEquals(ControllerFamily.NINTENDO, ControllerClassifier.classify(0, "Joy-Con (L/R)"))
        assertEquals(ControllerFamily.NINTENDO, ControllerClassifier.classify(0, "8BitDo SN30 Pro"))
    }

    @Test
    fun classify_recognizesXboxAndModernAndroidGamingHandhelds() {
        assertEquals(ControllerFamily.XBOX, ControllerClassifier.classify(0x045E, "Xbox Wireless Controller"))
        assertEquals(ControllerFamily.XBOX, ControllerClassifier.classify(0, "Retroid Pocket Controller"))
        assertEquals(ControllerFamily.XBOX, ControllerClassifier.classify(0, "AYN Odin2 Controller"))
        assertEquals(ControllerFamily.XBOX, ControllerClassifier.classify(0, "GameSir-G8 Galileo"))
        assertEquals(ControllerFamily.XBOX, ControllerClassifier.classify(0, "Razer Kishi V2"))
        assertEquals(ControllerFamily.XBOX, ControllerClassifier.classify(0, "Anbernic Gamepad"))
    }

    @Test
    fun classify_fallsBackToGenericForUnknownGamepads() {
        assertEquals(ControllerFamily.GENERIC, ControllerClassifier.classify(0x1234, "USB Gamepad"))
    }

    @Test
    fun shoulderLabels_matchEachControllerFamily() {
        assertEquals("L1" to "R1", ControllerClassifier.shoulderLabels(ControllerFamily.PLAYSTATION))
        assertEquals("LB" to "RB", ControllerClassifier.shoulderLabels(ControllerFamily.XBOX))
        assertEquals("L" to "R", ControllerClassifier.shoulderLabels(ControllerFamily.NINTENDO))
    }
}
