# Build Maker — Testing, QA Gates & HIL Procedure

## 1. Applicable QA Gates (`AGENTS.md` §4)

| Gate | Scope | Required Checks | Current Status (`0.2.0-rc.1`) | Evidence Label |
| --- | --- | --- | --- | --- |
| **A — Source / Build** | Android app + ESP32 formatter | `./gradlew clean testDebugUnitTest lintDebug assembleDebug assembleRelease`, `g++ -std=c++17 -Wall -Wextra -Werror` | **PASS** | Build verified |
| **B — Behavior** | Domain rules, workflow automation, readiness, exports, error/recovery | `SchematicValidatorTest` (4), `ProjectWorkflowHelperTest` (4), `MarketingExporterTest` (3), `TelemetryParserTest` (3), `ReadinessEvaluatorTest` (2), `LocalProjectRepositoryTest` (2) | **PASS** (18/18 JVM tests) | Build verified / unit tested |
| **C — Regression** | Local persistence, schema fidelity, JSON backup restore, corrupt-file recovery, path traversal guard | `LocalProjectRepositoryTest`, `ProjectWorkflowHelperTest`, `TelemetryParserTest` | **PASS** | Build verified / unit tested |
| **D — Integration** | Android APK packaging (R8 + Kotlin Serialization), FileProvider XML, ESP32 JSON contract parity | `assembleRelease` (R8 + shrink), `lintDebug` (0 errors), host C++ JSON format <-> Kotlin `TelemetryParser` schema parity | **PASS** | Build verified / host tested |
| **E — HIL (Physical Hardware)** | Real Android camera photo/video capture, `SensorManager`, live ESP32 SoftAP HTTP telemetry | Manual execution of §4 below on Android 8–15 + ESP32-C3/DevKit | **BLOCKED** (no physical Android device or ESP32 attached to VM/CI) | Not hardware tested |
| **F — Delivery** | Versioned APKs, SHA-256 checksums, changelog, compatibility, rollback, prerelease tag | Candidate APKs built (`17M` debug, `1.3M` release-unsigned) + SHA-256 checksummed + GitHub Prerelease `v0.2.0-rc.1` | **PASS (Test Candidate tier)** | Build verified |

---

## 2. Automated Verification Commands

```bash
# 1. Android JVM Unit Tests
./gradlew testDebugUnitTest --no-daemon

# 2. Android Static Analysis (Lint)
./gradlew lintDebug --no-daemon

# 3. Debug & Release Candidate APK Assembly (with R8 minification on release)
./gradlew assembleDebug assembleRelease --no-daemon

# 4. Companion ESP32 Telemetry JSON Formatter Host Unit Test
g++ -std=c++17 -Wall -Wextra -Werror \
  firmware/esp32_telemetry_node/test_telemetry_format.cpp \
  -o /tmp/bm_fw_test && /tmp/bm_fw_test
```

---

## 3. Critical Regression Checklist

- Startup with empty catalog vs populated catalog vs corrupted `projects.json` (verifies quarantine backup + clean recovery).
- Project CRUD (create, edit metadata/specs/BOM, reload across app restart, delete cleans media directory).
- Electrical validation regression: `5V -> 3.3V` hazard (`ERROR`), `3.3V/5V -> GND` short (`ERROR`), missing shared `GND` (`WARNING`), crossed I2C `SDA <-> SCL` (`WARNING`), valid sample schematic (`0` issues).
- Telemetry security & safety bounds: malformed JSON rejected, payload > `8192` bytes rejected, cleartext public internet HTTP rejected, local private LAN HTTP accepted, NaN/out-of-bounds readings dropped safely.
- Export fidelity: Markdown datasheet, RFC-4180 escaped CSV, well-formed SVG vector schematic, 2-page PDF datasheet, and ZIP Build Pack.

---

## 4. Hardware-in-the-Loop (HIL) Procedure (Run on Physical Equipment to Clear Gate E)

### Required Equipment
- 1x Android device running Android 8.0+ (API 26–35) with camera and standard sensors (accelerometer/light).
- 1x ESP32-C3 SuperMini or ESP32 DevKit v1 powered via USB-C (5 V), optionally with a resistive divider (`<= 3.3 V` max) on `GPIO2`.
- Multimeter (verify `<= 3.3 V` on `GPIO2` before connecting any sense wire).

### Safety & Control Authority Check
- Confirm `firmware/esp32_telemetry_node/esp32_telemetry_node.ino` registers only `HTTP_GET /api/telemetry` and drives zero actuators/relays/motors.
- Confirm shared `GND` and `<= 3.3 V` limit on `PIN_ADC_SENSE`.

### Executable Steps & Pass/Fail Criteria

| Step | Action | Expected Result | Pass / Fail |
| --- | --- | --- | --- |
| **HIL-1: Install & Cold Start** | `adb install -r app-debug.apk`; launch Build Maker; tap **Load ESP32 Sample**. | App launches with zero crash; sample project opens with 3 modules, 8 wires, `$7.04` BOM, and `OK` schematic badge. | [ ] |
| **HIL-2: Persistence Across Kill** | Edit tagline, add 1 BOM item, force-stop app, reopen. | Edited tagline and new BOM item persist intact from `filesDir/build_maker/projects.json`. | [ ] |
| **HIL-3: Camera Photo & Video Capture** | Open **Capture** tab -> select `Hero Shot` -> tap **Take Photo**; switch to `Bench Demo` -> tap **Record Clip** (5 s). Also test canceling camera mid-capture. | Runtime permission prompt succeeds; photo & video thumbnails appear with size/duration; canceled capture leaves no orphan entry or crash. | [ ] |
| **HIL-4: Schematic Drag & Safety Warning** | Open **Schematic** tab -> drag `BME280` block -> add temporary wire from `ESP32 5V` to `BME280 VCC (3.3V)`. | Drag saves new position; red `1 ERR` badge + `VOLTAGE_MISMATCH_5V_3V3` warning appear immediately; removing wire returns `OK`. | [ ] |
| **HIL-5: Android Sensors & Background Cleanup** | Open **Hardware** tab -> tap **Start Monitor** -> verify live readings -> tap **Save Snapshot** -> press Home (background app) -> return. | Live readings update cleanly; snapshot attaches to project; backgrounding switches status back to `IDLE` (`SensorManager` unregistered). | [ ] |
| **HIL-6: Live ESP32 SoftAP Telemetry & Faults** | Flash `esp32_telemetry_node.ino`; connect phone to Wi-Fi `BuildMaker-Node`; tap **Capture ESP32 Telemetry Snapshot** at `http://192.168.4.1/api/telemetry`. Then unplug ESP32 and retry pull; then test `http://example.com/api/telemetry`. | Live pull attaches device/fw/rail/ADC snapshot within 3 s; unplugged ESP32 fails cleanly within 3 s without freezing UI; public cleartext URL is rejected immediately before network I/O. | [ ] |
| **HIL-7: PDF & ZIP Build Pack Export** | Open **Export** tab -> verify readiness `100%` -> tap **Generate Build Pack** -> tap **Share PDF** and **Share ZIP**. | 2-page PDF opens cleanly with hero photo, specs, BOM, and schematic; ZIP contains `datasheet.pdf`, `schematic.svg`, `wiring.csv`, `bom.csv`, `README_DATASHEET.md`, `MARKETING_COPY.txt`, `project.json`, and `media/*`. | [ ] |

---

## 5. Recorded Verification Evidence

### `0.2.0-rc.1` (`versionCode = 2`) — 2026-11-23 UTC
- **Environment**: Ubuntu 24.04 Linux x86_64, OpenJDK `21.0.13`, Gradle Wrapper `8.9`, AGP `8.7.3`, Kotlin `2.0.21`, Android SDK `compileSdk = 35` / `buildTools = 35.0.0`, `g++` C++17.
- **Commands & Observed Results**:
  1. `./gradlew clean testDebugUnitTest lintDebug assembleDebug assembleRelease --no-build-cache --no-daemon` -> **PASS** (`BUILD SUCCESSFUL`, 99 tasks)
     - Unit tests: **18/18 PASS** (`LocalProjectRepositoryTest` 2/2, `MarketingExporterTest` 3/3, `ProjectWorkflowHelperTest` 4/4, `ReadinessEvaluatorTest` 2/2, `SchematicValidatorTest` 4/4, `TelemetryParserTest` 3/3; 0 failures, 0 errors, 0 skipped).
     - Android Lint (`lintDebug`): **PASS** (`0 errors, 20 warnings`).
     - Debug APK: `build-maker-v0.2.0-rc.1-debug.apk` (`17 MB`, SHA-256: `d768d449480f9655d5c9085387823ce8414c1eb47c65cb546e81efa8360362f2`).
     - Release Candidate APK (R8 minified + resource shrunk, unsigned): `build-maker-v0.2.0-rc.1-release-unsigned.apk` (`1.3 MB`, SHA-256: `7e653148bf48b9eeaad04d883f6278cc7fb3456a836588443b2131f439647d75`).
  2. `g++ -std=c++17 -Wall -Wextra -Werror firmware/esp32_telemetry_node/test_telemetry_format.cpp -o /tmp/bm_fw_test && /tmp/bm_fw_test` -> **PASS** (`PASS: esp32 telemetry_format host tests (189 bytes emitted)`).
  3. Physical Android + ESP32 HIL (§4): **BLOCKED** — hardware unavailable in VM; must be executed on real devices before promoting past test candidate tier.

### `0.1.0-rc.1` (`versionCode = 1`) — 2026-11-23 UTC
- GitHub Actions CI run `45216091996` (`feat/build-maker-mvp` commit `0d1e8e3`): **PASS** (`Android Test, Lint & Package` + `ESP32 Formatter Host Test`).
- Local clean build: 14/14 JVM tests PASS, `lintDebug` 0 errors, Debug APK `852b50c30d796c6feeeda3cd011bd2c7fb7a24f306dbb6add99a5d30ba94f0a2`, Release-unsigned APK `311b5bbd4a14fb3ad338c91ffcd3dfea13f1a85cb6c89e24ec4956add5983ef7`.
