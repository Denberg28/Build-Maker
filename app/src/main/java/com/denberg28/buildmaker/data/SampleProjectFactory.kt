package com.denberg28.buildmaker.data

import com.denberg28.buildmaker.model.BomItem
import com.denberg28.buildmaker.model.BuildProject
import com.denberg28.buildmaker.model.ComponentCatalog
import com.denberg28.buildmaker.model.ProductCategory
import com.denberg28.buildmaker.model.ProjectStatus
import com.denberg28.buildmaker.model.SchematicDiagram
import com.denberg28.buildmaker.model.SignalType
import com.denberg28.buildmaker.model.SpecEntry
import com.denberg28.buildmaker.model.TelemetryReading
import com.denberg28.buildmaker.model.TelemetrySnapshot
import com.denberg28.buildmaker.model.TelemetrySource
import com.denberg28.buildmaker.model.WireConnection

// Demo — Built-in sample engineering build for quick evaluation and onboarding
// Uses real low-cost ESP32-C3 + BME280 + SSD1306 wiring so users can explore schematics and exports immediately.
object SampleProjectFactory {

    fun createSampleProject(): BuildProject {
        val mcuTemplate = ComponentCatalog.templates.first { it.id == "esp32_c3_supermini" }
        val sensorTemplate = ComponentCatalog.templates.first { it.id == "bme280_i2c" }
        val oledTemplate = ComponentCatalog.templates.first { it.id == "oled_ssd1306" }

        val mcu = ComponentCatalog.instantiate(mcuTemplate, x = 40f, y = 70f)
        val bme = ComponentCatalog.instantiate(sensorTemplate, x = 360f, y = 50f)
        val oled = ComponentCatalog.instantiate(oledTemplate, x = 360f, y = 240f)

        fun pinId(node: com.denberg28.buildmaker.model.SchematicNode, contains: String): String =
            node.pins.first { it.name.contains(contains, ignoreCase = true) }.id

        val wires = listOf(
            WireConnection(
                fromNodeId = mcu.id,
                fromPinId = pinId(mcu, "3V3"),
                toNodeId = bme.id,
                toPinId = pinId(bme, "VCC"),
                signalType = SignalType.POWER_POS,
                wireColor = "Red",
                wireGauge = "26 AWG",
                notes = "3.3V regulated supply to BME280"
            ),
            WireConnection(
                fromNodeId = mcu.id,
                fromPinId = pinId(mcu, "GND"),
                toNodeId = bme.id,
                toPinId = pinId(bme, "GND"),
                signalType = SignalType.GROUND,
                wireColor = "Black",
                wireGauge = "26 AWG",
                notes = "Shared ground return"
            ),
            WireConnection(
                fromNodeId = mcu.id,
                fromPinId = pinId(mcu, "SDA"),
                toNodeId = bme.id,
                toPinId = pinId(bme, "SDA"),
                signalType = SignalType.I2C,
                wireColor = "Blue",
                wireGauge = "26 AWG",
                notes = "I2C SDA (addr 0x76)"
            ),
            WireConnection(
                fromNodeId = mcu.id,
                fromPinId = pinId(mcu, "SCL"),
                toNodeId = bme.id,
                toPinId = pinId(bme, "SCL"),
                signalType = SignalType.I2C,
                wireColor = "Yellow",
                wireGauge = "26 AWG",
                notes = "I2C SCL (400 kHz)"
            ),
            WireConnection(
                fromNodeId = mcu.id,
                fromPinId = pinId(mcu, "3V3"),
                toNodeId = oled.id,
                toPinId = pinId(oled, "VDD"),
                signalType = SignalType.POWER_POS,
                wireColor = "Red",
                wireGauge = "26 AWG",
                notes = "3.3V rail to SSD1306 OLED"
            ),
            WireConnection(
                fromNodeId = mcu.id,
                fromPinId = pinId(mcu, "GND"),
                toNodeId = oled.id,
                toPinId = pinId(oled, "GND"),
                signalType = SignalType.GROUND,
                wireColor = "Black",
                wireGauge = "26 AWG",
                notes = "Shared ground return"
            ),
            WireConnection(
                fromNodeId = mcu.id,
                fromPinId = pinId(mcu, "SDA"),
                toNodeId = oled.id,
                toPinId = pinId(oled, "SDA"),
                signalType = SignalType.I2C,
                wireColor = "Blue",
                wireGauge = "26 AWG",
                notes = "Shared I2C bus (addr 0x3C)"
            ),
            WireConnection(
                fromNodeId = mcu.id,
                fromPinId = pinId(mcu, "SCL"),
                toNodeId = oled.id,
                toPinId = pinId(oled, "SCL"),
                signalType = SignalType.I2C,
                wireColor = "Yellow",
                wireGauge = "26 AWG",
                notes = "Shared I2C bus"
            )
        )

        return BuildProject(
            title = "AirPulse C3 Bench Sensor Node",
            sku = "BM-AP-C3-01",
            revision = "Rev B",
            category = ProductCategory.SENSOR_MODULE,
            status = ProjectStatus.PROTOTYPE,
            tagline = "Sub-$8 Wi-Fi environmental & barometric telemetry module built on ESP32-C3.",
            targetAudience = "Hardware labs, greenhouse automation builders, and IoT kit makers",
            summary = "Compact USB-C powered ESP32-C3 node pairing a BME280 environmental sensor and 0.96\" OLED display on a single 3.3V I2C bus. Exposes a local read-only JSON telemetry endpoint for instant bench verification and zero-cloud deployment.",
            highlights = listOf(
                "Total BOM under $8 using commodity off-the-shelf modules",
                "Single 3.3V I2C bus with shared SDA/SCL for clean 4-wire harnesses",
                "Local JSON telemetry API — works offline over SoftAP or bench Wi-Fi",
                "Zero soldering required when assembled with Dupont jumper harness"
            ),
            specs = listOf(
                SpecEntry(label = "MCU", value = "ESP32-C3 RISC-V 160 MHz", unit = ""),
                SpecEntry(label = "Supply Input", value = "5.0", unit = "V USB-C"),
                SpecEntry(label = "Logic Level", value = "3.3", unit = "V"),
                SpecEntry(label = "Average Current", value = "68", unit = "mA"),
                SpecEntry(label = "Sensor Bus", value = "I2C 400", unit = "kHz")
            ),
            bomItems = listOf(
                BomItem(name = "ESP32-C3 SuperMini", partNumber = "ESP32-C3FN4", quantity = 1, unitCostUsd = 2.40, notes = "USB-C variant"),
                BomItem(name = "BME280 Breakout (3.3V)", partNumber = "GY-BME280-3.3", quantity = 1, unitCostUsd = 1.90, notes = "I2C address 0x76"),
                BomItem(name = "0.96\" I2C OLED", partNumber = "SSD1306-128x64", quantity = 1, unitCostUsd = 2.10, notes = "I2C address 0x3C"),
                BomItem(name = "Dupont Jumper Harness", partNumber = "F-F 10cm 26AWG", quantity = 8, unitCostUsd = 0.08, notes = "Color-coded")
            ),
            schematic = SchematicDiagram(
                nodes = listOf(mcu, bme, oled),
                wires = wires,
                notes = "Keep I2C jumper leads under 15 cm for reliable 400 kHz signaling. Do not connect 5V directly to BME280 VCC."
            ),
            telemetrySnapshots = listOf(
                TelemetrySnapshot(
                    source = TelemetrySource.SERIAL_JSON,
                    deviceLabel = "AirPulse-C3-Sample",
                    firmwareVersion = "0.1.0",
                    readings = listOf(
                        TelemetryReading("Supply Rail", 3.29, "V"),
                        TelemetryReading("Temperature", 24.6, "C"),
                        TelemetryReading("Humidity", 48.2, "%RH"),
                        TelemetryReading("Pressure", 1012.4, "hPa")
                    ),
                    notes = "Sample reference bench snapshot (replace with live hardware capture)."
                )
            )
        )
    }
}
