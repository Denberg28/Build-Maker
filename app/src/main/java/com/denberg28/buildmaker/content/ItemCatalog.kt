package com.denberg28.buildmaker.content

import com.denberg28.buildmaker.model.GameItem
import com.denberg28.buildmaker.model.ItemCategory
import com.denberg28.buildmaker.model.ItemRarity
import com.denberg28.buildmaker.model.ItemStats

// Items — Base gear templates spanning Normal (tier 1), Exceptional (tier 2), and Elite (tier 3)
data class BaseItemTemplate(
    val id: String,
    val name: String,
    val category: ItemCategory,
    val qualityTier: Int,
    val minLevel: Int,
    val maxSockets: Int,
    val baseDurability: Int,
    val baseGoldValue: Int,
    val stats: ItemStats
)

data class AffixTemplate(
    val id: String,
    val label: String,
    val isPrefix: Boolean,
    val minLevel: Int,
    val allowedWeapon: Boolean = true,
    val allowedArmor: Boolean = true,
    val allowedJewelry: Boolean = true,
    val allowedCharm: Boolean = true,
    val stats: ItemStats
)

data class RuneTemplate(
    val number: Int,
    val name: String,
    val reqLevel: Int,
    val goldValue: Int,
    val stats: ItemStats,
    val note: String
)

data class RunewordRecipe(
    val id: String,
    val name: String,
    val runeSequence: List<String>,
    val allowedCategories: Set<ItemCategory>,
    val reqLevel: Int,
    val bonusStats: ItemStats,
    val specialEffectNote: String
)

data class SetBonusDefinition(
    val setId: String,
    val setName: String,
    val twoPieceBonus: ItemStats,
    val threePieceBonus: ItemStats,
    val fullSetBonus: ItemStats,
    val fullCount: Int
)

data class UniqueTemplate(
    val id: String,
    val name: String,
    val baseId: String,
    val minDropLevel: Int,
    val bonusStats: ItemStats,
    val goldValue: Int,
    val specialEffectNote: String
)

data class SetItemTemplate(
    val id: String,
    val setId: String,
    val name: String,
    val baseId: String,
    val minDropLevel: Int,
    val bonusStats: ItemStats,
    val goldValue: Int
)

// Loot — Authoritative Diablo II itemization catalog (bases, affixes, 33 runes, 10 runewords, sets, uniques, gems)
object ItemCatalog {

    // Base gear templates
    val baseItems: List<BaseItemTemplate> = listOf(
        // Swords
        BaseItemTemplate("short_sword", "Short Sword", ItemCategory.WEAPON_SWORD, 1, 1, 2, 24, 45, ItemStats(minDamage = 3, maxDamage = 8)),
        BaseItemTemplate("crystal_sword", "Crystal Sword", ItemCategory.WEAPON_SWORD, 1, 8, 6, 28, 180, ItemStats(minDamage = 8, maxDamage = 20, reqStr = 43)),
        BaseItemTemplate("phase_blade", "Phase Blade", ItemCategory.WEAPON_SWORD, 3, 42, 6, 99, 1400, ItemStats(minDamage = 31, maxDamage = 38, reqStr = 25, reqDex = 90, ias = 20, reqLevel = 42)),
        // Axes
        BaseItemTemplate("hand_axe", "Hand Axe", ItemCategory.WEAPON_AXE, 1, 1, 2, 28, 50, ItemStats(minDamage = 4, maxDamage = 9)),
        BaseItemTemplate("war_axe", "War Axe", ItemCategory.WEAPON_AXE, 1, 12, 6, 36, 260, ItemStats(minDamage = 12, maxDamage = 24, reqStr = 55)),
        BaseItemTemplate("berserker_axe", "Berserker Axe", ItemCategory.WEAPON_AXE, 3, 48, 6, 44, 1850, ItemStats(minDamage = 28, maxDamage = 72, reqStr = 110, reqDex = 50, reqLevel = 48)),
        // Bows
        BaseItemTemplate("short_bow", "Short Bow", ItemCategory.WEAPON_BOW, 1, 1, 3, 30, 50, ItemStats(minDamage = 3, maxDamage = 7)),
        BaseItemTemplate("composite_bow", "Composite Bow", ItemCategory.WEAPON_BOW, 1, 10, 4, 34, 210, ItemStats(minDamage = 9, maxDamage = 18, reqDex = 35)),
        BaseItemTemplate("hydra_bow", "Hydra Bow", ItemCategory.WEAPON_BOW, 3, 48, 6, 42, 1950, ItemStats(minDamage = 16, maxDamage = 72, reqStr = 85, reqDex = 115, reqLevel = 48)),
        // Javelins
        BaseItemTemplate("javelin", "Javelin", ItemCategory.WEAPON_JAVELIN, 1, 1, 0, 40, 45, ItemStats(minDamage = 4, maxDamage = 9)),
        BaseItemTemplate("ceremonial_javelin", "Ceremonial Javelin", ItemCategory.WEAPON_JAVELIN, 2, 24, 0, 55, 680, ItemStats(minDamage = 18, maxDamage = 38, reqStr = 25, reqDex = 75, reqLevel = 24)),
        // Staves & Wands
        BaseItemTemplate("short_staff", "Short Staff", ItemCategory.WEAPON_STAFF, 1, 1, 2, 26, 55, ItemStats(minDamage = 2, maxDamage = 7, mana = 8, fcr = 10)),
        BaseItemTemplate("swirling_crystal", "Swirling Crystal", ItemCategory.WEAPON_STAFF, 2, 26, 3, 36, 850, ItemStats(minDamage = 10, maxDamage = 18, mana = 25, fcr = 20, reqLevel = 26)),
        BaseItemTemplate("flail", "Flail", ItemCategory.WEAPON_SCEPTER, 1, 10, 5, 34, 240, ItemStats(minDamage = 4, maxDamage = 24, reqStr = 35, reqDex = 30)),
        BaseItemTemplate("bone_wand", "Bone Wand", ItemCategory.WEAPON_WAND, 1, 1, 2, 24, 70, ItemStats(minDamage = 3, maxDamage = 7, mana = 12, fcr = 10)),
        BaseItemTemplate("poleaxe", "Poleaxe", ItemCategory.WEAPON_POLEARM, 2, 16, 4, 48, 420, ItemStats(minDamage = 18, maxDamage = 42, reqStr = 62, reqLevel = 16)),
        BaseItemTemplate("war_scepter", "War Scepter", ItemCategory.WEAPON_SCEPTER, 1, 1, 5, 45, 110, ItemStats(minDamage = 6, maxDamage = 13, reqStr = 35)),
        // Shields
        BaseItemTemplate("buckler", "Buckler", ItemCategory.SHIELD, 1, 1, 1, 20, 40, ItemStats(defense = 10, blockChance = 20)),
        BaseItemTemplate("kite_shield", "Kite Shield", ItemCategory.SHIELD, 1, 10, 3, 32, 180, ItemStats(defense = 26, blockChance = 34, reqStr = 42)),
        BaseItemTemplate("monarch", "Monarch", ItemCategory.SHIELD, 3, 40, 4, 60, 1300, ItemStats(defense = 138, blockChance = 44, reqStr = 115, reqLevel = 40)),
        BaseItemTemplate("gilded_shield", "Gilded Shield", ItemCategory.SHIELD, 2, 28, 4, 55, 920, ItemStats(defense = 148, blockChance = 52, allRes = 15, reqStr = 75, reqLevel = 28)),
        // Helms
        BaseItemTemplate("cap", "Cap", ItemCategory.HELM, 1, 1, 2, 18, 30, ItemStats(defense = 8)),
        BaseItemTemplate("great_helm", "Great Helm", ItemCategory.HELM, 1, 12, 3, 36, 220, ItemStats(defense = 34, reqStr = 55)),
        BaseItemTemplate("shako", "Shako", ItemCategory.HELM, 3, 36, 2, 32, 1150, ItemStats(defense = 112, reqStr = 45, reqLevel = 36)),
        BaseItemTemplate("grim_helm", "Grim Helm", ItemCategory.HELM, 2, 28, 2, 42, 740, ItemStats(defense = 86, reqStr = 58, reqLevel = 28)),
        // Armor
        BaseItemTemplate("quilted_armor", "Quilted Armor", ItemCategory.ARMOR, 1, 1, 2, 24, 45, ItemStats(defense = 14)),
        BaseItemTemplate("breast_plate", "Breast Plate", ItemCategory.ARMOR, 1, 10, 3, 44, 240, ItemStats(defense = 68, reqStr = 30)),
        BaseItemTemplate("serpentskin_armor", "Serpentskin Armor", ItemCategory.ARMOR, 2, 22, 2, 36, 650, ItemStats(defense = 124, reqStr = 43, reqLevel = 22)),
        BaseItemTemplate("mesh_armor", "Mesh Armor", ItemCategory.ARMOR, 2, 26, 3, 48, 820, ItemStats(defense = 210, reqStr = 85, reqLevel = 26)),
        BaseItemTemplate("mage_plate", "Mage Plate", ItemCategory.ARMOR, 2, 25, 3, 60, 960, ItemStats(defense = 245, reqStr = 55, reqLevel = 25)),
        BaseItemTemplate("archon_plate", "Archon Plate", ItemCategory.ARMOR, 3, 46, 4, 65, 2200, ItemStats(defense = 470, reqStr = 98, reqLevel = 46)),
        // Gloves, Belts, Boots
        BaseItemTemplate("leather_gloves", "Leather Gloves", ItemCategory.GLOVES, 1, 1, 0, 18, 30, ItemStats(defense = 6)),
        BaseItemTemplate("light_gauntlets", "Light Gauntlets", ItemCategory.GLOVES, 1, 12, 0, 26, 175, ItemStats(defense = 18, reqStr = 40)),
        BaseItemTemplate("sash", "Sash", ItemCategory.BELT, 1, 1, 0, 16, 35, ItemStats(defense = 5, beltSlots = 4)),
        BaseItemTemplate("heavy_belt", "Heavy Belt", ItemCategory.BELT, 1, 10, 0, 24, 190, ItemStats(defense = 14, reqStr = 40, beltSlots = 8)),
        BaseItemTemplate("spiderweb_sash", "Spiderweb Sash", ItemCategory.BELT, 3, 44, 0, 24, 1250, ItemStats(defense = 62, reqStr = 50, reqLevel = 44, beltSlots = 12)),
        BaseItemTemplate("boots", "Leather Boots", ItemCategory.BOOTS, 1, 1, 0, 18, 35, ItemStats(defense = 6, frw = 5)),
        BaseItemTemplate("battle_boots", "Battle Boots", ItemCategory.BOOTS, 2, 26, 0, 32, 680, ItemStats(defense = 46, reqStr = 75, frw = 15, reqLevel = 26)),
        // Jewelry & Charms
        BaseItemTemplate("ring", "Ring", ItemCategory.RING, 1, 1, 0, 99, 140, ItemStats()),
        BaseItemTemplate("amulet", "Amulet", ItemCategory.AMULET, 1, 1, 0, 99, 180, ItemStats()),
        BaseItemTemplate("small_charm", "Small Charm", ItemCategory.CHARM_SMALL, 1, 4, 0, 99, 160, ItemStats()),
        BaseItemTemplate("large_charm", "Large Charm", ItemCategory.CHARM_LARGE, 2, 12, 0, 99, 260, ItemStats()),
        BaseItemTemplate("grand_charm", "Grand Charm", ItemCategory.CHARM_GRAND, 2, 20, 0, 99, 420, ItemStats())
    )

    val baseById: Map<String, BaseItemTemplate> = baseItems.associateBy { it.id }

    // Magic & Rare Prefixes and Suffixes
    val prefixes: List<AffixTemplate> = listOf(
        AffixTemplate("sharp", "Sharp", true, 1, allowedArmor = false, stats = ItemStats(enhancedDamagePct = 35, attackRating = 35)),
        AffixTemplate("savage", "Savage", true, 12, allowedArmor = false, allowedJewelry = false, allowedCharm = false, stats = ItemStats(enhancedDamagePct = 75, attackRating = 70)),
        AffixTemplate("cruel", "Cruel", true, 32, allowedArmor = false, allowedJewelry = false, allowedCharm = false, stats = ItemStats(enhancedDamagePct = 150, attackRating = 120)),
        AffixTemplate("sturdy", "Sturdy", true, 1, allowedWeapon = false, allowedJewelry = false, allowedCharm = false, stats = ItemStats(enhancedDefensePct = 40)),
        AffixTemplate("godly", "Godly", true, 30, allowedWeapon = false, allowedJewelry = false, allowedCharm = false, stats = ItemStats(enhancedDefensePct = 125)),
        AffixTemplate("shimmering", "Shimmering", true, 6, stats = ItemStats(allRes = 10)),
        AffixTemplate("prismatic", "Prismatic", true, 24, stats = ItemStats(allRes = 20)),
        AffixTemplate("ruby_p", "Crimson", true, 4, stats = ItemStats(fireRes = 24)),
        AffixTemplate("sapphire_p", "Cobalt", true, 4, stats = ItemStats(coldRes = 24)),
        AffixTemplate("amber_p", "Amber", true, 4, stats = ItemStats(lightningRes = 24)),
        AffixTemplate("emerald_p", "Jade", true, 4, stats = ItemStats(poisonRes = 24)),
        AffixTemplate("flaming", "Flaming", true, 6, allowedArmor = false, stats = ItemStats(fireDamageMin = 8, fireDamageMax = 18)),
        AffixTemplate("shocking", "Shocking", true, 10, allowedArmor = false, stats = ItemStats(lightningDamageMin = 4, lightningDamageMax = 32)),
        AffixTemplate("glacial", "Glacial", true, 10, allowedArmor = false, stats = ItemStats(coldDamageMin = 7, coldDamageMax = 16)),
        AffixTemplate("bahamut", "Bahamut's", true, 14, stats = ItemStats(mana = 38)),
        AffixTemplate("archangel", "Arch-Angel's", true, 28, allowedArmor = false, stats = ItemStats(allSkills = 2)),
        AffixTemplate("lucky", "Fortuitous", true, 8, stats = ItemStats(magicFind = 22)),
        AffixTemplate("fine", "Fine", true, 8, stats = ItemStats(minDamage = 3, maxDamage = 6, attackRating = 25))
    )

    val suffixes: List<AffixTemplate> = listOf(
        AffixTemplate("whale", "of the Whale", false, 18, stats = ItemStats(life = 65)),
        AffixTemplate("vita", "of Vita", false, 4, stats = ItemStats(life = 22)),
        AffixTemplate("quickness", "of Quickness", false, 10, allowedArmor = false, allowedCharm = false, stats = ItemStats(ias = 20)),
        AffixTemplate("apprentice", "of the Apprentice", false, 6, allowedArmor = false, allowedCharm = false, stats = ItemStats(fcr = 15)),
        AffixTemplate("leech", "of the Leech", false, 8, allowedArmor = false, allowedCharm = false, stats = ItemStats(lifeLeech = 5)),
        AffixTemplate("bat", "of the Bat", false, 8, allowedArmor = false, allowedCharm = false, stats = ItemStats(manaLeech = 4)),
        AffixTemplate("titan", "of the Titan", false, 14, stats = ItemStats(strength = 14)),
        AffixTemplate("fox", "of the Fox", false, 10, stats = ItemStats(dexterity = 12)),
        AffixTemplate("speed", "of Speed", false, 8, allowedWeapon = false, allowedJewelry = false, stats = ItemStats(frw = 20)),
        AffixTemplate("balance", "of Balance", false, 5, stats = ItemStats(fhr = 15)),
        AffixTemplate("fortune", "of Fortune", false, 10, stats = ItemStats(magicFind = 25, goldFind = 40)),
        AffixTemplate("slaughter", "of Slaughter", false, 16, allowedArmor = false, stats = ItemStats(maxDamage = 14, deadlyStrike = 10)),
        AffixTemplate("precision", "of Precision", false, 6, stats = ItemStats(attackRating = 45, dexterity = 6))
    )

    val rareFirstWords = listOf(
        "Storm", "Doom", "Blood", "Grim", "Soul", "Dread", "Bramble", "Viper",
        "Shadow", "Eagle", "Chaos", "Rune", "Wraith", "Raven", "Bitter", "Ghoul"
    )
    val rareSecondWords = listOf(
        "Fang", "Cleaver", "Shroud", "Ward", "Touch", "Coil", "Talisman", "Crown",
        "Spur", "Grip", "Edge", "Heart", "Bane", "Carapace", "Mark", "Spiral"
    )

    // 33 Classic Diablo II Runes (El #1 -> Zod #33)
    val runes: List<RuneTemplate> = listOf(
        RuneTemplate(1, "El", 11, 80, ItemStats(attackRating = 40, defense = 15), "+40 AR, +15 Def"),
        RuneTemplate(2, "Eld", 11, 95, ItemStats(blockChance = 7, enhancedDamagePct = 15), "+7% Block, +15% ED"),
        RuneTemplate(3, "Tir", 13, 120, ItemStats(manaRegenPct = 15, mana = 8), "+15% Mana Regen, +8 Mana"),
        RuneTemplate(4, "Nef", 13, 140, ItemStats(defense = 30, life = 10), "+30 Def, Knockback"),
        RuneTemplate(5, "Eth", 15, 165, ItemStats(manaRegenPct = 15, attackRating = 55), "-25% Target Def, +15% Mana Regen"),
        RuneTemplate(6, "Ith", 15, 190, ItemStats(maxDamage = 9, mana = 12), "+9 Max Dmg, +12 Mana"),
        RuneTemplate(7, "Tal", 17, 230, ItemStats(poisonDamage = 35, poisonRes = 30), "+35 Poison Dmg / +30% Poison Res"),
        RuneTemplate(8, "Ral", 19, 270, ItemStats(fireDamageMin = 5, fireDamageMax = 25, fireRes = 30), "+5-25 Fire Dmg / +30% Fire Res"),
        RuneTemplate(9, "Ort", 21, 310, ItemStats(lightningDamageMin = 1, lightningDamageMax = 45, lightningRes = 30), "+1-45 Light Dmg / +30% Light Res"),
        RuneTemplate(10, "Thul", 23, 360, ItemStats(coldDamageMin = 6, coldDamageMax = 18, coldRes = 30), "+6-18 Cold Dmg / +30% Cold Res"),
        RuneTemplate(11, "Amn", 25, 420, ItemStats(lifeLeech = 7, lifeRegen = 4), "+7% Life Leech"),
        RuneTemplate(12, "Sol", 27, 490, ItemStats(minDamage = 9, damageReducePct = 5), "+9 Min Dmg / DR 5%"),
        RuneTemplate(13, "Shael", 29, 570, ItemStats(ias = 20, fhr = 20), "+20% IAS / +20% FHR"),
        RuneTemplate(14, "Dol", 31, 650, ItemStats(lifeRegen = 7, enhancedDamagePct = 20), "+7 Life Regen / +20% ED"),
        RuneTemplate(15, "Hel", 31, 740, ItemStats(allRes = 8, mana = 20), "Requirements -15%, +8 All Res"),
        RuneTemplate(16, "Io", 35, 840, ItemStats(vitality = 10), "+10 Vitality"),
        RuneTemplate(17, "Lum", 37, 960, ItemStats(energy = 10, mana = 25), "+10 Energy"),
        RuneTemplate(18, "Ko", 39, 1100, ItemStats(dexterity = 10), "+10 Dexterity"),
        RuneTemplate(19, "Fal", 41, 1280, ItemStats(strength = 10), "+10 Strength"),
        RuneTemplate(20, "Lem", 43, 1500, ItemStats(goldFind = 65), "+65% Extra Gold"),
        RuneTemplate(21, "Pul", 45, 1800, ItemStats(enhancedDefensePct = 30, enhancedDamagePct = 35), "+30% Def / +35% ED"),
        RuneTemplate(22, "Um", 47, 2200, ItemStats(allRes = 18), "+18% All Resistances"),
        RuneTemplate(23, "Mal", 49, 2700, ItemStats(damageReducePct = 7, allRes = 10), "Prevent Monster Heal / DR 7%"),
        RuneTemplate(24, "Ist", 51, 3300, ItemStats(magicFind = 28), "+28% Magic Find"),
        RuneTemplate(25, "Gul", 53, 4000, ItemStats(attackRating = 120, poisonRes = 35), "+120 AR / +35% Poison Res"),
        RuneTemplate(26, "Vex", 55, 5000, ItemStats(manaLeech = 7, fireRes = 35, fcr = 10), "+7% Mana Leech / +10% FCR"),
        RuneTemplate(27, "Ohm", 57, 6200, ItemStats(enhancedDamagePct = 50, coldRes = 35), "+50% Enhanced Damage"),
        RuneTemplate(28, "Lo", 59, 7600, ItemStats(deadlyStrike = 20, lightningRes = 35), "+20% Deadly Strike"),
        RuneTemplate(29, "Sur", 61, 9000, ItemStats(maxManaPct = 10, mana = 50), "+10% Max Mana, +50 Mana"),
        RuneTemplate(30, "Ber", 63, 11500, ItemStats(crushingBlow = 20, damageReducePct = 8), "+20% Crushing Blow / DR 8%"),
        RuneTemplate(31, "Jah", 65, 13500, ItemStats(maxLifePct = 10, life = 50), "+10% Max Life, Ignore Defense"),
        RuneTemplate(32, "Cham", 67, 15500, ItemStats(coldRes = 40, frw = 15), "Cannot Be Frozen / +15% FRW"),
        RuneTemplate(33, "Zod", 69, 20000, ItemStats(allSkills = 1, enhancedDamagePct = 40, enhancedDefensePct = 40), "Indestructible / +1 All Skills")
    )

    val runeByName: Map<String, RuneTemplate> = runes.associateBy { it.name.lowercase() }
    val runeByNumber: Map<Int, RuneTemplate> = runes.associateBy { it.number }

    // 10 Iconic Diablo II Runewords
    val runewords: List<RunewordRecipe> = listOf(
        RunewordRecipe(
            id = "rw_stealth", name = "Stealth", runeSequence = listOf("Tal", "Eth"),
            allowedCategories = setOf(ItemCategory.ARMOR), reqLevel = 17,
            bonusStats = ItemStats(frw = 25, fcr = 25, fhr = 25, dexterity = 6, manaRegenPct = 15),
            specialEffectNote = "Runeword (Tal + Eth): Iconic caster & speedrunner body armor."
        ),
        RunewordRecipe(
            id = "rw_steel", name = "Steel", runeSequence = listOf("Tir", "El"),
            allowedCategories = setOf(ItemCategory.WEAPON_SWORD, ItemCategory.WEAPON_AXE, ItemCategory.WEAPON_SCEPTER), reqLevel = 13,
            bonusStats = ItemStats(enhancedDamagePct = 25, ias = 25, minDamage = 3, maxDamage = 5, attackRating = 50),
            specialEffectNote = "Runeword (Tir + El): Early melee speed & damage boost."
        ),
        RunewordRecipe(
            id = "rw_leaf", name = "Leaf", runeSequence = listOf("Tir", "Ral"),
            allowedCategories = setOf(ItemCategory.WEAPON_STAFF), reqLevel = 19,
            bonusStats = ItemStats(allSkills = 2, fireDamageMin = 12, fireDamageMax = 35, coldRes = 33, fcr = 15),
            specialEffectNote = "Runeword (Tir + Ral): +2 All Skills fire caster staff."
        ),
        RunewordRecipe(
            id = "rw_lore", name = "Lore", runeSequence = listOf("Ort", "Sol"),
            allowedCategories = setOf(ItemCategory.HELM), reqLevel = 27,
            bonusStats = ItemStats(allSkills = 1, energy = 10, lightningRes = 30, damageReducePct = 5),
            specialEffectNote = "Runeword (Ort + Sol): +1 All Skills helm."
        ),
        RunewordRecipe(
            id = "rw_smoke", name = "Smoke", runeSequence = listOf("Nef", "Lum"),
            allowedCategories = setOf(ItemCategory.ARMOR), reqLevel = 37,
            bonusStats = ItemStats(enhancedDefensePct = 75, fhr = 20, allRes = 50, energy = 10),
            specialEffectNote = "Runeword (Nef + Lum): +50 All Resistances defensive armor."
        ),
        RunewordRecipe(
            id = "rw_insight", name = "Insight", runeSequence = listOf("Ral", "Tir", "Tal", "Sol"),
            allowedCategories = setOf(ItemCategory.WEAPON_POLEARM, ItemCategory.WEAPON_STAFF), reqLevel = 27,
            bonusStats = ItemStats(enhancedDamagePct = 210, fcr = 35, manaRegenPct = 150, deadlyStrike = 20, allRes = 12),
            specialEffectNote = "Runeword (Ral + Tir + Tal + Sol): Meditation Aura (+150% Mana Regen)."
        ),
        RunewordRecipe(
            id = "rw_spirit", name = "Spirit", runeSequence = listOf("Tal", "Thul", "Ort", "Amn"),
            allowedCategories = setOf(ItemCategory.WEAPON_SWORD, ItemCategory.SHIELD), reqLevel = 25,
            bonusStats = ItemStats(allSkills = 2, fcr = 32, fhr = 55, vitality = 22, mana = 95, allRes = 25),
            specialEffectNote = "Runeword (Tal + Thul + Ort + Amn): +2 All Skills, +32% FCR, +55% FHR."
        ),
        RunewordRecipe(
            id = "rw_hoto", name = "Heart of the Oak", runeSequence = listOf("Ko", "Vex", "Pul", "Thul"),
            allowedCategories = setOf(ItemCategory.WEAPON_SCEPTER, ItemCategory.WEAPON_STAFF), reqLevel = 55,
            bonusStats = ItemStats(allSkills = 3, fcr = 40, allRes = 35, dexterity = 10, maxManaPct = 15, lifeRegen = 12),
            specialEffectNote = "Runeword (Ko + Vex + Pul + Thul): Endgame +3 All Skills caster weapon."
        ),
        RunewordRecipe(
            id = "rw_grief", name = "Grief", runeSequence = listOf("Eth", "Tir", "Lo", "Mal", "Ral"),
            allowedCategories = setOf(ItemCategory.WEAPON_SWORD, ItemCategory.WEAPON_AXE), reqLevel = 59,
            bonusStats = ItemStats(minDamage = 340, maxDamage = 380, ias = 35, deadlyStrike = 20, lifeLeech = 8),
            specialEffectNote = "Runeword (Eth + Tir + Lo + Mal + Ral): +340-380 flat damage melee apex."
        ),
        RunewordRecipe(
            id = "rw_enigma", name = "Enigma", runeSequence = listOf("Jah", "Ith", "Ber"),
            allowedCategories = setOf(ItemCategory.ARMOR), reqLevel = 65,
            bonusStats = ItemStats(allSkills = 2, frw = 45, strength = 55, maxLifePct = 10, damageReducePct = 8, magicFind = 85),
            specialEffectNote = "Runeword (Jah + Ith + Ber): Grants Teleport skill to any class + massive MF."
        )
    )

    // 3 Classic Multi-Piece Item Sets
    val setDefinitions: Map<String, SetBonusDefinition> = mapOf(
        "set_sigon" to SetBonusDefinition(
            setId = "set_sigon", setName = "Sigon's Complete Steel",
            twoPieceBonus = ItemStats(lifeLeech = 10, attackRating = 75),
            threePieceBonus = ItemStats(defense = 100, fireRes = 20),
            fullSetBonus = ItemStats(allSkills = 1, allRes = 20, ias = 20, life = 60),
            fullCount = 4
        ),
        "set_tal_rasha" to SetBonusDefinition(
            setId = "set_tal_rasha", setName = "Tal Rasha's Wrappings",
            twoPieceBonus = ItemStats(fcr = 20, magicFind = 45),
            threePieceBonus = ItemStats(allRes = 25, mana = 80),
            fullSetBonus = ItemStats(allSkills = 3, allRes = 40, life = 150, fcr = 25, magicFind = 65),
            fullCount = 4
        ),
        "set_immortal_king" to SetBonusDefinition(
            setId = "set_immortal_king", setName = "Immortal King",
            twoPieceBonus = ItemStats(attackRating = 150, strength = 20),
            threePieceBonus = ItemStats(crushingBlow = 25, allRes = 25),
            fullSetBonus = ItemStats(allSkills = 3, allRes = 45, life = 180, enhancedDamagePct = 120, ias = 25),
            fullCount = 4
        )
    )

    val setItems: List<SetItemTemplate> = listOf(
        // Sigon's
        SetItemTemplate("sigon_visor", "set_sigon", "Sigon's Visor", "great_helm", 6, ItemStats(defense = 25, mana = 30, attackRating = 60), 380),
        SetItemTemplate("sigon_shelter", "set_sigon", "Sigon's Shelter", "breast_plate", 6, ItemStats(enhancedDefensePct = 45, lightningRes = 30), 460),
        SetItemTemplate("sigon_guard", "set_sigon", "Sigon's Guard", "kite_shield", 6, ItemStats(allSkills = 1, blockChance = 20), 420),
        SetItemTemplate("sigon_gage", "set_sigon", "Sigon's Gage", "light_gauntlets", 6, ItemStats(strength = 10, attackRating = 40, ias = 15), 340),
        // Tal Rasha's
        SetItemTemplate("tal_orb", "set_tal_rasha", "Tal Rasha's Lidless Eye", "swirling_crystal", 28, ItemStats(allSkills = 2, fcr = 20, life = 57, mana = 77), 1850),
        SetItemTemplate("tal_mask", "set_tal_rasha", "Tal Rasha's Horadric Crest", "grim_helm", 28, ItemStats(lifeLeech = 10, manaLeech = 10, allRes = 15, life = 60, mana = 30), 1500),
        SetItemTemplate("tal_armor", "set_tal_rasha", "Tal Rasha's Guardianship", "mesh_armor", 36, ItemStats(defense = 240, fireRes = 40, coldRes = 40, lightningRes = 40, magicFind = 88), 2600),
        SetItemTemplate("tal_amulet", "set_tal_rasha", "Tal Rasha's Adjudication", "amulet", 32, ItemStats(allSkills = 2, life = 50, mana = 42, lightningRes = 33), 2400),
        // Immortal King
        SetItemTemplate("ik_will", "set_immortal_king", "Immortal King's Will", "great_helm", 24, ItemStats(defense = 110, magicFind = 37, allSkills = 1), 1300),
        SetItemTemplate("ik_soul_cage", "set_immortal_king", "Immortal King's Soul Cage", "archon_plate", 42, ItemStats(defense = 280, poisonRes = 50, allSkills = 2), 2900),
        SetItemTemplate("ik_forge", "set_immortal_king", "Immortal King's Forge", "light_gauntlets", 24, ItemStats(strength = 20, dexterity = 20, ias = 20), 1250),
        SetItemTemplate("ik_pillar", "set_immortal_king", "Immortal King's Pillar", "battle_boots", 24, ItemStats(frw = 40, life = 44, attackRating = 110), 1250)
    )

    // 16 Iconic Diablo II Unique Items
    val uniques: List<UniqueTemplate> = listOf(
        UniqueTemplate("u_shako", "Harlequin Crest", "shako", 34, ItemStats(allSkills = 2, life = 95, mana = 95, damageReducePct = 10, magicFind = 50), 3200, "Legendary emerald cap sought by every hero."),
        UniqueTemplate("u_soj", "The Stone of Jordan", "ring", 24, ItemStats(allSkills = 1, mana = 35, maxManaPct = 25, lightningDamageMin = 1, lightningDamageMax = 12), 4500, "Iconic +1 All Skills & +25% Max Mana ring."),
        UniqueTemplate("u_vipermagi", "Skin of the Vipermagi", "serpentskin_armor", 20, ItemStats(allSkills = 1, fcr = 30, allRes = 30, enhancedDefensePct = 120), 2100, "Premier caster armor with FCR and All Res."),
        UniqueTemplate("u_shaftstop", "Shaftstop", "mesh_armor", 24, ItemStats(enhancedDefensePct = 190, damageReducePct = 30, life = 60), 2200, "Massive 30% physical damage reduction."),
        UniqueTemplate("u_wartrav", "War Traveler", "battle_boots", 28, ItemStats(frw = 25, minDamage = 15, maxDamage = 25, strength = 10, vitality = 10, magicFind = 45), 2400, "Adds flat damage and high Magic Find."),
        UniqueTemplate("u_magefist", "Magefist", "light_gauntlets", 14, ItemStats(fcr = 20, manaRegenPct = 25, fireDamageMin = 4, fireDamageMax = 10, allSkills = 1), 1200, "Caster gauntlets boosting FCR and mana recovery."),
        UniqueTemplate("u_arachnid", "Arachnid Mesh", "spiderweb_sash", 42, ItemStats(allSkills = 1, fcr = 20, maxManaPct = 10, beltSlots = 12), 3800, "Endgame +1 All Skills & +20% FCR belt."),
        UniqueTemplate("u_windforce", "Windforce", "hydra_bow", 44, ItemStats(enhancedDamagePct = 240, ias = 20, manaLeech = 8, strength = 10, dexterity = 5), 4200, "Legendary knockback elite bow."),
        UniqueTemplate("u_oculus", "The Oculus", "swirling_crystal", 28, ItemStats(allSkills = 3, fcr = 30, allRes = 20, vitality = 20, energy = 20, magicFind = 50), 3400, "+3 Skills orb brimming with MF and FCR."),
        UniqueTemplate("u_titans", "Titan's Revenge", "ceremonial_javelin", 24, ItemStats(allSkills = 2, enhancedDamagePct = 180, frw = 30, lifeLeech = 8, strength = 20, dexterity = 20), 2800, "Replenishing lightning javelin of legend."),
        UniqueTemplate("u_hoz", "Herald of Zakarum", "gilded_shield", 28, ItemStats(allSkills = 2, enhancedDefensePct = 170, blockChance = 20, strength = 20, vitality = 20, allRes = 35), 3400, "Sacred Zakarum shield with massive resistances."),
        UniqueTemplate("u_vampgaze", "Vampire Gaze", "grim_helm", 26, ItemStats(lifeLeech = 8, manaLeech = 8, damageReducePct = 18, coldDamageMin = 6, coldDamageMax = 22), 2300, "Dual-leech battle helm."),
        UniqueTemplate("u_ravenfrost", "Raven Frost", "ring", 22, ItemStats(dexterity = 18, attackRating = 185, mana = 40, coldRes = 25, coldDamageMin = 15, coldDamageMax = 45), 2500, "Cannot Be Frozen + huge Dexterity & AR."),
        UniqueTemplate("u_maras", "Mara's Kaleidoscope", "amulet", 36, ItemStats(allSkills = 2, allRes = 28, strength = 5, dexterity = 5, vitality = 5, energy = 5), 3900, "Prismatic +2 All Skills amulet."),
        UniqueTemplate("u_gheeds", "Gheed's Fortune", "grand_charm", 28, ItemStats(magicFind = 38, goldFind = 110), 2800, "Unique Grand Charm boosting loot & gold."),
        UniqueTemplate("u_annihilus", "Annihilus", "small_charm", 45, ItemStats(allSkills = 1, strength = 15, dexterity = 15, vitality = 15, energy = 15, allRes = 18), 5500, "Mythic demonic Small Charm of raw power.")
    )

    // 7 Gem Types x 5 Quality Tiers
    val gemTypes = listOf("Ruby", "Sapphire", "Emerald", "Topaz", "Diamond", "Amethyst", "Skull")
    val gemQualities = listOf("Chipped", "Flawed", "Regular", "Flawless", "Perfect")

    fun createGem(gemType: String, qualityTier: Int, id: String): GameItem {
        val tier = qualityTier.coerceIn(1, 5)
        val qLabel = gemQualities[tier - 1]
        val fullName = if (tier == 3) gemType else "$qLabel $gemType"
        val scale = tier * tier
        val stats = when (gemType) {
            "Ruby" -> ItemStats(life = 8 + scale * 3, fireRes = 8 + tier * 5, fireDamageMin = tier * 2, fireDamageMax = tier * 5)
            "Sapphire" -> ItemStats(mana = 8 + scale * 3, coldRes = 8 + tier * 5, coldDamageMin = tier * 2, coldDamageMax = tier * 4)
            "Emerald" -> ItemStats(dexterity = 2 + tier * 2, poisonRes = 8 + tier * 5, poisonDamage = tier * 10)
            "Topaz" -> ItemStats(magicFind = 6 + tier * 5, lightningRes = 8 + tier * 5, lightningDamageMin = 1, lightningDamageMax = tier * 9)
            "Diamond" -> ItemStats(allRes = 4 + tier * 3, attackRating = 15 + tier * 15)
            "Amethyst" -> ItemStats(strength = 2 + tier * 2, defense = 10 + tier * 10, attackRating = 12 + tier * 12)
            else -> ItemStats(lifeLeech = tier, manaLeech = tier, lifeRegen = tier * 2, manaRegenPct = tier * 6)
        }
        return GameItem(
            id = id,
            baseId = "gem_${gemType.lowercase()}_$tier",
            name = fullName,
            baseName = fullName,
            category = ItemCategory.GEM,
            rarity = ItemRarity.GEM,
            itemLevel = tier * 10,
            identified = true,
            stats = stats,
            goldValue = 35 * scale,
            qualityTier = tier,
            gemType = gemType,
            specialEffectNote = "Socket into gear or transmute 3 identical gems in Horadric Cube."
        )
    }

    fun createRune(runeNumber: Int, id: String): GameItem {
        val tpl = runeByNumber[runeNumber.coerceIn(1, 33)] ?: runes.first()
        return GameItem(
            id = id,
            baseId = "rune_${tpl.name.lowercase()}",
            name = "${tpl.name} Rune (#${tpl.number})",
            baseName = "${tpl.name} Rune",
            category = ItemCategory.RUNE,
            rarity = ItemRarity.RUNE,
            itemLevel = tpl.reqLevel,
            identified = true,
            stats = tpl.stats.copy(reqLevel = tpl.reqLevel),
            goldValue = tpl.goldValue,
            qualityTier = tpl.number,
            runeNumber = tpl.number,
            specialEffectNote = "${tpl.note} | Combine 3 in Horadric Cube or build Runewords."
        )
    }

    fun createPotion(category: ItemCategory, id: String, tier: Int = 1): GameItem {
        val clamped = tier.coerceIn(1, 4)
        val (name, gold) = when (category) {
            ItemCategory.POTION_HEALTH -> when (clamped) {
                1 -> "Minor Health Potion" to 25
                2 -> "Light Health Potion" to 60
                3 -> "Greater Health Potion" to 140
                else -> "Super Health Potion" to 300
            }
            ItemCategory.POTION_MANA -> when (clamped) {
                1 -> "Minor Mana Potion" to 30
                2 -> "Light Mana Potion" to 70
                3 -> "Greater Mana Potion" to 160
                else -> "Super Mana Potion" to 340
            }
            ItemCategory.POTION_REJUV -> "Rejuvenation Potion" to 220
            ItemCategory.POTION_FULL_REJUV -> "Full Rejuvenation Potion" to 550
            else -> "Health Potion" to 25
        }
        return GameItem(
            id = id,
            baseId = "${category.name.lowercase()}_$clamped",
            name = name,
            baseName = name,
            category = category,
            rarity = ItemRarity.CONSUMABLE,
            identified = true,
            goldValue = gold,
            qualityTier = clamped
        )
    }

    fun createWirtsLeg(id: String): GameItem = GameItem(
        id = id,
        baseId = "wirts_leg",
        name = "Wirt's Leg",
        baseName = "Wirt's Leg",
        category = ItemCategory.QUEST_ITEM,
        rarity = ItemRarity.QUEST,
        identified = true,
        stats = ItemStats(minDamage = 2, maxDamage = 8),
        goldValue = 1,
        specialEffectNote = "Transmute with a Town Portal Scroll in Act I Rogue Encampment to open the Secret Cow Level!"
    )
}
