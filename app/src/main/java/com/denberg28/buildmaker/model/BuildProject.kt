package com.denberg28.buildmaker.model

import kotlinx.serialization.Serializable
import java.util.UUID

// Schema — Authoritative Build Maker local project data model
// Increment CURRENT_SCHEMA_VERSION only when introducing breaking JSON changes and add migration
// handling in LocalProjectRepository before shipping.
const val CURRENT_SCHEMA_VERSION = 1

@Serializable
enum class ProductCategory(val displayName: String) {
    ESP32_CONTROLLER("ESP32 Controller"),
    SENSOR_MODULE("Sensor Module"),
    POWER_BOARD("Power / Supply"),
    ROBOTICS_KIT("Robotics / Mechatronics"),
    ENCLOSURE("Enclosure / Mechanical"),
    CUSTOM("Custom Engineering")
}

@Serializable
enum class ProjectStatus(val displayName: String) {
    DRAFT("Draft"),
    PROTOTYPE("Prototype"),
    VALIDATED("Bench Validated"),
    READY_TO_MARKET("Ready to Market")
}

@Serializable
enum class MediaType(val displayName: String) {
    PHOTO("Photo"),
    VIDEO("Video Clip"),
    SCHEMATIC_IMAGE("Schematic Image")
}

@Serializable
enum class CaptureRole(val displayName: String) {
    HERO_SHOT("Hero Shot"),
    WIRING_CLOSEUP("Wiring Close-up"),
    ASSEMBLY_STEP("Assembly Step"),
    BENCH_DEMO("Bench Demo"),
    SCHEMATIC_REF("Schematic Reference"),
    MARKETING_REEL("Marketing Reel")
}

@Serializable
enum class NodeCategory(val displayName: String) {
    MCU("MCU"),
    SENSOR("Sensor"),
    POWER("Power"),
    DRIVER("Driver / Load"),
    INTERFACE("Interface")
}

// Schematic — Pin voltage and bus classification
// Used by SchematicValidator to catch electrical wiring hazards (such as 5V into a 3.3V pin).
@Serializable
enum class PinRail(val shortLabel: String) {
    POWER_5V("5V"),
    POWER_3V3("3.3V"),
    POWER_VIN("VIN"),
    GND("GND"),
    I2C_SDA("SDA"),
    I2C_SCL("SCL"),
    SPI("SPI"),
    UART("UART"),
    GPIO_3V3("GPIO 3.3V"),
    GPIO_5V("GPIO 5V"),
    ANALOG("ADC"),
    PWM("PWM"),
    GENERIC("IO")
}

@Serializable
enum class PinSide {
    LEFT,
    RIGHT
}

@Serializable
enum class SignalType(val displayName: String, val defaultColorName: String, val hexColor: Long) {
    POWER_POS("Power (+)", "Red", 0xFFDC2626),
    GROUND("Ground (GND)", "Black", 0xFF1F2937),
    I2C("I2C Bus", "Blue", 0xFF2563EB),
    SPI("SPI Bus", "Purple", 0xFF7C3AED),
    UART("UART Serial", "Teal", 0xFF0D9488),
    PWM_SIGNAL("PWM / Control", "Amber", 0xFFD97706),
    ANALOG("Analog / ADC", "Green", 0xFF16A34A),
    DATA("General Signal", "Slate", 0xFF475569)
}

@Serializable
enum class TelemetrySource(val displayName: String) {
    ANDROID_SENSOR("Android Sensors"),
    ESP32_HTTP("ESP32 Wi-Fi HTTP"),
    SERIAL_JSON("Imported JSON")
}

@Serializable
data class SpecEntry(
    val id: String = newId(),
    val label: String,
    val value: String,
    val unit: String = ""
)

@Serializable
data class BomItem(
    val id: String = newId(),
    val name: String,
    val partNumber: String = "",
    val quantity: Int = 1,
    val unitCostUsd: Double = 0.0,
    val notes: String = ""
) {
    val lineTotalUsd: Double
        get() = (quantity.coerceAtLeast(0)) * unitCostUsd.coerceAtLeast(0.0)
}

@Serializable
data class MediaAsset(
    val id: String = newId(),
    val type: MediaType,
    val role: CaptureRole,
    val relativePath: String,
    val caption: String = "",
    val stepNumber: Int = 1,
    val createdAtMs: Long = System.currentTimeMillis(),
    val sizeBytes: Long = 0L,
    val durationMs: Long? = null
)

@Serializable
data class SchematicPin(
    val id: String = newId(),
    val name: String,
    val rail: PinRail = PinRail.GENERIC,
    val side: PinSide = PinSide.RIGHT
)

@Serializable
data class SchematicNode(
    val id: String = newId(),
    val templateId: String = "custom",
    val label: String,
    val partNumber: String = "",
    val category: NodeCategory = NodeCategory.MCU,
    val x: Float = 80f,
    val y: Float = 80f,
    val pins: List<SchematicPin> = emptyList()
)

@Serializable
data class WireConnection(
    val id: String = newId(),
    val fromNodeId: String,
    val fromPinId: String,
    val toNodeId: String,
    val toPinId: String,
    val signalType: SignalType = SignalType.DATA,
    val wireColor: String = signalType.defaultColorName,
    val wireGauge: String = "24 AWG",
    val notes: String = ""
)

@Serializable
data class SchematicDiagram(
    val nodes: List<SchematicNode> = emptyList(),
    val wires: List<WireConnection> = emptyList(),
    val notes: String = ""
)

@Serializable
data class TelemetryReading(
    val key: String,
    val value: Double,
    val unit: String
)

@Serializable
data class TelemetrySnapshot(
    val id: String = newId(),
    val source: TelemetrySource,
    val deviceLabel: String,
    val firmwareVersion: String = "",
    val capturedAtMs: Long = System.currentTimeMillis(),
    val readings: List<TelemetryReading> = emptyList(),
    val notes: String = ""
)

@Serializable
data class BuildProject(
    val id: String = newId(),
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    val title: String,
    val sku: String = "",
    val revision: String = "Rev A",
    val category: ProductCategory = ProductCategory.ESP32_CONTROLLER,
    val status: ProjectStatus = ProjectStatus.DRAFT,
    val tagline: String = "",
    val targetAudience: String = "",
    val summary: String = "",
    val highlights: List<String> = emptyList(),
    val specs: List<SpecEntry> = emptyList(),
    val bomItems: List<BomItem> = emptyList(),
    val mediaAssets: List<MediaAsset> = emptyList(),
    val schematic: SchematicDiagram = SchematicDiagram(),
    val telemetrySnapshots: List<TelemetrySnapshot> = emptyList(),
    val esp32Endpoint: String = DEFAULT_ESP32_ENDPOINT,
    val createdAtMs: Long = System.currentTimeMillis(),
    val updatedAtMs: Long = System.currentTimeMillis()
) {
    val totalBomCostUsd: Double
        get() = bomItems.sumOf { it.lineTotalUsd }
}

@Serializable
data class ProjectCatalogStore(
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    val projects: List<BuildProject> = emptyList()
)

// Hardware — Default local-LAN ESP32 SoftAP telemetry endpoint
// Change here if your bench fleet uses a different default subnet or path.
const val DEFAULT_ESP32_ENDPOINT = "http://192.168.4.1/api/telemetry"

fun newId(): String = UUID.randomUUID().toString()
