package org.medhatk.vela.ui.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.medhatk.vela.R
import org.medhatk.vela.core.AppIdentity
import org.medhatk.vela.domain.LaunchItem

private val VelaBackground = Color(0xFF090D13)
private val VelaSurface = Color(0xFF141B26)
private val VelaAccent = Color(0xFF255496)
private val VelaTextPrimary = Color(0xFFF2F2F6)
private val VelaTextSecondary = Color(0xFFA5A8B2)

@Composable
fun HomeScreen(
    uiState: HomeUiState,
    loadIcon: (LaunchItem) -> ImageBitmap?,
    onLaunch: (LaunchItem) -> Unit,
    onDismissError: () -> Unit,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val listState = rememberLazyListState()
    val failedLabel = uiState.failedLaunchLabel
    val launchFailedText = failedLabel?.let { stringResource(R.string.home_launch_failed, it) }

    LaunchedEffect(uiState.homeResetCount) {
        if (uiState.homeResetCount > 0L) {
            listState.scrollToItem(0)
        }
    }

    LaunchedEffect(launchFailedText) {
        if (launchFailedText != null) {
            snackbarHostState.showSnackbar(launchFailedText)
            onDismissError()
        }
    }

    Scaffold(
        containerColor = VelaBackground,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .windowInsetsPadding(WindowInsets.safeDrawing),
        ) {
            HomeHeader(appCount = uiState.apps.size)
            HomeBody(
                uiState = uiState,
                listState = listState,
                loadIcon = loadIcon,
                onLaunch = onLaunch,
            )
        }
    }
}

@Composable
private fun HomeHeader(appCount: Int) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = AppIdentity.DISPLAY_NAME,
            color = VelaTextPrimary,
            fontSize = 22.sp,
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            text = stringResource(R.string.home_apps_count, appCount),
            color = VelaTextSecondary,
            fontSize = 14.sp,
        )
    }
}

@Composable
private fun HomeBody(
    uiState: HomeUiState,
    listState: LazyListState,
    loadIcon: (LaunchItem) -> ImageBitmap?,
    onLaunch: (LaunchItem) -> Unit,
) {
    when {
        uiState.isLoading -> CenteredStatus {
            CircularProgressIndicator(color = VelaAccent)
            Text(
                text = stringResource(R.string.home_loading),
                color = VelaTextSecondary,
                modifier = Modifier.padding(top = 12.dp),
            )
        }

        uiState.apps.isEmpty() -> CenteredStatus {
            Text(
                text = stringResource(R.string.home_empty),
                color = VelaTextSecondary,
            )
        }

        else -> LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(items = uiState.apps, key = { it.key }) { item ->
                AppListRow(
                    item = item,
                    loadIcon = loadIcon,
                    onClick = { onLaunch(item) },
                )
            }
        }
    }
}

@Composable
private fun CenteredStatus(content: @Composable () -> Unit) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            content()
        }
    }
}

@Composable
private fun AppListRow(
    item: LaunchItem,
    loadIcon: (LaunchItem) -> ImageBitmap?,
    onClick: () -> Unit,
) {
    val iconBitmap by produceState<ImageBitmap?>(initialValue = null, key1 = item.key) {
        value = withContext(Dispatchers.IO) {
            loadIcon(item)
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(VelaSurface)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppRowIcon(label = item.label, bitmap = iconBitmap)
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.label,
                color = VelaTextPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = item.packageName,
                color = VelaTextSecondary,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        AppRowBadges(item = item)
    }
}

@Composable
private fun AppRowIcon(
    label: String,
    bitmap: ImageBitmap?,
) {
    val shape = RoundedCornerShape(10.dp)
    if (bitmap != null) {
        Image(
            bitmap = bitmap,
            contentDescription = stringResource(R.string.home_app_icon_cd, label),
            modifier = Modifier
                .size(44.dp)
                .clip(shape),
        )
    } else {
        val initial = label.firstOrNull()?.uppercaseChar()?.toString().orEmpty()
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(shape)
                .background(VelaAccent),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = initial,
                color = VelaTextPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
private fun AppRowBadges(item: LaunchItem) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        if (item.isSystemGame) {
            BadgePill(text = stringResource(R.string.home_badge_game))
        }
        if (item.isWorkProfile) {
            BadgePill(text = stringResource(R.string.home_badge_work))
        }
    }
}

@Composable
private fun BadgePill(text: String) {
    Text(
        text = text,
        color = VelaTextPrimary,
        fontSize = 10.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(VelaAccent)
            .padding(horizontal = 6.dp, vertical = 2.dp),
    )
}
