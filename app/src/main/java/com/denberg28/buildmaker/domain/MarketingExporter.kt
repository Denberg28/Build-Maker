package com.denberg28.buildmaker.domain

import com.denberg28.buildmaker.model.BuildProject
import com.denberg28.buildmaker.model.NodeCategory
import com.denberg28.buildmaker.model.PinSide
import com.denberg28.buildmaker.model.SchematicNode
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.max

// Export — Markdown datasheet, marketing pitch, SVG schematic, and CSV generators
// Pure deterministic functions so exports are identical on Android and JVM unit tests.
object MarketingExporter {

    private val isoUtcFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm 'UTC'").withZone(ZoneOffset.UTC)

    // Schematic — SVG layout geometry (px)
    // Keep synchronized with SchematicCanvas.kt so exported SVGs match the on-screen editor.
    const val NODE_WIDTH = 220f
    const val NODE_HEADER_HEIGHT = 40f
    const val PIN_ROW_HEIGHT = 24f
    const val NODE_BOTTOM_PADDING = 14f

    fun nodeHeight(node: SchematicNode): Float {
        val leftCount = node.pins.count { it.side == PinSide.LEFT }
        val rightCount = node.pins.count { it.side == PinSide.RIGHT }
        val rows = max(1, max(leftCount, rightCount))
        return NODE_HEADER_HEIGHT + (rows * PIN_ROW_HEIGHT) + NODE_BOTTOM_PADDING
    }

    fun pinAnchor(node: SchematicNode, pinId: String): Pair<Float, Float>? {
        val pin = node.pins.firstOrNull { it.id == pinId } ?: return null
        val sameSidePins = node.pins.filter { it.side == pin.side }
        val index = sameSidePins.indexOfFirst { it.id == pinId }.coerceAtLeast(0)
        val x = if (pin.side == PinSide.LEFT) node.x else node.x + NODE_WIDTH
        val y = node.y + NODE_HEADER_HEIGHT + (index * PIN_ROW_HEIGHT) + (PIN_ROW_HEIGHT / 2f)
        return x to y
    }

    fun buildMarkdownDatasheet(project: BuildProject): String {
        val readiness = ReadinessEvaluator.evaluate(project)
        val issues = SchematicValidator.validate(project.schematic)
        val nodeById = project.schematic.nodes.associateBy { it.id }

        return buildString {
            appendLine("# ${project.title.ifBlank { "Untitled Build" }}")
            appendLine()
            if (project.tagline.isNotBlank()) {
                appendLine("> ${project.tagline}")
                appendLine()
            }

            appendLine("| Field | Value |")
            appendLine("| --- | --- |")
            appendLine("| SKU / Model | ${mdCell(project.sku.ifBlank { "TBD" })} |")
            appendLine("| Revision | ${mdCell(project.revision)} |")
            appendLine("| Category | ${mdCell(project.category.displayName)} |")
            appendLine("| Lifecycle Status | ${mdCell(project.status.displayName)} |")
            appendLine("| Target Audience | ${mdCell(project.targetAudience.ifBlank { "Engineering & Makers" })} |")
            appendLine("| Estimated BOM Cost | ${formatUsd(project.totalBomCostUsd)} |")
            appendLine("| Documentation Readiness | ${readiness.scorePercent}% |")
            appendLine("| Updated | ${formatUtc(project.updatedAtMs)} |")
            appendLine()

            if (project.summary.isNotBlank()) {
                appendLine("## Overview")
                appendLine()
                appendLine(project.summary.trim())
                appendLine()
            }

            if (project.highlights.isNotEmpty()) {
                appendLine("## Key Highlights")
                appendLine()
                project.highlights.filter { it.isNotBlank() }.forEach { bullet ->
                    appendLine("- ${bullet.trim()}")
                }
                appendLine()
            }

            appendLine("## Technical Specifications")
            appendLine()
            if (project.specs.isEmpty()) {
                appendLine("_No specifications recorded yet._")
            } else {
                appendLine("| Parameter | Value | Unit |")
                appendLine("| --- | --- | --- |")
                project.specs.forEach { spec ->
                    appendLine("| ${mdCell(spec.label)} | ${mdCell(spec.value)} | ${mdCell(spec.unit)} |")
                }
            }
            appendLine()

            appendLine("## Bill of Materials (BOM)")
            appendLine()
            if (project.bomItems.isEmpty()) {
                appendLine("_No BOM items recorded yet._")
            } else {
                appendLine("| Component | Part Number | Qty | Unit Cost | Line Total | Notes |")
                appendLine("| --- | --- | ---: | ---: | ---: | --- |")
                project.bomItems.forEach { item ->
                    appendLine(
                        "| ${mdCell(item.name)} | ${mdCell(item.partNumber)} | ${item.quantity} | " +
                            "${formatUsd(item.unitCostUsd)} | ${formatUsd(item.lineTotalUsd)} | ${mdCell(item.notes)} |"
                    )
                }
                appendLine("| **Total** | | | | **${formatUsd(project.totalBomCostUsd)}** | |")
            }
            appendLine()

            appendLine("## Wiring & Pinout Table")
            appendLine()
            if (project.schematic.wires.isEmpty()) {
                appendLine("_No interactive wiring connections recorded yet._")
            } else {
                appendLine("| From | To | Signal | Wire Color | Gauge | Notes |")
                appendLine("| --- | --- | --- | --- | --- | --- |")
                project.schematic.wires.forEach { wire ->
                    val fromNode = nodeById[wire.fromNodeId]
                    val toNode = nodeById[wire.toNodeId]
                    val fromPin = fromNode?.pins?.firstOrNull { it.id == wire.fromPinId }
                    val toPin = toNode?.pins?.firstOrNull { it.id == wire.toPinId }
                    val fromLabel = "${fromNode?.label ?: "?"} : ${fromPin?.name ?: "?"}"
                    val toLabel = "${toNode?.label ?: "?"} : ${toPin?.name ?: "?"}"
                    appendLine(
                        "| ${mdCell(fromLabel)} | ${mdCell(toLabel)} | ${mdCell(wire.signalType.displayName)} | " +
                            "${mdCell(wire.wireColor)} | ${mdCell(wire.wireGauge)} | ${mdCell(wire.notes)} |"
                    )
                }
            }
            if (issues.isNotEmpty()) {
                appendLine()
                appendLine("### Electrical Sanity Checks")
                issues.forEach { issue ->
                    appendLine("- **[${issue.severity}]** `${issue.code}`: ${issue.message}")
                }
            }
            appendLine()

            if (project.telemetrySnapshots.isNotEmpty()) {
                appendLine("## Bench Telemetry & Sensor Evidence")
                appendLine()
                project.telemetrySnapshots.forEach { snap ->
                    val fw = snap.firmwareVersion.takeIf { it.isNotBlank() }?.let { " (fw $it)" } ?: ""
                    appendLine("### ${snap.deviceLabel}$fw — ${snap.source.displayName}")
                    appendLine("- Captured: ${formatUtc(snap.capturedAtMs)}")
                    if (snap.notes.isNotBlank()) {
                        appendLine("- Notes: ${snap.notes}")
                    }
                    snap.readings.forEach { r ->
                        appendLine("- ${r.key}: ${formatDecimal(r.value)} ${r.unit}".trimEnd())
                    }
                    appendLine()
                }
            }

            appendLine("## Media Assets")
            appendLine()
            if (project.mediaAssets.isEmpty()) {
                appendLine("_No media captured yet._")
            } else {
                appendLine("| Step | Type | Role | File | Caption |")
                appendLine("| ---: | --- | --- | --- | --- |")
                project.mediaAssets.sortedBy { it.stepNumber }.forEach { asset ->
                    appendLine(
                        "| ${asset.stepNumber} | ${asset.type.displayName} | ${asset.role.displayName} | " +
                            "`${asset.relativePath}` | ${mdCell(asset.caption)} |"
                    )
                }
            }
        }
    }

    fun buildSocialMarketingCopy(project: BuildProject): String {
        return buildString {
            val title = project.title.ifBlank { "Engineering Build" }
            appendLine("Introducing $title (${project.revision})")
            if (project.tagline.isNotBlank()) {
                appendLine(project.tagline.trim())
            }
            appendLine()
            if (project.summary.isNotBlank()) {
                appendLine(project.summary.trim())
                appendLine()
            }
            if (project.highlights.isNotEmpty()) {
                appendLine("Why engineers & makers use it:")
                project.highlights.filter { it.isNotBlank() }.forEach { h ->
                    appendLine("• ${h.trim()}")
                }
                appendLine()
            }
            if (project.specs.isNotEmpty()) {
                val quickSpecs = project.specs.take(4).joinToString(" | ") { spec ->
                    "${spec.label}: ${spec.value}${if (spec.unit.isNotBlank()) " ${spec.unit}" else ""}"
                }
                appendLine("Key specs: $quickSpecs")
            }
            if (project.bomItems.isNotEmpty()) {
                appendLine("Low-cost modular BOM: est. ${formatUsd(project.totalBomCostUsd)} (${project.bomItems.size} components).")
            }
            val photoCount = project.mediaAssets.count { it.type == com.denberg28.buildmaker.model.MediaType.PHOTO }
            val videoCount = project.mediaAssets.count { it.type == com.denberg28.buildmaker.model.MediaType.VIDEO }
            appendLine("Documentation pack: $photoCount photo(s), $videoCount demo clip(s), ${project.schematic.wires.size} documented wire(s).")
        }.trim()
    }

    fun buildWiringCsv(project: BuildProject): String {
        val nodeById = project.schematic.nodes.associateBy { it.id }
        return buildString {
            appendLine("FromModule,FromPin,FromRail,ToModule,ToPin,ToRail,SignalType,WireColor,WireGauge,Notes")
            project.schematic.wires.forEach { wire ->
                val fromNode = nodeById[wire.fromNodeId]
                val toNode = nodeById[wire.toNodeId]
                val fromPin = fromNode?.pins?.firstOrNull { it.id == wire.fromPinId }
                val toPin = toNode?.pins?.firstOrNull { it.id == wire.toPinId }
                appendLine(
                    listOf(
                        fromNode?.label.orEmpty(),
                        fromPin?.name.orEmpty(),
                        fromPin?.rail?.shortLabel.orEmpty(),
                        toNode?.label.orEmpty(),
                        toPin?.name.orEmpty(),
                        toPin?.rail?.shortLabel.orEmpty(),
                        wire.signalType.displayName,
                        wire.wireColor,
                        wire.wireGauge,
                        wire.notes
                    ).joinToString(",") { csvEscape(it) }
                )
            }
        }
    }

    fun buildBomCsv(project: BuildProject): String {
        return buildString {
            appendLine("Component,PartNumber,Quantity,UnitCostUSD,LineTotalUSD,Notes")
            project.bomItems.forEach { item ->
                appendLine(
                    listOf(
                        item.name,
                        item.partNumber,
                        item.quantity.toString(),
                        String.format(Locale.US, "%.2f", item.unitCostUsd),
                        String.format(Locale.US, "%.2f", item.lineTotalUsd),
                        item.notes
                    ).joinToString(",") { csvEscape(it) }
                )
            }
        }
    }

    fun buildSchematicSvg(project: BuildProject): String {
        val nodes = project.schematic.nodes
        val wires = project.schematic.wires
        val nodeById = nodes.associateBy { it.id }

        val maxX = (nodes.maxOfOrNull { it.x + NODE_WIDTH + 60f } ?: 720f).coerceAtLeast(720f)
        val maxY = (nodes.maxOfOrNull { it.y + nodeHeight(it) + 70f } ?: 440f).coerceAtLeast(440f)
        val width = maxX.toInt()
        val height = maxY.toInt()

        return buildString {
            appendLine("""<?xml version="1.0" encoding="UTF-8"?>""")
            appendLine(
                """<svg xmlns="http://www.w3.org/2000/svg" width="$width" height="$height" viewBox="0 0 $width $height">"""
            )
            appendLine("  <defs>")
            appendLine("""    <pattern id="grid" width="24" height="24" patternUnits="userSpaceOnUse">""")
            appendLine("""      <path d="M 24 0 L 0 0 0 24" fill="none" stroke="#E2E8F0" stroke-width="1"/>""")
            appendLine("    </pattern>")
            appendLine("  </defs>")
            appendLine("""  <rect width="100%" height="100%" fill="#F8FAFC"/>""")
            appendLine("""  <rect width="100%" height="100%" fill="url(#grid)"/>""")

            // Header title block
            appendLine(
                """  <text x="20" y="28" font-family="sans-serif" font-size="16" font-weight="bold" fill="#0F172A">${xmlEscape(project.title.ifBlank { "Build Maker Schematic" })} — ${xmlEscape(project.revision)}</text>"""
            )

            // Draw wires first so module headers remain readable
            wires.forEachIndexed { idx, wire ->
                val fromNode = nodeById[wire.fromNodeId] ?: return@forEachIndexed
                val toNode = nodeById[wire.toNodeId] ?: return@forEachIndexed
                val start = pinAnchor(fromNode, wire.fromPinId) ?: return@forEachIndexed
                val end = pinAnchor(toNode, wire.toPinId) ?: return@forEachIndexed
                val colorHex = String.format(Locale.US, "#%06X", wire.signalType.hexColor and 0xFFFFFF)
                val midX = ((start.first + end.first) / 2f) + ((idx % 3) - 1) * 14f
                appendLine(
                    """  <path d="M ${fmt(start.first)} ${fmt(start.second)} L ${fmt(midX)} ${fmt(start.second)} L ${fmt(midX)} ${fmt(end.second)} L ${fmt(end.first)} ${fmt(end.second)}" fill="none" stroke="$colorHex" stroke-width="2.6" stroke-linecap="round" stroke-linejoin="round"/>"""
                )
            }

            // Draw component blocks and pins
            nodes.forEach { node ->
                val h = nodeHeight(node)
                val headerColor = categoryColorHex(node.category)
                appendLine(
                    """  <rect x="${fmt(node.x)}" y="${fmt(node.y)}" width="${fmt(NODE_WIDTH)}" height="${fmt(h)}" rx="8" fill="#FFFFFF" stroke="#334155" stroke-width="1.5"/>"""
                )
                appendLine(
                    """  <rect x="${fmt(node.x)}" y="${fmt(node.y)}" width="${fmt(NODE_WIDTH)}" height="${fmt(NODE_HEADER_HEIGHT)}" rx="8" fill="$headerColor"/>"""
                )
                appendLine(
                    """  <text x="${fmt(node.x + 10f)}" y="${fmt(node.y + 18f)}" font-family="sans-serif" font-size="13" font-weight="bold" fill="#FFFFFF">${xmlEscape(node.label)}</text>"""
                )
                if (node.partNumber.isNotBlank()) {
                    appendLine(
                        """  <text x="${fmt(node.x + 10f)}" y="${fmt(node.y + 33f)}" font-family="monospace" font-size="10" fill="#E2E8F0">${xmlEscape(node.partNumber)}</text>"""
                    )
                }

                node.pins.forEach { pin ->
                    val anchor = pinAnchor(node, pin.id) ?: return@forEach
                    appendLine(
                        """  <circle cx="${fmt(anchor.first)}" cy="${fmt(anchor.second)}" r="4.5" fill="#0F172A" stroke="#FFFFFF" stroke-width="1.5"/>"""
                    )
                    if (pin.side == PinSide.LEFT) {
                        appendLine(
                            """  <text x="${fmt(anchor.first + 10f)}" y="${fmt(anchor.second + 4f)}" font-family="monospace" font-size="10" fill="#1E293B">${xmlEscape(pin.name)}</text>"""
                        )
                    } else {
                        appendLine(
                            """  <text x="${fmt(anchor.first - 10f)}" y="${fmt(anchor.second + 4f)}" text-anchor="end" font-family="monospace" font-size="10" fill="#1E293B">${xmlEscape(pin.name)}</text>"""
                        )
                    }
                }
            }

            appendLine("</svg>")
        }
    }

    private fun categoryColorHex(category: NodeCategory): String = when (category) {
        NodeCategory.MCU -> "#0F4C81"
        NodeCategory.SENSOR -> "#0F766E"
        NodeCategory.POWER -> "#B91C1C"
        NodeCategory.DRIVER -> "#B45309"
        NodeCategory.INTERFACE -> "#4338CA"
    }

    private fun mdCell(text: String): String =
        text.replace("\n", " ").replace("|", "\\|").trim()

    private fun csvEscape(value: String): String {
        val needsQuotes = value.contains(',') || value.contains('"') || value.contains('\n') || value.contains('\r')
        return if (needsQuotes) {
            "\"${value.replace("\"", "\"\"")}\""
        } else {
            value
        }
    }

    private fun xmlEscape(value: String): String = value
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&apos;")

    private fun fmt(v: Float): String = String.format(Locale.US, "%.1f", v)

    private fun formatUsd(amount: Double): String = String.format(Locale.US, "$%.2f", amount)

    private fun formatDecimal(value: Double): String = String.format(Locale.US, "%.2f", value)

    private fun formatUtc(epochMs: Long): String = isoUtcFormatter.format(Instant.ofEpochMilli(epochMs))
}
