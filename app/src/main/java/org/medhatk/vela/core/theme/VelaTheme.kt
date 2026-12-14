package org.medhatk.vela.core.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf

val LocalVelaTheme = staticCompositionLocalOf { VelaThemeRegistry.byId(VelaThemeId.VELA_DEEP) }
val LocalVelaTypography = staticCompositionLocalOf { VelaTypography() }
val LocalVelaReduceMotion = staticCompositionLocalOf { false }

object VelaTheme {
    val spec: VelaThemeSpec
        @Composable
        @ReadOnlyComposable
        get() = LocalVelaTheme.current

    val typography: VelaTypography
        @Composable
        @ReadOnlyComposable
        get() = LocalVelaTypography.current

    val reduceMotion: Boolean
        @Composable
        @ReadOnlyComposable
        get() = LocalVelaReduceMotion.current
}

@Composable
fun VelaTheme(
    themeId: VelaThemeId = VelaThemeId.VELA_DEEP,
    reduceMotion: Boolean = false,
    content: @Composable () -> Unit,
) {
    val spec = VelaThemeRegistry.byId(themeId)
    CompositionLocalProvider(
        LocalVelaTheme provides spec,
        LocalVelaTypography provides VelaTypography(),
        LocalVelaReduceMotion provides reduceMotion,
        content = content,
    )
}
