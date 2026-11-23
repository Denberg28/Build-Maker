package com.denberg28.buildmaker.domain

import com.denberg28.buildmaker.model.BomItem
import com.denberg28.buildmaker.model.BuildProject
import com.denberg28.buildmaker.model.CURRENT_SCHEMA_VERSION
import com.denberg28.buildmaker.model.ComponentCatalog
import com.denberg28.buildmaker.model.ProjectStatus
import com.denberg28.buildmaker.model.newId
import kotlinx.serialization.json.Json

// Workflow — Revision cloning, schematic-to-BOM sync, and local project JSON restore
// Pure deterministic transforms so workflow automation is unit-tested on JVM without Android runtime.
object ProjectWorkflowLimits {
    const val MAX_IMPORT_JSON_BYTES = 512_000
}

data class BomSyncResult(
    val project: BuildProject,
    val addedCount: Int
)

sealed class ProjectImportResult {
    data class Success(val project: BuildProject, val droppedMediaCount: Int) : ProjectImportResult()
    data class Failure(val reason: String) : ProjectImportResult()
}

object ProjectWorkflowHelper {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = false
    }

    // Creates an independent revision copy (e.g., Rev A -> Rev B) preserving specs, BOM, and schematic.
    // Media links are cleared so deleting the clone can never delete files owned by the parent project.
    fun cloneForNewRevision(source: BuildProject, nextRevision: String? = null): BuildProject {
        val now = System.currentTimeMillis()
        val rev = nextRevision?.trim()?.takeIf { it.isNotEmpty() } ?: suggestNextRevision(source.revision)
        return source.copy(
            id = newId(),
            revision = rev,
            status = ProjectStatus.DRAFT,
            mediaAssets = emptyList(),
            createdAtMs = now,
            updatedAtMs = now
        )
    }

    fun suggestNextRevision(current: String): String {
        val trimmed = current.trim()
        val revLetter = Regex("^Rev\\s+([A-Y])$", RegexOption.IGNORE_CASE).matchEntire(trimmed)
        if (revLetter != null) {
            val nextChar = revLetter.groupValues[1].uppercase()[0] + 1
            return "Rev $nextChar"
        }
        return if (trimmed.isBlank()) "Rev B" else "$trimmed-copy"
    }

    // Adds placed schematic modules from ComponentCatalog into BOM when not already listed.
    fun syncSchematicToBom(project: BuildProject): BomSyncResult {
        val existingKeys = project.bomItems.flatMap { item ->
            listOf(item.partNumber.trim().lowercase(), item.name.trim().lowercase())
        }.filter { it.isNotEmpty() }.toMutableSet()

        val templatesById = ComponentCatalog.templates.associateBy { it.id }
        val groupedByTemplate = project.schematic.nodes.groupBy { it.templateId }
        val addedItems = mutableListOf<BomItem>()

        for ((templateId, nodes) in groupedByTemplate) {
            val template = templatesById[templateId] ?: continue
            val partKey = template.partNumber.trim().lowercase()
            val labelKey = template.label.trim().lowercase()
            if (partKey in existingKeys || labelKey in existingKeys) continue

            addedItems += BomItem(
                name = template.label,
                partNumber = template.partNumber,
                quantity = nodes.size,
                unitCostUsd = template.estimatedUnitCostUsd,
                notes = "Auto-synced from schematic"
            )
            if (partKey.isNotEmpty()) existingKeys += partKey
            if (labelKey.isNotEmpty()) existingKeys += labelKey
        }

        if (addedItems.isEmpty()) {
            return BomSyncResult(project = project, addedCount = 0)
        }
        return BomSyncResult(
            project = project.copy(bomItems = project.bomItems + addedItems),
            addedCount = addedItems.size
        )
    }

    // Auto-arranges schematic nodes into a clean 2-column grid with non-overlapping vertical spacing.
    fun autoArrangeSchematic(project: BuildProject): BuildProject {
        val nodes = project.schematic.nodes
        if (nodes.isEmpty()) return project

        val arranged = nodes.mapIndexed { idx, node ->
            val col = idx % 2
            val row = idx / 2
            node.copy(
                x = 40f + col * 320f,
                y = 60f + row * 220f
            )
        }
        return project.copy(schematic = project.schematic.copy(nodes = arranged))
    }

    // Validates and imports a standalone project.json exported inside a Build Maker ZIP Build Pack.
    fun parseImportedProjectJson(rawJson: String): ProjectImportResult {
        val bytes = rawJson.toByteArray(Charsets.UTF_8)
        if (bytes.isEmpty()) {
            return ProjectImportResult.Failure("Selected JSON file is empty.")
        }
        if (bytes.size > ProjectWorkflowLimits.MAX_IMPORT_JSON_BYTES) {
            return ProjectImportResult.Failure(
                "Project JSON exceeds ${ProjectWorkflowLimits.MAX_IMPORT_JSON_BYTES / 1024} KB safety cap."
            )
        }

        val parsed = try {
            json.decodeFromString(BuildProject.serializer(), rawJson)
        } catch (e: Exception) {
            return ProjectImportResult.Failure("Invalid Build Maker project JSON: ${e.message ?: "parse error"}")
        }

        if (parsed.schemaVersion !in 1..CURRENT_SCHEMA_VERSION) {
            return ProjectImportResult.Failure(
                "Unsupported schemaVersion=${parsed.schemaVersion} (app supports 1..$CURRENT_SCHEMA_VERSION)."
            )
        }
        if (parsed.title.isBlank()) {
            return ProjectImportResult.Failure("Imported project must contain a non-empty title.")
        }

        val now = System.currentTimeMillis()
        val droppedMedia = parsed.mediaAssets.size
        val sanitized = parsed.copy(
            id = newId(),
            schemaVersion = CURRENT_SCHEMA_VERSION,
            mediaAssets = emptyList(),
            updatedAtMs = now
        )
        return ProjectImportResult.Success(project = sanitized, droppedMediaCount = droppedMedia)
    }
}
