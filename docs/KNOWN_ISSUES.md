# Known Issues & Material Limitations

## Current Candidate (`0.1.0-rc.1`)

1. **Physical Device & ESP32 HIL Validation Pending (Gate E — BLOCKED)**
   - Automated JVM unit tests, Android Lint, R8 release packaging, and ESP32 C++17 host tests have been executed in Linux CI/VM, but physical Android camera/video capture, on-device `SensorManager` readouts, and live Wi-Fi HTTP polling against a flashed ESP32 have not yet been run on physical hardware.
   - **Impact**: Eligible only as a **Test Candidate / Prerelease**, not a stable production release. Follow `docs/TESTING.md` §4 (HIL Procedure) on real hardware before promoting to `1.0.0`.

2. **Unsigned Release Candidate APK by Default**
   - To avoid committing secrets or signing keys to a public repository, `app-release-unsigned.apk` is built unsigned when `keystore.properties` is absent.
   - **Workaround**: Install `app-debug.apk` (`com.denberg28.buildmaker.debug`) for immediate side-loading validation, or supply a local untracked `keystore.properties` to sign `app-release.apk` with your release key.

3. **ESP32 Firmware Cross-Compilation Not Run in VM**
   - `telemetry_format.h` is compiled and unit-tested with `g++ -std=c++17 -Wall -Wextra -Werror`, while `esp32_telemetry_node.ino` requires the Espressif Arduino-ESP32 core (`arduino-cli` / Arduino IDE) on the bench machine to produce a flashable `.bin`.

4. **Canvas Pan/Zoom on Very Large Schematics**
   - `SchematicCanvas` auto-scales to a 660 px logical width and supports drag repositioning of modules within `[10..1200, 20..1000]`. Projects with more than ~8 modules may feel tight on small portrait screens; full pinch-zoom/pan is planned for `0.2.0`.

5. **External Schematic Preview for Raw `.svg` Imports**
   - Android `BitmapFactory` natively thumbnails raster formats (`PNG`, `JPG`, `WEBP`). Imported `.svg` schematic files are stored and bundled in the ZIP Build Pack intact, but show a placeholder icon in the Android media list rather than a rasterized thumbnail.
