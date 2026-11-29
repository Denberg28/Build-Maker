# Ashen Sanctuary — Testing, QA Gates & Device Playtest Procedure

## 1. Applicable QA Gates (`AGENTS.md` §4)

| Gate | Scope | Required Checks | Current Status (`1.0.0-alpha.1`) | Evidence Label |
| --- | --- | --- | --- | --- |
| **A — Source / Build** | Android app compilation, Lint, debug & release packaging | `./gradlew testDebugUnitTest lintDebug assembleDebug assembleRelease --no-daemon` | **PASS** (0 compiler warnings, 0 lint errors) | Build verified |
| **B — Behavior** | Stats, synergies, resistance penalties, Runewords, Horadric Cube, loot MF, dungeons, combat engine, portals | `StatCalculatorTest` (4), `HoradricCubeAndRunewordTest` (5), `LootAndDungeonTest` (3), `GameEngineAndSaveTest` (2) | **PASS** (14/14 JVM tests) | Build verified / unit tested |
| **C — Regression** | Atomic save persistence, corrupt JSON quarantine, Hero Build JSON export/import & size cap | `GameEngineAndSaveTest` | **PASS** | Build verified / unit tested |
| **D — Integration** | Android R8 minification + resource shrinking with `kotlinx.serialization`, dark theme, manifest | `assembleRelease` (`minifyReleaseWithR8` + `shrinkReleaseRes`), `lintDebug` | **PASS** | Build verified |
| **E — Physical Device Validation** | Live Android 8–15 touch playtest (thumbstick, tap-to-move, 60 FPS isometric canvas, SFX, background auto-save) | Manual execution of §4 below on a physical Android device | **BLOCKED** (no physical Android device attached to VM) | Not hardware tested |
| **F — Delivery** | Versioned candidate APKs (`versionCode = 3`), SHA-256 checksums, changelog, rollback path | Debug (`17 MB`) and Release-Unsigned (`1.3 MB`) APKs built & checksummed | **PASS (Test Candidate tier)** | Build verified |

---

## 2. Automated Verification Commands

```bash
# 1. Android JVM Unit Tests
./gradlew testDebugUnitTest --no-daemon

# 2. Android Static Analysis (Lint)
./gradlew lintDebug --no-daemon

# 3. Debug & R8-Minified Release Candidate APK Packaging
./gradlew assembleDebug assembleRelease --no-daemon
```

---

## 3. Critical Regression Checklist
- **Class & Stat Math**: All 5 classes initialize cleanly; Normal (`0%`), Nightmare (`-40%`), and Hell (`-100%`) resistance penalties apply; active charms and 2/3/4-piece set bonuses stack cleanly; D2 chance-to-hit clamps to `5%–95%`; skill synergies scale spell damage.
- **Runewords & Horadric Cube**: Exact rune order (`Tal` + `Eth`) in 2-socket Normal armor activates *Stealth*; Magic bases reject Runewords; 3× Gem upgrade, 3× Rune upgrade, 3× Rejuv -> Full Rejuv, Socket punching, and *Wirt's Leg* + *TP Scroll* in Act I Town opens Secret Cow Level (rejected outside Act I Town).
- **Engine & Persistence**: Movement, summons, Town Portal open/return, deterministic dungeon generation with Act Boss spawns, atomic save writes, oversized JSON rejection (`> 500 KB`), and corrupt-store `.corrupt.` quarantine recovery.

---

## 4. Physical Android Device Playtest Checklist (Clears Gate E)

| Step | Action | Expected Result | Pass / Fail |
| --- | --- | --- | --- |
| **DEV-1: Install & Cold Start** | `adb install -r app/build/outputs/apk/debug/app-debug.apk`; launch **Ashen Sanctuary**. | Campfire title screen renders cleanly with zero crash and zero runtime permission prompts. | [ ] |
| **DEV-2: Hero Creation & Isometric HUD** | Create a Paladin (or Sorceress); verify Life/Mana globes, thumbstick, skill hotbar, potion belt, and automap. | Smooth 60 FPS isometric rendering; pushing thumbstick UP moves visually UP on screen; tapping town NPCs opens service modals. | [ ] |
| **DEV-3: Combat, Loot & Town Portal** | Enter Blood Moor via east exit; fight Fallen & Zombies; cast skills; pick up loot; tap `TP` button. | Floating damage numbers, loot nameplates, XP bar gain, and Town Portal return to Rogue Encampment work cleanly. | [ ] |
| **DEV-4: Runeword & Horadric Cube** | Open **Inv** -> socket starter `Tal` then `Eth` runes into starter 2-socket `Quilted Armor [2]`. | Armor transforms into **Stealth** Runeword with `+25% FRW / +25% FCR / +25% FHR`. | [ ] |
| **DEV-5: Lifecycle Auto-Save** | Press Home (background app), force-stop app, relaunch. | Hero level, gold, Stealth armor, and zone persist from `filesDir/ashen_sanctuary/account.json`. | [ ] |

---

## 5. Recorded Verification Evidence

### `1.3.0-alpha.1` (`versionCode = 6`) — 2026-11-29 UTC
- **Environment**: Ubuntu 24.04 Linux x86_64, OpenJDK `21.0.13`, Gradle Wrapper `8.9`, AGP `8.7.3`, Kotlin `2.0.21`, Android SDK `compileSdk = 35` / `buildTools = 35.0.0`.
- **Command & Result**:
  - `./gradlew testDebugUnitTest lintDebug assembleDebug assembleRelease --no-daemon --console=plain` -> **PASS** (`BUILD SUCCESSFUL`, 98 tasks, 0 Kotlin compiler warnings)
  - **JVM Unit Tests**: **19/19 PASS** (`EquipmentAndCraftingTest` 3/3, `GameEngineAndSaveTest` 4/4 including zero-drift `stopMovement` & empty-ground tap regression test, `HoradricCubeAndRunewordTest` 5/5, `LootAndDungeonTest` 3/3, `StatCalculatorTest` 4/4; 0 failures, 0 errors, 0 skipped).
  - **Android Lint (`lintDebug`)**: **PASS** (`0 errors, 21 warnings`).
  - **Debug APK**: `app/build/outputs/apk/debug/app-debug.apk` (`17 MB`, SHA-256: `1f254eb6afd40dedcabed72e287f67dd8623be0449a0b99597fb38c3963500e6`).
  - **Release Candidate APK (R8-minified + resource shrunk, unsigned)**: `app/build/outputs/apk/release/app-release-unsigned.apk` (`1.3 MB`, SHA-256: `04e31621988a3c4003c8d478a504e421a3e6101fd4025e1534acfa9312cdc97a`).

### `1.2.0-alpha.1` (`versionCode = 5`) — 2026-11-28 UTC
- **Environment**: Ubuntu 24.04 Linux x86_64, OpenJDK `21.0.13`, Gradle Wrapper `8.9`, AGP `8.7.3`, Kotlin `2.0.21`, Android SDK `compileSdk = 35` / `buildTools = 35.0.0`.
- **Command & Result**:
  - `./gradlew testDebugUnitTest lintDebug assembleDebug assembleRelease --no-daemon --console=plain` -> **PASS** (`BUILD SUCCESSFUL`, 98 tasks, 0 Kotlin compiler warnings)
  - **JVM Unit Tests**: **18/18 PASS** (`EquipmentAndCraftingTest` 3/3, `StatCalculatorTest` 4/4, `HoradricCubeAndRunewordTest` 5/5, `LootAndDungeonTest` 3/3, `GameEngineAndSaveTest` 3/3; 0 failures, 0 errors, 0 skipped).
  - **Android Lint (`lintDebug`)**: **PASS** (`0 errors, 21 warnings`).
  - **Debug APK**: `app/build/outputs/apk/debug/app-debug.apk` (`17 MB`, SHA-256: `152d2f69a035c709ebb658c5e41818d1d949dba923a9af3c01649c1570803903`).
  - **Release Candidate APK (R8-minified + resource shrunk, unsigned)**: `app/build/outputs/apk/release/app-release-unsigned.apk` (`1.3 MB`, SHA-256: `09d198aeb85af252b6f93ad84fc9d79b6e38710b84661cdeb1859bd3ceefa1ef`).

### `1.1.0-alpha.1` (`versionCode = 4`) — 2026-11-28 UTC
- **Environment**: Ubuntu 24.04 Linux x86_64, OpenJDK `21.0.13`, Gradle Wrapper `8.9`, AGP `8.7.3`, Kotlin `2.0.21`, Android SDK `compileSdk = 35` / `buildTools = 35.0.0`.
- **Command & Result**:
  - `./gradlew testDebugUnitTest lintDebug assembleDebug assembleRelease --no-daemon --console=plain` -> **PASS** (`BUILD SUCCESSFUL`, 98 tasks, 0 Kotlin compiler warnings)
  - **JVM Unit Tests**: **15/15 PASS** (`StatCalculatorTest` 4/4, `HoradricCubeAndRunewordTest` 5/5, `LootAndDungeonTest` 3/3, `GameEngineAndSaveTest` 3/3 including combat death-respawn regression test; 0 failures, 0 errors, 0 skipped).
  - **Android Lint (`lintDebug`)**: **PASS** (`0 errors, 21 warnings`).
  - **Debug APK**: `app/build/outputs/apk/debug/app-debug.apk` (`17 MB`, SHA-256: `705c025bc576b807ae4b21d02c0caadd1783d1aeec9e8c48b9d3dcbc9bab094c`).
  - **Release Candidate APK (R8-minified + resource shrunk, unsigned)**: `app/build/outputs/apk/release/app-release-unsigned.apk` (`1.3 MB`, SHA-256: `bd094cc9d80822133152fffd5ca40e64c60b13ceed8c2c2e2646f8377bd7e974`).

### `1.0.0-alpha.1` (`versionCode = 3`) — 2026-11-28 UTC
- **Environment**: Ubuntu 24.04 Linux x86_64, OpenJDK `21.0.13`, Gradle Wrapper `8.9`, AGP `8.7.3`, Kotlin `2.0.21`, Android SDK `compileSdk = 35` / `buildTools = 35.0.0`.
- **Command & Result**:
  - `./gradlew testDebugUnitTest lintDebug assembleDebug assembleRelease --no-daemon --console=plain` -> **PASS** (`BUILD SUCCESSFUL`, 98 tasks, 0 Kotlin compiler warnings)
  - **JVM Unit Tests**: **14/14 PASS** (`StatCalculatorTest` 4/4, `HoradricCubeAndRunewordTest` 5/5, `LootAndDungeonTest` 3/3, `GameEngineAndSaveTest` 2/2; 0 failures, 0 errors, 0 skipped).
  - **Android Lint (`lintDebug`)**: **PASS** (`0 errors, 20 warnings`).
  - **Debug APK**: `app/build/outputs/apk/debug/app-debug.apk` (`17 MB`, SHA-256: `ba332e716523ce550405106410c43d81e5987604ee7ba8e29a672d75a7fc2019`).
  - **Release Candidate APK (R8-minified + resource shrunk, unsigned)**: `app/build/outputs/apk/release/app-release-unsigned.apk` (`1.3 MB`, SHA-256: `c7927ca3bf4960d019aac01e6d92960686793742de8dc8be30db366add56f101`).
