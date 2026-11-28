package com.denberg28.buildmaker.domain

import com.denberg28.buildmaker.content.ItemCatalog
import com.denberg28.buildmaker.content.SkillCatalog
import com.denberg28.buildmaker.content.SkillDefinition
import com.denberg28.buildmaker.model.Difficulty
import com.denberg28.buildmaker.model.EquipSlot
import com.denberg28.buildmaker.model.GameItem
import com.denberg28.buildmaker.model.HeroClass
import com.denberg28.buildmaker.model.HeroSave
import com.denberg28.buildmaker.model.ItemCategory
import com.denberg28.buildmaker.model.ItemStats
import kotlin.math.pow
import kotlin.math.roundToInt

// Stats — Computed runtime stats derived from HeroSave + active buffs
data class DerivedHeroStats(
    val strength: Int,
    val dexterity: Int,
    val vitality: Int,
    val energy: Int,
    val maxLife: Double,
    val maxMana: Double,
    val maxStamina: Double,
    val weaponMinDamage: Double,
    val weaponMaxDamage: Double,
    val elementalMinBonus: Double,
    val elementalMaxBonus: Double,
    val attackRating: Int,
    val defense: Int,
    val blockChancePct: Int,
    val fireRes: Int,
    val coldRes: Int,
    val lightningRes: Int,
    val poisonRes: Int,
    val ias: Int,
    val fcr: Int,
    val fhr: Int,
    val frw: Int,
    val lifeLeechPct: Int,
    val manaLeechPct: Int,
    val magicFindPct: Int,
    val goldFindPct: Int,
    val crushingBlowPct: Int,
    val deadlyStrikePct: Int,
    val dodgeChancePct: Int,
    val allSkillsBonus: Int,
    val lifeRegenPerSec: Double,
    val manaRegenPerSec: Double,
    val damageReducePct: Int,
    val moveSpeedTilesPerSec: Double,
    val beltCapacity: Int,
    val activeSetSummary: Map<String, Int>,
    val grantsTeleportFromGear: Boolean
)

data class ActiveHeroBuffs(
    val battleOrdersMultiplier: Double = 1.0,
    val shrineCombatArBonus: Int = 0,
    val shrineArmorPct: Int = 0,
    val shrineResistBonus: Int = 0,
    val shrineXpMultiplier: Double = 1.0,
    val shrineSkillBonus: Int = 0,
    val shrineManaRegenMultiplier: Double = 1.0
)

// Stats — Authoritative Diablo II character sheet, XP curve, resistance, and hit-chance calculator
// Edit XP_CURVE_SCALE or resistance caps here to tune overall pacing and endgame balance.
object StatCalculator {

    const val MAX_LEVEL = 99
    const val BASE_RES_CAP = 75
    const val MIN_RES_FLOOR = -100
    const val MAX_BLOCK_PCT = 75
    const val MAX_DR_PCT = 50
    const val BASE_MOVE_SPEED = 4.6

    fun xpRequiredForLevel(level: Int): Long {
        val clamped = level.coerceIn(1, MAX_LEVEL)
        if (clamped <= 1) return 0L
        // Smooth classic ARPG progression curve: fast Act I-V leveling, steep endgame climb
        return (120.0 * (clamped - 1).toDouble().pow(2.45)).toLong()
    }

    fun xpToNextLevel(level: Int): Long {
        if (level >= MAX_LEVEL) return 0L
        return (xpRequiredForLevel(level + 1) - xpRequiredForLevel(level)).coerceAtLeast(100L)
    }

    fun compute(hero: HeroSave, buffs: ActiveHeroBuffs = ActiveHeroBuffs()): DerivedHeroStats {
        val cls = hero.heroClass
        val equippedList = hero.equipped.values.toList()
        val activeCharms = hero.inventory.filter { it.category.isCharm && it.identified && hero.level >= it.effectiveStats.reqLevel }

        var gearStats = ItemStats()
        equippedList.forEach { item ->
            if (item.identified && item.durability > 0) {
                gearStats += item.effectiveStats
            }
        }
        activeCharms.forEach { charm ->
            gearStats += charm.effectiveStats
        }

        // Compute multi-piece Set Bonuses
        val setCounts = mutableMapOf<String, Int>()
        equippedList.forEach { item ->
            val setId = item.setId
            if (setId != null && item.identified) {
                setCounts[setId] = (setCounts[setId] ?: 0) + 1
            }
        }
        setCounts.forEach { (setId, count) ->
            val def = ItemCatalog.setDefinitions[setId] ?: return@forEach
            if (count >= 2) gearStats += def.twoPieceBonus
            if (count >= 3) gearStats += def.threePieceBonus
            if (count >= def.fullCount) gearStats += def.fullSetBonus
        }

        val allSkills = gearStats.allSkills + buffs.shrineSkillBonus
        val totalStr = (hero.baseStr + gearStats.strength).coerceAtLeast(1)
        val totalDex = (hero.baseDex + gearStats.dexterity).coerceAtLeast(1)
        val totalVit = (hero.baseVit + gearStats.vitality).coerceAtLeast(1)
        val totalEne = (hero.baseEne + gearStats.energy).coerceAtLeast(1)

        val vitAboveBase = (totalVit - cls.baseVit).coerceAtLeast(0)
        val eneAboveBase = (totalEne - cls.baseEne).coerceAtLeast(0)

        val rawLife = cls.baseLife + (hero.level - 1) * cls.lifePerLevel + vitAboveBase * cls.lifePerVit + gearStats.life
        val rawMana = cls.baseMana + (hero.level - 1) * cls.manaPerLevel + eneAboveBase * cls.manaPerEne + gearStats.mana
        val rawStamina = cls.baseStamina + (hero.level - 1) * 1.5 + vitAboveBase * 1.0

        val maxLife = (rawLife * (1.0 + gearStats.maxLifePct / 100.0) * buffs.battleOrdersMultiplier).coerceAtLeast(25.0)
        val maxMana = (rawMana * (1.0 + gearStats.maxManaPct / 100.0) * buffs.battleOrdersMultiplier).coerceAtLeast(10.0)
        val maxStamina = (rawStamina * buffs.battleOrdersMultiplier).coerceAtLeast(40.0)

        // Passive skills & active aura bonuses
        val critRank = effectiveSkillRank(hero, "ama_critical_strike", allSkills)
        val dodgeRank = effectiveSkillRank(hero, "ama_dodge", allSkills)
        val masteryRank = effectiveSkillRank(hero, "bar_sword_mastery", allSkills)
        val ironSkinRank = effectiveSkillRank(hero, "bar_iron_skin", allSkills)
        val natResRank = effectiveSkillRank(hero, "bar_natural_resistance", allSkills)

        val activeAura = hero.activeAuraId
        val mightRank = if (activeAura == "pal_might") effectiveSkillRank(hero, "pal_might", allSkills) else 0
        val fanatRank = if (activeAura == "pal_fanaticism") effectiveSkillRank(hero, "pal_fanaticism", allSkills) else 0
        val prayerRank = if (activeAura == "pal_prayer") effectiveSkillRank(hero, "pal_prayer", allSkills) else 0
        val defianceRank = if (activeAura == "pal_defiance") effectiveSkillRank(hero, "pal_defiance", allSkills) else 0
        val salvationRank = if (activeAura == "pal_salvation") effectiveSkillRank(hero, "pal_salvation", allSkills) else 0

        val weapon = hero.equipped[EquipSlot.MAIN_HAND]
        val baseWepMin = (weapon?.effectiveStats?.minDamage ?: 3) + gearStats.minDamage - (weapon?.effectiveStats?.minDamage ?: 0)
        val baseWepMax = (weapon?.effectiveStats?.maxDamage ?: 6) + gearStats.maxDamage - (weapon?.effectiveStats?.maxDamage ?: 0)

        val statDmgMult = if (weapon?.category == ItemCategory.WEAPON_BOW || weapon?.category == ItemCategory.WEAPON_JAVELIN) {
            totalDex / 100.0
        } else {
            totalStr / 100.0
        }
        val auraEdPct = (if (mightRank > 0) 40 + mightRank * 10 else 0) + (if (fanatRank > 0) 60 + fanatRank * 12 else 0)
        val masteryEdPct = masteryRank * 12
        val totalEdMult = 1.0 + (gearStats.enhancedDamagePct + auraEdPct + masteryEdPct) / 100.0 + statDmgMult

        val weaponMin = (baseWepMin.coerceAtLeast(2) * totalEdMult).coerceAtLeast(2.0)
        val weaponMax = (baseWepMax.coerceAtLeast(baseWepMin + 2) * totalEdMult).coerceAtLeast(weaponMin + 1.0)

        val elemMin = (gearStats.fireDamageMin + gearStats.coldDamageMin + gearStats.lightningDamageMin + gearStats.poisonDamage * 0.4)
        val elemMax = (gearStats.fireDamageMax + gearStats.coldDamageMax + gearStats.lightningDamageMax + gearStats.poisonDamage * 0.8)

        val attackRating = ((totalDex * 5 + hero.level * 12 + gearStats.attackRating + buffs.shrineCombatArBonus) *
            (1.0 + masteryRank * 0.15)).roundToInt()

        val rawDef = (totalDex / 4) + gearStats.defense
        val defMult = 1.0 + (gearStats.enhancedDefensePct + ironSkinRank * 10 + (if (ironSkinRank > 0) 15 else 0) +
            (if (defianceRank > 0) 50 + defianceRank * 15 else 0) + buffs.shrineArmorPct) / 100.0
        val defense = (rawDef * defMult).roundToInt().coerceAtLeast(5)

        val shield = hero.equipped[EquipSlot.OFF_HAND]
        val blockChance = if (shield != null && shield.category == ItemCategory.SHIELD && shield.identified) {
            val baseBlock = shield.effectiveStats.blockChance + (gearStats.blockChance - shield.effectiveStats.blockChance)
            ((baseBlock * (totalDex - 15).coerceAtLeast(5)) / (hero.level * 2 + 25).coerceAtLeast(15)).coerceIn(5, MAX_BLOCK_PCT)
        } else {
            0
        }

        val natResBonus = if (natResRank > 0) (12 + natResRank * 4).coerceAtMost(62) else 0
        val salvBonus = if (salvationRank > 0) (45 + salvationRank * 4).coerceAtMost(90) else 0
        val diffPen = hero.difficulty.resistancePenalty

        val fireRes = (gearStats.allRes + gearStats.fireRes + natResBonus + salvBonus + buffs.shrineResistBonus + diffPen).coerceIn(MIN_RES_FLOOR, BASE_RES_CAP)
        val coldRes = (gearStats.allRes + gearStats.coldRes + natResBonus + salvBonus + buffs.shrineResistBonus + diffPen).coerceIn(MIN_RES_FLOOR, BASE_RES_CAP)
        val lightRes = (gearStats.allRes + gearStats.lightningRes + natResBonus + salvBonus + buffs.shrineResistBonus + diffPen).coerceIn(MIN_RES_FLOOR, BASE_RES_CAP)
        val poisonRes = (gearStats.allRes + gearStats.poisonRes + natResBonus + buffs.shrineResistBonus + diffPen).coerceIn(MIN_RES_FLOOR, BASE_RES_CAP)

        val ias = gearStats.ias + (if (fanatRank > 0) 25 else 0)
        val critChance = (gearStats.deadlyStrike + (if (critRank > 0) 16 + critRank * 4 else 0)).coerceAtMost(90)
        val dodgeChance = (if (dodgeRank > 0) 12 + dodgeRank * 3 else 0).coerceAtMost(60)
        val lifeRegen = 0.6 + gearStats.lifeRegen * 0.4 + (if (prayerRank > 0) 4.0 + prayerRank * 2.0 else 0.0)
        val manaRegen = (maxMana / 60.0 + 1.4) * (1.0 + gearStats.manaRegenPct / 100.0) * buffs.shrineManaRegenMultiplier
        val moveSpeed = BASE_MOVE_SPEED * (1.0 + (gearStats.frw.coerceAtMost(120) / 140.0))

        val beltItem = hero.equipped[EquipSlot.BELT]
        val beltSlots = (beltItem?.effectiveStats?.beltSlots ?: 4).coerceIn(4, 16)
        val grantsTeleport = equippedList.any { it.runewordId == "rw_enigma" }

        return DerivedHeroStats(
            strength = totalStr,
            dexterity = totalDex,
            vitality = totalVit,
            energy = totalEne,
            maxLife = maxLife,
            maxMana = maxMana,
            maxStamina = maxStamina,
            weaponMinDamage = weaponMin,
            weaponMaxDamage = weaponMax,
            elementalMinBonus = elemMin,
            elementalMaxBonus = elemMax,
            attackRating = attackRating,
            defense = defense,
            blockChancePct = blockChance,
            fireRes = fireRes,
            coldRes = coldRes,
            lightningRes = lightRes,
            poisonRes = poisonRes,
            ias = ias,
            fcr = gearStats.fcr,
            fhr = gearStats.fhr,
            frw = gearStats.frw,
            lifeLeechPct = gearStats.lifeLeech.coerceAtMost(45),
            manaLeechPct = gearStats.manaLeech.coerceAtMost(45),
            magicFindPct = gearStats.magicFind,
            goldFindPct = gearStats.goldFind,
            crushingBlowPct = gearStats.crushingBlow.coerceAtMost(95),
            deadlyStrikePct = critChance,
            dodgeChancePct = dodgeChance,
            allSkillsBonus = allSkills,
            lifeRegenPerSec = lifeRegen,
            manaRegenPerSec = manaRegen,
            damageReducePct = gearStats.damageReducePct.coerceAtMost(MAX_DR_PCT),
            moveSpeedTilesPerSec = moveSpeed,
            beltCapacity = beltSlots,
            activeSetSummary = setCounts,
            grantsTeleportFromGear = grantsTeleport
        )
    }

    fun effectiveSkillRank(hero: HeroSave, skillId: String, allSkillsBonus: Int): Int {
        val baseRank = hero.skillRanks[skillId] ?: 0
        if (baseRank <= 0) {
            if (skillId == "sor_teleport" && hero.equipped.values.any { it.runewordId == "rw_enigma" }) {
                return 1 + allSkillsBonus
            }
            return 0
        }
        return baseRank + allSkillsBonus
    }

    // Authentic Diablo II Chance-to-Hit formula clamped between 5% and 95%
    fun chanceToHitPct(attackerLevel: Int, attackRating: Int, defenderLevel: Int, defenderDefense: Int): Int {
        val ar = attackRating.coerceAtLeast(1).toDouble()
        val dr = defenderDefense.coerceAtLeast(1).toDouble()
        val alvl = attackerLevel.coerceAtLeast(1).toDouble()
        val dlvl = defenderLevel.coerceAtLeast(1).toDouble()
        val raw = 100.0 * (ar / (ar + dr)) * (2.0 * alvl / (alvl + dlvl))
        return raw.roundToInt().coerceIn(5, 95)
    }

    fun computeSkillDamageRange(
        hero: HeroSave,
        derived: DerivedHeroStats,
        skill: SkillDefinition
    ): Pair<Double, Double> {
        val rank = effectiveSkillRank(hero, skill.id, derived.allSkillsBonus).coerceAtLeast(1)
        val synergyRank = skill.synergySkillId?.let { hero.skillRanks[it] ?: 0 } ?: 0
        val synergyMult = 1.0 + (synergyRank * skill.synergyBonusPctPerRank / 100.0)

        val spellMin = (skill.baseMin + (rank - 1) * skill.perRankMin) * synergyMult
        val spellMax = (skill.baseMax + (rank - 1) * skill.perRankMax) * synergyMult

        val wepMin = if (skill.weaponDamagePct > 0.0) {
            (derived.weaponMinDamage + derived.elementalMinBonus) * skill.weaponDamagePct
        } else 0.0
        val wepMax = if (skill.weaponDamagePct > 0.0) {
            (derived.weaponMaxDamage + derived.elementalMaxBonus) * skill.weaponDamagePct
        } else 0.0

        val totalMin = (spellMin + wepMin).coerceAtLeast(1.0)
        val totalMax = (spellMax + wepMax).coerceAtLeast(totalMin + 1.0)
        return totalMin to totalMax
    }

    fun skillManaCost(skill: SkillDefinition, effectiveRank: Int): Double {
        val rank = effectiveRank.coerceAtLeast(1)
        return (skill.manaCostBase + (rank - 1) * skill.manaCostPerRank).coerceAtLeast(0.0)
    }

    fun canEquip(hero: HeroSave, derived: DerivedHeroStats, item: GameItem): String? {
        if (!item.identified) return "Identify this item first (use Scroll of Identify or Deckard Cain)."
        if (!item.category.isEquippable) return "${item.category.displayName} cannot be equipped."
        val req = item.effectiveStats
        if (hero.level < req.reqLevel) return "Requires Hero Level ${req.reqLevel}."
        if (derived.strength < req.reqStr) return "Requires ${req.reqStr} Strength (you have ${derived.strength})."
        if (derived.dexterity < req.reqDex) return "Requires ${req.reqDex} Dexterity (you have ${derived.dexterity})."
        return null
    }

    fun canUnlockSkill(hero: HeroSave, skill: SkillDefinition): String? {
        if (skill.heroClass != hero.heroClass) return "Skill belongs to ${skill.heroClass.displayName}."
        if (hero.unspentSkillPoints <= 0) return "No unspent Skill Points."
        if (hero.level < skill.reqLevel) return "Requires Level ${skill.reqLevel}."
        val current = hero.skillRanks[skill.id] ?: 0
        if (current >= skill.maxRank) return "Skill is already at maximum rank (${skill.maxRank})."
        val prereq = skill.prerequisiteId
        if (prereq != null && (hero.skillRanks[prereq] ?: 0) <= 0) {
            val prereqName = SkillCatalog.get(prereq)?.name ?: prereq
            return "Requires at least 1 point in $prereqName."
        }
        return null
    }

    fun applyXpAndLevelUps(hero: HeroSave, gainedXp: Long): Pair<HeroSave, Int> {
        if (hero.level >= MAX_LEVEL || gainedXp <= 0L) return hero to 0
        var updated = hero.copy(xp = hero.xp + gainedXp)
        var levelsGained = 0
        while (updated.level < MAX_LEVEL && updated.xp >= xpRequiredForLevel(updated.level + 1)) {
            val nextLvl = updated.level + 1
            updated = updated.copy(
                level = nextLvl,
                unspentStatPoints = updated.unspentStatPoints + 5,
                unspentSkillPoints = updated.unspentSkillPoints + 1
            )
            levelsGained++
        }
        if (levelsGained > 0) {
            val stats = compute(updated)
            updated = updated.copy(
                currentHp = stats.maxLife,
                currentMana = stats.maxMana,
                currentStamina = stats.maxStamina
            )
        }
        return updated to levelsGained
    }
}
