# Ashen Sanctuary — Architecture & Game Systems Specification

## 1. Overview & Identity
- **Game Title**: **Ashen Sanctuary** (Android Diablo II-inspired Gothic Action RPG)
- **Repository**: `Denberg28/Build-Maker`
- **Package Identity**: `com.denberg28.buildmaker` (preserved across releases; debug suffix `.debug`)
- **Platform**: Android 8.0–15 (`minSdk = 26`, `compileSdk = 35`, `targetSdk = 35`), Kotlin 2.0.21 + Jetpack Compose (Material 3), JDK 21, zero external third-party game engine overhead.
- **Permissions**: Zero sensitive permissions; 100% offline local storage (`filesDir/ashen_sanctuary/account.json`).

---

## 2. Layered Module Architecture

| Layer | Package | Responsibility |
| --- | --- | --- |
| **Models** | `com.denberg28.buildmaker.model` | Pure `@Serializable` data classes (`HeroSave`, `AccountSaveStore`, `GameItem`, `ItemStats`, `HeroClass`, `Difficulty`, `MercenaryState`, `QuestProgress`). |
| **Content Catalogs** | `com.denberg28.buildmaker.content` | Authoritative balance & game data: `SkillCatalog` (5 classes × 3 trees = 45 skills), `ItemCatalog` (base tiers, affixes, 33 runes El–Zod, 10 runewords, 3 sets, 16 uniques, 7 gem families), `WorldCatalog` (5 Acts + Secret Cow Level, 17 zones, 21 monsters & Act Bosses, 11 quests). |
| **Domain Engine** | `com.denberg28.buildmaker.domain` | Pure-Kotlin deterministic simulation free of Android imports: `StatCalculator`, `LootGenerator`, `HoradricCubeEngine`, `DungeonGenerator`, `GameEngine` (60 FPS tick, combat, AI, portals, shrines, quests). |
| **Persistence & Audio** | `com.denberg28.buildmaker.data` | `SaveRepository` (atomic temp-file-then-rename JSON writes, automatic corrupt-file quarantine, bounded Hero Build JSON import/export) and `SoundSynth` (zero-asset procedural SFX cues). |
| **UI & Rendering** | `com.denberg28.buildmaker.ui` | `GothicTheme`, `GameViewModel` (60 FPS loop + lifecycle auto-save), `IsometricArenaCanvas` (2.5D diamond tile renderer + torchlight vignette + ground loot plates + Automap), `TitleAndCharacterScreen`, `GamePlayScreen`, and `GameModals`. |

---

## 3. Core Diablo II Feature Matrix

1. **5 Classes × 15 Skill Trees (45 Skills + Synergies)** — Amazon, Necromancer, Barbarian, Sorceress, Paladin with prerequisites, mana scaling, synergies, active auras, passives, summons, curses, warcries, teleport, blessed hammers, whirlwind, corpse explosion, meteor, blizzard, chain lightning.
2. **Authentic Stat Math** — Primary attributes (STR/DEX/VIT/ENE), derived Life/Mana/Stamina, D2 chance-to-hit formula (5%–95% clamp), Shield Block, Dodge, Elemental Resistances (75% cap; Normal `0%`, Nightmare `-40%`, Hell `-100%`), IAS/FCR/FHR/FRW, Crushing Blow, Deadly Strike, Life/Mana Leech, Magic Find diminishing returns (`mf * factor / (mf + factor)`).
3. **Full Loot, Socketing, Sets, Uniques, Charms & 10 Runewords** — Unidentified drops, Identify Scrolls & free Deckard Cain identification, Normal/Superior/Ethereal/Socketed bases, Magic/Rare/Set/Unique items, passive Inventory Charms, 33 Runes (El–Zod), 7 Gems (Chipped–Perfect), and Runewords (*Stealth*, *Steel*, *Leaf*, *Lore*, *Smoke*, *Insight*, *Spirit*, *Heart of the Oak*, *Grief*, *Enigma*).
4. **Horadric Cube** — 7 classic transmutation recipes including 3-Gem upgrade, 3-Rune upgrade, Rejuvenation brewing, 3-Perfect-Gem rerolling, Socket punching, and **Secret Cow Level** portal (*Wirt's Leg* + *TP Scroll* in Act I Town).
5. **5-Act Campaign, Bosses, Mercenaries & Town Services** — Rogue Encampment (Andariel) → Lut Gholein (Duriel) → Kurast Docks (Mephisto) → Pandemonium Fortress (Diablo) → Harrogath (Baal) → Nightmare & Hell unlocks + Secret Cow Level. Hireable/equippable Act I/II/III/V Mercenaries, Personal & Shared Stash, Akara Respec, Larzuk Socket Quest, Repair, and Gambling.
6. **Hardcore Mode & Atomic Persistence** — Optional permadeath Hardcore mode, lifecycle pause auto-save (`onPause`), atomic writes with `.corrupt.` quarantine recovery, and Hero Build JSON backup/import (`<= 500 KB`).
