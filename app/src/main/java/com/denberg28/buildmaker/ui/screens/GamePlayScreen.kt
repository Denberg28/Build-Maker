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
import androidx.compose.foundation.layout.offset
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
import com.denberg28.buildmaker.ui.components.AUTOMAP_WIDTH_DP
import com.denberg28.buildmaker.ui.components.IsometricArenaCanvas
import com.denberg28.buildmaker.ui.modals.ActiveGameModalHost
import com.denberg28.buildmaker.ui.state.ActiveModal
import com.denberg28.buildmaker.ui.state.GameUiState
import com.denberg28.buildmaker.ui.state.GameViewModel
import com.denberg28.buildmaker.ui.theme.GothicColors
import java.util.Locale
import kotlin.math.hypot
import kotlin.math.roundToInt

// UI — Minimal, Ergonomic Landscape Mobile Diablo II HUD
// Lower-left tactile joystick, bottom-center compact Life/Mana console, lower-right thumb-arc skill cluster,
// large upper-right Automap, and uncluttered minimal top-left status & drawer pills.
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
        // 1. Fullscreen Density-Scaled 2.5D Isometric World + Upper-Right Automap
        IsometricArenaCanvas(
            snapshot = snapshot,
            showAutomap = state.showAutomap,
            onTapWorld = viewModel::tapWorld,
            modifier = Modifier.fillMaxSize()
        )

        // 2. Top-Left Minimal Status Pill + Compact Drawer Strip
        Column(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 10.dp, top = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Surface(
                color = Color(0xBB120F15),
                shape = RoundedCornerShape(6.dp),
                border = BorderStroke(1.dp, GothicColors.BorderGold.copy(alpha = 0.65f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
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
                    Text(
                        text = "Lv${hero.level} • ${hero.gold}g",
                        style = MaterialTheme.typography.labelMedium,
                        color = GothicColors.ParchmentText
                    )
                }
            }

            // Compact Minimal Drawer Buttons
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.fillMaxWidth(0.56f)
            ) {
                item {
                    val b = if (hero.unspentStatPoints > 0) "+${hero.unspentStatPoints}" else ""
                    HudMiniChip("Stat$b", highlight = hero.unspentStatPoints > 0) { viewModel.openModal(ActiveModal.CHARACTER) }
                }
                item { HudMiniChip("Bag ${hero.inventory.size}") { viewModel.openModal(ActiveModal.INVENTORY) } }
                item {
                    val b = if (hero.unspentSkillPoints > 0) "+${hero.unspentSkillPoints}" else ""
                    HudMiniChip("Skill$b", highlight = hero.unspentSkillPoints > 0) { viewModel.openModal(ActiveModal.SKILLS) }
                }
                item { HudMiniChip("Forge") { viewModel.openModal(ActiveModal.FORGE) } }
                item { HudMiniChip("Cube") { viewModel.openModal(ActiveModal.HORADRIC_CUBE) } }
                item { HudMiniChip("Quest") { viewModel.openModal(ActiveModal.QUESTS) } }
                item { HudMiniChip("WP") { viewModel.openModal(ActiveModal.WAYPOINTS) } }
                item { HudMiniChip("Merc") { viewModel.openModal(ActiveModal.TOWN_MERCENARY) } }
                if (snapshot.dungeon.zone.isTown) {
                    item { HudMiniChip("Sell", highlight = true) { viewModel.openModal(ActiveModal.TOWN_BLACKSMITH) } }
                    item { HudMiniChip("Stash") { viewModel.openModal(ActiveModal.TOWN_STASH) } }
                    item { HudMiniChip("Cain") { viewModel.openModal(ActiveModal.TOWN_CAIN) } }
                    item { HudMiniChip("Heal") { viewModel.openModal(ActiveModal.TOWN_HEALER) } }
                    item { HudMiniChip("Gamble") { viewModel.openModal(ActiveModal.TOWN_GAMBLER) } }
                }
            }

            // Compact Buff Tags tucked cleanly under top-left (never blocking center view!)
            if (snapshot.buffs.shrineName != null || snapshot.buffs.battleOrdersSec > 0.0) {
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

        // 3. Top-Right Utility Controls positioned cleanly to the LEFT of the larger Upper-Right Automap
        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(end = if (state.showAutomap) AUTOMAP_WIDTH_DP + 14.dp else 10.dp, top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            HudMiniChip("Map", active = state.showAutomap) { viewModel.toggleAutomap() }
            HudMiniChip(if (state.ambientMuted) "Mus×" else "Mus", active = !state.ambientMuted && !state.soundMuted) { viewModel.toggleAmbient() }
            HudMiniChip(if (state.soundMuted) "SFX×" else "SFX", active = !state.soundMuted) { viewModel.toggleMute() }
            HudMiniChip("Exit") { viewModel.exitToTitleScreen() }
        }

        // 4. Top-Center Boss Health Bar & Transient Banner (only shown when active)
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 42.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            if (nearbyBoss != null) {
                val frac = (nearbyBoss.hp / nearbyBoss.maxHp.coerceAtLeast(1.0)).coerceIn(0.0, 1.0).toFloat()
                Surface(
                    color = Color(0xDD1A0808),
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, GothicColors.AccentGold),
                    modifier = Modifier.width(240.dp)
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
                    fontSize = 11.sp,
                    modifier = Modifier
                        .background(Color(0xCC0D0A0E), RoundedCornerShape(6.dp))
                        .border(1.dp, GothicColors.BorderGold.copy(alpha = 0.55f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
        }

        // 5. Lower-Left Ergonomic Tactile Joystick (proper dp knob, lower corner placement, Run & Wep swap tucked neatly beside)
        Row(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 14.dp, bottom = 8.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            VirtualThumbstick(
                onVectorChange = { sx, sy ->
                    val wx = sx + sy
                    val wy = sy - sx
                    val len = hypot(wx, wy)
                    if (len > 0.01) viewModel.setJoystick(wx / len, wy / len) else viewModel.setJoystick(0.0, 0.0)
                }
            )
            Column(
                verticalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier.padding(bottom = 6.dp)
            ) {
                HudMiniChip(if (snapshot.isRunning) "RUN" else "WLK", active = snapshot.isRunning) { viewModel.toggleRunWalk() }
                HudMiniChip(if (hero.activeWeaponSet == 0) "I" else "II") { viewModel.swapWeaponSet() }
            }
        }

        // 6. Bottom-Center Sleek Gothic Diablo II Console (Life Orb | 4 Belt + TP + XP/Stam | Mana Orb)
        Surface(
            color = Color(0xDD110E14),
            shape = RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp),
            border = BorderStroke(1.5.dp, GothicColors.BorderGold),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .width(284.dp)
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
                    modifier = Modifier.size(54.dp)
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
                                    .height(27.dp)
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
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        HudMiniChip("TP", active = snapshot.activeTownPortalReturnZoneId != null) {
                            viewModel.openTownPortal()
                        }
                    }

                    val stamFrac = (hero.currentStamina / derived.maxStamina.coerceAtLeast(1.0)).coerceIn(0.0, 1.0).toFloat()
                    Box(modifier = Modifier.fillMaxWidth().height(3.5.dp).background(Color(0xFF27211A), RoundedCornerShape(2.dp))) {
                        Box(modifier = Modifier.fillMaxWidth(stamFrac).height(3.5.dp).background(GothicColors.StaminaGold, RoundedCornerShape(2.dp)))
                    }
                    val lvlStartXp = StatCalculator.xpRequiredForLevel(hero.level)
                    val lvlSpan = StatCalculator.xpToNextLevel(hero.level).coerceAtLeast(1L)
                    val xpFrac = ((hero.xp - lvlStartXp).toDouble() / lvlSpan.toDouble()).coerceIn(0.0, 1.0).toFloat()
                    Box(modifier = Modifier.fillMaxWidth().height(4.5.dp).background(Color(0xFF1F1912), RoundedCornerShape(2.dp))) {
                        Box(modifier = Modifier.fillMaxWidth(xpFrac).height(4.5.dp).background(GothicColors.XpAmber, RoundedCornerShape(2.dp)))
                    }
                }
                Spacer(Modifier.width(5.dp))
                LiquidResourceGlobe(
                    current = hero.currentMana,
                    max = derived.maxMana,
                    topColor = GothicColors.ManaBright,
                    bottomColor = Color(0xFF0A1D56),
                    label = "MP",
                    modifier = Modifier.size(54.dp)
                )
            }
        }

        // 7. Lower-Right Curved Thumb-Arc Mobile ARPG Skill & Attack Cluster
        val skills = hero.hotbarSkillIds.take(4)
        val hasNearbyDrop = snapshot.groundDrops.any { hypot(it.x - snapshot.playerX, it.y - snapshot.playerY) <= 2.6 }
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 12.dp, bottom = 8.dp)
                .size(width = 186.dp, height = 148.dp)
        ) {
            // Loot / Use button neatly above the arc
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset(x = 18.dp, y = 4.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (hasNearbyDrop) GothicColors.AccentGold else Color(0xCC1E1A24))
                    .border(1.2.dp, GothicColors.BorderGold, RoundedCornerShape(16.dp))
                    .clickable { viewModel.interactNearest() }
                    .padding(horizontal = 11.dp, vertical = 5.dp)
            ) {
                Text(
                    text = if (hasNearbyDrop) "LOOT" else "USE",
                    color = if (hasNearbyDrop) Color.Black else GothicColors.ParchmentText,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            // 4 Skill Orbs arranged in an ergonomic curved arc hugging the primary ATK button
            Box(modifier = Modifier.align(Alignment.BottomEnd).offset(x = (-80).dp, y = (-6).dp)) {
                SkillSlotView(skills.getOrNull(0), 0, snapshot, viewModel)
            }
            Box(modifier = Modifier.align(Alignment.BottomEnd).offset(x = (-74).dp, y = (-56).dp)) {
                SkillSlotView(skills.getOrNull(1), 1, snapshot, viewModel)
            }
            Box(modifier = Modifier.align(Alignment.BottomEnd).offset(x = (-42).dp, y = (-88).dp)) {
                SkillSlotView(skills.getOrNull(2), 2, snapshot, viewModel)
            }
            Box(modifier = Modifier.align(Alignment.BottomEnd).offset(x = (-4).dp, y = (-82).dp)) {
                SkillSlotView(skills.getOrNull(3), 3, snapshot, viewModel)
            }

            // Gleaming Primary Attack Orb anchored in lower-right thumb zone
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(68.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF8C1414))
                    .border(2.5.dp, GothicColors.AccentGold, CircleShape)
                    .clickable { viewModel.primaryAttack() }
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("⚔", color = Color(0xFFFDE68A), fontSize = 16.sp)
                    Text("ATK", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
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
        label = skillDef?.name?.take(7) ?: "S${slotIndex + 1}",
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
            drawCircle(GothicColors.BorderGold, radius = (r - 1.5f).coerceAtLeast(1f), center = center, style = Stroke(2.4f))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("${current.roundToInt()}", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 11.sp)
            Text(label, color = Color(0xFFE2E8F0), fontSize = 8.sp)
        }
    }
}

@Composable
private fun VirtualThumbstick(
    onVectorChange: (Double, Double) -> Unit,
    modifier: Modifier = Modifier
) {
    var knobFraction by remember { mutableStateOf(Offset.Zero) }

    Box(
        modifier = modifier
            .size(112.dp)
            .pointerInput(Unit) {
                val maxTravelPx = (size.width * 0.34f).coerceAtLeast(20f)
                var rawOffset = Offset.Zero
                detectDragGestures(
                    onDragStart = { rawOffset = Offset.Zero },
                    onDragEnd = {
                        rawOffset = Offset.Zero
                        knobFraction = Offset.Zero
                        onVectorChange(0.0, 0.0)
                    },
                    onDragCancel = {
                        rawOffset = Offset.Zero
                        knobFraction = Offset.Zero
                        onVectorChange(0.0, 0.0)
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        rawOffset += dragAmount
                        val dist = hypot(rawOffset.x.toDouble(), rawOffset.y.toDouble()).toFloat()
                        val clamped = if (dist > maxTravelPx) {
                            Offset(rawOffset.x / dist * maxTravelPx, rawOffset.y / dist * maxTravelPx)
                        } else rawOffset
                        knobFraction = Offset(clamped.x / maxTravelPx, clamped.y / maxTravelPx)
                        onVectorChange(knobFraction.x.toDouble(), knobFraction.y.toDouble())
                    }
                )
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            if (size.width <= 2f || size.height <= 2f) return@Canvas
            val center = Offset(size.width / 2f, size.height / 2f)
            val outerR = (size.minDimension / 2f).coerceAtLeast(8f)
            val innerR = outerR * 0.52f
            val knobR = 22.dp.toPx().coerceAtMost(outerR * 0.44f)
            val travel = (outerR - knobR - 4.dp.toPx()).coerceAtLeast(6f)

            // Outer obsidian ring + subtle compass guides
            drawCircle(Color(0x66120F15), radius = outerR, center = center)
            drawCircle(GothicColors.BorderGold.copy(alpha = 0.65f), radius = outerR - 1.5.dp.toPx(), center = center, style = Stroke(2.dp.toPx()))
            drawCircle(GothicColors.BorderGold.copy(alpha = 0.22f), radius = innerR, center = center, style = Stroke(1.dp.toPx()))

            // Cardinal direction ticks
            val tick = 5.dp.toPx()
            val edge = outerR - 6.dp.toPx()
            drawLine(GothicColors.BorderGold.copy(alpha = 0.5f), Offset(center.x, center.y - edge), Offset(center.x, center.y - edge + tick), 2.dp.toPx(), StrokeCap.Round)
            drawLine(GothicColors.BorderGold.copy(alpha = 0.5f), Offset(center.x, center.y + edge), Offset(center.x, center.y + edge - tick), 2.dp.toPx(), StrokeCap.Round)
            drawLine(GothicColors.BorderGold.copy(alpha = 0.5f), Offset(center.x - edge, center.y), Offset(center.x - edge + tick, center.y), 2.dp.toPx(), StrokeCap.Round)
            drawLine(GothicColors.BorderGold.copy(alpha = 0.5f), Offset(center.x + edge, center.y), Offset(center.x + edge - tick, center.y), 2.dp.toPx(), StrokeCap.Round)

            // Tactile golden thumb puck
            val knobPos = Offset(center.x + knobFraction.x * travel, center.y + knobFraction.y * travel)
            if (hypot(knobFraction.x.toDouble(), knobFraction.y.toDouble()) > 0.1) {
                drawLine(GothicColors.AccentGold.copy(alpha = 0.45f), center, knobPos, 3.dp.toPx(), StrokeCap.Round)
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
            drawCircle(Color(0xFF1F160A), radius = knobR, center = knobPos, style = Stroke(1.8.dp.toPx()))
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
            .size(46.dp)
            .clip(CircleShape)
            .background(if (enabled) Color(0xDD1C1824) else Color(0x88121016))
            .border(1.5.dp, if (cooldownSec > 0.0) Color(0xFF64748B) else GothicColors.BorderGold, CircleShape)
            .clickable { onClick() }
            .padding(2.dp)
    ) {
        if (cooldownSec > 0.05) {
            Text(String.format(Locale.US, "%.1f", cooldownSec), color = GothicColors.AccentGold, fontWeight = FontWeight.Bold, fontSize = 11.sp)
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
            .padding(horizontal = 6.dp, vertical = 3.5.dp)
    ) {
        Text(text, color = if (highlight) Color(0xFFFDE68A) else GothicColors.ParchmentText, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}
