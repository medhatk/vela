package org.medhatk.vela.emulation

import com.swordfish.libretrodroid.ShaderConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EmulatorGraphicsAndLayoutTest {

    @Test
    fun graphicsResolver_mapsLowAndUltraPresetsForAllSystems() {
        val pspLow = EmulatorGraphicsResolver.resolveVariables(
            EmulatorCoreRegistry.PSP_CORE,
            EmulatorGraphicsQuality.LOW,
        )
        assertEquals("480x272", pspLow["ppsspp_internal_resolution"])
        assertEquals("enabled", pspLow["ppsspp_auto_frameskip"])

        val pspUltra = EmulatorGraphicsResolver.resolveVariables(
            EmulatorCoreRegistry.PSP_CORE,
            EmulatorGraphicsQuality.ULTRA,
        )
        assertEquals("1920x1088", pspUltra["ppsspp_internal_resolution"])
        assertEquals("disabled", pspUltra["ppsspp_auto_frameskip"])

        val n64Low = EmulatorGraphicsResolver.resolveVariables(
            EmulatorCoreRegistry.N64_CORE,
            EmulatorGraphicsQuality.LOW,
        )
        assertEquals("320x240", n64Low["mupen64plus-43screensize"])
        assertEquals("False", n64Low["mupen64plus-EnableFBEmulation"])

        val ps1High = EmulatorGraphicsResolver.resolveVariables(
            EmulatorCoreRegistry.PS1_CORE,
            EmulatorGraphicsQuality.HIGH,
        )
        assertEquals("enabled", ps1High["pcsx_rearmed_neon_enhancement_enable"])

        val gbaLow = EmulatorGraphicsResolver.resolveVariables(
            EmulatorCoreRegistry.GBA_CORE,
            EmulatorGraphicsQuality.LOW,
        )
        assertEquals("1", gbaLow["mgba_frameskip"])
    }

    @Test
    fun shaderPreset_mapsToExpectedLibretroDroidShaders() {
        assertEquals(ShaderConfig.Default, EmulatorShaderPreset.DEFAULT.toShaderConfig())
        assertEquals(ShaderConfig.Sharp, EmulatorShaderPreset.SHARP.toShaderConfig())
        assertEquals(ShaderConfig.LCD, EmulatorShaderPreset.LCD.toShaderConfig())
        assertEquals(ShaderConfig.CRT, EmulatorShaderPreset.CRT.toShaderConfig())
    }

    @Test
    fun consoleTouchLayout_clampsOffsetsScaleAndOpacity() {
        val updated = ConsoleTouchLayout()
            .withDelta(TouchControlSlot.DPAD, 2.0f, -2.0f)
            .withScaleDelta(TouchControlSlot.DPAD, 5.0f)
            .withOpacityDelta(-10.0f)

        val dpad = updated.placementFor(TouchControlSlot.DPAD)
        assertEquals(TouchControlPlacement.MAX_OFFSET_FRAC, dpad.offsetXFrac, 0.0001f)
        assertEquals(-TouchControlPlacement.MAX_OFFSET_FRAC, dpad.offsetYFrac, 0.0001f)
        assertEquals(TouchControlPlacement.MAX_SCALE, dpad.scale, 0.0001f)
        assertEquals(ConsoleTouchLayout.MIN_OPACITY, updated.opacity, 0.0001f)
        val pspHint = EmulatorGraphicsResolver.resolutionHint(EmulatedSystemId.PSP, EmulatorGraphicsQuality.HIGH)
        assertTrue(pspHint.contains("1440"))
    }
}
