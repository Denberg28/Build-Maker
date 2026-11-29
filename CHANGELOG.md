# Changelog

All notable changes to **Ashen Sanctuary** (formerly *Build Maker*) are documented here. Format follows Keep a Changelog and Semantic Versioning.

## [1.3.0-alpha.1] — 2026-11-29 (Test Candidate / Prerelease — Zero-Drift Controls, Ergonomic Inward HUD & Unified World Proportions)

### Fixed
- **Runaway / Autonomous Hero Movement (`GameEngine`, `GameViewModel`, `GamePlayScreen`)**:
  - Removed endless tap-to-walk targeting in `GameEngine.setTapDestination` so arena taps strictly pick up nearby loot, interact with props/NPCs, or face/attack tapped enemies — never sending the hero walking into walls on its own.
  - Added `GameEngine.stopMovement()` (invoked automatically on modal open, pause, Town Portal, NPC interaction, and exit) plus a `0.08` joystick deadzone.
  - Rewrote `VirtualThumbstick` with `awaitEachGesture` + `try/finally` release guarantees so multi-touch interrupts or cancelled gestures always snap velocity cleanly back to `(0, 0)`.
- **Button Overlap & Far-Edge Landscape Reach (`GamePlayScreen`)**:
  - Shifted the lower-left `VirtualThumbstick` inward (`start = 52 dp, bottom = 14 dp`) and the lower-right skill cluster inward (`end = 48 dp, bottom = 14 dp`) for comfortable two-thumb reach on wide 20:9 landscape phones.
  - Re-spaced the curved `S1`–`S4` thumb-arc offsets around the `66 dp` `ATK` orb so zero buttons overlap, and added hold-to-attack (`GameViewModel.setHoldingAttack`) for smooth continuous melee/bow/spell combat.
- **Hero vs. World Scale Mismatch (`CharacterArtRenderer`, `IsometricArenaCanvas`)**:
  - Applied a single unified `worldScale` across Hero, Minions, Monsters, Act Bosses, and World Props (`propScale = worldScale * 1.18f`) over larger `60 dp × 30 dp` tiles with `26 dp` tall walls, and added articulated legs to standard monsters so humanoids match hero stature while Act Bosses tower over the player.
  - Upgraded `drawCampfireHeroScene` with a gothic ruined archway silhouette, larger roaring campfire, and properly scaled hero showcase.
- **Unexplored Automap Spoilers (`IsometricArenaCanvas`)**: Props (chests, portals, waypoints) now render on the upper-right Automap only after their tile is revealed in `exploredTiles`.

### Changed & Added
- **Decluttered Upper HUD (`GamePlayScreen`)**: Replaced the 8-chip top bar with a compact top-left strip (`☰` collapsible floating drawer for Skills/Stats/Cube/Forge/Quests/Town/Menu, slim `Act • Zone | Lv • Gold` pill, `Bag`, and contextual `+Pts`/`Sell`), and tucked `Map`, `Mus`, `SFX` cleanly beneath the upper-right Automap.
- **Auto-Target Reticle (`IsometricArenaCanvas`)**: Draws a crimson tactical targeting ring beneath the closest alive enemy in range (`<= 8.5` tiles) for crisp mobile aiming.
- **Regression Test (`GameEngineAndSaveTest`)**: Added `tappingEmptyGroundDoesNotCauseAutonomousMovementAndStopHaltsVelocity` (19/19 JVM tests passing).
- Bumped Android version to `1.3.0-alpha.1` (`versionCode = 6`), preserving `applicationId = com.denberg28.buildmaker`.

## [1.2.0-alpha.1] — 2026-11-28 (Test Candidate / Prerelease — Mobile UX, Forge Crafting, Auto-Equip & Polyphonic Audio)

### Added
- **Auto-Equip Best Equipment (`EquipmentAndCrafting.autoEquipBest`)**: 1-tap `★ Auto-Equip` button in Inventory scores identified gear per hero class (respecting STR/DEX/Level requirements) and marks backpack upgrades with a green `▲`.
- **Loot Recycle & Random-Chance Forge Upgrades (`EquipmentAndCrafting`, `ActiveModal.FORGE`)**: Salvage unwanted gear or 1-tap `♻ Recycle Junk` into `Arcane Dust` & `Soul Shards`, then forge-upgrade equipment from `+0` to `+10` with authentic random success chance (`90%` down to `12%`) and `+8%` Pity Bonus on safe failure (item never breaks).
- **Streamlined NPC Selling (`GameModals`, `GameViewModel`)**: Dedicated `Sell` tab (opened by default at Blacksmith), 1-tap `Sell Junk`, direct `Sell` buttons in Inventory while in town, and quick `Sell Loot →` links from Healer & Gambler.
- **New Unit Tests (`EquipmentAndCraftingTest`)**: Added 3 JVM tests verifying class-aware Auto-Equip, junk salvage protection, and random-chance Forge Upgrade stats & pity mechanics (18/18 total JVM tests).

### Changed & Improved
- **Non-Full-Screen Floating Gothic Pop-Up Modals (`GameModals`)**: Centered floating panels (`76%` width, max `660 dp`, `84%` height) over dimmed backdrop with outside-tap dismiss; fixed duplicate `"Gem Gem"` / `"Rune Rune"` subtitles.
- **Minimal Clutter & Larger Upper-Right Automap (`IsometricArenaCanvas`, `GamePlayScreen`)**: Density-scaled `152 dp × 104 dp` upper-right Automap (3.5× larger on high-DPI phones, zero button overlap), proximity-filtered world labels, compact top-left status pill & buff tags.
- **Ergonomic Lower Joystick & Curved Thumb-Arc Skill Cluster (`GamePlayScreen`)**: Lower-left `112 dp` compass joystick with properly dp-scaled `22 dp` tactile golden puck; lower-right curved 4-skill thumb arc hugging a `68 dp` primary `ATK` orb + `LOOT/USE` button.
- **Richer World Backgrounds & Larger Characters (`IsometricArenaCanvas`)**: Biome-tinted atmospheric mist backdrops, weathered floor cracks/moss/embers, flickering wall braziers, and density-scaled tiles/sprites (`54 dp × 27 dp`).
- **8-Voice Polyphonic Streaming PCM Audio Mixer (`SoundSynth`)**: Replaced single-shot tracks with a continuous low-latency `MODE_STREAM` mixer blending overlapping combat/forge SFX and a warmer 12-string Tristram-inspired gothic soundtrack.
- Bumped Android version to `1.2.0-alpha.1` (`versionCode = 5`), preserving `applicationId = com.denberg28.buildmaker`.

## [1.1.0-alpha.1] — 2026-11-28 (Test Candidate / Prerelease — Stability, Landscape & Gothic Art/Audio)

### Fixed
- **Combat Death `ConcurrentModificationException` (`GameEngine`)**: Switched `updateMonsters`, `updateProjectiles`, `updateMinions`, and `updateHazards` to snapshot iteration with a `zoneEpoch` bailout so hero death/respawn or mid-tick zone loads can never mutate active lists during iteration; added deep-copied entity snapshots and regression test `heroDeathDuringCombatRespawnsInTownWithoutConcurrentModificationException`.
- **Zero-Size / Zero-Fill Canvas Gradient Crashes (`IsometricArenaCanvas`, `GamePlayScreen`)**: Guarded all `Canvas` draws against `size <= 2f`, clamped all `RadialGradient` radii `>= 1f`, and guarded `LiquidResourceGlobe` fill rect when `fraction <= 0.005f`.
- **60 Hz Touch Gesture Restart Churn (`IsometricArenaCanvas`)**: Replaced `.pointerInput(snapshot.playerX, snapshot.playerY)` with `.pointerInput(Unit)` + `rememberUpdatedState` so tap gesture recognition never restarts every frame during movement.
- **Main-Thread Auto-Save & Crash Diagnostics (`GameViewModel`, `BuildMakerApp`)**: Offloaded periodic auto-save writes to `Dispatchers.IO`, wrapped `tick(dt)` with non-fatal recovery, and added diagnostic `filesDir/ashen_sanctuary/last_crash.txt` capture.

### Changed & Added
- **Fullscreen Widescreen Landscape Mode (`AndroidManifest.xml`, `MainActivity`, `TitleAndCharacterScreen`, `GamePlayScreen`, `GameModals`)**: Locked to `sensorLandscape` with immersive fullscreen system bars, live animated **Diablo II Campfire Hero Showcase** on Title & Hero Creation screens, ergonomic landscape mobile ARPG HUD (bottom-left thumbstick, bottom-center Life/Mana globes & belt, bottom-right 2×2 skill cluster + primary attack orb), and two-column landscape Inventory & Character Sheet panels.
- **Articulated Character, Minion & Boss Design (`CharacterArtRenderer`)**: Detailed class-unique armor, flowing animated capes, stride legs, headgear (winged Valkyrie circlet, Necro hood, horned Barbarian helm, Sorceress arcane halo, Paladin Zakarum helm), shields, animated weapons, Skeletons/Golem/Valkyrie/Mercenaries, Hell Bovines with poleaxes, and bespoke Act Bosses (Andariel, Duriel, Mephisto, Diablo, Baal).
- **16-Bit PCM Gothic Audio & Ambient Music (`SoundSynth`)**: Replaced `ToneGenerator` beeps with off-UI-thread 22,050 Hz 16-bit PCM DSP synthesis for sword whooshes, spells, heavy impacts, potion gulps, gold clinks, iconic rune/unique bell chimes, heroic level-up chords, and a toggleable dark Tristram-style minor acoustic ambient loop.
- Bumped Android version to `1.1.0-alpha.1` (`versionCode = 4`), preserving `applicationId = com.denberg28.buildmaker`.

## [1.0.0-alpha.1] — 2026-11-28 (Test Candidate / Prerelease — ARPG Rebuild)

### Added
- **Full Diablo II-Inspired Android ARPG Rebuild (`Ashen Sanctuary`)** while preserving Android package identity (`com.denberg28.buildmaker`, `versionCode = 3`):
  - **5 Classes × 15 Skill Trees (45 Skills + Synergies)**: Amazon, Necromancer, Barbarian, Sorceress, Paladin (`SkillCatalog`).
  - **Authentic Stat, Resistance & Combat Math (`StatCalculator`)**: STR/DEX/VIT/ENE, D2 chance-to-hit formula (5%–95%), Shield Block, Dodge, Elemental Resistances with Normal (`0%`), Nightmare (`-40%`), and Hell (`-100%`) penalties, IAS/FCR/FHR/FRW, Crushing Blow, Deadly Strike, Leech, active Set Bonuses, and passive Inventory Charms.
  - **Complete Diablo II Loot Engine (`ItemCatalog`, `LootGenerator`)**: Base tiers, Magic Prefixes/Suffixes, Rare 2-word gear, 3 multi-piece Sets, 16 Iconic Uniques, 33 Runes (`El`–`Zod`), 7 Gem families (`Chipped`–`Perfect`), 10 Runewords (*Stealth* through *Enigma*), Magic Find diminishing returns, Unidentified drops, and Gambling.
  - **Horadric Cube & Socketing (`HoradricCubeEngine`)**: Runeword activation in exact rune order plus 7 classic cube transmutation recipes including the **Secret Cow Level** portal (*Wirt's Leg* + *TP Scroll* in Act I Town).
  - **5-Act World Campaign & Procedural Isometric Dungeons (`WorldCatalog`, `DungeonGenerator`, `GameEngine`)**: 17 zones, 11 quests with permanent rewards, Shrines, Chests, Barrels, Champion/Unique Elite packs, 5 Act Bosses (Andariel, Duriel, Mephisto, Diablo, Baal) + Cow King, Town Portals, Waypoints, Hireable/Equippable Mercenaries, Personal & Shared Stash, and Hardcore mode.
  - **Dark Gothic Isometric Renderer & HUD (`IsometricArenaCanvas`, `GamePlayScreen`, `GameModals`)**: 2.5D diamond tiles, torchlight vignette, animated Liquid Crimson Life & Sapphire Mana Orbs, 4-slot Potion Belt, Weapon Swap `I / II`, Run/Walk toggle, Virtual Analog Thumbstick + tap controls, Automap overlay, and procedural SFX (`SoundSynth`).
  - **Atomic Local Persistence (`SaveRepository`)**: `filesDir/ashen_sanctuary/account.json` with atomic temp-file swap, corrupt-file quarantine recovery, lifecycle pause auto-save, and Hero Build JSON backup/import.

### Removed
- Removed previous embedded hardware documentation/schematic/ESP32 modules from this branch (preserved intact on `feat/build-maker-mvp` commit `67c35d1`).

---

## [0.2.0-rc.1] — 2026-11-23 (Legacy Build Maker Baseline — Preserved on `feat/build-maker-mvp`)
- Embedded hardware documentation, schematic editor, BOM sync, ESP32 read-only telemetry, and PDF/ZIP Build Pack exporter.
