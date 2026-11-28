package com.denberg28.buildmaker.domain

import com.denberg28.buildmaker.content.ItemCatalog
import com.denberg28.buildmaker.model.GameItem
import com.denberg28.buildmaker.model.ItemCategory
import com.denberg28.buildmaker.model.ItemRarity
import kotlin.random.Random

// Crafting — Horadric Cube transmutation & Runeword socketing result
data class CubeTransmuteResult(
    val success: Boolean,
    val message: String,
    val outputItems: List<GameItem> = emptyList(),
    val opensCowPortal: Boolean = false
)

data class SocketInsertResult(
    val success: Boolean,
    val message: String,
    val updatedItem: GameItem? = null,
    val runewordActivated: String? = null
)

// Crafting — Authoritative Horadric Cube recipes & authentic Runeword socket engine
// Runewords activate ONLY in Normal/Superior non-magic bases with the EXACT rune count and order.
object HoradricCubeEngine {

    fun socketItem(target: GameItem, insertable: GameItem): SocketInsertResult {
        if (!target.identified) {
            return SocketInsertResult(false, "Identify ${target.displayTitle} before socketing.")
        }
        if (target.openSockets <= 0) {
            return SocketInsertResult(false, "${target.name} has no open sockets.")
        }
        if (insertable.category != ItemCategory.RUNE && insertable.category != ItemCategory.GEM) {
            return SocketInsertResult(false, "Only Runes and Gems can be inserted into sockets.")
        }

        val newSocketsList = target.socketedItems + insertable
        var updated = target.copy(socketedItems = newSocketsList)

        // Check Runeword activation when all sockets are filled with Runes in a Normal/Superior base
        val eligibleForRuneword = (target.rarity == ItemRarity.NORMAL || target.rarity == ItemRarity.SUPERIOR) &&
            target.runewordId == null &&
            newSocketsList.size == target.sockets &&
            newSocketsList.all { it.category == ItemCategory.RUNE }

        if (eligibleForRuneword) {
            val insertedNames = newSocketsList.map { rune ->
                ItemCatalog.runeByNumber[rune.runeNumber]?.name ?: rune.baseName.removeSuffix(" Rune")
            }
            val matchedRecipe = ItemCatalog.runewords.firstOrNull { rw ->
                rw.runeSequence == insertedNames && target.category in rw.allowedCategories
            }
            if (matchedRecipe != null) {
                val combinedStats = updated.stats + matchedRecipe.bonusStats
                updated = updated.copy(
                    name = "${matchedRecipe.name} (${updated.baseName})",
                    rarity = ItemRarity.UNIQUE,
                    runewordId = matchedRecipe.id,
                    stats = combinedStats.copy(reqLevel = maxOf(combinedStats.reqLevel, matchedRecipe.reqLevel)),
                    goldValue = (updated.goldValue * 5).coerceAtLeast(1800),
                    specialEffectNote = matchedRecipe.specialEffectNote
                )
                return SocketInsertResult(
                    success = true,
                    message = "Runeword forged: ${matchedRecipe.name}!",
                    updatedItem = updated,
                    runewordActivated = matchedRecipe.name
                )
            }
        }

        return SocketInsertResult(
            success = true,
            message = "Socketed ${insertable.name} into ${target.name}.",
            updatedItem = updated
        )
    }

    fun transmute(
        items: List<GameItem>,
        inActOneTown: Boolean,
        rng: Random = Random.Default
    ): CubeTransmuteResult {
        if (items.isEmpty()) {
            return CubeTransmuteResult(false, "Place items into the Horadric Cube to transmute.")
        }

        // 1. Secret Cow Level: Wirt's Leg + Scroll of Town Portal in Act I Town
        if (items.size == 2 &&
            items.any { it.baseId == "wirts_leg" } &&
            items.any { it.category == ItemCategory.SCROLL_TP }
        ) {
            return if (inActOneTown) {
                CubeTransmuteResult(
                    success = true,
                    message = "A crimson portal tears open to The Secret Cow Level!",
                    outputItems = emptyList(),
                    opensCowPortal = true
                )
            } else {
                CubeTransmuteResult(
                    success = false,
                    message = "You must transmute Wirt's Leg + Town Portal Scroll in Act I Rogue Encampment!"
                )
            }
        }

        // 2. 3 Identical Gems -> Next Quality Tier Gem
        if (items.size == 3 && items.all { it.category == ItemCategory.GEM }) {
            val first = items.first()
            if (items.all { it.gemType == first.gemType && it.qualityTier == first.qualityTier }) {
                if (first.qualityTier >= 5) {
                    return CubeTransmuteResult(false, "${first.name} is already Perfect quality.")
                }
                val upgraded = ItemCatalog.createGem(first.gemType, first.qualityTier + 1, LootGenerator.newId())
                return CubeTransmuteResult(true, "Transmuted into ${upgraded.name}!", listOf(upgraded))
            }
        }

        // 3. 3 Identical Runes -> Next Tier Rune (El..Zod)
        if (items.size == 3 && items.all { it.category == ItemCategory.RUNE }) {
            val first = items.first()
            if (items.all { it.runeNumber == first.runeNumber }) {
                if (first.runeNumber >= 33) {
                    return CubeTransmuteResult(false, "Zod Rune (#33) is the highest rune.")
                }
                val upgraded = ItemCatalog.createRune(first.runeNumber + 1, LootGenerator.newId())
                return CubeTransmuteResult(true, "Upgraded 3x ${first.baseName} into ${upgraded.name}!", listOf(upgraded))
            }
        }

        // 4. 3 Rejuvenation Potions -> 1 Full Rejuvenation Potion
        if (items.size == 3 && items.all { it.category == ItemCategory.POTION_REJUV }) {
            val full = ItemCatalog.createPotion(ItemCategory.POTION_FULL_REJUV, LootGenerator.newId(), 4)
            return CubeTransmuteResult(true, "Transmuted into Full Rejuvenation Potion!", listOf(full))
        }

        // 5. 3 Health + 3 Mana + 1 Gem -> Rejuvenation (or Full if Perfect Gem)
        if (items.size == 7 &&
            items.count { it.category == ItemCategory.POTION_HEALTH } == 3 &&
            items.count { it.category == ItemCategory.POTION_MANA } == 3 &&
            items.count { it.category == ItemCategory.GEM } == 1
        ) {
            val gem = items.first { it.category == ItemCategory.GEM }
            val cat = if (gem.qualityTier >= 5) ItemCategory.POTION_FULL_REJUV else ItemCategory.POTION_REJUV
            val pot = ItemCatalog.createPotion(cat, LootGenerator.newId(), 4)
            return CubeTransmuteResult(true, "Brewed ${pot.name}!", listOf(pot))
        }

        // 6. Reroll Magic/Rare/Charm + 3 Perfect Gems
        if (items.size == 4 &&
            items.count { it.category == ItemCategory.GEM && it.qualityTier == 5 } == 3
        ) {
            val target = items.firstOrNull { it.category != ItemCategory.GEM }
            if (target != null && (target.rarity == ItemRarity.MAGIC || target.rarity == ItemRarity.RARE || target.rarity == ItemRarity.CHARM)) {
                val base = ItemCatalog.baseById[target.baseId]
                if (base != null) {
                    val rerolled = if (target.rarity == ItemRarity.RARE) {
                        LootGenerator.rollRareItem(base, target.itemLevel, rng).copy(identified = true)
                    } else {
                        LootGenerator.rollMagicItem(base, target.itemLevel, rng).copy(identified = true)
                    }
                    return CubeTransmuteResult(true, "Rerolled into ${rerolled.name}!", listOf(rerolled))
                }
            }
        }

        // 7. Add Sockets to Normal Base: Normal Weapon/Armor + Ral + Amn + Perfect Amethyst
        if (items.size == 4) {
            val baseItem = items.firstOrNull {
                (it.rarity == ItemRarity.NORMAL || it.rarity == ItemRarity.SUPERIOR) &&
                    it.sockets == 0 && (it.category.isWeapon || it.category.isArmorPiece)
            }
            val hasRal = items.any { it.category == ItemCategory.RUNE && it.runeNumber == 8 }
            val hasAmn = items.any { it.category == ItemCategory.RUNE && it.runeNumber == 11 }
            val hasPerfAmethyst = items.any { it.category == ItemCategory.GEM && it.gemType == "Amethyst" && it.qualityTier == 5 }
            if (baseItem != null && hasRal && hasAmn && hasPerfAmethyst) {
                val maxSock = ItemCatalog.baseById[baseItem.baseId]?.maxSockets ?: 2
                if (maxSock > 0) {
                    val rolledSockets = rng.nextInt(1, maxSock + 1)
                    val socketedBase = baseItem.copy(
                        sockets = rolledSockets,
                        name = "${baseItem.baseName} [$rolledSockets]",
                        specialEffectNote = "Horadric Cube punched $rolledSockets sockets."
                    )
                    return CubeTransmuteResult(true, "Added $rolledSockets sockets to ${baseItem.baseName}!", listOf(socketedBase))
                }
            }
        }

        return CubeTransmuteResult(
            success = false,
            message = "No matching Horadric recipe. Try: 3 identical Gems, 3 identical Runes, 3 Rejuvs, Gear + 3 Perfect Gems, or Wirt's Leg + TP Scroll in Act I."
        )
    }

    val recipeGuideLines: List<String> = listOf(
        "3x Identical Gems -> Upgrade Gem Quality (Chipped -> Perfect)",
        "3x Identical Runes -> Upgrade to Next Rune Tier (El #1 -> Zod #33)",
        "3x Rejuvenation Potions -> 1x Full Rejuvenation Potion",
        "3x Health + 3x Mana + 1x Gem -> Rejuvenation (Perfect Gem -> Full Rejuv)",
        "Magic/Rare/Charm + 3x Perfect Gems -> Reroll Item Affixes",
        "Unsocketed Normal Gear + Ral + Amn + Perfect Amethyst -> Punch 1-6 Sockets",
        "Wirt's Leg + Scroll of Town Portal (in Act I Town) -> Open Secret Cow Level!"
    )
}
