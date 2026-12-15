package org.medhatk.vela.emulation

/**
 * Supported emulated console systems. Add new systems here and register a matching
 * [EmulatorCoreSpec] in [EmulatorCoreRegistry] + native libretro `.so` in `jniLibs/`.
 */
enum class EmulatedSystemId(val code: String) {
    PS1("ps1"),
    N64("n64"),
    GBA("gba"),
    PSP("psp"),
    SNES("snes"),
    ;

    companion object {
        fun fromCode(code: String): EmulatedSystemId? = entries.firstOrNull { it.code.equals(code, ignoreCase = true) }
    }
}

enum class ControllerLayoutType {
    DUAL_SHOULDER_4FACE,
    N64_ANALOG_C_CLUSTER,
    GBA_SHOULDER_2FACE,
    PSP_ANALOG_DPAD_4FACE,
    SNES_SHOULDER_4FACE,
}

data class EmulatorCoreSpec(
    val systemId: EmulatedSystemId,
    val shortBadge: String,
    val displayName: String,
    val coreLibraryName: String,
    val coreDisplayName: String,
    val coreLicense: String,
    val coreAuthors: String,
    val supportedExtensions: Set<String>,
    val recommendedBiosFiles: List<String>,
    val supportsHleBios: Boolean,
    val controllerLayout: ControllerLayoutType,
    val defaultVariables: Map<String, String>,
)

/**
 * Central extensible registry of all built-in Libretro cores.
 * Future consoles (GBA, SNES, PSP, NDS, etc.) plug in by adding a single [EmulatorCoreSpec].
 */
object EmulatorCoreRegistry {

    val PS1_CORE = EmulatorCoreSpec(
        systemId = EmulatedSystemId.PS1,
        shortBadge = "PS1",
        displayName = "PS1 (32-bit Console)",
        coreLibraryName = "libpcsx_rearmed_libretro_android.so",
        coreDisplayName = "PCSX-ReARMed",
        coreLicense = "GPL-2.0-or-later",
        coreAuthors = "notaz, PCSX Team, Libretro",
        supportedExtensions = setOf("chd", "pbp", "cue", "iso", "img", "m3u"),
        recommendedBiosFiles = listOf(
            "scph5501.bin",
            "scph5500.bin",
            "scph5502.bin",
            "scph1001.bin",
            "PSXONPSP660.bin",
        ),
        supportsHleBios = true,
        controllerLayout = ControllerLayoutType.DUAL_SHOULDER_4FACE,
        defaultVariables = mapOf(
            "pcsx_rearmed_bios" to "auto",
            "pcsx_rearmed_drc" to "enabled",
            "pcsx_rearmed_frameskip_type" to "disabled",
            "pcsx_rearmed_pad1type" to "standard",
        ),
    )

    val N64_CORE = EmulatorCoreSpec(
        systemId = EmulatedSystemId.N64,
        shortBadge = "N64",
        displayName = "N64 (64-bit Console)",
        coreLibraryName = "libmupen64plus_next_gles3_libretro_android.so",
        coreDisplayName = "Mupen64Plus-Next GLES3",
        coreLicense = "GPL-2.0-or-later",
        coreAuthors = "Mupen64Plus Team, GLideN64, Libretro",
        supportedExtensions = setOf("z64", "n64", "v64"),
        recommendedBiosFiles = emptyList(),
        supportsHleBios = true,
        controllerLayout = ControllerLayoutType.N64_ANALOG_C_CLUSTER,
        defaultVariables = mapOf(
            "mupen64plus-cpucore" to "dynamic_recompiler",
            "mupen64plus-rdp-plugin" to "gliden64",
            "mupen64plus-rsp-plugin" to "hle",
            "mupen64plus-43screensize" to "640x480",
            "mupen64plus-aspect" to "4:3",
            "mupen64plus-EnableFBEmulation" to "True",
            "mupen64plus-pak1" to "memory",
        ),
    )

    val GBA_CORE = EmulatorCoreSpec(
        systemId = EmulatedSystemId.GBA,
        shortBadge = "GBA",
        displayName = "GBA (32-bit Handheld)",
        coreLibraryName = "libmgba_libretro_android.so",
        coreDisplayName = "mGBA",
        coreLicense = "MPL-2.0",
        coreAuthors = "endrift, Libretro",
        supportedExtensions = setOf("gba"),
        recommendedBiosFiles = listOf("gba_bios.bin"),
        supportsHleBios = true,
        controllerLayout = ControllerLayoutType.GBA_SHOULDER_2FACE,
        defaultVariables = mapOf(
            "mgba_use_bios" to "ON",
            "mgba_skip_bios" to "OFF",
            "mgba_solar_sensor_level" to "0",
            "mgba_idle_optimization" to "Remove Known",
        ),
    )

    val PSP_CORE = EmulatorCoreSpec(
        systemId = EmulatedSystemId.PSP,
        shortBadge = "PSP",
        displayName = "PSP (Handheld Console)",
        coreLibraryName = "libppsspp_libretro_android.so",
        coreDisplayName = "PPSSPP",
        coreLicense = "GPL-2.0-or-later",
        coreAuthors = "Henrik Rydgård, PPSSPP Team, Libretro",
        supportedExtensions = setOf("iso", "cso", "chd", "pbp"),
        recommendedBiosFiles = emptyList(),
        supportsHleBios = true,
        controllerLayout = ControllerLayoutType.PSP_ANALOG_DPAD_4FACE,
        defaultVariables = mapOf(
            "ppsspp_backend" to "opengl",
            "ppsspp_internal_resolution" to "960x544",
            "ppsspp_fast_memory" to "enabled",
            "ppsspp_auto_frameskip" to "disabled",
            "ppsspp_enable_wlan" to "disabled",
        ),
    )

    val SNES_CORE = EmulatorCoreSpec(
        systemId = EmulatedSystemId.SNES,
        shortBadge = "SNES",
        displayName = "SNES (16-bit Console)",
        coreLibraryName = "libmednafen_supafaust_libretro_android.so",
        coreDisplayName = "Beetle Supafaust",
        coreLicense = "GPL-2.0-or-later",
        coreAuthors = "Mednafen Team, Libretro",
        supportedExtensions = setOf("sfc", "smc", "fig", "swc"),
        recommendedBiosFiles = emptyList(),
        supportsHleBios = true,
        controllerLayout = ControllerLayoutType.SNES_SHOULDER_4FACE,
        defaultVariables = mapOf(
            "supafaust_correct_aspect" to "enabled",
            "supafaust_h_filter" to "phr256blend_auto512",
            "supafaust_pixel_format" to "rgb565",
        ),
    )

    val allCores: List<EmulatorCoreSpec> = listOf(PS1_CORE, N64_CORE, GBA_CORE, PSP_CORE, SNES_CORE)

    private val bySystemMap: Map<EmulatedSystemId, EmulatorCoreSpec> = allCores.associateBy { it.systemId }
    private val regionTagRegex = Regex("""\s*(\([^)]*\)|\[[^\]]*\])""")

    fun bySystem(id: EmulatedSystemId): EmulatorCoreSpec = requireNotNull(bySystemMap[id]) {
        "No core registered for $id"
    }

    fun extensionOf(fileName: String): String =
        fileName.substringAfterLast('.', missingDelimiterValue = "").lowercase()

    fun isSupportedFor(spec: EmulatorCoreSpec, fileName: String): Boolean =
        extensionOf(fileName) in spec.supportedExtensions

    fun detectSystemForFileName(fileName: String): EmulatedSystemId? {
        val ext = extensionOf(fileName)
        return allCores.firstOrNull { ext in it.supportedExtensions }?.systemId
    }

    /** Turns `"Crash Bandicoot (USA) [Rev 1].chd"` into `"Crash Bandicoot"`. */
    fun cleanRomTitle(fileName: String): String {
        val withoutExt = fileName.substringBeforeLast('.', missingDelimiterValue = fileName)
        val cleaned = regionTagRegex.replace(withoutExt, "").trim()
        return cleaned.ifBlank { withoutExt.trim() }.ifBlank { fileName }
    }
}
