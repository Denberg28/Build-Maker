# Build Maker

**Offline-first Android documentation, capture, schematic/wiring, and marketing pack builder for low-cost engineering & embedded electronics products.**

- **Package identity**: `com.denberg28.buildmaker` (debug side-by-side: `com.denberg28.buildmaker.debug`)
- **Platform**: Android 8.0+ (`minSdk = 26`, `compileSdk = 35`, `targetSdk = 35`) — Kotlin 2.0 + Jetpack Compose (Material 3)
- **Storage**: 100% local (`filesDir/build_maker/`), atomic JSON writes, zero cloud accounts or paid SDKs
- **Hardware integration**: Read-only Android `SensorManager` snapshots + read-only local-LAN ESP32 companion telemetry (`GET /api/telemetry`)
- **Current release tier**: `0.2.0-rc.1` (**Test Candidate / Prerelease** — physical Android + ESP32 HIL pending)

---

## Core Capabilities

1. **Product Data Entry & Low-Cost BOM** — Track SKU, revision, lifecycle stage, marketing pitch, feature highlights, technical specifications, and a modular Bill of Materials with automatic total unit-cost calculation.
2. **Photo & Video Clip Capture** — Take photos (`TakePicture`), record demo clips (`CaptureVideo`), or import existing media/schematics tagged by role (`Hero Shot`, `Wiring Close-up`, `Assembly Step`, `Bench Demo`, `Schematic Reference`, `Marketing Reel`).
3. **Interactive Schematic & Wiring Support** — Place low-cost modules (`ESP32-C3 SuperMini`, `ESP32 DevKit v1`, `BME280`, `MPU6050`, `SSD1306 OLED`, `Buck Regulator`, `MOSFET/Relay`, `Custom Module`), drag to arrange, route color-coded wires, and catch electrical mistakes live (`5V -> 3.3V` hazard, power-to-GND short, crossed I2C, missing shared `GND`).
4. **Read-Only Android Sensors & ESP32 Bench Telemetry** — Log ambient lux/accel/magnetometer/barometer readings from the Android device, pull bounded local-LAN JSON telemetry from a companion ESP32 node (`firmware/esp32_telemetry_node/`), or paste offline Serial Monitor JSON.
5. **One-Tap Marketing & Engineering Build Pack Export** — Evaluate documentation readiness (`0–100%`), copy ready-to-post launch copy, and export a native 2-page **PDF Datasheet**, **SVG Schematic**, **Wiring & BOM CSVs**, **Markdown README**, and full media **ZIP Build Pack** via Android's share sheet.

---

## Reproducible Setup, Build & Test Commands

### Prerequisites
- **JDK 21** (`JAVA_HOME` pointing to OpenJDK/Temurin 21)
- **Android SDK** (`ANDROID_HOME` with `platforms;android-35` and `build-tools;35.0.0`)
- **g++** (C++17) for companion ESP32 formatter host tests

### Commands
```bash
# 1. Run Android JVM unit tests (validation, readiness, exports, telemetry parser, atomic storage)
./gradlew testDebugUnitTest

# 2. Run Android static analysis (Lint)
./gradlew lintDebug

# 3. Build debug and release candidate APKs
./gradlew assembleDebug assembleRelease

# 4. Run ESP32 companion JSON formatter host unit test
g++ -std=c++17 -Wall -Wextra -Werror \
  firmware/esp32_telemetry_node/test_telemetry_format.cpp \
  -o /tmp/bm_fw_test && /tmp/bm_fw_test
```

### Optional Signed Release APK
Never commit keystores or passwords. Create an untracked `keystore.properties` in the repository root:
```properties
storeFile=path/to/your-release.jks
storePassword=***
keyAlias=***
keyPassword=***
```
Then run `./gradlew assembleRelease`.

---

## Installation, Upgrade & Rollback

### Install Test Candidate (`0.2.0-rc.1`)
- **Debug candidate (signed with Android debug key, ready to sideload)**:
  ```bash
  adb install -r app/build/outputs/apk/debug/app-debug.apk
  ```
- **Release candidate (R8-minified)**: Sign `app/build/outputs/apk/release/app-release-unsigned.apk` with your release keystore before installing (`adb install -r app-release.apk`).

### Upgrade & Rollback
- All project records live in `filesDir/build_maker/projects.json` (`schemaVersion = 1`) and `filesDir/build_maker/media/`.
- **Before upgrading or rolling back**: Open each active project → **Export** tab → tap **Generate Build Pack** → save/share the `.zip` archive (contains `project.json` plus all captured photos/videos). You can restore any `project.json` via the **Import** button in the home top bar.
- Android disallows direct downgrade of `versionCode` without uninstalling; back up ZIP Build Packs first, uninstall the newer candidate, then reinstall the previous verified APK.

---

## Component Compatibility

| Component | Version | Protocol / Schema | Notes |
| --- | --- | --- | --- |
| Build Maker Android App | `0.2.0-rc.1` (`versionCode = 2`) | Local Store `schemaVersion = 1`, Telemetry JSON `v1` | Android 8.0–15 (`minSdk 26`, `targetSdk 35`) |
| `esp32_telemetry_node` Firmware | `0.1.0-rc.1` | `GET /api/telemetry` (JSON, read-only) | Backward-compatible; host C++17 tested, ESP32 HIL pending |

---

## Documentation Map

- [`AGENTS.md`](AGENTS.md) — Engineering workflow, QA gates, and Build Maker project rules
- [`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md) — Specification, user flows, data/protocol schemas, failure & recovery
- [`docs/CODE_EDIT_GUIDE.md`](docs/CODE_EDIT_GUIDE.md) — Authoritative manual-edit & audit table
- [`docs/TESTING.md`](docs/TESTING.md) — QA Gates A–F, test evidence, and runnable physical HIL procedure
- [`docs/KNOWN_ISSUES.md`](docs/KNOWN_ISSUES.md) — Material limitations and release-tier notes
- [`CHANGELOG.md`](CHANGELOG.md) — Release history
- [`firmware/esp32_telemetry_node/README.md`](firmware/esp32_telemetry_node/README.md) — Companion ESP32 SoftAP telemetry node wiring & flashing
