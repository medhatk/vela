package org.medhatk.vela.core.input

import org.medhatk.vela.emulation.EmulatedSystemId
import org.medhatk.vela.emulation.EmulatorCoreRegistry

/**
 * Top-bar launcher tabs. Every emulator core registered in [EmulatorCoreRegistry]
 * automatically gets its own [System] tab right alongside [GAMES].
 */
sealed interface VelaTab {
    val storageKey: String

    data object GAMES : VelaTab {
        override val storageKey: String = "GAMES"
    }

    data class System(val systemId: EmulatedSystemId) : VelaTab {
        override val storageKey: String = "$SYSTEM_PREFIX${systemId.code}"
    }

    data object APPS : VelaTab {
        override val storageKey: String = "APPS"
    }

    data object LIBRARY : VelaTab {
        override val storageKey: String = "LIBRARY"
    }

    data object MEDIA : VelaTab {
        override val storageKey: String = "MEDIA"
    }

    companion object {
        private const val SYSTEM_PREFIX = "SYSTEM:"

        val entries: List<VelaTab>
            get() = buildList {
                add(GAMES)
                EmulatorCoreRegistry.allCores.forEach { core -> add(System(core.systemId)) }
                add(APPS)
                add(LIBRARY)
                add(MEDIA)
            }

        fun fromStorageKey(key: String?): VelaTab = when {
            key == null -> GAMES
            key.startsWith(SYSTEM_PREFIX) -> EmulatedSystemId.fromCode(key.removePrefix(SYSTEM_PREFIX))
                ?.let(::System)
                ?: GAMES

            else -> entries.firstOrNull { it.storageKey == key } ?: GAMES
        }
    }
}

sealed interface VelaAction {
    data class Move(val direction: Direction, val isRepeat: Boolean = false) : VelaAction
    data object Confirm : VelaAction
    data object Back : VelaAction
    data object Options : VelaAction
    data object Settings : VelaAction
    data object Search : VelaAction
    data object TabPrev : VelaAction
    data object TabNext : VelaAction
    data object Categories : VelaAction
    data object QuickSettings : VelaAction
    data object ControlCenter : VelaAction
    data object Standby : VelaAction
    data object ToggleStandbyLowPower : VelaAction

    enum class Direction {
        LEFT,
        RIGHT,
        UP,
        DOWN,
    }
}
