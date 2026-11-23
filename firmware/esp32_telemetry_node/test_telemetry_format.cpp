#include "telemetry_format.h"

#include <cassert>
#include <cmath>
#include <cstdio>
#include <cstring>
#include <limits>
#include <string>

int main() {
    // 1. Valid packet formatting
    const buildmaker::TelemetryReading readings[] = {
        {"Temperature", 24.55, "C"},
        {"BadNaN", std::numeric_limits<double>::quiet_NaN(), "X"},
        {"Pressure", 1013.25, "hPa"}
    };

    buildmaker::TelemetryPacket pkt{};
    pkt.device_id = "ESP32-C3 \"Bench\"";
    pkt.firmware_version = "0.1.0-rc.1";
    pkt.uptime_ms = 12345;
    pkt.vcc_mv = 3295;
    pkt.readings = readings;
    pkt.reading_count = 3;

    char buf[buildmaker::MAX_TELEMETRY_JSON_BYTES];
    const size_t n = buildmaker::format_telemetry_json(pkt, buf, sizeof(buf));
    assert(n > 0);

    const std::string out(buf);
    assert(out.find("\\\"Bench\\\"") != std::string::npos);
    assert(out.find("\"vcc_mv\":3295") != std::string::npos);
    assert(out.find("Temperature") != std::string::npos);
    assert(out.find("BadNaN") == std::string::npos);  // NaN reading skipped
    assert(out.find("Pressure") != std::string::npos);

    // 2. Buffer overflow rejection
    char tiny[32];
    assert(buildmaker::format_telemetry_json(pkt, tiny, sizeof(tiny)) == 0);

    // 3. Voltage clamp check
    assert(buildmaker::clamp_vcc_mv(500) == buildmaker::MIN_VCC_MV);
    assert(buildmaker::clamp_vcc_mv(99999) == buildmaker::MAX_VCC_MV);

    std::printf("PASS: esp32 telemetry_format host tests (%zu bytes emitted)\n", n);
    return 0;
}
