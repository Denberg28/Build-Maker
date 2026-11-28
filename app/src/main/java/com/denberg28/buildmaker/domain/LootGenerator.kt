package com.denberg28.buildmaker.domain

import com.denberg28.buildmaker.content.AffixTemplate
import com.denberg28.buildmaker.content.BaseItemTemplate
import com.denberg28.buildmaker.content.ItemCatalog
import com.denberg28.buildmaker.content.SkillCatalog
import com.denberg28.buildmaker.content.WorldCatalog
import com.denberg28.buildmaker.model.Difficulty
import com.denberg28.buildmaker.model.EquipSlot
import com.denberg28.buildmaker.model.GameItem
import com.denberg28.buildmaker.model.HeroClass
import com.denberg28.buildmaker.model.HeroSave
import com.denberg28.buildmaker.model.ItemCategory
import com.denberg28.buildmaker.model.ItemRarity
import com.denberg28.buildmaker.model.ItemStats
import com.denberg28.buildmaker.model.QuestProgress
import com.denberg28.buildmaker.model.QuestStatus
import java.util.UUID
import kotlin.random.Random

// Loot — Authoritative Diablo II loot generator with Magic Find diminishing returns
// Edit UNIQUE_BASE_CHANCE / SET_BASE_CHANCE / RUNE_DROP_CHANCE here to tune drop generosity.
object LootGenerator {

    private const val UNIQUE_BASE_CHANCE = 0.035
    private const val SET_BASE_CHANCE = 0.06
    private const val RARE_BASE_CHANCE = 0.16
    private const val MAGIC_BASE_CHANCE = 0.42

    // Authentic Diablo II MF diminishing returns formula: effectiveMF = (mf * factor) / (mf + factor)
    fun effectiveMagicFind(rawMf: Int, factor: Int): Double {
        if (rawMf <= 0) return 0.0
        return (rawMf.toDouble() * factor.toDouble()) / (rawMf.toDouble() + factor.toDouble())
    }

    fun rollMonsterLoot(
        monsterLevel: Int,
        difficulty: Difficulty,
        magicFindPct: Int,
        isElite: Boolean,
        isBoss: Boolean,
        rng: Random = Random.Default
    ): List<GameItem> {
        val drops = mutableListOf<GameItem>()
        val dropRolls = when {
            isBoss -> 4
            isElite -> 2
            else -> if (rng.nextDouble() < 0.48) 1 else 0
        }

        val effectiveLevel = (monsterLevel + difficulty.monsterLevelBonus / 2).coerceIn(1, 85)
        repeat(dropRolls) {
            val roll = rng.nextDouble()
            val item = when {
                roll < 0.18 -> generatePotionOrScroll(effectiveLevel, rng)
                roll < 0.28 -> generateRuneDrop(effectiveLevel, isBoss, rng)
                roll < 0.37 -> generateGemDrop(effectiveLevel, rng)
                else -> generateEquipmentOrCharm(
                    itemLevel = effectiveLevel,
                    magicFindPct = magicFindPct + (if (isBoss) 160 else if (isElite) 65 else 0),
                    forceAtLeastMagic = isBoss || isElite,
                    rng = rng
                )
            }
            drops.add(item)
        }
        return drops
    }

    fun generateEquipmentOrCharm(
        itemLevel: Int,
        magicFindPct: Int,
        forceAtLeastMagic: Boolean = false,
        preferredBase: BaseItemTemplate? = null,
        rng: Random = Random.Default
    ): GameItem {
        val eligibleBases = ItemCatalog.baseItems.filter { it.minLevel <= itemLevel + 4 }
        val base = preferredBase ?: eligibleBases.random(rng)

        val uniqueChance = UNIQUE_BASE_CHANCE * (1.0 + effectiveMagicFind(magicFindPct, 250) / 100.0)
        val setChance = SET_BASE_CHANCE * (1.0 + effectiveMagicFind(magicFindPct, 500) / 100.0)
        val rareChance = RARE_BASE_CHANCE * (1.0 + effectiveMagicFind(magicFindPct, 600) / 100.0)
        val magicChance = MAGIC_BASE_CHANCE * (1.0 + magicFindPct / 100.0)

        val rarityRoll = rng.nextDouble()

        // Try Unique
        if (rarityRoll < uniqueChance) {
            val candidates = ItemCatalog.uniques.filter { it.minDropLevel <= itemLevel + 5 }
            if (candidates.isNotEmpty()) {
                val u = candidates.random(rng)
                val uBase = ItemCatalog.baseById[u.baseId] ?: base
                return GameItem(
                    id = newId(),
                    baseId = uBase.id,
                    name = u.name,
                    baseName = uBase.name,
                    category = uBase.category,
                    rarity = ItemRarity.UNIQUE,
                    itemLevel = itemLevel,
                    identified = false,
                    sockets = if (uBase.maxSockets >= 1 && rng.nextDouble() < 0.15) 1 else 0,
                    uniqueId = u.id,
                    durability = uBase.baseDurability,
                    maxDurability = uBase.baseDurability,
                    stats = uBase.stats + u.bonusStats,
                    goldValue = u.goldValue,
                    qualityTier = uBase.qualityTier,
                    specialEffectNote = u.specialEffectNote
                )
            }
        }

        // Try Set
        if (rarityRoll < uniqueChance + setChance) {
            val candidates = ItemCatalog.setItems.filter { it.minDropLevel <= itemLevel + 5 }
            if (candidates.isNotEmpty()) {
                val s = candidates.random(rng)
                val sBase = ItemCatalog.baseById[s.baseId] ?: base
                val setName = ItemCatalog.setDefinitions[s.setId]?.setName ?: "Ancient Set"
                return GameItem(
                    id = newId(),
                    baseId = sBase.id,
                    name = s.name,
                    baseName = sBase.name,
                    category = sBase.category,
                    rarity = ItemRarity.SET,
                    itemLevel = itemLevel,
                    identified = false,
                    setId = s.setId,
                    durability = sBase.baseDurability,
                    maxDurability = sBase.baseDurability,
                    stats = sBase.stats + s.bonusStats,
                    goldValue = s.goldValue,
                    qualityTier = sBase.qualityTier,
                    specialEffectNote = "Set: $setName"
                )
            }
        }

        // Try Rare (not for charms unless unique)
        if (!base.category.isCharm && rarityRoll < uniqueChance + setChance + rareChance) {
            return rollRareItem(base, itemLevel, rng)
        }

        // Try Magic (or force magic for charms / elites / bosses)
        if (forceAtLeastMagic || base.category.isCharm || rarityRoll < uniqueChance + setChance + rareChance + magicChance) {
            return rollMagicItem(base, itemLevel, rng)
        }

        // Normal / Superior / Socketed / Ethereal base item (ideal for Runewords!)
        val isSuperior = rng.nextDouble() < 0.25
        val isEthereal = (base.category.isWeapon || base.category.isArmorPiece) && rng.nextDouble() < 0.08
        val sockets = if (base.maxSockets > 0 && rng.nextDouble() < 0.52) {
            rng.nextInt(1, base.maxSockets + 1)
        } else 0

        var stats = base.stats
        if (isSuperior) {
            stats = if (base.category.isWeapon) {
                stats.copy(enhancedDamagePct = stats.enhancedDamagePct + rng.nextInt(8, 16))
            } else {
                stats.copy(enhancedDefensePct = stats.enhancedDefensePct + rng.nextInt(8, 16))
            }
        }
        val prefix = buildString {
            if (isEthereal) append("Ethereal ")
            if (isSuperior) append("Superior ")
        }
        val socketTag = if (sockets > 0) " [$sockets]" else ""

        return GameItem(
            id = newId(),
            baseId = base.id,
            name = "$prefix${base.name}$socketTag",
            baseName = base.name,
            category = base.category,
            rarity = if (isSuperior) ItemRarity.SUPERIOR else ItemRarity.NORMAL,
            itemLevel = itemLevel,
            identified = true,
            ethereal = isEthereal,
            sockets = sockets,
            durability = base.baseDurability,
            maxDurability = base.baseDurability,
            stats = stats,
            goldValue = (base.baseGoldValue * (1.0 + sockets * 0.2)).toInt(),
            qualityTier = base.qualityTier,
            specialEffectNote = if (sockets >= 2) "Socketed base: eligible for Runewords or Gems." else ""
        )
    }

    fun rollMagicItem(base: BaseItemTemplate, itemLevel: Int, rng: Random = Random.Default): GameItem {
        val prefixes = eligibleAffixes(ItemCatalog.prefixes, base.category, itemLevel)
        val suffixes = eligibleAffixes(ItemCatalog.suffixes, base.category, itemLevel)
        val pickPrefix = prefixes.isNotEmpty() && (suffixes.isEmpty() || rng.nextDouble() < 0.72)
        val pickSuffix = suffixes.isNotEmpty() && (!pickPrefix || rng.nextDouble() < 0.72)

        val p = if (pickPrefix) prefixes.random(rng) else null
        val s = if (pickSuffix) suffixes.random(rng) else null

        var totalStats = base.stats
        if (p != null) totalStats += p.stats
        if (s != null) totalStats += s.stats

        val fullName = buildString {
            if (p != null) append("${p.label} ")
            append(base.name)
            if (s != null) append(" ${s.label}")
        }

        return GameItem(
            id = newId(),
            baseId = base.id,
            name = fullName,
            baseName = base.name,
            category = base.category,
            rarity = if (base.category.isCharm) ItemRarity.CHARM else ItemRarity.MAGIC,
            itemLevel = itemLevel,
            identified = false,
            sockets = if (base.maxSockets >= 2 && rng.nextDouble() < 0.14) rng.nextInt(1, 3) else 0,
            durability = base.baseDurability,
            maxDurability = base.baseDurability,
            stats = totalStats,
            goldValue = (base.baseGoldValue * 2.2).toInt().coerceAtLeast(60),
            qualityTier = base.qualityTier,
            specialEffectNote = if (base.category.isCharm) "Passive Charm: Keep in Inventory for stats." else ""
        )
    }

    fun rollRareItem(base: BaseItemTemplate, itemLevel: Int, rng: Random = Random.Default): GameItem {
        val prefixes = eligibleAffixes(ItemCatalog.prefixes, base.category, itemLevel).shuffled(rng)
        val suffixes = eligibleAffixes(ItemCatalog.suffixes, base.category, itemLevel).shuffled(rng)
        val chosen = prefixes.take(rng.nextInt(1, 4)) + suffixes.take(rng.nextInt(2, 4))

        var totalStats = base.stats
        chosen.forEach { totalStats += it.stats }

        val rareName = "${ItemCatalog.rareFirstWords.random(rng)} ${ItemCatalog.rareSecondWords.random(rng)}"
        return GameItem(
            id = newId(),
            baseId = base.id,
            name = "$rareName (${base.name})",
            baseName = base.name,
            category = base.category,
            rarity = ItemRarity.RARE,
            itemLevel = itemLevel,
            identified = false,
            sockets = if (base.maxSockets >= 2 && rng.nextDouble() < 0.18) rng.nextInt(1, 3) else 0,
            durability = base.baseDurability,
            maxDurability = base.baseDurability,
            stats = totalStats,
            goldValue = (base.baseGoldValue * 4.5).toInt().coerceAtLeast(160),
            qualityTier = base.qualityTier
        )
    }

    fun generateRuneDrop(areaLevel: Int, isBoss: Boolean, rng: Random = Random.Default): GameItem {
        // Higher area levels unlock higher runes (up to Zod #33 in Hell)
        val maxRune = ((areaLevel / 2.3).toInt() + (if (isBoss) 4 else 1)).coerceIn(3, 33)
        // Weighted toward lower/mid runes while keeping High Runes excitingly possible
        val bias = rng.nextDouble() * rng.nextDouble()
        val runeNum = (1 + (bias * maxRune).toInt()).coerceIn(1, maxRune)
        return ItemCatalog.createRune(runeNum, newId())
    }

    fun generateGemDrop(areaLevel: Int, rng: Random = Random.Default): GameItem {
        val maxTier = when {
            areaLevel >= 45 -> 5
            areaLevel >= 30 -> 4
            areaLevel >= 18 -> 3
            areaLevel >= 8 -> 2
            else -> 1
        }
        val tier = rng.nextInt(1, maxTier + 1)
        val gemType = ItemCatalog.gemTypes.random(rng)
        return ItemCatalog.createGem(gemType, tier, newId())
    }

    fun generatePotionOrScroll(areaLevel: Int, rng: Random = Random.Default): GameItem {
        val tier = when {
            areaLevel >= 36 -> 4
            areaLevel >= 20 -> 3
            areaLevel >= 9 -> 2
            else -> 1
        }
        val roll = rng.nextDouble()
        return when {
            roll < 0.42 -> ItemCatalog.createPotion(ItemCategory.POTION_HEALTH, newId(), tier)
            roll < 0.78 -> ItemCatalog.createPotion(ItemCategory.POTION_MANA, newId(), tier)
            roll < 0.88 -> ItemCatalog.createPotion(ItemCategory.POTION_REJUV, newId(), tier)
            roll < 0.94 -> GameItem(newId(), "scroll_tp", "Scroll of Town Portal", "Scroll of Town Portal", ItemCategory.SCROLL_TP, ItemRarity.CONSUMABLE, goldValue = 50)
            else -> GameItem(newId(), "scroll_id", "Scroll of Identify", "Scroll of Identify", ItemCategory.SCROLL_ID, ItemRarity.CONSUMABLE, goldValue = 40)
        }
    }

    fun gambleItem(heroLevel: Int, category: ItemCategory, rng: Random = Random.Default): GameItem {
        val candidates = ItemCatalog.baseItems.filter { it.category == category && it.minLevel <= heroLevel + 6 }
            .ifEmpty { ItemCatalog.baseItems.filter { it.category == category } }
        val base = candidates.random(rng)
        val rolledLevel = (heroLevel + rng.nextInt(-3, 5)).coerceIn(1, 85)
        return generateEquipmentOrCharm(
            itemLevel = rolledLevel,
            magicFindPct = 140,
            forceAtLeastMagic = true,
            preferredBase = base,
            rng = rng
        ).copy(identified = true)
    }

    fun generateVendorStock(heroLevel: Int, act: Int, rng: Random = Random.Default): List<GameItem> {
        val stock = mutableListOf<GameItem>()
        val targetLevel = (heroLevel + act * 2).coerceIn(2, 65)
        // Always include socketed runeword-friendly bases plus magic gear
        val socketBases = listOf("crystal_sword", "breast_plate", "mage_plate", "kite_shield", "flail", "short_staff", "great_helm")
        socketBases.take(3).forEach { baseId ->
            val tpl = ItemCatalog.baseById[baseId] ?: return@forEach
            val sockets = tpl.maxSockets.coerceAtMost(4).coerceAtLeast(2)
            stock.add(
                GameItem(
                    id = newId(),
                    baseId = tpl.id,
                    name = "${tpl.name} [$sockets]",
                    baseName = tpl.name,
                    category = tpl.category,
                    rarity = ItemRarity.NORMAL,
                    itemLevel = targetLevel,
                    identified = true,
                    sockets = sockets,
                    durability = tpl.baseDurability,
                    maxDurability = tpl.baseDurability,
                    stats = tpl.stats,
                    goldValue = tpl.baseGoldValue * 2,
                    qualityTier = tpl.qualityTier,
                    specialEffectNote = "Runeword-ready $sockets-socket base."
                )
            )
        }
        repeat(6) {
            stock.add(
                generateEquipmentOrCharm(
                    itemLevel = targetLevel,
                    magicFindPct = 60,
                    forceAtLeastMagic = true,
                    rng = rng
                ).copy(identified = true)
            )
        }
        return stock
    }

    fun createNewHero(name: String, heroClass: HeroClass, hardcore: Boolean): HeroSave {
        val starterWeaponId = when (heroClass) {
            HeroClass.AMAZON -> "javelin"
            HeroClass.NECROMANCER -> "bone_wand"
            HeroClass.BARBARIAN -> "hand_axe"
            HeroClass.SORCERESS -> "short_staff"
            HeroClass.PALADIN -> "war_scepter"
        }
        val weaponBase = ItemCatalog.baseById.getValue(starterWeaponId)
        val armorBase = ItemCatalog.baseById.getValue("quilted_armor")
        val beltBase = ItemCatalog.baseById.getValue("sash")
        val shieldBase = ItemCatalog.baseById.getValue("buckler")

        val starterWeapon = GameItem(
            id = newId(), baseId = weaponBase.id, name = weaponBase.name, baseName = weaponBase.name,
            category = weaponBase.category, rarity = ItemRarity.NORMAL, identified = true,
            sockets = if (weaponBase.maxSockets > 0) 2 else 0,
            durability = weaponBase.baseDurability, maxDurability = weaponBase.baseDurability,
            stats = weaponBase.stats, goldValue = weaponBase.baseGoldValue
        )
        val starterArmor = GameItem(
            id = newId(), baseId = armorBase.id, name = "${armorBase.name} [2]", baseName = armorBase.name,
            category = armorBase.category, rarity = ItemRarity.NORMAL, identified = true, sockets = 2,
            durability = armorBase.baseDurability, maxDurability = armorBase.baseDurability,
            stats = armorBase.stats, goldValue = armorBase.baseGoldValue,
            specialEffectNote = "Try socketing Tal + Eth to craft the Stealth Runeword!"
        )
        val starterBelt = GameItem(
            id = newId(), baseId = beltBase.id, name = beltBase.name, baseName = beltBase.name,
            category = beltBase.category, rarity = ItemRarity.NORMAL, identified = true,
            durability = beltBase.baseDurability, maxDurability = beltBase.baseDurability,
            stats = beltBase.stats, goldValue = beltBase.baseGoldValue
        )

        val equipped = mutableMapOf(
            EquipSlot.MAIN_HAND to starterWeapon,
            EquipSlot.ARMOR to starterArmor,
            EquipSlot.BELT to starterBelt
        )
        if (heroClass == HeroClass.PALADIN || heroClass == HeroClass.BARBARIAN || heroClass == HeroClass.AMAZON) {
            equipped[EquipSlot.OFF_HAND] = GameItem(
                id = newId(), baseId = shieldBase.id, name = shieldBase.name, baseName = shieldBase.name,
                category = shieldBase.category, rarity = ItemRarity.NORMAL, identified = true,
                durability = shieldBase.baseDurability, maxDurability = shieldBase.baseDurability,
                stats = shieldBase.stats, goldValue = shieldBase.baseGoldValue
            )
        }

        val primarySkill = SkillCatalog.starterSkillId(heroClass)
        val secondarySkill = SkillCatalog.secondaryStarterSkillId(heroClass)
        val starterSkills = mutableMapOf(primarySkill to 1)
        val hotbar = mutableListOf(primarySkill)
        if (heroClass == HeroClass.PALADIN) {
            starterSkills[secondarySkill] = 1
        } else {
            starterSkills[secondarySkill] = 1
            hotbar.add(secondarySkill)
        }

        val belt = listOf(
            ItemCatalog.createPotion(ItemCategory.POTION_HEALTH, newId(), 1),
            ItemCatalog.createPotion(ItemCategory.POTION_HEALTH, newId(), 1),
            ItemCatalog.createPotion(ItemCategory.POTION_MANA, newId(), 1),
            ItemCatalog.createPotion(ItemCategory.POTION_REJUV, newId(), 1)
        )

        val starterInventory = listOf(
            ItemCatalog.createGem("Ruby", 1, newId()),
            ItemCatalog.createRune(7, newId()), // Tal Rune starter gift to teach socketing/Runewords
            ItemCatalog.createRune(5, newId())  // Eth Rune (Tal+Eth = Stealth!)
        )

        val initialQuests = WorldCatalog.quests.associate { q ->
            q.id to QuestProgress(
                questId = q.id,
                status = if (q.id == "q_den_of_evil") QuestStatus.ACTIVE else QuestStatus.LOCKED,
                currentCount = 0,
                targetCount = q.targetCount
            )
        }

        val now = System.currentTimeMillis()
        val rawHero = HeroSave(
            id = newId(),
            name = name.trim().ifBlank { heroClass.displayName },
            heroClass = heroClass,
            hardcore = hardcore,
            alive = true,
            difficulty = Difficulty.NORMAL,
            highestUnlockedDifficulty = Difficulty.NORMAL,
            level = 1,
            xp = 0L,
            gold = 250,
            unspentStatPoints = 0,
            unspentSkillPoints = 1,
            skillRanks = starterSkills,
            hotbarSkillIds = hotbar,
            activeAuraId = if (heroClass == HeroClass.PALADIN) "pal_might" else null,
            equipped = equipped,
            inventory = starterInventory,
            belt = belt,
            quests = initialQuests,
            unlockedWaypoints = setOf("act1_town"),
            currentZoneId = "act1_town",
            createdAtMs = now,
            updatedAtMs = now
        )
        val stats = StatCalculator.compute(rawHero)
        return rawHero.copy(
            currentHp = stats.maxLife,
            currentMana = stats.maxMana,
            currentStamina = stats.maxStamina
        )
    }

    private fun eligibleAffixes(list: List<AffixTemplate>, category: ItemCategory, itemLevel: Int): List<AffixTemplate> {
        return list.filter { affix ->
            affix.minLevel <= itemLevel + 2 && when {
                category.isWeapon -> affix.allowedWeapon
                category.isArmorPiece -> affix.allowedArmor
                category.isCharm -> affix.allowedCharm
                else -> affix.allowedJewelry
            }
        }
    }

    fun newId(): String = UUID.randomUUID().toString().take(12)
}
