package org.medhatk.vela.core.input

/**
 * Explicit launcher focus state shared by touch, D-pad, keyboard, and gamepad navigation.
 */
data class FocusState(
    val tab: VelaTab = VelaTab.GAMES,
    val selectedIndex: Int = 0,
    val categoryId: String? = null,
    val confirmSwapped: Boolean = false,
    val lastWrapped: Boolean = false,
)

data class FocusNavigationBounds(
    val itemCount: Int,
    val columns: Int = 1,
    val visibleTabs: List<VelaTab> = VelaTab.entries,
)

/**
 * Pure reducer implementing PSP5-REMAKE edge wrap/stop, grid stepping, and tab cycling rules.
 *
 * Boundary cases covered:
 * - itemCount == 0 (selection stays at 0, never negative)
 * - fresh press at index 0 or itemCount - 1 wraps around and flags lastWrapped = true
 * - held repeat at index 0 or itemCount - 1 clamps at edge with lastWrapped = false
 * - partial final row in multi-column grid clamps column to last valid index
 * - tab cycling skips hidden tabs and falls back safely if visibleTabs is empty
 */
object FocusReducer {

    fun reduce(
        state: FocusState,
        action: VelaAction,
        bounds: FocusNavigationBounds,
    ): FocusState = when (action) {
        is VelaAction.Move -> reduceMove(state, action, bounds)
        VelaAction.TabPrev -> cycleTab(state, step = -1, bounds.visibleTabs)
        VelaAction.TabNext -> cycleTab(state, step = 1, bounds.visibleTabs)
        else -> state.copy(lastWrapped = false)
    }

    private fun reduceMove(
        state: FocusState,
        action: VelaAction.Move,
        bounds: FocusNavigationBounds,
    ): FocusState {
        if (bounds.itemCount <= 0) {
            return state.copy(selectedIndex = 0, lastWrapped = false)
        }
        val current = state.selectedIndex.coerceIn(0, bounds.itemCount - 1)
        val cols = bounds.columns.coerceAtLeast(1)
        val (nextIndex, wrapped) = when (action.direction) {
            VelaAction.Direction.LEFT -> stepLinear(current, delta = -1, bounds.itemCount, action.isRepeat)
            VelaAction.Direction.RIGHT -> stepLinear(current, delta = 1, bounds.itemCount, action.isRepeat)
            VelaAction.Direction.UP -> stepVertical(current, deltaRow = -1, bounds.itemCount, cols, action.isRepeat)
            VelaAction.Direction.DOWN -> stepVertical(current, deltaRow = 1, bounds.itemCount, cols, action.isRepeat)
        }
        return state.copy(selectedIndex = nextIndex, lastWrapped = wrapped)
    }

    private fun stepLinear(
        current: Int,
        delta: Int,
        count: Int,
        isRepeat: Boolean,
    ): Pair<Int, Boolean> {
        val candidate = current + delta
        return when {
            candidate in 0 until count -> candidate to false
            isRepeat || count <= 1 -> current to false
            else -> {
                val wrappedIndex = ((candidate % count) + count) % count
                wrappedIndex to (wrappedIndex != current)
            }
        }
    }

    private fun stepVertical(
        current: Int,
        deltaRow: Int,
        count: Int,
        columns: Int,
        isRepeat: Boolean,
    ): Pair<Int, Boolean> {
        if (columns == 1) return stepLinear(current, deltaRow, count, isRepeat)
        val totalRows = (count + columns - 1) / columns
        val row = current / columns
        val col = current % columns
        val (nextRow, wrapped) = stepLinear(row, deltaRow, totalRows, isRepeat)
        val target = (nextRow * columns + col).coerceAtMost(count - 1)
        return target to wrapped
    }

    private fun cycleTab(
        state: FocusState,
        step: Int,
        visibleTabs: List<VelaTab>,
    ): FocusState {
        if (visibleTabs.isEmpty()) return state.copy(lastWrapped = false)
        val currentIdx = visibleTabs.indexOf(state.tab).coerceAtLeast(0)
        val nextIdx = ((currentIdx + step) % visibleTabs.size + visibleTabs.size) % visibleTabs.size
        return state.copy(
            tab = visibleTabs[nextIdx],
            selectedIndex = 0,
            lastWrapped = false,
        )
    }
}
