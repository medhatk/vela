package org.medhatk.vela.core.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class VelaThemeRegistryTest {

    @Test
    fun registry_exposesAll18UniqueTrademarkFreeThemes() {
        val themes = VelaThemeRegistry.all
        assertEquals(18, themes.size)
        assertEquals(themes.size, themes.map { it.id }.toSet().size)
        assertEquals(themes.size, themes.map { it.id.code }.toSet().size)

        val forbidden = Regex("playstation|ps[1-5]|psp|sony", RegexOption.IGNORE_CASE)
        themes.forEach { spec ->
            assertFalse(
                "Theme name '${spec.displayName}' must not contain third-party trademarks",
                forbidden.containsMatchIn(spec.displayName),
            )
            assertFalse(
                "Theme code '${spec.id.code}' must not contain third-party trademarks",
                forbidden.containsMatchIn(spec.id.code),
            )
        }
    }

    @Test
    fun byCode_resolvesKnownCodeAndFallsBackToVelaDeep() {
        assertEquals(VelaThemeId.CARBON_MATTE, VelaThemeRegistry.byCode("carbon_matte").id)
        assertEquals(VelaThemeId.VELA_DEEP, VelaThemeRegistry.byCode("unknown_legacy_code").id)
    }

    @Test
    fun motionApproach_snapsImmediatelyWhenReduceMotionIsEnabled() {
        val snapped = VelaMotionTokens.approach(
            current = 0f,
            target = 10f,
            speed = VelaMotionTokens.ROW_SCROLL_SPEED,
            dtSeconds = 0.016f,
            reduceMotion = true,
        )
        assertEquals(10f, snapped, 0.0001f)
    }
}
