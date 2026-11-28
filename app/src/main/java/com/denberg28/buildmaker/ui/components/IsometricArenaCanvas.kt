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
import com.denberg28.buildmaker.domain.PropKind
import com.denberg28.buildmaker.domain.TileType
import com.denberg28.buildmaker.domain.WorldSnapshot
import com.denberg28.buildmaker.model.EquipSlot
import com.denberg28.buildmaker.ui.components.CharacterArtRenderer.drawDetailedHero
import com.denberg28.buildmaker.ui.components.CharacterArtRenderer.drawDetailedMinion
import com.denberg28.buildmaker.ui.components.CharacterArtRenderer.drawDetailedMonster
import com.denberg28.buildmaker.ui.theme.GothicColors
import kotlin.math.cos
import kotlin.math.sin

// Rendering — Isometric diamond tile geometry (px)
// Adjust TILE_WIDTH_PX and TILE_HEIGHT_PX together (2:1 ratio) to change camera zoom.
private const val TILE_WIDTH_PX = 90f
private const val TILE_HEIGHT_PX = 45f
private const val WALL_HEIGHT_PX = 30f

@Composable
fun IsometricArenaCanvas(
    snapshot: WorldSnapshot,
    showAutomap: Boolean,
    onTapWorld: (Double, Double) -> Unit,
    modifier: Modifier = Modifier
) {
    // Keep latest player coordinates in updated state so pointerInput never restarts at 60 Hz!
    val latestPlayerX by rememberUpdatedState(snapshot.playerX)
    val latestPlayerY by rememberUpdatedState(snapshot.playerY)
    val latestTapHandler by rememberUpdatedState(onTapWorld)

    val labelPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            textSize = 23f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            setShadowLayer(3f, 1f, 1f, android.graphics.Color.BLACK)
        }
    }
    val dmgPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            textSize = 26f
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
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val dx = (tapOffset.x - cx) / (TILE_WIDTH_PX / 2f)
                    val dy = (tapOffset.y - cy) / (TILE_HEIGHT_PX / 2f)
                    val relX = (dx + dy) / 2.0
                    val relY = (dy - dx) / 2.0
                    latestTapHandler(latestPlayerX + relX, latestPlayerY + relY)
                }
            }
    ) {
        if (size.width <= 2f || size.height <= 2f) return@Canvas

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
                x = centerX + (rx - ry) * (TILE_WIDTH_PX / 2f),
                y = centerY + (rx + ry) * (TILE_HEIGHT_PX / 2f)
            )
        }

        // Deep obsidian backdrop
        drawRect(GothicColors.ObsidianBg)

        // 1. Isometric floor & 2.5D extruded walls in painter's order (wider radius for landscape)
        val minTx = (camX.toInt() - 14).coerceAtLeast(0)
        val maxTx = (camX.toInt() + 14).coerceAtMost(snapshot.dungeon.width - 1)
        val minTy = (camY.toInt() - 14).coerceAtLeast(0)
        val maxTy = (camY.toInt() + 14).coerceAtMost(snapshot.dungeon.height - 1)

        val floorA = Color(biome.floorHexA)
        val floorB = Color(biome.floorHexB)
        val wallTop = Color(biome.wallTopHex)
        val wallSide = Color(biome.wallSideHex)
        val roadCol = Color(0xFF473E34)

        for (sum in (minTx + minTy)..(maxTx + maxTy)) {
            for (tx in minTx..maxTx) {
                val ty = sum - tx
                if (ty !in minTy..maxTy) continue
                val tile = snapshot.dungeon.tileAt(tx, ty)
                val center = toScreen(tx + 0.5, ty + 0.5)
                if (center.x < -TILE_WIDTH_PX || center.x > size.width + TILE_WIDTH_PX ||
                    center.y < -TILE_HEIGHT_PX * 2 || center.y > size.height + TILE_HEIGHT_PX * 2
                ) continue

                when (tile) {
                    TileType.FLOOR, TileType.ROAD -> {
                        val fill = when {
                            tile == TileType.ROAD -> roadCol
                            (tx + ty) % 2 == 0 -> floorA
                            else -> floorB
                        }
                        drawIsoDiamond(center, TILE_WIDTH_PX, TILE_HEIGHT_PX, fill, Color(0x30000000))
                        // Subtle cobblestone / flagstone detail every few tiles
                        if ((tx * 7 + ty * 13) % 5 == 0) {
                            drawLine(
                                color = Color(0x22FFFFFF),
                                start = Offset(center.x - 12f, center.y),
                                end = Offset(center.x + 8f, center.y + 4f),
                                strokeWidth = 1.2f
                            )
                        }
                    }
                    TileType.WALL -> {
                        drawIsoWallBlock(center, TILE_WIDTH_PX, TILE_HEIGHT_PX, WALL_HEIGHT_PX, wallTop, wallSide)
                    }
                    TileType.WATER_HAZARD -> {
                        drawIsoDiamond(center, TILE_WIDTH_PX, TILE_HEIGHT_PX, Color(0xFF14344B), Color(0x33000000))
                    }
                }
            }
        }

        // 2. Ground Hazards (Meteor craters, Fire patches, Blizzards)
        snapshot.hazards.forEach { h ->
            val p = toScreen(h.x, h.y)
            val rx = (h.radius * TILE_WIDTH_PX * 0.45).toFloat().coerceAtLeast(8f)
            val ry = (h.radius * TILE_HEIGHT_PX * 0.45).toFloat().coerceAtLeast(4f)
            val hazardColor = when (h.kind) {
                "meteor_pending" -> Color(0x66F97316)
                "fire_patch" -> Color(0x88DC2626)
                else -> Color(0x6638BDF8)
            }
            drawOval(hazardColor, Offset(p.x - rx, p.y - ry), Size(rx * 2f, ry * 2f))
            drawOval(hazardColor.copy(alpha = 0.95f), Offset(p.x - rx, p.y - ry), Size(rx * 2f, ry * 2f), style = Stroke(3f))
        }

        // 3. Props, Swirling Portals, Shrines, Chests, Town NPCs
        val portalPulse = (0.88f + 0.12f * sin(worldTime * 5.0).toFloat())
        snapshot.props.forEach { prop ->
            val p = toScreen(prop.x, prop.y)
            if (p.x < -120f || p.x > size.width + 120f || p.y < -120f || p.y > size.height + 120f) return@forEach
            when (prop.kind) {
                PropKind.WAYPOINT -> {
                    drawIsoDiamond(p, 58f, 29f, Color(0xFF1E3A8A), GothicColors.PortalBlue)
                    drawCircle(Color(0x8838BDF8), radius = 15f * portalPulse, center = p)
                    drawCircle(Color(0xCCBAE6FD), radius = 7f, center = p)
                }
                PropKind.TOWN_PORTAL -> {
                    drawOval(
                        brush = Brush.radialGradient(
                            colors = listOf(Color.White, GothicColors.PortalBlue, Color(0x001D4ED8)),
                            center = Offset(p.x, p.y - 26f),
                            radius = (34f * portalPulse).coerceAtLeast(10f)
                        ),
                        topLeft = Offset(p.x - 24f * portalPulse, p.y - 58f * portalPulse),
                        size = Size(48f * portalPulse, 64f * portalPulse)
                    )
                }
                PropKind.COW_PORTAL -> {
                    drawOval(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFFFCA5A5), Color(0xFFDC2626), Color(0x007F1D1D)),
                            center = Offset(p.x, p.y - 26f),
                            radius = (36f * portalPulse).coerceAtLeast(10f)
                        ),
                        topLeft = Offset(p.x - 25f * portalPulse, p.y - 60f * portalPulse),
                        size = Size(50f * portalPulse, 66f * portalPulse)
                    )
                }
                PropKind.NEXT_PORTAL, PropKind.PREV_PORTAL -> {
                    drawOval(
                        color = if (prop.kind == PropKind.NEXT_PORTAL) Color(0xBBF59E0B) else Color(0xAA94A3B8),
                        topLeft = Offset(p.x - 20f, p.y - 46f),
                        size = Size(40f, 52f)
                    )
                    drawOval(GothicColors.AccentGold, Offset(p.x - 20f, p.y - 46f), Size(40f, 52f), style = Stroke(2.5f))
                }
                PropKind.CHEST, PropKind.STASH_CHEST -> {
                    val col = if (prop.used) Color(0xFF4B3F31) else Color(0xFF92400E)
                    drawRect(col, Offset(p.x - 18f, p.y - 20f), Size(36f, 22f))
                    drawLine(GothicColors.AccentGold, Offset(p.x - 18f, p.y - 12f), Offset(p.x + 18f, p.y - 12f), 2.5f)
                    drawRect(GothicColors.AccentGold, Offset(p.x - 18f, p.y - 20f), Size(36f, 22f), style = Stroke(2.5f))
                }
                PropKind.BARREL -> {
                    if (!prop.used) {
                        drawCircle(Color(0xFF78350F), radius = 12f, center = Offset(p.x, p.y - 9f))
                        drawCircle(Color(0xFFD97706), radius = 12f, center = Offset(p.x, p.y - 9f), style = Stroke(2f))
                    }
                }
                PropKind.NPC_CAIN, PropKind.NPC_HEALER, PropKind.NPC_BLACKSMITH, PropKind.NPC_GAMBLER, PropKind.NPC_MERC -> {
                    // Robed Town NPC figure
                    drawOval(Color(0x66000000), Offset(p.x - 15f, p.y - 5f), Size(30f, 11f))
                    val robeColor = when (prop.kind) {
                        PropKind.NPC_CAIN -> Color(0xFF4B5563)
                        PropKind.NPC_HEALER -> Color(0xFF6B21A8)
                        PropKind.NPC_BLACKSMITH -> Color(0xFF7C2D12)
                        PropKind.NPC_GAMBLER -> Color(0xFF15803D)
                        else -> Color(0xFF1D4ED8)
                    }
                    drawRect(robeColor, Offset(p.x - 9f, p.y - 30f), Size(18f, 26f))
                    drawRect(GothicColors.AccentGold, Offset(p.x - 9f, p.y - 30f), Size(18f, 26f), style = Stroke(1.6f))
                    drawCircle(Color(0xFFE0AC69), 7.5f, Offset(p.x, p.y - 37f))
                }
                else -> {
                    val glow = if (prop.used) Color(0xFF4B5563) else Color(0xFFFACC15)
                    drawRect(Color(0xFF52525B), Offset(p.x - 8f, p.y - 36f), Size(16f, 38f))
                    drawCircle(glow.copy(alpha = 0.4f), radius = 15f * portalPulse, center = Offset(p.x, p.y - 40f))
                    drawCircle(glow, radius = 9f, center = Offset(p.x, p.y - 40f))
                }
            }
            if (!prop.used || prop.kind.name.startsWith("NPC") || prop.kind == PropKind.STASH_CHEST || prop.kind == PropKind.WAYPOINT) {
                labelPaint.color = GothicColors.AccentGold.toArgb()
                labelPaint.textSize = 21f
                drawContext.canvas.nativeCanvas.drawText(prop.kind.label, p.x, p.y - 49f, labelPaint)
            }
        }

        // 4. Fallen Corpses (available for Necromancer Corpse Explosion)
        snapshot.monsters.filter { !it.alive && it.corpseAvailable }.forEach { corpse ->
            val p = toScreen(corpse.x, corpse.y)
            drawOval(Color(0x99581C1C), Offset(p.x - 15f, p.y - 6f), Size(30f, 12f))
        }

        // 5. Ground Loot Drops (Classic Diablo II colored loot plates!)
        snapshot.groundDrops.forEach { drop ->
            val p = toScreen(drop.x, drop.y)
            if (p.x < -120f || p.x > size.width + 120f || p.y < -120f || p.y > size.height + 120f) return@forEach
            val (label, col) = if (drop.item != null) {
                drop.item.displayTitle to GothicColors.forRarity(drop.item.rarity)
            } else {
                "${drop.goldAmount} Gold" to GothicColors.RarityRare
            }
            drawCircle(col, radius = 6f, center = p)
            labelPaint.textSize = 20f
            val tw = labelPaint.measureText(label) + 14f
            drawRect(Color(0xD90A090C), Offset(p.x - tw / 2f, p.y - 34f), Size(tw, 24f))
            drawRect(col.copy(alpha = 0.7f), Offset(p.x - tw / 2f, p.y - 34f), Size(tw, 24f), style = Stroke(1.5f))
            labelPaint.color = col.toArgb()
            drawContext.canvas.nativeCanvas.drawText(label, p.x, p.y - 16f, labelPaint)
        }

        // 6. Articulated Minions & Mercenaries
        snapshot.minions.forEach { minion ->
            val p = toScreen(minion.x, minion.y)
            drawDetailedMinion(p, minion, worldTime)
            val hpFrac = (minion.hp / minion.maxHp.coerceAtLeast(1.0)).coerceIn(0.0, 1.0).toFloat()
            drawRect(Color(0xCC000000), Offset(p.x - 16f, p.y - 48f), Size(32f, 5f))
            drawRect(Color(0xFF4ADE80), Offset(p.x - 16f, p.y - 48f), Size(32f * hpFrac, 5f))
        }

        // 7. Articulated Monsters, Champions, Unique Elites & Epic Act Bosses
        snapshot.monsters.filter { it.alive }.forEach { m ->
            val p = toScreen(m.x, m.y)
            if (p.x < -140f || p.x > size.width + 140f || p.y < -140f || p.y > size.height + 140f) return@forEach
            drawDetailedMonster(p, m, worldTime)

            val sc = m.archetype.scale
            if (m.curse != null) {
                drawCircle(Color(0xFFC084FC), radius = 12f * sc, center = Offset(p.x, p.y - 54f * sc), style = Stroke(3f))
            }
            val barW = if (m.archetype.isBoss) 96f else if (m.isUniqueElite) 64f else 42f
            val hpFrac = (m.hp / m.maxHp.coerceAtLeast(1.0)).coerceIn(0.0, 1.0).toFloat()
            val barY = p.y - (if (m.archetype.isBoss) 66f * sc else 48f * sc)
            drawRect(Color(0xCC000000), Offset(p.x - barW / 2f, barY), Size(barW, 7f))
            drawRect(GothicColors.LifeBright, Offset(p.x - barW / 2f, barY), Size(barW * hpFrac, 7f))

            if (m.archetype.isBoss || m.isUniqueElite || m.isChampion) {
                labelPaint.textSize = if (m.archetype.isBoss) 24f else 20f
                labelPaint.color = when {
                    m.archetype.isBoss -> GothicColors.RarityUnique.toArgb()
                    m.isUniqueElite -> GothicColors.RarityRare.toArgb()
                    else -> GothicColors.RarityMagic.toArgb()
                }
                drawContext.canvas.nativeCanvas.drawText(m.displayName, p.x, barY - 6f, labelPaint)
            }
        }

        // 8. Articulated Detailed Hero Sprite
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
            scale = 1.08f
        )

        // 9. Projectiles
        snapshot.projectiles.forEach { proj ->
            val p = toScreen(proj.x, proj.y)
            val col = Color(proj.colorHex)
            drawCircle(col.copy(alpha = 0.35f), radius = if (proj.isSpiralHammer) 18f else 13f, center = Offset(p.x, p.y - 16f))
            drawCircle(col, radius = if (proj.isSpiralHammer) 10f else 7f, center = Offset(p.x, p.y - 16f))
        }

        // 10. Visual Combat Effects
        snapshot.effects.forEach { fxItem ->
            val progress = (fxItem.ageSec / fxItem.durationSec.coerceAtLeast(0.01)).coerceIn(0.0, 1.0).toFloat()
            val alpha = (1f - progress).coerceIn(0f, 1f)
            val p1 = toScreen(fxItem.x, fxItem.y)
            val col = Color(fxItem.colorHex).copy(alpha = alpha)
            when (fxItem.kind) {
                "lightning_arc" -> {
                    val p2 = toScreen(fxItem.targetX, fxItem.targetY)
                    val mid = Offset((p1.x + p2.x) / 2f + 12f, (p1.y + p2.y) / 2f - 18f)
                    drawLine(col, Offset(p1.x, p1.y - 16f), mid, strokeWidth = 5f)
                    drawLine(col, mid, Offset(p2.x, p2.y - 16f), strokeWidth = 5f)
                }
                "ring", "explosion" -> {
                    val rx = (fxItem.radius * TILE_WIDTH_PX * 0.45f * (0.4f + 0.6f * progress)).toFloat().coerceAtLeast(4f)
                    val ry = (fxItem.radius * TILE_HEIGHT_PX * 0.45f * (0.4f + 0.6f * progress)).toFloat().coerceAtLeast(2f)
                    drawOval(col.copy(alpha = alpha * 0.3f), Offset(p1.x - rx, p1.y - ry), Size(rx * 2f, ry * 2f))
                    drawOval(col, Offset(p1.x - rx, p1.y - ry), Size(rx * 2f, ry * 2f), style = Stroke(4f))
                }
                "level_up" -> {
                    val topY = p1.y - 220f
                    val botY = p1.y + 10f
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color(0xCCFACC15).copy(alpha = alpha), Color.Transparent),
                            startY = topY,
                            endY = botY
                        ),
                        topLeft = Offset(p1.x - 28f, topY),
                        size = Size(56f, botY - topY)
                    )
                }
                else -> {
                    val p2 = toScreen(fxItem.targetX, fxItem.targetY)
                    drawLine(col, Offset(p1.x, p1.y - 16f), Offset(p2.x, p2.y - 16f), strokeWidth = 7f, cap = StrokeCap.Round)
                }
            }
        }

        // 11. Floating Combat Damage Numbers
        snapshot.floatingTexts.forEach { ft ->
            val progress = (ft.ageSec / ft.durationSec.coerceAtLeast(0.01)).coerceIn(0.0, 1.0).toFloat()
            val p = toScreen(ft.x, ft.y)
            dmgPaint.color = Color(ft.colorHex).copy(alpha = (1f - progress * 0.8f).coerceIn(0f, 1f)).toArgb()
            drawContext.canvas.nativeCanvas.drawText(ft.text, p.x, p.y - 42f - progress * 44f, dmgPaint)
        }

        // 12. Gothic Light-Radius Torch Vignette (clamped radius >= 10f to prevent RadialGradient crash)
        val vignetteRadius = (maxOf(size.width, size.height) * 0.62f).coerceAtLeast(10f)
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(Color.Transparent, Color(0x28000000), Color(0xBB070609)),
                center = Offset(centerX, centerY),
                radius = vignetteRadius
            )
        )

        // 13. Classic Transparent Automap Overlay (Top-Right, scaled cleanly for landscape)
        if (showAutomap) {
            drawAutomapOverlay(snapshot)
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
    drawPath(rightFace, color = sideCol.copy(red = sideCol.red * 0.78f, green = sideCol.green * 0.78f, blue = sideCol.blue * 0.78f))
    drawIsoDiamond(Offset(center.x, center.y - wallH), w, h, topCol, Color(0x44000000))
}

private fun DrawScope.drawAutomapOverlay(snapshot: WorldSnapshot) {
    val mapW = 132f
    val mapH = 132f
    val ox = (size.width - mapW - 12f).coerceAtLeast(8f)
    val oy = 52f
    val cellW = mapW / snapshot.dungeon.width.coerceAtLeast(1)
    val cellH = mapH / snapshot.dungeon.height.coerceAtLeast(1)

    drawRect(Color(0x880B090C), Offset(ox, oy), Size(mapW, mapH))
    drawRect(GothicColors.BorderGold.copy(alpha = 0.7f), Offset(ox, oy), Size(mapW, mapH), style = Stroke(1.5f))

    snapshot.exploredTiles.forEach { idx ->
        val tx = idx % snapshot.dungeon.width
        val ty = idx / snapshot.dungeon.width
        val tile = snapshot.dungeon.tileAt(tx, ty)
        if (tile == TileType.FLOOR || tile == TileType.ROAD) {
            drawRect(
                color = if (tile == TileType.ROAD) Color(0x88A89F91) else Color(0x66524A40),
                topLeft = Offset(ox + tx * cellW, oy + ty * cellH),
                size = Size(cellW + 0.5f, cellH + 0.5f)
            )
        }
    }
    snapshot.props.forEach { prop ->
        val col = when (prop.kind) {
            PropKind.WAYPOINT, PropKind.TOWN_PORTAL -> GothicColors.PortalBlue
            PropKind.NEXT_PORTAL, PropKind.COW_PORTAL -> GothicColors.AccentGold
            else -> return@forEach
        }
        drawCircle(col, radius = 3.2f, center = Offset(ox + prop.x.toFloat() * cellW, oy + prop.y.toFloat() * cellH))
    }
    snapshot.monsters.filter { it.alive }.forEach { m ->
        val tidx = m.y.toInt() * snapshot.dungeon.width + m.x.toInt()
        if (tidx in snapshot.exploredTiles) {
            drawCircle(
                color = if (m.archetype.isBoss) Color(0xFFFACC15) else Color(0xFFEF4444),
                radius = if (m.archetype.isBoss) 3.5f else 2f,
                center = Offset(ox + m.x.toFloat() * cellW, oy + m.y.toFloat() * cellH)
            )
        }
    }
    drawCircle(Color.White, radius = 3.2f, center = Offset(ox + snapshot.playerX.toFloat() * cellW, oy + snapshot.playerY.toFloat() * cellH))
}
