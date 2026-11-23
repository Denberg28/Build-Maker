# Build Maker — Architecture & Specification

## 1. Problem & Scope

Engineering products (sensor nodes, ESP32 controllers, power boards, low-cost hardware modules) often stall between working bench prototype and marketable release because photos, demo video clips, wiring/schematics, BOM cost, and bench verification data live in disconnected folders.

**Build Maker** is an offline-first Android application (`com.denberg28.buildmaker`) that unifies structured product documentation, camera photo/video capture, interactive schematic/wiring authoring with electrical sanity checks, read-only Android/ESP32 bench telemetry capture, and one-tap PDF/SVG/CSV/ZIP marketing & build-pack export.

### MVP Scope (Implemented in `0.1.0-rc.1`)
- **Local Project Catalog**: Create, search, edit, sample-seed, and delete engineering builds persisted atomically on-device (`filesDir/build_maker/`).
- **Structured Data Entry & BOM**: Product identity, SKU/revision, lifecycle status, marketing pitch & highlights, technical specs table, and low-cost BOM with automatic unit-cost totals.
- **Media Capture**: Native Android camera photo (`TakePicture`), video clip (`CaptureVideo`), and local image/video/schematic import (`OpenDocument`) tagged by capture role (`Hero Shot`, `Wiring Close-up`, `Assembly Step`, `Bench Demo`, `Schematic Reference`, `Marketing Reel`).
- **Interactive Schematic & Wiring Support**: Touch-draggable component canvas preloaded with low-cost embedded templates (`ESP32-C3 SuperMini`, `ESP32 DevKit v1`, `BME280`, `MPU6050`, `SSD1306 OLED`, `Buck Regulator`, `MOSFET/Relay`, `Custom Module`), color-coded orthogonal wire routing, external schematic image import, and live electrical validation (`5V -> 3.3V` hazard, power-to-GND short, missing common ground, crossed I2C SDA/SCL, duplicate/dangling wires).
- **Read-Only Hardware & Sensor Evidence**: Android `SensorManager` live bench capture (accelerometer, lux, magnetometer, barometer) + bounded local-LAN ESP32 HTTP JSON pull (`GET /api/telemetry`) + offline pasted Serial JSON import.
- **Marketing & Engineering Export**: Documentation readiness score (`0–100%`), copyable launch pitch, native Android `PdfDocument` 2-page datasheet, SVG schematic, wiring/BOM CSVs, Markdown README, and bundled `.zip` Build Pack shared via scoped `FileProvider`.

### Explicit Non-Goals (MVP)
- Cloud sync, user accounts, or paid third-party backend services.
- Motor, relay, PWM, or physical actuator commanding from Android (strictly read-only hardware observation in MVP).
- Full KiCad `.kicad_sch` parser or SPICE circuit simulation.
- Video editing/transcoding pipelines on-device.

---

## 2. User Flow

```
Home Catalog (ProjectListScreen)
  ├─ Search / Filter local builds
  ├─ "+ New Project" or "Load ESP32 Sample"
  └─ Open ProjectWorkspaceScreen
       ├── Tab 1: Data & BOM       -> Identity, pitch, highlights, specs, BOM cost
       ├── Tab 2: Capture          -> Take photo, record clip, import image/video/schematic
       ├── Tab 3: Schematic        -> Place modules, drag layout, wire pins, review electrical checks
       ├── Tab 4: Hardware         -> Android sensor snapshot, ESP32 LAN pull, or serial JSON import
       └── Tab 5: Export           -> Readiness checklist, generate PDF + SVG + CSV + ZIP, share/copy
```

---

## 3. Layered Module Boundaries

| Layer | Package / Path | Responsibility & State Ownership |
| --- | --- | --- |
| Domain Models | `com.denberg28.buildmaker.model` | Serializable data classes (`BuildProject`, `SchematicNode`, `WireConnection`, `TelemetrySnapshot`) and `ComponentCatalog`. Pure immutable data. |
| Domain Logic | `com.denberg28.buildmaker.domain` | Pure deterministic logic with zero Android dependencies: `SchematicValidator`, `ReadinessEvaluator`, `MarketingExporter`, `TelemetryParser`. |
| Local Persistence & Export | `com.denberg28.buildmaker.data` | `LocalProjectRepository` (atomic JSON store + scoped media folder), `SampleProjectFactory`, `BuildPackBundler` (native `PdfDocument` + ZIP bundler). |
| Hardware Observation | `com.denberg28.buildmaker.hardware` | Read-only `DeviceSensorMonitor` (`SensorManager`) and bounded `Esp32TelemetryClient` (`HttpURLConnection`). |
| UI & ViewModel | `com.denberg28.buildmaker.ui` | `BuildMakerViewModel` is the single UI state owner (`StateFlow<BuildMakerUiState>`). Compose screens render state and dispatch user actions. |
| Companion Firmware | `firmware/esp32_telemetry_node/` | Low-cost ESP32-C3 / ESP32 DevKit read-only SoftAP telemetry node (`GET /api/telemetry`) + host-testable C++17 `telemetry_format.h`. |

---

## 4. Interfaces & Protocol Contract

### Local Storage Layout
```
<app filesDir>/build_maker/
├── projects.json                        # Atomic temp-file-then-rename catalog (schemaVersion = 1)
├── projects.corrupt.<timestamp>.json    # Automatic forensic quarantine on parse failure
└── media/
    └── <projectId>/
        ├── photo_<ts>.jpg
        ├── clip_<ts>.mp4
        └── schem_<ts>.png
```

### ESP32 Read-Only Telemetry Protocol (`GET /api/telemetry`)
- **Transport**: HTTP GET over local private LAN / SoftAP (`192.168.x.x`, `10.x.x.x`, `172.16–31.x.x`, `localhost`, `*.local`) or HTTPS. Cleartext public internet URLs are rejected by `TelemetryParser.validateEndpointUrl`.
- **Bounds**: `CONNECT_TIMEOUT_MS = 3000`, `READ_TIMEOUT_MS = 3000`, `MAX_PAYLOAD_BYTES = 8192`, `MAX_READINGS = 32`, finite numeric bounds `[-1_000_000, 1_000_000]`.
- **JSON Schema**:
```json
{
  "device": "ESP32-Bench-Node",
  "fw": "0.1.0-rc.1",
  "uptime_ms": 42000,
  "vcc_mv": 3300,
  "readings": [
    {"key": "Sense_Rail", "value": 3.29, "unit": "V"}
  ]
}
```
- **Control authority**: **None (Read-Only)**. Neither Android nor the ESP32 companion firmware exposes any write/command endpoint.

---

## 5. Failure, Recovery & Cleanup Behavior

| Failure Mode | Detection | Recovery / Cleanup |
| --- | --- | --- |
| App killed mid-save | Temp file write (`projects.json.tmp`) before atomic rename | Existing `projects.json` remains intact. |
| Corrupted `projects.json` | Deserialization exception on `loadAll()` | Copies corrupt file to `projects.corrupt.<ts>.json`, deletes corrupt active file, starts empty catalog, shows recovery snackbar. |
| Canceled/empty camera capture | `TakePicture`/`CaptureVideo` returns false or 0-byte file | Deletes temporary allocated media file; project unchanged. |
| Oversized media import (>100 MB) | Byte counter in `importMediaStream` | Aborts stream, deletes partial file, surfaces error snackbar. |
| Path traversal in media path | `resolveMediaFile` canonical path prefix check | Rejects path and returns `null`. |
| Unreachable / malformed / oversized ESP32 telemetry | `HttpURLConnection` 3 s timeout, 8 KiB byte cap, strict `TelemetryParser` | Disconnects socket in `finally`, leaves project untouched, shows actionable failure message. |
| Backgrounding / leaving Hardware tab | `MainActivity.onPause()` + `DisposableEffect.onDispose` | Unregisters all `SensorManager` listeners immediately. |
