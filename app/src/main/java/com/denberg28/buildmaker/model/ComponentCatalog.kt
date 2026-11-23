package com.denberg28.buildmaker.model

// Schematic — Built-in low-cost embedded component library
// Edit or append templates here to expand the quick-add palette in the Schematic & Wiring tab.
data class ComponentTemplate(
    val id: String,
    val label: String,
    val partNumber: String,
    val category: NodeCategory,
    val estimatedUnitCostUsd: Double,
    val description: String,
    val pins: List<Pair<String, Pair<PinRail, PinSide>>>
)

object ComponentCatalog {

    val templates: List<ComponentTemplate> = listOf(
        ComponentTemplate(
            id = "esp32_c3_supermini",
            label = "ESP32-C3 SuperMini",
            partNumber = "ESP32-C3FN4",
            category = NodeCategory.MCU,
            estimatedUnitCostUsd = 2.40,
            description = "Low-cost RISC-V Wi-Fi/BLE MCU with USB-C and 3.3V I/O.",
            pins = listOf(
                "5V" to (PinRail.POWER_5V to PinSide.LEFT),
                "GND" to (PinRail.GND to PinSide.LEFT),
                "3V3" to (PinRail.POWER_3V3 to PinSide.LEFT),
                "GPIO8 (SDA)" to (PinRail.I2C_SDA to PinSide.RIGHT),
                "GPIO9 (SCL)" to (PinRail.I2C_SCL to PinSide.RIGHT),
                "GPIO2 (ADC)" to (PinRail.ANALOG to PinSide.RIGHT),
                "GPIO4 (PWM)" to (PinRail.PWM to PinSide.RIGHT),
                "TX / RX" to (PinRail.UART to PinSide.RIGHT)
            )
        ),
        ComponentTemplate(
            id = "esp32_devkit_v1",
            label = "ESP32 DevKit v1",
            partNumber = "ESP-WROOM-32",
            category = NodeCategory.MCU,
            estimatedUnitCostUsd = 3.80,
            description = "Dual-core Wi-Fi/BT MCU for bench telemetry and sensor hubs.",
            pins = listOf(
                "VIN (5V)" to (PinRail.POWER_5V to PinSide.LEFT),
                "GND" to (PinRail.GND to PinSide.LEFT),
                "3V3" to (PinRail.POWER_3V3 to PinSide.LEFT),
                "GPIO21 (SDA)" to (PinRail.I2C_SDA to PinSide.RIGHT),
                "GPIO22 (SCL)" to (PinRail.I2C_SCL to PinSide.RIGHT),
                "GPIO34 (ADC)" to (PinRail.ANALOG to PinSide.RIGHT),
                "GPIO18 (SPI)" to (PinRail.SPI to PinSide.RIGHT),
                "GPIO25 (PWM)" to (PinRail.PWM to PinSide.RIGHT)
            )
        ),
        ComponentTemplate(
            id = "bme280_i2c",
            label = "BME280 Env Sensor",
            partNumber = "GY-BME280-3.3",
            category = NodeCategory.SENSOR,
            estimatedUnitCostUsd = 1.90,
            description = "I2C temperature, humidity, and barometric pressure breakout (3.3V).",
            pins = listOf(
                "VCC (3.3V)" to (PinRail.POWER_3V3 to PinSide.LEFT),
                "GND" to (PinRail.GND to PinSide.LEFT),
                "SDA" to (PinRail.I2C_SDA to PinSide.LEFT),
                "SCL" to (PinRail.I2C_SCL to PinSide.LEFT)
            )
        ),
        ComponentTemplate(
            id = "mpu6050_imu",
            label = "MPU6050 6-Axis IMU",
            partNumber = "GY-521",
            category = NodeCategory.SENSOR,
            estimatedUnitCostUsd = 1.45,
            description = "Low-cost 3-axis accelerometer + gyroscope on I2C.",
            pins = listOf(
                "VCC (3.3V)" to (PinRail.POWER_3V3 to PinSide.LEFT),
                "GND" to (PinRail.GND to PinSide.LEFT),
                "SDA" to (PinRail.I2C_SDA to PinSide.LEFT),
                "SCL" to (PinRail.I2C_SCL to PinSide.LEFT),
                "INT" to (PinRail.GPIO_3V3 to PinSide.RIGHT)
            )
        ),
        ComponentTemplate(
            id = "oled_ssd1306",
            label = "0.96\" OLED Display",
            partNumber = "SSD1306-I2C",
            category = NodeCategory.INTERFACE,
            estimatedUnitCostUsd = 2.10,
            description = "128x64 monochrome I2C status display for standalone bench readout.",
            pins = listOf(
                "VDD (3.3V)" to (PinRail.POWER_3V3 to PinSide.LEFT),
                "GND" to (PinRail.GND to PinSide.LEFT),
                "SDA" to (PinRail.I2C_SDA to PinSide.LEFT),
                "SCL" to (PinRail.I2C_SCL to PinSide.LEFT)
            )
        ),
        ComponentTemplate(
            id = "buck_5v_3v3",
            label = "Buck Regulator",
            partNumber = "MP1584EN / AMS1117",
            category = NodeCategory.POWER,
            estimatedUnitCostUsd = 0.85,
            description = "Low-cost DC-DC step-down supply with regulated 5V and 3.3V taps.",
            pins = listOf(
                "VIN+" to (PinRail.POWER_VIN to PinSide.LEFT),
                "GND_IN" to (PinRail.GND to PinSide.LEFT),
                "5V_OUT" to (PinRail.POWER_5V to PinSide.RIGHT),
                "3V3_OUT" to (PinRail.POWER_3V3 to PinSide.RIGHT),
                "GND_OUT" to (PinRail.GND to PinSide.RIGHT)
            )
        ),
        ComponentTemplate(
            id = "mosfet_driver",
            label = "MOSFET / Relay Stage",
            partNumber = "IRLZ44N / Opto-Relay",
            category = NodeCategory.DRIVER,
            estimatedUnitCostUsd = 1.20,
            description = "Low-side MOSFET or opto-isolated load switch with flyback diode.",
            pins = listOf(
                "SIG (PWM)" to (PinRail.PWM to PinSide.LEFT),
                "GND" to (PinRail.GND to PinSide.LEFT),
                "VCC (5V)" to (PinRail.POWER_5V to PinSide.LEFT),
                "LOAD+" to (PinRail.POWER_VIN to PinSide.RIGHT),
                "LOAD-" to (PinRail.GENERIC to PinSide.RIGHT)
            )
        ),
        ComponentTemplate(
            id = "custom_block",
            label = "Custom Module",
            partNumber = "USER-MOD",
            category = NodeCategory.INTERFACE,
            estimatedUnitCostUsd = 0.0,
            description = "Generic 4-pin module block for custom PCBs or connectors.",
            pins = listOf(
                "VCC (3.3V)" to (PinRail.POWER_3V3 to PinSide.LEFT),
                "GND" to (PinRail.GND to PinSide.LEFT),
                "SIG_1" to (PinRail.GPIO_3V3 to PinSide.RIGHT),
                "SIG_2" to (PinRail.GENERIC to PinSide.RIGHT)
            )
        )
    )

    fun instantiate(
        template: ComponentTemplate,
        x: Float,
        y: Float,
        customLabel: String? = null
    ): SchematicNode {
        return SchematicNode(
            templateId = template.id,
            label = customLabel?.takeIf { it.isNotBlank() } ?: template.label,
            partNumber = template.partNumber,
            category = template.category,
            x = x,
            y = y,
            pins = template.pins.map { (pinName, railAndSide) ->
                SchematicPin(
                    name = pinName,
                    rail = railAndSide.first,
                    side = railAndSide.second
                )
            }
        )
    }
}
