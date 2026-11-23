# Changelog

All notable changes to **Build Maker** are documented in this file. Format follows Keep a Changelog and Semantic Versioning.

## [0.1.0-rc.1] — 2026-11-23 (Test Candidate / Prerelease)

### Added
- **Local Project Catalog (`LocalProjectRepository`)**: Offline-first JSON storage under `filesDir/build_maker/` with atomic temp-file replacement, automatic corrupt-file quarantine recovery, per-project media storage, and built-in `AirPulse C3 Bench Sensor Node` sample loader.
- **Structured Data Entry & Low-Cost BOM (`OverviewTab`)**: Product identity, SKU/revision, lifecycle status, marketing pitch & highlights, technical specs table, and BOM cost calculator.
- **Photo & Video Clip Capture (`MediaCaptureTab`)**: Runtime camera permission handling, native `TakePicture` and `CaptureVideo` via scoped `FileProvider`, local image/video/schematic import, capture role tagging, downsampled thumbnails, and video duration metadata.
- **Interactive Schematic & Wiring Editor (`SchematicTab`, `SchematicCanvas`, `SchematicValidator`)**: Preloaded low-cost embedded component library (ESP32-C3 SuperMini, ESP32 DevKit v1, BME280, MPU6050, SSD1306 OLED, Buck Regulator, MOSFET/Relay, Custom Module), drag-to-arrange canvas, orthogonal color-coded wire routing, external schematic image import, and live electrical sanity checks (`5V -> 3.3V` hazard, power-to-GND short, missing common ground, crossed I2C lines, duplicate/dangling wires).
- **Read-Only Hardware & Bench Sensors (`HardwareTab`, `DeviceSensorMonitor`, `Esp32TelemetryClient`, `firmware/esp32_telemetry_node/`)**: On-device Android sensor capture (accelerometer, lux, magnetometer, barometer) with automatic pause cleanup, bounded local-LAN ESP32 HTTP JSON polling (`GET /api/telemetry`), offline serial JSON import, and companion ESP32 Arduino sketch with host-tested C++17 JSON formatter.
- **Marketing & Engineering Build Pack Exporter (`ExportTab`, `MarketingExporter`, `BuildPackBundler`)**: Readiness completeness score, ready-to-paste marketing copy, native 2-page Android `PdfDocument` datasheet, standalone SVG schematic, wiring/BOM CSVs, Markdown datasheet, and shareable ZIP Build Pack.
- **CI/CD & Documentation**: GitHub Actions workflow (`.github/workflows/android-ci.yml`), `AGENTS.md`, `docs/ARCHITECTURE.md`, `docs/CODE_EDIT_GUIDE.md`, `docs/TESTING.md`, and `docs/KNOWN_ISSUES.md`.

### Verification Tier
- **Test Candidate (`0.1.0-rc.1`)**: Automated JVM tests, Android Lint, debug/release APK packaging, and ESP32 C++17 formatter host tests verified; physical Android device and ESP32 HIL checks remain **BLOCKED** pending hardware execution.
