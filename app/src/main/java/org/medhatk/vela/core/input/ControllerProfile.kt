package org.medhatk.vela.core.input

/**
 * Hardware controller family detected via Android [android.hardware.input.InputManager].
 * Drives automatic button prompt icons across the launcher and automatic touch-control hiding in emulators.
 */
enum class ControllerFamily {
    NONE,
    PLAYSTATION,
    XBOX,
    NINTENDO,
    GENERIC,
}

data class ConnectedController(
    val family: ControllerFamily = ControllerFamily.NONE,
    val deviceName: String = "",
    val deviceId: Int = -1,
    val isExternal: Boolean = false,
) {
    val isConnected: Boolean
        get() = family != ControllerFamily.NONE
}

/**
 * Pure-Kotlin USB-IF vendor ID and device-name classifier covering Bluetooth controllers,
 * USB OTG gamepads, and built-in modern Android gaming handheld controls.
 */
object ControllerClassifier {

    private const val VID_SONY = 0x054C
    private const val VID_NINTENDO = 0x057E
    private const val VID_MICROSOFT = 0x045E
    private const val VID_PDP = 0x0E6F
    private const val VID_POWERA = 0x24C6
    private const val VID_RAZER = 0x1532
    private const val VID_LOGITECH = 0x046D

    private val XBOX_VENDORS = setOf(VID_MICROSOFT, VID_PDP, VID_POWERA, VID_RAZER, VID_LOGITECH)

    private val PLAYSTATION_TOKENS = listOf(
        "dualsense",
        "dualshock",
        "playstation",
        "ps5",
        "ps4",
        "ps3",
        "sixaxis",
        "wireless controller",
        "sony interactive",
    )

    private val NINTENDO_TOKENS = listOf(
        "nintendo",
        "pro controller",
        "joy-con",
        "joycon",
        "switch",
        "sn30",
        "sf30",
        "n30",
        "snes",
        "n64",
    )

    private val XBOX_HANDHELD_TOKENS = listOf(
        "xbox",
        "x-box",
        "xinput",
        "odin",
        "retroid",
        "anbernic",
        "ayaneo",
        "g cloud",
        "razer",
        "kishi",
        "gamesir",
        "backbone",
        "rog",
        "legion",
        "redmagic",
        "gulikit",
        "flydigi",
        "8bitdo",
        "shield",
        "stadia",
        "steam",
    )

    fun classify(vendorId: Int, productName: String): ControllerFamily {
        val lower = productName.lowercase()
        return when {
            PLAYSTATION_TOKENS.any { it in lower } -> ControllerFamily.PLAYSTATION
            NINTENDO_TOKENS.any { it in lower } -> ControllerFamily.NINTENDO
            vendorId == VID_SONY -> ControllerFamily.PLAYSTATION
            vendorId == VID_NINTENDO -> ControllerFamily.NINTENDO
            vendorId in XBOX_VENDORS || XBOX_HANDHELD_TOKENS.any { it in lower } -> ControllerFamily.XBOX
            else -> ControllerFamily.GENERIC
        }
    }

    fun shoulderLabels(family: ControllerFamily): Pair<String, String> = when (family) {
        ControllerFamily.PLAYSTATION -> "L1" to "R1"
        ControllerFamily.NINTENDO -> "L" to "R"
        ControllerFamily.XBOX, ControllerFamily.GENERIC -> "LB" to "RB"
        ControllerFamily.NONE -> "" to ""
    }
}
