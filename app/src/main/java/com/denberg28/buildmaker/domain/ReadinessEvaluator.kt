package com.denberg28.buildmaker.domain

import com.denberg28.buildmaker.model.BuildProject
import com.denberg28.buildmaker.model.CaptureRole
import com.denberg28.buildmaker.model.MediaType

// Workflow — Documentation & marketing readiness scoring
// Edit weights or required thresholds here to adjust the readiness checklist shown in Overview & Export.
data class ReadinessCheck(
    val id: String,
    val label: String,
    val passed: Boolean,
    val detail: String,
    val weight: Int
)

data class ReadinessReport(
    val scorePercent: Int,
    val checks: List<ReadinessCheck>,
    val blockingSchematicErrors: Int
) {
    val isMarketingReady: Boolean
        get() = scorePercent >= 80 && blockingSchematicErrors == 0
}

object ReadinessEvaluator {

    fun evaluate(project: BuildProject): ReadinessReport {
        val schematicIssues = SchematicValidator.validate(project.schematic)
        val schematicErrors = schematicIssues.count { it.severity == ValidationSeverity.ERROR }

        val hasIdentity = project.title.isNotBlank() &&
            project.tagline.isNotBlank() &&
            project.summary.isNotBlank()

        val hasSpecs = project.specs.size >= 2
        val hasBom = project.bomItems.isNotEmpty()
        val photoCount = project.mediaAssets.count { it.type == MediaType.PHOTO }
        val hasHeroPhoto = project.mediaAssets.any {
            it.type == MediaType.PHOTO && it.role == CaptureRole.HERO_SHOT
        }
        val videoCount = project.mediaAssets.count { it.type == MediaType.VIDEO }
        val hasInteractiveSchematic = project.schematic.nodes.size >= 2 && project.schematic.wires.isNotEmpty()
        val hasImportedSchematic = project.mediaAssets.any { it.type == MediaType.SCHEMATIC_IMAGE }
        val hasSchematic = (hasInteractiveSchematic || hasImportedSchematic) && schematicErrors == 0
        val hasBenchTelemetry = project.telemetrySnapshots.isNotEmpty()

        val checks = listOf(
            ReadinessCheck(
                id = "identity",
                label = "Product Identity & Pitch",
                passed = hasIdentity,
                detail = if (hasIdentity) "Title, tagline, and summary set" else "Add tagline and summary for listing copy",
                weight = 15
            ),
            ReadinessCheck(
                id = "specs",
                label = "Technical Specifications",
                passed = hasSpecs,
                detail = "${project.specs.size} spec entries (target >= 2)",
                weight = 15
            ),
            ReadinessCheck(
                id = "bom",
                label = "Low-Cost BOM",
                passed = hasBom,
                detail = if (hasBom) {
                    "${project.bomItems.size} parts (est. $${"%.2f".format(project.totalBomCostUsd)})"
                } else {
                    "Add at least 1 module or part"
                },
                weight = 15
            ),
            ReadinessCheck(
                id = "photos",
                label = "Product Photography",
                passed = photoCount > 0,
                detail = when {
                    hasHeroPhoto -> "$photoCount photo(s) including Hero Shot"
                    photoCount > 0 -> "$photoCount photo(s) — tag a Hero Shot for cover"
                    else -> "Capture or import a product photo"
                },
                weight = 15
            ),
            ReadinessCheck(
                id = "video",
                label = "Demo Video Clip",
                passed = videoCount > 0,
                detail = if (videoCount > 0) "$videoCount video clip(s) attached" else "Capture or import a short demo clip",
                weight = 15
            ),
            ReadinessCheck(
                id = "schematic",
                label = "Schematic & Wiring",
                passed = hasSchematic,
                detail = when {
                    schematicErrors > 0 -> "$schematicErrors electrical error(s) must be resolved"
                    hasInteractiveSchematic -> "${project.schematic.nodes.size} modules, ${project.schematic.wires.size} wires"
                    hasImportedSchematic -> "Imported schematic image attached"
                    else -> "Wire >= 2 modules or import a schematic image"
                },
                weight = 15
            ),
            ReadinessCheck(
                id = "telemetry",
                label = "Bench Sensor / ESP32 Evidence",
                passed = hasBenchTelemetry,
                detail = if (hasBenchTelemetry) {
                    "${project.telemetrySnapshots.size} snapshot(s) logged"
                } else {
                    "Capture Android sensor or ESP32 telemetry snapshot"
                },
                weight = 10
            )
        )

        val totalWeight = checks.sumOf { it.weight }.coerceAtLeast(1)
        val earnedWeight = checks.filter { it.passed }.sumOf { it.weight }
        val score = ((earnedWeight * 100.0) / totalWeight).toInt().coerceIn(0, 100)

        return ReadinessReport(
            scorePercent = score,
            checks = checks,
            blockingSchematicErrors = schematicErrors
        )
    }
}
