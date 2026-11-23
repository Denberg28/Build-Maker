package com.denberg28.buildmaker.domain

import com.denberg28.buildmaker.model.TelemetryReading
import com.denberg28.buildmaker.model.TelemetrySnapshot
import com.denberg28.buildmaker.model.TelemetrySource
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.net.URI

// Hardware — ESP32 read-only telemetry protocol limits & validation
// Keep payload cap and value bounds synchronized with firmware/esp32_telemetry_node/telemetry_format.h.
object TelemetryLimits {
    const val MAX_PAYLOAD_BYTES = 8_192
    const val MAX_READINGS = 32
    const val CONNECT_TIMEOUT_MS = 3_000
    const val READ_TIMEOUT_MS = 3_000
    const val MIN_VALID_VALUE = -1_000_000.0
    const val MAX_VALID_VALUE = 1_000_000.0
}

@Serializable
data class Esp32TelemetryPayload(
    val device: String = "",
    val fw: String = "",
    val uptime_ms: Long = 0L,
    val vcc_mv: Int? = null,
    val readings: List<Esp32ReadingDto> = emptyList()
)

@Serializable
data class Esp32ReadingDto(
    val key: String = "",
    val value: Double = Double.NaN,
    val unit: String = ""
)

sealed class TelemetryParseResult {
    data class Success(val snapshot: TelemetrySnapshot, val warnings: List<String> = emptyList()) : TelemetryParseResult()
    data class Failure(val reason: String) : TelemetryParseResult()
}

object TelemetryParser {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = false
    }

    // Security — Validate endpoint before opening a local HTTP connection
    // Cleartext HTTP is allowed only for private LAN / SoftAP / localhost / .local mDNS targets.
    fun validateEndpointUrl(rawUrl: String): Result<URI> {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) {
            return Result.failure(IllegalArgumentException("Endpoint URL cannot be blank."))
        }
        val uri = try {
            URI(trimmed)
        } catch (e: Exception) {
            return Result.failure(IllegalArgumentException("Malformed URL: ${e.message}"))
        }

        val scheme = uri.scheme?.lowercase() ?: ""
        val host = uri.host?.lowercase() ?: ""
        if (scheme !in setOf("http", "https")) {
            return Result.failure(IllegalArgumentException("Only http:// or https:// endpoints are supported."))
        }
        if (host.isEmpty()) {
            return Result.failure(IllegalArgumentException("Endpoint URL must include a host or IP address."))
        }
        if (scheme == "http" && !isPrivateOrLocalHost(host)) {
            return Result.failure(
                IllegalArgumentException(
                    "Cleartext HTTP is restricted to local LAN/SoftAP hosts (192.168.x.x, 10.x.x.x, 172.16-31.x.x, localhost, *.local). Use HTTPS for public hosts."
                )
            )
        }
        return Result.success(uri)
    }

    fun isPrivateOrLocalHost(host: String): Boolean {
        val normalized = host.lowercase().trim()
        if (normalized == "localhost" || normalized == "127.0.0.1" || normalized.endsWith(".local")) {
            return true
        }
        val parts = normalized.split(".")
        if (parts.size != 4) return false
        val octets = parts.map { it.toIntOrNull() ?: return false }
        if (octets.any { it !in 0..255 }) return false
        val (a, b) = octets[0] to octets[1]
        return when {
            a == 10 -> true
            a == 192 && b == 168 -> true
            a == 172 && b in 16..31 -> true
            a == 169 && b == 254 -> true
            else -> false
        }
    }

    fun parseJson(
        rawJson: String,
        source: TelemetrySource,
        capturedAtMs: Long = System.currentTimeMillis()
    ): TelemetryParseResult {
        val bytes = rawJson.toByteArray(Charsets.UTF_8)
        if (bytes.isEmpty()) {
            return TelemetryParseResult.Failure("Telemetry payload is empty.")
        }
        if (bytes.size > TelemetryLimits.MAX_PAYLOAD_BYTES) {
            return TelemetryParseResult.Failure(
                "Telemetry payload exceeds ${TelemetryLimits.MAX_PAYLOAD_BYTES} byte safety cap."
            )
        }

        val payload = try {
            json.decodeFromString(Esp32TelemetryPayload.serializer(), rawJson)
        } catch (e: Exception) {
            return TelemetryParseResult.Failure("Invalid telemetry JSON: ${e.message ?: "parse error"}")
        }

        val deviceLabel = payload.device.trim().take(64)
        if (deviceLabel.isEmpty()) {
            return TelemetryParseResult.Failure("Telemetry JSON must contain a non-empty 'device' identifier.")
        }

        val warnings = mutableListOf<String>()
        val readings = mutableListOf<TelemetryReading>()

        if (payload.vcc_mv != null) {
            if (payload.vcc_mv in 1_000..30_000) {
                readings += TelemetryReading("Supply Rail", payload.vcc_mv / 1000.0, "V")
            } else {
                warnings += "Ignored out-of-range vcc_mv=${payload.vcc_mv}."
            }
        }

        val limitedDtos = if (payload.readings.size > TelemetryLimits.MAX_READINGS) {
            warnings += "Truncated readings to ${TelemetryLimits.MAX_READINGS} items."
            payload.readings.take(TelemetryLimits.MAX_READINGS)
        } else {
            payload.readings
        }

        for (dto in limitedDtos) {
            val key = dto.key.trim().take(48)
            val unit = dto.unit.trim().take(16)
            if (key.isEmpty()) {
                warnings += "Skipped reading with empty key."
                continue
            }
            if (!dto.value.isFinite() ||
                dto.value < TelemetryLimits.MIN_VALID_VALUE ||
                dto.value > TelemetryLimits.MAX_VALID_VALUE
            ) {
                warnings += "Skipped out-of-bounds reading '$key'."
                continue
            }
            readings += TelemetryReading(key = key, value = dto.value, unit = unit)
        }

        if (readings.isEmpty()) {
            return TelemetryParseResult.Failure("No valid numeric readings found in telemetry payload.")
        }

        val uptimeNote = if (payload.uptime_ms > 0) "Uptime ${payload.uptime_ms / 1000}s" else ""
        val warningNote = if (warnings.isNotEmpty()) warnings.joinToString(" ") else ""
        val combinedNotes = listOf(uptimeNote, warningNote).filter { it.isNotBlank() }.joinToString(" | ")

        return TelemetryParseResult.Success(
            snapshot = TelemetrySnapshot(
                source = source,
                deviceLabel = deviceLabel,
                firmwareVersion = payload.fw.trim().take(32),
                capturedAtMs = capturedAtMs,
                readings = readings,
                notes = combinedNotes
            ),
            warnings = warnings
        )
    }
}
