package com.denberg28.buildmaker

import com.denberg28.buildmaker.content.WorldCatalog
import com.denberg28.buildmaker.domain.DungeonGenerator
import com.denberg28.buildmaker.domain.LootGenerator
import com.denberg28.buildmaker.model.Difficulty
import com.denberg28.buildmaker.model.HeroClass
import com.denberg28.buildmaker.model.ItemCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class LootAndDungeonTest {

    @Test
    fun magicFindExhibitsDiminishingReturnsAndBossesDropFourItems() {
        val mf100 = LootGenerator.effectiveMagicFind(100, 250)
        val mf500 = LootGenerator.effectiveMagicFind(500, 250)
        assertTrue(mf100 > 70.0 && mf100 < 72.0)
        assertTrue(mf500 < 250.0 && mf500 > mf100)

        val bossLoot = LootGenerator.rollMonsterLoot(
            monsterLevel = 35,
            difficulty = Difficulty.NIGHTMARE,
            magicFindPct = 200,
            isElite = true,
            isBoss = true,
            rng = Random(123)
        )
        assertEquals(4, bossLoot.size)

        val gambled = LootGenerator.gambleItem(25, ItemCategory.RING, Random(55))
        assertEquals(ItemCategory.RING, gambled.category)
        assertTrue(gambled.identified)
    }

    @Test
    fun dungeonGeneratorIsDeterministicAndSpawnsActBossesOnWalkableTiles() {
        val chaos = WorldCatalog.zoneById.getValue("act4_chaos")
        val d1 = DungeonGenerator.generate(chaos, Difficulty.NORMAL, 999L)
        val d2 = DungeonGenerator.generate(chaos, Difficulty.NORMAL, 999L)

        assertEquals(d1.spawnX, d2.spawnX, 0.001)
        assertEquals(d1.monsterSpawns.size, d2.monsterSpawns.size)
        assertTrue(d1.isWalkable(d1.spawnX, d1.spawnY))
        assertTrue(d1.monsterSpawns.any { it.archetypeId == "diablo" })
    }

    @Test
    fun starterHeroFactoryInitializesAllFiveClassesProperly() {
        HeroClass.entries.forEach { cls ->
            val hero = LootGenerator.createNewHero("Hero_${cls.name}", cls, hardcore = false)
            assertEquals(1, hero.level)
            assertTrue(hero.equipped.isNotEmpty())
            assertTrue(hero.belt.any { it != null })
            assertTrue(hero.skillRanks.isNotEmpty())
        }
    }
}
