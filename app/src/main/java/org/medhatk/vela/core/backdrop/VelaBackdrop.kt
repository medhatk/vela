package org.medhatk.vela.core.backdrop

import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import org.medhatk.vela.core.theme.VelaBackdropStyle
import org.medhatk.vela.core.theme.VelaTheme
import org.medhatk.vela.core.theme.VelaThemeSpec
import kotlin.math.PI
import kotlin.math.sin

/**
 * Renders the active Vela theme backdrop using AGSL [RuntimeShader] on Android 13+ (API 33+)
 * and an allocation-free Jetpack Compose Canvas fallback on Android 8–12 (API 26–32).
 */
@Composable
fun VelaBackdrop(
    modifier: Modifier = Modifier,
    isSettingsVariant: Boolean = false,
) {
    val theme = VelaTheme.spec
    val reduceMotion = VelaTheme.reduceMotion
    val timeSeconds = rememberBackdropTime(theme.backdropStyle, reduceMotion)

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        AgslBackdrop(
            theme = theme,
            timeSeconds = timeSeconds,
            isSettingsVariant = isSettingsVariant,
            modifier = modifier,
        )
    } else {
        CanvasFallbackBackdrop(
            theme = theme,
            timeSeconds = timeSeconds,
            isSettingsVariant = isSettingsVariant,
            modifier = modifier,
        )
    }
}

@Composable
private fun rememberBackdropTime(
    style: VelaBackdropStyle,
    reduceMotion: Boolean,
): Float {
    var timeSeconds by remember { mutableFloatStateOf(0f) }
    val shouldAnimate = !reduceMotion && style != VelaBackdropStyle.MATTE_FLAT &&
        style != VelaBackdropStyle.SPOTLIGHT

    LaunchedEffect(shouldAnimate) {
        if (!shouldAnimate) return@LaunchedEffect
        var lastFrameNanos = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            val dt = ((now - lastFrameNanos) / 1_000_000_000f).coerceIn(0f, 0.1f)
            lastFrameNanos = now
            timeSeconds = (timeSeconds + dt) % TIME_WRAP_SECONDS
        }
    }
    return if (shouldAnimate) timeSeconds else 0f
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
@Composable
private fun AgslBackdrop(
    theme: VelaThemeSpec,
    timeSeconds: Float,
    isSettingsVariant: Boolean,
    modifier: Modifier = Modifier,
) {
    val shader = remember { RuntimeShader(VelaBackdropShaders.UNIFIED_AGSL) }
    val brush = remember(shader) { ShaderBrush(shader) }

    Canvas(modifier = modifier.fillMaxSize()) {
        val top = if (isSettingsVariant) theme.backdrop.settingsTop else theme.backdrop.top
        val bottom = if (isSettingsVariant) theme.backdrop.settingsBottom else theme.backdrop.bottom
        shader.setFloatUniform("uResolution", size.width, size.height)
        shader.setFloatUniform("uTime", timeSeconds)
        shader.setFloatUniform("uMode", theme.backdropStyle.shaderMode())
        shader.setFloatUniform("uNoGlow", if (theme.noGlow) 1f else 0f)
        shader.setColorUniform("uTop", top)
        shader.setColorUniform("uBottom", bottom)
        shader.setColorUniform("uGlow", theme.backdrop.glow)
        shader.setColorUniform("uHaze", theme.backdrop.haze)
        shader.setColorUniform("uSheen", theme.backdrop.sheen)
        shader.setColorUniform("uAccent", theme.ink.accent)
        drawRect(brush = brush)
    }
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private fun RuntimeShader.setColorUniform(name: String, color: Color) {
    setFloatUniform(name, color.red, color.green, color.blue, color.alpha)
}

@Composable
private fun CanvasFallbackBackdrop(
    theme: VelaThemeSpec,
    timeSeconds: Float,
    isSettingsVariant: Boolean,
    modifier: Modifier = Modifier,
) {
    val reusablePath = remember { Path() }
    val top = if (isSettingsVariant) theme.backdrop.settingsTop else theme.backdrop.top
    val bottom = if (isSettingsVariant) theme.backdrop.settingsBottom else theme.backdrop.bottom
    val baseGradient = remember(top, bottom) { Brush.verticalGradient(listOf(top, bottom)) }

    Canvas(modifier = modifier.fillMaxSize()) {
        drawRect(brush = baseGradient)
        if (!theme.noGlow) {
            drawFallbackAtmosphere(theme)
        }
        when (theme.backdropStyle) {
            VelaBackdropStyle.CALM_WAVES -> drawFallbackWaves(reusablePath, theme.ink.accent, timeSeconds)
            VelaBackdropStyle.SILK_RIBBONS -> drawFallbackSilk(reusablePath, timeSeconds)
            VelaBackdropStyle.MONOLITH_ORBS -> drawFallbackMonoliths(theme.ink.accent, timeSeconds)
            VelaBackdropStyle.STARLIGHT_PARTICLES -> drawFallbackStarlight(reusablePath, timeSeconds)
            VelaBackdropStyle.SPOTLIGHT, VelaBackdropStyle.MATTE_FLAT -> Unit
        }
    }
}

private fun DrawScope.drawFallbackAtmosphere(theme: VelaThemeSpec) {
    if (theme.backdrop.glow.alpha > 0f) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(theme.backdrop.glow, Color.Transparent),
                center = Offset(size.width * 0.24f, size.height * 0.02f),
                radius = size.maxDimension * 0.58f,
            ),
            radius = size.maxDimension * 0.58f,
            center = Offset(size.width * 0.24f, size.height * 0.02f),
        )
    }
    if (theme.backdrop.sheen.alpha > 0f) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(theme.backdrop.sheen, Color.Transparent),
                center = Offset(size.width * 0.86f, size.height * 0.78f),
                radius = size.maxDimension * 0.45f,
            ),
            radius = size.maxDimension * 0.45f,
            center = Offset(size.width * 0.86f, size.height * 0.78f),
        )
    }
}

private fun DrawScope.drawFallbackWaves(path: Path, accent: Color, time: Float) {
    repeat(2) { row ->
        path.reset()
        for (step in 0..WAVE_STEPS) {
            val u = step.toFloat() / WAVE_STEPS
            val x = u * size.width
            val y = size.height * (0.76f + row * 0.05f + u * 0.06f) +
                sin(u * 4.2f + time * 0.14f + row * 0.9f) * (size.height * 0.05f)
            if (step == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(path, color = accent.copy(alpha = 0.16f - row * 0.04f), style = Stroke(width = 24f))
        drawPath(path, color = accent.copy(alpha = 0.28f - row * 0.08f), style = Stroke(width = 2.5f))
    }
}

private fun DrawScope.drawFallbackSilk(path: Path, time: Float) {
    repeat(3) { index ->
        path.reset()
        val speed = 0.32f + index * 0.07f
        val phase = index * 1.7f
        val amp = size.height * (0.07f - index * 0.016f)
        for (step in 0..WAVE_STEPS) {
            val u = step.toFloat() / WAVE_STEPS
            val x = u * size.width
            val y = size.height * (0.55f + index * 0.035f) +
                amp * sin(u * 5.3f + time * speed + phase) +
                amp * 0.45f * sin(u * 12.5f - time * speed * 1.4f + phase * 2f)
            if (step == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(path, color = Color.White.copy(alpha = 0.07f), style = Stroke(width = 22f - index * 5f))
        drawPath(path, color = Color.White.copy(alpha = 0.36f - index * 0.08f), style = Stroke(width = 2f))
    }
}

private fun DrawScope.drawFallbackMonoliths(accent: Color, time: Float) {
    repeat(5) { idx ->
        val cx = size.width * (0.45f + 0.46f * (0.5f + 0.5f * sin(idx * 2.1f + time * 0.07f * (1f + idx * 0.3f))))
        val cy = size.height * (0.22f + 0.55f * (0.5f + 0.5f * sin(idx * 1.3f + 1f + time * 0.05f)))
        val radius = size.minDimension * (0.09f + idx * 0.02f)
        drawCircle(color = accent.copy(alpha = 0.14f), radius = radius, center = Offset(cx, cy))
    }
    repeat(11) { idx ->
        val x = size.width * (0.48f + idx * 0.046f)
        val w = size.width * (0.018f + (idx % 3) * 0.004f)
        val h = size.height * (0.12f + 0.28f * (0.5f + 0.5f * sin(idx * 1.7f + time * (0.25f + (idx % 4) * 0.06f))))
        drawRect(
            color = accent.copy(alpha = 0.18f),
            topLeft = Offset(x, size.height - h),
            size = Size(w, h),
        )
    }
}

private fun DrawScope.drawFallbackStarlight(path: Path, time: Float) {
    drawFallbackWaves(path, Color(0xFF8CC8FF), time * 1.5f)
    repeat(14) { idx ->
        val speed = 0.033f + (idx % 5) * 0.014f
        val progress = ((time * speed + idx * 0.137f) % 1.12f)
        val py = size.height * (1.04f - progress)
        val px = size.width * (((idx * 0.1285f + 0.07f) % 1f) + sin(time * 0.6f + idx) * 0.017f)
        val fade = sin(PI.toFloat() * (py / size.height).coerceIn(0f, 1f))
        drawCircle(
            color = Color(0xFFB4DCFF).copy(alpha = 0.5f * fade),
            radius = 2.5f + (idx % 3) * 1.2f,
            center = Offset(px, py),
        )
    }
}

private fun VelaBackdropStyle.shaderMode(): Float = when (this) {
    VelaBackdropStyle.CALM_WAVES -> 0f
    VelaBackdropStyle.SPOTLIGHT -> 1f
    VelaBackdropStyle.MATTE_FLAT -> 2f
    VelaBackdropStyle.MONOLITH_ORBS -> 3f
    VelaBackdropStyle.SILK_RIBBONS -> 4f
    VelaBackdropStyle.STARLIGHT_PARTICLES -> 5f
}

private const val WAVE_STEPS = 24
private const val TIME_WRAP_SECONDS = 3_600f
