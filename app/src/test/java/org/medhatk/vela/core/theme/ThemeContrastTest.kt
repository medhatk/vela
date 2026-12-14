package org.medhatk.vela.core.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/**
 * Verifies WCAG 2.1 AA contrast (>= 4.5:1) across all 18 Vela themes for primary text,
 * active tab pills, and focused selection highlights.
 */
class ThemeContrastTest {

    @Test
    fun all18Themes_meetWcagAaContrastForPrimaryTextPillsAndSelection() {
        for (theme in VelaThemeRegistry.all) {
            val backdropRatio = contrastRatio(theme.ink.textPrimary, theme.backdrop.top)
            assertTrue(
                "${theme.id}: textPrimary on backdrop.top contrast $backdropRatio < 4.5",
                backdropRatio >= WCAG_AA_NORMAL,
            )

            val panelSurface = theme.surface.panel.compositeOver(theme.backdrop.top)
            val panelRatio = contrastRatio(theme.ink.textPrimary, panelSurface)
            assertTrue(
                "${theme.id}: textPrimary on panel contrast $panelRatio < 4.5",
                panelRatio >= WCAG_AA_NORMAL,
            )

            val pillBg = theme.ink.pillFill.compositeOver(theme.backdrop.top)
            val pillRatio = contrastRatio(theme.ink.pillInk, pillBg)
            assertTrue(
                "${theme.id}: pillInk on pillFill contrast $pillRatio < 4.5",
                pillRatio >= WCAG_AA_NORMAL,
            )

            val selectionBg = theme.ink.selectionFill.compositeOver(theme.surface.panelDeep)
            val selectionRatio = contrastRatio(theme.ink.selectionInk, selectionBg)
            assertTrue(
                "${theme.id}: selectionInk on selectionFill contrast $selectionRatio < 4.5",
                selectionRatio >= WCAG_AA_NORMAL,
            )
        }
    }

    private fun contrastRatio(fg: Color, bg: Color): Double {
        val opaqueBg = if (bg.alpha < 1f) bg.compositeOver(Color.Black) else bg
        val opaqueFg = if (fg.alpha < 1f) fg.compositeOver(opaqueBg) else fg
        val l1 = relativeLuminance(opaqueFg)
        val l2 = relativeLuminance(opaqueBg)
        return (max(l1, l2) + 0.05) / (min(l1, l2) + 0.05)
    }

    private fun relativeLuminance(color: Color): Double {
        val r = linearize(color.red.toDouble())
        val g = linearize(color.green.toDouble())
        val b = linearize(color.blue.toDouble())
        return 0.2126 * r + 0.7152 * g + 0.0722 * b
    }

    private fun linearize(channel: Double): Double =
        if (channel <= 0.04045) channel / 12.92 else ((channel + 0.055) / 1.055).pow(2.4)

    private companion object {
        const val WCAG_AA_NORMAL = 4.5
    }
}
