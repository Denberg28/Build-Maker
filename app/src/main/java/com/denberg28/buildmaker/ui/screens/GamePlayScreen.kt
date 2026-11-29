package com.denberg28.buildmaker.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.denberg28.buildmaker.content.SkillCatalog
import com.denberg28.buildmaker.domain.StatCalculator
import com.denberg28.buildmaker.domain.WorldSnapshot
import com.denberg28.buildmaker.model.ItemCategory
import com.denberg28.buildmaker.ui.components.AUTOMAP_HEIGHT_DP
import com.denberg28.buildmaker.ui.components.IsometricArenaCanvas
import com.denberg28.buildmaker.ui.modals.ActiveGameModalHost
import com.denberg28.buildmaker.ui.state.ActiveModal
import com.denberg28.buildmaker.ui.state.GameUiState
import com.denberg28.buildmaker.ui.state.GameViewModel
import com.denberg28.buildmaker.ui.theme.GothicColors
import java.util.Locale
import kotlin.math.hypot
import kotlin.math.roundToInt

// UI — Clean, Ergonomic Landscape Mobile Diablo II HUD
// Uncluttered collapsible top menu, inward-shifted comfortable thumbstick & non-overlapping skill arc,
// hold-to-attack primary orb, sleek bottom-center Life/Mana/Belt console, and unobstructed upper-right Automap.
@Composable
fun GamePlayScreen(
    state: GameUiState,
    snapshot: WorldSnapshot,
    viewModel: GameViewModel
) {
    val hero = snapshot.hero
    val derived = snapshot.derived
    val nearbyBoss = snapshot.monsters.firstOrNull { it.alive && it.archetype.isBoss }
    var menuDrawerOpen by remember { mutableStateOf(false) }

    val unspentTotal = hero.unspentStatPoints + hero.unspentSkillPoints

    Box(modifier = Modifier.fillMaxSize().background(GothicColors.ObsidianBg)) {
        // 1. Fullscreen Proportional 2.5D Isometric World + Upper-Right Fog-of-War Automap
        IsometricArenaCanvas(
            snapshot = snapshot,
            showAutomap = state.showAutomap,
            onTapWorld = viewModel::tapWorld,
            modifier = Modifier.fillMaxSize()
        )

        // 2. Top-Left Uncluttered Status Pill + 3 Compact Primary Buttons (☰ Menu, Bag, Build)
        Column(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 14.dp, top = 8.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Compact Menu Toggle
                HudMiniChip(
                    text = if (menuDrawerOpen) "✕" else "☰",
                    active = menuDrawerOpen,
                    highlight = !menuDrawerOpen && unspentTotal > 0
                ) { menuDrawerOpen = !menuDrawerOpen }

                // Compact Location & Gold Badge
                Surface(
                    color = Color(0xBB120F15),
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, GothicColors.BorderGold.copy(alpha = 0.6f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "A${snapshot.dungeon.zone.act} • ${snapshot.dungeon.zone.name.substringBefore(" &")}",
                            style = MaterialTheme.typography.titleSmall,
                            color = GothicColors.AccentGold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text("Lv${hero.level} • ${hero.gold}g", style = MaterialTheme.typography.labelMedium)
                    }
                }

                // Just 2 Instant-Access Quick Pills (Bag + Stats/Skills if points pending or Town Sell)
                HudMiniChip("Bag ${hero.inventory.size}") {
                    menuDrawerOpen = false
                    viewModel.openModal(ActiveModal.INVENTORY)
                }
                if (snapshot.dungeon.zone.isTown) {
                    HudMiniChip("Sell", highlight = true) {
                        menuDrawerOpen = false
                        viewModel.openModal(ActiveModal.TOWN_BLACKSMITH)
                    }
                } else if (unspentTotal > 0) {
                    HudMiniChip("+$unspentTotal Pts", highlight = true) {
                        menuDrawerOpen = false
                        viewModel.openModal(if (hero.unspentSkillPoints > 0) ActiveModal.SKILLS else ActiveModal.CHARACTER)
                    }
                }
            }

            // Collapsible Clean Floating Drawer (zero permanent clutter!)
            if (menuDrawerOpen) {
                Surface(
                    color = Color(0xEA141118),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, GothicColors.BorderGold),
                    modifier = Modifier.width(310.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            HudMiniChip("Stats${if (hero.unspentStatPoints > 0) "+${hero.unspentStatPoints}" else ""}", highlight = hero.unspentStatPoints > 0, modifier = Modifier.weight(1f)) {
                                menuDrawerOpen = false; viewModel.openModal(ActiveModal.CHARACTER)
                            }
                            HudMiniChip("Skills${if (hero.unspentSkillPoints > 0) "+${hero.unspentSkillPoints}" else ""}", highlight = hero.unspentSkillPoints > 0, modifier = Modifier.weight(1f)) {
                                menuDrawerOpen = false; viewModel.openModal(ActiveModal.SKILLS)
                            }
                            HudMiniChip("Forge", modifier = Modifier.weight(1f)) {
                                menuDrawerOpen = false; viewModel.openModal(ActiveModal.FORGE)
                            }
                            HudMiniChip("Cube", modifier = Modifier.weight(1f)) {
                                menuDrawerOpen = false; viewModel.openModal(ActiveModal.HORADRIC_CUBE)
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            HudMiniChip("Quests", modifier = Modifier.weight(1f)) {
                                menuDrawerOpen = false; viewModel.openModal(ActiveModal.QUESTS)
                            }
                            HudMiniChip("Waypoints", modifier = Modifier.weight(1f)) {
                                menuDrawerOpen = false; viewModel.openModal(ActiveModal.WAYPOINTS)
                            }
                            HudMiniChip("Merc", modifier = Modifier.weight(1f)) {
                                menuDrawerOpen = false; viewModel.openModal(ActiveModal.TOWN_MERCENARY)
                            }
                            HudMiniChip("Title", modifier = Modifier.weight(1f)) {
                                menuDrawerOpen = false; viewModel.exitToTitleScreen()
                            }
                        }
                        if (snapshot.dungeon.zone.isTown) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                HudMiniChip("Stash", modifier = Modifier.weight(1f)) {
                                    menuDrawerOpen = false; viewModel.openModal(ActiveModal.TOWN_STASH)
                                }
                                HudMiniChip("Cain", modifier = Modifier.weight(1f)) {
                                    menuDrawerOpen = false; viewModel.openModal(ActiveModal.TOWN_CAIN)
                                }
                                HudMiniChip("Heal", modifier = Modifier.weight(1f)) {
                                    menuDrawerOpen = false; viewModel.openModal(ActiveModal.TOWN_HEALER)
                                }
                                HudMiniChip("Gamble", modifier = Modifier.weight(1f)) {
                                    menuDrawerOpen = false; viewModel.openModal(ActiveModal.TOWN_GAMBLER)
                                }
                            }
                        }
                    }
                }
            }

            // Tiny Active Buff Chips tucked neatly under Top-Left
            if (!menuDrawerOpen && (snapshot.buffs.shrineName != null || snapshot.buffs.battleOrdersSec > 0.0)) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    snapshot.buffs.shrineName?.let { name ->
                        Text(
                            text = "${name.substringBefore(" (")} ${snapshot.buffs.shrineSec.roundToInt()}s",
                            style = MaterialTheme.typography.labelMedium,
                            color = GothicColors.AccentGold,
                            fontSize = 10.sp,
                            modifier = Modifier.background(Color(0xAA141118), RoundedCornerShape(4.dp)).padding(horizontal = 5.dp, vertical = 2.dp)
                        )
                    }
                    if (snapshot.buffs.battleOrdersSec > 0.0) {
                        Text(
                            text = "BO ${snapshot.buffs.battleOrdersSec.roundToInt()}s",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(0xFFFBBF24),
                            fontSize = 10.sp,
                            modifier = Modifier.background(Color(0xAA141118), RoundedCornerShape(4.dp)).padding(horizontal = 5.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }

        // 3. Minimal Audio & Map Toggles tucked cleanly UNDER the Upper-Right Automap (zero top clutter!)
        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(
                    end = 10.dp,
                    top = if (state.showAutomap) AUTOMAP_HEIGHT_DP + 12.dp else 8.dp
                ),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            HudMiniChip(if (state.showAutomap) "Map" else "Map+", active = state.showAutomap) { viewModel.toggleAutomap() }
            HudMiniChip(if (state.ambientMuted) "Mus×" else "Mus", active = !state.ambientMuted && !state.soundMuted) { viewModel.toggleAmbient() }
            HudMiniChip(if (state.soundMuted) "SFX×" else "SFX", active = !state.soundMuted) { viewModel.toggleMute() }
        }

        // 4. Top-Center Boss Health Bar & Transient Status Toast
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            if (nearbyBoss != null) {
                val frac = (nearbyBoss.hp / nearbyBoss.maxHp.coerceAtLeast(1.0)).coerceIn(0.0, 1.0).toFloat()
                Surface(
                    color = Color(0xDD1A0808),
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, GothicColors.AccentGold),
                    modifier = Modifier.width(230.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(nearbyBoss.displayName, style = MaterialTheme.typography.bodySmall, color = GothicColors.RarityUnique, fontWeight = FontWeight.Bold)
                        Box(modifier = Modifier.fillMaxWidth().height(6.dp).background(Color(0xFF2B0A0A), RoundedCornerShape(3.dp))) {
                            Box(modifier = Modifier.fillMaxWidth(frac).height(6.dp).background(GothicColors.LifeBright, RoundedCornerShape(3.dp)))
                        }
                    }
                }
            }
            snapshot.statusBanner?.let { banner ->
                Text(
                    text = banner,
                    style = MaterialTheme.typography.bodySmall,
                    color = GothicColors.AccentGold,
                    fontSize = 10.5.sp,
                    modifier = Modifier
                        .background(Color(0xCC0D0A0E), RoundedCornerShape(6.dp))
                        .border(1.dp, GothicColors.BorderGold.copy(alpha = 0.55f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
        }

        // 5. Inward-Shifted Ergonomic Left Thumbstick (easy thumb reach on wide 20:9 phones!)
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 52.dp, bottom = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                HudMiniChip(if (snapshot.isRunning) "RUN" else "WLK", active = snapshot.isRunning) { viewModel.toggleRunWalk() }
                HudMiniChip("Wep ${if (hero.activeWeaponSet == 0) "I" else "II"}") { viewModel.swapWeaponSet() }
            }
            VirtualThumbstick(
                onVectorChange = { sx, sy ->
                    val wx = sx + sy
                    val wy = sy - sx
                    val len = hypot(wx, wy)
                    if (len > 0.08) viewModel.setJoystick(wx / len, wy / len) else viewModel.stopMovement()
                }
            )
        }

        // 6. Sleek Bottom-Center Diablo II Console (Life Orb | 4 Belt + TP + XP/Stam | Mana Orb)
        Surface(
            color = Color(0xDD110E14),
            shape = RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp),
            border = BorderStroke(1.5.dp, GothicColors.BorderGold),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .width(264.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                LiquidResourceGlobe(
                    current = hero.currentHp,
                    max = derived.maxLife,
                    topColor = GothicColors.LifeBright,
                    bottomColor = Color(0xFF5A0808),
                    label = "HP",
                    modifier = Modifier.size(48.dp)
                )
                Spacer(Modifier.width(5.dp))
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        for (slot in 0 until 4) {
                            val pot = hero.belt.getOrNull(slot)
                            val potColor = when (pot?.category) {
                                ItemCategory.POTION_HEALTH -> GothicColors.LifeBright
                                ItemCategory.POTION_MANA -> GothicColors.ManaBright
                                ItemCategory.POTION_REJUV, ItemCategory.POTION_FULL_REJUV -> Color(0xFFC084FC)
                                else -> Color(0xFF374151)
                            }
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(25.dp)
                                    .background(Color(0xFF1A1620), RoundedCornerShape(4.dp))
                                    .border(1.dp, potColor, RoundedCornerShape(4.dp))
                                    .clickable { viewModel.useBeltSlot(slot) }
                            ) {
                                Text(
                                    text = when (pot?.category) {
                                        ItemCategory.POTION_HEALTH -> "HP"
                                        ItemCategory.POTION_MANA -> "MP"
                                        ItemCategory.POTION_REJUV -> "RV"
                                        ItemCategory.POTION_FULL_REJUV -> "FR"
                                        else -> "${slot + 1}"
                                    },
                                    color = if (pot != null) potColor else GothicColors.MutedText,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        HudMiniChip("TP", active = snapshot.activeTownPortalReturnZoneId != null) {
                            viewModel.openTownPortal()
                        }
                    }

                    val stamFrac = (hero.currentStamina / derived.maxStamina.coerceAtLeast(1.0)).coerceIn(0.0, 1.0).toFloat()
                    Box(modifier = Modifier.fillMaxWidth().height(3.dp).background(Color(0xFF27211A), RoundedCornerShape(2.dp))) {
                        Box(modifier = Modifier.fillMaxWidth(stamFrac).height(3.dp).background(GothicColors.StaminaGold, RoundedCornerShape(2.dp)))
                    }
                    val lvlStartXp = StatCalculator.xpRequiredForLevel(hero.level)
                    val lvlSpan = StatCalculator.xpToNextLevel(hero.level).coerceAtLeast(1L)
                    val xpFrac = ((hero.xp - lvlStartXp).toDouble() / lvlSpan.toDouble()).coerceIn(0.0, 1.0).toFloat()
                    Box(modifier = Modifier.fillMaxWidth().height(4.dp).background(Color(0xFF1F1912), RoundedCornerShape(2.dp))) {
                        Box(modifier = Modifier.fillMaxWidth(xpFrac).height(4.dp).background(GothicColors.XpAmber, RoundedCornerShape(2.dp)))
                    }
                }
                Spacer(Modifier.width(5.dp))
                LiquidResourceGlobe(
                    current = hero.currentMana,
                    max = derived.maxMana,
                    topColor = GothicColors.ManaBright,
                    bottomColor = Color(0xFF0A1D56),
                    label = "MP",
                    modifier = Modifier.size(48.dp)
                )
            }
        }

        // 7. Inward-Shifted Ergonomic Curved Thumb-Arc Skill Cluster (zero overlap + hold-to-attack!)
        val skills = hero.hotbarSkillIds.take(4)
        val hasNearbyDrop = snapshot.groundDrops.any { hypot(it.x - snapshot.playerX, it.y - snapshot.playerY) <= 2.6 }
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 48.dp, bottom = 14.dp)
                .size(width = 188.dp, height = 160.dp)
        ) {
            // Loot / Use Pill cleanly spaced upper-left of the skill arc
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset(x = 8.dp, y = 24.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (hasNearbyDrop) GothicColors.AccentGold else Color(0xCC1E1A24))
                    .border(1.2.dp, GothicColors.BorderGold, RoundedCornerShape(14.dp))
                    .clickable { viewModel.interactNearest() }
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Text(
                    text = if (hasNearbyDrop) "LOOT" else "USE",
                    color = if (hasNearbyDrop) Color.Black else GothicColors.ParchmentText,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            // 4 Skill Orbs (44dp) cleanly spaced around the 66dp ATK orb with >= 8dp gap between every circle!
            // S1: Left of ATK
            Box(modifier = Modifier.align(Alignment.BottomEnd).offset(x = (-78).dp, y = (-4).dp)) {
                SkillSlotView(skills.getOrNull(0), 0, snapshot, viewModel)
            }
            // S2: Lower-diagonal up-left
            Box(modifier = Modifier.align(Alignment.BottomEnd).offset(x = (-92).dp, y = (-56).dp)) {
                SkillSlotView(skills.getOrNull(1), 1, snapshot, viewModel)
            }
            // S3: Upper-diagonal up-left
            Box(modifier = Modifier.align(Alignment.BottomEnd).offset(x = (-54).dp, y = (-98).dp)) {
                SkillSlotView(skills.getOrNull(2), 2, snapshot, viewModel)
            }
            // S4: Directly above ATK
            Box(modifier = Modifier.align(Alignment.BottomEnd).offset(x = (-6).dp, y = (-84).dp)) {
                SkillSlotView(skills.getOrNull(3), 3, snapshot, viewModel)
            }

            // Primary Attack Orb with Hold-to-Attack continuous combat!
            var attackHeld by remember { mutableStateOf(false) }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(66.dp)
                    .clip(CircleShape)
                    .background(if (attackHeld) Color(0xFFB91C1C) else Color(0xFF8C1414))
                    .border(if (attackHeld) 3.dp else 2.2.dp, GothicColors.AccentGold, CircleShape)
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false)
                            attackHeld = true
                            viewModel.setHoldingAttack(true)
                            try {
                                do {
                                    val event = awaitPointerEvent()
                                } while (event.changes.any { it.pressed })
                            } finally {
                                attackHeld = false
                                viewModel.setHoldingAttack(false)
                            }
                        }
                    }
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("⚔", color = Color(0xFFFDE68A), fontSize = 15.sp)
                    Text("ATK", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 11.sp)
                }
            }
        }

        // 8. Hardcore Death Memorial Overlay
        if (hero.hardcore && !hero.alive) {
            Box(
                modifier = Modifier.fillMaxSize().background(Color(0xCC000000)),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    color = GothicColors.PanelDark,
                    border = BorderStroke(2.dp, GothicColors.LifeBright),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.padding(24.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("YOU HAVE DIED", style = MaterialTheme.typography.headlineSmall, color = GothicColors.LifeBright)
                        Text("Your deeds of valor will be remembered.", style = MaterialTheme.typography.titleMedium)
                        Text("${hero.name} — Lv ${hero.level} HC ${hero.heroClass.displayName}", style = MaterialTheme.typography.bodySmall)
                        Button(onClick = { viewModel.exitToTitleScreen() }) {
                            Text("Return to Campfire")
                        }
                    }
                }
            }
        }

        // 9. Floating Non-Full-Screen Gothic Modal Host
        if (state.activeModal != ActiveModal.NONE) {
            ActiveGameModalHost(
                modal = state.activeModal,
                state = state,
                snapshot = snapshot,
                viewModel = viewModel
            )
        }
    }
}

@Composable
private fun SkillSlotView(
    skillId: String?,
    slotIndex: Int,
    snapshot: WorldSnapshot,
    viewModel: GameViewModel
) {
    val skillDef = skillId?.let { SkillCatalog.get(it) }
    val cd = skillId?.let { snapshot.skillCooldowns[it] ?: 0.0 } ?: 0.0
    SkillActionButton(
        label = skillDef?.name?.take(6) ?: "S${slotIndex + 1}",
        cooldownSec = cd,
        enabled = skillDef != null,
        onClick = { if (skillId != null) viewModel.castSkill(skillId) else viewModel.openModal(ActiveModal.SKILLS) }
    )
}

@Composable
private fun LiquidResourceGlobe(
    current: Double,
    max: Double,
    topColor: Color,
    bottomColor: Color,
    label: String,
    modifier: Modifier = Modifier
) {
    val fraction = (current / max.coerceAtLeast(1.0)).coerceIn(0.0, 1.0).toFloat()
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            if (size.width <= 2f || size.height <= 2f) return@Canvas
            val r = (size.minDimension / 2f).coerceAtLeast(2f)
            val center = Offset(size.width / 2f, size.height / 2f)
            val clipCircle = Path().apply { addOval(Rect(center.x - r, center.y - r, center.x + r, center.y + r)) }

            drawCircle(Color(0xFF141118), radius = r, center = center)
            clipPath(clipCircle) {
                if (fraction > 0.005f) {
                    val fillTop = (size.height * (1f - fraction)).coerceAtMost(size.height - 1f)
                    drawRect(
                        brush = Brush.verticalGradient(listOf(topColor, bottomColor), startY = fillTop, endY = size.height),
                        topLeft = Offset(0f, fillTop),
                        size = Size(size.width, (size.height - fillTop).coerceAtLeast(1f))
                    )
                }
                val specRadius = (r * 0.65f).coerceAtLeast(2f)
                drawCircle(
                    brush = Brush.radialGradient(listOf(Color(0x66FFFFFF), Color.Transparent), Offset(r * 0.65f, r * 0.6f), specRadius),
                    radius = specRadius,
                    center = Offset(r * 0.65f, r * 0.6f)
                )
            }
            drawCircle(GothicColors.BorderGold, radius = (r - 1.5f).coerceAtLeast(1f), center = center, style = Stroke(2.2f))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("${current.roundToInt()}", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 10.sp)
            Text(label, color = Color(0xFFE2E8F0), fontSize = 7.5.sp)
        }
    }
}

// Input — Zero-drift VirtualThumbstick using low-level awaitEachGesture with guaranteed finally { stop }
@Composable
private fun VirtualThumbstick(
    onVectorChange: (Double, Double) -> Unit,
    modifier: Modifier = Modifier
) {
    var knobFraction by remember { mutableStateOf(Offset.Zero) }

    Box(
        modifier = modifier
            .size(106.dp)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val maxTravelPx = (size.width * 0.34f).coerceAtLeast(20f)
                    val pointerId = down.id

                    fun updateFromPos(pos: Offset) {
                        val delta = pos - center
                        val dist = hypot(delta.x.toDouble(), delta.y.toDouble()).toFloat()
                        val clamped = if (dist > maxTravelPx) {
                            Offset(delta.x / dist * maxTravelPx, delta.y / dist * maxTravelPx)
                        } else delta
                        val frac = Offset(clamped.x / maxTravelPx, clamped.y / maxTravelPx)
                        knobFraction = frac
                        onVectorChange(frac.x.toDouble(), frac.y.toDouble())
                    }

                    updateFromPos(down.position)
                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                            if (!change.pressed) break
                            change.consume()
                            updateFromPos(change.position)
                        }
                    } finally {
                        knobFraction = Offset.Zero
                        onVectorChange(0.0, 0.0)
                    }
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            if (size.width <= 2f || size.height <= 2f) return@Canvas
            val center = Offset(size.width / 2f, size.height / 2f)
            val outerR = (size.minDimension / 2f).coerceAtLeast(8f)
            val innerR = outerR * 0.52f
            val knobR = 20.dp.toPx().coerceAtMost(outerR * 0.42f)
            val travel = (outerR - knobR - 4.dp.toPx()).coerceAtLeast(6f)

            drawCircle(Color(0x66120F15), radius = outerR, center = center)
            drawCircle(GothicColors.BorderGold.copy(alpha = 0.65f), radius = outerR - 1.5.dp.toPx(), center = center, style = Stroke(2.dp.toPx()))
            drawCircle(GothicColors.BorderGold.copy(alpha = 0.22f), radius = innerR, center = center, style = Stroke(1.dp.toPx()))

            val tick = 4.5.dp.toPx()
            val edge = outerR - 5.dp.toPx()
            drawLine(GothicColors.BorderGold.copy(alpha = 0.5f), Offset(center.x, center.y - edge), Offset(center.x, center.y - edge + tick), 2.dp.toPx(), StrokeCap.Round)
            drawLine(GothicColors.BorderGold.copy(alpha = 0.5f), Offset(center.x, center.y + edge), Offset(center.x, center.y + edge - tick), 2.dp.toPx(), StrokeCap.Round)
            drawLine(GothicColors.BorderGold.copy(alpha = 0.5f), Offset(center.x - edge, center.y), Offset(center.x - edge + tick, center.y), 2.dp.toPx(), StrokeCap.Round)
            drawLine(GothicColors.BorderGold.copy(alpha = 0.5f), Offset(center.x + edge, center.y), Offset(center.x + edge - tick, center.y), 2.dp.toPx(), StrokeCap.Round)

            val knobPos = Offset(center.x + knobFraction.x * travel, center.y + knobFraction.y * travel)
            if (hypot(knobFraction.x.toDouble(), knobFraction.y.toDouble()) > 0.1) {
                drawLine(GothicColors.AccentGold.copy(alpha = 0.45f), center, knobPos, 2.8.dp.toPx(), StrokeCap.Round)
            }
            drawCircle(Color(0x88000000), radius = knobR, center = Offset(knobPos.x, knobPos.y + 2.dp.toPx()))
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFDE68A), GothicColors.AccentGold, Color(0xFF785318)),
                    center = Offset(knobPos.x - knobR * 0.25f, knobPos.y - knobR * 0.25f),
                    radius = (knobR * 1.3f).coerceAtLeast(4f)
                ),
                radius = knobR,
                center = knobPos
            )
            drawCircle(Color(0xFF1F160A), radius = knobR, center = knobPos, style = Stroke(1.6.dp.toPx()))
        }
    }
}

@Composable
private fun SkillActionButton(
    label: String,
    cooldownSec: Double,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(if (enabled) Color(0xDD1C1824) else Color(0x88121016))
            .border(1.5.dp, if (cooldownSec > 0.0) Color(0xFF64748B) else GothicColors.BorderGold, CircleShape)
            .clickable { onClick() }
            .padding(2.dp)
    ) {
        if (cooldownSec > 0.05) {
            Text(String.format(Locale.US, "%.1f", cooldownSec), color = GothicColors.AccentGold, fontWeight = FontWeight.Bold, fontSize = 10.5.sp)
        } else {
            Text(label, color = if (enabled) GothicColors.ParchmentText else GothicColors.MutedText, fontSize = 8.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun HudMiniChip(
    text: String,
    active: Boolean = false,
    highlight: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val bg = when {
        highlight -> Color(0xFF7C2D12)
        active -> Color(0xFF2B2214)
        else -> Color(0xCC18141E)
    }
    val border = when {
        highlight -> GothicColors.AccentGold
        active -> GothicColors.AccentGold
        else -> GothicColors.BorderGold.copy(alpha = 0.6f)
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(6.dp))
            .clickable { onClick() }
            .padding(horizontal = 7.dp, vertical = 4.dp)
    ) {
        Text(text, color = if (highlight) Color(0xFFFDE68A) else GothicColors.ParchmentText, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}
