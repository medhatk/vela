package org.medhatk.vela.ui.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.medhatk.vela.R
import org.medhatk.vela.core.theme.VelaMotionTokens
import org.medhatk.vela.core.theme.VelaTheme
import org.medhatk.vela.core.ui.VelaActionGlyph
import org.medhatk.vela.core.ui.VelaGlyphBadge
import org.medhatk.vela.core.ui.VelaTouchPill
import org.medhatk.vela.core.ui.velaCardHalo
import org.medhatk.vela.core.ui.velaPressScale
import org.medhatk.vela.domain.HomeRowCard
import org.medhatk.vela.domain.LaunchItem

private data class HeroViewportMetrics(
    val heroW: Dp,
    val heroH: Dp,
    val smallW: Dp,
    val smallH: Dp,
    val topPadding: Dp,
    val detailsGap: Dp,
    val horizontalPad: Dp,
    val cardGap: Dp,
    val rowExtraHeight: Dp,
    val compact: Boolean,
)

private fun computeHeroMetrics(maxWidth: Dp, maxHeight: Dp): HeroViewportMetrics = when {
    maxHeight < 380.dp -> {
        val heroH = (maxHeight * 0.44f).coerceIn(88.dp, 128.dp)
        val smallH = (heroH * 0.72f).coerceAtLeast(66.dp)
        HeroViewportMetrics(
            heroW = heroH * CARD_ASPECT,
            heroH = heroH,
            smallW = smallH * CARD_ASPECT,
            smallH = smallH,
            topPadding = 6.dp,
            detailsGap = 8.dp,
            horizontalPad = 16.dp,
            cardGap = 10.dp,
            rowExtraHeight = 14.dp,
            compact = true,
        )
    }

    maxWidth >= 840.dp -> {
        val heroW = (maxWidth * 0.30f).coerceIn(240.dp, 340.dp)
        val smallW = (maxWidth * 0.19f).coerceIn(156.dp, 216.dp)
        HeroViewportMetrics(
            heroW = heroW,
            heroH = heroW / CARD_ASPECT,
            smallW = smallW,
            smallH = smallW / CARD_ASPECT,
            topPadding = (maxHeight * 0.08f).coerceIn(20.dp, 56.dp),
            detailsGap = 24.dp,
            horizontalPad = 28.dp,
            cardGap = 16.dp,
            rowExtraHeight = 24.dp,
            compact = false,
        )
    }

    maxWidth > maxHeight -> {
        val heroW = (maxWidth * 0.30f).coerceIn(184.dp, 280.dp)
        val smallW = (maxWidth * 0.19f).coerceIn(120.dp, 184.dp)
        HeroViewportMetrics(
            heroW, heroW / CARD_ASPECT, smallW, smallW / CARD_ASPECT,
            14.dp, 18.dp, 20.dp, 12.dp, 24.dp, false,
        )
    }

    else -> {
        val heroW = (maxWidth * 0.68f).coerceIn(220.dp, 300.dp)
        val smallW = (maxWidth * 0.44f).coerceIn(144.dp, 192.dp)
        HeroViewportMetrics(
            heroW, heroW / CARD_ASPECT, smallW, smallW / CARD_ASPECT,
            28.dp, 22.dp, 20.dp, 12.dp, 24.dp, false,
        )
    }
}

@Composable
internal fun HeroCardRow(
    cards: List<HomeRowCard>,
    selectedIndex: Int,
    isMoveMode: Boolean,
    callbacks: HomeCallbacks,
) {
    val listState = rememberLazyListState()
    val reduceMotion = VelaTheme.reduceMotion

    LaunchedEffect(selectedIndex, cards.size) {
        if (cards.isNotEmpty()) {
            val target = selectedIndex.coerceIn(0, cards.lastIndex)
            if (reduceMotion) listState.scrollToItem(target) else listState.animateScrollToItem(target)
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val metrics = computeHeroMetrics(maxWidth, maxHeight)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = metrics.topPadding),
            verticalArrangement = Arrangement.Top,
        ) {
            LazyRow(
                state = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(metrics.heroH + metrics.rowExtraHeight),
                contentPadding = PaddingValues(horizontal = metrics.horizontalPad),
                horizontalArrangement = Arrangement.spacedBy(metrics.cardGap),
                verticalAlignment = Alignment.Top,
            ) {
                itemsIndexed(items = cards, key = { _, card -> card.cardKey }) { index, card ->
                    AnimatedHeroTileItem(
                        card = card,
                        selected = index == selectedIndex,
                        isMoveMode = isMoveMode,
                        metrics = metrics,
                        reduceMotion = reduceMotion,
                        callbacks = callbacks,
                        index = index,
                    )
                }
            }

            Spacer(modifier = Modifier.height(metrics.detailsGap))
            cards.getOrNull(selectedIndex)?.let { selected ->
                SelectedCardDetails(
                    card = selected,
                    isMoveMode = isMoveMode,
                    horizontalPad = metrics.horizontalPad,
                    compact = metrics.compact,
                    callbacks = callbacks,
                )
            }
        }
    }
}

private data class HeroCardLayout(
    val width: Dp,
    val height: Dp,
    val focused: Boolean,
    val liftDp: Float,
)

@Suppress("LongParameterList")
@Composable
private fun AnimatedHeroTileItem(
    card: HomeRowCard,
    selected: Boolean,
    isMoveMode: Boolean,
    metrics: HeroViewportMetrics,
    reduceMotion: Boolean,
    callbacks: HomeCallbacks,
    index: Int,
) {
    val dpSpec = if (reduceMotion) snap() else VelaMotionTokens.dpSpring()
    val liftSpec = if (reduceMotion) snap() else VelaMotionTokens.iosSnappySpring<Float>(stiffness = 580f)
    val cardW by animateDpAsState(if (selected) metrics.heroW else metrics.smallW, dpSpec, label = "cardW")
    val cardH by animateDpAsState(if (selected) metrics.heroH else metrics.smallH, dpSpec, label = "cardH")
    val liftDp by animateFloatAsState(if (selected && isMoveMode) -10f else 0f, liftSpec, label = "liftY")

    HeroCardTile(
        card = card,
        layout = HeroCardLayout(cardW, cardH, selected, liftDp),
        loadIcon = callbacks.loadIcon,
        loadCardArtwork = callbacks.loadCardArtwork,
        onTap = { if (selected) callbacks.onActivateCard(card) else callbacks.onSelectIndex(index) },
        onLongPress = {
            callbacks.onSelectIndex(index)
            if (card is HomeRowCard.AppCard) callbacks.onOpenOptions()
        },
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Suppress("LongParameterList")
@Composable
private fun HeroCardTile(
    card: HomeRowCard,
    layout: HeroCardLayout,
    loadIcon: (LaunchItem) -> ImageBitmap?,
    loadCardArtwork: (String) -> ImageBitmap?,
    onTap: () -> Unit,
    onLongPress: () -> Unit,
) {
    val theme = VelaTheme.spec
    val corner = if (layout.focused) 16.dp else 12.dp
    val shape = RoundedCornerShape(corner)
    val interaction = remember { MutableInteractionSource() }

    val cardCd = when (card) {
        is HomeRowCard.AppCard -> card.item.label
        is HomeRowCard.LibraryShortcutCard -> stringResource(R.string.tab_library)
    }

    Box(
        modifier = Modifier
            .velaPressScale(interaction)
            .graphicsLayer { translationY = layout.liftDp * density }
            .semantics(mergeDescendants = true) {
                contentDescription = cardCd
                selected = layout.focused
                role = Role.Button
            }
            .size(width = layout.width, height = layout.height)
            .velaCardHalo(focused = layout.focused, cornerRadius = corner)
            .shadow(elevation = if (layout.focused) 10.dp else 3.dp, shape = shape, clip = false)
            .clip(shape)
            .background(Brush.linearGradient(listOf(theme.surface.cardPlaceholder, theme.surface.panelDeep)))
            .combinedClickable(
                interactionSource = interaction,
                indication = null,
                onClick = onTap,
                onLongClick = onLongPress,
            ),
    ) {
        when (card) {
            is HomeRowCard.AppCard -> AppCardArtwork(card, layout.focused, loadIcon, loadCardArtwork)
            is HomeRowCard.LibraryShortcutCard -> LibraryCardArtwork(card.totalCount, layout.focused)
        }
    }
}

@Composable
private fun AppCardArtwork(
    card: HomeRowCard.AppCard,
    focused: Boolean,
    loadIcon: (LaunchItem) -> ImageBitmap?,
    loadCardArtwork: (String) -> ImageBitmap?,
) {
    val theme = VelaTheme.spec
    val artworkUri = card.metadata.customArtworkUri ?: card.item.emulatedGame?.coverArtworkUri
    val customBitmap by produceState<ImageBitmap?>(initialValue = null, key1 = artworkUri) {
        value = artworkUri?.let { uri -> withContext(Dispatchers.IO) { loadCardArtwork(uri) } }
    }
    val iconBitmap by produceState<ImageBitmap?>(initialValue = null, key1 = card.item.key) {
        value = withContext(Dispatchers.IO) { loadIcon(card.item) }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        if (customBitmap != null) {
            Image(
                bitmap = customBitmap!!,
                contentDescription = stringResource(R.string.home_app_icon_cd, card.item.label),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color.Black.copy(alpha = if (focused) 0.18f else 0.34f)),
                        ),
                    ),
            )
        } else {
            val systemBadge = card.item.emulatedGame?.let {
                org.medhatk.vela.emulation.EmulatorCoreRegistry.bySystem(it.systemId).shortBadge
            }
            DefaultAppCardIcon(
                label = card.item.label,
                focused = focused,
                iconBitmap = iconBitmap,
                systemBadge = systemBadge,
            )
        }
        if (card.metadata.isPinned) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.65f)),
                contentAlignment = Alignment.Center,
            ) {
                Text(text = "•", color = theme.ink.accent, style = VelaTheme.typography.titleMedium)
            }
        }
    }
}

@Composable
private fun DefaultAppCardIcon(
    label: String,
    focused: Boolean,
    iconBitmap: ImageBitmap?,
    systemBadge: String? = null,
) {
    val theme = VelaTheme.spec
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    listOf(theme.ink.accent.copy(alpha = if (focused) 0.24f else 0.10f), Color.Transparent),
                ),
            ),
        contentAlignment = Alignment.Center,
    ) {
        val iconSize = if (focused) 64.dp else 42.dp
        when {
            iconBitmap != null -> Image(
                bitmap = iconBitmap,
                contentDescription = stringResource(R.string.home_app_icon_cd, label),
                modifier = Modifier
                    .size(iconSize)
                    .clip(RoundedCornerShape(if (focused) 14.dp else 10.dp)),
            )

            systemBadge != null -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                MetaBadge(text = systemBadge)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = label,
                    color = theme.ink.textPrimary,
                    style = if (focused) VelaTheme.typography.titleMedium else VelaTheme.typography.label,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 12.dp),
                )
            }

            else -> Text(
                text = label.firstOrNull()?.uppercaseChar()?.toString().orEmpty(),
                color = theme.ink.textPrimary,
                style = VelaTheme.typography.headline,
            )
        }
    }
}

@Composable
private fun LibraryCardArtwork(totalCount: Int, focused: Boolean) {
    val theme = VelaTheme.spec
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        VelaGlyphBadge(glyph = VelaActionGlyph.VELA_MARK, size = if (focused) 34.dp else 24.dp)
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.tab_library),
            color = theme.ink.textPrimary,
            style = if (focused) VelaTheme.typography.titleMedium else VelaTheme.typography.label,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (focused) {
            Text(
                text = pluralStringResource(R.plurals.home_apps_count, totalCount, totalCount),
                color = theme.ink.textSecondary,
                style = VelaTheme.typography.label,
            )
        }
    }
}

@Composable
private fun SelectedCardDetails(
    card: HomeRowCard,
    isMoveMode: Boolean,
    horizontalPad: Dp,
    compact: Boolean,
    callbacks: HomeCallbacks,
) {
    val theme = VelaTheme.spec
    val dur = VelaMotionTokens.durationMillis(VelaMotionTokens.LABEL_REVEAL_DURATION_MS, VelaTheme.reduceMotion)

    Column(
        modifier = Modifier.padding(horizontal = horizontalPad),
        verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 12.dp),
    ) {
        AnimatedContent(
            targetState = card,
            transitionSpec = {
                fadeIn(tween(dur, easing = VelaMotionTokens.EaseOut)) togetherWith
                    fadeOut(tween(dur, easing = VelaMotionTokens.EaseOut))
            },
            label = "selectedTitle",
        ) { current ->
            Column(verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 8.dp)) {
                val title = when (current) {
                    is HomeRowCard.AppCard -> current.item.label
                    is HomeRowCard.LibraryShortcutCard -> stringResource(R.string.tab_library)
                }
                Text(
                    text = title,
                    color = theme.ink.textPrimary,
                    style = if (compact) VelaTheme.typography.titleLarge else VelaTheme.typography.headline,
                    maxLines = if (compact) 1 else 2,
                    overflow = TextOverflow.Ellipsis,
                )
                SelectedCardBadges(card = current, isMoveMode = isMoveMode)
            }
        }
        SelectedCardQuickActions(card = card, isMoveMode = isMoveMode, compact = compact, callbacks = callbacks)
    }
}

@Composable
private fun SelectedCardQuickActions(
    card: HomeRowCard,
    isMoveMode: Boolean,
    compact: Boolean,
    callbacks: HomeCallbacks,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (isMoveMode) {
            VelaTouchPill(label = "◀", compact = compact, onClick = callbacks.onMoveLeft)
            VelaTouchPill(label = "▶", compact = compact, onClick = callbacks.onMoveRight)
            VelaTouchPill(
                label = stringResource(R.string.home_hint_done),
                glyph = VelaActionGlyph.CONFIRM,
                primary = true,
                compact = compact,
                onClick = callbacks.onExitMoveMode,
            )
        } else {
            val primaryLabel = when (card) {
                is HomeRowCard.AppCard -> stringResource(R.string.home_hint_launch)
                is HomeRowCard.LibraryShortcutCard -> stringResource(R.string.tab_library)
            }
            VelaTouchPill(
                label = primaryLabel,
                glyph = VelaActionGlyph.CONFIRM,
                primary = true,
                compact = compact,
                onClick = { callbacks.onActivateCard(card) },
            )
            if (card is HomeRowCard.AppCard) {
                VelaTouchPill(
                    label = stringResource(R.string.home_hint_options),
                    glyph = VelaActionGlyph.OPTIONS,
                    compact = compact,
                    onClick = callbacks.onOpenOptions,
                )
            }
        }
    }
}

@Composable
private fun SelectedCardBadges(card: HomeRowCard, isMoveMode: Boolean) {
    val theme = VelaTheme.spec
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        when (card) {
            is HomeRowCard.AppCard -> {
                card.item.emulatedGame?.let { emu ->
                    MetaBadge(text = org.medhatk.vela.emulation.EmulatorCoreRegistry.bySystem(emu.systemId).shortBadge)
                } ?: run {
                    val badgeRes = if (card.isGameEffective) R.string.home_badge_game else R.string.home_badge_app
                    MetaBadge(text = stringResource(badgeRes))
                }
                if (card.metadata.isPinned) MetaBadge(text = stringResource(R.string.home_badge_pinned))
                if (card.item.isWorkProfile) MetaBadge(text = stringResource(R.string.home_badge_work))
                if (isMoveMode) {
                    Text(
                        text = stringResource(R.string.home_move_mode_active),
                        color = theme.ink.accent,
                        style = VelaTheme.typography.label,
                    )
                }
            }

            is HomeRowCard.LibraryShortcutCard -> {
                MetaBadge(text = stringResource(R.string.home_badge_lib))
                Text(
                    text = pluralStringResource(R.plurals.home_apps_count, card.totalCount, card.totalCount),
                    color = theme.ink.textSecondary,
                    style = VelaTheme.typography.label,
                )
            }
        }
    }
}

@Composable
private fun MetaBadge(text: String) {
    val theme = VelaTheme.spec
    Text(
        text = text,
        color = theme.ink.pillInk,
        style = VelaTheme.typography.badge,
        modifier = Modifier
            .clip(RoundedCornerShape(5.dp))
            .background(theme.ink.pillFill)
            .padding(horizontal = 7.dp, vertical = 3.dp),
    )
}

private const val CARD_ASPECT = 1.8f
