package com.denberg28.buildmaker.ui.modals

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.denberg28.buildmaker.content.ItemCatalog
import com.denberg28.buildmaker.content.SkillCatalog
import com.denberg28.buildmaker.content.SkillKind
import com.denberg28.buildmaker.content.WorldCatalog
import com.denberg28.buildmaker.domain.HoradricCubeEngine
import com.denberg28.buildmaker.domain.StatCalculator
import com.denberg28.buildmaker.domain.WorldSnapshot
import com.denberg28.buildmaker.model.Difficulty
import com.denberg28.buildmaker.model.EquipSlot
import com.denberg28.buildmaker.model.GameItem
import com.denberg28.buildmaker.model.ItemCategory
import com.denberg28.buildmaker.model.MercenaryType
import com.denberg28.buildmaker.model.QuestStatus
import com.denberg28.buildmaker.ui.state.ActiveModal
import com.denberg28.buildmaker.ui.state.GameUiState
import com.denberg28.buildmaker.ui.state.GameViewModel
import com.denberg28.buildmaker.ui.theme.GothicColors
import kotlin.math.roundToInt

// UI — Unified Gothic Modal Host for all Diablo II character, loot, cube, quest, and town screens
@Composable
fun ActiveGameModalHost(
    modal: ActiveModal,
    state: GameUiState,
    snapshot: WorldSnapshot,
    viewModel: GameViewModel
) {
    val title = when (modal) {
        ActiveModal.CHARACTER -> "Character Sheet — ${snapshot.hero.name}"
        ActiveModal.INVENTORY -> "Inventory & Equipment"
        ActiveModal.SKILLS -> "Skill Trees — ${snapshot.hero.heroClass.displayName}"
        ActiveModal.QUESTS -> "Quest Log (Acts I–V)"
        ActiveModal.WAYPOINTS -> "Waypoint Network & Difficulty"
        ActiveModal.HORADRIC_CUBE -> "Horadric Cube"
        ActiveModal.TOWN_CAIN -> "Deckard Cain — Horadrim Scholar"
        ActiveModal.TOWN_HEALER -> "Akara / Healer — Potions & Respec"
        ActiveModal.TOWN_BLACKSMITH -> "Blacksmith — Trade, Repair & Sockets"
        ActiveModal.TOWN_GAMBLER -> "Gheed — Mystery Gambling"
        ActiveModal.TOWN_MERCENARY -> "Mercenary Captain"
        ActiveModal.TOWN_STASH -> "Personal & Shared Stash"
        ActiveModal.NONE -> ""
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xBB000000))
            .padding(12.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = GothicColors.PanelDark,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.5.dp, GothicColors.BorderGold),
            modifier = Modifier.fillMaxSize()
        ) {
            Column(modifier = Modifier.fillMaxSize().padding(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(title, style = MaterialTheme.typography.titleMedium, color = GothicColors.AccentGold)
                    OutlinedButton(onClick = { viewModel.closeModal() }, border = BorderStroke(1.dp, GothicColors.BorderGold)) {
                        Text("Close", color = GothicColors.ParchmentText)
                    }
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = GothicColors.BorderGold.copy(alpha = 0.4f))

                Box(modifier = Modifier.weight(1f)) {
                    when (modal) {
                        ActiveModal.CHARACTER -> CharacterSheetContent(snapshot, viewModel)
                        ActiveModal.INVENTORY -> InventoryAndEquipContent(snapshot, viewModel)
                        ActiveModal.SKILLS -> SkillTreesContent(snapshot, viewModel)
                        ActiveModal.QUESTS -> QuestLogContent(snapshot, viewModel)
                        ActiveModal.WAYPOINTS -> WaypointsAndDifficultyContent(snapshot, viewModel)
                        ActiveModal.HORADRIC_CUBE -> HoradricCubeContent(snapshot, viewModel)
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
    Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        // Left Column: Hero Identity & Primary Attributes
        LazyColumn(modifier = Modifier.weight(0.45f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                Text(
                    "Level ${h.level} ${h.heroClass.displayName} (${h.difficulty.displayName})",
                    color = GothicColors.AccentGold,
                    fontWeight = FontWeight.Bold
                )
                Text("Unspent Stat Points: ${h.unspentStatPoints} • Gold: ${h.gold} (Stash ${h.stashGold})", style = MaterialTheme.typography.bodySmall)
                Text("XP: ${h.xp} / ${StatCalculator.xpRequiredForLevel((h.level + 1).coerceAtMost(99))}", style = MaterialTheme.typography.bodySmall)
            }
            item {
                SectionBox("Primary Attributes") {
                    StatAllocRow("Strength", h.baseStr, d.strength, h.unspentStatPoints > 0) { viewModel.spendStatPoint("STR") }
                    StatAllocRow("Dexterity", h.baseDex, d.dexterity, h.unspentStatPoints > 0) { viewModel.spendStatPoint("DEX") }
                    StatAllocRow("Vitality", h.baseVit, d.vitality, h.unspentStatPoints > 0) { viewModel.spendStatPoint("VIT") }
                    StatAllocRow("Energy", h.baseEne, d.energy, h.unspentStatPoints > 0) { viewModel.spendStatPoint("ENE") }
                }
            }
        }

        // Right Column: Combat Breakpoints, Resistances & Set Bonuses
        LazyColumn(modifier = Modifier.weight(0.55f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                SectionBox("Combat & Breakpoints") {
                    KeyValRow("Life / Mana / Stamina", "${h.currentHp.roundToInt()}/${d.maxLife.roundToInt()} | ${h.currentMana.roundToInt()}/${d.maxMana.roundToInt()} | ${d.maxStamina.roundToInt()}")
                    KeyValRow("Weapon Damage", "${d.weaponMinDamage.roundToInt()}–${d.weaponMaxDamage.roundToInt()} (+${d.elementalMinBonus.roundToInt()}–${d.elementalMaxBonus.roundToInt()} elem)")
                    KeyValRow("Attack Rating / Defense", "${d.attackRating} AR | ${d.defense} Def")
                    KeyValRow("Block / Dodge / Phys DR", "${d.blockChancePct}% Block | ${d.dodgeChancePct}% Dodge | ${d.damageReducePct}% DR")
                    KeyValRow("IAS / FCR / FHR / FRW", "+${d.ias}% | +${d.fcr}% | +${d.fhr}% | +${d.frw}%")
                    KeyValRow("Crushing Blow / Deadly Strike", "${d.crushingBlowPct}% CB | ${d.deadlyStrikePct}% DS")
                    KeyValRow("Life / Mana Leech", "${d.lifeLeechPct}% LL | ${d.manaLeechPct}% ML")
                    KeyValRow("Magic Find / Gold Find", "+${d.magicFindPct}% MF | +${d.goldFindPct}% GF | +${d.allSkillsBonus} Skills")
                }
            }
            item {
                SectionBox("Resistances (Cap 75%, ${h.difficulty.displayName} ${h.difficulty.resistancePenalty}%)") {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        ResBadge("Fire", d.fireRes, Color(0xFFF97316))
                        ResBadge("Cold", d.coldRes, Color(0xFF38BDF8))
                        ResBadge("Light", d.lightningRes, Color(0xFFFDE047))
                        ResBadge("Poison", d.poisonRes, Color(0xFF4ADE80))
                    }
                }
            }
            if (d.activeSetSummary.isNotEmpty()) {
                item {
                    SectionBox("Active Set Bonuses") {
                        d.activeSetSummary.forEach { (setId, count) ->
                            val def = ItemCatalog.setDefinitions[setId]
                            if (def != null) {
                                Text("${def.setName}: $count / ${def.fullCount} pieces equipped", color = GothicColors.RaritySet, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatAllocRow(name: String, base: Int, total: Int, canSpend: Boolean, onAdd: () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text("$name: $total (base $base)", style = MaterialTheme.typography.bodyMedium)
        if (canSpend) {
            Button(onClick = onAdd, colors = ButtonDefaults.buttonColors(containerColor = GothicColors.LifeCrimson)) {
                Text("+1", color = Color.White, fontSize = 11.sp)
            }
        }
    }
}

@Composable
private fun ResBadge(label: String, value: Int, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = color)
        Text("$value%", style = MaterialTheme.typography.titleSmall, color = if (value < 0) GothicColors.LifeBright else color)
    }
}

// ==================== INVENTORY, PAPERDOLL & SOCKETING (LANDSCAPE 2-COLUMN) ====================

@Composable
private fun InventoryAndEquipContent(snapshot: WorldSnapshot, viewModel: GameViewModel) {
    val hero = snapshot.hero
    var selectedItem by remember { mutableStateOf<GameItem?>(null) }
    var socketSourceItem by remember { mutableStateOf<GameItem?>(null) }

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Gold: ${hero.gold} | TP: ${hero.tpScrolls} | ID: ${hero.idScrolls} | Pack: ${hero.inventory.size}/40", style = MaterialTheme.typography.bodySmall, color = GothicColors.AccentGold)
            OutlinedButton(onClick = { viewModel.swapWeaponSet() }, border = BorderStroke(1.dp, GothicColors.BorderGold)) {
                Text("Swap Wep (${if (hero.activeWeaponSet == 0) "I" else "II"})", fontSize = 11.sp)
            }
        }

        val activeSocketSrc = socketSourceItem
        if (activeSocketSrc != null) {
            Surface(color = Color(0xFF2C1D0E), border = BorderStroke(1.dp, GothicColors.RarityRune), modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Socketing ${activeSocketSrc.name}: Tap any item with Open Sockets [ ]!", color = GothicColors.RarityRune, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                    TextButton(onClick = { socketSourceItem = null }) { Text("Cancel") }
                }
            }
        }

        Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            // Left Column: Equipped Paperdoll
            LazyColumn(modifier = Modifier.weight(0.46f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                item { Text("Equipped Paperdoll", style = MaterialTheme.typography.titleSmall, color = GothicColors.AccentGold) }
                items(EquipSlot.entries, key = { it.name }) { slot ->
                    val eq = hero.equipped[slot]
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(GothicColors.PanelElevated, RoundedCornerShape(6.dp))
                            .border(1.dp, if (eq != null) GothicColors.forRarity(eq.rarity).copy(alpha = 0.6f) else Color(0xFF2D2733), RoundedCornerShape(6.dp))
                            .clickable {
                                val src = socketSourceItem
                                if (src != null && eq != null && eq.openSockets > 0) {
                                    viewModel.socketItemFromInventory(eq.id, src.id, targetIsEquippedSlot = slot)
                                    socketSourceItem = null
                                } else if (eq != null) {
                                    selectedItem = eq
                                }
                            }
                            .padding(horizontal = 8.dp, vertical = 5.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(slot.label, style = MaterialTheme.typography.bodySmall)
                            Text(
                                text = eq?.let { "${it.displayTitle}${if (it.sockets > 0) " (${it.socketedItems.size}/${it.sockets})" else ""}" } ?: "— Empty —",
                                color = eq?.let { GothicColors.forRarity(it.rarity) } ?: GothicColors.MutedText,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        if (eq != null) {
                            TextButton(onClick = { viewModel.unequipSlot(slot) }) { Text("Off", fontSize = 10.sp) }
                        }
                    }
                }
            }

            // Right Column: Backpack + Selected Item Inspector
            Column(modifier = Modifier.weight(0.54f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    item { Text("Backpack & Active Charms (${hero.inventory.size}/40)", style = MaterialTheme.typography.titleSmall, color = GothicColors.AccentGold) }
                    items(hero.inventory, key = { it.id }) { item ->
                        ItemRowCard(
                            item = item,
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
                                        TextButton(onClick = { viewModel.identifyItem(item.id) }) { Text("ID", color = GothicColors.PortalBlue, fontSize = 10.sp) }
                                    } else if (item.category.isEquippable) {
                                        TextButton(onClick = { viewModel.equipItem(item.id) }) { Text("Equip", color = GothicColors.AccentGold, fontSize = 10.sp) }
                                    } else if (item.category.isPotion) {
                                        TextButton(onClick = { viewModel.movePotionToBelt(item.id) }) { Text("Belt", color = GothicColors.PoisonGreen, fontSize = 10.sp) }
                                    } else if (item.category == ItemCategory.RUNE || item.category == ItemCategory.GEM) {
                                        TextButton(onClick = { socketSourceItem = item }) { Text("Sock", color = GothicColors.RarityRune, fontSize = 10.sp) }
                                    }
                                    TextButton(onClick = { viewModel.moveInventoryToCube(item.id) }) { Text("Cube", fontSize = 10.sp) }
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

// ==================== 3-TREE SKILL PANEL ====================

@Composable
private fun SkillTreesContent(snapshot: WorldSnapshot, viewModel: GameViewModel) {
    val hero = snapshot.hero
    val trees = remember(hero.heroClass) { SkillCatalog.treesForClass(hero.heroClass) }
    var tabIndex by remember { mutableIntStateOf(0) }

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            "Unspent Skill Points: ${hero.unspentSkillPoints} | +${snapshot.derived.allSkillsBonus} All Skills from Gear",
            color = GothicColors.AccentGold,
            fontWeight = FontWeight.Bold
        )
        TabRow(selectedTabIndex = tabIndex, containerColor = GothicColors.PanelElevated) {
            trees.forEachIndexed { idx, (treeName, _) ->
                Tab(selected = tabIndex == idx, onClick = { tabIndex = idx }, text = { Text(treeName, fontSize = 12.sp) })
            }
        }
        val skills = trees.getOrNull(tabIndex)?.second.orEmpty()
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(skills, key = { it.id }) { skill ->
                val baseRank = hero.skillRanks[skill.id] ?: 0
                val effRank = StatCalculator.effectiveSkillRank(hero, skill.id, snapshot.derived.allSkillsBonus)
                val (dMin, dMax) = StatCalculator.computeSkillDamageRange(hero, snapshot.derived, skill)
                val unlockErr = StatCalculator.canUnlockSkill(hero, skill)
                val isAuraActive = hero.activeAuraId == skill.id

                Surface(
                    color = GothicColors.PanelElevated,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, if (isAuraActive) GothicColors.AccentGold else GothicColors.BorderGold.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("${skill.name} (Rank $baseRank${if (effRank > baseRank) " -> $effRank" else ""})", style = MaterialTheme.typography.titleSmall, color = GothicColors.AccentGold)
                            Text("Req Lv ${skill.reqLevel}", style = MaterialTheme.typography.bodySmall)
                        }
                        Text(skill.description, style = MaterialTheme.typography.bodySmall)
                        if (skill.baseMax > 0.0 || skill.weaponDamagePct > 0.0) {
                            Text(
                                "Damage: ${dMin.roundToInt()}–${dMax.roundToInt()} ${skill.damageType.label} | Mana: ${StatCalculator.skillManaCost(skill, effRank.coerceAtLeast(1)).roundToInt()}",
                                style = MaterialTheme.typography.labelMedium,
                                color = GothicColors.PortalBlue
                            )
                        }
                        skill.synergySkillId?.let { synId ->
                            val synName = SkillCatalog.get(synId)?.name ?: synId
                            val synRank = hero.skillRanks[synId] ?: 0
                            Text("Synergy: +${skill.synergyBonusPctPerRank.roundToInt()}%/rank from $synName (currently +${(synRank * skill.synergyBonusPctPerRank).roundToInt()}%)", style = MaterialTheme.typography.bodySmall, color = GothicColors.RaritySet)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Button(
                                onClick = { viewModel.spendSkillPoint(skill.id) },
                                enabled = unlockErr == null,
                                colors = ButtonDefaults.buttonColors(containerColor = GothicColors.LifeCrimson)
                            ) { Text("+1 Point", fontSize = 11.sp) }

                            if (effRank > 0 && skill.kind == SkillKind.AURA) {
                                OutlinedButton(onClick = { viewModel.bindSkillToHotbar(skill.id, 0) }) {
                                    Text(if (isAuraActive) "Active Aura" else "Activate Aura", fontSize = 11.sp)
                                }
                            } else if (effRank > 0 && skill.kind != SkillKind.PASSIVE) {
                                for (s in 0..3) {
                                    OutlinedButton(onClick = { viewModel.bindSkillToHotbar(skill.id, s) }) {
                                        Text("S${s + 1}", fontSize = 10.sp)
                                    }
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
    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            SectionBox("Items Inside Horadric Cube (${hero.cubeItems.size}/12)") {
                if (hero.cubeItems.isEmpty()) {
                    Text("Cube is empty. Add Gems, Runes, Potions, Gear, or Wirt's Leg below.", style = MaterialTheme.typography.bodySmall)
                } else {
                    hero.cubeItems.forEach { item ->
                        ItemRowCard(item = item, onClick = {}, trailing = {
                            TextButton(onClick = { viewModel.moveCubeToInventory(item.id) }) { Text("Remove", fontSize = 11.sp) }
                        })
                    }
                }
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { viewModel.transmuteCube() },
                        colors = ButtonDefaults.buttonColors(containerColor = GothicColors.AccentGold, contentColor = Color.Black)
                    ) { Text("TRANSMUTE", fontWeight = FontWeight.Bold) }
                    OutlinedButton(onClick = { viewModel.addTpScrollToCube() }) {
                        Text("+ Add TP Scroll (${hero.tpScrolls})", fontSize = 11.sp)
                    }
                }
            }
        }
        item {
            SectionBox("Add From Backpack") {
                hero.inventory.forEach { item ->
                    ItemRowCard(item = item, onClick = {}, trailing = {
                        TextButton(onClick = { viewModel.moveInventoryToCube(item.id) }) { Text("To Cube", fontSize = 11.sp) }
                    })
                }
            }
        }
        item {
            SectionBox("Horadric Cube Recipes & Runeword Quick Guide") {
                HoradricCubeEngine.recipeGuideLines.forEach { line ->
                    Text("• $line", style = MaterialTheme.typography.bodySmall)
                }
                Spacer(Modifier.height(4.dp))
                Text("Runewords (Socket exact runes in Normal/Superior gray gear):", style = MaterialTheme.typography.titleSmall, color = GothicColors.RarityRune)
                ItemCatalog.runewords.forEach { rw ->
                    Text("• ${rw.name}: ${rw.runeSequence.joinToString(" + ")} (${rw.allowedCategories.joinToString { it.displayName }})", style = MaterialTheme.typography.bodySmall, color = GothicColors.RarityUnique)
                }
            }
        }
    }
}

// ==================== QUEST LOG ====================

@Composable
private fun QuestLogContent(snapshot: WorldSnapshot, viewModel: GameViewModel) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(WorldCatalog.quests, key = { it.id }) { qDef ->
            val prog = snapshot.hero.quests[qDef.id]
            val status = prog?.status ?: QuestStatus.LOCKED
            val count = prog?.currentCount ?: 0
            Surface(
                color = GothicColors.PanelElevated,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, if (status == QuestStatus.COMPLETED) GothicColors.AccentGold else Color(0xFF332D38)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Act ${qDef.act}: ${qDef.title}", style = MaterialTheme.typography.titleSmall, color = GothicColors.AccentGold)
                        Text("Zone: ${WorldCatalog.zoneById[qDef.zoneId]?.name ?: qDef.zoneId} • Progress: $count / ${qDef.targetCount}", style = MaterialTheme.typography.bodySmall)
                        Text("Reward: ${qDef.rewardSummary}", style = MaterialTheme.typography.bodySmall, color = GothicColors.RaritySet)
                    }
                    when (status) {
                        QuestStatus.COMPLETED -> Button(onClick = { viewModel.claimQuestReward(qDef.id) }) { Text("Claim") }
                        QuestStatus.REWARD_CLAIMED -> Text("DONE", color = GothicColors.RaritySet, fontWeight = FontWeight.Bold)
                        QuestStatus.ACTIVE -> Text("ACTIVE", color = GothicColors.AccentGold, fontSize = 11.sp)
                        QuestStatus.LOCKED -> Text("LOCKED", color = GothicColors.MutedText, fontSize = 11.sp)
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
    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            SectionBox("Difficulty Tier (Unlocked: ${hero.highestUnlockedDifficulty.displayName})") {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Difficulty.entries.forEach { diff ->
                        val unlocked = diff.ordinal <= hero.highestUnlockedDifficulty.ordinal
                        val current = diff == hero.difficulty
                        Button(
                            onClick = { viewModel.switchDifficulty(diff) },
                            enabled = unlocked,
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (current) GothicColors.AccentGold else GothicColors.PanelDark,
                                contentColor = if (current) Color.Black else GothicColors.ParchmentText
                            )
                        ) {
                            Text(diff.displayName, fontSize = 11.sp)
                        }
                    }
                }
            }
        }
        items(WorldCatalog.zones.filter { it.hasWaypoint }, key = { it.id }) { zone ->
            val unlocked = zone.id in hero.unlockedWaypoints || zone.act == 1 && zone.isTown
            Surface(
                color = GothicColors.PanelElevated,
                shape = RoundedCornerShape(6.dp),
                border = BorderStroke(1.dp, if (zone.id == hero.currentZoneId) GothicColors.PortalBlue else Color(0xFF332D38)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Act ${zone.act} — ${zone.name}", style = MaterialTheme.typography.titleSmall, color = if (unlocked) GothicColors.PortalBlue else GothicColors.MutedText)
                        Text(if (zone.isTown) "Safe Town Sanctuary" else "Area Level ${zone.areaLevel + hero.difficulty.monsterLevelBonus}", style = MaterialTheme.typography.bodySmall)
                    }
                    Button(onClick = { viewModel.travelViaWaypoint(zone.id) }, enabled = unlocked) {
                        Text(if (unlocked) "Travel" else "Locked", fontSize = 11.sp)
                    }
                }
            }
        }
    }
}

// ==================== TOWN SERVICES ====================

@Composable
private fun TownCainContent(snapshot: WorldSnapshot, viewModel: GameViewModel) {
    val unidCount = snapshot.hero.inventory.count { !it.identified }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("\"Stay awhile and listen!\" — Deckard Cain identifies every item in your backpack for free.", style = MaterialTheme.typography.bodyMedium)
        Text("Unidentified items in pack: $unidCount", color = GothicColors.AccentGold)
        Button(
            onClick = { viewModel.cainIdentifyAll() },
            colors = ButtonDefaults.buttonColors(containerColor = GothicColors.AccentGold, contentColor = Color.Black)
        ) { Text("Identify All Items (Free)") }
    }
}

@Composable
private fun TownHealerContent(snapshot: WorldSnapshot, viewModel: GameViewModel) {
    val hero = snapshot.hero
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Gold: ${hero.gold} | TP Scrolls: ${hero.tpScrolls} | ID Scrolls: ${hero.idScrolls}", color = GothicColors.AccentGold)
        Button(onClick = { viewModel.healerFullRestore() }, modifier = Modifier.fillMaxWidth()) {
            Text("Heal Life, Mana & Stamina (Free)")
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedButton(onClick = { viewModel.buyConsumable("HP") }, modifier = Modifier.weight(1f)) { Text("Buy HP Pot") }
            OutlinedButton(onClick = { viewModel.buyConsumable("MP") }, modifier = Modifier.weight(1f)) { Text("Buy MP Pot") }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedButton(onClick = { viewModel.buyConsumable("TP") }, modifier = Modifier.weight(1f)) { Text("TP Scroll (50g)") }
            OutlinedButton(onClick = { viewModel.buyConsumable("ID") }, modifier = Modifier.weight(1f)) { Text("ID Scroll (40g)") }
        }
        HorizontalDivider(color = GothicColors.BorderGold.copy(alpha = 0.4f))
        Text("Akara Stat & Skill Reset (Respecs left: ${hero.respecsRemaining})", style = MaterialTheme.typography.titleSmall, color = GothicColors.AccentGold)
        Button(
            onClick = { viewModel.respecStatsAndSkills() },
            enabled = hero.respecsRemaining > 0,
            colors = ButtonDefaults.buttonColors(containerColor = GothicColors.LifeCrimson)
        ) { Text("Reset All Stats & Skills") }
    }
}

@Composable
private fun TownBlacksmithContent(state: GameUiState, snapshot: WorldSnapshot, viewModel: GameViewModel) {
    val hero = snapshot.hero
    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Gold: ${hero.gold} | Larzuk Sockets: ${hero.socketRewardsRemaining}", color = GothicColors.AccentGold)
                Button(onClick = { viewModel.repairAllEquipped() }) { Text("Repair All (75g)", fontSize = 11.sp) }
            }
        }
        item { Text("Blacksmith Wares (Runeword Bases & Magic Gear)", style = MaterialTheme.typography.titleSmall, color = GothicColors.AccentGold) }
        items(state.vendorStock, key = { it.id }) { item ->
            val price = (item.goldValue * 2).coerceAtLeast(50)
            ItemRowCard(item = item, onClick = {}, trailing = {
                Button(onClick = { viewModel.buyVendorItem(item.id) }) { Text("Buy ${price}g", fontSize = 11.sp) }
            })
        }
        item { Text("Sell From Backpack (or Add Larzuk Sockets)", style = MaterialTheme.typography.titleSmall, color = GothicColors.AccentGold) }
        items(hero.inventory, key = { "sell_${it.id}" }) { item ->
            val sellVal = (item.goldValue / 2).coerceAtLeast(10)
            ItemRowCard(item = item, onClick = {}, trailing = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (hero.socketRewardsRemaining > 0 && item.sockets == 0 && (item.category.isWeapon || item.category.isArmorPiece)) {
                        TextButton(onClick = { viewModel.larzukAddSockets(item.id) }) { Text("Socket", color = GothicColors.RarityRune, fontSize = 11.sp) }
                    }
                    TextButton(onClick = { viewModel.sellInventoryItem(item.id) }) { Text("Sell +${sellVal}g", color = GothicColors.AccentGold, fontSize = 11.sp) }
                }
            })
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
    LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        item {
            Text("Gold: ${hero.gold} • Each mystery gamble costs $cost Gold (Chance at Rare, Set & Unique!)", color = GothicColors.AccentGold)
        }
        items(categories) { cat ->
            Row(
                modifier = Modifier.fillMaxWidth().background(GothicColors.PanelElevated, RoundedCornerShape(6.dp)).padding(10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Mystery ${cat.displayName}", style = MaterialTheme.typography.bodyMedium)
                Button(onClick = { viewModel.gambleCategory(cat) }) { Text("Gamble (${cost}g)", fontSize = 11.sp) }
            }
        }
    }
}

@Composable
private fun TownMercenaryContent(snapshot: WorldSnapshot, viewModel: GameViewModel) {
    val hero = snapshot.hero
    val merc = hero.mercenary
    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            SectionBox("Active Mercenary") {
                if (!merc.hired) {
                    Text("No mercenary hired yet. Hire a companion below!", style = MaterialTheme.typography.bodySmall)
                } else {
                    Text("${merc.name} — Lv ${merc.level} ${merc.type.displayName} (${if (merc.alive) "ALIVE" else "FALLEN"})", color = GothicColors.AccentGold)
                    Text("Aura: ${merc.type.signatureAura} | Weapon: ${merc.weapon?.name ?: "Default"} | Armor: ${merc.armor?.name ?: "None"} | Helm: ${merc.helm?.name ?: "None"}", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        item { Text("Hire or Revive Companion (Gold: ${hero.gold})", style = MaterialTheme.typography.titleSmall, color = GothicColors.AccentGold) }
        items(MercenaryType.entries) { type ->
            val cost = type.hireCostBase + hero.level * 30
            Row(
                modifier = Modifier.fillMaxWidth().background(GothicColors.PanelElevated, RoundedCornerShape(6.dp)).padding(10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Act ${type.actOrigin}: ${type.displayName}", style = MaterialTheme.typography.titleSmall, color = GothicColors.PortalBlue)
                    Text("${type.roleLabel} • Aura: ${type.signatureAura}", style = MaterialTheme.typography.bodySmall)
                }
                Button(onClick = { viewModel.hireOrReviveMercenary(type) }) { Text("${cost}g", fontSize = 11.sp) }
            }
        }
        if (merc.hired) {
            item { Text("Equip Mercenary from Backpack (Weapon / Armor / Helm)", style = MaterialTheme.typography.titleSmall, color = GothicColors.AccentGold) }
            items(hero.inventory.filter { it.identified && (it.category.isWeapon || it.category == ItemCategory.ARMOR || it.category == ItemCategory.HELM) }) { item ->
                ItemRowCard(item = item, onClick = {}, trailing = {
                    TextButton(onClick = { viewModel.equipMercenaryFromInventory(item.id) }) { Text("Give Merc", fontSize = 11.sp) }
                })
            }
        }
    }
}

@Composable
private fun TownStashContent(state: GameUiState, snapshot: WorldSnapshot, viewModel: GameViewModel) {
    val hero = snapshot.hero
    var tab by remember { mutableIntStateOf(0) }
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Carried: ${hero.gold}g | Stashed: ${hero.stashGold}g", color = GothicColors.AccentGold, style = MaterialTheme.typography.bodySmall)
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                OutlinedButton(onClick = { viewModel.depositGoldToStash(500) }) { Text("+500g", fontSize = 10.sp) }
                OutlinedButton(onClick = { viewModel.withdrawGoldFromStash(500) }) { Text("-500g", fontSize = 10.sp) }
            }
        }
        TabRow(selectedTabIndex = tab, containerColor = GothicColors.PanelElevated) {
            Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Personal (${hero.personalStash.size})", fontSize = 12.sp) })
            Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Shared (${state.account.sharedStash.size})", fontSize = 12.sp) })
        }
        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            val stashItems = if (tab == 0) hero.personalStash else state.account.sharedStash
            items(stashItems, key = { "st_${it.id}" }) { item ->
                ItemRowCard(item = item, onClick = {}, trailing = {
                    TextButton(onClick = { viewModel.withdrawStashedItem(item.id, fromShared = tab == 1) }) { Text("Take", fontSize = 11.sp) }
                })
            }
            item { Text("Deposit From Backpack", style = MaterialTheme.typography.titleSmall, color = GothicColors.AccentGold) }
            items(hero.inventory, key = { "dep_${it.id}" }) { item ->
                ItemRowCard(item = item, onClick = {}, trailing = {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextButton(onClick = { viewModel.stashItem(item.id, toShared = false) }) { Text("Personal", fontSize = 10.sp) }
                        TextButton(onClick = { viewModel.stashItem(item.id, toShared = true) }) { Text("Shared", color = GothicColors.AccentGold, fontSize = 10.sp) }
                    }
                })
            }
        }
    }
}

// ==================== SHARED ITEM & SECTION WIDGETS ====================

@Composable
private fun SectionBox(title: String, content: @Composable () -> Unit) {
    Surface(
        color = GothicColors.PanelElevated,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, GothicColors.BorderGold.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = GothicColors.AccentGold)
            content()
        }
    }
}

@Composable
private fun KeyValRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall)
        Text(value, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
private fun ItemRowCard(
    item: GameItem,
    onClick: () -> Unit,
    trailing: @Composable () -> Unit
) {
    val col = GothicColors.forRarity(item.rarity)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(GothicColors.PanelElevated, RoundedCornerShape(6.dp))
            .border(1.dp, col.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
            .clickable { onClick() }
            .padding(horizontal = 8.dp, vertical = 5.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "${item.displayTitle}${if (item.sockets > 0) " (${item.socketedItems.size}/${item.sockets})" else ""}",
                color = col,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "${item.rarity.displayName} ${item.category.displayName}${if (item.ethereal) " • Ethereal" else ""}",
                style = MaterialTheme.typography.bodySmall
            )
        }
        trailing()
    }
}

@Composable
private fun ItemDetailCard(item: GameItem, onDismiss: () -> Unit, onDrop: () -> Unit) {
    val col = GothicColors.forRarity(item.rarity)
    val s = item.effectiveStats
    Surface(
        color = Color(0xFF0F0D13),
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.5.dp, col),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(item.displayTitle, color = col, style = MaterialTheme.typography.titleSmall)
                Row {
                    TextButton(onClick = onDrop) { Text("Drop", color = GothicColors.LifeBright, fontSize = 11.sp) }
                    TextButton(onClick = onDismiss) { Text("Hide", fontSize = 11.sp) }
                }
            }
            if (!item.identified) {
                Text("Unidentified — Use a Scroll of Identify or Deckard Cain.", color = GothicColors.LifeBright, style = MaterialTheme.typography.bodySmall)
            } else {
                val lines = buildList {
                    if (s.maxDamage > 0) add("Damage: ${s.minDamage}–${s.maxDamage} (+${s.enhancedDamagePct}% ED)")
                    if (s.defense > 0) add("Defense: ${s.defense} (+${s.enhancedDefensePct}% ED)")
                    if (s.blockChance > 0) add("Block Chance: ${s.blockChance}%")
                    if (s.allSkills > 0) add("+${s.allSkills} to All Skills")
                    if (s.strength > 0 || s.dexterity > 0 || s.vitality > 0 || s.energy > 0) {
                        add("Attributes: +${s.strength} STR, +${s.dexterity} DEX, +${s.vitality} VIT, +${s.energy} ENE")
                    }
                    if (s.life > 0 || s.mana > 0) add("+${s.life} Life, +${s.mana} Mana")
                    if (s.allRes > 0) add("All Resistances +${s.allRes}%")
                    if (s.fireRes > 0 || s.coldRes > 0 || s.lightningRes > 0 || s.poisonRes > 0) {
                        add("Resists: F+${s.fireRes}% C+${s.coldRes}% L+${s.lightningRes}% P+${s.poisonRes}%")
                    }
                    if (s.ias > 0 || s.fcr > 0 || s.fhr > 0 || s.frw > 0) {
                        add("Speed: +${s.ias}% IAS, +${s.fcr}% FCR, +${s.fhr}% FHR, +${s.frw}% FRW")
                    }
                    if (s.lifeLeech > 0 || s.manaLeech > 0) add("Leech: ${s.lifeLeech}% Life, ${s.manaLeech}% Mana")
                    if (s.crushingBlow > 0 || s.deadlyStrike > 0) add("Crushing Blow ${s.crushingBlow}% | Deadly Strike ${s.deadlyStrike}%")
                    if (s.magicFind > 0 || s.goldFind > 0) add("Magic Find +${s.magicFind}% | Gold Find +${s.goldFind}%")
                    if (s.damageReducePct > 0) add("Physical Damage Reduced by ${s.damageReducePct}%")
                    if (item.sockets > 0) add("Sockets: ${item.socketedItems.size}/${item.sockets} (${item.socketedItems.joinToString { it.baseName }})")
                    add("Requires Lv ${s.reqLevel}, STR ${s.reqStr}, DEX ${s.reqDex} | Value ${item.goldValue}g")
                }
                lines.forEach { Text(it, style = MaterialTheme.typography.bodySmall, color = GothicColors.ParchmentText) }
                if (item.specialEffectNote.isNotBlank()) {
                    Text(item.specialEffectNote, style = MaterialTheme.typography.bodySmall, color = GothicColors.AccentGold)
                }
            }
        }
    }
}
