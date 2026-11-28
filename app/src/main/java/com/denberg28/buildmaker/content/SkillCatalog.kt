package com.denberg28.buildmaker.content

import com.denberg28.buildmaker.model.DamageType
import com.denberg28.buildmaker.model.HeroClass

// Skills — Combat execution archetypes interpreted by GameEngine
enum class SkillKind {
    MELEE_STRIKE,
    MELEE_CLEAVE,
    WHIRLWIND,
    PROJECTILE,
    MULTI_PROJECTILE,
    CHAIN_LIGHTNING,
    NOVA,
    METEOR_AOE,
    BLIZZARD_AOE,
    HAMMER_SPIRAL,
    TELEPORT,
    CORPSE_EXPLOSION,
    SUMMON,
    CURSE,
    WARCRY,
    AURA,
    PASSIVE
}

data class SkillDefinition(
    val id: String,
    val heroClass: HeroClass,
    val treeIndex: Int,
    val treeName: String,
    val name: String,
    val reqLevel: Int,
    val prerequisiteId: String? = null,
    val maxRank: Int = 20,
    val manaCostBase: Double = 0.0,
    val manaCostPerRank: Double = 0.0,
    val cooldownSec: Double = 0.25,
    val kind: SkillKind,
    val damageType: DamageType = DamageType.PHYSICAL,
    val baseMin: Double = 0.0,
    val baseMax: Double = 0.0,
    val perRankMin: Double = 0.0,
    val perRankMax: Double = 0.0,
    val weaponDamagePct: Double = 0.0,
    val rangeTiles: Double = 6.5,
    val aoeRadiusTiles: Double = 1.6,
    val synergySkillId: String? = null,
    val synergyBonusPctPerRank: Double = 10.0,
    val description: String
)

// Skills — Authoritative 5-class x 3-tree skill catalog (45 classic skills)
// Edit baseMin/baseMax, perRank scaling, mana costs, or cooldownSec here to rebalance any class.
object SkillCatalog {

    val allSkills: List<SkillDefinition> = listOf(
        // ==================== AMAZON ====================
        SkillDefinition(
            id = "ama_jab", heroClass = HeroClass.AMAZON, treeIndex = 0, treeName = "Javelin & Spear",
            name = "Jab", reqLevel = 1, manaCostBase = 2.0, manaCostPerRank = 0.25, cooldownSec = 0.22,
            kind = SkillKind.MELEE_STRIKE, damageType = DamageType.PHYSICAL,
            baseMin = 6.0, baseMax = 10.0, perRankMin = 3.0, perRankMax = 5.0, weaponDamagePct = 1.15, rangeTiles = 2.4,
            description = "Rapid triple thrust that shreds nearby targets with spear or javelin."
        ),
        SkillDefinition(
            id = "ama_power_strike", heroClass = HeroClass.AMAZON, treeIndex = 0, treeName = "Javelin & Spear",
            name = "Power Strike", reqLevel = 6, prerequisiteId = "ama_jab", manaCostBase = 5.0, manaCostPerRank = 0.5, cooldownSec = 0.35,
            kind = SkillKind.MELEE_CLEAVE, damageType = DamageType.LIGHTNING,
            baseMin = 12.0, baseMax = 38.0, perRankMin = 4.0, perRankMax = 18.0, weaponDamagePct = 1.1, rangeTiles = 2.6, aoeRadiusTiles = 2.0,
            synergySkillId = "ama_lightning_fury", synergyBonusPctPerRank = 12.0,
            description = "Infuses a thrust with crackling lightning arcing to adjacent enemies."
        ),
        SkillDefinition(
            id = "ama_lightning_fury", heroClass = HeroClass.AMAZON, treeIndex = 0, treeName = "Javelin & Spear",
            name = "Lightning Fury", reqLevel = 18, prerequisiteId = "ama_power_strike", manaCostBase = 11.0, manaCostPerRank = 0.8, cooldownSec = 0.45,
            kind = SkillKind.CHAIN_LIGHTNING, damageType = DamageType.LIGHTNING,
            baseMin = 24.0, baseMax = 72.0, perRankMin = 8.0, perRankMax = 26.0, weaponDamagePct = 1.0, rangeTiles = 8.0, aoeRadiusTiles = 4.2,
            synergySkillId = "ama_power_strike", synergyBonusPctPerRank = 10.0,
            description = "Hurls a charged javelin that splits into lightning bolts on impact."
        ),
        SkillDefinition(
            id = "ama_critical_strike", heroClass = HeroClass.AMAZON, treeIndex = 1, treeName = "Passive & Magic",
            name = "Critical Strike", reqLevel = 1, kind = SkillKind.PASSIVE,
            description = "Passive: Grants +16% (+4%/rank) chance to deal double physical damage."
        ),
        SkillDefinition(
            id = "ama_dodge", heroClass = HeroClass.AMAZON, treeIndex = 1, treeName = "Passive & Magic",
            name = "Dodge", reqLevel = 6, prerequisiteId = "ama_critical_strike", kind = SkillKind.PASSIVE,
            description = "Passive: Grants +12% (+3%/rank, capped 60%) chance to evade incoming attacks."
        ),
        SkillDefinition(
            id = "ama_valkyrie", heroClass = HeroClass.AMAZON, treeIndex = 1, treeName = "Passive & Magic",
            name = "Valkyrie", reqLevel = 24, prerequisiteId = "ama_dodge", manaCostBase = 25.0, manaCostPerRank = 1.5, cooldownSec = 3.0,
            kind = SkillKind.SUMMON, damageType = DamageType.PHYSICAL,
            baseMin = 22.0, baseMax = 36.0, perRankMin = 7.0, perRankMax = 11.0,
            description = "Summons an armored Valkyrie warrior to tank and fight alongside you."
        ),
        SkillDefinition(
            id = "ama_magic_arrow", heroClass = HeroClass.AMAZON, treeIndex = 2, treeName = "Bow & Crossbow",
            name = "Magic Arrow", reqLevel = 1, manaCostBase = 1.5, manaCostPerRank = 0.0, cooldownSec = 0.28,
            kind = SkillKind.PROJECTILE, damageType = DamageType.MAGIC,
            baseMin = 7.0, baseMax = 13.0, perRankMin = 3.0, perRankMax = 5.0, weaponDamagePct = 1.05, rangeTiles = 8.5,
            description = "Fires an enchanted arrow converting part of damage into pure magic."
        ),
        SkillDefinition(
            id = "ama_multishot", heroClass = HeroClass.AMAZON, treeIndex = 2, treeName = "Bow & Crossbow",
            name = "Multiple Shot", reqLevel = 6, prerequisiteId = "ama_magic_arrow", manaCostBase = 6.0, manaCostPerRank = 0.6, cooldownSec = 0.4,
            kind = SkillKind.MULTI_PROJECTILE, damageType = DamageType.PHYSICAL,
            baseMin = 8.0, baseMax = 15.0, perRankMin = 3.0, perRankMax = 6.0, weaponDamagePct = 0.85, rangeTiles = 8.5,
            synergySkillId = "ama_magic_arrow", synergyBonusPctPerRank = 8.0,
            description = "Splits a single shot into a wide fan of lethal arrows."
        ),
        SkillDefinition(
            id = "ama_freezing_arrow", heroClass = HeroClass.AMAZON, treeIndex = 2, treeName = "Bow & Crossbow",
            name = "Freezing Arrow", reqLevel = 18, prerequisiteId = "ama_multishot", manaCostBase = 10.0, manaCostPerRank = 0.7, cooldownSec = 0.45,
            kind = SkillKind.PROJECTILE, damageType = DamageType.COLD,
            baseMin = 28.0, baseMax = 46.0, perRankMin = 11.0, perRankMax = 17.0, weaponDamagePct = 1.0, rangeTiles = 8.5, aoeRadiusTiles = 2.3,
            synergySkillId = "ama_multishot", synergyBonusPctPerRank = 12.0,
            description = "Fires an icy arrow that shatters into a freezing blast chilling enemies."
        ),

        // ==================== NECROMANCER ====================
        SkillDefinition(
            id = "nec_raise_skeleton", heroClass = HeroClass.NECROMANCER, treeIndex = 0, treeName = "Summoning",
            name = "Raise Skeleton", reqLevel = 1, manaCostBase = 10.0, manaCostPerRank = 1.0, cooldownSec = 0.9,
            kind = SkillKind.SUMMON, damageType = DamageType.PHYSICAL,
            baseMin = 8.0, baseMax = 14.0, perRankMin = 4.0, perRankMax = 6.0,
            synergySkillId = "nec_skeleton_mastery", synergyBonusPctPerRank = 14.0,
            description = "Raises skeletal warriors (up to 3 + rank/3) to swarm your foes."
        ),
        SkillDefinition(
            id = "nec_skeleton_mastery", heroClass = HeroClass.NECROMANCER, treeIndex = 0, treeName = "Summoning",
            name = "Skeleton Mastery", reqLevel = 6, prerequisiteId = "nec_raise_skeleton", kind = SkillKind.PASSIVE,
            description = "Passive: Greatly increases HP (+22%/rank) and damage of all summoned minions."
        ),
        SkillDefinition(
            id = "nec_clay_golem", heroClass = HeroClass.NECROMANCER, treeIndex = 0, treeName = "Summoning",
            name = "Clay Golem", reqLevel = 12, prerequisiteId = "nec_skeleton_mastery", manaCostBase = 18.0, manaCostPerRank = 1.5, cooldownSec = 2.0,
            kind = SkillKind.SUMMON, damageType = DamageType.PHYSICAL,
            baseMin = 16.0, baseMax = 28.0, perRankMin = 6.0, perRankMax = 10.0,
            synergySkillId = "nec_skeleton_mastery", synergyBonusPctPerRank = 15.0,
            description = "Animates an earthen golem whose heavy blows slow monsters."
        ),
        SkillDefinition(
            id = "nec_teeth", heroClass = HeroClass.NECROMANCER, treeIndex = 1, treeName = "Poison & Bone",
            name = "Teeth", reqLevel = 1, manaCostBase = 4.0, manaCostPerRank = 0.4, cooldownSec = 0.3,
            kind = SkillKind.MULTI_PROJECTILE, damageType = DamageType.MAGIC,
            baseMin = 7.0, baseMax = 12.0, perRankMin = 3.5, perRankMax = 5.5, rangeTiles = 7.5,
            synergySkillId = "nec_bone_spear", synergyBonusPctPerRank = 12.0,
            description = "Unleashes a spread of razor bone projectiles dealing pure magic damage."
        ),
        SkillDefinition(
            id = "nec_bone_spear", heroClass = HeroClass.NECROMANCER, treeIndex = 1, treeName = "Poison & Bone",
            name = "Bone Spear", reqLevel = 12, prerequisiteId = "nec_teeth", manaCostBase = 8.0, manaCostPerRank = 0.6, cooldownSec = 0.35,
            kind = SkillKind.PROJECTILE, damageType = DamageType.MAGIC,
            baseMin = 24.0, baseMax = 38.0, perRankMin = 10.0, perRankMax = 15.0, rangeTiles = 9.0,
            synergySkillId = "nec_teeth", synergyBonusPctPerRank = 12.0,
            description = "Launches a piercing lance of bone that tears straight through enemy lines."
        ),
        SkillDefinition(
            id = "nec_corpse_explosion", heroClass = HeroClass.NECROMANCER, treeIndex = 1, treeName = "Poison & Bone",
            name = "Corpse Explosion", reqLevel = 18, prerequisiteId = "nec_bone_spear", manaCostBase = 15.0, manaCostPerRank = 1.0, cooldownSec = 0.5,
            kind = SkillKind.CORPSE_EXPLOSION, damageType = DamageType.FIRE,
            baseMin = 36.0, baseMax = 58.0, perRankMin = 12.0, perRankMax = 18.0, rangeTiles = 7.5, aoeRadiusTiles = 3.8,
            description = "Detonates a fallen corpse for massive physical & fire damage equal to monster max HP."
        ),
        SkillDefinition(
            id = "nec_amplify_damage", heroClass = HeroClass.NECROMANCER, treeIndex = 2, treeName = "Curses",
            name = "Amplify Damage", reqLevel = 1, manaCostBase = 5.0, manaCostPerRank = 0.2, cooldownSec = 0.6,
            kind = SkillKind.CURSE, damageType = DamageType.PHYSICAL, rangeTiles = 7.5, aoeRadiusTiles = 3.4,
            description = "Curses enemies in an area, increasing physical damage they take by +75%."
        ),
        SkillDefinition(
            id = "nec_decrepify", heroClass = HeroClass.NECROMANCER, treeIndex = 2, treeName = "Curses",
            name = "Decrepify", reqLevel = 12, prerequisiteId = "nec_amplify_damage", manaCostBase = 9.0, manaCostPerRank = 0.4, cooldownSec = 0.7,
            kind = SkillKind.CURSE, damageType = DamageType.COLD, rangeTiles = 7.5, aoeRadiusTiles = 3.6,
            description = "Slows cursed foes by 45% and weakens their damage output by 40%."
        ),
        SkillDefinition(
            id = "nec_life_tap", heroClass = HeroClass.NECROMANCER, treeIndex = 2, treeName = "Curses",
            name = "Life Tap", reqLevel = 18, prerequisiteId = "nec_decrepify", manaCostBase = 11.0, manaCostPerRank = 0.4, cooldownSec = 0.8,
            kind = SkillKind.CURSE, damageType = DamageType.MAGIC, rangeTiles = 7.5, aoeRadiusTiles = 3.8,
            description = "Curses enemies so melee strikes against them leech 35% of damage dealt as Life."
        ),

        // ==================== BARBARIAN ====================
        SkillDefinition(
            id = "bar_bash", heroClass = HeroClass.BARBARIAN, treeIndex = 0, treeName = "Combat Skills",
            name = "Bash", reqLevel = 1, manaCostBase = 2.0, manaCostPerRank = 0.1, cooldownSec = 0.28,
            kind = SkillKind.MELEE_STRIKE, damageType = DamageType.PHYSICAL,
            baseMin = 10.0, baseMax = 16.0, perRankMin = 4.0, perRankMax = 6.0, weaponDamagePct = 1.35, rangeTiles = 2.3,
            synergySkillId = "bar_whirlwind", synergyBonusPctPerRank = 8.0,
            description = "Crushing blow with knockback and bonus physical weapon damage."
        ),
        SkillDefinition(
            id = "bar_whirlwind", heroClass = HeroClass.BARBARIAN, treeIndex = 0, treeName = "Combat Skills",
            name = "Whirlwind", reqLevel = 18, prerequisiteId = "bar_bash", manaCostBase = 14.0, manaCostPerRank = 0.8, cooldownSec = 0.55,
            kind = SkillKind.WHIRLWIND, damageType = DamageType.PHYSICAL,
            baseMin = 18.0, baseMax = 30.0, perRankMin = 6.0, perRankMax = 10.0, weaponDamagePct = 1.45, rangeTiles = 3.2, aoeRadiusTiles = 2.7,
            synergySkillId = "bar_sword_mastery", synergyBonusPctPerRank = 10.0,
            description = "Spins in a relentless cyclone slashing every surrounding monster."
        ),
        SkillDefinition(
            id = "bar_berserk", heroClass = HeroClass.BARBARIAN, treeIndex = 0, treeName = "Combat Skills",
            name = "Berserk", reqLevel = 24, prerequisiteId = "bar_whirlwind", manaCostBase = 6.0, manaCostPerRank = 0.3, cooldownSec = 0.36,
            kind = SkillKind.MELEE_CLEAVE, damageType = DamageType.MAGIC,
            baseMin = 30.0, baseMax = 52.0, perRankMin = 10.0, perRankMax = 16.0, weaponDamagePct = 2.0, rangeTiles = 2.5, aoeRadiusTiles = 2.0,
            synergySkillId = "bar_battle_orders", synergyBonusPctPerRank = 12.0,
            description = "Reckless fury converting weapon damage into massive unblockable Magic damage."
        ),
        SkillDefinition(
            id = "bar_sword_mastery", heroClass = HeroClass.BARBARIAN, treeIndex = 1, treeName = "Combat Masteries",
            name = "Weapon Mastery", reqLevel = 1, kind = SkillKind.PASSIVE,
            description = "Passive: Increases melee physical damage (+12%/rank) and Attack Rating (+15%/rank)."
        ),
        SkillDefinition(
            id = "bar_iron_skin", heroClass = HeroClass.BARBARIAN, treeIndex = 1, treeName = "Combat Masteries",
            name = "Iron Skin", reqLevel = 6, prerequisiteId = "bar_sword_mastery", kind = SkillKind.PASSIVE,
            description = "Passive: Hardens your hide, granting +25% (+10%/rank) total Defense."
        ),
        SkillDefinition(
            id = "bar_natural_resistance", heroClass = HeroClass.BARBARIAN, treeIndex = 1, treeName = "Combat Masteries",
            name = "Natural Resistance", reqLevel = 18, prerequisiteId = "bar_iron_skin", kind = SkillKind.PASSIVE,
            description = "Passive: Grants +12% (+4%/rank, diminishing) All Elemental Resistances."
        ),
        SkillDefinition(
            id = "bar_howl", heroClass = HeroClass.BARBARIAN, treeIndex = 2, treeName = "Warcries",
            name = "Howl", reqLevel = 1, manaCostBase = 5.0, manaCostPerRank = 0.2, cooldownSec = 1.5,
            kind = SkillKind.WARCRY, damageType = DamageType.PHYSICAL, rangeTiles = 4.5, aoeRadiusTiles = 4.2,
            description = "Terrifying roar knocking nearby enemies back and disrupting attacks."
        ),
        SkillDefinition(
            id = "bar_battle_orders", heroClass = HeroClass.BARBARIAN, treeIndex = 2, treeName = "Warcries",
            name = "Battle Orders", reqLevel = 12, prerequisiteId = "bar_howl", manaCostBase = 10.0, manaCostPerRank = 0.5, cooldownSec = 3.0,
            kind = SkillKind.WARCRY, damageType = DamageType.MAGIC, rangeTiles = 6.0, aoeRadiusTiles = 6.0,
            description = "Boosts maximum Life, Mana, and Stamina by +35% (+4%/rank) for 90 seconds."
        ),
        SkillDefinition(
            id = "bar_war_cry", heroClass = HeroClass.BARBARIAN, treeIndex = 2, treeName = "Warcries",
            name = "War Cry", reqLevel = 24, prerequisiteId = "bar_battle_orders", manaCostBase = 16.0, manaCostPerRank = 0.8, cooldownSec = 0.7,
            kind = SkillKind.NOVA, damageType = DamageType.PHYSICAL,
            baseMin = 24.0, baseMax = 38.0, perRankMin = 9.0, perRankMax = 14.0, rangeTiles = 3.5, aoeRadiusTiles = 3.5,
            synergySkillId = "bar_battle_orders", synergyBonusPctPerRank = 10.0,
            description = "Sonic shockwave damaging and briefly stunning all surrounding monsters."
        ),

        // ==================== SORCERESS ====================
        SkillDefinition(
            id = "sor_fire_bolt", heroClass = HeroClass.SORCERESS, treeIndex = 0, treeName = "Fire Spells",
            name = "Fire Bolt", reqLevel = 1, manaCostBase = 2.5, manaCostPerRank = 0.1, cooldownSec = 0.25,
            kind = SkillKind.PROJECTILE, damageType = DamageType.FIRE,
            baseMin = 9.0, baseMax = 15.0, perRankMin = 4.0, perRankMax = 6.0, rangeTiles = 8.5,
            synergySkillId = "sor_fireball", synergyBonusPctPerRank = 14.0,
            description = "Conjures a searing bolt of flame that flies rapidly toward a target."
        ),
        SkillDefinition(
            id = "sor_fireball", heroClass = HeroClass.SORCERESS, treeIndex = 0, treeName = "Fire Spells",
            name = "Fireball", reqLevel = 12, prerequisiteId = "sor_fire_bolt", manaCostBase = 7.0, manaCostPerRank = 0.5, cooldownSec = 0.32,
            kind = SkillKind.PROJECTILE, damageType = DamageType.FIRE,
            baseMin = 24.0, baseMax = 40.0, perRankMin = 10.0, perRankMax = 16.0, rangeTiles = 8.5, aoeRadiusTiles = 2.4,
            synergySkillId = "sor_fire_bolt", synergyBonusPctPerRank = 14.0,
            description = "Hurls an explosive sphere of fire engulfing clusters of monsters."
        ),
        SkillDefinition(
            id = "sor_meteor", heroClass = HeroClass.SORCERESS, treeIndex = 0, treeName = "Fire Spells",
            name = "Meteor", reqLevel = 24, prerequisiteId = "sor_fireball", manaCostBase = 17.0, manaCostPerRank = 1.0, cooldownSec = 1.1,
            kind = SkillKind.METEOR_AOE, damageType = DamageType.FIRE,
            baseMin = 65.0, baseMax = 105.0, perRankMin = 24.0, perRankMax = 36.0, rangeTiles = 8.5, aoeRadiusTiles = 3.4,
            synergySkillId = "sor_fireball", synergyBonusPctPerRank = 12.0,
            description = "Calls down a blazing meteor leaving scorching fire on impact."
        ),
        SkillDefinition(
            id = "sor_charged_bolt", heroClass = HeroClass.SORCERESS, treeIndex = 1, treeName = "Lightning Spells",
            name = "Charged Bolt", reqLevel = 1, manaCostBase = 3.5, manaCostPerRank = 0.3, cooldownSec = 0.28,
            kind = SkillKind.MULTI_PROJECTILE, damageType = DamageType.LIGHTNING,
            baseMin = 4.0, baseMax = 16.0, perRankMin = 2.0, perRankMax = 7.0, rangeTiles = 7.5,
            synergySkillId = "sor_chain_lightning", synergyBonusPctPerRank = 10.0,
            description = "Releases dancing electrical bolts fanning outward across the battlefield."
        ),
        SkillDefinition(
            id = "sor_teleport", heroClass = HeroClass.SORCERESS, treeIndex = 1, treeName = "Lightning Spells",
            name = "Teleport", reqLevel = 12, prerequisiteId = "sor_charged_bolt", manaCostBase = 16.0, manaCostPerRank = -0.7, cooldownSec = 0.35,
            kind = SkillKind.TELEPORT, damageType = DamageType.LIGHTNING, rangeTiles = 6.5,
            description = "Instantly blinks through space across obstacles and enemy ambushes."
        ),
        SkillDefinition(
            id = "sor_chain_lightning", heroClass = HeroClass.SORCERESS, treeIndex = 1, treeName = "Lightning Spells",
            name = "Chain Lightning", reqLevel = 18, prerequisiteId = "sor_teleport", manaCostBase = 12.0, manaCostPerRank = 0.8, cooldownSec = 0.42,
            kind = SkillKind.CHAIN_LIGHTNING, damageType = DamageType.LIGHTNING,
            baseMin = 12.0, baseMax = 68.0, perRankMin = 5.0, perRankMax = 28.0, rangeTiles = 8.5, aoeRadiusTiles = 4.6,
            synergySkillId = "sor_charged_bolt", synergyBonusPctPerRank = 12.0,
            description = "Arcs lethal lightning through up to 6 monsters in rapid succession."
        ),
        SkillDefinition(
            id = "sor_ice_bolt", heroClass = HeroClass.SORCERESS, treeIndex = 2, treeName = "Cold Spells",
            name = "Ice Bolt", reqLevel = 1, manaCostBase = 3.0, manaCostPerRank = 0.15, cooldownSec = 0.26,
            kind = SkillKind.PROJECTILE, damageType = DamageType.COLD,
            baseMin = 8.0, baseMax = 14.0, perRankMin = 3.5, perRankMax = 5.5, rangeTiles = 8.5,
            synergySkillId = "sor_blizzard", synergyBonusPctPerRank = 14.0,
            description = "Shoots a shard of glacial ice that chills and slows hit monsters."
        ),
        SkillDefinition(
            id = "sor_frost_nova", heroClass = HeroClass.SORCERESS, treeIndex = 2, treeName = "Cold Spells",
            name = "Frost Nova", reqLevel = 6, prerequisiteId = "sor_ice_bolt", manaCostBase = 9.0, manaCostPerRank = 0.7, cooldownSec = 0.45,
            kind = SkillKind.NOVA, damageType = DamageType.COLD,
            baseMin = 16.0, baseMax = 26.0, perRankMin = 7.0, perRankMax = 11.0, rangeTiles = 3.8, aoeRadiusTiles = 3.8,
            synergySkillId = "sor_blizzard", synergyBonusPctPerRank = 10.0,
            description = "Expands a freezing ring around you, chilling every nearby enemy."
        ),
        SkillDefinition(
            id = "sor_blizzard", heroClass = HeroClass.SORCERESS, treeIndex = 2, treeName = "Cold Spells",
            name = "Blizzard", reqLevel = 24, prerequisiteId = "sor_frost_nova", manaCostBase = 20.0, manaCostPerRank = 1.0, cooldownSec = 1.2,
            kind = SkillKind.BLIZZARD_AOE, damageType = DamageType.COLD,
            baseMin = 52.0, baseMax = 84.0, perRankMin = 20.0, perRankMax = 30.0, rangeTiles = 8.5, aoeRadiusTiles = 3.6,
            synergySkillId = "sor_ice_bolt", synergyBonusPctPerRank = 12.0,
            description = "Summons a relentless storm of falling ice shards shredding and chilling foes."
        ),

        // ==================== PALADIN ====================
        SkillDefinition(
            id = "pal_smite", heroClass = HeroClass.PALADIN, treeIndex = 0, treeName = "Combat Skills",
            name = "Smite", reqLevel = 1, manaCostBase = 2.0, manaCostPerRank = 0.0, cooldownSec = 0.28,
            kind = SkillKind.MELEE_STRIKE, damageType = DamageType.PHYSICAL,
            baseMin = 10.0, baseMax = 16.0, perRankMin = 4.0, perRankMax = 6.0, weaponDamagePct = 1.2, rangeTiles = 2.2,
            description = "Unblockable shield bash that never misses and stuns enemies briefly."
        ),
        SkillDefinition(
            id = "pal_zeal", heroClass = HeroClass.PALADIN, treeIndex = 0, treeName = "Combat Skills",
            name = "Zeal", reqLevel = 12, prerequisiteId = "pal_smite", manaCostBase = 3.0, manaCostPerRank = 0.0, cooldownSec = 0.32,
            kind = SkillKind.MELEE_CLEAVE, damageType = DamageType.PHYSICAL,
            baseMin = 14.0, baseMax = 24.0, perRankMin = 5.0, perRankMax = 9.0, weaponDamagePct = 1.65, rangeTiles = 2.5, aoeRadiusTiles = 2.3,
            synergySkillId = "pal_might", synergyBonusPctPerRank = 10.0,
            description = "Furious flurry of swift weapon strikes hitting surrounding foes."
        ),
        SkillDefinition(
            id = "pal_blessed_hammer", heroClass = HeroClass.PALADIN, treeIndex = 0, treeName = "Combat Skills",
            name = "Blessed Hammer", reqLevel = 18, prerequisiteId = "pal_zeal", manaCostBase = 11.0, manaCostPerRank = 0.5, cooldownSec = 0.36,
            kind = SkillKind.HAMMER_SPIRAL, damageType = DamageType.MAGIC,
            baseMin = 34.0, baseMax = 50.0, perRankMin = 14.0, perRankMax = 20.0, rangeTiles = 5.5, aoeRadiusTiles = 4.0,
            synergySkillId = "pal_might", synergyBonusPctPerRank = 14.0,
            description = "Conjures spiraling holy hammers dealing high Magic damage to all foes."
        ),
        SkillDefinition(
            id = "pal_might", heroClass = HeroClass.PALADIN, treeIndex = 1, treeName = "Offensive Auras",
            name = "Might", reqLevel = 1, kind = SkillKind.AURA,
            description = "Aura: Increases physical weapon damage of you and allies by +40% (+10%/rank)."
        ),
        SkillDefinition(
            id = "pal_fanaticism", heroClass = HeroClass.PALADIN, treeIndex = 1, treeName = "Offensive Auras",
            name = "Fanaticism", reqLevel = 18, prerequisiteId = "pal_might", kind = SkillKind.AURA,
            description = "Aura: Boosts attack speed (+25% IAS) and physical damage (+60% + 12%/rank)."
        ),
        SkillDefinition(
            id = "pal_conviction", heroClass = HeroClass.PALADIN, treeIndex = 1, treeName = "Offensive Auras",
            name = "Conviction", reqLevel = 24, prerequisiteId = "pal_fanaticism", kind = SkillKind.AURA,
            description = "Aura: Shatters nearby enemy resistances by -35% (-3%/rank) and lowers Defense."
        ),
        SkillDefinition(
            id = "pal_prayer", heroClass = HeroClass.PALADIN, treeIndex = 2, treeName = "Defensive Auras",
            name = "Prayer", reqLevel = 1, kind = SkillKind.AURA,
            description = "Aura: Continuously regenerates +4 (+2/rank) Life per second."
        ),
        SkillDefinition(
            id = "pal_defiance", heroClass = HeroClass.PALADIN, treeIndex = 2, treeName = "Defensive Auras",
            name = "Defiance", reqLevel = 6, prerequisiteId = "pal_prayer", kind = SkillKind.AURA,
            description = "Aura: Raises total Defense of you and your mercenary by +65% (+15%/rank)."
        ),
        SkillDefinition(
            id = "pal_salvation", heroClass = HeroClass.PALADIN, treeIndex = 2, treeName = "Defensive Auras",
            name = "Salvation", reqLevel = 24, prerequisiteId = "pal_defiance", kind = SkillKind.AURA,
            description = "Aura: Grants +45% (+4%/rank) Fire, Cold, and Lightning Resistance."
        )
    )

    private val byId: Map<String, SkillDefinition> = allSkills.associateBy { it.id }

    fun get(id: String): SkillDefinition? = byId[id]

    fun forClass(heroClass: HeroClass): List<SkillDefinition> =
        allSkills.filter { it.heroClass == heroClass }

    fun treesForClass(heroClass: HeroClass): List<Pair<String, List<SkillDefinition>>> =
        forClass(heroClass)
            .groupBy { it.treeIndex }
            .toSortedMap()
            .values
            .map { treeSkills -> treeSkills.first().treeName to treeSkills }

    fun starterSkillId(heroClass: HeroClass): String = when (heroClass) {
        HeroClass.AMAZON -> "ama_jab"
        HeroClass.NECROMANCER -> "nec_teeth"
        HeroClass.BARBARIAN -> "bar_bash"
        HeroClass.SORCERESS -> "sor_fire_bolt"
        HeroClass.PALADIN -> "pal_smite"
    }

    fun secondaryStarterSkillId(heroClass: HeroClass): String = when (heroClass) {
        HeroClass.AMAZON -> "ama_magic_arrow"
        HeroClass.NECROMANCER -> "nec_raise_skeleton"
        HeroClass.BARBARIAN -> "bar_howl"
        HeroClass.SORCERESS -> "sor_ice_bolt"
        HeroClass.PALADIN -> "pal_might"
    }
}
