package com.denberg28.buildmaker.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.denberg28.buildmaker.domain.ReadinessEvaluator
import com.denberg28.buildmaker.model.BuildProject
import com.denberg28.buildmaker.model.ProductCategory
import com.denberg28.buildmaker.ui.components.StatusPill
import com.denberg28.buildmaker.ui.state.BuildMakerUiState
import com.denberg28.buildmaker.ui.theme.BuildMakerColors
import com.denberg28.buildmaker.ui.theme.BuildMakerSpacing
import java.util.Locale

// UI — Home catalog listing local engineering builds with search, JSON restore, revision clone, and sample loader
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProjectListScreen(
    state: BuildMakerUiState,
    onSearchChange: (String) -> Unit,
    onSelectProject: (String) -> Unit,
    onCreateProject: (title: String, sku: String, category: ProductCategory) -> Unit,
    onLoadSample: () -> Unit,
    onCloneProject: (String) -> Unit,
    onImportJson: (Uri) -> Unit,
    onDeleteProject: (String) -> Unit
) {
    var showCreateDialog by remember { mutableStateOf(false) }
    var deleteCandidate by remember { mutableStateOf<BuildProject?>(null) }

    val importJsonLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            onImportJson(uri)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Build Maker", style = MaterialTheme.typography.headlineSmall)
                        Text(
                            "Local Engineering Docs, Schematics & Marketing Packs",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { importJsonLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) }) {
                        Icon(Icons.Default.FileOpen, contentDescription = "Import project JSON")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { showCreateDialog = true }) {
                Icon(Icons.Default.Add, contentDescription = "New Build Project")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(
                    horizontal = BuildMakerSpacing.ScreenHorizontalPadding,
                    vertical = BuildMakerSpacing.ScreenVerticalPadding
                )
        ) {
            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = onSearchChange,
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                placeholder = { Text("Search builds, SKU, or category...") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(BuildMakerSpacing.SectionGap))

            if (state.filteredProjects.isEmpty()) {
                EmptyCatalogCard(
                    hasAnyProjects = state.projects.isNotEmpty(),
                    onCreateClick = { showCreateDialog = true },
                    onLoadSample = onLoadSample
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(BuildMakerSpacing.ItemGap),
                    modifier = Modifier.weight(1f)
                ) {
                    items(state.filteredProjects, key = { it.id }) { project ->
                        ProjectSummaryCard(
                            project = project,
                            onClick = { onSelectProject(project.id) },
                            onCloneClick = { onCloneProject(project.id) },
                            onDeleteClick = { deleteCandidate = project }
                        )
                    }
                    item {
                        Spacer(modifier = Modifier.height(72.dp))
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        CreateProjectDialog(
            onDismiss = { showCreateDialog = false },
            onCreate = { title, sku, category ->
                showCreateDialog = false
                onCreateProject(title, sku, category)
            }
        )
    }

    val pendingDelete = deleteCandidate
    if (pendingDelete != null) {
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            title = { Text("Delete build project?") },
            text = {
                Text("This permanently deletes '${pendingDelete.title}' and its local photos/video clips.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        deleteCandidate = null
                        onDeleteProject(pendingDelete.id)
                    }
                ) {
                    Text("Delete", color = BuildMakerColors.StatusError)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteCandidate = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun EmptyCatalogCard(
    hasAnyProjects: Boolean,
    onCreateClick: () -> Unit,
    onLoadSample: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(BuildMakerSpacing.CardCornerRadius),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Default.Memory,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = if (hasAnyProjects) "No matching projects" else "Start documenting your first build",
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Capture product photos & demo clips, map ESP32/sensor wiring schematics, log bench readings, and export a ready-to-share datasheet & ZIP Build Pack — all offline.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = onCreateClick) {
                    Text("New Project")
                }
                if (!hasAnyProjects) {
                    OutlinedButton(onClick = onLoadSample) {
                        Text("Load ESP32 Sample")
                    }
                }
            }
        }
    }
}

@Composable
private fun ProjectSummaryCard(
    project: BuildProject,
    onClick: () -> Unit,
    onCloneClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val readiness = remember(project) { ReadinessEvaluator.evaluate(project) }
    val badgeColor = when {
        readiness.blockingSchematicErrors > 0 -> BuildMakerColors.StatusError
        readiness.isMarketingReady -> BuildMakerColors.StatusPass
        else -> BuildMakerColors.BlueprintTeal
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(BuildMakerSpacing.CardCornerRadius),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(BuildMakerSpacing.CardPadding)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = project.title,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${project.sku.ifBlank { "No SKU" }}  •  ${project.revision}  •  ${project.category.displayName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                StatusPill(label = "${readiness.scorePercent}%", containerColor = badgeColor)
                IconButton(onClick = onCloneClick) {
                    Icon(
                        Icons.Default.ContentCopy,
                        contentDescription = "Clone next revision",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDeleteClick) {
                    Icon(
                        Icons.Default.DeleteOutline,
                        contentDescription = "Delete project",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (project.tagline.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = project.tagline,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "BOM: ${String.format(Locale.US, "$%.2f", project.totalBomCostUsd)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Media: ${project.mediaAssets.size}",
                    style = MaterialTheme.typography.labelMedium
                )
                Text(
                    text = "Wires: ${project.schematic.wires.size}",
                    style = MaterialTheme.typography.labelMedium
                )
                Spacer(modifier = Modifier.width(2.dp))
                Text(
                    text = project.status.displayName,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CreateProjectDialog(
    onDismiss: () -> Unit,
    onCreate: (title: String, sku: String, category: ProductCategory) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var sku by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(ProductCategory.ESP32_CONTROLLER) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Build Project") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Product / Build Name") },
                    placeholder = { Text("e.g. Smart Relay Mini ESP32-C3") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = sku,
                    onValueChange = { sku = it },
                    label = { Text("SKU / Model Code (optional)") },
                    placeholder = { Text("e.g. SR-C3-01") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Category", style = MaterialTheme.typography.titleSmall)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    ProductCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.displayName) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onCreate(title, sku, category) },
                enabled = title.isNotBlank()
            ) {
                Text("Create")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
