#pragma once

#include <cmath>
#include <cstddef>
#include <cstdint>
#include <cstdio>
#include <cstring>

// Hardware — ESP32 read-only telemetry JSON serializer (zero dynamic heap allocation)
// Keep JSON keys and limits aligned with app/.../domain/TelemetryParser.kt.
namespace buildmaker {

static constexpr size_t MAX_TELEMETRY_READINGS = 16;
static constexpr size_t MAX_TELEMETRY_JSON_BYTES = 1024;
static constexpr int MIN_VCC_MV = 1000;
static constexpr int MAX_VCC_MV = 30000;

struct TelemetryReading {
    const char* key;
    double value;
    const char* unit;
};

struct TelemetryPacket {
    const char* device_id;
    const char* firmware_version;
    uint32_t uptime_ms;
    int vcc_mv;
    const TelemetryReading* readings;
    size_t reading_count;
};

inline bool append_escaped(char* out, size_t cap, size_t& pos, const char* text) {
    if (!text) return true;
    for (const char* p = text; *p != '\0'; ++p) {
        const char c = *p;
        const char* esc = nullptr;
        switch (c) {
            case '"': esc = "\\\""; break;
            case '\\': esc = "\\\\"; break;
            case '\n': esc = "\\n"; break;
            case '\r': esc = "\\r"; break;
            case '\t': esc = "\\t"; break;
            default: break;
        }
        if (esc) {
            const size_t len = std::strlen(esc);
            if (pos + len >= cap) return false;
            std::memcpy(out + pos, esc, len);
            pos += len;
        } else if (static_cast<unsigned char>(c) >= 0x20) {
            if (pos + 1 >= cap) return false;
            out[pos++] = c;
        }
    }
    return true;
}

inline bool append_raw(char* out, size_t cap, size_t& pos, const char* text) {
    const size_t len = std::strlen(text);
    if (pos + len >= cap) return false;
    std::memcpy(out + pos, text, len);
    pos += len;
    return true;
}

inline int clamp_vcc_mv(int vcc_mv) {
    if (vcc_mv < MIN_VCC_MV) return MIN_VCC_MV;
    if (vcc_mv > MAX_VCC_MV) return MAX_VCC_MV;
    return vcc_mv;
}

// Formats a bounded read-only telemetry JSON payload. Returns bytes written, or 0 on overflow/invalid input.
inline size_t format_telemetry_json(const TelemetryPacket& pkt, char* out, size_t cap) {
    if (!out || cap < 64 || !pkt.device_id || pkt.device_id[0] == '\0') {
        return 0;
    }

    size_t pos = 0;
    char num_buf[48];

    if (!append_raw(out, cap, pos, "{\"device\":\"")) return 0;
    if (!append_escaped(out, cap, pos, pkt.device_id)) return 0;
    if (!append_raw(out, cap, pos, "\",\"fw\":\"")) return 0;
    if (!append_escaped(out, cap, pos, pkt.firmware_version ? pkt.firmware_version : "0.1.0")) return 0;

    std::snprintf(
        num_buf,
        sizeof(num_buf),
        "\",\"uptime_ms\":%u,\"vcc_mv\":%d,\"readings\":[",
        static_cast<unsigned int>(pkt.uptime_ms),
        clamp_vcc_mv(pkt.vcc_mv)
    );
    if (!append_raw(out, cap, pos, num_buf)) return 0;

    const size_t count = (pkt.reading_count > MAX_TELEMETRY_READINGS)
        ? MAX_TELEMETRY_READINGS
        : pkt.reading_count;

    size_t emitted = 0;
    for (size_t i = 0; i < count; ++i) {
        const TelemetryReading& r = pkt.readings[i];
        if (!r.key || r.key[0] == '\0' || !std::isfinite(r.value)) continue;

        if (emitted > 0 && !append_raw(out, cap, pos, ",")) return 0;
        if (!append_raw(out, cap, pos, "{\"key\":\"")) return 0;
        if (!append_escaped(out, cap, pos, r.key)) return 0;

        std::snprintf(num_buf, sizeof(num_buf), "\",\"value\":%.2f,\"unit\":\"", r.value);
        if (!append_raw(out, cap, pos, num_buf)) return 0;
        if (!append_escaped(out, cap, pos, r.unit ? r.unit : "")) return 0;
        if (!append_raw(out, cap, pos, "\"}")) return 0;
        ++emitted;
    }

    if (!append_raw(out, cap, pos, "]}")) return 0;
    out[pos] = '\0';
    return pos;
}

}  // namespace buildmaker
