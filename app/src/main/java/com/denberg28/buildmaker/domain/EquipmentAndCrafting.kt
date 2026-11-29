package com.denberg28.buildmaker.domain

import com.denberg28.buildmaker.model.EquipSlot
import com.denberg28.buildmaker.model.GameItem
import com.denberg28.buildmaker.model.HeroClass
import com.denberg28.buildmaker.model.HeroSave
import com.denberg28.buildmaker.model.ItemCategory
import com.denberg28.buildmaker.model.ItemRarity
import kotlin.random.Random

// Gear — Result models for Auto-Equip Best, Loot Recycle/Salvage, and Random-Chance Forge Upgrades
data class AutoEquipResult(
    val updatedHero: HeroSave,
    val equippedCount: Int,
    val summary: String
)

data class SalvageResult(
    val updatedHero: HeroSave,
    val recycledCount: Int,
    val dustGained: Int,
    val shardsGained: Int,
    val summary: String
)

data class ForgeUpgradePlan(
    val dustCost: Int,
    val shardCost: Int,
    val goldCost: Int,
    val baseChancePct: Int,
    val totalChancePct: Int,
    val maxReached: Boolean
)

data class ForgeUpgradeResult(
    val updatedHero: HeroSave,
    val succeeded: Boolean,
    val rolledPct: Int,
    val neededPct: Int,
    val summary: String
)

// Gear — Authoritative class-aware Auto-Equip Best, Loot Salvage/Recycle, and Random-Chance Crafting Upgrade engine
// Edit MAX_UPGRADE_LEVEL, UPGRADE_BASE_CHANCES, or PITY_BONUS_PER_FAIL_PCT here to tune crafting progression.
object EquipmentAndCrafting {

    const val MAX_UPGRADE_LEVEL = 10
    const val PITY_BONUS_PER_FAIL_PCT = 8

    private val UPGRADE_BASE_CHANCES = intArrayOf(90, 80, 70, 60, 50, 40, 32, 25, 18, 12)

    fun scoreItemForClass(item: GameItem, heroClass: HeroClass): Double {
        if (!item.identified || !item.category.isEquippable) return -1.0
        val s = item.effectiveStats
        val isCaster = heroClass == HeroClass.SORCERESS || heroClass == HeroClass.NECROMANCER
        val avgPhys = ((s.minDamage + s.maxDamage) / 2.0) * (1.0 + s.enhancedDamagePct / 100.0)
        val avgElem = (s.fireDamageMin + s.fireDamageMax + s.coldDamageMin + s.coldDamageMax +
            s.lightningDamageMin + s.lightningDamageMax) / 2.0 + s.poisonDamage * 0.6
        val defScore = s.defense * (1.0 + s.enhancedDefensePct / 100.0) * 0.25

        var score = 0.0
        score += if (isCaster) avgPhys * 0.35 + avgElem * 0.4 else avgPhys * 3.0 + avgElem * 1.4
        score += defScore
        score += s.allSkills * (if (isCaster) 120.0 else 75.0)
        score += s.fcr * (if (isCaster) 3.2 else 0.5)
        score += s.ias * (if (isCaster) 0.4 else 2.8)
        score += (s.allRes * 4 + s.fireRes + s.coldRes + s.lightningRes + s.poisonRes) * 1.1
        score += s.life * 0.9 + s.mana * (if (isCaster) 0.7 else 0.2)
        score += s.maxLifePct * 4.0 + s.maxManaPct * (if (isCaster) 2.5 else 0.6)
        score += (s.strength + s.dexterity + s.vitality + s.energy) * 1.4
        score += s.attackRating * (if (isCaster) 0.05 else 0.25)
        score += s.blockChance * 1.2 + s.damageReducePct * 4.5
        score += s.lifeLeech * (if (isCaster) 0.5 else 5.0) + s.manaLeech * (if (isCaster) 0.5 else 3.0)
        score += s.crushingBlow * 3.5 + s.deadlyStrike * 2.8
        score += s.frw * 1.3 + s.fhr * 1.0 + s.magicFind * 0.9 + s.beltSlots * 3.0
        if (item.runewordId != null) score += 90.0
        if (item.rarity == ItemRarity.UNIQUE) score += 35.0
        if (item.rarity == ItemRarity.SET) score += 25.0
        return score
    }

    fun isUpgradeOverEquipped(hero: HeroSave, candidate: GameItem): Boolean {
        if (!candidate.identified || !candidate.category.isEquippable) return false
        val derived = StatCalculator.compute(hero)
        if (StatCalculator.canEquip(hero, derived, candidate) != null) return false
        val candScore = scoreItemForClass(candidate, hero.heroClass)
        if (candidate.category == ItemCategory.RING) {
            val left = hero.equipped[EquipSlot.RING_LEFT]?.let { scoreItemForClass(it, hero.heroClass) } ?: -1.0
            val right = hero.equipped[EquipSlot.RING_RIGHT]?.let { scoreItemForClass(it, hero.heroClass) } ?: -1.0
            return candScore > minOf(left, right) + 1.0
        }
        val slot = candidate.category.targetSlot ?: return false
        val curScore = hero.equipped[slot]?.let { scoreItemForClass(it, hero.heroClass) } ?: -1.0
        return candScore > curScore + 1.0
    }

    fun autoEquipBest(hero: HeroSave): AutoEquipResult {
        var currentHero = hero
        var swapped = 0
        // Multiple passes let newly equipped +STR/+DEX items unlock higher gear
        for (pass in 0 until 2) {
            var changedInPass = false
            val derived = StatCalculator.compute(currentHero)
            val inv = currentHero.inventory.toMutableList()
            val eq = currentHero.equipped.toMutableMap()

            val equippable = inv.filter { it.identified && it.category.isEquippable }
                .sortedByDescending { scoreItemForClass(it, currentHero.heroClass) }

            for (item in equippable) {
                if (item !in inv) continue
                if (StatCalculator.canEquip(currentHero, derived, item) != null) continue
                val targetSlot = if (item.category == ItemCategory.RING) {
                    val leftScore = eq[EquipSlot.RING_LEFT]?.let { scoreItemForClass(it, currentHero.heroClass) } ?: -1.0
                    val rightScore = eq[EquipSlot.RING_RIGHT]?.let { scoreItemForClass(it, currentHero.heroClass) } ?: -1.0
                    if (leftScore <= rightScore) EquipSlot.RING_LEFT else EquipSlot.RING_RIGHT
                } else {
                    item.category.targetSlot ?: continue
                }

                val currentScore = eq[targetSlot]?.let { scoreItemForClass(it, currentHero.heroClass) } ?: -1.0
                val candScore = scoreItemForClass(item, currentHero.heroClass)
                if (candScore > currentScore + 1.0) {
                    inv.remove(item)
                    val prev = eq.put(targetSlot, item)
                    if (prev != null) inv.add(prev)
                    swapped++
                    changedInPass = true
                }
            }

            // Keep belt capacity synced if a better belt was auto-equipped
            val beltCap = (eq[EquipSlot.BELT]?.effectiveStats?.beltSlots ?: 4).coerceIn(4, 16)
            val resizedBelt = List(beltCap) { idx -> currentHero.belt.getOrNull(idx) }
            currentHero = currentHero.copy(equipped = eq, inventory = inv, belt = resizedBelt)
            if (!changedInPass) break
        }

        val msg = if (swapped > 0) "Auto-equipped $swapped best upgrade(s)!" else "Best available gear is already equipped."
        return AutoEquipResult(currentHero, swapped, msg)
    }

    // Recycle / Salvage unwanted loot into Arcane Dust & Soul Shards for Forge Upgrades
    fun isSalvageable(item: GameItem): Boolean =
        item.category.isEquippable || item.category.isCharm

    fun isJunkItem(item: GameItem): Boolean {
        if (!item.category.isEquippable) return false
        if (item.runewordId != null || item.sockets >= 2) return false
        return item.rarity == ItemRarity.NORMAL || item.rarity == ItemRarity.SUPERIOR || item.rarity == ItemRarity.MAGIC
    }

    fun salvageYield(item: GameItem): Pair<Int, Int> {
        val baseDust = when (item.rarity) {
            ItemRarity.NORMAL -> 3
            ItemRarity.SUPERIOR -> 4
            ItemRarity.MAGIC -> 6
            ItemRarity.RARE -> 12
            ItemRarity.SET -> 20
            ItemRarity.UNIQUE -> 28
            ItemRarity.CHARM -> 7
            else -> 2
        } + (item.upgradeLevel * 4) + (item.itemLevel / 8)
        val shards = when (item.rarity) {
            ItemRarity.RARE -> 1
            ItemRarity.SET -> 2
            ItemRarity.UNIQUE -> 3
            else -> 0
        }
        return baseDust to shards
    }

    fun salvageSingleItem(hero: HeroSave, itemId: String): SalvageResult {
        val idx = hero.inventory.indexOfFirst { it.id == itemId }
        if (idx < 0) return SalvageResult(hero, 0, 0, 0, "Item not found.")
        val item = hero.inventory[idx]
        if (!isSalvageable(item)) {
            return SalvageResult(hero, 0, 0, 0, "${item.displayTitle} cannot be recycled.")
        }
        val (dust, shards) = salvageYield(item)
        val inv = hero.inventory.toMutableList().apply { removeAt(idx) }
        val updated = hero.copy(
            inventory = inv,
            arcaneDust = hero.arcaneDust + dust,
            soulShards = hero.soulShards + shards
        )
        val shardTxt = if (shards > 0) " +$shards Shard" else ""
        return SalvageResult(updated, 1, dust, shards, "Recycled ${item.displayTitle}: +$dust Dust$shardTxt")
    }

    fun salvageAllJunk(hero: HeroSave): SalvageResult {
        val junk = hero.inventory.filter { isJunkItem(it) }
        if (junk.isEmpty()) {
            return SalvageResult(hero, 0, 0, 0, "No Normal/Magic junk gear to recycle.")
        }
        var totalDust = 0
        var totalShards = 0
        junk.forEach { item ->
            val (d, s) = salvageYield(item)
            totalDust += d
            totalShards += s
        }
        val junkIds = junk.map { it.id }.toSet()
        val updated = hero.copy(
            inventory = hero.inventory.filterNot { it.id in junkIds },
            arcaneDust = hero.arcaneDust + totalDust,
            soulShards = hero.soulShards + totalShards
        )
        return SalvageResult(
            updatedHero = updated,
            recycledCount = junk.size,
            dustGained = totalDust,
            shardsGained = totalShards,
            summary = "Recycled ${junk.size} item(s) -> +$totalDust Arcane Dust!"
        )
    }

    // Random-Chance Forge Upgrade (+0 -> +10) with Pity Bonus on Fail
    fun upgradePlanFor(item: GameItem, heroPityPct: Int): ForgeUpgradePlan {
        val lvl = item.upgradeLevel.coerceIn(0, MAX_UPGRADE_LEVEL)
        if (lvl >= MAX_UPGRADE_LEVEL) {
            return ForgeUpgradePlan(0, 0, 0, 0, 0, maxReached = true)
        }
        val baseChance = UPGRADE_BASE_CHANCES[lvl]
        val totalChance = (baseChance + heroPityPct).coerceIn(5, 100)
        val dustCost = 5 + lvl * 5
        val shardCost = if (lvl >= 4) lvl - 3 else 0
        val goldCost = 120 + lvl * 180
        return ForgeUpgradePlan(
            dustCost = dustCost,
            shardCost = shardCost,
            goldCost = goldCost,
            baseChancePct = baseChance,
            totalChancePct = totalChance,
            maxReached = false
        )
    }

    fun attemptForgeUpgrade(
        hero: HeroSave,
        itemId: String,
        equippedSlot: EquipSlot? = null,
        rng: Random = Random.Default
    ): ForgeUpgradeResult {
        val target = if (equippedSlot != null) {
            hero.equipped[equippedSlot]
        } else {
            hero.inventory.firstOrNull { it.id == itemId }
        } ?: return ForgeUpgradeResult(hero, false, 0, 0, "Item not found.")

        if (!target.identified || !target.category.isEquippable) {
            return ForgeUpgradeResult(hero, false, 0, 0, "Only identified equipment can be upgraded.")
        }
        val plan = upgradePlanFor(target, hero.upgradePityPct)
        if (plan.maxReached) {
            return ForgeUpgradeResult(hero, false, 0, 0, "${target.displayTitle} is already Max +$MAX_UPGRADE_LEVEL!")
        }
        if (hero.arcaneDust < plan.dustCost) {
            return ForgeUpgradeResult(hero, false, 0, plan.totalChancePct, "Need ${plan.dustCost} Dust (recycle loot first!).")
        }
        if (hero.soulShards < plan.shardCost) {
            return ForgeUpgradeResult(hero, false, 0, plan.totalChancePct, "Need ${plan.shardCost} Soul Shards (recycle Rare/Unique gear).")
        }
        if (hero.gold < plan.goldCost) {
            return ForgeUpgradeResult(hero, false, 0, plan.totalChancePct, "Need ${plan.goldCost} Gold.")
        }

        val roll = rng.nextInt(1, 101)
        val success = roll <= plan.totalChancePct
        val baseHero = hero.copy(
            arcaneDust = hero.arcaneDust - plan.dustCost,
            soulShards = hero.soulShards - plan.shardCost,
            gold = hero.gold - plan.goldCost
        )

        return if (success) {
            val upgradedItem = target.copy(upgradeLevel = target.upgradeLevel + 1)
            val nextHero = if (equippedSlot != null) {
                baseHero.copy(
                    equipped = baseHero.equipped + (equippedSlot to upgradedItem),
                    upgradePityPct = 0
                )
            } else {
                val inv = baseHero.inventory.map { if (it.id == target.id) upgradedItem else it }
                baseHero.copy(inventory = inv, upgradePityPct = 0)
            }
            ForgeUpgradeResult(
                updatedHero = nextHero,
                succeeded = true,
                rolledPct = roll,
                neededPct = plan.totalChancePct,
                summary = "UPGRADE SUCCESS! ${upgradedItem.displayTitle} (Chance ${plan.totalChancePct}%)"
            )
        } else {
            val nextPity = (baseHero.upgradePityPct + PITY_BONUS_PER_FAIL_PCT).coerceAtMost(60)
            val nextHero = baseHero.copy(upgradePityPct = nextPity)
            ForgeUpgradeResult(
                updatedHero = nextHero,
                succeeded = false,
                rolledPct = roll,
                neededPct = plan.totalChancePct,
                summary = "Forge fizzled (${plan.totalChancePct}% chance). Gear intact! Pity +$nextPity% next try."
            )
        }
    }
}
