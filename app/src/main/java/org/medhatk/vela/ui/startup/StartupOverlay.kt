package org.medhatk.vela.ui.startup

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.medhatk.vela.R
import org.medhatk.vela.core.theme.VelaMotionTokens
import org.medhatk.vela.core.theme.VelaTheme
import org.medhatk.vela.core.ui.VelaActionGlyph
import org.medhatk.vela.core.ui.VelaGlyphBadge
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

private data class DustParticle(
    val xFrac: Float,
    val yOffset: Float,
    val radiusDp: Float,
    val speed: Float,
    val phase: Float,
    val alpha: Float,
    val isOrb: Boolean,
)

/**
 * Unified dust-wave + original Vela logo startup sequence mirroring Phase 0 boot timeline.
 * Deterministic PRNG (`seed = 0x5eed5`), cyan -> cobalt S-curve dust wave, skippable after 0.30 s.
 */
@Composable
internal fun StartupOverlay(
    reduceMotion: Boolean,
    onPlayBootSound: () -> Unit,
    onFinished: () -> Unit,
) {
    val totalDuration = if (reduceMotion) 1.25f else 4.20f
    val fadeOutLen = if (reduceMotion) 0.25f else 0.65f
    var elapsedSec by remember { mutableFloatStateOf(0f) }
    var skipStartedAt by remember { mutableStateOf<Float?>(null) }
    val particles = remember { generateDustParticles() }

    StartupClockEffect(
        totalDuration = totalDuration,
        skipStartedAt = { skipStartedAt },
        onTick = { elapsedSec = it },
        onPlayBootSound = onPlayBootSound,
        onFinished = onFinished,
    )

    val masterAlpha = computeMasterAlpha(elapsedSec, totalDuration, fadeOutLen, skipStartedAt)
    val logoAlpha = VelaMotionTokens.smoothstep((elapsedSec - 0.25f) / 0.85f) * masterAlpha
    val logoRiseDp = (1f - VelaMotionTokens.smoothstep((elapsedSec - 0.25f) / 0.85f)) * 10f

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = masterAlpha))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) {
                if (elapsedSec >= SKIP_GUARD_SEC && skipStartedAt == null) skipStartedAt = elapsedSec
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val waveSec = if (reduceMotion) 0.85f else elapsedSec
            drawDustWave(particles, waveSec, masterAlpha)
        }
        StartupLogoCluster(logoAlpha = logoAlpha, logoRiseDp = logoRiseDp)
    }
}

@Composable
private fun StartupClockEffect(
    totalDuration: Float,
    skipStartedAt: () -> Float?,
    onTick: (Float) -> Unit,
    onPlayBootSound: () -> Unit,
    onFinished: () -> Unit,
) {
    LaunchedEffect(totalDuration) {
        var startNanos = 0L
        var soundPlayed = false
        while (true) {
            val sec = withFrameNanos { frame ->
                if (startNanos == 0L) startNanos = frame
                (frame - startNanos) / 1_000_000_000f
            }
            onTick(sec)
            val skipAt = skipStartedAt()
            if (!soundPlayed && sec >= 0.20f && skipAt == null) {
                soundPlayed = true
                onPlayBootSound()
            }
            val done = if (skipAt != null) sec - skipAt >= SKIP_FADE_SEC else sec >= totalDuration
            if (done) {
                onFinished()
                break
            }
        }
    }
}

@Composable
private fun StartupLogoCluster(logoAlpha: Float, logoRiseDp: Float) {
    Column(
        modifier = Modifier
            .alpha(logoAlpha)
            .offset(y = logoRiseDp.dp)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        VelaGlyphBadge(glyph = VelaActionGlyph.VELA_MARK, size = 54.dp)
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = stringResource(R.string.app_name),
            color = Color.White,
            style = VelaTheme.typography.titleLarge.copy(
                fontSize = 30.sp,
                letterSpacing = 3.sp,
                fontWeight = FontWeight.SemiBold,
            ),
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.startup_welcome),
            color = Color.White.copy(alpha = 0.65f),
            style = VelaTheme.typography.body,
        )
    }
}

private fun computeMasterAlpha(
    elapsedSec: Float,
    totalDuration: Float,
    fadeOutLen: Float,
    skipStartedAt: Float?,
): Float {
    val raw = if (skipStartedAt != null) {
        1f - ((elapsedSec - skipStartedAt) / SKIP_FADE_SEC)
    } else if (elapsedSec > totalDuration - fadeOutLen) {
        (totalDuration - elapsedSec) / fadeOutLen
    } else {
        1f
    }
    return raw.coerceIn(0f, 1f)
}

private fun DrawScope.drawDustWave(
    particles: List<DustParticle>,
    elapsedSec: Float,
    masterAlpha: Float,
) {
    val waveFade = VelaMotionTokens.smoothstep(elapsedSec / 0.70f) * masterAlpha
    val sweepX = VelaMotionTokens.smoothstep(elapsedSec / 0.85f)
    for (p in particles) {
        if (p.xFrac > sweepX + 0.08f) continue
        val localReveal = VelaMotionTokens.smoothstep((sweepX - p.xFrac + 0.08f) / 0.16f)
        val x = p.xFrac * size.width
        val curveY = size.height * (0.52f + 0.16f * sin(p.xFrac * PI * 2.0 + elapsedSec * 0.45f).toFloat())
        val driftY = sin(elapsedSec * p.speed + p.phase) * 14f
        val y = curveY + p.yOffset * size.height + driftY
        val baseColor = lerp(CYAN_WAVE, COBALT_WAVE, p.xFrac)
        val a = (p.alpha * waveFade * localReveal).coerceIn(0f, 1f)
        val r = p.radiusDp.dp.toPx()
        if (p.isOrb) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(baseColor.copy(alpha = a), Color.Transparent),
                    center = Offset(x, y),
                    radius = r,
                ),
                radius = r,
                center = Offset(x, y),
            )
        } else {
            drawCircle(color = baseColor.copy(alpha = a), radius = r, center = Offset(x, y))
        }
    }
}

private fun generateDustParticles(): List<DustParticle> {
    val rng = Random(BOOT_PRNG_SEED)
    return buildList {
        repeat(16) {
            add(
                DustParticle(
                    xFrac = rng.nextFloat(),
                    yOffset = (rng.nextFloat() - 0.5f) * 0.24f,
                    radiusDp = 28f + rng.nextFloat() * 44f,
                    speed = 0.5f + rng.nextFloat() * 0.5f,
                    phase = rng.nextFloat() * 6.28f,
                    alpha = 0.16f + rng.nextFloat() * 0.14f,
                    isOrb = true,
                ),
            )
        }
        repeat(120) {
            add(
                DustParticle(
                    xFrac = rng.nextFloat(),
                    yOffset = (rng.nextFloat() - 0.5f) * 0.30f,
                    radiusDp = 1.2f + rng.nextFloat() * 2.2f,
                    speed = 0.8f + rng.nextFloat() * 1.1f,
                    phase = rng.nextFloat() * 6.28f,
                    alpha = 0.25f + rng.nextFloat() * 0.55f,
                    isOrb = false,
                ),
            )
        }
    }
}

private const val BOOT_PRNG_SEED = 0x5EED5
private const val SKIP_GUARD_SEC = 0.30f
private const val SKIP_FADE_SEC = 0.30f
private val CYAN_WAVE = Color(0xFF18B2EB)
private val COBALT_WAVE = Color(0xFF2664FF)
