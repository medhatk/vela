@file:Suppress("MatchingDeclarationName")

package org.medhatk.vela.ui.startup

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.medhatk.vela.R
import org.medhatk.vela.core.theme.VelaMotionTokens
import org.medhatk.vela.core.theme.VelaTheme
import org.medhatk.vela.core.ui.drawVelaSail
import org.medhatk.vela.core.ui.velaCardHalo
import org.medhatk.vela.domain.LaunchItem
import org.medhatk.vela.emulation.EmulatedSystemId
import kotlin.math.PI
import kotlin.math.sin

data class GameLaunchTarget(
    val title: String,
    val systemBadge: String,
    val systemId: EmulatedSystemId? = null,
    val artworkUri: String? = null,
    val launchItem: LaunchItem? = null,
)

private data class SplashTimeline(
    val stageAlpha: Float,
    val exitProgress: Float,
    val ribbonProgress: Float,
    val shimmerProgress: Float,
    val emblemProgress: Float,
    val gameProgress: Float,
    val loadingPulse: Float,
)

/**
 * Signature Vela game-entry boot sequence inspired by classic console launch rituals.
 *
 * Bridges emulated ROM initialization and Android game launches with a console-tinted obsidian
 * stage, luminous horizon ribbon, Vela Sail emblem reveal, and staggered game cover/title display.
 * Respects `reduceMotion` (fade-only, shortened hold) and supports tap-to-skip once ready.
 */
@Suppress("LongParameterList")
@Composable
internal fun GameLaunchSplash(
    target: GameLaunchTarget,
    isContentReady: Boolean,
    reduceMotion: Boolean,
    minDurationSec: Float = DEFAULT_MIN_DURATION_SEC,
    loadCardArtwork: (String) -> ImageBitmap? = { null },
    loadIcon: (LaunchItem) -> ImageBitmap? = { null },
    onPlayLaunchSound: () -> Unit,
    onFinished: () -> Unit,
) {
    val theme = VelaTheme.spec
    val auraColor = remember(target.systemId, theme.ink.accent) {
        signatureAuraColor(target.systemId, theme.ink.accent)
    }
    val effectiveMinSec = if (reduceMotion) REDUCE_MIN_DURATION_SEC else minDurationSec
    val exitLenSec = if (reduceMotion) REDUCE_EXIT_SEC else NORMAL_EXIT_SEC

    var elapsedSec by remember(target) { mutableFloatStateOf(0f) }
    var exitStartedAt by remember(target) { mutableStateOf<Float?>(null) }
    val readyState = androidx.compose.runtime.rememberUpdatedState(isContentReady)

    val artworkBitmap by produceState<ImageBitmap?>(initialValue = null, key1 = target.artworkUri) {
        value = target.artworkUri?.let { uri -> withContext(Dispatchers.IO) { loadCardArtwork(uri) } }
    }
    val iconBitmap by produceState<ImageBitmap?>(initialValue = null, key1 = target.launchItem?.key) {
        value = target.launchItem?.let { item -> withContext(Dispatchers.IO) { loadIcon(item) } }
    }

    GameSplashClockEffect(
        targetKey = target,
        minDurationSec = effectiveMinSec,
        exitLenSec = exitLenSec,
        isReady = { readyState.value },
        exitStartedAt = { exitStartedAt },
        onStartExit = { exitStartedAt = it },
        onTick = { elapsedSec = it },
        onPlayLaunchSound = onPlayLaunchSound,
        onFinished = onFinished,
    )

    val timeline = remember(elapsedSec, exitStartedAt, reduceMotion, isContentReady) {
        computeSplashTimeline(
            elapsedSec = elapsedSec,
            exitStartedAt = exitStartedAt,
            exitLenSec = exitLenSec,
            reduceMotion = reduceMotion,
            waitingForContent = !isContentReady,
        )
    }

    GameSplashStage(
        target = target,
        auraColor = auraColor,
        artworkBitmap = artworkBitmap ?: iconBitmap,
        isCoverArt = artworkBitmap != null,
        timeline = timeline,
        reduceMotion = reduceMotion,
        onTapSkip = {
            if (isContentReady && elapsedSec >= SKIP_GUARD_SEC && exitStartedAt == null) {
                exitStartedAt = elapsedSec
            }
        },
    )
}

@Suppress("LongParameterList")
@Composable
private fun GameSplashStage(
    target: GameLaunchTarget,
    auraColor: Color,
    artworkBitmap: ImageBitmap?,
    isCoverArt: Boolean,
    timeline: SplashTimeline,
    reduceMotion: Boolean,
    onTapSkip: () -> Unit,
) {
    val exitScale = if (reduceMotion) 1f else 1f + timeline.exitProgress * 0.03f
    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                alpha = timeline.stageAlpha
                scaleX = exitScale
                scaleY = exitScale
            }
            .background(Brush.radialGradient(colors = listOf(OBSIDIAN_CENTER, OBSIDIAN_EDGE)))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onTapSkip,
            ),
        contentAlignment = Alignment.Center,
    ) {
        GameSplashBackdropCanvas(auraColor = auraColor, timeline = timeline, reduceMotion = reduceMotion)
        GameSplashForeground(
            target = target,
            auraColor = auraColor,
            artworkBitmap = artworkBitmap,
            isCoverArt = isCoverArt,
            timeline = timeline,
            reduceMotion = reduceMotion,
        )
    }
}

@Suppress("LongParameterList")
@Composable
private fun GameSplashClockEffect(
    targetKey: Any,
    minDurationSec: Float,
    exitLenSec: Float,
    isReady: () -> Boolean,
    exitStartedAt: () -> Float?,
    onStartExit: (Float) -> Unit,
    onTick: (Float) -> Unit,
    onPlayLaunchSound: () -> Unit,
    onFinished: () -> Unit,
) {
    LaunchedEffect(targetKey, minDurationSec) {
        var startNanos = 0L
        var soundPlayed = false
        var active = true
        while (active) {
            val sec = withFrameNanos { frame ->
                if (startNanos == 0L) startNanos = frame
                (frame - startNanos) / 1_000_000_000f
            }
            onTick(sec)
            val exitingAt = exitStartedAt()
            if (!soundPlayed && sec >= SOUND_TRIGGER_SEC && exitingAt == null) {
                soundPlayed = true
                onPlayLaunchSound()
            }
            active = advanceSplashClock(sec, exitingAt, minDurationSec, exitLenSec, isReady(), onStartExit, onFinished)
        }
    }
}

@Suppress("LongParameterList")
private fun advanceSplashClock(
    sec: Float,
    exitingAt: Float?,
    minDurationSec: Float,
    exitLenSec: Float,
    ready: Boolean,
    onStartExit: (Float) -> Unit,
    onFinished: () -> Unit,
): Boolean = when {
    exitingAt == null && ready && sec >= minDurationSec -> {
        onStartExit(sec)
        true
    }

    exitingAt != null && sec - exitingAt >= exitLenSec -> {
        onFinished()
        false
    }

    else -> true
}

@Composable
private fun GameSplashBackdropCanvas(
    auraColor: Color,
    timeline: SplashTimeline,
    reduceMotion: Boolean,
) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val center = Offset(size.width * 0.5f, size.height * 0.44f)
        val auraRadius = size.minDimension * 0.72f
        val auraAlpha = (0.24f * timeline.emblemProgress * timeline.loadingPulse).coerceIn(0f, 1f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(auraColor.copy(alpha = auraAlpha), Color.Transparent),
                center = center,
                radius = auraRadius,
            ),
            radius = auraRadius,
            center = center,
        )
        drawHorizonRibbon(
            auraColor = auraColor,
            ribbonProgress = timeline.ribbonProgress,
            shimmerProgress = timeline.shimmerProgress,
            pulse = timeline.loadingPulse,
            reduceMotion = reduceMotion,
        )
    }
}

private fun DrawScope.drawHorizonRibbon(
    auraColor: Color,
    ribbonProgress: Float,
    shimmerProgress: Float,
    pulse: Float,
    reduceMotion: Boolean,
) {
    val halfWidth = size.width * 0.42f * if (reduceMotion) 1f else (0.08f + 0.92f * ribbonProgress)
    val y = size.height * 0.54f
    val left = size.width * 0.5f - halfWidth
    val right = size.width * 0.5f + halfWidth
    val beamAlpha = (ribbonProgress * pulse).coerceIn(0f, 1f)
    if (beamAlpha <= 0.01f || halfWidth <= 1f) return

    val glowStroke = 10.dp.toPx()
    drawLine(
        brush = Brush.horizontalGradient(
            colors = listOf(Color.Transparent, auraColor.copy(alpha = 0.42f * beamAlpha), Color.Transparent),
            startX = left,
            endX = right,
        ),
        start = Offset(left, y),
        end = Offset(right, y),
        strokeWidth = glowStroke,
    )
    drawLine(
        brush = Brush.horizontalGradient(
            colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.88f * beamAlpha), Color.Transparent),
            startX = left,
            endX = right,
        ),
        start = Offset(left, y),
        end = Offset(right, y),
        strokeWidth = 1.6.dp.toPx(),
    )
    if (!reduceMotion && shimmerProgress in 0.01f..0.99f) {
        val glintX = left + (right - left) * shimmerProgress
        val glintFade = sin(shimmerProgress * PI).toFloat().coerceIn(0f, 1f)
        val glintRadius = 36.dp.toPx()
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.White.copy(alpha = 0.55f * glintFade * beamAlpha), Color.Transparent),
                center = Offset(glintX, y),
                radius = glintRadius,
            ),
            radius = glintRadius,
            center = Offset(glintX, y),
        )
    }
}

@Suppress("LongParameterList")
@Composable
private fun GameSplashForeground(
    target: GameLaunchTarget,
    auraColor: Color,
    artworkBitmap: ImageBitmap?,
    isCoverArt: Boolean,
    timeline: SplashTimeline,
    reduceMotion: Boolean,
) {
    val density = LocalDensity.current
    val emblemRisePx = with(density) { (if (reduceMotion) 0.dp else 10.dp).toPx() }
    val gameRisePx = with(density) { (if (reduceMotion) 0.dp else 8.dp).toPx() }
    val emblemScale = if (reduceMotion) 1f else 0.92f + 0.08f * timeline.emblemProgress

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 680.dp)
            .padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        GameSplashBrandEmblem(
            systemBadge = target.systemBadge,
            auraColor = auraColor,
            alpha = timeline.emblemProgress,
            scale = emblemScale,
            translationYPx = (1f - timeline.emblemProgress) * emblemRisePx,
        )
        Spacer(modifier = Modifier.height(54.dp))
        GameSplashTitleStrip(
            title = target.title,
            artworkBitmap = artworkBitmap,
            isCoverArt = isCoverArt,
            alpha = timeline.gameProgress,
            translationYPx = (1f - timeline.gameProgress) * gameRisePx,
        )
    }
}

@Composable
private fun GameSplashBrandEmblem(
    systemBadge: String,
    auraColor: Color,
    alpha: Float,
    scale: Float,
    translationYPx: Float,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.graphicsLayer {
            this.alpha = alpha
            scaleX = scale
            scaleY = scale
            translationY = translationYPx
        },
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .velaCardHalo(focused = true, cornerRadius = 32.dp)
                .clip(CircleShape)
                .background(auraColor.copy(alpha = 0.22f)),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.size(36.dp)) { drawVelaSail(Color.White) }
        }
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = stringResource(R.string.app_name).uppercase(),
            color = Color.White,
            style = VelaTheme.typography.titleLarge.copy(
                fontSize = 28.sp,
                letterSpacing = 7.sp,
                fontWeight = FontWeight.SemiBold,
            ),
        )
        Spacer(modifier = Modifier.height(10.dp))
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(auraColor.copy(alpha = 0.24f))
                .padding(horizontal = 14.dp, vertical = 4.dp),
        ) {
            Text(
                text = systemBadge,
                color = Color.White.copy(alpha = 0.95f),
                style = VelaTheme.typography.label.copy(letterSpacing = 1.6.sp),
            )
        }
    }
}

@Composable
private fun GameSplashTitleStrip(
    title: String,
    artworkBitmap: ImageBitmap?,
    isCoverArt: Boolean,
    alpha: Float,
    translationYPx: Float,
) {
    Row(
        modifier = Modifier.graphicsLayer {
            this.alpha = alpha
            translationY = translationYPx
        },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (artworkBitmap != null) {
            Image(
                bitmap = artworkBitmap,
                contentDescription = stringResource(R.string.home_app_icon_cd, title),
                contentScale = if (isCoverArt) ContentScale.Crop else ContentScale.Fit,
                modifier = Modifier
                    .size(50.dp)
                    .velaCardHalo(focused = true, cornerRadius = 12.dp)
                    .clip(RoundedCornerShape(12.dp)),
            )
        }
        Text(
            text = title,
            color = Color.White.copy(alpha = 0.92f),
            style = VelaTheme.typography.titleMedium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private fun computeSplashTimeline(
    elapsedSec: Float,
    exitStartedAt: Float?,
    exitLenSec: Float,
    reduceMotion: Boolean,
    waitingForContent: Boolean,
): SplashTimeline {
    val easeOut: (Float) -> Float = { t -> VelaMotionTokens.EaseOut.transform(t.coerceIn(0f, 1f)) }
    val enterAlpha = easeOut(elapsedSec / if (reduceMotion) 0.16f else 0.18f)
    val exitProgress = if (exitStartedAt != null) {
        easeOut((elapsedSec - exitStartedAt) / exitLenSec)
    } else {
        0f
    }
    val stageAlpha = (enterAlpha * (1f - exitProgress)).coerceIn(0f, 1f)
    val ribbonProgress = if (reduceMotion) enterAlpha else easeOut((elapsedSec - 0.04f) / 0.36f)
    val shimmerProgress = ((elapsedSec - 0.28f) / 0.62f).coerceIn(0f, 1f)
    val emblemProgress = if (reduceMotion) enterAlpha else easeOut((elapsedSec - 0.10f) / 0.44f)
    val gameProgress = if (reduceMotion) enterAlpha else easeOut((elapsedSec - 0.28f) / 0.38f)
    val loadingPulse = if (waitingForContent && !reduceMotion && elapsedSec > 0.70f) {
        0.74f + 0.26f * sin((elapsedSec - 0.70f) * 3.6f)
    } else {
        1f
    }
    return SplashTimeline(
        stageAlpha = stageAlpha,
        exitProgress = exitProgress,
        ribbonProgress = ribbonProgress,
        shimmerProgress = shimmerProgress,
        emblemProgress = emblemProgress,
        gameProgress = gameProgress,
        loadingPulse = loadingPulse,
    )
}

private fun signatureAuraColor(systemId: EmulatedSystemId?, fallbackAccent: Color): Color = when (systemId) {
    EmulatedSystemId.PS1 -> Color(0xFF5E9BFF)
    EmulatedSystemId.N64 -> Color(0xFF34D0A1)
    EmulatedSystemId.GBA -> Color(0xFF8F7AFF)
    EmulatedSystemId.PSP -> Color(0xFF2AC3FF)
    EmulatedSystemId.SNES -> Color(0xFFB388FF)
    null -> fallbackAccent
}

private const val DEFAULT_MIN_DURATION_SEC = 1.25f
private const val REDUCE_MIN_DURATION_SEC = 0.40f
private const val NORMAL_EXIT_SEC = 0.26f
private const val REDUCE_EXIT_SEC = 0.16f
private const val SOUND_TRIGGER_SEC = 0.08f
private const val SKIP_GUARD_SEC = 0.35f
private val OBSIDIAN_CENTER = Color(0xFF070B16)
private val OBSIDIAN_EDGE = Color(0xFF020307)
