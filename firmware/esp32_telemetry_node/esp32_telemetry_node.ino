/*
 * Build Maker — Companion ESP32 Read-Only Telemetry Node (v0.1.0-rc.1)
 *
 * Target hardware: Low-cost ESP32-C3 SuperMini or ESP32 DevKit v1 (3.3V logic).
 * Safety boundary: Strictly READ-ONLY observation endpoint (GET /api/telemetry).
 *                  Never drives motors, relays, or physical actuators.
 *
 * Default SoftAP:
 *   SSID: BuildMaker-Node
 *   IP:   http://192.168.4.1/api/telemetry
 */

#include <WiFi.h>
#include <WebServer.h>
#include "telemetry_format.h"

// Hardware — Bench Wi-Fi SoftAP & ADC configuration
// Change PIN_ADC_SENSE to match your board's voltage divider pin (max 3.3V input!).
static const char* AP_SSID = "BuildMaker-Node";
static const char* AP_PASS = "buildmaker123";
static const char* DEVICE_ID = "ESP32-Bench-Node";
static const char* FW_VERSION = "0.1.0-rc.1";

static constexpr int PIN_ADC_SENSE = 2;       // ESP32-C3 GPIO2 (ADC1_CH2), 3.3V max
static constexpr float DIVIDER_RATIO = 2.0f;  // Adjust for resistor divider on sense rail
static constexpr uint16_t HTTP_PORT = 80;

WebServer server(HTTP_PORT);

static void handleTelemetryGet() {
    const int adcMv = analogReadMilliVolts(PIN_ADC_SENSE);
    const double senseVolts = (adcMv * DIVIDER_RATIO) / 1000.0;
    const int rssi = WiFi.softAPgetStationNum();

    const buildmaker::TelemetryReading readings[] = {
        {"Sense_Rail", senseVolts, "V"},
        {"ADC_Raw_mV", static_cast<double>(adcMv), "mV"},
        {"AP_Clients", static_cast<double>(rssi), "count"}
    };

    buildmaker::TelemetryPacket pkt{};
    pkt.device_id = DEVICE_ID;
    pkt.firmware_version = FW_VERSION;
    pkt.uptime_ms = millis();
    pkt.vcc_mv = 3300;
    pkt.readings = readings;
    pkt.reading_count = sizeof(readings) / sizeof(readings[0]);

    char jsonBuf[buildmaker::MAX_TELEMETRY_JSON_BYTES];
    const size_t written = buildmaker::format_telemetry_json(pkt, jsonBuf, sizeof(jsonBuf));
    if (written == 0) {
        server.send(500, "application/json", "{\"error\":\"format_overflow\"}");
        return;
    }

    server.send(200, "application/json", jsonBuf);
}

void setup() {
    Serial.begin(115200);
    analogReadResolution(12);

    WiFi.mode(WIFI_AP);
    WiFi.softAP(AP_SSID, AP_PASS);

    server.on("/api/telemetry", HTTP_GET, handleTelemetryGet);
    server.onNotFound([]() {
        server.send(404, "application/json", "{\"error\":\"not_found\"}");
    });
    server.begin();

    Serial.print("Build Maker ESP32 Telemetry Node ready at http://");
    Serial.print(WiFi.softAPIP());
    Serial.println("/api/telemetry");
}

void loop() {
    server.handleClient();
    delay(2);
}
