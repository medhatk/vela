package org.medhatk.vela.emulation

/**
 * Supported emulated console systems. Add new systems here and register a matching
 * [EmulatorCoreSpec] in [EmulatorCoreRegistry] + native libretro `.so` in `jniLibs/`.
 */
enum class EmulatedSystemId(val code: String) {
    PS1("ps1"),
    ;

    companion object {
        fun fromCode(code: String): EmulatedSystemId? = entries.firstOrNull { it.code.equals(code, ignoreCase = true) }
    }
}

enum class ControllerLayoutType {
    DUAL_SHOULDER_4FACE,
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

    val allCores: List<EmulatorCoreSpec> = listOf(PS1_CORE)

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
