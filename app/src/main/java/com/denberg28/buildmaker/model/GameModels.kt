package com.denberg28.buildmaker.model

import kotlinx.serialization.Serializable

// Schema — Authoritative save-file version for Ashen Sanctuary
// Increment CURRENT_SAVE_SCHEMA_VERSION whenever a breaking field change is introduced.
const val CURRENT_SAVE_SCHEMA_VERSION = 1

// Classes — Five classic Diablo II-inspired playable hero archetypes
// Base attributes and per-point vitality/energy ratios control class identity and scaling.
@Serializable
enum class HeroClass(
    val displayName: String,
    val title: String,
    val loreSummary: String,
    val baseStr: Int,
    val baseDex: Int,
    val baseVit: Int,
    val baseEne: Int,
    val baseLife: Int,
    val baseMana: Int,
    val baseStamina: Int,
    val lifePerLevel: Double,
    val manaPerLevel: Double,
    val lifePerVit: Double,
    val manaPerEne: Double,
    val primaryColorHex: Long
) {
    AMAZON(
        displayName = "Amazon",
        title = "Spear & Bow Maiden",
        loreSummary = "Master of javelin storms, lethal volley arrows, and evasive passives.",
        baseStr = 20, baseDex = 25, baseVit = 20, baseEne = 15,
        baseLife = 50, baseMana = 15, baseStamina = 84,
        lifePerLevel = 2.0, manaPerLevel = 1.5, lifePerVit = 3.0, manaPerEne = 1.5,
        primaryColorHex = 0xFFD97706
    ),
    NECROMANCER(
        displayName = "Necromancer",
        title = "Priest of Rathma",
        loreSummary = "Commands undead armies, bone spears, corpse explosions, and hexes.",
        baseStr = 15, baseDex = 25, baseVit = 15, baseEne = 25,
        baseLife = 45, baseMana = 25, baseStamina = 79,
        lifePerLevel = 1.5, manaPerLevel = 2.0, lifePerVit = 2.0, manaPerEne = 2.0,
        primaryColorHex = 0xFF10B981
    ),
    BARBARIAN(
        displayName = "Barbarian",
        title = "Mount Arreat Warrior",
        loreSummary = "Unstoppable melee juggernaut wielding whirlwind cleaves and battle warcries.",
        baseStr = 30, baseDex = 20, baseVit = 25, baseEne = 10,
        baseLife = 55, baseMana = 10, baseStamina = 92,
        lifePerLevel = 2.0, manaPerLevel = 1.0, lifePerVit = 4.0, manaPerEne = 1.0,
        primaryColorHex = 0xFFDC2626
    ),
    SORCERESS(
        displayName = "Sorceress",
        title = "Zann Esu Elementalist",
        loreSummary = "Channels fire, lightning, and blizzard tempests while teleporting across battlefields.",
        baseStr = 10, baseDex = 25, baseVit = 10, baseEne = 35,
        baseLife = 40, baseMana = 35, baseStamina = 74,
        lifePerLevel = 1.0, manaPerLevel = 2.0, lifePerVit = 2.0, manaPerEne = 2.0,
        primaryColorHex = 0xFF3B82F6
    ),
    PALADIN(
        displayName = "Paladin",
        title = "Zakarum Templar",
        loreSummary = "Radiates party-wide holy auras while unleashing zeal strikes and blessed hammers.",
        baseStr = 25, baseDex = 20, baseVit = 25, baseEne = 15,
        baseLife = 55, baseMana = 15, baseStamina = 89,
        lifePerLevel = 2.0, manaPerLevel = 1.5, lifePerVit = 3.0, manaPerEne = 1.5,
        primaryColorHex = 0xFFEAB308
    )
}

// Progression — Three classic difficulty tiers with authentic resistance penalties
@Serializable
enum class Difficulty(
    val displayName: String,
    val resistancePenalty: Int,
    val monsterLevelBonus: Int,
    val monsterHpMultiplier: Double,
    val monsterDamageMultiplier: Double,
    val xpMultiplier: Double,
    val dropBonusTier: Int
) {
    NORMAL("Normal", 0, 0, 1.0, 1.0, 1.0, 0),
    NIGHTMARE("Nightmare", -40, 32, 2.6, 1.9, 2.2, 2),
    HELL("Hell", -100, 62, 6.2, 3.4, 4.5, 4)
}

@Serializable
enum class DamageType(val label: String) {
    PHYSICAL("Physical"),
    FIRE("Fire"),
    COLD("Cold"),
    LIGHTNING("Lightning"),
    POISON("Poison"),
    MAGIC("Magic")
}

// Items — Classic color-coded Diablo II rarity ladder
@Serializable
enum class ItemRarity(val displayName: String) {
    NORMAL("Normal"),
    SUPERIOR("Superior"),
    MAGIC("Magic"),
    RARE("Rare"),
    SET("Set"),
    UNIQUE("Unique"),
    RUNE("Rune"),
    GEM("Gem"),
    CHARM("Charm"),
    CONSUMABLE("Consumable"),
    QUEST("Quest")
}

@Serializable
enum class EquipSlot(val label: String) {
    HELM("Helm"),
    AMULET("Amulet"),
    ARMOR("Body Armor"),
    MAIN_HAND("Main Hand"),
    OFF_HAND("Off-Hand"),
    GLOVES("Gloves"),
    BELT("Belt"),
    RING_LEFT("Left Ring"),
    RING_RIGHT("Right Ring"),
    BOOTS("Boots")
}

@Serializable
enum class ItemCategory(val displayName: String, val targetSlot: EquipSlot? = null) {
    WEAPON_SWORD("Sword", EquipSlot.MAIN_HAND),
    WEAPON_AXE("Axe", EquipSlot.MAIN_HAND),
    WEAPON_BOW("Bow", EquipSlot.MAIN_HAND),
    WEAPON_JAVELIN("Javelin", EquipSlot.MAIN_HAND),
    WEAPON_STAFF("Staff", EquipSlot.MAIN_HAND),
    WEAPON_WAND("Wand", EquipSlot.MAIN_HAND),
    WEAPON_SCEPTER("Scepter", EquipSlot.MAIN_HAND),
    WEAPON_POLEARM("Polearm", EquipSlot.MAIN_HAND),
    SHIELD("Shield", EquipSlot.OFF_HAND),
    HELM("Helm", EquipSlot.HELM),
    ARMOR("Armor", EquipSlot.ARMOR),
    GLOVES("Gloves", EquipSlot.GLOVES),
    BELT("Belt", EquipSlot.BELT),
    BOOTS("Boots", EquipSlot.BOOTS),
    RING("Ring", EquipSlot.RING_LEFT),
    AMULET("Amulet", EquipSlot.AMULET),
    CHARM_SMALL("Small Charm", null),
    CHARM_LARGE("Large Charm", null),
    CHARM_GRAND("Grand Charm", null),
    POTION_HEALTH("Health Potion", null),
    POTION_MANA("Mana Potion", null),
    POTION_REJUV("Rejuvenation Potion", null),
    POTION_FULL_REJUV("Full Rejuvenation Potion", null),
    SCROLL_TP("Scroll of Town Portal", null),
    SCROLL_ID("Scroll of Identify", null),
    RUNE("Rune", null),
    GEM("Gem", null),
    QUEST_ITEM("Quest Item", null);

    val isWeapon: Boolean
        get() = targetSlot == EquipSlot.MAIN_HAND

    val isArmorPiece: Boolean
        get() = this == HELM || this == ARMOR || this == SHIELD || this == GLOVES || this == BELT || this == BOOTS

    val isCharm: Boolean
        get() = this == CHARM_SMALL || this == CHARM_LARGE || this == CHARM_GRAND

    val isPotion: Boolean
        get() = this == POTION_HEALTH || this == POTION_MANA || this == POTION_REJUV || this == POTION_FULL_REJUV

    val isEquippable: Boolean
        get() = targetSlot != null
}

// Items — Complete stat block shared across base gear, affixes, gems, runes, charms, and sets
@Serializable
data class ItemStats(
    val minDamage: Int = 0,
    val maxDamage: Int = 0,
    val enhancedDamagePct: Int = 0,
    val fireDamageMin: Int = 0,
    val fireDamageMax: Int = 0,
    val coldDamageMin: Int = 0,
    val coldDamageMax: Int = 0,
    val lightningDamageMin: Int = 0,
    val lightningDamageMax: Int = 0,
    val poisonDamage: Int = 0,
    val defense: Int = 0,
    val enhancedDefensePct: Int = 0,
    val blockChance: Int = 0,
    val reqLevel: Int = 1,
    val reqStr: Int = 0,
    val reqDex: Int = 0,
    val strength: Int = 0,
    val dexterity: Int = 0,
    val vitality: Int = 0,
    val energy: Int = 0,
    val life: Int = 0,
    val mana: Int = 0,
    val maxLifePct: Int = 0,
    val maxManaPct: Int = 0,
    val allRes: Int = 0,
    val fireRes: Int = 0,
    val coldRes: Int = 0,
    val lightningRes: Int = 0,
    val poisonRes: Int = 0,
    val attackRating: Int = 0,
    val ias: Int = 0,
    val fcr: Int = 0,
    val fhr: Int = 0,
    val frw: Int = 0,
    val lifeLeech: Int = 0,
    val manaLeech: Int = 0,
    val magicFind: Int = 0,
    val goldFind: Int = 0,
    val crushingBlow: Int = 0,
    val deadlyStrike: Int = 0,
    val allSkills: Int = 0,
    val lifeRegen: Int = 0,
    val manaRegenPct: Int = 0,
    val damageReducePct: Int = 0,
    val beltSlots: Int = 0
) {
    operator fun plus(other: ItemStats): ItemStats = ItemStats(
        minDamage = minDamage + other.minDamage,
        maxDamage = maxDamage + other.maxDamage,
        enhancedDamagePct = enhancedDamagePct + other.enhancedDamagePct,
        fireDamageMin = fireDamageMin + other.fireDamageMin,
        fireDamageMax = fireDamageMax + other.fireDamageMax,
        coldDamageMin = coldDamageMin + other.coldDamageMin,
        coldDamageMax = coldDamageMax + other.coldDamageMax,
        lightningDamageMin = lightningDamageMin + other.lightningDamageMin,
        lightningDamageMax = lightningDamageMax + other.lightningDamageMax,
        poisonDamage = poisonDamage + other.poisonDamage,
        defense = defense + other.defense,
        enhancedDefensePct = enhancedDefensePct + other.enhancedDefensePct,
        blockChance = blockChance + other.blockChance,
        reqLevel = maxOf(reqLevel, other.reqLevel),
        reqStr = maxOf(reqStr, other.reqStr),
        reqDex = maxOf(reqDex, other.reqDex),
        strength = strength + other.strength,
        dexterity = dexterity + other.dexterity,
        vitality = vitality + other.vitality,
        energy = energy + other.energy,
        life = life + other.life,
        mana = mana + other.mana,
        maxLifePct = maxLifePct + other.maxLifePct,
        maxManaPct = maxManaPct + other.maxManaPct,
        allRes = allRes + other.allRes,
        fireRes = fireRes + other.fireRes,
        coldRes = coldRes + other.coldRes,
        lightningRes = lightningRes + other.lightningRes,
        poisonRes = poisonRes + other.poisonRes,
        attackRating = attackRating + other.attackRating,
        ias = ias + other.ias,
        fcr = fcr + other.fcr,
        fhr = fhr + other.fhr,
        frw = frw + other.frw,
        lifeLeech = lifeLeech + other.lifeLeech,
        manaLeech = manaLeech + other.manaLeech,
        magicFind = magicFind + other.magicFind,
        goldFind = goldFind + other.goldFind,
        crushingBlow = crushingBlow + other.crushingBlow,
        deadlyStrike = deadlyStrike + other.deadlyStrike,
        allSkills = allSkills + other.allSkills,
        lifeRegen = lifeRegen + other.lifeRegen,
        manaRegenPct = manaRegenPct + other.manaRegenPct,
        damageReducePct = damageReducePct + other.damageReducePct,
        beltSlots = maxOf(beltSlots, other.beltSlots)
    )
}

@Serializable
data class GameItem(
    val id: String,
    val baseId: String,
    val name: String,
    val baseName: String = name,
    val category: ItemCategory,
    val rarity: ItemRarity,
    val itemLevel: Int = 1,
    val identified: Boolean = true,
    val ethereal: Boolean = false,
    val sockets: Int = 0,
    val socketedItems: List<GameItem> = emptyList(),
    val runewordId: String? = null,
    val setId: String? = null,
    val uniqueId: String? = null,
    val durability: Int = 40,
    val maxDurability: Int = 40,
    val stats: ItemStats = ItemStats(),
    val goldValue: Int = 25,
    val stackCount: Int = 1,
    val qualityTier: Int = 1,
    val runeNumber: Int = 0,
    val gemType: String = "",
    val upgradeLevel: Int = 0,
    val specialEffectNote: String = ""
) {
    val displayTitle: String
        get() = if (identified) {
            if (upgradeLevel > 0) "$name +$upgradeLevel" else name
        } else {
            "Unidentified $baseName"
        }

    val openSockets: Int
        get() = (sockets - socketedItems.size).coerceAtLeast(0)

    val effectiveStats: ItemStats
        get() {
            var total = stats
            socketedItems.forEach { sock -> total += sock.stats }
            if (ethereal) {
                total = total.copy(
                    minDamage = (total.minDamage * 1.5).toInt(),
                    maxDamage = (total.maxDamage * 1.5).toInt(),
                    defense = (total.defense * 1.5).toInt(),
                    reqStr = (total.reqStr - 10).coerceAtLeast(0),
                    reqDex = (total.reqDex - 10).coerceAtLeast(0)
                )
            }
            if (upgradeLevel > 0) {
                val dmgBoostPct = upgradeLevel * 14
                val defBoostPct = upgradeLevel * 18
                total = total.copy(
                    minDamage = if (category.isWeapon) total.minDamage + upgradeLevel * 2 else total.minDamage,
                    maxDamage = if (category.isWeapon) total.maxDamage + upgradeLevel * 4 else total.maxDamage,
                    enhancedDamagePct = if (category.isWeapon) total.enhancedDamagePct + dmgBoostPct else total.enhancedDamagePct,
                    defense = if (category.isArmorPiece) total.defense + upgradeLevel * 6 else total.defense,
                    enhancedDefensePct = if (category.isArmorPiece) total.enhancedDefensePct + defBoostPct else total.enhancedDefensePct,
                    life = total.life + upgradeLevel * 6,
                    allRes = total.allRes + upgradeLevel * 2,
                    attackRating = if (category.isWeapon) total.attackRating + upgradeLevel * 15 else total.attackRating
                )
            }
            return total
        }
}

// Mercenaries — Hireable Act companions with gear slots and signature auras
@Serializable
enum class MercenaryType(
    val displayName: String,
    val actOrigin: Int,
    val roleLabel: String,
    val signatureAura: String,
    val hireCostBase: Int
) {
    ACT1_ROGUE("Rogue Scout", 1, "Ranged Fire/Cold Bow", "Inner Sight", 450),
    ACT2_GUARD("Desert Guard", 2, "Polearm Lancer", "Holy Freeze", 750),
    ACT3_IRON_WOLF("Iron Wolf", 3, "Lightning/Cold Battlemage", "Static Field", 900),
    ACT5_BARBARIAN("Harrogath Warrior", 5, "Two-Handed Cleave Tank", "Battle Cry", 1100)
}

@Serializable
data class MercenaryState(
    val hired: Boolean = false,
    val alive: Boolean = false,
    val name: String = "Waheed",
    val type: MercenaryType = MercenaryType.ACT2_GUARD,
    val level: Int = 1,
    val xp: Long = 0L,
    val currentHp: Int = 80,
    val maxHp: Int = 80,
    val weapon: GameItem? = null,
    val armor: GameItem? = null,
    val helm: GameItem? = null
)

@Serializable
enum class QuestStatus {
    LOCKED,
    ACTIVE,
    COMPLETED,
    REWARD_CLAIMED
}

@Serializable
data class QuestProgress(
    val questId: String,
    val status: QuestStatus = QuestStatus.LOCKED,
    val currentCount: Int = 0,
    val targetCount: Int = 1
)

// Persistence — Complete serializable hero state stored in AccountSaveStore
@Serializable
data class HeroSave(
    val id: String,
    val name: String,
    val heroClass: HeroClass,
    val hardcore: Boolean = false,
    val alive: Boolean = true,
    val difficulty: Difficulty = Difficulty.NORMAL,
    val highestUnlockedDifficulty: Difficulty = Difficulty.NORMAL,
    val level: Int = 1,
    val xp: Long = 0L,
    val gold: Int = 150,
    val stashGold: Int = 0,
    val arcaneDust: Int = 0,
    val soulShards: Int = 0,
    val upgradePityPct: Int = 0,
    val unspentStatPoints: Int = 0,
    val unspentSkillPoints: Int = 1,
    val baseStr: Int = heroClass.baseStr,
    val baseDex: Int = heroClass.baseDex,
    val baseVit: Int = heroClass.baseVit,
    val baseEne: Int = heroClass.baseEne,
    val currentHp: Double = heroClass.baseLife.toDouble(),
    val currentMana: Double = heroClass.baseMana.toDouble(),
    val currentStamina: Double = heroClass.baseStamina.toDouble(),
    val skillRanks: Map<String, Int> = emptyMap(),
    val hotbarSkillIds: List<String> = emptyList(),
    val activeAuraId: String? = null,
    val activeWeaponSet: Int = 0,
    val equipped: Map<EquipSlot, GameItem> = emptyMap(),
    val swapMainHand: GameItem? = null,
    val swapOffHand: GameItem? = null,
    val inventory: List<GameItem> = emptyList(),
    val belt: List<GameItem?> = List(4) { null },
    val personalStash: List<GameItem> = emptyList(),
    val cubeItems: List<GameItem> = emptyList(),
    val unlockedWaypoints: Set<String> = setOf("act1_town"),
    val currentZoneId: String = "act1_town",
    val quests: Map<String, QuestProgress> = emptyMap(),
    val mercenary: MercenaryState = MercenaryState(),
    val tpScrolls: Int = 3,
    val idScrolls: Int = 3,
    val respecsRemaining: Int = 1,
    val socketRewardsRemaining: Int = 0,
    val killsTotal: Int = 0,
    val bossesKilled: Set<String> = emptySet(),
    val playTimeSec: Long = 0L,
    val createdAtMs: Long = 0L,
    val updatedAtMs: Long = 0L
)

@Serializable
data class AccountSaveStore(
    val schemaVersion: Int = CURRENT_SAVE_SCHEMA_VERSION,
    val characters: List<HeroSave> = emptyList(),
    val sharedStash: List<GameItem> = emptyList(),
    val sharedGold: Int = 0
)
