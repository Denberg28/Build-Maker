package com.denberg28.buildmaker.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.denberg28.buildmaker.model.BuildProject
import com.denberg28.buildmaker.ui.state.BuildMakerUiState
import com.denberg28.buildmaker.ui.state.BuildMakerViewModel
import com.denberg28.buildmaker.ui.state.WorkspaceTab

// UI — Active project workspace coordinating Data, Capture, Schematic, Hardware, and Export tabs
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProjectWorkspaceScreen(
    project: BuildProject,
    state: BuildMakerUiState,
    viewModel: BuildMakerViewModel,
    onNavigateBack: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = project.title,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${project.sku.ifBlank { "Draft" }} • ${project.revision} • ${project.status.displayName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to projects")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            ScrollableTabRow(
                selectedTabIndex = state.activeTab.ordinal,
                edgePadding = 8.dp
            ) {
                WorkspaceTab.entries.forEach { tab ->
                    Tab(
                        selected = state.activeTab == tab,
                        onClick = { viewModel.selectTab(tab) },
                        text = { Text(tab.label) }
                    )
                }
            }

            when (state.activeTab) {
                WorkspaceTab.OVERVIEW -> OverviewTab(project = project, viewModel = viewModel)
                WorkspaceTab.MEDIA -> MediaCaptureTab(project = project, viewModel = viewModel)
                WorkspaceTab.SCHEMATIC -> SchematicTab(project = project, viewModel = viewModel)
                WorkspaceTab.HARDWARE -> HardwareTab(project = project, state = state, viewModel = viewModel)
                WorkspaceTab.EXPORT -> ExportTab(project = project, state = state, viewModel = viewModel)
            }
        }
    }
}
