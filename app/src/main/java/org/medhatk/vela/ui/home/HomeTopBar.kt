package org.medhatk.vela.ui.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.medhatk.vela.R
import org.medhatk.vela.core.input.ControllerClassifier
import org.medhatk.vela.core.input.VelaTab
import org.medhatk.vela.core.theme.VelaMotionTokens
import org.medhatk.vela.core.theme.VelaTheme
import org.medhatk.vela.core.ui.ControllerPillCap
import org.medhatk.vela.core.ui.LocalVelaController
import org.medhatk.vela.core.ui.VelaActionGlyph
import org.medhatk.vela.core.ui.VelaIconPillButton
import org.medhatk.vela.core.ui.velaPressScale
import org.medhatk.vela.data.SystemStatusSnapshot
import org.medhatk.vela.domain.BatteryDisplayMode
import org.medhatk.vela.domain.NowPlayingState

private val WIDE_TOPBAR_BREAKPOINT = 640.dp

@Suppress("LongParameterList")
@Composable
internal fun HomeTopBar(
    activeTab: VelaTab,
    activeCategoryName: String?,
    status: SystemStatusSnapshot,
    batteryMode: BatteryDisplayMode,
    nowPlaying: NowPlayingState,
    onSelectTab: (VelaTab) -> Unit,
    onClickNowPlaying: () -> Unit,
    onOpenControlCenter: () -> Unit,
    onOpenSearch: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    compact: Boolean = false,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .padding(
                horizontal = if (compact) 14.dp else 20.dp,
                vertical = if (compact) 6.dp else 12.dp,
            ),
    ) {
        val isWide = maxWidth >= WIDE_TOPBAR_BREAKPOINT
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp),
        ) {
            TopBarTabsStrip(
                activeTab = activeTab,
                activeCategoryName = activeCategoryName,
                isWide = isWide,
                compact = compact,
                onSelectTab = onSelectTab,
                modifier = Modifier.weight(1f),
            )
            if (activeTab != VelaTab.MEDIA && nowPlaying.currentTrack != null) {
                NowPlayingTopPill(
                    title = nowPlaying.currentTrack.title,
                    isPlaying = nowPlaying.isPlaying,
                    isWide = isWide,
                    compact = compact,
                    onClick = onClickNowPlaying,
                )
            }
            VelaIconPillButton(
                glyph = VelaActionGlyph.SEARCH,
                contentDesc = stringResource(R.string.home_hint_search),
                onClick = onOpenSearch,
                compact = compact,
            )
            if (isWide) {
                VelaIconPillButton(
                    glyph = VelaActionGlyph.SETTINGS,
                    contentDesc = stringResource(R.string.settings_title),
                    onClick = onOpenSettings,
                    compact = compact,
                )
            }
            ControlCenterTopButton(onClick = onOpenControlCenter, compact = compact)
            SystemStatusCluster(
                status = status,
                batteryMode = batteryMode,
                compact = compact,
                onClick = onOpenControlCenter,
            )
        }
    }
}

@Composable
private fun TopBarTabsStrip(
    activeTab: VelaTab,
    activeCategoryName: String?,
    isWide: Boolean,
    compact: Boolean,
    onSelectTab: (VelaTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tabs = VelaTab.entries
    val listState = rememberLazyListState()
    val reduceMotion = VelaTheme.reduceMotion
    val controller = LocalVelaController.current.controller
    val (leftShoulder, rightShoulder) = ControllerClassifier.shoulderLabels(controller.family)
    LaunchedEffect(activeTab) {
        val idx = tabs.indexOf(activeTab)
        if (idx >= 0) {
            if (reduceMotion) listState.scrollToItem(idx) else listState.animateScrollToItem(idx)
        }
    }
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (controller.isConnected) ControllerPillCap(label = leftShoulder)
        LazyRow(
            state = listState,
            modifier = Modifier.weight(1f, fill = false),
            horizontalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            items(items = tabs, key = { it.storageKey }) { tab ->
                val isSelected = tab == activeTab
                val suffix = if (isSelected && (tab == VelaTab.GAMES || tab == VelaTab.LIBRARY)) {
                    activeCategoryName
                } else {
                    null
                }
                TopBarTabPill(
                    tab = tab,
                    categorySuffix = suffix,
                    selected = isSelected,
                    alwaysShowLabel = isWide,
                    compact = compact,
                    onClick = { onSelectTab(tab) },
                )
            }
        }
        if (controller.isConnected) ControllerPillCap(label = rightShoulder)
    }
}

@Composable
private fun ControlCenterTopButton(onClick: () -> Unit, compact: Boolean = false) {
    val theme = VelaTheme.spec
    val shape = RoundedCornerShape(if (compact) 12.dp else 16.dp)
    val strokeColor = theme.ink.textPrimary
    val cd = stringResource(R.string.control_center_cd)
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .defaultMinSize(minWidth = if (compact) 36.dp else 48.dp, minHeight = if (compact) 34.dp else 46.dp)
            .velaPressScale(interaction)
            .semantics {
                contentDescription = cd
                role = Role.Button
            }
            .clip(shape)
            .background(theme.surface.panel.copy(alpha = 0.65f))
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(
                horizontal = if (compact) 9.dp else 13.dp,
                vertical = if (compact) 6.dp else 10.dp,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Rounded.Tune,
            contentDescription = null,
            tint = strokeColor,
            modifier = Modifier.size(if (compact) 17.dp else 21.dp),
        )
    }
}

@Composable
private fun NowPlayingTopPill(
    title: String,
    isPlaying: Boolean,
    isWide: Boolean,
    compact: Boolean = false,
    onClick: () -> Unit,
) {
    val theme = VelaTheme.spec
    val shape = RoundedCornerShape(if (compact) 14.dp else 18.dp)
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .defaultMinSize(minHeight = if (compact) 34.dp else 44.dp)
            .widthIn(max = if (isWide) 220.dp else 150.dp)
            .velaPressScale(interaction)
            .clip(shape)
            .background(theme.surface.panel.copy(alpha = 0.68f))
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(
                horizontal = if (compact) 10.dp else 12.dp,
                vertical = if (compact) 6.dp else 8.dp,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp),
    ) {
        Box(
            modifier = Modifier
                .size(if (compact) 7.dp else 8.dp)
                .clip(CircleShape)
                .background(if (isPlaying) theme.ink.ok else theme.ink.textSecondary),
        )
        Text(
            text = title,
            color = theme.ink.textPrimary,
            style = VelaTheme.typography.label,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private data class TabPillMetrics(
    val shape: RoundedCornerShape,
    val minW: androidx.compose.ui.unit.Dp,
    val minH: androidx.compose.ui.unit.Dp,
    val hPad: androidx.compose.ui.unit.Dp,
    val vPad: androidx.compose.ui.unit.Dp,
    val gap: androidx.compose.ui.unit.Dp,
    val iconSize: androidx.compose.ui.unit.Dp,
) {
    companion object {
        fun forState(compact: Boolean, showLabel: Boolean): TabPillMetrics = if (compact) {
            TabPillMetrics(
                shape = RoundedCornerShape(17.dp),
                minW = 38.dp,
                minH = 34.dp,
                hPad = if (showLabel) 12.dp else 10.dp,
                vPad = 6.dp,
                gap = 6.dp,
                iconSize = 15.dp,
            )
        } else {
            TabPillMetrics(
                shape = RoundedCornerShape(22.dp),
                minW = 48.dp,
                minH = 46.dp,
                hPad = if (showLabel) 16.dp else 13.dp,
                vPad = 10.dp,
                gap = 8.dp,
                iconSize = 18.dp,
            )
        }
    }
}

@Composable
private fun TopBarTabPill(
    tab: VelaTab,
    categorySuffix: String?,
    selected: Boolean,
    alwaysShowLabel: Boolean,
    compact: Boolean = false,
    onClick: () -> Unit,
) {
    val theme = VelaTheme.spec
    val duration = VelaMotionTokens.durationMillis(VelaMotionTokens.TAB_SWITCH_DURATION_MS, VelaTheme.reduceMotion)
    val selectedTint = theme.ink.accent.copy(alpha = if (theme.isDark) 0.26f else 0.20f)
    val idleTint = theme.ink.accent.copy(alpha = if (theme.isDark) 0.07f else 0.06f)
    val bg by animateColorAsState(
        targetValue = if (selected) selectedTint else idleTint,
        animationSpec = tween(durationMillis = duration, easing = VelaMotionTokens.EaseDrawer),
        label = "tabBg",
    )
    val fg by animateColorAsState(
        targetValue = if (selected) theme.ink.textPrimary else theme.ink.textPrimary.copy(alpha = 0.76f),
        animationSpec = tween(durationMillis = duration, easing = VelaMotionTokens.EaseDrawer),
        label = "tabFg",
    )
    val baseLabel = tabLabel(tab)
    val displayText = if (categorySuffix != null) "$baseLabel · $categorySuffix" else baseLabel
    val interaction = remember { MutableInteractionSource() }
    val showLabel = selected || alwaysShowLabel
    val m = TabPillMetrics.forState(compact, showLabel)

    Row(
        modifier = Modifier
            .defaultMinSize(minWidth = m.minW, minHeight = m.minH)
            .velaPressScale(interaction)
            .semantics(mergeDescendants = true) {
                contentDescription = displayText
                this.selected = selected
                role = Role.Tab
            }
            .clip(m.shape)
            .background(bg)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = m.hPad, vertical = m.vPad),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(m.gap),
    ) {
        TopBarTabIcon(tab = tab, tint = fg, size = m.iconSize)
        AnimatedVisibility(visible = showLabel) {
            Text(
                text = displayText,
                color = fg,
                style = VelaTheme.typography.label,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun SystemStatusCluster(
    status: SystemStatusSnapshot,
    batteryMode: BatteryDisplayMode,
    compact: Boolean = false,
    onClick: () -> Unit,
) {
    val theme = VelaTheme.spec
    val shape = RoundedCornerShape(if (compact) 12.dp else 16.dp)
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .defaultMinSize(minHeight = if (compact) 34.dp else 46.dp)
            .velaPressScale(interaction)
            .clip(shape)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = if (compact) 6.dp else 8.dp, vertical = if (compact) 4.dp else 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp),
    ) {
        if (batteryMode == BatteryDisplayMode.PERCENT && status.batteryPercent >= 0) {
            Text(
                text = "${status.batteryPercent}%",
                color = theme.ink.textSecondary,
                style = VelaTheme.typography.label.copy(fontFeatureSettings = "tnum"),
            )
        }
        BatteryIndicator(percent = status.batteryPercent, charging = status.isCharging)
        if (status.clockText.isNotEmpty()) {
            Spacer(modifier = Modifier.width(2.dp))
            Text(
                text = status.clockText,
                color = theme.ink.textPrimary,
                style = VelaTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
            )
        }
    }
}

@Composable
private fun BatteryIndicator(percent: Int, charging: Boolean) {
    val theme = VelaTheme.spec
    val animateCharge = charging && !VelaTheme.reduceMotion
    val sweep = rememberChargeSweep(animateCharge)
    val fg = theme.ink.textPrimary
    val lowColor = theme.ink.danger
    val boltColor = theme.ink.ok

    Canvas(modifier = Modifier.size(width = 30.dp, height = 14.dp)) {
        val bodyLeft = if (charging) 8.dp.toPx() else 2.dp.toPx()
        val bodyW = 20.dp.toPx()
        val bodyH = 10.dp.toPx()
        val bodyTop = (size.height - bodyH) * 0.5f

        if (charging) drawChargingBolt(bodyTop, bodyH, boltColor)
        drawRoundRect(
            color = fg.copy(alpha = 0.85f),
            topLeft = Offset(bodyLeft, bodyTop),
            size = Size(bodyW, bodyH),
            cornerRadius = CornerRadius(2.5.dp.toPx()),
            style = Stroke(width = 1.4.dp.toPx()),
        )
        drawRect(
            color = fg.copy(alpha = 0.85f),
            topLeft = Offset(bodyLeft + bodyW, bodyTop + bodyH * 0.3f),
            size = Size(2.dp.toPx(), bodyH * 0.4f),
        )
        if (percent >= 0) {
            drawBatteryFill(
                left = bodyLeft,
                top = bodyTop,
                bodySize = Size(bodyW, bodyH),
                state = BatteryFillVisual(percent, charging, animateCharge, sweep, fg, lowColor, boltColor),
            )
        }
    }
}

private data class BatteryFillVisual(
    val percent: Int,
    val charging: Boolean,
    val animateCharge: Boolean,
    val sweep: Float,
    val fg: Color,
    val lowColor: Color,
    val boltColor: Color,
)

@Composable
private fun rememberChargeSweep(enabled: Boolean): Float {
    if (!enabled) return 0f
    val transition = rememberInfiniteTransition(label = "batteryCharge")
    val value by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1_800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "chargeSweep",
    )
    return value
}

private fun DrawScope.drawChargingBolt(top: Float, height: Float, color: Color) {
    val bolt = Path().apply {
        moveTo(4.5.dp.toPx(), top)
        lineTo(1.2.dp.toPx(), top + height * 0.56f)
        lineTo(3.8.dp.toPx(), top + height * 0.56f)
        lineTo(2.4.dp.toPx(), top + height)
        lineTo(6.2.dp.toPx(), top + height * 0.44f)
        lineTo(3.6.dp.toPx(), top + height * 0.44f)
        close()
    }
    drawPath(bolt, color = color)
}

private fun DrawScope.drawBatteryFill(
    left: Float,
    top: Float,
    bodySize: Size,
    state: BatteryFillVisual,
) {
    val pad = 2.4.dp.toPx()
    val maxFill = (bodySize.width - pad * 2f).coerceAtLeast(0f)
    val baseFill = maxFill * (state.percent / 100f)
    val fillHeight = bodySize.height - pad * 2f
    if (state.animateCharge) {
        val sweepFill = baseFill + (maxFill - baseFill) * VelaMotionTokens.smoothstep(state.sweep / 0.8f)
        val fade = 1f - VelaMotionTokens.smoothstep((state.sweep - 0.75f) / 0.25f)
        drawRoundRect(
            color = state.boltColor.copy(alpha = 0.45f * fade),
            topLeft = Offset(left + pad, top + pad),
            size = Size(sweepFill, fillHeight),
            cornerRadius = CornerRadius(1.dp.toPx()),
        )
    }
    val fillCol = if (state.percent <= 15 && !state.charging) state.lowColor else state.fg
    drawRoundRect(
        color = fillCol,
        topLeft = Offset(left + pad, top + pad),
        size = Size(baseFill.coerceAtLeast(1.5.dp.toPx()), fillHeight),
        cornerRadius = CornerRadius(1.dp.toPx()),
    )
}

@Composable
private fun tabLabel(tab: VelaTab): String = when (tab) {
    VelaTab.GAMES -> stringResource(R.string.tab_games)
    is VelaTab.System -> org.medhatk.vela.emulation.EmulatorCoreRegistry.bySystem(tab.systemId).shortBadge
    VelaTab.APPS -> stringResource(R.string.tab_apps)
    VelaTab.LIBRARY -> stringResource(R.string.tab_library)
    VelaTab.MEDIA -> stringResource(R.string.tab_media)
}
