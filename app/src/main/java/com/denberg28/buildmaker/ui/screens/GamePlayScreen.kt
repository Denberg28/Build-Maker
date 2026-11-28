package com.denberg28.buildmaker.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import com.denberg28.buildmaker.ui.components.IsometricArenaCanvas
import com.denberg28.buildmaker.ui.modals.ActiveGameModalHost
import com.denberg28.buildmaker.ui.state.ActiveModal
import com.denberg28.buildmaker.ui.state.GameUiState
import com.denberg28.buildmaker.ui.state.GameViewModel
import com.denberg28.buildmaker.ui.theme.GothicColors
import java.util.Locale
import kotlin.math.hypot
import kotlin.math.roundToInt

// UI — Widescreen Landscape Mobile Diablo II HUD
// Thumbstick bottom-left, arched skill cluster bottom-right, authentic Life/Mana globes & belt bottom-center.
@Composable
fun GamePlayScreen(
    state: GameUiState,
    snapshot: WorldSnapshot,
    viewModel: GameViewModel
) {
    val hero = snapshot.hero
    val derived = snapshot.derived
    val nearbyBoss = snapshot.monsters.firstOrNull { it.alive && it.archetype.isBoss }

    Box(modifier = Modifier.fillMaxSize().background(GothicColors.ObsidianBg)) {
        // 1. Fullscreen 2.5D Isometric Arena Canvas
        IsometricArenaCanvas(
            snapshot = snapshot,
            showAutomap = state.showAutomap,
            onTapWorld = viewModel::tapWorld,
            modifier = Modifier.fillMaxSize()
        )

        // 2. Top-Left Compact Zone & Hero Pill + Quick Drawer Strip
        Column(
            modifier = Modifier
                .align(Alignment.TopStart)
                .fillMaxWidth(0.76f)
                .padding(start = 10.dp, top = 6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = Color(0xCC120F15),
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, GothicColors.BorderGold.copy(alpha = 0.7f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Act ${snapshot.dungeon.zone.act} • ${snapshot.dungeon.zone.name}",
                            style = MaterialTheme.typography.titleSmall,
                            color = GothicColors.AccentGold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Lv ${hero.level} ${hero.heroClass.displayName} • ${hero.difficulty.displayName} • ${hero.gold}g",
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Quick Drawer Bar
            LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                item {
                    val badge = if (hero.unspentStatPoints > 0) " +${hero.unspentStatPoints}" else ""
                    HudMiniChip("Char$badge", highlight = hero.unspentStatPoints > 0) { viewModel.openModal(ActiveModal.CHARACTER) }
                }
                item { HudMiniChip("Inv (${hero.inventory.size})") { viewModel.openModal(ActiveModal.INVENTORY) } }
                item {
                    val badge = if (hero.unspentSkillPoints > 0) " +${hero.unspentSkillPoints}" else ""
                    HudMiniChip("Skills$badge", highlight = hero.unspentSkillPoints > 0) { viewModel.openModal(ActiveModal.SKILLS) }
                }
                item { HudMiniChip("Cube") { viewModel.openModal(ActiveModal.HORADRIC_CUBE) } }
                item { HudMiniChip("Quests") { viewModel.openModal(ActiveModal.QUESTS) } }
                item { HudMiniChip("WP") { viewModel.openModal(ActiveModal.WAYPOINTS) } }
                item { HudMiniChip("Merc") { viewModel.openModal(ActiveModal.TOWN_MERCENARY) } }
                if (snapshot.dungeon.zone.isTown) {
                    item { HudMiniChip("Stash") { viewModel.openModal(ActiveModal.TOWN_STASH) } }
                    item { HudMiniChip("Cain") { viewModel.openModal(ActiveModal.TOWN_CAIN) } }
                    item { HudMiniChip("Healer") { viewModel.openModal(ActiveModal.TOWN_HEALER) } }
                    item { HudMiniChip("Smith") { viewModel.openModal(ActiveModal.TOWN_BLACKSMITH) } }
                    item { HudMiniChip("Gamble") { viewModel.openModal(ActiveModal.TOWN_GAMBLER) } }
                }
            }
        }

        // 3. Top-Right Utility Controls (sitting cleanly above the Automap)
        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(end = 10.dp, top = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            HudMiniChip("Map", active = state.showAutomap) { viewModel.toggleAutomap() }
            HudMiniChip(if (state.ambientMuted) "Mus Off" else "Mus", active = !state.ambientMuted && !state.soundMuted) { viewModel.toggleAmbient() }
            HudMiniChip(if (state.soundMuted) "Muted" else "SFX", active = !state.soundMuted) { viewModel.toggleMute() }
            HudMiniChip("Menu") { viewModel.exitToTitleScreen() }
        }

        // 4. Top-Center Boss Bar + Status Banner + Active Buffs
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 60.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (nearbyBoss != null) {
                val frac = (nearbyBoss.hp / nearbyBoss.maxHp.coerceAtLeast(1.0)).coerceIn(0.0, 1.0).toFloat()
                Surface(
                    color = Color(0xDD1A0808),
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, GothicColors.AccentGold),
                    modifier = Modifier.width(300.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(nearbyBoss.displayName, style = MaterialTheme.typography.titleSmall, color = GothicColors.RarityUnique)
                        Box(
                            modifier = Modifier.fillMaxWidth().height(7.dp).background(Color(0xFF2B0A0A), RoundedCornerShape(3.dp))
                        ) {
                            Box(
                                modifier = Modifier.fillMaxWidth(frac).height(7.dp).background(GothicColors.LifeBright, RoundedCornerShape(3.dp))
                            )
                        }
                    }
                }
            }
            if (snapshot.buffs.shrineName != null || snapshot.buffs.battleOrdersSec > 0.0) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    snapshot.buffs.shrineName?.let { name ->
                        Text(
                            text = "Shrine: $name (${snapshot.buffs.shrineSec.roundToInt()}s)",
                            style = MaterialTheme.typography.labelMedium,
                            color = GothicColors.AccentGold,
                            modifier = Modifier.background(Color(0xBB18141C), RoundedCornerShape(4.dp)).padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    if (snapshot.buffs.battleOrdersSec > 0.0) {
                        Text(
                            text = "Battle Orders (${snapshot.buffs.battleOrdersSec.roundToInt()}s)",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(0xFFFBBF24),
                            modifier = Modifier.background(Color(0xBB18141C), RoundedCornerShape(4.dp)).padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            snapshot.statusBanner?.let { banner ->
                Text(
                    text = banner,
                    style = MaterialTheme.typography.bodySmall,
                    color = GothicColors.AccentGold,
                    modifier = Modifier
                        .background(Color(0xCC0D0A0E), RoundedCornerShape(6.dp))
                        .border(1.dp, GothicColors.BorderGold.copy(alpha = 0.6f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 10.dp, vertical = 3.dp)
                )
            }
        }

        // 5. Bottom-Left Ergonomic Virtual Thumbstick + Run/Swap pills
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 18.dp, bottom = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                HudMiniChip(if (snapshot.isRunning) "RUN" else "WALK", active = snapshot.isRunning) { viewModel.toggleRunWalk() }
                HudMiniChip("Wep ${if (hero.activeWeaponSet == 0) "I" else "II"}") { viewModel.swapWeaponSet() }
            }
            VirtualThumbstick(
                onVectorChange = { sx, sy ->
                    val wx = sx + sy
                    val wy = sy - sx
                    val len = hypot(wx, wy)
                    if (len > 0.01) viewModel.setJoystick(wx / len, wy / len) else viewModel.setJoystick(0.0, 0.0)
                }
            )
        }

        // 6. Bottom-Center Compact Gothic Diablo II Console (Life Globe | Belt + TP + XP/Stam | Mana Globe)
        Surface(
            color = Color(0xDD110E14),
            shape = RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp),
            border = BorderStroke(1.5.dp, GothicColors.BorderGold),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .width(340.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                LiquidResourceGlobe(
                    current = hero.currentHp,
                    max = derived.maxLife,
                    topColor = GothicColors.LifeBright,
                    bottomColor = Color(0xFF5A0808),
                    label = "HP",
                    modifier = Modifier.size(62.dp)
                )
                Spacer(Modifier.width(6.dp))
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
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
                                    .height(30.dp)
                                    .background(Color(0xFF1A1620), RoundedCornerShape(5.dp))
                                    .border(1.dp, potColor, RoundedCornerShape(5.dp))
                                    .clickable { viewModel.useBeltSlot(slot) }
                            ) {
                                Text(
                                    text = when (pot?.category) {
                                        ItemCategory.POTION_HEALTH -> "HP"
                                        ItemCategory.POTION_MANA -> "MP"
                                        ItemCategory.POTION_REJUV -> "RV"
                                        ItemCategory.POTION_FULL_REJUV -> "FRV"
                                        else -> "${slot + 1}"
                                    },
                                    color = if (pot != null) potColor else GothicColors.MutedText,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        HudMiniChip("TP ${hero.tpScrolls}", active = snapshot.activeTownPortalReturnZoneId != null) {
                            viewModel.openTownPortal()
                        }
                    }

                    val stamFrac = (hero.currentStamina / derived.maxStamina.coerceAtLeast(1.0)).coerceIn(0.0, 1.0).toFloat()
                    Box(modifier = Modifier.fillMaxWidth().height(4.dp).background(Color(0xFF27211A), RoundedCornerShape(2.dp))) {
                        Box(modifier = Modifier.fillMaxWidth(stamFrac).height(4.dp).background(GothicColors.StaminaGold, RoundedCornerShape(2.dp)))
                    }
                    val lvlStartXp = StatCalculator.xpRequiredForLevel(hero.level)
                    val lvlSpan = StatCalculator.xpToNextLevel(hero.level).coerceAtLeast(1L)
                    val xpFrac = ((hero.xp - lvlStartXp).toDouble() / lvlSpan.toDouble()).coerceIn(0.0, 1.0).toFloat()
                    Box(modifier = Modifier.fillMaxWidth().height(5.dp).background(Color(0xFF1F1912), RoundedCornerShape(2.dp))) {
                        Box(modifier = Modifier.fillMaxWidth(xpFrac).height(5.dp).background(GothicColors.XpAmber, RoundedCornerShape(2.dp)))
                    }
                }
                Spacer(Modifier.width(6.dp))
                LiquidResourceGlobe(
                    current = hero.currentMana,
                    max = derived.maxMana,
                    topColor = GothicColors.ManaBright,
                    bottomColor = Color(0xFF0A1D56),
                    label = "MP",
                    modifier = Modifier.size(62.dp)
                )
            }
        }

        // 7. Bottom-Right Mobile ARPG Skill Cluster + Primary Attack + Loot/Interact
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = 12.dp),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val hasNearbyDrop = snapshot.groundDrops.any { hypot(it.x - snapshot.playerX, it.y - snapshot.playerY) <= 2.5 }
            Button(
                onClick = { viewModel.interactNearest() },
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (hasNearbyDrop) GothicColors.AccentGold else GothicColors.PanelElevated,
                    contentColor = if (hasNearbyDrop) Color.Black else GothicColors.ParchmentText
                ),
                border = BorderStroke(1.dp, GothicColors.BorderGold)
            ) {
                Text(if (hasNearbyDrop) "Pick Up Loot" else "Interact", fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }

            // 2x2 Arched Skill Grid beside Primary Attack
            val skills = hero.hotbarSkillIds.take(4)
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SkillSlotView(skills.getOrNull(0), 0, snapshot, viewModel)
                        SkillSlotView(skills.getOrNull(1), 1, snapshot, viewModel)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SkillSlotView(skills.getOrNull(2), 2, snapshot, viewModel)
                        SkillSlotView(skills.getOrNull(3), 3, snapshot, viewModel)
                    }
                }

                // Gleaming Primary Attack Orb Button
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF8B1212))
                        .border(2.5.dp, GothicColors.AccentGold, CircleShape)
                        .clickable { viewModel.primaryAttack() }
                ) {
                    Text("ATK", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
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
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("YOU HAVE DIED", style = MaterialTheme.typography.headlineSmall, color = GothicColors.LifeBright)
                        Text("Your deeds of valor will be remembered.", style = MaterialTheme.typography.titleMedium)
                        Text("${hero.name} — Level ${hero.level} Hardcore ${hero.heroClass.displayName}", style = MaterialTheme.typography.bodySmall)
                        Button(onClick = { viewModel.exitToTitleScreen() }) {
                            Text("Return to Campfire")
                        }
                    }
                }
            }
        }

        // 9. Full Modal Host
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
        label = skillDef?.name?.take(9) ?: "S${slotIndex + 1}",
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
                        brush = Brush.verticalGradient(
                            colors = listOf(topColor, bottomColor),
                            startY = fillTop,
                            endY = size.height
                        ),
                        topLeft = Offset(0f, fillTop),
                        size = Size(size.width, (size.height - fillTop).coerceAtLeast(1f))
                    )
                }
                val specRadius = (r * 0.65f).coerceAtLeast(2f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0x66FFFFFF), Color.Transparent),
                        center = Offset(r * 0.65f, r * 0.6f),
                        radius = specRadius
                    ),
                    radius = specRadius,
                    center = Offset(r * 0.65f, r * 0.6f)
                )
            }
            drawCircle(GothicColors.BorderGold, radius = (r - 1.5f).coerceAtLeast(1f), center = center, style = Stroke(2.8f))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("${current.roundToInt()}", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
            Text("/${max.roundToInt()} $label", color = Color(0xFFE2E8F0), fontSize = 8.sp)
        }
    }
}

@Composable
private fun VirtualThumbstick(
    onVectorChange: (Double, Double) -> Unit,
    modifier: Modifier = Modifier
) {
    var knobOffset by remember { mutableStateOf(Offset.Zero) }
    val maxRadiusPx = 92f

    Box(
        modifier = modifier
            .size(116.dp)
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragEnd = {
                        knobOffset = Offset.Zero
                        onVectorChange(0.0, 0.0)
                    },
                    onDragCancel = {
                        knobOffset = Offset.Zero
                        onVectorChange(0.0, 0.0)
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        val raw = knobOffset + dragAmount
                        val dist = hypot(raw.x.toDouble(), raw.y.toDouble()).toFloat()
                        val clamped = if (dist > maxRadiusPx) {
                            Offset(raw.x / dist * maxRadiusPx, raw.y / dist * maxRadiusPx)
                        } else raw
                        knobOffset = clamped
                        onVectorChange((clamped.x / maxRadiusPx).toDouble(), (clamped.y / maxRadiusPx).toDouble())
                    }
                )
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            if (size.width <= 2f || size.height <= 2f) return@Canvas
            val center = Offset(size.width / 2f, size.height / 2f)
            val outerR = (size.minDimension / 2f).coerceAtLeast(4f)
            drawCircle(Color(0x66120F15), radius = outerR, center = center)
            drawCircle(GothicColors.BorderGold.copy(alpha = 0.7f), radius = (outerR - 2f).coerceAtLeast(2f), center = center, style = Stroke(2.5f))
            val knobPos = center + Offset(knobOffset.x * 0.48f, knobOffset.y * 0.48f)
            drawCircle(GothicColors.AccentGold.copy(alpha = 0.88f), radius = 23f, center = knobPos)
            drawCircle(Color(0xFF1A1205), radius = 23f, center = knobPos, style = Stroke(2f))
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
            .size(50.dp)
            .clip(CircleShape)
            .background(if (enabled) Color(0xDD1C1824) else Color(0x88121016))
            .border(1.5.dp, if (cooldownSec > 0.0) Color(0xFF64748B) else GothicColors.BorderGold, CircleShape)
            .clickable { onClick() }
            .padding(3.dp)
    ) {
        if (cooldownSec > 0.05) {
            Text(String.format(Locale.US, "%.1f", cooldownSec), color = GothicColors.AccentGold, fontWeight = FontWeight.Bold, fontSize = 12.sp)
        } else {
            Text(label, color = if (enabled) GothicColors.ParchmentText else GothicColors.MutedText, fontSize = 9.sp, maxLines = 2, lineHeight = 10.sp)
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
