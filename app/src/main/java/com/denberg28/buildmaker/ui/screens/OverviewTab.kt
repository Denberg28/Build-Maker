package com.denberg28.buildmaker.ui.screens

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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.denberg28.buildmaker.domain.ReadinessEvaluator
import com.denberg28.buildmaker.model.BuildProject
import com.denberg28.buildmaker.model.ProductCategory
import com.denberg28.buildmaker.model.ProjectStatus
import com.denberg28.buildmaker.ui.components.ReadinessCard
import com.denberg28.buildmaker.ui.components.SectionCard
import com.denberg28.buildmaker.ui.state.BuildMakerViewModel
import com.denberg28.buildmaker.ui.theme.BuildMakerSpacing
import java.util.Locale

// UI — Data entry tab for product identity, marketing copy, technical specs, and low-cost BOM
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OverviewTab(
    project: BuildProject,
    viewModel: BuildMakerViewModel
) {
    var title by remember(project.id) { mutableStateOf(project.title) }
    var sku by remember(project.id) { mutableStateOf(project.sku) }
    var revision by remember(project.id) { mutableStateOf(project.revision) }
    var category by remember(project.id) { mutableStateOf(project.category) }
    var status by remember(project.id) { mutableStateOf(project.status) }
    var tagline by remember(project.id) { mutableStateOf(project.tagline) }
    var targetAudience by remember(project.id) { mutableStateOf(project.targetAudience) }
    var summary by remember(project.id) { mutableStateOf(project.summary) }

    var newHighlight by remember { mutableStateOf("") }
    var specLabel by remember { mutableStateOf("") }
    var specValue by remember { mutableStateOf("") }
    var specUnit by remember { mutableStateOf("") }

    var bomName by remember { mutableStateOf("") }
    var bomPart by remember { mutableStateOf("") }
    var bomQty by remember { mutableStateOf("1") }
    var bomCost by remember { mutableStateOf("") }
    var bomNotes by remember { mutableStateOf("") }

    val readiness = remember(project) { ReadinessEvaluator.evaluate(project) }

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
        ReadinessCard(report = readiness, showChecklist = false)

        SectionCard(
            title = "Product Identity & Marketing Copy",
            subtitle = "Feeds directly into the PDF datasheet and storefront copy"
        ) {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Product Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = sku,
                    onValueChange = { sku = it },
                    label = { Text("SKU / Model") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = revision,
                    onValueChange = { revision = it },
                    label = { Text("Revision") },
                    singleLine = true,
                    modifier = Modifier.weight(0.7f)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text("Lifecycle Status", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ProjectStatus.entries.forEach { st ->
                    FilterChip(
                        selected = status == st,
                        onClick = { status = st },
                        label = { Text(st.displayName) }
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text("Category", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ProductCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = { category = cat },
                        label = { Text(cat.displayName) }
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = tagline,
                onValueChange = { tagline = it },
                label = { Text("One-line Marketing Pitch") },
                placeholder = { Text("e.g. Sub-$8 ESP32-C3 sensor node for offline bench monitoring") },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = targetAudience,
                onValueChange = { targetAudience = it },
                label = { Text("Target Audience / Use Case") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = summary,
                onValueChange = { summary = it },
                label = { Text("Engineering & Product Overview") },
                minLines = 3,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(10.dp))
            Button(
                onClick = {
                    viewModel.updateProjectMetadata(
                        title = title,
                        sku = sku,
                        revision = revision,
                        category = category,
                        status = status,
                        tagline = tagline,
                        targetAudience = targetAudience,
                        summary = summary
                    )
                },
                modifier = Modifier.align(Alignment.End)
            ) {
                Text("Save Details")
            }
        }

        SectionCard(
            title = "Key Marketing Highlights",
            subtitle = "Short feature bullets for datasheets and launch posts"
        ) {
            project.highlights.forEachIndexed { idx, bullet ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "• $bullet",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { viewModel.removeHighlight(idx) }) {
                        Icon(Icons.Default.Close, contentDescription = "Remove highlight")
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = newHighlight,
                    onValueChange = { newHighlight = it },
                    placeholder = { Text("Add feature bullet...") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = {
                        viewModel.addHighlight(newHighlight)
                        newHighlight = ""
                    },
                    enabled = newHighlight.isNotBlank()
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Add")
                }
            }
        }

        SectionCard(
            title = "Technical Specifications",
            subtitle = "Electrical limits, dimensions, MCU, bus rates"
        ) {
            project.specs.forEach { spec ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = spec.label,
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "${spec.value} ${spec.unit}".trim(),
                        style = MaterialTheme.typography.labelMedium
                    )
                    IconButton(onClick = { viewModel.removeSpec(spec.id) }) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = "Delete spec")
                    }
                }
                HorizontalDivider()
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(
                    value = specLabel,
                    onValueChange = { specLabel = it },
                    label = { Text("Param") },
                    placeholder = { Text("Supply") },
                    singleLine = true,
                    modifier = Modifier.weight(1.1f)
                )
                OutlinedTextField(
                    value = specValue,
                    onValueChange = { specValue = it },
                    label = { Text("Value") },
                    placeholder = { Text("3.3") },
                    singleLine = true,
                    modifier = Modifier.weight(0.8f)
                )
                OutlinedTextField(
                    value = specUnit,
                    onValueChange = { specUnit = it },
                    label = { Text("Unit") },
                    placeholder = { Text("V") },
                    singleLine = true,
                    modifier = Modifier.weight(0.6f)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = {
                    viewModel.addSpec(specLabel, specValue, specUnit)
                    specLabel = ""
                    specValue = ""
                    specUnit = ""
                },
                enabled = specLabel.isNotBlank() && specValue.isNotBlank(),
                modifier = Modifier.align(Alignment.End)
            ) {
                Text("Add Spec")
            }
        }

        SectionCard(
            title = "Low-Cost Bill of Materials (BOM)",
            subtitle = "Estimated total unit cost: ${String.format(Locale.US, "$%.2f", project.totalBomCostUsd)}"
        ) {
            project.bomItems.forEach { item ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${item.quantity}x ${item.name}",
                            style = MaterialTheme.typography.titleSmall
                        )
                        val detail = listOf(
                            item.partNumber,
                            "@ ${String.format(Locale.US, "$%.2f", item.unitCostUsd)}",
                            item.notes
                        ).filter { it.isNotBlank() }.joinToString(" • ")
                        Text(
                            text = detail,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = String.format(Locale.US, "$%.2f", item.lineTotalUsd),
                        style = MaterialTheme.typography.labelMedium
                    )
                    IconButton(onClick = { viewModel.removeBomItem(item.id) }) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = "Delete BOM item")
                    }
                }
                HorizontalDivider()
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(
                    value = bomName,
                    onValueChange = { bomName = it },
                    label = { Text("Module / Part") },
                    singleLine = true,
                    modifier = Modifier.weight(1.2f)
                )
                OutlinedTextField(
                    value = bomPart,
                    onValueChange = { bomPart = it },
                    label = { Text("Part #") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(
                    value = bomQty,
                    onValueChange = { bomQty = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Qty") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(0.6f)
                )
                OutlinedTextField(
                    value = bomCost,
                    onValueChange = { bomCost = it },
                    label = { Text("Unit $") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(0.8f)
                )
                OutlinedTextField(
                    value = bomNotes,
                    onValueChange = { bomNotes = it },
                    label = { Text("Notes") },
                    singleLine = true,
                    modifier = Modifier.weight(1.2f)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = {
                    viewModel.addBomItem(
                        name = bomName,
                        partNumber = bomPart,
                        qty = bomQty.toIntOrNull() ?: 1,
                        unitCostUsd = bomCost.toDoubleOrNull() ?: 0.0,
                        notes = bomNotes
                    )
                    bomName = ""
                    bomPart = ""
                    bomQty = "1"
                    bomCost = ""
                    bomNotes = ""
                },
                enabled = bomName.isNotBlank(),
                modifier = Modifier.align(Alignment.End)
            ) {
                Text("Add BOM Item")
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}
