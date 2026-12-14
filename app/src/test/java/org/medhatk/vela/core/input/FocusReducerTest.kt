package org.medhatk.vela.core.input

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FocusReducerTest {

    @Test
    fun freshPressAtEdge_wrapsAroundWithFlag_whileHeldRepeatStopsAtEdge() {
        val bounds = FocusNavigationBounds(itemCount = 5)
        val atStart = FocusState(selectedIndex = 0)

        val wrapped = FocusReducer.reduce(
            atStart,
            VelaAction.Move(VelaAction.Direction.LEFT, isRepeat = false),
            bounds,
        )
        assertEquals(4, wrapped.selectedIndex)
        assertTrue(wrapped.lastWrapped)

        val heldAtEnd = FocusReducer.reduce(
            wrapped,
            VelaAction.Move(VelaAction.Direction.RIGHT, isRepeat = true),
            bounds,
        )
        assertEquals(4, heldAtEnd.selectedIndex)
        assertFalse(heldAtEnd.lastWrapped)
    }

    @Test
    fun gridVerticalMove_clampsColumnOnPartialLastRow() {
        // 6 items in 4 columns: row 0 = [0,1,2,3], row 1 = [4,5]
        val bounds = FocusNavigationBounds(itemCount = 6, columns = 4)
        val atCol3 = FocusState(selectedIndex = 3)

        val down = FocusReducer.reduce(
            atCol3,
            VelaAction.Move(VelaAction.Direction.DOWN, isRepeat = false),
            bounds,
        )
        assertEquals(5, down.selectedIndex)
    }

    @Test
    fun tabCycling_skipsHiddenTabsAndResetsSelection() {
        val visible = listOf(VelaTab.GAMES, VelaTab.MEDIA)
        val bounds = FocusNavigationBounds(itemCount = 10, visibleTabs = visible)
        val start = FocusState(tab = VelaTab.GAMES, selectedIndex = 4)

        val next = FocusReducer.reduce(start, VelaAction.TabNext, bounds)
        assertEquals(VelaTab.MEDIA, next.tab)
        assertEquals(0, next.selectedIndex)

        val wrappedBack = FocusReducer.reduce(next, VelaAction.TabNext, bounds)
        assertEquals(VelaTab.GAMES, wrappedBack.tab)
    }

    @Test
    fun emptyList_keepsSelectionAtZero() {
        val bounds = FocusNavigationBounds(itemCount = 0)
        val next = FocusReducer.reduce(
            FocusState(selectedIndex = 3),
            VelaAction.Move(VelaAction.Direction.RIGHT, isRepeat = false),
            bounds,
        )
        assertEquals(0, next.selectedIndex)
        assertFalse(next.lastWrapped)
    }
}
