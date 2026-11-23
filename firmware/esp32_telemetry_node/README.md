# ESP32 Companion Telemetry Node (`esp32_telemetry_node`)

Low-cost companion firmware for **ESP32-C3 SuperMini** or **ESP32 DevKit v1** that publishes a read-only local HTTP JSON snapshot for Build Maker's **Hardware** tab.

## Safety Boundary

- **Read-only observation only**: Exposes `GET /api/telemetry` over local SoftAP (`192.168.4.1`).
- **No actuator control**: Does not output PWM, toggle relays, or drive motors.
- **Electrical limit**: All ESP32 GPIO/ADC inputs are **3.3 V max**. Use a resistor divider before probing 5 V or battery rails, and connect a shared `GND`.

## Pinout & Default Configuration

| Setting | Default | Notes |
| --- | --- | --- |
| SoftAP SSID | `BuildMaker-Node` | Local bench Wi-Fi (no internet required) |
| SoftAP Password | `buildmaker123` | Change before field use |
| Endpoint | `http://192.168.4.1/api/telemetry` | Matches `DEFAULT_ESP32_ENDPOINT` in Android app |
| `PIN_ADC_SENSE` | `GPIO2` | 3.3 V max input; scale with `DIVIDER_RATIO` |

## Host Verification (No Hardware Required)

```bash
g++ -std=c++17 -Wall -Wextra -Werror firmware/esp32_telemetry_node/test_telemetry_format.cpp -o /tmp/bm_fw_test && /tmp/bm_fw_test
```

## Flashing to ESP32

1. Open `esp32_telemetry_node.ino` in Arduino IDE 2.x (with `esp32` board package by Espressif installed).
2. Select **ESP32C3 Dev Module** (or **ESP32 Dev Module**).
3. Flash over USB-C, open Serial Monitor at `115200` baud, and connect your Android phone to Wi-Fi `BuildMaker-Node`.
4. In Build Maker → **Hardware** tab → tap **Capture ESP32 Telemetry Snapshot**.
