package org.medhatk.vela

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.medhatk.vela.ui.home.HomeScreen
import org.medhatk.vela.ui.home.HomeViewModel

class MainActivity : ComponentActivity() {

    private lateinit var homeViewModel: HomeViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )

        val velaApp = application as VelaApplication
        homeViewModel = ViewModelProvider(
            this,
            HomeViewModel.factory(velaApp.appRepository),
        )[HomeViewModel::class.java]

        setContent {
            val uiState by homeViewModel.uiState.collectAsStateWithLifecycle()

            // A launcher root must absorb system Back so it never finishes to an empty stack.
            BackHandler(enabled = true) {}

            HomeScreen(
                uiState = uiState,
                loadIcon = { item ->
                    velaApp.iconProvider.loadIcon(item)
                        ?.toBitmap(width = ICON_SIZE_PX, height = ICON_SIZE_PX)
                        ?.asImageBitmap()
                },
                onLaunch = homeViewModel::launchApp,
                onDismissError = homeViewModel::clearLaunchError,
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.hasCategory(Intent.CATEGORY_HOME)) {
            homeViewModel.onHomePressed()
        }
    }

    private companion object {
        const val ICON_SIZE_PX = 96
    }
}
