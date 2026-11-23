package com.denberg28.buildmaker

import com.denberg28.buildmaker.domain.SchematicValidator
import com.denberg28.buildmaker.domain.ValidationSeverity
import com.denberg28.buildmaker.model.ComponentCatalog
import com.denberg28.buildmaker.model.PinRail
import com.denberg28.buildmaker.model.SchematicDiagram
import com.denberg28.buildmaker.model.SignalType
import com.denberg28.buildmaker.model.WireConnection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SchematicValidatorTest {

    @Test
    fun detects5vTo3v3OvervoltageHazard() {
        val mcu = ComponentCatalog.instantiate(
            ComponentCatalog.templates.first { it.id == "esp32_c3_supermini" },
            x = 20f,
            y = 40f
        )
        val sensor = ComponentCatalog.instantiate(
            ComponentCatalog.templates.first { it.id == "bme280_i2c" },
            x = 320f,
            y = 40f
        )

        val pin5v = mcu.pins.first { it.rail == PinRail.POWER_5V }
        val pin3v3 = sensor.pins.first { it.rail == PinRail.POWER_3V3 }
        val gndA = mcu.pins.first { it.rail == PinRail.GND }
        val gndB = sensor.pins.first { it.rail == PinRail.GND }

        val diagram = SchematicDiagram(
            nodes = listOf(mcu, sensor),
            wires = listOf(
                WireConnection(
                    fromNodeId = mcu.id,
                    fromPinId = pin5v.id,
                    toNodeId = sensor.id,
                    toPinId = pin3v3.id,
                    signalType = SignalType.POWER_POS
                ),
                WireConnection(
                    fromNodeId = mcu.id,
                    fromPinId = gndA.id,
                    toNodeId = sensor.id,
                    toPinId = gndB.id,
                    signalType = SignalType.GROUND
                )
            )
        )

        val issues = SchematicValidator.validate(diagram)
        assertTrue(issues.any { it.code == "VOLTAGE_MISMATCH_5V_3V3" && it.severity == ValidationSeverity.ERROR })
    }

    @Test
    fun detectsPowerToGroundShort() {
        val mcu = ComponentCatalog.instantiate(
            ComponentCatalog.templates.first { it.id == "esp32_c3_supermini" },
            x = 20f,
            y = 40f
        )
        val pin3v3 = mcu.pins.first { it.rail == PinRail.POWER_3V3 }
        val pinGnd = mcu.pins.first { it.rail == PinRail.GND }

        val diagram = SchematicDiagram(
            nodes = listOf(mcu),
            wires = listOf(
                WireConnection(
                    fromNodeId = mcu.id,
                    fromPinId = pin3v3.id,
                    toNodeId = mcu.id,
                    toPinId = pinGnd.id,
                    signalType = SignalType.POWER_POS
                )
            )
        )

        val issues = SchematicValidator.validate(diagram)
        assertTrue(issues.any { it.code == "POWER_GND_SHORT" && it.severity == ValidationSeverity.ERROR })
    }

    @Test
    fun warnsOnMissingCommonGroundAndCrossedI2c() {
        val mcu = ComponentCatalog.instantiate(
            ComponentCatalog.templates.first { it.id == "esp32_c3_supermini" },
            x = 20f,
            y = 40f
        )
        val sensor = ComponentCatalog.instantiate(
            ComponentCatalog.templates.first { it.id == "bme280_i2c" },
            x = 320f,
            y = 40f
        )
        val mcuSda = mcu.pins.first { it.rail == PinRail.I2C_SDA }
        val sensorScl = sensor.pins.first { it.rail == PinRail.I2C_SCL }

        val diagram = SchematicDiagram(
            nodes = listOf(mcu, sensor),
            wires = listOf(
                WireConnection(
                    fromNodeId = mcu.id,
                    fromPinId = mcuSda.id,
                    toNodeId = sensor.id,
                    toPinId = sensorScl.id,
                    signalType = SignalType.I2C
                )
            )
        )

        val issues = SchematicValidator.validate(diagram)
        assertTrue(issues.any { it.code == "I2C_CROSSED_LINES" && it.severity == ValidationSeverity.WARNING })
        assertTrue(issues.any { it.code == "MISSING_COMMON_GND" && it.severity == ValidationSeverity.WARNING })
    }

    @Test
    fun sampleProjectSchematicPassesCleanly() {
        val sample = com.denberg28.buildmaker.data.SampleProjectFactory.createSampleProject()
        val issues = SchematicValidator.validate(sample.schematic)
        assertEquals(emptyList<Any>(), issues)
    }
}
