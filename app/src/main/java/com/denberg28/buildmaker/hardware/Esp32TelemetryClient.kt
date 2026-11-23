package com.denberg28.buildmaker.hardware

import com.denberg28.buildmaker.domain.TelemetryLimits
import com.denberg28.buildmaker.domain.TelemetryParseResult
import com.denberg28.buildmaker.domain.TelemetryParser
import com.denberg28.buildmaker.model.TelemetrySource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection

// Hardware — Bounded read-only HTTP client for local-LAN ESP32 telemetry nodes
// Enforces connect/read timeouts, payload byte cap, and private-LAN host checks (no actuator commands).
object Esp32TelemetryClient {

    suspend fun fetchSnapshot(endpointUrl: String): TelemetryParseResult = withContext(Dispatchers.IO) {
        val uri = TelemetryParser.validateEndpointUrl(endpointUrl).getOrElse { err ->
            return@withContext TelemetryParseResult.Failure(err.message ?: "Invalid endpoint URL.")
        }

        var connection: HttpURLConnection? = null
        try {
            connection = (uri.toURL().openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = TelemetryLimits.CONNECT_TIMEOUT_MS
                readTimeout = TelemetryLimits.READ_TIMEOUT_MS
                instanceFollowRedirects = false
                setRequestProperty("Accept", "application/json")
            }

            val code = connection.responseCode
            if (code !in 200..299) {
                return@withContext TelemetryParseResult.Failure("ESP32 responded with HTTP $code.")
            }

            val rawBody = connection.inputStream.use { stream ->
                val out = ByteArrayOutputStream()
                val buf = ByteArray(1024)
                var total = 0
                while (true) {
                    val read = stream.read(buf)
                    if (read < 0) break
                    total += read
                    if (total > TelemetryLimits.MAX_PAYLOAD_BYTES) {
                        return@withContext TelemetryParseResult.Failure(
                            "Response exceeded ${TelemetryLimits.MAX_PAYLOAD_BYTES} byte limit."
                        )
                    }
                    out.write(buf, 0, read)
                }
                out.toString(Charsets.UTF_8.name())
            }

            TelemetryParser.parseJson(rawBody, TelemetrySource.ESP32_HTTP)
        } catch (e: Exception) {
            TelemetryParseResult.Failure("ESP32 connection failed: ${e.message ?: e.javaClass.simpleName}")
        } finally {
            connection?.disconnect()
        }
    }
}
