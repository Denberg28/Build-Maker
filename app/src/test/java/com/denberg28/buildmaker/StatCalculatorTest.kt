package com.denberg28.buildmaker

import com.denberg28.buildmaker.content.ItemCatalog
import com.denberg28.buildmaker.content.SkillCatalog
import com.denberg28.buildmaker.domain.LootGenerator
import com.denberg28.buildmaker.domain.StatCalculator
import com.denberg28.buildmaker.model.Difficulty
import com.denberg28.buildmaker.model.EquipSlot
import com.denberg28.buildmaker.model.GameItem
import com.denberg28.buildmaker.model.HeroClass
import com.denberg28.buildmaker.model.ItemCategory
import com.denberg28.buildmaker.model.ItemRarity
import com.denberg28.buildmaker.model.ItemStats
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StatCalculatorTest {

    @Test
    fun difficultyAppliesAuthenticResistancePenalties() {
        val baseHero = LootGenerator.createNewHero("Lyra", HeroClass.SORCERESS, false)
        val normalStats = StatCalculator.compute(baseHero.copy(difficulty = Difficulty.NORMAL))
        val nmStats = StatCalculator.compute(baseHero.copy(difficulty = Difficulty.NIGHTMARE))
        val hellStats = StatCalculator.compute(baseHero.copy(difficulty = Difficulty.HELL))

        assertEquals(0, normalStats.fireRes)
        assertEquals(-40, nmStats.fireRes)
        assertEquals(-100, hellStats.fireRes)
    }

    @Test
    fun activeCharmsAndSetBonusesContributeToDerivedStats() {
        val hero = LootGenerator.createNewHero("Thor", HeroClass.BARBARIAN, false)
        val charm = GameItem(
            id = "ch1", baseId = "small_charm", name = "Shimmering Small Charm",
            category = ItemCategory.CHARM_SMALL, rarity = ItemRarity.CHARM, identified = true,
            stats = ItemStats(allRes = 10, life = 20, magicFind = 7)
        )
        val sigonHelm = ItemCatalog.setItems.first { it.id == "sigon_visor" }
        val sigonArmor = ItemCatalog.setItems.first { it.id == "sigon_shelter" }
        val helmItem = GameItem("s1", sigonHelm.baseId, sigonHelm.name, category = ItemCategory.HELM, rarity = ItemRarity.SET, setId = sigonHelm.setId, identified = true, stats = sigonHelm.bonusStats)
        val armorItem = GameItem("s2", sigonArmor.baseId, sigonArmor.name, category = ItemCategory.ARMOR, rarity = ItemRarity.SET, setId = sigonArmor.setId, identified = true, stats = sigonArmor.bonusStats)

        val equippedHero = hero.copy(
            equipped = hero.equipped + (EquipSlot.HELM to helmItem) + (EquipSlot.ARMOR to armorItem),
            inventory = hero.inventory + charm
        )
        val stats = StatCalculator.compute(equippedHero)

        // 2-piece Sigon bonus grants +10% Life Leech and +75 AR; charm adds +10 All Res & +7% MF
        assertEquals(10, stats.lifeLeechPct)
        assertEquals(10, stats.fireRes)
        assertTrue(stats.magicFindPct >= 7)
        assertEquals(2, stats.activeSetSummary["set_sigon"])
    }

    @Test
    fun chanceToHitClampsBetweenFiveAndNinetyFivePercent() {
        assertEquals(5, StatCalculator.chanceToHitPct(1, 1, 99, 50000))
        assertEquals(95, StatCalculator.chanceToHitPct(99, 50000, 1, 1))
        val mid = StatCalculator.chanceToHitPct(20, 500, 20, 500)
        assertEquals(50, mid)
    }

    @Test
    fun xpAndSynergiesScaleHeroLevelAndSkillDamage() {
        val hero = LootGenerator.createNewHero("Kael", HeroClass.SORCERESS, false)
        val (leveled, gained) = StatCalculator.applyXpAndLevelUps(hero, StatCalculator.xpRequiredForLevel(5))
        assertEquals(4, gained)
        assertEquals(5, leveled.level)
        assertEquals(20, leveled.unspentStatPoints)
        assertEquals(5, leveled.unspentSkillPoints)

        val fireball = SkillCatalog.get("sor_fireball")!!
        val noSynHero = leveled.copy(skillRanks = mapOf("sor_fireball" to 3))
        val withSynHero = leveled.copy(skillRanks = mapOf("sor_fireball" to 3, "sor_fire_bolt" to 10))
        val (minNoSyn, _) = StatCalculator.computeSkillDamageRange(noSynHero, StatCalculator.compute(noSynHero), fireball)
        val (minWithSyn, _) = StatCalculator.computeSkillDamageRange(withSynHero, StatCalculator.compute(withSynHero), fireball)
        assertTrue(minWithSyn > minNoSyn * 2.0)
    }
}
