package org.medhatk.vela.core.theme

import androidx.compose.ui.graphics.Color

enum class VelaThemeId(val code: String) {
    VELA_DEEP("vela_deep"),
    OBSIDIAN("obsidian"),
    CARBON_MATTE("carbon_matte"),
    PAPER_STONE("paper_stone"),
    SLATE_EMERALD("slate_emerald"),
    CRIMSON_NEBULA("crimson_nebula"),
    BLOSSOM_PULSE("blossom_pulse"),
    ASTRAL_BLUE("astral_blue"),
    ULTRAVIOLET("ultraviolet"),
    EMBER_FORGE("ember_forge"),
    COBALT_DEPTH("cobalt_depth"),
    QUICKSILVER("quicksilver"),
    PRISM_INDIGO("prism_indigo"),
    PRISM_TEAL("prism_teal"),
    PRISM_PEARL("prism_pearl"),
    MONOLITH_DRIFT("monolith_drift"),
    SILK_RIBBON("silk_ribbon"),
    STARLIGHT_DRIFT("starlight_drift"),
}

enum class VelaBackdropStyle {
    CALM_WAVES,
    SPOTLIGHT,
    MATTE_FLAT,
    MONOLITH_ORBS,
    SILK_RIBBONS,
    STARLIGHT_PARTICLES,
}

data class VelaBackdropPalette(
    val top: Color,
    val bottom: Color,
    val settingsTop: Color,
    val settingsBottom: Color,
    val glow: Color,
    val haze: Color,
    val sheen: Color = Color.Transparent,
)

data class VelaSurfacePalette(
    val panel: Color,
    val panelAlt: Color,
    val panelDeep: Color,
    val border: Color,
    val borderHighlight: Color,
    val cardPlaceholder: Color,
    val footerBackground: Color,
)

data class VelaInkPalette(
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val textInverse: Color,
    val selectionFill: Color,
    val selectionInk: Color,
    val selectionEdge: Color,
    val accent: Color,
    val pillFill: Color,
    val pillInk: Color,
    val ok: Color,
    val warn: Color,
    val danger: Color,
)

data class VelaThemeSpec(
    val id: VelaThemeId,
    val displayName: String,
    val backdropStyle: VelaBackdropStyle,
    val backdrop: VelaBackdropPalette,
    val surface: VelaSurfacePalette,
    val ink: VelaInkPalette,
    val isDark: Boolean = true,
    val noGlow: Boolean = false,
    val artTintPercent: Int = 8,
)
