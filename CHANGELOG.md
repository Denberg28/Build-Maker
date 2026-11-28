# Changelog

All notable changes to **Ashen Sanctuary** (formerly *Build Maker*) are documented here. Format follows Keep a Changelog and Semantic Versioning.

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
