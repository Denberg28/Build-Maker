package com.denberg28.buildmaker.ui.components

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.denberg28.buildmaker.content.BiomeTheme
import com.denberg28.buildmaker.domain.PropKind
import com.denberg28.buildmaker.domain.TileType
import com.denberg28.buildmaker.domain.WorldSnapshot
import com.denberg28.buildmaker.model.EquipSlot
import com.denberg28.buildmaker.ui.components.CharacterArtRenderer.drawDetailedHero
import com.denberg28.buildmaker.ui.components.CharacterArtRenderer.drawDetailedMinion
import com.denberg28.buildmaker.ui.components.CharacterArtRenderer.drawDetailedMonster
import com.denberg28.buildmaker.ui.theme.GothicColors
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

// Rendering — Density-aware isometric diamond tile geometry (dp)
// World tiles are generously proportioned (60dp x 30dp) with tall 26dp walls so rooms, shrines, chests, and Act Bosses
// feel monumental relative to the hero, matching Diablo II isometric scale.
private val TILE_WIDTH_DP = 60.dp
private val TILE_HEIGHT_DP = 30.dp
private val WALL_HEIGHT_DP = 26.dp

// Rendering — Upper-right tactical Automap dimensions (dp)
val AUTOMAP_WIDTH_DP = 156.dp
val AUTOMAP_HEIGHT_DP = 104.dp

@Composable
fun IsometricArenaCanvas(
    snapshot: WorldSnapshot,
    showAutomap: Boolean,
    onTapWorld: (Double, Double) -> Unit,
    modifier: Modifier = Modifier
) {
    val latestPlayerX by rememberUpdatedState(snapshot.playerX)
    val latestPlayerY by rememberUpdatedState(snapshot.playerY)
    val latestTapHandler by rememberUpdatedState(onTapWorld)

    val labelPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            setShadowLayer(4f, 1f, 2f, android.graphics.Color.BLACK)
        }
    }
    val dmgPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            setShadowLayer(4f, 1f, 2f, android.graphics.Color.BLACK)
        }
    }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTapGestures { tapOffset ->
                    if (size.width <= 1 || size.height <= 1) return@detectTapGestures
                    val tileW = TILE_WIDTH_DP.toPx()
                    val tileH = TILE_HEIGHT_DP.toPx()
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val dx = (tapOffset.x - cx) / (tileW / 2f)
                    val dy = (tapOffset.y - cy) / (tileH / 2f)
                    val relX = (dx + dy) / 2.0
                    val relY = (dy - dx) / 2.0
                    latestTapHandler(latestPlayerX + relX, latestPlayerY + relY)
                }
            }
    ) {
        if (size.width <= 2f || size.height <= 2f) return@Canvas

        val tileW = TILE_WIDTH_DP.toPx()
        val tileH = TILE_HEIGHT_DP.toPx()
        val wallH = WALL_HEIGHT_DP.toPx()
        // Unified worldScale shared by hero, minions, monsters, bosses, and props -> true Diablo II proportions!
        val worldScale = (density * 0.44f).coerceIn(0.75f, 1.55f)
        val centerX = size.width / 2f
        val centerY = size.height / 2f
        val camX = snapshot.playerX
        val camY = snapshot.playerY
        val biome = snapshot.dungeon.zone.biome
        val worldTime = snapshot.worldTimeSec

        fun toScreen(wx: Double, wy: Double): Offset {
            val rx = (wx - camX).toFloat()
            val ry = (wy - camY).toFloat()
            return Offset(
                x = centerX + (rx - ry) * (tileW / 2f),
                y = centerY + (rx + ry) * (tileH / 2f)
            )
        }

        // 0. Biome-Tinted Gothic Atmospheric Backdrop
        val bgCenterColor = when (biome) {
            BiomeTheme.MOOR_RAIN -> Color(0xFF141E16)
            BiomeTheme.CRYPT_STONE -> Color(0xFF1A1524)
            BiomeTheme.DESERT_SAND -> Color(0xFF2B2114)
            BiomeTheme.JUNGLE_RUIN -> Color(0xFF11231B)
            BiomeTheme.HELL_OBSIDIAN -> Color(0xFF2F0F0E)
            BiomeTheme.SNOW_HIGHLAND -> Color(0xFF182532)
            BiomeTheme.COW_MEADOW -> Color(0xFF182817)
        }
        val bgRadius = (maxOf(size.width, size.height) * 0.72f).coerceAtLeast(10f)
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(bgCenterColor, Color(0xFF0A090C), Color(0xFF050407)),
                center = Offset(centerX, centerY),
                radius = bgRadius
            )
        )

        // 1. Isometric Floor & Monumental 2.5D Extruded Gothic Walls
        val minTx = (camX.toInt() - 12).coerceAtLeast(0)
        val maxTx = (camX.toInt() + 12).coerceAtMost(snapshot.dungeon.width - 1)
        val minTy = (camY.toInt() - 12).coerceAtLeast(0)
        val maxTy = (camY.toInt() + 12).coerceAtMost(snapshot.dungeon.height - 1)

        val floorA = Color(biome.floorHexA)
        val floorB = Color(biome.floorHexB)
        val wallTop = Color(biome.wallTopHex)
        val wallSide = Color(biome.wallSideHex)
        val roadCol = when (biome) {
            BiomeTheme.DESERT_SAND -> Color(0xFF6B5438)
            BiomeTheme.HELL_OBSIDIAN -> Color(0xFF47211E)
            BiomeTheme.SNOW_HIGHLAND -> Color(0xFF475569)
            else -> Color(0xFF4B4237)
        }
        val torchFlicker = 0.85f + 0.15f * sin(worldTime * 8.0).toFloat()

        for (sum in (minTx + minTy)..(maxTx + maxTy)) {
            for (tx in minTx..maxTx) {
                val ty = sum - tx
                if (ty !in minTy..maxTy) continue
                val tile = snapshot.dungeon.tileAt(tx, ty)
                val center = toScreen(tx + 0.5, ty + 0.5)
                if (center.x < -tileW || center.x > size.width + tileW ||
                    center.y < -tileH * 3f || center.y > size.height + tileH * 3f
                ) continue

                val hash = (tx * 31 + ty * 17) and 0xFF
                when (tile) {
                    TileType.FLOOR, TileType.ROAD -> {
                        val fill = when {
                            tile == TileType.ROAD -> roadCol
                            (tx + ty) % 2 == 0 -> floorA
                            else -> floorB
                        }
                        drawIsoDiamond(center, tileW, tileH, fill, Color(0x36000000))
                        if (hash % 4 == 0) {
                            drawLine(
                                color = Color(0x28FFFFFF),
                                start = Offset(center.x - tileW * 0.17f, center.y - tileH * 0.05f),
                                end = Offset(center.x + tileW * 0.15f, center.y + tileH * 0.10f),
                                strokeWidth = 1.2f * density * 0.45f
                            )
                        } else if (hash % 7 == 0) {
                            val accent = when (biome) {
                                BiomeTheme.HELL_OBSIDIAN -> Color(0x55F97316)
                                BiomeTheme.SNOW_HIGHLAND -> Color(0x44E2E8F0)
                                BiomeTheme.DESERT_SAND -> Color(0x33FDE68A)
                                else -> Color(0x334ADE80)
                            }
                            drawOval(accent, Offset(center.x - tileW * 0.14f, center.y - tileH * 0.08f), Size(tileW * 0.28f, tileH * 0.18f))
                        }
                    }
                    TileType.WALL -> {
                        drawIsoWallBlock(center, tileW, tileH, wallH, wallTop, wallSide)
                        if (hash % 17 == 0 && (snapshot.dungeon.tileAt(tx + 1, ty) == TileType.FLOOR ||
                                snapshot.dungeon.tileAt(tx, ty + 1) == TileType.FLOOR)
                        ) {
                            val brazier = Offset(center.x, center.y - wallH - 4f * density)
                            val glowR = (tileW * 0.72f * torchFlicker).coerceAtLeast(8f)
                            drawCircle(
                                brush = Brush.radialGradient(listOf(Color(0x5AF97316), Color(0x00F97316)), brazier, glowR),
                                radius = glowR,
                                center = brazier
                            )
                            drawCircle(Color(0xFFF97316), 3.4f * density * torchFlicker, brazier)
                            drawCircle(Color(0xFFFDE047), 1.7f * density, brazier)
                        }
                    }
                    TileType.WATER_HAZARD -> {
                        drawIsoDiamond(center, tileW, tileH, Color(0xFF14344B), Color(0x33000000))
                    }
                }
            }
        }

        // 2. Ground Hazards
        snapshot.hazards.forEach { h ->
            val p = toScreen(h.x, h.y)
            val rx = (h.radius * tileW * 0.45).toFloat().coerceAtLeast(8f)
            val ry = (h.radius * tileH * 0.45).toFloat().coerceAtLeast(4f)
            val hazardColor = when (h.kind) {
                "meteor_pending" -> Color(0x66F97316)
                "fire_patch" -> Color(0x88DC2626)
                else -> Color(0x6638BDF8)
            }
            drawOval(hazardColor, Offset(p.x - rx, p.y - ry), Size(rx * 2f, ry * 2f))
            drawOval(hazardColor.copy(alpha = 0.95f), Offset(p.x - rx, p.y - ry), Size(rx * 2f, ry * 2f), style = Stroke(2.5f * worldScale))
        }

        // 3. Props, Portals, Shrines, Chests, Town NPCs (proportionally sized to world tiles!)
        val portalPulse = (0.88f + 0.12f * sin(worldTime * 5.0).toFloat())
        val propScale = worldScale * 1.18f
        snapshot.props.forEach { prop ->
            val p = toScreen(prop.x, prop.y)
            if (p.x < -tileW * 2 || p.x > size.width + tileW * 2 || p.y < -tileH * 3 || p.y > size.height + tileH * 3) return@forEach
            val distHero = hypot(prop.x - camX, prop.y - camY)

            when (prop.kind) {
                PropKind.WAYPOINT -> {
                    drawIsoDiamond(p, tileW * 0.82f, tileH * 0.82f, Color(0xFF1E3A8A), GothicColors.PortalBlue)
                    drawCircle(Color(0x8838BDF8), radius = 11f * propScale * portalPulse, center = p)
                    drawCircle(Color(0xCCBAE6FD), radius = 5f * propScale, center = p)
                }
                PropKind.TOWN_PORTAL -> {
                    val pr = (26f * propScale * portalPulse).coerceAtLeast(10f)
                    drawOval(
                        brush = Brush.radialGradient(listOf(Color.White, GothicColors.PortalBlue, Color(0x001D4ED8)), Offset(p.x, p.y - 24f * propScale), pr),
                        topLeft = Offset(p.x - 19f * propScale * portalPulse, p.y - 50f * propScale * portalPulse),
                        size = Size(38f * propScale * portalPulse, 54f * propScale * portalPulse)
                    )
                }
                PropKind.COW_PORTAL -> {
                    val pr = (28f * propScale * portalPulse).coerceAtLeast(10f)
                    drawOval(
                        brush = Brush.radialGradient(listOf(Color(0xFFFCA5A5), Color(0xFFDC2626), Color(0x007F1D1D)), Offset(p.x, p.y - 24f * propScale), pr),
                        topLeft = Offset(p.x - 20f * propScale * portalPulse, p.y - 52f * propScale * portalPulse),
                        size = Size(40f * propScale * portalPulse, 56f * propScale * portalPulse)
                    )
                }
                PropKind.NEXT_PORTAL, PropKind.PREV_PORTAL -> {
                    drawOval(
                        color = if (prop.kind == PropKind.NEXT_PORTAL) Color(0xBBF59E0B) else Color(0xAA94A3B8),
                        topLeft = Offset(p.x - 16f * propScale, p.y - 42f * propScale),
                        size = Size(32f * propScale, 46f * propScale)
                    )
                    drawOval(GothicColors.AccentGold, Offset(p.x - 16f * propScale, p.y - 42f * propScale), Size(32f * propScale, 46f * propScale), style = Stroke(2f * propScale))
                }
                PropKind.CHEST, PropKind.STASH_CHEST -> {
                    val col = if (prop.used) Color(0xFF4B3F31) else Color(0xFF92400E)
                    drawRect(col, Offset(p.x - 15f * propScale, p.y - 19f * propScale), Size(30f * propScale, 20f * propScale))
                    drawLine(GothicColors.AccentGold, Offset(p.x - 15f * propScale, p.y - 10f * propScale), Offset(p.x + 15f * propScale, p.y - 10f * propScale), 2.2f * propScale)
                    drawRect(GothicColors.AccentGold, Offset(p.x - 15f * propScale, p.y - 19f * propScale), Size(30f * propScale, 20f * propScale), style = Stroke(1.8f * propScale))
                }
                PropKind.BARREL -> {
                    if (!prop.used) {
                        drawCircle(Color(0xFF78350F), radius = 10.5f * propScale, center = Offset(p.x, p.y - 9f * propScale))
                        drawCircle(Color(0xFFD97706), radius = 10.5f * propScale, center = Offset(p.x, p.y - 9f * propScale), style = Stroke(1.6f * propScale))
                    }
                }
                PropKind.NPC_CAIN, PropKind.NPC_HEALER, PropKind.NPC_BLACKSMITH, PropKind.NPC_GAMBLER, PropKind.NPC_MERC -> {
                    drawOval(Color(0x66000000), Offset(p.x - 14f * worldScale, p.y - 5f * worldScale), Size(28f * worldScale, 11f * worldScale))
                    val robeColor = when (prop.kind) {
                        PropKind.NPC_CAIN -> Color(0xFF4B5563)
                        PropKind.NPC_HEALER -> Color(0xFF6B21A8)
                        PropKind.NPC_BLACKSMITH -> Color(0xFF7C2D12)
                        PropKind.NPC_GAMBLER -> Color(0xFF15803D)
                        else -> Color(0xFF1D4ED8)
                    }
                    drawRect(robeColor, Offset(p.x - 8.5f * worldScale, p.y - 28f * worldScale), Size(17f * worldScale, 24f * worldScale))
                    drawRect(GothicColors.AccentGold, Offset(p.x - 8.5f * worldScale, p.y - 28f * worldScale), Size(17f * worldScale, 24f * worldScale), style = Stroke(1.4f * worldScale))
                    drawCircle(Color(0xFFE0AC69), 7f * worldScale, Offset(p.x, p.y - 34f * worldScale))
                }
                else -> {
                    // Tall gothic shrine obelisk (taller than hero!)
                    val glow = if (prop.used) Color(0xFF4B5563) else Color(0xFFFACC15)
                    drawRect(Color(0xFF52525B), Offset(p.x - 7.5f * propScale, p.y - 38f * propScale), Size(15f * propScale, 40f * propScale))
                    drawRect(Color(0xFF27272A), Offset(p.x - 7.5f * propScale, p.y - 38f * propScale), Size(15f * propScale, 40f * propScale), style = Stroke(1.5f * propScale))
                    if (!prop.used) {
                        drawCircle(glow.copy(alpha = 0.4f), radius = 14f * propScale * portalPulse, center = Offset(p.x, p.y - 42f * propScale))
                    }
                    drawCircle(glow, radius = 7.5f * propScale, center = Offset(p.x, p.y - 42f * propScale))
                }
            }

            val alwaysShow = prop.kind.name.startsWith("NPC") || prop.kind == PropKind.STASH_CHEST ||
                prop.kind == PropKind.TOWN_PORTAL || prop.kind == PropKind.COW_PORTAL
            val showLabel = (alwaysShow && distHero <= 10.5) || (!prop.used && distHero <= 3.8 && prop.kind != PropKind.BARREL)
            if (showLabel) {
                labelPaint.color = GothicColors.AccentGold.toArgb()
                labelPaint.textSize = 10.5f * density
                val shortLabel = when (prop.kind) {
                    PropKind.NPC_CAIN -> "Cain"
                    PropKind.NPC_HEALER -> "Healer"
                    PropKind.NPC_BLACKSMITH -> "Smith"
                    PropKind.NPC_GAMBLER -> "Gamble"
                    PropKind.NPC_MERC -> "Merc"
                    PropKind.STASH_CHEST -> "Stash"
                    PropKind.NEXT_PORTAL -> "Exit"
                    PropKind.PREV_PORTAL -> "Back"
                    else -> prop.kind.label.substringBefore(" ")
                }
                drawContext.canvas.nativeCanvas.drawText(shortLabel, p.x, p.y - 44f * propScale, labelPaint)
            }
        }

        // 4. Corpses
        snapshot.monsters.filter { !it.alive && it.corpseAvailable }.forEach { corpse ->
            val p = toScreen(corpse.x, corpse.y)
            drawOval(Color(0x99581C1C), Offset(p.x - 13f * worldScale, p.y - 5f * worldScale), Size(26f * worldScale, 10f * worldScale))
        }

        // 5. Ground Loot Drops
        snapshot.groundDrops.forEach { drop ->
            val p = toScreen(drop.x, drop.y)
            if (p.x < -tileW * 2 || p.x > size.width + tileW * 2 || p.y < -tileH * 2 || p.y > size.height + tileH * 2) return@forEach
            val (label, col) = if (drop.item != null) {
                drop.item.displayTitle to GothicColors.forRarity(drop.item.rarity)
            } else {
                "${drop.goldAmount}g" to GothicColors.RarityRare
            }
            drawCircle(col, radius = 4.5f * worldScale, center = p)
            labelPaint.textSize = 10f * density
            val tw = labelPaint.measureText(label) + 9f * density
            val th = 15f * density
            drawRect(Color(0xD90A090C), Offset(p.x - tw / 2f, p.y - th - 7f * density), Size(tw, th))
            drawRect(col.copy(alpha = 0.72f), Offset(p.x - tw / 2f, p.y - th - 7f * density), Size(tw, th), style = Stroke(1.1f * density * 0.6f))
            labelPaint.color = col.toArgb()
            drawContext.canvas.nativeCanvas.drawText(label, p.x, p.y - 11f * density, labelPaint)
        }

        // 6. Auto-Target Crimson Reticle under closest alive enemy in combat range
        val autoTarget = snapshot.monsters
            .filter { it.alive && hypot(it.x - camX, it.y - camY) <= 8.5 }
            .minByOrNull { hypot(it.x - camX, it.y - camY) }
        if (autoTarget != null) {
            val tp = toScreen(autoTarget.x, autoTarget.y)
            val tr = 22f * autoTarget.archetype.scale * worldScale
            drawOval(
                color = Color(0xAAEF4444),
                topLeft = Offset(tp.x - tr, tp.y - tr * 0.45f),
                size = Size(tr * 2f, tr * 0.9f),
                style = Stroke(2.2f * worldScale)
            )
        }

        // 7. Articulated Minions & Mercenaries (unified worldScale!)
        snapshot.minions.forEach { minion ->
            val p = toScreen(minion.x, minion.y)
            drawDetailedMinion(p, minion, worldTime, scale = worldScale)
            val hpFrac = (minion.hp / minion.maxHp.coerceAtLeast(1.0)).coerceIn(0.0, 1.0).toFloat()
            val bw = 26f * worldScale
            drawRect(Color(0xCC000000), Offset(p.x - bw / 2f, p.y - 44f * worldScale), Size(bw, 4.5f * worldScale))
            drawRect(Color(0xFF4ADE80), Offset(p.x - bw / 2f, p.y - 44f * worldScale), Size(bw * hpFrac, 4.5f * worldScale))
        }

        // 8. Articulated Monsters, Elites & Towering Act Bosses (unified worldScale!)
        snapshot.monsters.filter { it.alive }.forEach { m ->
            val p = toScreen(m.x, m.y)
            if (p.x < -tileW * 2 || p.x > size.width + tileW * 2 || p.y < -tileH * 3 || p.y > size.height + tileH * 3) return@forEach
            drawDetailedMonster(p, m, worldTime, worldScale = worldScale)

            val sc = m.archetype.scale * worldScale
            if (m.curse != null) {
                drawCircle(Color(0xFFC084FC), radius = 10f * sc, center = Offset(p.x, p.y - 52f * sc), style = Stroke(2.4f * worldScale))
            }
            val barW = (if (m.archetype.isBoss) 74f else if (m.isUniqueElite) 48f else 32f) * worldScale
            val hpFrac = (m.hp / m.maxHp.coerceAtLeast(1.0)).coerceIn(0.0, 1.0).toFloat()
            val barY = p.y - (if (m.archetype.isBoss) 68f * sc else 49f * sc)
            drawRect(Color(0xCC000000), Offset(p.x - barW / 2f, barY), Size(barW, 5.5f * worldScale))
            drawRect(GothicColors.LifeBright, Offset(p.x - barW / 2f, barY), Size(barW * hpFrac, 5.5f * worldScale))

            if (m.archetype.isBoss || m.isUniqueElite) {
                labelPaint.textSize = (if (m.archetype.isBoss) 12f else 10f) * density
                labelPaint.color = if (m.archetype.isBoss) GothicColors.RarityUnique.toArgb() else GothicColors.RarityRare.toArgb()
                drawContext.canvas.nativeCanvas.drawText(m.displayName, p.x, barY - 5f * density, labelPaint)
            }
        }

        // 9. Articulated Hero Sprite (exact same worldScale as monsters & minions!)
        val heroPos = toScreen(snapshot.playerX, snapshot.playerY)
        val facingRightIso = (cos(snapshot.facingAngle) - sin(snapshot.facingAngle)) >= 0.0
        val mainWeaponCat = snapshot.hero.equipped[EquipSlot.MAIN_HAND]?.category
        val hasShield = snapshot.hero.equipped[EquipSlot.OFF_HAND] != null
        drawDetailedHero(
            feet = heroPos,
            heroClass = snapshot.hero.heroClass,
            facingRight = facingRightIso,
            walkPhase = snapshot.walkAnimPhase,
            swingProgress = snapshot.swingAnimProgress,
            hasShield = hasShield,
            weaponCategory = mainWeaponCat,
            hasActiveAura = snapshot.hero.activeAuraId != null,
            worldTime = worldTime,
            scale = worldScale
        )

        // 10. Projectiles
        snapshot.projectiles.forEach { proj ->
            val p = toScreen(proj.x, proj.y)
            val col = Color(proj.colorHex)
            drawCircle(col.copy(alpha = 0.35f), radius = (if (proj.isSpiralHammer) 14f else 10f) * worldScale, center = Offset(p.x, p.y - 16f * worldScale))
            drawCircle(col, radius = (if (proj.isSpiralHammer) 8f else 5.5f) * worldScale, center = Offset(p.x, p.y - 16f * worldScale))
        }

        // 11. Visual Combat Effects
        snapshot.effects.forEach { fxItem ->
            val progress = (fxItem.ageSec / fxItem.durationSec.coerceAtLeast(0.01)).coerceIn(0.0, 1.0).toFloat()
            val alpha = (1f - progress).coerceIn(0f, 1f)
            val p1 = toScreen(fxItem.x, fxItem.y)
            val col = Color(fxItem.colorHex).copy(alpha = alpha)
            when (fxItem.kind) {
                "lightning_arc" -> {
                    val p2 = toScreen(fxItem.targetX, fxItem.targetY)
                    val mid = Offset((p1.x + p2.x) / 2f + 10f * worldScale, (p1.y + p2.y) / 2f - 14f * worldScale)
                    drawLine(col, Offset(p1.x, p1.y - 16f * worldScale), mid, strokeWidth = 4f * worldScale)
                    drawLine(col, mid, Offset(p2.x, p2.y - 16f * worldScale), strokeWidth = 4f * worldScale)
                }
                "ring", "explosion" -> {
                    val rx = (fxItem.radius * tileW * 0.45f * (0.4f + 0.6f * progress)).toFloat().coerceAtLeast(4f)
                    val ry = (fxItem.radius * tileH * 0.45f * (0.4f + 0.6f * progress)).toFloat().coerceAtLeast(2f)
                    drawOval(col.copy(alpha = alpha * 0.3f), Offset(p1.x - rx, p1.y - ry), Size(rx * 2f, ry * 2f))
                    drawOval(col, Offset(p1.x - rx, p1.y - ry), Size(rx * 2f, ry * 2f), style = Stroke(3.2f * worldScale))
                }
                "level_up" -> {
                    val topY = p1.y - 170f * worldScale
                    val botY = p1.y + 8f * worldScale
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color(0xCCFACC15).copy(alpha = alpha), Color.Transparent),
                            startY = topY,
                            endY = botY
                        ),
                        topLeft = Offset(p1.x - 22f * worldScale, topY),
                        size = Size(44f * worldScale, (botY - topY).coerceAtLeast(4f))
                    )
                }
                else -> {
                    val p2 = toScreen(fxItem.targetX, fxItem.targetY)
                    drawLine(col, Offset(p1.x, p1.y - 16f * worldScale), Offset(p2.x, p2.y - 16f * worldScale), strokeWidth = 5.5f * worldScale, cap = StrokeCap.Round)
                }
            }
        }

        // 12. Floating Combat Damage Numbers
        snapshot.floatingTexts.forEach { ft ->
            val progress = (ft.ageSec / ft.durationSec.coerceAtLeast(0.01)).coerceIn(0.0, 1.0).toFloat()
            val p = toScreen(ft.x, ft.y)
            dmgPaint.textSize = 12f * density
            dmgPaint.color = Color(ft.colorHex).copy(alpha = (1f - progress * 0.8f).coerceIn(0f, 1f)).toArgb()
            drawContext.canvas.nativeCanvas.drawText(ft.text, p.x, p.y - 38f * worldScale - progress * 34f * worldScale, dmgPaint)
        }

        // 13. Warm Gothic Light-Radius Vignette
        val vignetteRadius = (maxOf(size.width, size.height) * 0.64f).coerceAtLeast(10f)
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x16F59E0B), Color.Transparent, Color(0x36000000), Color(0xBB060508)),
                center = Offset(centerX, centerY),
                radius = vignetteRadius
            )
        )

        // 14. Clean Fog-of-War Upper-Right Automap (props only revealed in explored areas!)
        if (showAutomap) {
            drawUpperRightAutomap(snapshot)
        }
    }
}

private fun DrawScope.drawIsoDiamond(center: Offset, w: Float, h: Float, fill: Color, stroke: Color) {
    val hw = w / 2f
    val hh = h / 2f
    val path = Path().apply {
        moveTo(center.x, center.y - hh)
        lineTo(center.x + hw, center.y)
        lineTo(center.x, center.y + hh)
        lineTo(center.x - hw, center.y)
        close()
    }
    drawPath(path, color = fill)
    drawPath(path, color = stroke, style = Stroke(width = 1f))
}

private fun DrawScope.drawIsoWallBlock(center: Offset, w: Float, h: Float, wallH: Float, topCol: Color, sideCol: Color) {
    val hw = w / 2f
    val hh = h / 2f
    val leftFace = Path().apply {
        moveTo(center.x - hw, center.y)
        lineTo(center.x, center.y + hh)
        lineTo(center.x, center.y + hh - wallH)
        lineTo(center.x - hw, center.y - wallH)
        close()
    }
    drawPath(leftFace, color = sideCol)
    val rightFace = Path().apply {
        moveTo(center.x + hw, center.y)
        lineTo(center.x, center.y + hh)
        lineTo(center.x, center.y + hh - wallH)
        lineTo(center.x + hw, center.y - wallH)
        close()
    }
    drawPath(rightFace, color = sideCol.copy(red = sideCol.red * 0.74f, green = sideCol.green * 0.74f, blue = sideCol.blue * 0.74f))
    drawIsoDiamond(Offset(center.x, center.y - wallH), w, h, topCol, Color(0x55000000))
    drawLine(Color(0x22FFFFFF), Offset(center.x - hw, center.y - wallH), Offset(center.x, center.y - wallH - hh), 1f)
}

private fun DrawScope.drawUpperRightAutomap(snapshot: WorldSnapshot) {
    val mapW = AUTOMAP_WIDTH_DP.toPx()
    val mapH = AUTOMAP_HEIGHT_DP.toPx()
    val pad = 8.dp.toPx()
    val ox = (size.width - mapW - pad).coerceAtLeast(8f)
    val oy = pad
    val cellW = mapW / snapshot.dungeon.width.coerceAtLeast(1)
    val cellH = mapH / snapshot.dungeon.height.coerceAtLeast(1)

    drawRect(Color(0xBA0A080C), Offset(ox, oy), Size(mapW, mapH))
    drawRect(GothicColors.BorderGold.copy(alpha = 0.85f), Offset(ox, oy), Size(mapW, mapH), style = Stroke(1.5.dp.toPx()))

    snapshot.exploredTiles.forEach { idx ->
        val tx = idx % snapshot.dungeon.width
        val ty = idx / snapshot.dungeon.width
        val tile = snapshot.dungeon.tileAt(tx, ty)
        if (tile == TileType.FLOOR || tile == TileType.ROAD) {
            drawRect(
                color = if (tile == TileType.ROAD) Color(0xBBA89F91) else Color(0x885C5246),
                topLeft = Offset(ox + tx * cellW, oy + ty * cellH),
                size = Size(cellW + 0.8f, cellH + 0.8f)
            )
        }
    }
    // Fog-of-war respected: only show props on explored tiles!
    snapshot.props.forEach { prop ->
        val tidx = prop.y.toInt() * snapshot.dungeon.width + prop.x.toInt()
        if (tidx !in snapshot.exploredTiles) return@forEach
        val col = when (prop.kind) {
            PropKind.WAYPOINT, PropKind.TOWN_PORTAL -> GothicColors.PortalBlue
            PropKind.NEXT_PORTAL, PropKind.COW_PORTAL -> GothicColors.AccentGold
            PropKind.CHEST -> if (!prop.used) Color(0xFFFBBF24) else return@forEach
            else -> return@forEach
        }
        drawCircle(col, radius = 2.6.dp.toPx(), center = Offset(ox + prop.x.toFloat() * cellW, oy + prop.y.toFloat() * cellH))
    }
    snapshot.monsters.filter { it.alive }.forEach { m ->
        val tidx = m.y.toInt() * snapshot.dungeon.width + m.x.toInt()
        if (tidx in snapshot.exploredTiles) {
            drawCircle(
                color = if (m.archetype.isBoss) Color(0xFFFACC15) else Color(0xFFEF4444),
                radius = (if (m.archetype.isBoss) 3.0f else 1.8f) * density,
                center = Offset(ox + m.x.toFloat() * cellW, oy + m.y.toFloat() * cellH)
            )
        }
    }
    val hx = ox + snapshot.playerX.toFloat() * cellW
    val hy = oy + snapshot.playerY.toFloat() * cellH
    drawCircle(GothicColors.AccentGold, radius = 3.8.dp.toPx(), center = Offset(hx, hy))
    drawCircle(Color.White, radius = 2.0.dp.toPx(), center = Offset(hx, hy))
}
