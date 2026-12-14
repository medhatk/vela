package org.medhatk.vela.core.input

enum class VelaTab {
    GAMES,
    APPS,
    LIBRARY,
    MEDIA,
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
