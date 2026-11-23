package com.denberg28.buildmaker.domain

import com.denberg28.buildmaker.model.PinRail
import com.denberg28.buildmaker.model.SchematicDiagram
import com.denberg28.buildmaker.model.SchematicNode
import com.denberg28.buildmaker.model.SchematicPin
import com.denberg28.buildmaker.model.SignalType

// Validation — Electrical & schematic sanity rules
// Add or adjust rules here to tune wiring checks shown in the Schematic & Wiring tab and datasheet export.
enum class ValidationSeverity {
    ERROR,
    WARNING
}

data class SchematicIssue(
    val severity: ValidationSeverity,
    val code: String,
    val message: String,
    val wireId: String? = null
)

object SchematicValidator {

    private val powerRails = setOf(PinRail.POWER_5V, PinRail.POWER_3V3, PinRail.POWER_VIN)
    private val threeVoltSensitiveRails = setOf(PinRail.POWER_3V3, PinRail.GPIO_3V3)

    fun validate(diagram: SchematicDiagram): List<SchematicIssue> {
        val issues = mutableListOf<SchematicIssue>()
        val nodeById = diagram.nodes.associateBy { it.id }
        val seenPairs = mutableSetOf<Set<String>>()

        var hasGroundWire = false

        for (wire in diagram.wires) {
            val fromNode = nodeById[wire.fromNodeId]
            val toNode = nodeById[wire.toNodeId]
            val fromPin = fromNode?.pins?.firstOrNull { it.id == wire.fromPinId }
            val toPin = toNode?.pins?.firstOrNull { it.id == wire.toPinId }

            if (fromNode == null || toNode == null || fromPin == null || toPin == null) {
                issues += SchematicIssue(
                    severity = ValidationSeverity.ERROR,
                    code = "DANGLING_WIRE",
                    message = "Wire references a removed component or pin.",
                    wireId = wire.id
                )
                continue
            }

            if (wire.fromNodeId == wire.toNodeId && wire.fromPinId == wire.toPinId) {
                issues += SchematicIssue(
                    severity = ValidationSeverity.ERROR,
                    code = "SELF_LOOP",
                    message = "${fromNode.label}.${fromPin.name} is wired to itself.",
                    wireId = wire.id
                )
                continue
            }

            val endpointKey = setOf("${wire.fromNodeId}:${wire.fromPinId}", "${wire.toNodeId}:${wire.toPinId}")
            if (!seenPairs.add(endpointKey)) {
                issues += SchematicIssue(
                    severity = ValidationSeverity.WARNING,
                    code = "DUPLICATE_WIRE",
                    message = "Duplicate wire between ${fromNode.label}.${fromPin.name} and ${toNode.label}.${toPin.name}.",
                    wireId = wire.id
                )
            }

            if (fromPin.rail == PinRail.GND || toPin.rail == PinRail.GND || wire.signalType == SignalType.GROUND) {
                hasGroundWire = true
            }

            checkElectricalSafety(fromNode, fromPin, toNode, toPin, wire.id, issues)
        }

        // Validation — Common ground reference check
        // Multi-module embedded systems require a shared GND return path for reliable signals.
        if (diagram.nodes.size >= 2 && diagram.wires.isNotEmpty() && !hasGroundWire) {
            issues += SchematicIssue(
                severity = ValidationSeverity.WARNING,
                code = "MISSING_COMMON_GND",
                message = "No GND connection documented between modules. Add a shared ground return."
            )
        }

        return issues
    }

    private fun checkElectricalSafety(
        fromNode: SchematicNode,
        fromPin: SchematicPin,
        toNode: SchematicNode,
        toPin: SchematicPin,
        wireId: String,
        issues: MutableList<SchematicIssue>
    ) {
        val pair = setOf(fromPin.rail, toPin.rail)

        // Direct short between power rail and GND
        if (PinRail.GND in pair && pair.any { it in powerRails }) {
            issues += SchematicIssue(
                severity = ValidationSeverity.ERROR,
                code = "POWER_GND_SHORT",
                message = "Direct power-to-ground short: ${fromNode.label}.${fromPin.name} (${fromPin.rail.shortLabel}) to ${toNode.label}.${toPin.name} (${toPin.rail.shortLabel}).",
                wireId = wireId
            )
            return
        }

        // 5V rail wired directly into a 3.3V-only rail or GPIO (common ESP32 damage cause)
        if (PinRail.POWER_5V in pair && pair.any { it in threeVoltSensitiveRails }) {
            issues += SchematicIssue(
                severity = ValidationSeverity.ERROR,
                code = "VOLTAGE_MISMATCH_5V_3V3",
                message = "Overvoltage hazard: 5V connected to 3.3V rail/IO (${fromNode.label}.${fromPin.name} <-> ${toNode.label}.${toPin.name}). Use a regulator or level shifter.",
                wireId = wireId
            )
        }

        // Crossed I2C SDA and SCL lines
        if (PinRail.I2C_SDA in pair && PinRail.I2C_SCL in pair) {
            issues += SchematicIssue(
                severity = ValidationSeverity.WARNING,
                code = "I2C_CROSSED_LINES",
                message = "I2C bus lines crossed: SDA connected to SCL (${fromNode.label}.${fromPin.name} <-> ${toNode.label}.${toPin.name}).",
                wireId = wireId
            )
        }
    }
}
