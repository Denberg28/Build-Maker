# Ashen Sanctuary (Rebuild of Build-Maker)

**Offline-first Android dark gothic Action RPG inspired by Diablo II: Lord of Destruction — built in pure Kotlin 2.0 & Jetpack Compose with 2.5D isometric real-time combat.**

- **Package identity**: `com.denberg28.buildmaker` (debug side-by-side: `com.denberg28.buildmaker.debug`)
- **Platform**: Android 8.0–15 (`minSdk = 26`, `compileSdk = 35`, `targetSdk = 35`) — Kotlin 2.0.21 + Jetpack Compose (Material 3)
- **Storage**: 100% offline local storage (`filesDir/ashen_sanctuary/account.json`), atomic JSON writes, corrupt-file quarantine, zero network permissions
- **Current release tier**: `1.0.0-alpha.1` (**Test Candidate / Prerelease** — automated JVM tests, Android Lint, and APK builds verified; physical Android device playtest pending)

---

## Classic Diablo II Features Implemented

1. **5 Playable Hero Classes × 15 Skill Trees (45 Skills + Synergies)**
   - **Amazon** (*Javelin & Spear*, *Passive & Magic*, *Bow & Crossbow* — Jab, Power Strike, Lightning Fury, Critical Strike, Dodge, Valkyrie, Magic Arrow, Multiple Shot, Freezing Arrow)
   - **Necromancer** (*Summoning*, *Poison & Bone*, *Curses* — Raise Skeleton, Skeleton Mastery, Clay Golem, Teeth, Bone Spear, Corpse Explosion, Amplify Damage, Decrepify, Life Tap)
   - **Barbarian** (*Combat Skills*, *Combat Masteries*, *Warcries* — Bash, Whirlwind, Berserk, Weapon Mastery, Iron Skin, Natural Resistance, Howl, Battle Orders, War Cry)
   - **Sorceress** (*Fire*, *Lightning*, *Cold* — Fire Bolt, Fireball, Meteor, Charged Bolt, Teleport, Chain Lightning, Ice Bolt, Frost Nova, Blizzard)
   - **Paladin** (*Combat*, *Offensive Auras*, *Defensive Auras* — Smite, Zeal, Blessed Hammer, Might, Fanaticism, Conviction, Prayer, Defiance, Salvation)
   - Plus **Hardcore Mode** (permadeath) and **Normal / Nightmare (`-40%` Res) / Hell (`-100%` Res)** difficulty tiers!

2. **Real-Time 2.5D Isometric Action Combat & Classic HUD**
   - 60 FPS Compose Canvas isometric dungeon renderer with distinct Act biome palettes, dynamic torchlight vignette, animated **Liquid Crimson Life & Sapphire Mana Orbs**, XP & Stamina bars, **Run/Walk** toggle, **Weapon Swap `I / II`**, **4-slot Potion Belt**, **Virtual Analog Thumbstick** + **Tap-to-Move/Attack/Loot**, **Automap** overlay, and procedural SFX cues.

3. **Authentic Diablo II Loot, Socketing, Runewords, Sets, Uniques & Charms**
   - Unidentified drops + Scroll of Identify / free **Deckard Cain** Identify All
   - Normal / Superior / Ethereal / Socketed bases, Magic (Prefix + Suffix), Rare (procedural 2-word names), **3 Multi-Piece Sets** (*Sigon's*, *Tal Rasha's*, *Immortal King*), **16 Iconic Uniques** (*Shako*, *SoJ*, *Vipermagi*, *Windforce*, *The Oculus*, *Titan's Revenge*, *Herald of Zakarum*, *Enigma*-tier loot, *Gheed's Fortune*, *Annihilus*), **33 Runes** (`El` #1 through `Zod` #33), **7 Gem Families** (`Chipped`–`Perfect`), passive **Inventory Charms**, and **10 Runewords** (*Stealth*, *Steel*, *Leaf*, *Lore*, *Smoke*, *Insight*, *Spirit*, *Heart of the Oak*, *Grief*, *Enigma*).

4. **Horadric Cube Transmutation**
   - 3× Identical Gems → Upgrade quality; 3× Identical Runes → Next tier Rune; 3× Rejuvenation → Full Rejuvenation; 3 HP + 3 MP + Gem → Rejuvenation; Gear + 3 Perfect Gems → Reroll; Unsocketed Gear + Ral + Amn + Perfect Amethyst → Punch Sockets; **Wirt's Leg + Town Portal Scroll in Act I Town → Secret Cow Level!**

5. **5-Act World Campaign, Bosses, Quests, Waypoints & Town Services**
   - Act I **Andariel**, Act II **Duriel** (+ Radament), Act III **Mephisto**, Act IV **Diablo** (+ Izual), Act V **Baal**, plus **The Secret Cow Level** (Cow King)!
   - **Town Portals**, **Waypoint Network**, **11 Quests** with permanent rewards (+Skill Points, +Stat Points, Respec, Larzuk Socket Quest, Wirt's Leg), **Hireable & Equippable Mercenaries** (Act I Rogue, Act II Holy Freeze Guard, Act III Iron Wolf, Act V Barbarian), **Blacksmith** (Trade/Repair/Socket), **Healer** (Heal/Potions/Respec), **Gambler**, **Personal & Shared Stash**, and **Hero Build JSON Export/Import**.

---

## Reproducible Setup, Build & Test Commands

### Prerequisites
- **JDK 21** (`JAVA_HOME`)
- **Android SDK** (`ANDROID_HOME` with `platforms;android-35` and `build-tools;35.0.0`)

### Commands
```bash
# 1. Run JVM unit tests (stats, synergies, runewords, Horadric Cube, loot, dungeons, engine, save recovery)
./gradlew testDebugUnitTest --no-daemon

# 2. Run Android static analysis (Lint)
./gradlew lintDebug --no-daemon

# 3. Assemble Debug and R8-minified Release Candidate APKs
./gradlew assembleDebug assembleRelease --no-daemon
```

---

## Installation, Upgrade & Rollback
- **Debug APK (sideload-ready)**: `adb install -r app/build/outputs/apk/debug/app-debug.apk`
- **Release APK (R8-minified, unsigned unless `keystore.properties` is provided)**: Sign `app/build/outputs/apk/release/app-release-unsigned.apk` with your release keystore before installing.
- **Rollback to previous Build Maker hardware-doc app**: The previous `0.2.0-rc.1` baseline remains untouched on branch `feat/build-maker-mvp` (commit `67c35d1`).

---

## Documentation Map
- [`AGENTS.md`](AGENTS.md) — Engineering workflow, QA gates, and project rules
- [`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md) — System architecture & Diablo II feature specification
- [`docs/CODE_EDIT_GUIDE.md`](docs/CODE_EDIT_GUIDE.md) — Authoritative tuning & manual-edit table
- [`docs/TESTING.md`](docs/TESTING.md) — QA Gates A–F, automated test evidence, and device playtest checklist
- [`docs/KNOWN_ISSUES.md`](docs/KNOWN_ISSUES.md) — Material limitations and release-tier status
- [`CHANGELOG.md`](CHANGELOG.md) — Version history
