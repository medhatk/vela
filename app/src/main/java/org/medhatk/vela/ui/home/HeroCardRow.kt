package org.medhatk.vela.ui.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.offset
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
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
import org.medhatk.vela.domain.HomeRowCard
import org.medhatk.vela.domain.LaunchItem

private data class HeroViewportMetrics(
    val heroW: Dp,
    val heroH: Dp,
    val smallW: Dp,
    val smallH: Dp,
    val topPadding: Dp,
    val detailsGap: Dp,
)

private fun computeHeroMetrics(maxWidth: Dp, maxHeight: Dp): HeroViewportMetrics {
    val isLandscape = maxWidth > maxHeight
    val heroW = if (isLandscape) {
        (maxWidth * 0.30f).coerceIn(176.dp, 280.dp)
    } else {
        (maxWidth * 0.64f).coerceIn(210.dp, 280.dp)
    }
    val smallW = if (isLandscape) {
        (maxWidth * 0.19f).coerceIn(112.dp, 178.dp)
    } else {
        (maxWidth * 0.42f).coerceIn(136.dp, 180.dp)
    }
    return HeroViewportMetrics(
        heroW = heroW,
        heroH = heroW / CARD_ASPECT,
        smallW = smallW,
        smallH = smallW / CARD_ASPECT,
        topPadding = if (isLandscape) 12.dp else 28.dp,
        detailsGap = if (isLandscape) 18.dp else 24.dp,
    )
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
        val dur = VelaMotionTokens.durationMillis(VelaMotionTokens.TAB_SWITCH_DURATION_MS, reduceMotion)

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
                    .height(metrics.heroH + 20.dp),
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top,
            ) {
                itemsIndexed(items = cards, key = { _, card -> card.cardKey }) { index, card ->
                    AnimatedHeroTileItem(
                        card = card,
                        selected = index == selectedIndex,
                        isMoveMode = isMoveMode,
                        metrics = metrics,
                        dur = dur,
                        callbacks = callbacks,
                        index = index,
                    )
                }
            }

            Spacer(modifier = Modifier.height(metrics.detailsGap))
            cards.getOrNull(selectedIndex)?.let { selected ->
                SelectedCardDetails(card = selected, isMoveMode = isMoveMode)
            }
        }
    }
}

private data class HeroCardLayout(
    val width: Dp,
    val height: Dp,
    val focused: Boolean,
    val lifted: Dp,
)

@Suppress("LongParameterList")
@Composable
private fun AnimatedHeroTileItem(
    card: HomeRowCard,
    selected: Boolean,
    isMoveMode: Boolean,
    metrics: HeroViewportMetrics,
    dur: Int,
    callbacks: HomeCallbacks,
    index: Int,
) {
    val cardW by animateDpAsState(if (selected) metrics.heroW else metrics.smallW, tween(dur), label = "cardW")
    val cardH by animateDpAsState(if (selected) metrics.heroH else metrics.smallH, tween(dur), label = "cardH")
    val liftY by animateDpAsState(if (selected && isMoveMode) (-8).dp else 0.dp, tween(dur), label = "liftY")

    HeroCardTile(
        card = card,
        layout = HeroCardLayout(cardW, cardH, selected, liftY),
        loadIcon = callbacks.loadIcon,
        onTap = { if (selected) callbacks.onActivateCard(card) else callbacks.onSelectIndex(index) },
        onLongPress = {
            callbacks.onSelectIndex(index)
            if (card is HomeRowCard.AppCard) callbacks.onOpenOptions()
        },
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HeroCardTile(
    card: HomeRowCard,
    layout: HeroCardLayout,
    loadIcon: (LaunchItem) -> ImageBitmap?,
    onTap: () -> Unit,
    onLongPress: () -> Unit,
) {
    val theme = VelaTheme.spec
    val shape = RoundedCornerShape(if (layout.focused) 14.dp else 10.dp)
    val ringBorder = if (layout.focused) {
        Modifier.border(2.dp, theme.ink.selectionEdge, shape)
    } else {
        Modifier.border(1.dp, theme.surface.border.copy(alpha = 0.65f), shape)
    }

    val cardCd = when (card) {
        is HomeRowCard.AppCard -> card.item.label
        is HomeRowCard.LibraryShortcutCard -> stringResource(R.string.tab_library)
    }

    Box(
        modifier = Modifier
            .semantics(mergeDescendants = true) {
                contentDescription = cardCd
                selected = layout.focused
                role = Role.Button
            }
            .offset(y = layout.lifted)
            .size(width = layout.width, height = layout.height)
            .shadow(elevation = if (layout.focused) 12.dp else 4.dp, shape = shape, clip = false)
            .clip(shape)
            .background(Brush.linearGradient(listOf(theme.surface.cardPlaceholder, theme.surface.panelDeep)))
            .then(ringBorder)
            .combinedClickable(onClick = onTap, onLongClick = onLongPress),
    ) {
        when (card) {
            is HomeRowCard.AppCard -> AppCardArtwork(card, layout.focused, loadIcon)
            is HomeRowCard.LibraryShortcutCard -> LibraryCardArtwork(card.totalCount, layout.focused)
        }
    }
}

@Composable
private fun AppCardArtwork(
    card: HomeRowCard.AppCard,
    focused: Boolean,
    loadIcon: (LaunchItem) -> ImageBitmap?,
) {
    val theme = VelaTheme.spec
    val iconBitmap by produceState<ImageBitmap?>(initialValue = null, key1 = card.item.key) {
        value = withContext(Dispatchers.IO) { loadIcon(card.item) }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        listOf(theme.ink.accent.copy(alpha = if (focused) 0.24f else 0.10f), Color.Transparent),
                    ),
                ),
        )
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            val iconSize = if (focused) 64.dp else 42.dp
            if (iconBitmap != null) {
                Image(
                    bitmap = iconBitmap!!,
                    contentDescription = stringResource(R.string.home_app_icon_cd, card.item.label),
                    modifier = Modifier
                        .size(iconSize)
                        .clip(RoundedCornerShape(if (focused) 14.dp else 10.dp)),
                )
            } else {
                Text(
                    text = card.item.label.firstOrNull()?.uppercaseChar()?.toString().orEmpty(),
                    color = theme.ink.textPrimary,
                    style = VelaTheme.typography.headline,
                )
            }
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
private fun SelectedCardDetails(card: HomeRowCard, isMoveMode: Boolean) {
    val theme = VelaTheme.spec
    val dur = VelaMotionTokens.durationMillis(VelaMotionTokens.LABEL_REVEAL_DURATION_MS, VelaTheme.reduceMotion)

    AnimatedContent(
        targetState = card,
        transitionSpec = { fadeIn(tween(dur)) togetherWith fadeOut(tween(dur)) },
        label = "selectedTitle",
        modifier = Modifier.padding(horizontal = 20.dp),
    ) { current ->
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val title = when (current) {
                is HomeRowCard.AppCard -> current.item.label
                is HomeRowCard.LibraryShortcutCard -> stringResource(R.string.tab_library)
            }
            Text(
                text = title,
                color = theme.ink.textPrimary,
                style = VelaTheme.typography.headline,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            SelectedCardBadges(card = current, isMoveMode = isMoveMode)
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
                val badgeRes = if (card.isGameEffective) R.string.home_badge_game else R.string.home_badge_app
                MetaBadge(text = stringResource(badgeRes))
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
