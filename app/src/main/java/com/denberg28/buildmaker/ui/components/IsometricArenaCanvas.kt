package com.denberg28.buildmaker.ui.components

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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
import com.denberg28.buildmaker.ui.theme.GothicColors
import kotlin.math.cos
import kotlin.math.sin

// Rendering — Isometric diamond tile geometry (px)
// Adjust TILE_WIDTH_PX and TILE_HEIGHT_PX to zoom camera closer or wider.
private const val TILE_WIDTH_PX = 86f
private const val TILE_HEIGHT_PX = 43f
private const val WALL_HEIGHT_PX = 28f

@Composable
fun IsometricArenaCanvas(
    snapshot: WorldSnapshot,
    showAutomap: Boolean,
    onTapWorld: (Double, Double) -> Unit,
    modifier: Modifier = Modifier
) {
    val labelPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            textSize = 24f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
    }
    val dmgPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            textSize = 27f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            setShadowLayer(4f, 1f, 2f, android.graphics.Color.BLACK)
        }
    }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(snapshot.playerX, snapshot.playerY) {
                detectTapGestures { tapOffset ->
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val dx = (tapOffset.x - cx) / (TILE_WIDTH_PX / 2f)
                    val dy = (tapOffset.y - cy) / (TILE_HEIGHT_PX / 2f)
                    val relX = (dx + dy) / 2.0
                    val relY = (dy - dx) / 2.0
                    onTapWorld(snapshot.playerX + relX, snapshot.playerY + relY)
                }
            }
    ) {
        val centerX = size.width / 2f
        val centerY = size.height / 2f
        val camX = snapshot.playerX
        val camY = snapshot.playerY
        val biome = snapshot.dungeon.zone.biome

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

        // 1. Isometric floor & raised walls in painter's order (tx + ty ascending)
        val minTx = (camX.toInt() - 12).coerceAtLeast(0)
        val maxTx = (camX.toInt() + 12).coerceAtMost(snapshot.dungeon.width - 1)
        val minTy = (camY.toInt() - 12).coerceAtLeast(0)
        val maxTy = (camY.toInt() + 12).coerceAtMost(snapshot.dungeon.height - 1)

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
                        drawIsoDiamond(center, TILE_WIDTH_PX, TILE_HEIGHT_PX, fill, Color(0x26000000))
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
            val rx = (h.radius * TILE_WIDTH_PX * 0.45).toFloat()
            val ry = (h.radius * TILE_HEIGHT_PX * 0.45).toFloat()
            val hazardColor = when (h.kind) {
                "meteor_pending" -> Color(0x66F97316)
                "fire_patch" -> Color(0x88DC2626)
                else -> Color(0x6638BDF8)
            }
            drawOval(
                color = hazardColor,
                topLeft = Offset(p.x - rx, p.y - ry),
                size = Size(rx * 2f, ry * 2f)
            )
            drawOval(
                color = hazardColor.copy(alpha = 0.95f),
                topLeft = Offset(p.x - rx, p.y - ry),
                size = Size(rx * 2f, ry * 2f),
                style = Stroke(width = 3f)
            )
        }

        // 3. Props, Portals, Shrines, Chests, Town NPCs
        snapshot.props.forEach { prop ->
            val p = toScreen(prop.x, prop.y)
            if (p.x < -120f || p.x > size.width + 120f || p.y < -120f || p.y > size.height + 120f) return@forEach
            when (prop.kind) {
                PropKind.WAYPOINT -> {
                    drawIsoDiamond(p, 52f, 26f, Color(0xFF1E3A8A), GothicColors.PortalBlue)
                    drawCircle(Color(0x8838BDF8), radius = 14f, center = p)
                }
                PropKind.TOWN_PORTAL -> {
                    drawOval(
                        brush = Brush.radialGradient(listOf(Color.White, GothicColors.PortalBlue, Color(0x001D4ED8)), center = Offset(p.x, p.y - 24f), radius = 34f),
                        topLeft = Offset(p.x - 22f, p.y - 54f),
                        size = Size(44f, 60f)
                    )
                }
                PropKind.COW_PORTAL -> {
                    drawOval(
                        brush = Brush.radialGradient(listOf(Color(0xFFFCA5A5), Color(0xFFDC2626), Color(0x007F1D1D)), center = Offset(p.x, p.y - 24f), radius = 36f),
                        topLeft = Offset(p.x - 24f, p.y - 56f),
                        size = Size(48f, 64f)
                    )
                }
                PropKind.NEXT_PORTAL, PropKind.PREV_PORTAL -> {
                    drawOval(
                        color = if (prop.kind == PropKind.NEXT_PORTAL) Color(0xAAF59E0B) else Color(0xAA94A3B8),
                        topLeft = Offset(p.x - 20f, p.y - 44f),
                        size = Size(40f, 50f)
                    )
                }
                PropKind.CHEST, PropKind.STASH_CHEST -> {
                    val col = if (prop.used) Color(0xFF4B3F31) else Color(0xFFB45309)
                    drawRect(col, topLeft = Offset(p.x - 16f, p.y - 18f), size = Size(32f, 20f))
                    drawRect(GothicColors.AccentGold, topLeft = Offset(p.x - 16f, p.y - 18f), size = Size(32f, 20f), style = Stroke(2.5f))
                }
                PropKind.BARREL -> {
                    if (!prop.used) {
                        drawCircle(Color(0xFF78350F), radius = 12f, center = Offset(p.x, p.y - 8f))
                        drawCircle(Color(0xFF92400E), radius = 12f, center = Offset(p.x, p.y - 8f), style = Stroke(2f))
                    }
                }
                PropKind.NPC_CAIN, PropKind.NPC_HEALER, PropKind.NPC_BLACKSMITH, PropKind.NPC_GAMBLER, PropKind.NPC_MERC -> {
                    drawCircle(Color(0x66000000), radius = 16f, center = Offset(p.x, p.y + 2f))
                    drawCircle(GothicColors.AccentGold, radius = 14f, center = Offset(p.x, p.y - 16f))
                    drawCircle(Color(0xFF1F2937), radius = 14f, center = Offset(p.x, p.y - 16f), style = Stroke(2.5f))
                }
                else -> {
                    // Shrines
                    val glow = if (prop.used) Color(0xFF4B5563) else Color(0xFFFACC15)
                    drawRect(Color(0xFF52525B), topLeft = Offset(p.x - 8f, p.y - 34f), size = Size(16f, 36f))
                    drawCircle(glow, radius = 10f, center = Offset(p.x, p.y - 38f))
                }
            }
            if (!prop.used || prop.kind.name.startsWith("NPC") || prop.kind == PropKind.STASH_CHEST || prop.kind == PropKind.WAYPOINT) {
                labelPaint.color = GothicColors.AccentGold.toArgb()
                labelPaint.textSize = 22f
                drawContext.canvas.nativeCanvas.drawText(prop.kind.label, p.x, p.y - 46f, labelPaint)
            }
        }

        // 4. Corpses (available for Necromancer Corpse Explosion)
        snapshot.monsters.filter { !it.alive && it.corpseAvailable }.forEach { corpse ->
            val p = toScreen(corpse.x, corpse.y)
            drawOval(Color(0x99581C1C), topLeft = Offset(p.x - 14f, p.y - 6f), size = Size(28f, 12f))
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
            labelPaint.textSize = 21f
            val tw = labelPaint.measureText(label) + 14f
            drawRect(Color(0xCC0A090C), topLeft = Offset(p.x - tw / 2f, p.y - 34f), size = Size(tw, 24f))
            drawRect(col.copy(alpha = 0.65f), topLeft = Offset(p.x - tw / 2f, p.y - 34f), size = Size(tw, 24f), style = Stroke(1.5f))
            labelPaint.color = col.toArgb()
            drawContext.canvas.nativeCanvas.drawText(label, p.x, p.y - 16f, labelPaint)
        }

        // 6. Minions & Mercenary
        snapshot.minions.forEach { minion ->
            val p = toScreen(minion.x, minion.y)
            drawCircle(Color(0x66000000), radius = 14f, center = Offset(p.x, p.y + 2f))
            drawCircle(Color(minion.colorHex), radius = 13f, center = Offset(p.x, p.y - 14f))
            drawCircle(Color(0xFF0F172A), radius = 13f, center = Offset(p.x, p.y - 14f), style = Stroke(2f))
            // Minion HP bar
            val hpFrac = (minion.hp / minion.maxHp).coerceIn(0.0, 1.0).toFloat()
            drawRect(Color(0xAA000000), Offset(p.x - 16f, p.y - 34f), Size(32f, 5f))
            drawRect(Color(0xFF4ADE80), Offset(p.x - 16f, p.y - 34f), Size(32f * hpFrac, 5f))
        }

        // 7. Monsters, Champions, Unique Elites, and Act Bosses
        snapshot.monsters.filter { it.alive }.forEach { m ->
            val p = toScreen(m.x, m.y)
            if (p.x < -140f || p.x > size.width + 140f || p.y < -140f || p.y > size.height + 140f) return@forEach
            val rad = 16f * m.archetype.scale
            drawCircle(Color(0x77000000), radius = rad * 0.95f, center = Offset(p.x, p.y + 4f))

            // Elite / Boss ground aura ring
            if (m.archetype.isBoss || m.isUniqueElite || m.isChampion) {
                val auraCol = when {
                    m.archetype.isBoss -> Color(0xCCDC2626)
                    m.isUniqueElite -> GothicColors.AccentGold
                    else -> Color(0xFF60A5FA)
                }
                drawOval(auraCol, topLeft = Offset(p.x - rad * 1.25f, p.y - rad * 0.5f), size = Size(rad * 2.5f, rad), style = Stroke(3f))
            }

            // Body with chill/poison status tint
            val bodyCol = when {
                m.chillTimer > 0.0 -> Color(0xFF38BDF8)
                m.poisonTimer > 0.0 -> Color(0xFF22C55E)
                else -> Color(m.archetype.bodyColorHex)
            }
            drawCircle(bodyCol, radius = rad, center = Offset(p.x, p.y - rad * 0.85f))
            drawCircle(Color(m.archetype.accentColorHex), radius = rad * 0.42f, center = Offset(p.x, p.y - rad * 1.15f))
            drawCircle(Color.Black, radius = rad, center = Offset(p.x, p.y - rad * 0.85f), style = Stroke(2.5f))

            // Curse icon halo
            if (m.curse != null) {
                drawCircle(Color(0xFFC084FC), radius = rad * 0.55f, center = Offset(p.x, p.y - rad * 2.1f), style = Stroke(3f))
            }

            // Monster HP Bar + Boss/Elite Nameplate
            val barW = if (m.archetype.isBoss) 96f else if (m.isUniqueElite) 64f else 42f
            val hpFrac = (m.hp / m.maxHp).coerceIn(0.0, 1.0).toFloat()
            val barY = p.y - rad * 2.0f - 10f
            drawRect(Color(0xCC000000), Offset(p.x - barW / 2f, barY), Size(barW, 7f))
            drawRect(GothicColors.LifeBright, Offset(p.x - barW / 2f, barY), Size(barW * hpFrac, 7f))

            if (m.archetype.isBoss || m.isUniqueElite || m.isChampion) {
                labelPaint.textSize = if (m.archetype.isBoss) 25f else 21f
                labelPaint.color = when {
                    m.archetype.isBoss -> GothicColors.RarityUnique.toArgb()
                    m.isUniqueElite -> GothicColors.RarityRare.toArgb()
                    else -> GothicColors.RarityMagic.toArgb()
                }
                drawContext.canvas.nativeCanvas.drawText(m.displayName, p.x, barY - 6f, labelPaint)
            }
        }

        // 8. Hero Sprite + Active Aura Ring + Weapon Swing Arc
        val heroPos = toScreen(snapshot.playerX, snapshot.playerY)
        if (snapshot.hero.activeAuraId != null) {
            drawOval(
                color = GothicColors.AccentGold.copy(alpha = 0.7f),
                topLeft = Offset(heroPos.x - 30f, heroPos.y - 12f),
                size = Size(60f, 24f),
                style = Stroke(3.5f)
            )
        }
        drawCircle(Color(0x88000000), radius = 17f, center = Offset(heroPos.x, heroPos.y + 4f))
        val heroCol = Color(snapshot.hero.heroClass.primaryColorHex)
        // Cloak & torso
        drawCircle(heroCol, radius = 16f, center = Offset(heroPos.x, heroPos.y - 16f))
        // Helmet / head
        drawCircle(Color(0xFFE5E7EB), radius = 9f, center = Offset(heroPos.x, heroPos.y - 31f))
        drawCircle(GothicColors.AccentGold, radius = 16f, center = Offset(heroPos.x, heroPos.y - 16f), style = Stroke(2.5f))

        // Direction indicator / weapon swing arc
        val fx = cos(snapshot.facingAngle).toFloat()
        val fy = sin(snapshot.facingAngle).toFloat()
        val isoDirX = (fx - fy) * 24f
        val isoDirY = (fx + fy) * 12f
        val weaponStroke = if (snapshot.swingAnimProgress > 0.0) 6f else 3f
        drawLine(
            color = if (snapshot.swingAnimProgress > 0.0) Color(0xFFFDE047) else Color(0xFFCBD5E1),
            start = Offset(heroPos.x, heroPos.y - 16f),
            end = Offset(heroPos.x + isoDirX, heroPos.y - 16f + isoDirY),
            strokeWidth = weaponStroke,
            cap = StrokeCap.Round
        )

        // 9. Projectiles
        snapshot.projectiles.forEach { proj ->
            val p = toScreen(proj.x, proj.y)
            val col = Color(proj.colorHex)
            drawCircle(col.copy(alpha = 0.35f), radius = if (proj.isSpiralHammer) 18f else 12f, center = Offset(p.x, p.y - 14f))
            drawCircle(col, radius = if (proj.isSpiralHammer) 10f else 7f, center = Offset(p.x, p.y - 14f))
        }

        // 10. Visual Effects (Slashes, Rings, Lightning Arcs, Explosions, Level-up Pillar)
        snapshot.effects.forEach { fxItem ->
            val progress = (fxItem.ageSec / fxItem.durationSec).coerceIn(0.0, 1.0).toFloat()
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
                    val rx = (fxItem.radius * TILE_WIDTH_PX * 0.45f * (0.4f + 0.6f * progress)).toFloat()
                    val ry = (fxItem.radius * TILE_HEIGHT_PX * 0.45f * (0.4f + 0.6f * progress)).toFloat()
                    drawOval(col.copy(alpha = alpha * 0.3f), Offset(p1.x - rx, p1.y - ry), Size(rx * 2f, ry * 2f))
                    drawOval(col, Offset(p1.x - rx, p1.y - ry), Size(rx * 2f, ry * 2f), style = Stroke(4f))
                }
                "level_up" -> {
                    drawRect(
                        brush = Brush.verticalGradient(listOf(Color.Transparent, Color(0xCCFACC15).copy(alpha = alpha), Color.Transparent)),
                        topLeft = Offset(p1.x - 28f, p1.y - 220f),
                        size = Size(56f, 230f)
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
            val progress = (ft.ageSec / ft.durationSec).coerceIn(0.0, 1.0).toFloat()
            val p = toScreen(ft.x, ft.y)
            dmgPaint.color = Color(ft.colorHex).copy(alpha = 1f - progress * 0.8f).toArgb()
            drawContext.canvas.nativeCanvas.drawText(ft.text, p.x, p.y - 34f - progress * 44f, dmgPaint)
        }

        // 12. Gothic Light-Radius Torch Vignette (atmospheric Diablo II darkness at screen edges)
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(Color.Transparent, Color(0x28000000), Color(0xBB070609)),
                center = Offset(centerX, centerY),
                radius = maxOf(size.width, size.height) * 0.62f
            )
        )

        // 13. Classic Diablo II Transparent Automap Overlay (Top-Right)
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
    // Left face
    val leftFace = Path().apply {
        moveTo(center.x - hw, center.y)
        lineTo(center.x, center.y + hh)
        lineTo(center.x, center.y + hh - wallH)
        lineTo(center.x - hw, center.y - wallH)
        close()
    }
    drawPath(leftFace, color = sideCol)
    // Right face (slightly darker for 2.5D shading)
    val rightFace = Path().apply {
        moveTo(center.x + hw, center.y)
        lineTo(center.x, center.y + hh)
        lineTo(center.x, center.y + hh - wallH)
        lineTo(center.x + hw, center.y - wallH)
        close()
    }
    drawPath(rightFace, color = sideCol.copy(red = sideCol.red * 0.78f, green = sideCol.green * 0.78f, blue = sideCol.blue * 0.78f))
    // Top roof diamond
    drawIsoDiamond(Offset(center.x, center.y - wallH), w, h, topCol, Color(0x44000000))
}

private fun DrawScope.drawAutomapOverlay(snapshot: WorldSnapshot) {
    val mapW = 148f
    val mapH = 148f
    val padRight = 14f
    val padTop = 74f
    val ox = size.width - mapW - padRight
    val oy = padTop
    val cellW = mapW / snapshot.dungeon.width
    val cellH = mapH / snapshot.dungeon.height

    drawRect(Color(0x880B090C), topLeft = Offset(ox, oy), size = Size(mapW, mapH))
    drawRect(GothicColors.BorderGold.copy(alpha = 0.7f), topLeft = Offset(ox, oy), size = Size(mapW, mapH), style = Stroke(1.5f))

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
    // Props on automap (Waypoints = cyan, Portals = gold)
    snapshot.props.forEach { prop ->
        val col = when (prop.kind) {
            PropKind.WAYPOINT, PropKind.TOWN_PORTAL -> GothicColors.PortalBlue
            PropKind.NEXT_PORTAL, PropKind.COW_PORTAL -> GothicColors.AccentGold
            else -> return@forEach
        }
        drawCircle(col, radius = 3.5f, center = Offset(ox + prop.x.toFloat() * cellW, oy + prop.y.toFloat() * cellH))
    }
    // Nearby enemies on automap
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
    // Hero marker (bright white/gold cross)
    drawCircle(Color.White, radius = 3.5f, center = Offset(ox + snapshot.playerX.toFloat() * cellW, oy + snapshot.playerY.toFloat() * cellH))
}
