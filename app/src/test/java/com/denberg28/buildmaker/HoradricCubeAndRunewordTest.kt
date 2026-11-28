package com.denberg28.buildmaker

import com.denberg28.buildmaker.content.ItemCatalog
import com.denberg28.buildmaker.domain.HoradricCubeEngine
import com.denberg28.buildmaker.model.GameItem
import com.denberg28.buildmaker.model.ItemCategory
import com.denberg28.buildmaker.model.ItemRarity
import com.denberg28.buildmaker.model.ItemStats
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class HoradricCubeAndRunewordTest {

    @Test
    fun stealthRunewordActivatesWithTalThenEthInTwoSocketArmor() {
        val armor = GameItem(
            id = "a1", baseId = "quilted_armor", name = "Quilted Armor [2]", baseName = "Quilted Armor",
            category = ItemCategory.ARMOR, rarity = ItemRarity.NORMAL, sockets = 2,
            stats = ItemStats(defense = 14)
        )
        val tal = ItemCatalog.createRune(7, "r1")
        val eth = ItemCatalog.createRune(5, "r2")

        val step1 = HoradricCubeEngine.socketItem(armor, tal)
        assertTrue(step1.success)
        assertNull(step1.runewordActivated)

        val step2 = HoradricCubeEngine.socketItem(step1.updatedItem!!, eth)
        assertTrue(step2.success)
        assertEquals("Stealth", step2.runewordActivated)
        assertEquals("rw_stealth", step2.updatedItem!!.runewordId)
        assertEquals(25, step2.updatedItem!!.effectiveStats.frw)
        assertEquals(25, step2.updatedItem!!.effectiveStats.fcr)
    }

    @Test
    fun runewordDoesNotActivateInMagicBase() {
        val magicArmor = GameItem(
            id = "a2", baseId = "quilted_armor", name = "Sturdy Quilted Armor [2]", baseName = "Quilted Armor",
            category = ItemCategory.ARMOR, rarity = ItemRarity.MAGIC, sockets = 2
        )
        val s1 = HoradricCubeEngine.socketItem(magicArmor, ItemCatalog.createRune(7, "r1"))
        val s2 = HoradricCubeEngine.socketItem(s1.updatedItem!!, ItemCatalog.createRune(5, "r2"))
        assertTrue(s2.success)
        assertNull(s2.runewordActivated)
        assertNull(s2.updatedItem!!.runewordId)
    }

    @Test
    fun cubeUpgradesThreeIdenticalGemsAndThreeIdenticalRunes() {
        val gems = List(3) { ItemCatalog.createGem("Ruby", 1, "g$it") }
        val gemRes = HoradricCubeEngine.transmute(gems, inActOneTown = true, rng = Random(42))
        assertTrue(gemRes.success)
        assertEquals(1, gemRes.outputItems.size)
        assertEquals(2, gemRes.outputItems.first().qualityTier)
        assertEquals("Flawed Ruby", gemRes.outputItems.first().name)

        val runes = List(3) { ItemCatalog.createRune(1, "el$it") }
        val runeRes = HoradricCubeEngine.transmute(runes, inActOneTown = true, rng = Random(42))
        assertTrue(runeRes.success)
        assertEquals(2, runeRes.outputItems.first().runeNumber)
        assertTrue(runeRes.outputItems.first().name.startsWith("Eld"))
    }

    @Test
    fun cubeOpensSecretCowPortalOnlyInActOneTown() {
        val leg = ItemCatalog.createWirtsLeg("leg1")
        val tp = GameItem("tp1", "scroll_tp", "Scroll of Town Portal", "Scroll of Town Portal", ItemCategory.SCROLL_TP, ItemRarity.CONSUMABLE)

        val wrongPlace = HoradricCubeEngine.transmute(listOf(leg, tp), inActOneTown = false)
        assertFalse(wrongPlace.success)
        assertFalse(wrongPlace.opensCowPortal)

        val rightPlace = HoradricCubeEngine.transmute(listOf(leg, tp), inActOneTown = true)
        assertTrue(rightPlace.success)
        assertTrue(rightPlace.opensCowPortal)
    }

    @Test
    fun cubeAddsSocketsAndBrewsFullRejuvenation() {
        val rejuvs = List(3) { ItemCatalog.createPotion(ItemCategory.POTION_REJUV, "rj$it", 2) }
        val rejuvRes = HoradricCubeEngine.transmute(rejuvs, inActOneTown = false)
        assertTrue(rejuvRes.success)
        assertEquals(ItemCategory.POTION_FULL_REJUV, rejuvRes.outputItems.first().category)

        val plainSword = GameItem("sw1", "crystal_sword", "Crystal Sword", "Crystal Sword", ItemCategory.WEAPON_SWORD, ItemRarity.NORMAL, sockets = 0)
        val sockRes = HoradricCubeEngine.transmute(
            listOf(plainSword, ItemCatalog.createRune(8, "ral"), ItemCatalog.createRune(11, "amn"), ItemCatalog.createGem("Amethyst", 5, "pa")),
            inActOneTown = true,
            rng = Random(7)
        )
        assertTrue(sockRes.success)
        assertNotNull(sockRes.outputItems.firstOrNull())
        assertTrue(sockRes.outputItems.first().sockets in 1..6)
    }
}
