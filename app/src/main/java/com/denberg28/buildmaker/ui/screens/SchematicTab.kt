package com.denberg28.buildmaker.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Cable
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.PlaylistAddCheck
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import com.denberg28.buildmaker.domain.SchematicValidator
import com.denberg28.buildmaker.domain.ValidationSeverity
import com.denberg28.buildmaker.model.BuildProject
import com.denberg28.buildmaker.model.CaptureRole
import com.denberg28.buildmaker.model.ComponentCatalog
import com.denberg28.buildmaker.model.ComponentTemplate
import com.denberg28.buildmaker.model.MediaType
import com.denberg28.buildmaker.model.SchematicNode
import com.denberg28.buildmaker.model.SignalType
import com.denberg28.buildmaker.ui.components.SchematicCanvas
import com.denberg28.buildmaker.ui.components.SectionCard
import com.denberg28.buildmaker.ui.components.StatusPill
import com.denberg28.buildmaker.ui.state.BuildMakerViewModel
import com.denberg28.buildmaker.ui.theme.BuildMakerColors
import com.denberg28.buildmaker.ui.theme.BuildMakerSpacing
import java.util.Locale

// Schematic — Interactive pinout/wiring editor with zoom/pan, auto-layout, BOM sync, and live electrical checks
@Composable
fun SchematicTab(
    project: BuildProject,
    viewModel: BuildMakerViewModel
) {
    var selectedNodeId by remember(project.id) { mutableStateOf<String?>(null) }
    var zoomFactor by remember(project.id) { mutableFloatStateOf(1f) }
    var panOffset by remember(project.id) { mutableStateOf(Offset.Zero) }
    var showAddNodeDialog by remember { mutableStateOf(false) }
    var showAddWireDialog by remember { mutableStateOf(false) }
    var schematicNotes by remember(project.id) { mutableStateOf(project.schematic.notes) }

    val issues = remember(project.schematic) { SchematicValidator.validate(project.schematic) }
    val errorCount = issues.count { it.severity == ValidationSeverity.ERROR }
    val nodeById = remember(project.schematic.nodes) { project.schematic.nodes.associateBy { it.id } }

    val importSchematicLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            viewModel.importMediaUri(
                uri = uri,
                type = MediaType.SCHEMATIC_IMAGE,
                role = CaptureRole.SCHEMATIC_REF,
                caption = "Imported external schematic"
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(
                horizontal = BuildMakerSpacing.ScreenHorizontalPadding,
                vertical = BuildMakerSpacing.ScreenVerticalPadding
            ),
        verticalArrangement = Arrangement.spacedBy(BuildMakerSpacing.SectionGap)
    ) {
        SectionCard(
            title = "Interactive Schematic & Pinout Canvas",
            subtitle = "Drag modules to move, drag empty grid to pan, or zoom for large boards",
            headerAction = {
                StatusPill(
                    label = when {
                        errorCount > 0 -> "$errorCount ERR"
                        issues.isNotEmpty() -> "${issues.size} WARN"
                        else -> "OK"
                    },
                    containerColor = when {
                        errorCount > 0 -> BuildMakerColors.StatusError
                        issues.isNotEmpty() -> BuildMakerColors.StatusWarn
                        else -> BuildMakerColors.StatusPass
                    }
                )
            }
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Zoom ${(zoomFactor * 100).toInt()}%",
                    style = MaterialTheme.typography.labelMedium
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { zoomFactor = (zoomFactor - 0.15f).coerceAtLeast(0.6f) }) {
                        Icon(Icons.Default.ZoomOut, contentDescription = "Zoom out")
                    }
                    IconButton(onClick = { zoomFactor = (zoomFactor + 0.15f).coerceAtMost(2.0f) }) {
                        Icon(Icons.Default.ZoomIn, contentDescription = "Zoom in")
                    }
                    IconButton(
                        onClick = {
                            zoomFactor = 1f
                            panOffset = Offset.Zero
                        }
                    ) {
                        Icon(Icons.Default.CenterFocusStrong, contentDescription = "Reset view")
                    }
                    IconButton(
                        onClick = {
                            viewModel.autoArrangeSchematic()
                            panOffset = Offset.Zero
                        },
                        enabled = project.schematic.nodes.isNotEmpty()
                    ) {
                        Icon(Icons.Default.AutoFixHigh, contentDescription = "Auto-arrange modules")
                    }
                }
            }

            SchematicCanvas(
                diagram = project.schematic,
                selectedNodeId = selectedNodeId,
                zoomFactor = zoomFactor,
                panOffset = panOffset,
                onPanChange = { panOffset = it },
                onSelectNode = { selectedNodeId = it },
                onMoveNode = { id, x, y -> viewModel.moveSchematicNode(id, x, y) }
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { showAddNodeDialog = true },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Module")
                }
                Button(
                    onClick = { showAddWireDialog = true },
                    enabled = project.schematic.nodes.size >= 2,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Cable, contentDescription = null)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Wire")
                }
                OutlinedButton(
                    onClick = { importSchematicLauncher.launch(arrayOf("image/*")) }
                ) {
                    Icon(Icons.Default.UploadFile, contentDescription = "Import schematic")
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            OutlinedButton(
                onClick = { viewModel.syncSchematicModulesToBom() },
                enabled = project.schematic.nodes.isNotEmpty(),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.PlaylistAddCheck, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Sync Placed Modules to BOM")
            }

            val selectedNode = nodeById[selectedNodeId]
            if (selectedNode != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Selected: ${selectedNode.label} (${selectedNode.pins.size} pins)",
                        style = MaterialTheme.typography.labelMedium
                    )
                    TextButton(
                        onClick = {
                            viewModel.removeSchematicNode(selectedNode.id)
                            selectedNodeId = null
                        }
                    ) {
                        Text("Remove Module", color = BuildMakerColors.StatusError)
                    }
                }
            }
        }

        if (issues.isNotEmpty()) {
            SectionCard(
                title = "Electrical & Wiring Checks (${issues.size})",
                subtitle = "Fix ERROR items before energizing hardware or releasing documentation"
            ) {
                issues.forEach { issue ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        StatusPill(
                            label = issue.severity.name,
                            containerColor = if (issue.severity == ValidationSeverity.ERROR) {
                                BuildMakerColors.StatusError
                            } else {
                                BuildMakerColors.StatusWarn
                            }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = issue.message, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        SectionCard(
            title = "Wiring Harness Table (${project.schematic.wires.size})",
            subtitle = "Exported to wiring.csv, Markdown datasheet, and PDF page 2"
        ) {
            if (project.schematic.wires.isEmpty()) {
                Text(
                    text = "Add at least 2 modules above, then tap '+ Wire' to map power, GND, I2C, SPI, or PWM connections.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                project.schematic.wires.forEach { wire ->
                    val fromNode = nodeById[wire.fromNodeId]
                    val toNode = nodeById[wire.toNodeId]
                    val fromPin = fromNode?.pins?.firstOrNull { it.id == wire.fromPinId }
                    val toPin = toNode?.pins?.firstOrNull { it.id == wire.toPinId }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${fromNode?.label ?: "?"}.${fromPin?.name ?: "?"}  →  ${toNode?.label ?: "?"}.${toPin?.name ?: "?"}",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = listOf(
                                    wire.signalType.displayName,
                                    "${wire.wireColor} ${wire.wireGauge}",
                                    wire.notes
                                ).filter { it.isNotBlank() }.joinToString(" • "),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { viewModel.removeWireConnection(wire.id) }) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = "Delete wire")
                        }
                    }
                    HorizontalDivider()
                }
            }
        }

        SectionCard(
            title = "Assembly & Electrical Notes",
            subtitle = "Pull-up resistor requirements, wire lengths, voltage cautions"
        ) {
            OutlinedTextField(
                value = schematicNotes,
                onValueChange = { schematicNotes = it },
                minLines = 3,
                placeholder = { Text("e.g. Keep I2C lines < 15cm; verify 3.3V rail before attaching sensors.") },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = { viewModel.updateSchematicNotes(schematicNotes) },
                modifier = Modifier.align(Alignment.End)
            ) {
                Text("Save Notes")
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }

    if (showAddNodeDialog) {
        AddModuleDialog(
            onDismiss = { showAddNodeDialog = false },
            onAdd = { template, label ->
                showAddNodeDialog = false
                viewModel.addSchematicNode(template, label)
            }
        )
    }

    if (showAddWireDialog && project.schematic.nodes.size >= 2) {
        AddWireDialog(
            nodes = project.schematic.nodes,
            onDismiss = { showAddWireDialog = false },
            onAdd = { fromN, fromP, toN, toP, sig, color, gauge, notes ->
                showAddWireDialog = false
                viewModel.addWireConnection(fromN, fromP, toN, toP, sig, color, gauge, notes)
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddModuleDialog(
    onDismiss: () -> Unit,
    onAdd: (ComponentTemplate, String) -> Unit
) {
    var selected by remember { mutableStateOf(ComponentCatalog.templates.first()) }
    var customLabel by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Low-Cost Module") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ComponentCatalog.templates.forEach { tmpl ->
                        FilterChip(
                            selected = selected.id == tmpl.id,
                            onClick = { selected = tmpl },
                            label = { Text(tmpl.label) }
                        )
                    }
                }
                Text(
                    text = "${selected.partNumber} • est. ${String.format(Locale.US, "$%.2f", selected.estimatedUnitCostUsd)}\n${selected.description}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = customLabel,
                    onValueChange = { customLabel = it },
                    label = { Text("Custom Label (optional)") },
                    placeholder = { Text(selected.label) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = { onAdd(selected, customLabel) }) {
                Text("Place on Canvas")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddWireDialog(
    nodes: List<SchematicNode>,
    onDismiss: () -> Unit,
    onAdd: (
        fromNodeId: String,
        fromPinId: String,
        toNodeId: String,
        toPinId: String,
        signalType: SignalType,
        wireColor: String,
        wireGauge: String,
        notes: String
    ) -> Unit
) {
    var fromNode by remember { mutableStateOf(nodes.first()) }
    var fromPin by remember(fromNode.id) { mutableStateOf(fromNode.pins.firstOrNull()) }
    var toNode by remember { mutableStateOf(nodes.getOrElse(1) { nodes.first() }) }
    var toPin by remember(toNode.id) { mutableStateOf(toNode.pins.firstOrNull()) }
    var signalType by remember { mutableStateOf(SignalType.I2C) }
    var wireColor by remember { mutableStateOf(SignalType.I2C.defaultColorName) }
    var wireGauge by remember { mutableStateOf("26 AWG") }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Wire Connection") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("From Module", style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    nodes.forEach { n ->
                        FilterChip(
                            selected = fromNode.id == n.id,
                            onClick = {
                                fromNode = n
                                fromPin = n.pins.firstOrNull()
                            },
                            label = { Text(n.label) }
                        )
                    }
                }
                Text("From Pin", style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    fromNode.pins.forEach { p ->
                        FilterChip(
                            selected = fromPin?.id == p.id,
                            onClick = { fromPin = p },
                            label = { Text(p.name) }
                        )
                    }
                }

                HorizontalDivider()

                Text("To Module", style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    nodes.forEach { n ->
                        FilterChip(
                            selected = toNode.id == n.id,
                            onClick = {
                                toNode = n
                                toPin = n.pins.firstOrNull()
                            },
                            label = { Text(n.label) }
                        )
                    }
                }
                Text("To Pin", style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    toNode.pins.forEach { p ->
                        FilterChip(
                            selected = toPin?.id == p.id,
                            onClick = { toPin = p },
                            label = { Text(p.name) }
                        )
                    }
                }

                HorizontalDivider()

                Text("Signal Type", style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SignalType.entries.forEach { sig ->
                        FilterChip(
                            selected = signalType == sig,
                            onClick = {
                                signalType = sig
                                wireColor = sig.defaultColorName
                            },
                            label = { Text(sig.displayName) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = wireColor,
                        onValueChange = { wireColor = it },
                        label = { Text("Color") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = wireGauge,
                        onValueChange = { wireGauge = it },
                        label = { Text("Gauge") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val fp = fromPin ?: return@Button
                    val tp = toPin ?: return@Button
                    onAdd(fromNode.id, fp.id, toNode.id, tp.id, signalType, wireColor, wireGauge, notes)
                },
                enabled = fromPin != null && toPin != null
            ) {
                Text("Connect Wire")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
