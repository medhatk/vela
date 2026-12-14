package org.medhatk.vela

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import org.medhatk.vela.core.input.VelaAction
import org.medhatk.vela.core.input.VelaTab
import org.medhatk.vela.domain.AppMetadata
import org.medhatk.vela.domain.HomeRowCard
import org.medhatk.vela.domain.LaunchItem
import org.medhatk.vela.domain.MediaSection
import org.medhatk.vela.ui.home.CategoryIntent
import org.medhatk.vela.ui.home.HomeCallbacks
import org.medhatk.vela.ui.home.HomeViewModel
import org.medhatk.vela.ui.library.CategoryPickerCallbacks
import org.medhatk.vela.ui.media.MediaArtCallbacks
import org.medhatk.vela.ui.media.MediaHubIntent
import org.medhatk.vela.ui.media.MediaHubViewModel
import org.medhatk.vela.ui.search.SearchCallbacks

private const val ICON_SIZE_PX = 144
private const val MAX_BG_DIMENSION_PX = 1280

internal fun createHomeCallbacks(
    context: Context,
    velaApp: VelaApplication,
    homeViewModel: HomeViewModel,
    mediaHubViewModel: MediaHubViewModel,
): HomeCallbacks {
    val loadIcon: (LaunchItem) -> ImageBitmap? = { item ->
        velaApp.iconProvider.loadIcon(item)
            ?.toBitmap(width = ICON_SIZE_PX, height = ICON_SIZE_PX)
            ?.asImageBitmap()
    }
    return HomeCallbacks(
        loadIcon = loadIcon,
        loadAccent = velaApp.accentExtractor::extractAccent,
        loadBackgroundBitmap = { uri -> decodeSampledBackdrop(context, uri) },
        onSelectTab = homeViewModel::selectTab,
        onSelectIndex = homeViewModel::selectIndex,
        onActivateCard = homeViewModel::activateCard,
        onOpenOptions = { homeViewModel.onAction(VelaAction.Options) },
        onSelectOption = homeViewModel::executeOption,
        onDismissOptions = { homeViewModel.onAction(VelaAction.Back) },
        onExitMoveMode = { homeViewModel.onAction(VelaAction.Back) },
        onSelectTheme = homeViewModel::selectTheme,
        onToggleThemeStrip = { homeViewModel.onAction(VelaAction.QuickSettings) },
        onDismissError = homeViewModel::clearLaunchError,
        onOpenCategories = { homeViewModel.onAction(VelaAction.Categories) },
        onToggleLibrarySort = { homeViewModel.onCategoryIntent(CategoryIntent.ToggleLibrarySort) },
        onOpenSearch = { homeViewModel.onAction(VelaAction.Search) },
        categoryPicker = CategoryPickerCallbacks(
            onSelectCategory = { homeViewModel.onCategoryIntent(CategoryIntent.Select(it)) },
            onCreateCategory = { homeViewModel.onCategoryIntent(CategoryIntent.Create(it)) },
            onRenameCategory = { id, name -> homeViewModel.onCategoryIntent(CategoryIntent.Rename(id, name)) },
            onDeleteCategory = { homeViewModel.onCategoryIntent(CategoryIntent.Delete(it)) },
            onPickBackground = { homeViewModel.onCategoryIntent(CategoryIntent.RequestPickBackground(it)) },
            onDismiss = { homeViewModel.onAction(VelaAction.Back) },
        ),
        onToggleAssignCategory = { homeViewModel.onCategoryIntent(CategoryIntent.ToggleAssign(it)) },
        onCreateAndAssignCategory = { homeViewModel.onCategoryIntent(CategoryIntent.CreateAndAssign(it)) },
        onDismissCategoryAssign = { homeViewModel.onAction(VelaAction.Back) },
        search = SearchCallbacks(
            loadIcon = loadIcon,
            onQueryChange = homeViewModel::onSearchQueryChange,
            onLaunch = { item ->
                homeViewModel.activateCard(
                    HomeRowCard.AppCard(item, AppMetadata(item.key), item.isSystemGame),
                )
            },
            onClose = { homeViewModel.onAction(VelaAction.Back) },
        ),
        mediaArt = MediaArtCallbacks(
            loadTrackArt = velaApp.mediaArtworkLoader::loadTrackArt,
            loadPictureThumb = velaApp.mediaArtworkLoader::loadPictureThumbnail,
            loadFullPicture = velaApp.mediaArtworkLoader::loadFullPicture,
            loadVideoThumb = velaApp.mediaArtworkLoader::loadVideoThumbnail,
        ),
        onMediaIntent = mediaHubViewModel::onIntent,
        onClickNowPlaying = {
            homeViewModel.selectTab(VelaTab.MEDIA)
            mediaHubViewModel.onIntent(MediaHubIntent.SelectSection(MediaSection.MUSIC))
        },
    )
}

private fun decodeSampledBackdrop(context: Context, uriString: String): ImageBitmap? = runCatching {
    val uri = Uri.parse(uriString)
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
    val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
    val sample = (maxDim / MAX_BG_DIMENSION_PX).coerceAtLeast(1)
    val opts = BitmapFactory.Options().apply { inSampleSize = sample }
    context.contentResolver.openInputStream(uri)?.use { stream ->
        BitmapFactory.decodeStream(stream, null, opts)?.asImageBitmap()
    }
}.getOrNull()
