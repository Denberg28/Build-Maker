# Known Issues & Material Limitations

## Current Candidate (`1.0.0-alpha.1`)

1. **Physical Android Device / Emulator Playtest Pending (Gate E — BLOCKED)**
   - Automated JVM unit tests, Android Lint, and Debug/Release R8 APK assembly run in Linux VM/CI, but live touch playtesting (60 FPS frame pacing, virtual thumbstick ergonomics, `ToneGenerator` audio output, and orientation/background resume on physical Android 8–15 devices) has not yet been executed on hardware.
   - **Impact**: Eligible only as a **Test Candidate / Prerelease** (`1.0.0-alpha.1`), not a stable production release. Follow `docs/TESTING.md` §4 on physical Android hardware before promoting to `1.0.0`.

2. **Unsigned Release Candidate APK by Default**
   - `app-release-unsigned.apk` is built unsigned when untracked `keystore.properties` (or CI signing secrets) are absent so signing keys are never committed to the repository.
   - **Workaround**: Sideload `app-debug.apk` (`com.denberg28.buildmaker.debug`) for immediate device testing, or supply local `keystore.properties` to sign the release APK.

3. **Procedural Vector Graphics & Synthesized Tone Audio**
   - To keep APK size lightweight and avoid third-party proprietary art/audio assets, sprites, gothic dungeons, orbs, and SFX are rendered procedurally via Jetpack Compose `Canvas` and Android `ToneGenerator`. Custom sprite sheets and richer PCM audio banks can be layered onto `IsometricArenaCanvas` and `SoundSynth` in future iterations.

4. **Single-Player Local Campaign (No Battle.net / LAN Co-op Yet)**
   - Characters, Personal Stash, and Shared Stash persist locally (`filesDir/ashen_sanctuary/account.json`) with Hero Build JSON export/import; real-time multiplayer co-op / trading is not implemented in `1.0.0-alpha.1`.
