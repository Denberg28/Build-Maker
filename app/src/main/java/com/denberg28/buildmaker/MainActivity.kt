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
import com.denberg28.buildmaker.ui.screens.ProjectListScreen
import com.denberg28.buildmaker.ui.screens.ProjectWorkspaceScreen
import com.denberg28.buildmaker.ui.state.BuildMakerViewModel
import com.denberg28.buildmaker.ui.theme.BuildMakerTheme

// Entry — Single-activity Compose host with lifecycle-safe sensor pause
class MainActivity : ComponentActivity() {

    private val viewModel: BuildMakerViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            BuildMakerTheme {
                BuildMakerRoot(viewModel = viewModel)
            }
        }
    }

    override fun onPause() {
        super.onPause()
        // Hardware — Always unregister SensorManager listeners when backgrounded
        viewModel.stopAndroidSensors()
    }
}

@Composable
private fun BuildMakerRoot(viewModel: BuildMakerViewModel) {
    val state by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.statusMessage) {
        val msg = state.statusMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.dismissStatus()
        }
    }

    val activeProject = state.activeProject
    if (activeProject != null) {
        BackHandler {
            viewModel.selectProject(null)
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (activeProject == null) {
                ProjectListScreen(
                    state = state,
                    onSearchChange = viewModel::updateSearchQuery,
                    onSelectProject = viewModel::selectProject,
                    onCreateProject = viewModel::createProject,
                    onLoadSample = viewModel::loadSampleProject,
                    onCloneProject = viewModel::cloneProject,
                    onImportJson = viewModel::importProjectJsonUri,
                    onDeleteProject = viewModel::deleteProject
                )
            } else {
                ProjectWorkspaceScreen(
                    project = activeProject,
                    state = state,
                    viewModel = viewModel,
                    onNavigateBack = { viewModel.selectProject(null) }
                )
            }
        }
    }
}
