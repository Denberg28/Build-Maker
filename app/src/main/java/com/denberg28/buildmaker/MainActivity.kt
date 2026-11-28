package com.denberg28.buildmaker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.denberg28.buildmaker.ui.screens.GamePlayScreen
import com.denberg28.buildmaker.ui.screens.TitleAndCharacterScreen
import com.denberg28.buildmaker.ui.state.ActiveModal
import com.denberg28.buildmaker.ui.state.GameViewModel
import com.denberg28.buildmaker.ui.theme.GothicColors
import com.denberg28.buildmaker.ui.theme.GothicSanctuaryTheme

// Entry — Fullscreen landscape single-activity Compose host with lifecycle-safe auto-save and audio pause
class MainActivity : ComponentActivity() {

    private val viewModel: GameViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableImmersiveFullscreen()
        setContent {
            GothicSanctuaryTheme {
                AshenSanctuaryRoot(viewModel = viewModel)
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) enableImmersiveFullscreen()
    }

    override fun onPause() {
        super.onPause()
        viewModel.onHostPause()
    }

    override fun onResume() {
        super.onResume()
        enableImmersiveFullscreen()
        viewModel.onHostResume()
    }

    private fun enableImmersiveFullscreen() {
        runCatching {
            WindowCompat.setDecorFitsSystemWindows(window, false)
            val controller = WindowInsetsControllerCompat(window, window.decorView)
            controller.hide(WindowInsetsCompat.Type.systemBars())
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
    }
}

@Composable
private fun AshenSanctuaryRoot(viewModel: GameViewModel) {
    val state by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.toastMessage) {
        val msg = state.toastMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.dismissToast()
        }
    }

    BackHandler(enabled = state.activeModal != ActiveModal.NONE || state.activeHeroId != null) {
        if (state.activeModal != ActiveModal.NONE) {
            viewModel.closeModal()
        } else {
            viewModel.exitToTitleScreen()
        }
    }

    Scaffold(
        containerColor = GothicColors.ObsidianBg,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            val snap = state.snapshot
            if (state.activeHeroId == null || snap == null) {
                TitleAndCharacterScreen(
                    account = state.account,
                    exportedJsonPreview = state.exportedJsonPreview,
                    onCreateHero = viewModel::createHero,
                    onSelectHero = viewModel::enterGameWithHero,
                    onDeleteHero = viewModel::deleteHero,
                    onExportHero = viewModel::exportHeroBuildJson,
                    onImportHeroJson = viewModel::importHeroBuildJson,
                    onDismissExport = viewModel::dismissExportPreview
                )
            } else {
                GamePlayScreen(
                    state = state,
                    snapshot = snap,
                    viewModel = viewModel
                )
            }
        }
    }
}
