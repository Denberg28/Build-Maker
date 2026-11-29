package com.denberg28.buildmaker.ui.modals

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.denberg28.buildmaker.content.ItemCatalog
import com.denberg28.buildmaker.content.SkillCatalog
import com.denberg28.buildmaker.content.SkillKind
import com.denberg28.buildmaker.content.WorldCatalog
import com.denberg28.buildmaker.domain.EquipmentAndCrafting
import com.denberg28.buildmaker.domain.HoradricCubeEngine
import com.denberg28.buildmaker.domain.StatCalculator
import com.denberg28.buildmaker.domain.WorldSnapshot
import com.denberg28.buildmaker.model.Difficulty
import com.denberg28.buildmaker.model.EquipSlot
import com.denberg28.buildmaker.model.GameItem
import com.denberg28.buildmaker.model.ItemCategory
import com.denberg28.buildmaker.model.ItemRarity
import com.denberg28.buildmaker.model.MercenaryType
import com.denberg28.buildmaker.model.QuestStatus
import com.denberg28.buildmaker.ui.state.ActiveModal
import com.denberg28.buildmaker.ui.state.GameUiState
import com.denberg28.buildmaker.ui.state.GameViewModel
import com.denberg28.buildmaker.ui.theme.GothicColors
import kotlin.math.roundToInt

// UI — Centered Non-Full-Screen Floating Gothic Pop-Up Host (never stretched edge-to-edge!)
@Composable
fun ActiveGameModalHost(
    modal: ActiveModal,
    state: GameUiState,
    snapshot: WorldSnapshot,
    viewModel: GameViewModel
) {
    val title = when (modal) {
        ActiveModal.CHARACTER -> "Character — ${snapshot.hero.name}"
        ActiveModal.INVENTORY -> "Inventory & Gear"
        ActiveModal.SKILLS -> "Skills — ${snapshot.hero.heroClass.displayName}"
        ActiveModal.QUESTS -> "Quests (Acts I–V)"
        ActiveModal.WAYPOINTS -> "Waypoints & Difficulty"
        ActiveModal.HORADRIC_CUBE -> "Horadric Cube"
        ActiveModal.FORGE -> "Forge Upgrade & Recycle"
        ActiveModal.TOWN_CAIN -> "Deckard Cain"
        ActiveModal.TOWN_HEALER -> "Healer & Potions"
        ActiveModal.TOWN_BLACKSMITH -> "Blacksmith (Buy / Sell / Repair)"
        ActiveModal.TOWN_GAMBLER -> "Gheed — Gamble"
        ActiveModal.TOWN_MERCENARY -> "Mercenary"
        ActiveModal.TOWN_STASH -> "Stash (Personal & Shared)"
        ActiveModal.NONE -> ""
    }

    // Dimmed backdrop; tapping outside dismisses cleanly
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x99000000))
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() }
            ) { viewModel.closeModal() },
        contentAlignment = Alignment.Center
    ) {
        // Floating centered gothic panel sized cleanly (never stretched across ultra-wide phones)
        Surface(
            color = Color(0xF5151218),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.5.dp, GothicColors.BorderGold),
            modifier = Modifier
                .fillMaxWidth(0.76f)
                .widthIn(min = 420.dp, max = 660.dp)
                .fillMaxHeight(0.84f)
                .clickable(
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() }
                ) { /* consume clicks inside modal */ }
        ) {
            Column(modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(title, style = MaterialTheme.typography.titleMedium, color = GothicColors.AccentGold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    CompactActionBtn("✕ Close", outlined = true) { viewModel.closeModal() }
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp), color = GothicColors.BorderGold.copy(alpha = 0.4f))

                Box(modifier = Modifier.weight(1f)) {
                    when (modal) {
                        ActiveModal.CHARACTER -> CharacterSheetContent(snapshot, viewModel)
                        ActiveModal.INVENTORY -> InventoryAndEquipContent(snapshot, viewModel)
                        ActiveModal.SKILLS -> SkillTreesContent(snapshot, viewModel)
                        ActiveModal.QUESTS -> QuestLogContent(snapshot, viewModel)
                        ActiveModal.WAYPOINTS -> WaypointsAndDifficultyContent(snapshot, viewModel)
                        ActiveModal.HORADRIC_CUBE -> HoradricCubeContent(snapshot, viewModel)
                        ActiveModal.FORGE -> ForgeAndRecycleContent(snapshot, viewModel)
                        ActiveModal.TOWN_CAIN -> TownCainContent(snapshot, viewModel)
                        ActiveModal.TOWN_HEALER -> TownHealerContent(snapshot, viewModel)
                        ActiveModal.TOWN_BLACKSMITH -> TownBlacksmithContent(state, snapshot, viewModel)
                        ActiveModal.TOWN_GAMBLER -> TownGamblerContent(snapshot, viewModel)
                        ActiveModal.TOWN_MERCENARY -> TownMercenaryContent(snapshot, viewModel)
                        ActiveModal.TOWN_STASH -> TownStashContent(state, snapshot, viewModel)
                        ActiveModal.NONE -> Unit
                    }
                }
            }
        }
    }
}

// ==================== CHARACTER SHEET ====================

@Composable
private fun CharacterSheetContent(snapshot: WorldSnapshot, viewModel: GameViewModel) {
    val h = snapshot.hero
    val d = snapshot.derived
    Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        LazyColumn(modifier = Modifier.weight(0.45f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            item {
                Text("Lv ${h.level} ${h.heroClass.displayName} • ${h.difficulty.displayName}", color = GothicColors.AccentGold, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                Text("Unspent Pts: ${h.unspentStatPoints} • ${h.gold}g • ${h.arcaneDust} Dust", style = MaterialTheme.typography.bodySmall)
            }
            item {
                SectionBox("Attributes") {
                    StatAllocRow("STR", h.baseStr, d.strength, h.unspentStatPoints > 0) { viewModel.spendStatPoint("STR") }
                    StatAllocRow("DEX", h.baseDex, d.dexterity, h.unspentStatPoints > 0) { viewModel.spendStatPoint("DEX") }
                    StatAllocRow("VIT", h.baseVit, d.vitality, h.unspentStatPoints > 0) { viewModel.spendStatPoint("VIT") }
                    StatAllocRow("ENE", h.baseEne, d.energy, h.unspentStatPoints > 0) { viewModel.spendStatPoint("ENE") }
                }
            }
        }

        LazyColumn(modifier = Modifier.weight(0.55f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            item {
                SectionBox("Combat Stats") {
                    KeyValRow("HP / MP", "${h.currentHp.roundToInt()}/${d.maxLife.roundToInt()}  |  ${h.currentMana.roundToInt()}/${d.maxMana.roundToInt()}")
                    KeyValRow("Weapon Dmg", "${d.weaponMinDamage.roundToInt()}–${d.weaponMaxDamage.roundToInt()} (+${d.elementalMinBonus.roundToInt()}–${d.elementalMaxBonus.roundToInt()})")
                    KeyValRow("AR / Defense", "${d.attackRating}  |  ${d.defense}")
                    KeyValRow("Block / Dodge / DR", "${d.blockChancePct}% / ${d.dodgeChancePct}% / ${d.damageReducePct}%")
                    KeyValRow("IAS / FCR / FRW", "+${d.ias}% / +${d.fcr}% / +${d.frw}%")
                    KeyValRow("CB / DS / Leech", "${d.crushingBlowPct}% / ${d.deadlyStrikePct}% / ${d.lifeLeechPct}%LL")
                    KeyValRow("MF / GF / +Skills", "+${d.magicFindPct}% / +${d.goldFindPct}% / +${d.allSkillsBonus}")
                }
            }
            item {
                SectionBox("Resistances (${h.difficulty.resistancePenalty}%)") {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        ResBadge("Fire", d.fireRes, Color(0xFFF97316))
                        ResBadge("Cold", d.coldRes, Color(0xFF38BDF8))
                        ResBadge("Light", d.lightningRes, Color(0xFFFDE047))
                        ResBadge("Pois", d.poisonRes, Color(0xFF4ADE80))
                    }
                }
            }
            if (d.activeSetSummary.isNotEmpty()) {
                item {
                    SectionBox("Active Sets") {
                        d.activeSetSummary.forEach { (setId, count) ->
                            val def = ItemCatalog.setDefinitions[setId]
                            if (def != null) Text("${def.setName}: $count/${def.fullCount}", color = GothicColors.RaritySet, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatAllocRow(name: String, base: Int, total: Int, canSpend: Boolean, onAdd: () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 1.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text("$name: $total ($base)", style = MaterialTheme.typography.bodySmall, color = GothicColors.ParchmentText)
        if (canSpend) {
            CompactActionBtn("+1", bg = GothicColors.LifeCrimson) { onAdd() }
        }
    }
}

@Composable
private fun ResBadge(label: String, value: Int, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, fontSize = 10.sp, color = color)
        Text("$value%", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (value < 0) GothicColors.LifeBright else color)
    }
}

// ==================== INVENTORY, PAPERDOLL, AUTO-EQUIP & QUICK ACTIONS ====================

@Composable
private fun InventoryAndEquipContent(snapshot: WorldSnapshot, viewModel: GameViewModel) {
    val hero = snapshot.hero
    val inTown = snapshot.dungeon.zone.isTown
    var selectedItem by remember { mutableStateOf<GameItem?>(null) }
    var socketSourceItem by remember { mutableStateOf<GameItem?>(null) }

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        // Compact Action Toolbar: Gold/Dust + Auto-Equip Best + Forge/Recycle + Swap + Sell Junk (in town)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "${hero.gold}g • ${hero.arcaneDust} Dust • ${hero.inventory.size}/40",
                style = MaterialTheme.typography.labelMedium,
                color = GothicColors.AccentGold
            )
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                CompactActionBtn("★ Auto-Equip", bg = GothicColors.AccentGold, textCol = Color.Black) {
                    viewModel.autoEquipBestGear()
                }
                CompactActionBtn("Forge/Recycle", bg = Color(0xFF4C1D95)) {
                    viewModel.openModal(ActiveModal.FORGE)
                }
                if (inTown) {
                    CompactActionBtn("Sell Junk", bg = Color(0xFF15803D)) { viewModel.sellAllJunk() }
                }
                CompactActionBtn("Wep ${if (hero.activeWeaponSet == 0) "I" else "II"}", outlined = true) {
                    viewModel.swapWeaponSet()
                }
            }
        }

        val activeSocketSrc = socketSourceItem
        if (activeSocketSrc != null) {
            Surface(color = Color(0xFF2C1D0E), border = BorderStroke(1.dp, GothicColors.RarityRune), modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Tap socketed gear [ ] to insert ${activeSocketSrc.baseName}", color = GothicColors.RarityRune, fontSize = 11.sp, modifier = Modifier.weight(1f))
                    TextButton(onClick = { socketSourceItem = null }, contentPadding = PaddingValues(4.dp)) { Text("Cancel", fontSize = 10.sp) }
                }
            }
        }

        Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            // Left: Equipped Paperdoll
            LazyColumn(modifier = Modifier.weight(0.45f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                item { Text("Equipped", style = MaterialTheme.typography.bodySmall, color = GothicColors.AccentGold, fontWeight = FontWeight.Bold) }
                items(EquipSlot.entries, key = { it.name }) { slot ->
                    val eq = hero.equipped[slot]
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(GothicColors.PanelElevated, RoundedCornerShape(5.dp))
                            .border(1.dp, if (eq != null) GothicColors.forRarity(eq.rarity).copy(alpha = 0.55f) else Color(0xFF2D2733), RoundedCornerShape(5.dp))
                            .clickable {
                                val src = socketSourceItem
                                if (src != null && eq != null && eq.openSockets > 0) {
                                    viewModel.socketItemFromInventory(eq.id, src.id, targetIsEquippedSlot = slot)
                                    socketSourceItem = null
                                } else if (eq != null) {
                                    selectedItem = eq
                                }
                            }
                            .padding(horizontal = 7.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(slot.label, fontSize = 9.sp, color = GothicColors.MutedText)
                            Text(
                                text = eq?.let { "${it.displayTitle}${if (it.sockets > 0) " [${it.socketedItems.size}/${it.sockets}]" else ""}" } ?: "—",
                                color = eq?.let { GothicColors.forRarity(it.rarity) } ?: GothicColors.MutedText,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (eq != null) {
                            TextButton(onClick = { viewModel.unequipSlot(slot) }, contentPadding = PaddingValues(2.dp)) {
                                Text("Off", fontSize = 10.sp)
                            }
                        }
                    }
                }
            }

            // Right: Backpack + Compact Inspector
            Column(modifier = Modifier.weight(0.55f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    item { Text("Backpack (${hero.inventory.size}/40)", style = MaterialTheme.typography.bodySmall, color = GothicColors.AccentGold, fontWeight = FontWeight.Bold) }
                    items(hero.inventory, key = { it.id }) { item ->
                        val isBetter = EquipmentAndCrafting.isUpgradeOverEquipped(hero, item)
                        ItemRowCard(
                            item = item,
                            upgradeArrow = isBetter,
                            onClick = {
                                val src = socketSourceItem
                                if (src != null && item.openSockets > 0 && item.id != src.id) {
                                    viewModel.socketItemFromInventory(item.id, src.id)
                                    socketSourceItem = null
                                } else {
                                    selectedItem = item
                                }
                            },
                            trailing = {
                                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                    if (!item.identified) {
                                        TextButton(onClick = { viewModel.identifyItem(item.id) }, contentPadding = PaddingValues(3.dp)) {
                                            Text("ID", color = GothicColors.PortalBlue, fontSize = 10.sp)
                                        }
                                    } else if (item.category.isEquippable) {
                                        TextButton(onClick = { viewModel.equipItem(item.id) }, contentPadding = PaddingValues(3.dp)) {
                                            Text("Eq", color = if (isBetter) Color(0xFF4ADE80) else GothicColors.AccentGold, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                        }
                                    } else if (item.category.isPotion) {
                                        TextButton(onClick = { viewModel.movePotionToBelt(item.id) }, contentPadding = PaddingValues(3.dp)) {
                                            Text("Belt", color = GothicColors.PoisonGreen, fontSize = 10.sp)
                                        }
                                    } else if (item.category == ItemCategory.RUNE || item.category == ItemCategory.GEM) {
                                        TextButton(onClick = { socketSourceItem = item }, contentPadding = PaddingValues(3.dp)) {
                                            Text("Sock", color = GothicColors.RarityRune, fontSize = 10.sp)
                                        }
                                    }
                                    if (inTown) {
                                        TextButton(onClick = { viewModel.sellInventoryItem(item.id) }, contentPadding = PaddingValues(3.dp)) {
                                            Text("Sell", color = GothicColors.RarityRare, fontSize = 10.sp)
                                        }
                                    } else if (EquipmentAndCrafting.isSalvageable(item)) {
                                        TextButton(onClick = { viewModel.salvageItem(item.id) }, contentPadding = PaddingValues(3.dp)) {
                                            Text("Dust", color = Color(0xFFC084FC), fontSize = 10.sp)
                                        }
                                    }
                                }
                            }
                        )
                    }
                }

                selectedItem?.let { item ->
                    ItemDetailCard(item = item, onDismiss = { selectedItem = null }, onDrop = {
                        viewModel.dropItem(item.id)
                        selectedItem = null
                    })
                }
            }
        }
    }
}

// ==================== FORGE UPGRADE (RANDOM CHANCE) & LOOT RECYCLE ====================

@Composable
private fun ForgeAndRecycleContent(snapshot: WorldSnapshot, viewModel: GameViewModel) {
    val hero = snapshot.hero
    var selectedSlot by remember { mutableStateOf<EquipSlot?>(hero.equipped.keys.firstOrNull()) }
    var selectedInvId by remember { mutableStateOf<String?>(null) }

    val targetItem: GameItem? = selectedSlot?.let { hero.equipped[it] }
        ?: selectedInvId?.let { id -> hero.inventory.firstOrNull { it.id == id } }

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        // Resource Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Dust: ${hero.arcaneDust} • Shards: ${hero.soulShards} • ${hero.gold}g • Pity: +${hero.upgradePityPct}%",
                style = MaterialTheme.typography.labelMedium,
                color = Color(0xFFC084FC)
            )
            CompactActionBtn("♻ Recycle Junk", bg = Color(0xFF4C1D95)) { viewModel.salvageAllJunk() }
        }

        Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            // Left: Select Equipped Gear & Forge Upgrade with Random Chance
            Column(modifier = Modifier.weight(0.52f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Select Gear to Upgrade (+0 → +10)", style = MaterialTheme.typography.bodySmall, color = GothicColors.AccentGold, fontWeight = FontWeight.Bold)
                LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    items(hero.equipped.entries.toList(), key = { "eq_${it.key.name}" }) { (slot, item) ->
                        val active = selectedSlot == slot
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(if (active) Color(0xFF281F33) else GothicColors.PanelElevated, RoundedCornerShape(5.dp))
                                .border(1.dp, if (active) GothicColors.AccentGold else Color(0xFF332D38), RoundedCornerShape(5.dp))
                                .clickable {
                                    selectedSlot = slot
                                    selectedInvId = null
                                }
                                .padding(horizontal = 7.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("${slot.label}: ${item.displayTitle}", color = GothicColors.forRarity(item.rarity), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                            Text("+${item.upgradeLevel}", color = GothicColors.AccentGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // Upgrade Anvil Box
                Surface(
                    color = Color(0xFF120E18),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, GothicColors.BorderGold),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (targetItem == null) {
                            Text("Tap an equipped item to forge-upgrade.", style = MaterialTheme.typography.bodySmall)
                        } else {
                            val plan = EquipmentAndCrafting.upgradePlanFor(targetItem, hero.upgradePityPct)
                            Text(targetItem.displayTitle, color = GothicColors.forRarity(targetItem.rarity), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            if (plan.maxReached) {
                                Text("Maximum +${EquipmentAndCrafting.MAX_UPGRADE_LEVEL} reached!", color = GothicColors.AccentGold, fontSize = 11.sp)
                            } else {
                                Text(
                                    "Success Chance: ${plan.totalChancePct}% (Base ${plan.baseChancePct}% + Pity ${hero.upgradePityPct}%)",
                                    color = if (plan.totalChancePct >= 60) Color(0xFF4ADE80) else GothicColors.RarityRare,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    "Cost: ${plan.dustCost} Dust${if (plan.shardCost > 0) " • ${plan.shardCost} Shards" else ""} • ${plan.goldCost}g (Safe on fail: +8% Pity)",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Button(
                                    onClick = { viewModel.attemptForgeUpgrade(targetItem.id, selectedSlot) },
                                    modifier = Modifier.fillMaxWidth(),
                                    contentPadding = PaddingValues(vertical = 4.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = GothicColors.LifeCrimson, contentColor = Color.White)
                                ) {
                                    Text("⚒ FORGE +${targetItem.upgradeLevel + 1} (${plan.totalChancePct}%)", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            // Right: Recycle Backpack Loot into Arcane Dust & Soul Shards
            LazyColumn(modifier = Modifier.weight(0.48f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                item { Text("Recycle Loot → Arcane Dust", style = MaterialTheme.typography.bodySmall, color = Color(0xFFC084FC), fontWeight = FontWeight.Bold) }
                val salvageable = hero.inventory.filter { EquipmentAndCrafting.isSalvageable(it) }
                if (salvageable.isEmpty()) {
                    item { Text("No gear/charms in pack to recycle.", style = MaterialTheme.typography.bodySmall) }
                } else {
                    items(salvageable, key = { "rec_${it.id}" }) { item ->
                        val (dust, shards) = EquipmentAndCrafting.salvageYield(item)
                        ItemRowCard(item = item, onClick = {
                            selectedSlot = null
                            selectedInvId = item.id
                        }, trailing = {
                            TextButton(onClick = { viewModel.salvageItem(item.id) }, contentPadding = PaddingValues(3.dp)) {
                                Text("+${dust}D${if (shards > 0) "+${shards}S" else ""}", color = Color(0xFFC084FC), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        })
                    }
                }
            }
        }
    }
}

// ==================== 3-TREE SKILL PANEL ====================

@Composable
private fun SkillTreesContent(snapshot: WorldSnapshot, viewModel: GameViewModel) {
    val hero = snapshot.hero
    val trees = remember(hero.heroClass) { SkillCatalog.treesForClass(hero.heroClass) }
    var tabIndex by remember { mutableIntStateOf(0) }

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Skill Points: ${hero.unspentSkillPoints} • Gear Bonus: +${snapshot.derived.allSkillsBonus}", color = GothicColors.AccentGold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        TabRow(selectedTabIndex = tabIndex, containerColor = GothicColors.PanelElevated) {
            trees.forEachIndexed { idx, (treeName, _) ->
                Tab(selected = tabIndex == idx, onClick = { tabIndex = idx }, text = { Text(treeName, fontSize = 11.sp, maxLines = 1) })
            }
        }
        val skills = trees.getOrNull(tabIndex)?.second.orEmpty()
        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(skills, key = { it.id }) { skill ->
                val baseRank = hero.skillRanks[skill.id] ?: 0
                val effRank = StatCalculator.effectiveSkillRank(hero, skill.id, snapshot.derived.allSkillsBonus)
                val (dMin, dMax) = StatCalculator.computeSkillDamageRange(hero, snapshot.derived, skill)
                val unlockErr = StatCalculator.canUnlockSkill(hero, skill)
                val isAuraActive = hero.activeAuraId == skill.id

                Surface(
                    color = GothicColors.PanelElevated,
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, if (isAuraActive) GothicColors.AccentGold else Color(0xFF332D38)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${skill.name} (Lv $baseRank${if (effRank > baseRank) "→$effRank" else ""})", style = MaterialTheme.typography.titleSmall, color = GothicColors.AccentGold)
                            Text("Req ${skill.reqLevel}", style = MaterialTheme.typography.bodySmall)
                        }
                        Text(skill.description, style = MaterialTheme.typography.bodySmall, maxLines = 2)
                        if (skill.baseMax > 0.0 || skill.weaponDamagePct > 0.0) {
                            Text("Dmg ${dMin.roundToInt()}–${dMax.roundToInt()} ${skill.damageType.label} • MP ${StatCalculator.skillManaCost(skill, effRank.coerceAtLeast(1)).roundToInt()}", style = MaterialTheme.typography.labelMedium, color = GothicColors.PortalBlue)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                            CompactActionBtn("+1 Pt", bg = GothicColors.LifeCrimson, enabled = unlockErr == null) { viewModel.spendSkillPoint(skill.id) }
                            if (effRank > 0 && skill.kind == SkillKind.AURA) {
                                CompactActionBtn(if (isAuraActive) "Active" else "Use Aura", outlined = true) { viewModel.bindSkillToHotbar(skill.id, 0) }
                            } else if (effRank > 0 && skill.kind != SkillKind.PASSIVE) {
                                for (s in 0..3) {
                                    CompactActionBtn("S${s + 1}", outlined = true) { viewModel.bindSkillToHotbar(skill.id, s) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ==================== HORADRIC CUBE ====================

@Composable
private fun HoradricCubeContent(snapshot: WorldSnapshot, viewModel: GameViewModel) {
    val hero = snapshot.hero
    Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        LazyColumn(modifier = Modifier.weight(0.5f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            item {
                SectionBox("Cube Chamber (${hero.cubeItems.size}/12)") {
                    if (hero.cubeItems.isEmpty()) {
                        Text("Add Gems, Runes, Potions, or Wirt's Leg + TP Scroll.", style = MaterialTheme.typography.bodySmall)
                    } else {
                        hero.cubeItems.forEach { item ->
                            ItemRowCard(item = item, onClick = {}, trailing = {
                                TextButton(onClick = { viewModel.moveCubeToInventory(item.id) }, contentPadding = PaddingValues(3.dp)) { Text("Out", fontSize = 10.sp) }
                            })
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        CompactActionBtn("TRANSMUTE", bg = GothicColors.AccentGold, textCol = Color.Black) { viewModel.transmuteCube() }
                        CompactActionBtn("+TP (${hero.tpScrolls})", outlined = true) { viewModel.addTpScrollToCube() }
                    }
                }
            }
            item {
                SectionBox("Recipes") {
                    HoradricCubeEngine.recipeGuideLines.forEach { Text("• $it", fontSize = 10.sp, color = GothicColors.MutedText) }
                }
            }
        }
        LazyColumn(modifier = Modifier.weight(0.5f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            item { Text("Add From Pack", style = MaterialTheme.typography.bodySmall, color = GothicColors.AccentGold, fontWeight = FontWeight.Bold) }
            items(hero.inventory, key = { "cb_${it.id}" }) { item ->
                ItemRowCard(item = item, onClick = {}, trailing = {
                    TextButton(onClick = { viewModel.moveInventoryToCube(item.id) }, contentPadding = PaddingValues(3.dp)) { Text("+Cube", fontSize = 10.sp) }
                })
            }
        }
    }
}

// ==================== QUEST LOG ====================

@Composable
private fun QuestLogContent(snapshot: WorldSnapshot, viewModel: GameViewModel) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        items(WorldCatalog.quests, key = { it.id }) { qDef ->
            val prog = snapshot.hero.quests[qDef.id]
            val status = prog?.status ?: QuestStatus.LOCKED
            val count = prog?.currentCount ?: 0
            Surface(
                color = GothicColors.PanelElevated,
                shape = RoundedCornerShape(6.dp),
                border = BorderStroke(1.dp, if (status == QuestStatus.COMPLETED) GothicColors.AccentGold else Color(0xFF332D38)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("A${qDef.act}: ${qDef.title} ($count/${qDef.targetCount})", style = MaterialTheme.typography.titleSmall, color = GothicColors.AccentGold)
                        Text(qDef.rewardSummary, style = MaterialTheme.typography.bodySmall, color = GothicColors.RaritySet)
                    }
                    when (status) {
                        QuestStatus.COMPLETED -> CompactActionBtn("Claim", bg = GothicColors.AccentGold, textCol = Color.Black) { viewModel.claimQuestReward(qDef.id) }
                        QuestStatus.REWARD_CLAIMED -> Text("DONE", color = GothicColors.RaritySet, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        QuestStatus.ACTIVE -> Text("ACTIVE", color = GothicColors.AccentGold, fontSize = 10.sp)
                        QuestStatus.LOCKED -> Text("LOCKED", color = GothicColors.MutedText, fontSize = 10.sp)
                    }
                }
            }
        }
    }
}

// ==================== WAYPOINTS & DIFFICULTY ====================

@Composable
private fun WaypointsAndDifficultyContent(snapshot: WorldSnapshot, viewModel: GameViewModel) {
    val hero = snapshot.hero
    LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Difficulty.entries.forEach { diff ->
                    val unlocked = diff.ordinal <= hero.highestUnlockedDifficulty.ordinal
                    val current = diff == hero.difficulty
                    CompactActionBtn(
                        text = diff.displayName,
                        bg = if (current) GothicColors.AccentGold else GothicColors.PanelElevated,
                        textCol = if (current) Color.Black else GothicColors.ParchmentText,
                        enabled = unlocked,
                        modifier = Modifier.weight(1f)
                    ) { viewModel.switchDifficulty(diff) }
                }
            }
        }
        items(WorldCatalog.zones.filter { it.hasWaypoint }, key = { it.id }) { zone ->
            val unlocked = zone.id in hero.unlockedWaypoints || (zone.act == 1 && zone.isTown)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(GothicColors.PanelElevated, RoundedCornerShape(6.dp))
                    .border(1.dp, if (zone.id == hero.currentZoneId) GothicColors.PortalBlue else Color(0xFF332D38), RoundedCornerShape(6.dp))
                    .padding(horizontal = 8.dp, vertical = 5.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("A${zone.act} • ${zone.name}", style = MaterialTheme.typography.titleSmall, color = if (unlocked) GothicColors.PortalBlue else GothicColors.MutedText)
                    Text(if (zone.isTown) "Town" else "Area Lv ${zone.areaLevel + hero.difficulty.monsterLevelBonus}", style = MaterialTheme.typography.bodySmall)
                }
                CompactActionBtn(if (unlocked) "Go" else "Locked", enabled = unlocked) { viewModel.travelViaWaypoint(zone.id) }
            }
        }
    }
}

// ==================== TOWN SERVICES (WITH EASY NPC SELLING!) ====================

@Composable
private fun TownCainContent(snapshot: WorldSnapshot, viewModel: GameViewModel) {
    val unidCount = snapshot.hero.inventory.count { !it.identified }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("\"Stay awhile and listen!\" — Identify all backpack items for free.", style = MaterialTheme.typography.bodyMedium)
        Text("Unidentified items: $unidCount", color = GothicColors.AccentGold, fontWeight = FontWeight.Bold)
        CompactActionBtn("Identify All (Free)", bg = GothicColors.AccentGold, textCol = Color.Black) { viewModel.cainIdentifyAll() }
    }
}

@Composable
private fun TownHealerContent(snapshot: WorldSnapshot, viewModel: GameViewModel) {
    val hero = snapshot.hero
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("${hero.gold}g • TP: ${hero.tpScrolls} • ID: ${hero.idScrolls}", color = GothicColors.AccentGold, fontSize = 12.sp)
            CompactActionBtn("Sell Loot →", outlined = true) { viewModel.openModal(ActiveModal.TOWN_BLACKSMITH) }
        }
        CompactActionBtn("Heal Life, Mana & Stamina (Free)", bg = Color(0xFF15803D), modifier = Modifier.fillMaxWidth()) { viewModel.healerFullRestore() }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            CompactActionBtn("Buy HP Pot", outlined = true, modifier = Modifier.weight(1f)) { viewModel.buyConsumable("HP") }
            CompactActionBtn("Buy MP Pot", outlined = true, modifier = Modifier.weight(1f)) { viewModel.buyConsumable("MP") }
            CompactActionBtn("TP (50g)", outlined = true, modifier = Modifier.weight(1f)) { viewModel.buyConsumable("TP") }
            CompactActionBtn("ID (40g)", outlined = true, modifier = Modifier.weight(1f)) { viewModel.buyConsumable("ID") }
        }
        HorizontalDivider(color = GothicColors.BorderGold.copy(alpha = 0.4f))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Akara Respec (${hero.respecsRemaining} left)", style = MaterialTheme.typography.titleSmall)
            CompactActionBtn("Reset Stats & Skills", bg = GothicColors.LifeCrimson, enabled = hero.respecsRemaining > 0) {
                viewModel.respecStatsAndSkills()
            }
        }
    }
}

@Composable
private fun TownBlacksmithContent(state: GameUiState, snapshot: WorldSnapshot, viewModel: GameViewModel) {
    val hero = snapshot.hero
    var tab by remember { mutableIntStateOf(0) } // 0=Sell Loot, 1=Buy Gear, 2=Repair & Socket

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("${hero.gold}g • ${hero.arcaneDust} Dust • Sockets: ${hero.socketRewardsRemaining}", color = GothicColors.AccentGold, fontSize = 11.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                CompactActionBtn("Sell Junk", bg = Color(0xFF15803D)) { viewModel.sellAllJunk() }
                CompactActionBtn("Forge", bg = Color(0xFF4C1D95)) { viewModel.openModal(ActiveModal.FORGE) }
                CompactActionBtn("Repair (75g)", outlined = true) { viewModel.repairAllEquipped() }
            }
        }

        TabRow(selectedTabIndex = tab, containerColor = GothicColors.PanelElevated) {
            Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Sell (${hero.inventory.size})", fontSize = 11.sp) })
            Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Buy (${state.vendorStock.size})", fontSize = 11.sp) })
            Tab(selected = tab == 2, onClick = { tab = 2 }, text = { Text("Socket", fontSize = 11.sp) })
        }

        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            when (tab) {
                0 -> {
                    if (hero.inventory.isEmpty()) {
                        item { Text("Backpack is empty.", style = MaterialTheme.typography.bodySmall) }
                    } else {
                        items(hero.inventory, key = { "sell_${it.id}" }) { item ->
                            val payout = (item.goldValue / 2).coerceAtLeast(10)
                            ItemRowCard(item = item, onClick = {}, trailing = {
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    if (EquipmentAndCrafting.isSalvageable(item)) {
                                        TextButton(onClick = { viewModel.salvageItem(item.id) }, contentPadding = PaddingValues(3.dp)) {
                                            Text("Dust", color = Color(0xFFC084FC), fontSize = 10.sp)
                                        }
                                    }
                                    CompactActionBtn("Sell +${payout}g", bg = Color(0xFF15803D)) { viewModel.sellInventoryItem(item.id) }
                                }
                            })
                        }
                    }
                }
                1 -> {
                    items(state.vendorStock, key = { it.id }) { item ->
                        val price = (item.goldValue * 2).coerceAtLeast(50)
                        ItemRowCard(item = item, onClick = {}, trailing = {
                            CompactActionBtn("Buy ${price}g", bg = GothicColors.AccentGold, textCol = Color.Black) { viewModel.buyVendorItem(item.id) }
                        })
                    }
                }
                else -> {
                    val sockTargets = hero.inventory.filter { it.sockets == 0 && (it.category.isWeapon || it.category.isArmorPiece) }
                    item { Text("Larzuk Socket Rewards Remaining: ${hero.socketRewardsRemaining}", color = GothicColors.RarityRune, fontSize = 11.sp) }
                    items(sockTargets, key = { "larz_${it.id}" }) { item ->
                        ItemRowCard(item = item, onClick = {}, trailing = {
                            CompactActionBtn("Punch Sockets", enabled = hero.socketRewardsRemaining > 0) { viewModel.larzukAddSockets(item.id) }
                        })
                    }
                }
            }
        }
    }
}

@Composable
private fun TownGamblerContent(snapshot: WorldSnapshot, viewModel: GameViewModel) {
    val hero = snapshot.hero
    val cost = (250 + hero.level * 55).coerceAtLeast(250)
    val categories = listOf(
        ItemCategory.RING, ItemCategory.AMULET, ItemCategory.HELM, ItemCategory.ARMOR,
        ItemCategory.GLOVES, ItemCategory.BOOTS, ItemCategory.BELT, ItemCategory.WEAPON_SWORD,
        ItemCategory.WEAPON_BOW, ItemCategory.WEAPON_STAFF, ItemCategory.SHIELD
    )
    LazyColumn(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("${hero.gold}g • Mystery roll: ${cost}g", color = GothicColors.AccentGold, fontSize = 12.sp)
                CompactActionBtn("Sell Loot →", outlined = true) { viewModel.openModal(ActiveModal.TOWN_BLACKSMITH) }
            }
        }
        items(categories) { cat ->
            Row(
                modifier = Modifier.fillMaxWidth().background(GothicColors.PanelElevated, RoundedCornerShape(6.dp)).padding(horizontal = 8.dp, vertical = 5.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Mystery ${cat.displayName}", style = MaterialTheme.typography.bodySmall, color = GothicColors.ParchmentText)
                CompactActionBtn("Gamble (${cost}g)", bg = GothicColors.AccentGold, textCol = Color.Black) { viewModel.gambleCategory(cat) }
            }
        }
    }
}

@Composable
private fun TownMercenaryContent(snapshot: WorldSnapshot, viewModel: GameViewModel) {
    val hero = snapshot.hero
    val merc = hero.mercenary
    LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        item {
            SectionBox("Companion") {
                if (!merc.hired) {
                    Text("No mercenary hired.", style = MaterialTheme.typography.bodySmall)
                } else {
                    Text("${merc.name} — Lv ${merc.level} ${merc.type.displayName} (${if (merc.alive) "ALIVE" else "FALLEN"})", color = GothicColors.AccentGold, fontSize = 12.sp)
                    Text("Aura: ${merc.type.signatureAura} • Wep: ${merc.weapon?.name ?: "Base"} • Armor: ${merc.armor?.name ?: "None"}", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        items(MercenaryType.entries) { type ->
            val cost = type.hireCostBase + hero.level * 30
            Row(
                modifier = Modifier.fillMaxWidth().background(GothicColors.PanelElevated, RoundedCornerShape(6.dp)).padding(horizontal = 8.dp, vertical = 5.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("A${type.actOrigin}: ${type.displayName} (${type.signatureAura})", style = MaterialTheme.typography.titleSmall, color = GothicColors.PortalBlue)
                    Text(type.roleLabel, style = MaterialTheme.typography.bodySmall)
                }
                CompactActionBtn("${cost}g") { viewModel.hireOrReviveMercenary(type) }
            }
        }
        if (merc.hired) {
            item { Text("Equip Companion (Wep/Armor/Helm)", style = MaterialTheme.typography.bodySmall, color = GothicColors.AccentGold, fontWeight = FontWeight.Bold) }
            items(hero.inventory.filter { it.identified && (it.category.isWeapon || it.category == ItemCategory.ARMOR || it.category == ItemCategory.HELM) }, key = { "m_${it.id}" }) { item ->
                ItemRowCard(item = item, onClick = {}, trailing = {
                    CompactActionBtn("Equip", outlined = true) { viewModel.equipMercenaryFromInventory(item.id) }
                })
            }
        }
    }
}

@Composable
private fun TownStashContent(state: GameUiState, snapshot: WorldSnapshot, viewModel: GameViewModel) {
    val hero = snapshot.hero
    var tab by remember { mutableIntStateOf(0) }
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Carried: ${hero.gold}g • Stash: ${hero.stashGold}g", color = GothicColors.AccentGold, fontSize = 11.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                CompactActionBtn("+500g", outlined = true) { viewModel.depositGoldToStash(500) }
                CompactActionBtn("-500g", outlined = true) { viewModel.withdrawGoldFromStash(500) }
            }
        }
        TabRow(selectedTabIndex = tab, containerColor = GothicColors.PanelElevated) {
            Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Personal (${hero.personalStash.size})", fontSize = 11.sp) })
            Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Shared (${state.account.sharedStash.size})", fontSize = 11.sp) })
        }
        Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val stashItems = if (tab == 0) hero.personalStash else state.account.sharedStash
            LazyColumn(modifier = Modifier.weight(0.5f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                item { Text("In Stash", style = MaterialTheme.typography.bodySmall, color = GothicColors.AccentGold) }
                items(stashItems, key = { "st_${it.id}" }) { item ->
                    ItemRowCard(item = item, onClick = {}, trailing = {
                        TextButton(onClick = { viewModel.withdrawStashedItem(item.id, fromShared = tab == 1) }, contentPadding = PaddingValues(3.dp)) { Text("Take", fontSize = 10.sp) }
                    })
                }
            }
            LazyColumn(modifier = Modifier.weight(0.5f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                item { Text("Store From Pack", style = MaterialTheme.typography.bodySmall, color = GothicColors.AccentGold) }
                items(hero.inventory, key = { "dep_${it.id}" }) { item ->
                    ItemRowCard(item = item, onClick = {}, trailing = {
                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            TextButton(onClick = { viewModel.stashItem(item.id, toShared = false) }, contentPadding = PaddingValues(2.dp)) { Text("Pers", fontSize = 9.sp) }
                            TextButton(onClick = { viewModel.stashItem(item.id, toShared = true) }, contentPadding = PaddingValues(2.dp)) { Text("Shar", color = GothicColors.AccentGold, fontSize = 9.sp) }
                        }
                    })
                }
            }
        }
    }
}

// ==================== SHARED COMPACT WIDGETS ====================

@Composable
private fun CompactActionBtn(
    text: String,
    bg: Color = GothicColors.PanelElevated,
    textCol: Color = GothicColors.ParchmentText,
    outlined: Boolean = false,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    if (outlined) {
        OutlinedButton(
            onClick = onClick,
            enabled = enabled,
            modifier = modifier.height(30.dp),
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
            border = BorderStroke(1.dp, GothicColors.BorderGold.copy(alpha = if (enabled) 0.85f else 0.3f))
        ) { Text(text, color = textCol, fontSize = 10.sp, maxLines = 1) }
    } else {
        Button(
            onClick = onClick,
            enabled = enabled,
            modifier = modifier.height(30.dp),
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
            colors = ButtonDefaults.buttonColors(containerColor = bg, contentColor = textCol)
        ) { Text(text, fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1) }
    }
}

@Composable
private fun SectionBox(title: String, content: @Composable () -> Unit) {
    Surface(
        color = GothicColors.PanelElevated,
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(1.dp, GothicColors.BorderGold.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, style = MaterialTheme.typography.bodySmall, color = GothicColors.AccentGold, fontWeight = FontWeight.Bold)
            content()
        }
    }
}

@Composable
private fun KeyValRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, fontSize = 10.sp, color = GothicColors.MutedText)
        Text(value, fontSize = 10.sp, color = GothicColors.ParchmentText, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun ItemRowCard(
    item: GameItem,
    upgradeArrow: Boolean = false,
    onClick: () -> Unit,
    trailing: @Composable () -> Unit
) {
    val col = GothicColors.forRarity(item.rarity)
    // Minimal clean subtitle (avoids "Gem Gem" / "Rune Rune" duplication!)
    val subtitle = when (item.rarity) {
        ItemRarity.GEM -> "Tier ${item.qualityTier} Gem"
        ItemRarity.RUNE -> "Rune #${item.runeNumber}"
        ItemRarity.CONSUMABLE -> "Consumable"
        ItemRarity.QUEST -> "Quest Item"
        else -> "${item.rarity.displayName} ${item.category.displayName}${if (item.ethereal) " • Eth" else ""}"
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(GothicColors.PanelElevated, RoundedCornerShape(5.dp))
            .border(1.dp, col.copy(alpha = 0.45f), RoundedCornerShape(5.dp))
            .clickable { onClick() }
            .padding(horizontal = 7.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "${if (upgradeArrow) "▲ " else ""}${item.displayTitle}${if (item.sockets > 0) " [${item.socketedItems.size}/${item.sockets}]" else ""}",
                color = if (upgradeArrow) Color(0xFF86EFAC) else col,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(text = subtitle, fontSize = 9.5.sp, color = GothicColors.MutedText, maxLines = 1)
        }
        trailing()
    }
}

@Composable
private fun ItemDetailCard(item: GameItem, onDismiss: () -> Unit, onDrop: () -> Unit) {
    val col = GothicColors.forRarity(item.rarity)
    val s = item.effectiveStats
    Surface(
        color = Color(0xFF0E0C12),
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(1.2.dp, col),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(7.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(item.displayTitle, color = col, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                Row {
                    TextButton(onClick = onDrop, contentPadding = PaddingValues(3.dp)) { Text("Drop", color = GothicColors.LifeBright, fontSize = 10.sp) }
                    TextButton(onClick = onDismiss, contentPadding = PaddingValues(3.dp)) { Text("✕", fontSize = 10.sp) }
                }
            }
            if (!item.identified) {
                Text("Unidentified — Use ID Scroll or Deckard Cain.", color = GothicColors.LifeBright, fontSize = 10.sp)
            } else {
                val summary = buildList {
                    if (s.maxDamage > 0) add("Dmg ${s.minDamage}–${s.maxDamage} (+${s.enhancedDamagePct}%)")
                    if (s.defense > 0) add("Def ${s.defense} (+${s.enhancedDefensePct}%)")
                    if (s.allSkills > 0) add("+${s.allSkills} Skills")
                    if (s.life > 0) add("+${s.life} HP")
                    if (s.mana > 0) add("+${s.mana} MP")
                    if (s.allRes > 0) add("+${s.allRes}% AllRes")
                    if (s.ias > 0) add("+${s.ias}% IAS")
                    if (s.fcr > 0) add("+${s.fcr}% FCR")
                    if (s.magicFind > 0) add("+${s.magicFind}% MF")
                    add("Req Lv${s.reqLevel} STR${s.reqStr} • ${item.goldValue}g")
                }.joinToString(" | ")
                Text(summary, fontSize = 10.sp, color = GothicColors.ParchmentText)
                if (item.specialEffectNote.isNotBlank()) {
                    Text(item.specialEffectNote, fontSize = 9.5.sp, color = GothicColors.AccentGold, maxLines = 2)
                }
            }
        }
    }
}
