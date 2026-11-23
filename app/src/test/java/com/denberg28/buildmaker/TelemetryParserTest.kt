package com.denberg28.buildmaker

import com.denberg28.buildmaker.domain.TelemetryLimits
import com.denberg28.buildmaker.domain.TelemetryParseResult
import com.denberg28.buildmaker.domain.TelemetryParser
import com.denberg28.buildmaker.model.TelemetrySource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TelemetryParserTest {

    @Test
    fun parsesValidEsp32TelemetryPayload() {
        val payload = """
            {
              "device": "AirPulse-C3-01",
              "fw": "0.1.0",
              "uptime_ms": 42000,
              "vcc_mv": 3290,
              "readings": [
                {"key": "Temperature", "value": 24.5, "unit": "C"},
                {"key": "Humidity", "value": 51.0, "unit": "%RH"}
              ]
            }
        """.trimIndent()

        val result = TelemetryParser.parseJson(payload, TelemetrySource.ESP32_HTTP, capturedAtMs = 1000L)
        assertTrue(result is TelemetryParseResult.Success)
        val success = result as TelemetryParseResult.Success
        assertEquals("AirPulse-C3-01", success.snapshot.deviceLabel)
        assertEquals("0.1.0", success.snapshot.firmwareVersion)
        assertEquals(3, success.snapshot.readings.size) // Supply Rail + Temp + Humidity
        assertEquals(3.29, success.snapshot.readings.first().value, 0.001)
    }

    @Test
    fun rejectsMalformedAndOversizedPayloads() {
        val malformed = TelemetryParser.parseJson("{broken-json", TelemetrySource.SERIAL_JSON)
        assertTrue(malformed is TelemetryParseResult.Failure)

        val oversized = " ".repeat(TelemetryLimits.MAX_PAYLOAD_BYTES + 10)
        val tooBig = TelemetryParser.parseJson(oversized, TelemetrySource.ESP32_HTTP)
        assertTrue(tooBig is TelemetryParseResult.Failure)
    }

    @Test
    fun rejectsCleartextPublicHostsWhileAllowingLocalLan() {
        assertTrue(TelemetryParser.validateEndpointUrl("http://192.168.4.1/api/telemetry").isSuccess)
        assertTrue(TelemetryParser.validateEndpointUrl("http://10.0.0.42/api/telemetry").isSuccess)
        assertTrue(TelemetryParser.validateEndpointUrl("http://esp32-node.local/api/telemetry").isSuccess)
        assertTrue(TelemetryParser.validateEndpointUrl("https://example.com/api/telemetry").isSuccess)

        assertFalse(TelemetryParser.validateEndpointUrl("http://example.com/api/telemetry").isSuccess)
        assertFalse(TelemetryParser.validateEndpointUrl("ftp://192.168.4.1/data").isSuccess)
        assertFalse(TelemetryParser.validateEndpointUrl("").isSuccess)
    }
}
