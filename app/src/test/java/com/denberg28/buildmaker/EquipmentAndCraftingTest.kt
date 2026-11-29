package com.denberg28.buildmaker

import com.denberg28.buildmaker.domain.EquipmentAndCrafting
import com.denberg28.buildmaker.domain.LootGenerator
import com.denberg28.buildmaker.model.EquipSlot
import com.denberg28.buildmaker.model.GameItem
import com.denberg28.buildmaker.model.HeroClass
import com.denberg28.buildmaker.model.ItemCategory
import com.denberg28.buildmaker.model.ItemRarity
import com.denberg28.buildmaker.model.ItemStats
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class EquipmentAndCraftingTest {

    @Test
    fun autoEquipBestEquipsStrongerEligibleGearAndRespectsRequirements() {
        val base = LootGenerator.createNewHero("Kael", HeroClass.SORCERESS, false)
        val greatStaff = GameItem(
            id = "st_best", baseId = "short_staff", name = "Arch-Angel's Short Staff",
            category = ItemCategory.WEAPON_STAFF, rarity = ItemRarity.MAGIC, identified = true,
            stats = ItemStats(minDamage = 4, maxDamage = 10, allSkills = 2, fcr = 25, mana = 40)
        )
        val tooHighHelm = GameItem(
            id = "h_high", baseId = "shako", name = "Harlequin Crest",
            category = ItemCategory.HELM, rarity = ItemRarity.UNIQUE, identified = true,
            stats = ItemStats(defense = 112, allSkills = 2, reqLevel = 36)
        )
        val ring = GameItem(
            id = "r1", baseId = "ring", name = "Shimmering Ring",
            category = ItemCategory.RING, rarity = ItemRarity.MAGIC, identified = true,
            stats = ItemStats(allRes = 12, life = 20)
        )

        val res = EquipmentAndCrafting.autoEquipBest(base.copy(inventory = base.inventory + listOf(greatStaff, tooHighHelm, ring)))
        assertEquals(2, res.equippedCount)
        assertEquals("st_best", res.updatedHero.equipped[EquipSlot.MAIN_HAND]?.id)
        assertEquals("r1", res.updatedHero.equipped[EquipSlot.RING_LEFT]?.id)
        // Level 36 helm remains in inventory safely
        assertTrue(res.updatedHero.inventory.any { it.id == "h_high" })
    }

    @Test
    fun salvageJunkConvertsNormalMagicToDustWhileProtectingRunesAndUniques() {
        val hero = LootGenerator.createNewHero("Lyra", HeroClass.AMAZON, false)
        val junkGloves = GameItem("jg1", "leather_gloves", "Leather Gloves", category = ItemCategory.GLOVES, rarity = ItemRarity.NORMAL, identified = true)
        val junkRing = GameItem("jr1", "ring", "Blue Ring", category = ItemCategory.RING, rarity = ItemRarity.MAGIC, identified = true)
        val rareHelm = GameItem("rh1", "cap", "Doom Crown", category = ItemCategory.HELM, rarity = ItemRarity.RARE, identified = true)

        val withItems = hero.copy(inventory = hero.inventory + listOf(junkGloves, junkRing, rareHelm))
        val res = EquipmentAndCrafting.salvageAllJunk(withItems)
        assertEquals(2, res.recycledCount)
        assertTrue(res.dustGained >= 9)
        // Rare helm + starter runes/gem remain protected
        assertTrue(res.updatedHero.inventory.any { it.id == "rh1" })
        assertTrue(res.updatedHero.inventory.any { it.category == ItemCategory.RUNE })
    }

    @Test
    fun forgeUpgradeBoostsStatsOnSuccessAndBuildsPityOnFailWithoutBreakingItem() {
        val hero = LootGenerator.createNewHero("Vex", HeroClass.BARBARIAN, false)
            .copy(gold = 5000, arcaneDust = 100, soulShards = 10)
        val weaponBefore = hero.equipped[EquipSlot.MAIN_HAND]!!
        val maxDmgBefore = weaponBefore.effectiveStats.maxDamage

        // Deterministic RNG where roll <= 90 succeeds at +0 -> +1
        val successRes = EquipmentAndCrafting.attemptForgeUpgrade(
            hero = hero,
            itemId = weaponBefore.id,
            equippedSlot = EquipSlot.MAIN_HAND,
            rng = object : Random() {
                override fun nextBits(bitCount: Int): Int = 0
                override fun nextInt(from: Int, until: Int): Int = 10
            }
        )
        assertTrue(successRes.succeeded)
        val weaponAfter = successRes.updatedHero.equipped[EquipSlot.MAIN_HAND]!!
        assertEquals(1, weaponAfter.upgradeLevel)
        assertTrue(weaponAfter.effectiveStats.maxDamage > maxDmgBefore)
        assertTrue(weaponAfter.displayTitle.endsWith("+1"))

        // Deterministic RNG where roll = 100 fails safely and adds +8% pity
        val failRes = EquipmentAndCrafting.attemptForgeUpgrade(
            hero = successRes.updatedHero,
            itemId = weaponAfter.id,
            equippedSlot = EquipSlot.MAIN_HAND,
            rng = object : Random() {
                override fun nextBits(bitCount: Int): Int = 0
                override fun nextInt(from: Int, until: Int): Int = 100
            }
        )
        assertFalse(failRes.succeeded)
        assertEquals(1, failRes.updatedHero.equipped[EquipSlot.MAIN_HAND]?.upgradeLevel)
        assertEquals(EquipmentAndCrafting.PITY_BONUS_PER_FAIL_PCT, failRes.updatedHero.upgradePityPct)
    }
}
