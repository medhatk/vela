package org.medhatk.vela.emulation

import com.swordfish.libretrodroid.ShaderConfig

/**
 * User-selectable internal rendering quality for built-in Libretro cores.
 * Lower presets reduce internal resolution and allow automatic frameskip on low-end devices.
 */
enum class EmulatorGraphicsQuality(val rawValue: Int) {
    LOW(0),
    BALANCED(1),
    HIGH(2),
    ULTRA(3),
    ;

    companion object {
        fun fromRaw(raw: Int): EmulatorGraphicsQuality = entries.firstOrNull { it.rawValue == raw } ?: BALANCED
    }
}

/**
 * Live GPU post-processing filter applied directly by LibretroDroid's OpenGL renderer.
 */
enum class EmulatorShaderPreset(val rawValue: Int) {
    DEFAULT(0),
    SHARP(1),
    LCD(2),
    CRT(3),
    ;

    fun toShaderConfig(): ShaderConfig = when (this) {
        DEFAULT -> ShaderConfig.Default
        SHARP -> ShaderConfig.Sharp
        LCD -> ShaderConfig.LCD
        CRT -> ShaderConfig.CRT
    }

    companion object {
        fun fromRaw(raw: Int): EmulatorShaderPreset = entries.firstOrNull { it.rawValue == raw } ?: DEFAULT
    }
}

/**
 * Maps a high-level [EmulatorGraphicsQuality] preset into exact per-core Libretro variables.
 */
object EmulatorGraphicsResolver {

    fun resolveVariables(
        spec: EmulatorCoreSpec,
        quality: EmulatorGraphicsQuality,
    ): Map<String, String> = spec.defaultVariables + overridesFor(spec.systemId, quality)

    fun resolutionHint(systemId: EmulatedSystemId, quality: EmulatorGraphicsQuality): String = when (systemId) {
        EmulatedSystemId.PSP -> when (quality) {
            EmulatorGraphicsQuality.LOW -> "1x · 480×272"
            EmulatorGraphicsQuality.BALANCED -> "2x · 960×544"
            EmulatorGraphicsQuality.HIGH -> "3x · 1440×816"
            EmulatorGraphicsQuality.ULTRA -> "4x · 1920×1088"
        }

        EmulatedSystemId.N64 -> when (quality) {
            EmulatorGraphicsQuality.LOW -> "1x · 320×240"
            EmulatorGraphicsQuality.BALANCED -> "2x · 640×480"
            EmulatorGraphicsQuality.HIGH -> "3x · 960×720"
            EmulatorGraphicsQuality.ULTRA -> "4x · 1280×960"
        }

        EmulatedSystemId.PS1 -> when (quality) {
            EmulatorGraphicsQuality.LOW -> "1x · Auto Skip"
            EmulatorGraphicsQuality.BALANCED -> "1x · Native"
            EmulatorGraphicsQuality.HIGH, EmulatorGraphicsQuality.ULTRA -> "2x · Enhanced"
        }

        EmulatedSystemId.GBA -> when (quality) {
            EmulatorGraphicsQuality.LOW -> "1x · Skip 1"
            EmulatorGraphicsQuality.BALANCED -> "1x · Native"
            EmulatorGraphicsQuality.HIGH, EmulatorGraphicsQuality.ULTRA -> "1x · Blend"
        }
    }

    private fun overridesFor(
        systemId: EmulatedSystemId,
        quality: EmulatorGraphicsQuality,
    ): Map<String, String> = when (systemId) {
        EmulatedSystemId.PSP -> pspOverrides(quality)
        EmulatedSystemId.N64 -> n64Overrides(quality)
        EmulatedSystemId.PS1 -> ps1Overrides(quality)
        EmulatedSystemId.GBA -> gbaOverrides(quality)
    }

    private fun pspOverrides(quality: EmulatorGraphicsQuality): Map<String, String> = when (quality) {
        EmulatorGraphicsQuality.LOW -> mapOf(
            "ppsspp_internal_resolution" to "480x272",
            "ppsspp_auto_frameskip" to "enabled",
            "ppsspp_frameskip" to "1",
        )

        EmulatorGraphicsQuality.BALANCED -> mapOf(
            "ppsspp_internal_resolution" to "960x544",
            "ppsspp_auto_frameskip" to "disabled",
            "ppsspp_frameskip" to "0",
        )

        EmulatorGraphicsQuality.HIGH -> mapOf(
            "ppsspp_internal_resolution" to "1440x816",
            "ppsspp_auto_frameskip" to "disabled",
            "ppsspp_frameskip" to "0",
        )

        EmulatorGraphicsQuality.ULTRA -> mapOf(
            "ppsspp_internal_resolution" to "1920x1088",
            "ppsspp_auto_frameskip" to "disabled",
            "ppsspp_frameskip" to "0",
        )
    }

    private fun n64Overrides(quality: EmulatorGraphicsQuality): Map<String, String> = when (quality) {
        EmulatorGraphicsQuality.LOW -> mapOf(
            "mupen64plus-43screensize" to "320x240",
            "mupen64plus-EnableFBEmulation" to "False",
        )

        EmulatorGraphicsQuality.BALANCED -> mapOf(
            "mupen64plus-43screensize" to "640x480",
            "mupen64plus-EnableFBEmulation" to "True",
        )

        EmulatorGraphicsQuality.HIGH -> mapOf(
            "mupen64plus-43screensize" to "960x720",
            "mupen64plus-EnableFBEmulation" to "True",
        )

        EmulatorGraphicsQuality.ULTRA -> mapOf(
            "mupen64plus-43screensize" to "1280x960",
            "mupen64plus-EnableFBEmulation" to "True",
        )
    }

    private fun ps1Overrides(quality: EmulatorGraphicsQuality): Map<String, String> = when (quality) {
        EmulatorGraphicsQuality.LOW -> mapOf(
            "pcsx_rearmed_neon_enhancement_enable" to "disabled",
            "pcsx_rearmed_frameskip_type" to "auto",
        )

        EmulatorGraphicsQuality.BALANCED -> mapOf(
            "pcsx_rearmed_neon_enhancement_enable" to "disabled",
            "pcsx_rearmed_frameskip_type" to "disabled",
        )

        EmulatorGraphicsQuality.HIGH, EmulatorGraphicsQuality.ULTRA -> mapOf(
            "pcsx_rearmed_neon_enhancement_enable" to "enabled",
            "pcsx_rearmed_neon_enhancement_no_main" to "disabled",
            "pcsx_rearmed_frameskip_type" to "disabled",
        )
    }

    private fun gbaOverrides(quality: EmulatorGraphicsQuality): Map<String, String> = when (quality) {
        EmulatorGraphicsQuality.LOW -> mapOf(
            "mgba_frameskip" to "1",
            "mgba_interframe_blending" to "OFF",
        )

        EmulatorGraphicsQuality.BALANCED -> mapOf(
            "mgba_frameskip" to "0",
            "mgba_interframe_blending" to "OFF",
        )

        EmulatorGraphicsQuality.HIGH, EmulatorGraphicsQuality.ULTRA -> mapOf(
            "mgba_frameskip" to "0",
            "mgba_interframe_blending" to "smart",
        )
    }
}
