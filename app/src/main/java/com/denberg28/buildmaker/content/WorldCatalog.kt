package com.denberg28.buildmaker.content

import com.denberg28.buildmaker.model.DamageType

// World — Biome visual palette identifiers for IsometricArenaCanvas
enum class BiomeTheme(
    val floorHexA: Long,
    val floorHexB: Long,
    val wallTopHex: Long,
    val wallSideHex: Long,
    val ambientTintHex: Long
) {
    MOOR_RAIN(0xFF1F2A1E, 0xFF263324, 0xFF3E3A36, 0xFF252220, 0x220D1A12),
    CRYPT_STONE(0xFF242228, 0xFF2D2A33, 0xFF47424F, 0xFF2B2731, 0x33140E1A),
    DESERT_SAND(0xFF473A26, 0xFF52442D, 0xFF7A6343, 0xFF4F3E28, 0x2230200A),
    JUNGLE_RUIN(0xFF1C2E24, 0xFF233A2C, 0xFF3E4F3D, 0xFF253224, 0x220A2014),
    HELL_OBSIDIAN(0xFF2A1618, 0xFF361C1E, 0xFF5C2824, 0xFF381614, 0x33380A05),
    SNOW_HIGHLAND(0xFF2F3B47, 0xFF3A4957, 0xFF64748B, 0xFF3E4C5E, 0x22101F30),
    COW_MEADOW(0xFF243B22, 0xFF2C4729, 0xFF59442E, 0xFF3B2B1B, 0x1A182810)
}

enum class EliteModifier(val label: String, val colorHex: Long) {
    EXTRA_FAST("Extra Fast", 0xFFFACC15),
    EXTRA_STRONG("Extra Strong", 0xFFEF4444),
    FIRE_ENCHANTED("Fire Enchanted", 0xFFF97316),
    COLD_ENCHANTED("Cold Enchanted", 0xFF38BDF8),
    LIGHTNING_ENCHANTED("Lightning Enchanted", 0xFFFDE047),
    STONE_SKIN("Stone Skin", 0xFF94A3B8),
    MANA_BURN("Mana Burn", 0xFF60A5FA),
    CURSED("Cursed", 0xFFC084FC)
}

data class MonsterArchetype(
    val id: String,
    val name: String,
    val baseHp: Double,
    val baseDamageMin: Double,
    val baseDamageMax: Double,
    val baseDefense: Int,
    val baseXp: Long,
    val moveSpeed: Double,
    val attackRange: Double,
    val attackCooldown: Double,
    val damageType: DamageType = DamageType.PHYSICAL,
    val isRanged: Boolean = false,
    val isBoss: Boolean = false,
    val bodyColorHex: Long,
    val accentColorHex: Long,
    val scale: Float = 1.0f,
    val fireRes: Int = 0,
    val coldRes: Int = 0,
    val lightRes: Int = 0,
    val poisonRes: Int = 0
)

data class ZoneDefinition(
    val id: String,
    val act: Int,
    val name: String,
    val isTown: Boolean,
    val areaLevel: Int,
    val biome: BiomeTheme,
    val hasWaypoint: Boolean,
    val nextZoneId: String? = null,
    val prevZoneId: String? = null,
    val monsterPool: List<String> = emptyList(),
    val bossId: String? = null,
    val questId: String? = null,
    val packCount: Int = 8,
    val mapWidth: Int = 34,
    val mapHeight: Int = 34
)

data class QuestDefinition(
    val id: String,
    val act: Int,
    val title: String,
    val zoneId: String,
    val targetMonsterId: String? = null, // null = clear enemies in zone
    val targetCount: Int = 1,
    val rewardSummary: String,
    val rewardSkillPoints: Int = 0,
    val rewardStatPoints: Int = 0,
    val rewardGold: Int = 0,
    val rewardRespec: Boolean = false,
    val rewardSocket: Boolean = false,
    val rewardWirtsLeg: Boolean = false
)

// World — Authoritative 5-Act Sanctuary campaign + Secret Cow Level + 10 Quests + 5 Act Bosses
object WorldCatalog {

    val monsters: Map<String, MonsterArchetype> = listOf(
        // Act I
        MonsterArchetype("fallen", "Fallen Imp", 34.0, 4.0, 8.0, 18, 28L, 2.5, 1.3, 1.0, bodyColorHex = 0xFFB91C1C, accentColorHex = 0xFFFCA5A5, fireRes = 30),
        MonsterArchetype("zombie", "Hungry Dead", 48.0, 5.0, 10.0, 14, 34L, 1.6, 1.3, 1.25, bodyColorHex = 0xFF4D7C0F, accentColorHex = 0xFFBEF264, poisonRes = 40),
        MonsterArchetype("skel_archer", "Skeleton Archer", 36.0, 6.0, 11.0, 22, 42L, 2.2, 6.0, 1.35, isRanged = true, bodyColorHex = 0xFFD6D3D1, accentColorHex = 0xFF78716C),
        MonsterArchetype("goatman", "Moon Clan Goatman", 68.0, 9.0, 16.0, 32, 62L, 2.6, 1.5, 1.05, bodyColorHex = 0xFF7C2D12, accentColorHex = 0xFFFB923C),
        MonsterArchetype("andariel", "Andariel, Maiden of Anguish", 460.0, 18.0, 32.0, 85, 680L, 2.7, 2.2, 1.15, damageType = DamageType.POISON, isBoss = true, bodyColorHex = 0xFF15803D, accentColorHex = 0xFF86EFAC, scale = 1.65f, fireRes = -25, poisonRes = 75),
        // Act II
        MonsterArchetype("mummy", "Dried Corpse", 98.0, 13.0, 22.0, 45, 95L, 1.9, 1.4, 1.2, damageType = DamageType.POISON, bodyColorHex = 0xFFA16207, accentColorHex = 0xFFFDE047, poisonRes = 50),
        MonsterArchetype("scarab", "Lightning Beetle", 112.0, 14.0, 26.0, 56, 118L, 2.6, 1.5, 1.0, damageType = DamageType.LIGHTNING, bodyColorHex = 0xFF1D4ED8, accentColorHex = 0xFF93C5FD, lightRes = 65),
        MonsterArchetype("radament", "Radament the Unraveler", 420.0, 20.0, 34.0, 90, 520L, 2.1, 4.5, 1.3, damageType = DamageType.POISON, isRanged = true, isBoss = true, bodyColorHex = 0xFF65A30D, accentColorHex = 0xFFECFCCB, scale = 1.45f, poisonRes = 70),
        MonsterArchetype("duriel", "Duriel, Lord of Pain", 880.0, 28.0, 48.0, 140, 1450L, 3.1, 1.9, 0.95, damageType = DamageType.COLD, isBoss = true, bodyColorHex = 0xFF0369A1, accentColorHex = 0xFF7DD3FC, scale = 1.75f, coldRes = 75),
        // Act III
        MonsterArchetype("fetish", "Flayer Fetish", 125.0, 18.0, 30.0, 72, 155L, 3.3, 1.3, 0.85, bodyColorHex = 0xFF047857, accentColorHex = 0xFF6EE7B7),
        MonsterArchetype("council", "Zakarum Council Member", 230.0, 26.0, 44.0, 105, 290L, 2.4, 5.5, 1.25, damageType = DamageType.FIRE, isRanged = true, bodyColorHex = 0xFFB45309, accentColorHex = 0xFFFBBF24, fireRes = 60, lightRes = 40),
        MonsterArchetype("mephisto", "Mephisto, Lord of Hatred", 1420.0, 38.0, 66.0, 190, 2400L, 2.6, 5.8, 1.15, damageType = DamageType.COLD, isRanged = true, isBoss = true, bodyColorHex = 0xFF0E7490, accentColorHex = 0xFF67E8F9, scale = 1.8f, coldRes = 65, lightRes = 55),
        // Act IV
        MonsterArchetype("venom_lord", "Venom Lord", 310.0, 34.0, 56.0, 145, 360L, 2.7, 2.2, 1.05, damageType = DamageType.FIRE, bodyColorHex = 0xFF991B1B, accentColorHex = 0xFFF97316, fireRes = 75),
        MonsterArchetype("oblivion_knight", "Oblivion Knight", 265.0, 32.0, 58.0, 155, 390L, 2.3, 6.5, 1.25, damageType = DamageType.MAGIC, isRanged = true, bodyColorHex = 0xFF4C1D95, accentColorHex = 0xFFC4B5FD, coldRes = 60),
        MonsterArchetype("izual", "Izual, Fallen Angel", 1250.0, 36.0, 58.0, 165, 1800L, 2.4, 2.0, 1.15, damageType = DamageType.COLD, isBoss = true, bodyColorHex = 0xFF1E3A8A, accentColorHex = 0xFF93C5FD, scale = 1.6f, coldRes = 70),
        MonsterArchetype("diablo", "Diablo, Lord of Terror", 2350.0, 52.0, 88.0, 240, 4200L, 2.8, 5.5, 1.1, damageType = DamageType.FIRE, isRanged = true, isBoss = true, bodyColorHex = 0xFF7F1D1D, accentColorHex = 0xFFEF4444, scale = 1.95f, fireRes = 60, lightRes = 50),
        // Act V
        MonsterArchetype("death_mauler", "Blood Mauler", 380.0, 42.0, 68.0, 180, 480L, 2.6, 1.8, 1.0, bodyColorHex = 0xFF6B21A8, accentColorHex = 0xFFE879F9),
        MonsterArchetype("minion_destruction", "Lister's Minion", 490.0, 50.0, 82.0, 210, 620L, 2.9, 1.8, 0.95, damageType = DamageType.FIRE, bodyColorHex = 0xFF9A3412, accentColorHex = 0xFFFDBA74, fireRes = 65),
        MonsterArchetype("baal", "Baal, Lord of Destruction", 3400.0, 62.0, 106.0, 290, 6800L, 2.7, 6.2, 1.05, damageType = DamageType.COLD, isRanged = true, isBoss = true, bodyColorHex = 0xFF312E81, accentColorHex = 0xFFA5B4FC, scale = 2.0f, fireRes = 50, coldRes = 55, lightRes = 50),
        // Secret Cow Level
        MonsterArchetype("hell_bovine", "Hell Bovine", 420.0, 44.0, 74.0, 190, 590L, 2.5, 1.7, 1.0, bodyColorHex = 0xFFF5F5F4, accentColorHex = 0xFF1C1917),
        MonsterArchetype("cow_king", "The Cow King", 2100.0, 58.0, 96.0, 240, 3800L, 2.8, 2.0, 0.95, damageType = DamageType.LIGHTNING, isBoss = true, bodyColorHex = 0xFFFDE68A, accentColorHex = 0xFF1C1917, scale = 1.85f, lightRes = 75)
    ).associateBy { it.id }

    val zones: List<ZoneDefinition> = listOf(
        // Act I
        ZoneDefinition("act1_town", 1, "Rogue Encampment", true, 1, BiomeTheme.MOOR_RAIN, true, nextZoneId = "act1_blood_moor", mapWidth = 24, mapHeight = 24),
        ZoneDefinition("act1_blood_moor", 1, "Blood Moor & Den of Evil", false, 2, BiomeTheme.MOOR_RAIN, true, prevZoneId = "act1_town", nextZoneId = "act1_tristram", monsterPool = listOf("fallen", "zombie"), questId = "q_den_of_evil", packCount = 7),
        ZoneDefinition("act1_tristram", 1, "Stony Field & Tristram", false, 5, BiomeTheme.CRYPT_STONE, true, prevZoneId = "act1_blood_moor", nextZoneId = "act1_catacombs", monsterPool = listOf("fallen", "skel_archer", "goatman"), questId = "q_rescue_cain", packCount = 8),
        ZoneDefinition("act1_catacombs", 1, "Catacombs Level 4", false, 9, BiomeTheme.CRYPT_STONE, true, prevZoneId = "act1_tristram", nextZoneId = "act2_town", monsterPool = listOf("zombie", "skel_archer", "goatman"), bossId = "andariel", questId = "q_andariel", packCount = 8),
        // Act II
        ZoneDefinition("act2_town", 2, "Lut Gholein", true, 12, BiomeTheme.DESERT_SAND, true, prevZoneId = "act1_catacombs", nextZoneId = "act2_sewers", mapWidth = 24, mapHeight = 24),
        ZoneDefinition("act2_sewers", 2, "Lut Gholein Sewers", false, 14, BiomeTheme.DESERT_SAND, true, prevZoneId = "act2_town", nextZoneId = "act2_tomb", monsterPool = listOf("mummy", "skel_archer", "scarab"), bossId = "radament", questId = "q_radament", packCount = 8),
        ZoneDefinition("act2_tomb", 2, "Tal Rasha's Chamber", false, 18, BiomeTheme.DESERT_SAND, true, prevZoneId = "act2_sewers", nextZoneId = "act3_town", monsterPool = listOf("mummy", "scarab", "goatman"), bossId = "duriel", questId = "q_duriel", packCount = 9),
        // Act III
        ZoneDefinition("act3_town", 3, "Kurast Docks", true, 20, BiomeTheme.JUNGLE_RUIN, true, prevZoneId = "act2_tomb", nextZoneId = "act3_jungle", mapWidth = 24, mapHeight = 24),
        ZoneDefinition("act3_jungle", 3, "Flayer Jungle & Travincal", false, 23, BiomeTheme.JUNGLE_RUIN, true, prevZoneId = "act3_town", nextZoneId = "act3_durance", monsterPool = listOf("fetish", "council"), questId = "q_lam_esen", packCount = 9),
        ZoneDefinition("act3_durance", 3, "Durance of Hate Level 3", false, 26, BiomeTheme.CRYPT_STONE, true, prevZoneId = "act3_jungle", nextZoneId = "act4_town", monsterPool = listOf("fetish", "council", "mummy"), bossId = "mephisto", questId = "q_mephisto", packCount = 9),
        // Act IV
        ZoneDefinition("act4_town", 4, "Pandemonium Fortress", true, 28, BiomeTheme.HELL_OBSIDIAN, true, prevZoneId = "act3_durance", nextZoneId = "act4_steppes", mapWidth = 24, mapHeight = 24),
        ZoneDefinition("act4_steppes", 4, "Plains of Despair", false, 30, BiomeTheme.HELL_OBSIDIAN, true, prevZoneId = "act4_town", nextZoneId = "act4_chaos", monsterPool = listOf("venom_lord", "oblivion_knight"), bossId = "izual", questId = "q_izual", packCount = 9),
        ZoneDefinition("act4_chaos", 4, "Chaos Sanctuary", false, 34, BiomeTheme.HELL_OBSIDIAN, true, prevZoneId = "act4_steppes", nextZoneId = "act5_town", monsterPool = listOf("venom_lord", "oblivion_knight"), bossId = "diablo", questId = "q_diablo", packCount = 10),
        // Act V
        ZoneDefinition("act5_town", 5, "Harrogath", true, 36, BiomeTheme.SNOW_HIGHLAND, true, prevZoneId = "act4_chaos", nextZoneId = "act5_foothills", mapWidth = 24, mapHeight = 24),
        ZoneDefinition("act5_foothills", 5, "Bloody Foothills", false, 38, BiomeTheme.SNOW_HIGHLAND, true, prevZoneId = "act5_town", nextZoneId = "act5_throne", monsterPool = listOf("death_mauler", "skel_archer", "minion_destruction"), questId = "q_harrogath_siege", packCount = 10),
        ZoneDefinition("act5_throne", 5, "Throne of Destruction", false, 43, BiomeTheme.SNOW_HIGHLAND, true, prevZoneId = "act5_foothills", nextZoneId = "act1_town", monsterPool = listOf("death_mauler", "oblivion_knight", "minion_destruction"), bossId = "baal", questId = "q_baal", packCount = 10),
        // Bonus Secret Cow Level
        ZoneDefinition("secret_cow_level", 1, "The Secret Cow Level", false, 46, BiomeTheme.COW_MEADOW, false, prevZoneId = "act1_town", monsterPool = listOf("hell_bovine"), bossId = "cow_king", packCount = 14, mapWidth = 38, mapHeight = 38)
    )

    val zoneById: Map<String, ZoneDefinition> = zones.associateBy { it.id }

    fun townZoneForAct(act: Int): ZoneDefinition = when (act) {
        2 -> zoneById.getValue("act2_town")
        3 -> zoneById.getValue("act3_town")
        4 -> zoneById.getValue("act4_town")
        5 -> zoneById.getValue("act5_town")
        else -> zoneById.getValue("act1_town")
    }

    val quests: List<QuestDefinition> = listOf(
        QuestDefinition("q_den_of_evil", 1, "Den of Evil", "act1_blood_moor", targetMonsterId = null, targetCount = 10, rewardSummary = "+1 Skill Point & 1 Akara Respec", rewardSkillPoints = 1, rewardGold = 250, rewardRespec = true),
        QuestDefinition("q_rescue_cain", 1, "The Search for Cain", "act1_tristram", targetMonsterId = null, targetCount = 12, rewardSummary = "Wirt's Leg + 400 Gold + Free Identify", rewardGold = 400, rewardWirtsLeg = true),
        QuestDefinition("q_andariel", 1, "Sisters to the Slaughter", "act1_catacombs", targetMonsterId = "andariel", targetCount = 1, rewardSummary = "Unlock Act II Lut Gholein + 750 Gold", rewardGold = 750),
        QuestDefinition("q_radament", 2, "Radament's Lair", "act2_sewers", targetMonsterId = "radament", targetCount = 1, rewardSummary = "Book of Skill (+1 Skill Point)", rewardSkillPoints = 1, rewardGold = 600),
        QuestDefinition("q_duriel", 2, "The Seven Tombs", "act2_tomb", targetMonsterId = "duriel", targetCount = 1, rewardSummary = "Unlock Act III Kurast + 1200 Gold", rewardGold = 1200),
        QuestDefinition("q_lam_esen", 3, "Lam Esen's Tome", "act3_jungle", targetMonsterId = null, targetCount = 14, rewardSummary = "+5 Attribute Points + 1000 Gold", rewardStatPoints = 5, rewardGold = 1000),
        QuestDefinition("q_mephisto", 3, "The Guardian", "act3_durance", targetMonsterId = "mephisto", targetCount = 1, rewardSummary = "Unlock Act IV Pandemonium + 1800 Gold", rewardGold = 1800),
        QuestDefinition("q_izual", 4, "The Fallen Angel", "act4_steppes", targetMonsterId = "izual", targetCount = 1, rewardSummary = "+2 Skill Points from Tyrael", rewardSkillPoints = 2, rewardGold = 1500),
        QuestDefinition("q_diablo", 4, "Terror's End", "act4_chaos", targetMonsterId = "diablo", targetCount = 1, rewardSummary = "Unlock Act V Harrogath + 2800 Gold", rewardGold = 2800),
        QuestDefinition("q_harrogath_siege", 5, "Siege on Harrogath", "act5_foothills", targetMonsterId = null, targetCount = 15, rewardSummary = "Larzuk Socket Reward + 2000 Gold", rewardGold = 2000, rewardSocket = true),
        QuestDefinition("q_baal", 5, "Eve of Destruction", "act5_throne", targetMonsterId = "baal", targetCount = 1, rewardSummary = "Unlock Next Difficulty Tier + 5000 Gold", rewardGold = 5000)
    )

    val questById: Map<String, QuestDefinition> = quests.associateBy { it.id }
}
