package com.denberg28.buildmaker.ui.components

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.denberg28.buildmaker.domain.ActiveMinion
import com.denberg28.buildmaker.domain.ActiveMonster
import com.denberg28.buildmaker.model.HeroClass
import com.denberg28.buildmaker.model.ItemCategory
import com.denberg28.buildmaker.ui.theme.GothicColors
import kotlin.math.abs
import kotlin.math.sin

// Art — Unified-scale articulated dark-fantasy vector renderer for heroes, minions, monsters, Act Bosses & Campfire
// Pass the SAME worldScale to hero, minions, and monsters so humans, undead, and towering Act Bosses stay in true proportion!
object CharacterArtRenderer {

    fun DrawScope.drawDetailedHero(
        feet: Offset,
        heroClass: HeroClass,
        facingRight: Boolean,
        walkPhase: Double,
        swingProgress: Double,
        hasShield: Boolean,
        weaponCategory: ItemCategory?,
        hasActiveAura: Boolean,
        worldTime: Double,
        scale: Float = 1.0f
    ) {
        val dir = if (facingRight) 1f else -1f
        val stride = (sin(walkPhase) * 5f * scale).toFloat()
        val bob = (abs(sin(walkPhase)) * 2.2f * scale).toFloat()
        val cloakFlutter = (sin(worldTime * 4.5 + walkPhase) * 3.2f * scale).toFloat()

        // Active Paladin / Buff Aura sigil ring under feet
        if (hasActiveAura) {
            val pulse = (0.86f + 0.14f * sin(worldTime * 6.0).toFloat())
            drawOval(
                color = GothicColors.AccentGold.copy(alpha = 0.24f),
                topLeft = Offset(feet.x - 28f * scale * pulse, feet.y - 11f * scale * pulse),
                size = Size(56f * scale * pulse, 22f * scale * pulse)
            )
            drawOval(
                color = GothicColors.AccentGold.copy(alpha = 0.85f),
                topLeft = Offset(feet.x - 26f * scale * pulse, feet.y - 10f * scale * pulse),
                size = Size(52f * scale * pulse, 20f * scale * pulse),
                style = Stroke(2.2f * scale)
            )
        }

        // Contact shadow
        drawOval(
            color = Color(0x88000000),
            topLeft = Offset(feet.x - 16f * scale, feet.y - 6f * scale),
            size = Size(32f * scale, 12f * scale)
        )

        // Flowing Cloak / Cape behind torso
        val cloakColor = when (heroClass) {
            HeroClass.AMAZON -> Color(0xFF7C2D12)
            HeroClass.NECROMANCER -> Color(0xFF14261D)
            HeroClass.BARBARIAN -> Color(0xFF4B2E1E)
            HeroClass.SORCERESS -> Color(0xFF1E3A8A)
            HeroClass.PALADIN -> Color(0xFF991B1B)
        }
        val cloakPath = Path().apply {
            moveTo(feet.x - 5f * dir * scale, feet.y - 31f * scale - bob)
            lineTo(feet.x - (16f * dir + cloakFlutter * 0.5f) * scale, feet.y - 6f * scale)
            lineTo(feet.x - 2f * dir * scale, feet.y - 4f * scale)
            lineTo(feet.x + 5f * dir * scale, feet.y - 25f * scale - bob)
            close()
        }
        drawPath(cloakPath, color = cloakColor)
        drawPath(cloakPath, color = Color(0x55000000), style = Stroke(1.3f * scale))

        // Articulated Legs / Boots
        val legColor = when (heroClass) {
            HeroClass.PALADIN -> Color(0xFFCBD5E1)
            HeroClass.NECROMANCER -> Color(0xFF334155)
            HeroClass.SORCERESS -> Color(0xFF1D4ED8)
            else -> Color(0xFF574434)
        }
        drawLine(
            color = legColor,
            start = Offset(feet.x - 3.8f * scale, feet.y - 15f * scale - bob),
            end = Offset(feet.x - 4.5f * scale - stride * 0.7f, feet.y - 2f * scale),
            strokeWidth = 5f * scale,
            cap = StrokeCap.Round
        )
        drawLine(
            color = legColor,
            start = Offset(feet.x + 3.8f * scale, feet.y - 15f * scale - bob),
            end = Offset(feet.x + 4.5f * scale + stride * 0.7f, feet.y - 2f * scale),
            strokeWidth = 5f * scale,
            cap = StrokeCap.Round
        )

        // Armored Torso / Tunic
        val torsoTop = feet.y - 34f * scale - bob
        val armorPrimary = when (heroClass) {
            HeroClass.AMAZON -> Color(0xFFB45309)
            HeroClass.NECROMANCER -> Color(0xFFD6D3D1)
            HeroClass.BARBARIAN -> Color(0xFFC28E6B)
            HeroClass.SORCERESS -> Color(0xFF1D4ED8)
            HeroClass.PALADIN -> Color(0xFFE2E8F0)
        }
        val armorTrim = when (heroClass) {
            HeroClass.AMAZON -> GothicColors.AccentGold
            HeroClass.NECROMANCER -> Color(0xFF10B981)
            HeroClass.BARBARIAN -> Color(0xFF991B1B)
            HeroClass.SORCERESS -> GothicColors.AccentGold
            HeroClass.PALADIN -> GothicColors.AccentGold
        }

        val torsoW = if (heroClass == HeroClass.BARBARIAN) 20f * scale else 16.5f * scale
        drawRoundRect(
            color = armorPrimary,
            topLeft = Offset(feet.x - torsoW / 2f, torsoTop),
            size = Size(torsoW, 19.5f * scale),
            cornerRadius = CornerRadius(4.5f * scale, 4.5f * scale)
        )
        drawRoundRect(
            color = armorTrim,
            topLeft = Offset(feet.x - torsoW / 2f, torsoTop),
            size = Size(torsoW, 19.5f * scale),
            cornerRadius = CornerRadius(4.5f * scale, 4.5f * scale),
            style = Stroke(1.6f * scale)
        )

        when (heroClass) {
            HeroClass.NECROMANCER -> {
                for (i in 0..2) {
                    val ry = torsoTop + (5.5f + i * 4.2f) * scale
                    drawLine(Color(0xFF1F2937), Offset(feet.x - 5.5f * scale, ry), Offset(feet.x + 5.5f * scale, ry), 1.5f * scale)
                }
            }
            HeroClass.BARBARIAN -> {
                drawLine(Color(0xFF991B1B), Offset(feet.x - 8f * scale, torsoTop + 2f * scale), Offset(feet.x + 8f * scale, torsoTop + 17f * scale), 3f * scale)
            }
            HeroClass.PALADIN -> {
                drawLine(GothicColors.AccentGold, Offset(feet.x, torsoTop + 3.5f * scale), Offset(feet.x, torsoTop + 16f * scale), 2.2f * scale)
                drawLine(GothicColors.AccentGold, Offset(feet.x - 4.5f * scale, torsoTop + 8.5f * scale), Offset(feet.x + 4.5f * scale, torsoTop + 8.5f * scale), 2.2f * scale)
            }
            else -> {
                drawRect(armorTrim, Offset(feet.x - torsoW / 2f, torsoTop + 14f * scale), Size(torsoW, 3.2f * scale))
            }
        }

        // Shoulder Pauldrons
        val pauldronCol = if (heroClass == HeroClass.BARBARIAN) Color(0xFF6B4F3B) else armorTrim
        drawCircle(pauldronCol, radius = 4.6f * scale, center = Offset(feet.x - torsoW / 2f, torsoTop + 3f * scale))
        drawCircle(pauldronCol, radius = 4.6f * scale, center = Offset(feet.x + torsoW / 2f, torsoTop + 3f * scale))

        // Head & Signature Class Headgear
        val headCenter = Offset(feet.x, torsoTop - 7.5f * scale)
        val skinColor = when (heroClass) {
            HeroClass.NECROMANCER -> Color(0xFFD1D5DB)
            HeroClass.PALADIN -> Color(0xFF8D5524)
            else -> Color(0xFFE0AC69)
        }
        drawCircle(skinColor, radius = 7.2f * scale, center = headCenter)
        drawCircle(Color(0x88000000), radius = 7.2f * scale, center = headCenter, style = Stroke(1.3f * scale))

        when (heroClass) {
            HeroClass.AMAZON -> {
                val hair = Path().apply {
                    moveTo(headCenter.x - 3f * dir * scale, headCenter.y - 4.5f * scale)
                    lineTo(headCenter.x - 13f * dir * scale, headCenter.y + 4.5f * scale + cloakFlutter * 0.4f)
                    lineTo(headCenter.x - 6f * dir * scale, headCenter.y + 6.5f * scale)
                    close()
                }
                drawPath(hair, Color(0xFFFACC15))
                drawLine(GothicColors.AccentGold, Offset(headCenter.x - 7.5f * scale, headCenter.y - 3.8f * scale), Offset(headCenter.x + 7.5f * scale, headCenter.y - 3.8f * scale), 2.2f * scale)
            }
            HeroClass.NECROMANCER -> {
                val hood = Path().apply {
                    moveTo(headCenter.x - 8.2f * scale, headCenter.y + 2f * scale)
                    lineTo(headCenter.x, headCenter.y - 10.5f * scale)
                    lineTo(headCenter.x + 8.2f * scale, headCenter.y + 2f * scale)
                    close()
                }
                drawPath(hood, Color(0xFF1A2E25))
                drawCircle(Color(0xFF34D399), 1.6f * scale, Offset(headCenter.x + 2.2f * dir * scale, headCenter.y - 1f * scale))
            }
            HeroClass.BARBARIAN -> {
                drawArc(Color(0xFF64748B), 180f, 180f, true, Offset(headCenter.x - 7.5f * scale, headCenter.y - 8.5f * scale), Size(15f * scale, 12f * scale))
                drawLine(Color(0xFFE5E7EB), Offset(headCenter.x - 6.5f * scale, headCenter.y - 4.5f * scale), Offset(headCenter.x - 12f * scale, headCenter.y - 13f * scale), 2.6f * scale, StrokeCap.Round)
                drawLine(Color(0xFFE5E7EB), Offset(headCenter.x + 6.5f * scale, headCenter.y - 4.5f * scale), Offset(headCenter.x + 12f * scale, headCenter.y - 13f * scale), 2.6f * scale, StrokeCap.Round)
            }
            HeroClass.SORCERESS -> {
                drawArc(Color(0xFF1F1622), 160f, 220f, true, Offset(headCenter.x - 8f * scale, headCenter.y - 8.5f * scale), Size(16f * scale, 13f * scale))
                drawOval(GothicColors.PortalBlue, Offset(headCenter.x - 8.5f * scale, headCenter.y - 12f * scale), Size(17f * scale, 4.5f * scale), style = Stroke(1.6f * scale))
            }
            HeroClass.PALADIN -> {
                drawArc(Color(0xFFE2E8F0), 170f, 200f, true, Offset(headCenter.x - 8f * scale, headCenter.y - 8.5f * scale), Size(16f * scale, 14f * scale))
                drawLine(GothicColors.AccentGold, Offset(headCenter.x, headCenter.y - 12f * scale), Offset(headCenter.x, headCenter.y - 1f * scale), 2.4f * scale)
            }
        }

        // Off-hand Shield
        if (hasShield) {
            val shieldCenter = Offset(feet.x - 10f * dir * scale, torsoTop + 10f * scale)
            val shieldPath = Path().apply {
                moveTo(shieldCenter.x, shieldCenter.y - 8f * scale)
                lineTo(shieldCenter.x + 6.5f * scale, shieldCenter.y - 4.5f * scale)
                lineTo(shieldCenter.x + 4.5f * scale, shieldCenter.y + 7.5f * scale)
                lineTo(shieldCenter.x, shieldCenter.y + 11f * scale)
                lineTo(shieldCenter.x - 4.5f * scale, shieldCenter.y + 7.5f * scale)
                lineTo(shieldCenter.x - 6.5f * scale, shieldCenter.y - 4.5f * scale)
                close()
            }
            drawPath(shieldPath, if (heroClass == HeroClass.PALADIN) Color(0xFF1E3A8A) else Color(0xFF52525B))
            drawPath(shieldPath, GothicColors.AccentGold, style = Stroke(1.8f * scale))
            drawLine(GothicColors.AccentGold, Offset(shieldCenter.x, shieldCenter.y - 5.5f * scale), Offset(shieldCenter.x, shieldCenter.y + 7.5f * scale), 1.6f * scale)
        }

        // Main-hand Weapon
        val hand = Offset(feet.x + 10f * dir * scale, torsoTop + 10f * scale)
        val swingAngleOffset = (-swingProgress * 1.4).toFloat() * dir
        when (weaponCategory) {
            ItemCategory.WEAPON_BOW -> {
                drawArc(
                    color = Color(0xFFD97706),
                    startAngle = if (facingRight) -65f else 115f,
                    sweepAngle = 130f,
                    useCenter = false,
                    topLeft = Offset(hand.x - 7.5f * scale, hand.y - 15f * scale),
                    size = Size(15f * scale, 30f * scale),
                    style = Stroke(2.8f * scale)
                )
            }
            ItemCategory.WEAPON_STAFF, ItemCategory.WEAPON_WAND -> {
                val tip = Offset(hand.x + (13f * dir + swingAngleOffset * 8f) * scale, hand.y - 20f * scale)
                drawLine(Color(0xFF78350F), Offset(hand.x, hand.y + 9f * scale), tip, 2.8f * scale, StrokeCap.Round)
                val orbColor = if (heroClass == HeroClass.NECROMANCER) Color(0xFF34D399) else Color(0xFF60A5FA)
                drawCircle(orbColor.copy(alpha = 0.4f), 7f * scale, tip)
                drawCircle(orbColor, 3.8f * scale, tip)
            }
            ItemCategory.WEAPON_AXE -> {
                val tip = Offset(hand.x + (16f * dir + swingAngleOffset * 13f) * scale, hand.y - (13f - swingProgress.toFloat() * 18f) * scale)
                drawLine(Color(0xFF78350F), hand, tip, 2.8f * scale, StrokeCap.Round)
                drawCircle(Color(0xFFE2E8F0), 6f * scale, tip)
                drawCircle(GothicColors.AccentGold, 6f * scale, tip, style = Stroke(1.4f * scale))
            }
            ItemCategory.WEAPON_JAVELIN, ItemCategory.WEAPON_POLEARM -> {
                val tip = Offset(hand.x + 20f * dir * scale, hand.y - (17f - swingProgress.toFloat() * 13f) * scale)
                drawLine(Color(0xFF92400E), Offset(hand.x - 7f * dir * scale, hand.y + 7f * scale), tip, 2.5f * scale, StrokeCap.Round)
                drawCircle(Color(0xFFFDE047), 3.3f * scale, tip)
            }
            else -> {
                val tip = Offset(hand.x + (17f * dir + swingAngleOffset * 11f) * scale, hand.y - (16f - swingProgress.toFloat() * 20f) * scale)
                drawLine(Color(0xFFF1F5F9), hand, tip, 3.3f * scale, StrokeCap.Round)
                drawLine(GothicColors.AccentGold, Offset(hand.x - 3.8f * scale, hand.y), Offset(hand.x + 3.8f * scale, hand.y), 2.8f * scale)
            }
        }
    }

    // Minions & Mercenaries scaled identically with worldScale so they stand eye-to-eye with the hero!
    fun DrawScope.drawDetailedMinion(
        feet: Offset,
        minion: ActiveMinion,
        worldTime: Double,
        scale: Float = 1.0f
    ) {
        drawOval(Color(0x66000000), Offset(feet.x - 14f * scale, feet.y - 5f * scale), Size(28f * scale, 11f * scale))
        when (minion.kind) {
            "skeleton" -> {
                val s = scale * 0.94f
                drawLine(Color(0xFFE5E7EB), Offset(feet.x, feet.y - 26f * s), Offset(feet.x, feet.y - 4f * s), 3.6f * s)
                for (i in 0..2) {
                    val y = feet.y - (22f - i * 4.2f) * s
                    drawLine(Color(0xFFD6D3D1), Offset(feet.x - 6.8f * s, y), Offset(feet.x + 6.8f * s, y), 2f * s)
                }
                drawCircle(Color(0xFFF5F5F4), 6.5f * s, Offset(feet.x, feet.y - 31f * s))
                drawCircle(Color(0xFF10B981), 1.6f * s, Offset(feet.x + 2f * s, feet.y - 31f * s))
                drawLine(Color(0xFFCBD5E1), Offset(feet.x + 7f * s, feet.y - 16f * s), Offset(feet.x + 17f * s, feet.y - 28f * s), 2.8f * s, StrokeCap.Round)
            }
            "golem" -> {
                val s = scale * 1.15f
                drawRoundRect(Color(0xFF92400E), Offset(feet.x - 13f * s, feet.y - 32f * s), Size(26f * s, 26f * s), CornerRadius(6f * s, 6f * s))
                drawCircle(Color(0xFFB45309), 8.5f * s, Offset(feet.x, feet.y - 37f * s))
                drawCircle(Color(0xFFFACC15), 2.8f * s, Offset(feet.x, feet.y - 21f * s))
                drawRoundRect(Color(0xFF451A03), Offset(feet.x - 13f * s, feet.y - 32f * s), Size(26f * s, 26f * s), CornerRadius(6f * s, 6f * s), style = Stroke(2f * s))
            }
            "valkyrie" -> {
                val s = scale * 1.02f
                drawRoundRect(Color(0xFFEAB308), Offset(feet.x - 8.5f * s, feet.y - 31f * s), Size(17f * s, 21f * s), CornerRadius(4f * s, 4f * s))
                drawCircle(Color(0xFFFEF08A), 7f * s, Offset(feet.x, feet.y - 37f * s))
                drawLine(Color.White, Offset(feet.x - 12f * s, feet.y - 41f * s), Offset(feet.x - 4f * s, feet.y - 37f * s), 2.8f * s)
                drawLine(Color.White, Offset(feet.x + 12f * s, feet.y - 41f * s), Offset(feet.x + 4f * s, feet.y - 37f * s), 2.8f * s)
                drawLine(Color(0xFFFDE047), Offset(feet.x + 9f * s, feet.y - 12f * s), Offset(feet.x + 17f * s, feet.y - 40f * s), 2.8f * s)
            }
            else -> {
                val s = scale * 1.02f
                val pulse = 0.9f + 0.1f * sin(worldTime * 5.0).toFloat()
                drawOval(Color(0x5538BDF8), Offset(feet.x - 21f * s * pulse, feet.y - 8.5f * s * pulse), Size(42f * s * pulse, 17f * s * pulse), style = Stroke(2f * s))
                drawRoundRect(Color(0xFF1D4ED8), Offset(feet.x - 8.5f * s, feet.y - 31f * s), Size(17f * s, 21f * s), CornerRadius(4.5f * s, 4.5f * s))
                drawCircle(Color(0xFFE2E8F0), 7f * s, Offset(feet.x, feet.y - 38f * s))
                drawLine(Color(0xFFCBD5E1), Offset(feet.x + 8.5f * s, feet.y - 7f * s), Offset(feet.x + 16f * s, feet.y - 42f * s), 3f * s)
            }
        }
    }

    // Monsters & Towering Act Bosses scaled proportionally to worldScale!
    fun DrawScope.drawDetailedMonster(
        feet: Offset,
        m: ActiveMonster,
        worldTime: Double,
        worldScale: Float = 1.0f
    ) {
        val archetypeScale = when (m.archetype.id) {
            "fallen", "fetish" -> 0.86f
            "venom_lord", "death_mauler", "hell_bovine" -> 1.15f
            else -> m.archetype.scale
        }
        val sc = archetypeScale * worldScale
        val wobble = (sin(worldTime * 5.5 + m.x) * 2.2f * sc).toFloat()
        val bodyTint = when {
            m.chillTimer > 0.0 -> Color(0xFF38BDF8)
            m.poisonTimer > 0.0 -> Color(0xFF22C55E)
            else -> Color(m.archetype.bodyColorHex)
        }
        val accentTint = Color(m.archetype.accentColorHex)

        // Ground shadow
        drawOval(Color(0x80000000), Offset(feet.x - 16f * sc, feet.y - 6f * sc), Size(32f * sc, 12f * sc))

        // Elite / Champion / Boss ground aura
        if (m.archetype.isBoss || m.isUniqueElite || m.isChampion) {
            val auraCol = when {
                m.archetype.isBoss -> Color(0xDDDC2626)
                m.isUniqueElite -> GothicColors.AccentGold
                else -> Color(0xFF60A5FA)
            }
            drawOval(auraCol, Offset(feet.x - 24f * sc, feet.y - 9.5f * sc), Size(48f * sc, 19f * sc), style = Stroke(2.6f * worldScale))
        }

        when (m.archetype.id) {
            "diablo" -> {
                val body = Path().apply {
                    moveTo(feet.x - 19f * sc, feet.y - 5f * sc)
                    lineTo(feet.x - 24f * sc, feet.y - 33f * sc)
                    lineTo(feet.x, feet.y - 44f * sc)
                    lineTo(feet.x + 24f * sc, feet.y - 33f * sc)
                    lineTo(feet.x + 19f * sc, feet.y - 5f * sc)
                    close()
                }
                drawPath(body, bodyTint)
                drawPath(body, Color.Black, style = Stroke(2.2f * worldScale))
                drawLine(Color(0xFF18181B), Offset(feet.x - 11f * sc, feet.y - 42f * sc), Offset(feet.x - 26f * sc, feet.y - 61f * sc), 4.5f * worldScale, StrokeCap.Round)
                drawLine(Color(0xFF18181B), Offset(feet.x + 11f * sc, feet.y - 42f * sc), Offset(feet.x + 26f * sc, feet.y - 61f * sc), 4.5f * worldScale, StrokeCap.Round)
                drawCircle(Color(0xFF991B1B), 13f * sc, Offset(feet.x, feet.y - 42f * sc))
                drawCircle(Color(0xFFFDE047), 3f * sc, Offset(feet.x - 4.5f * sc, feet.y - 43f * sc))
                drawCircle(Color(0xFFFDE047), 3f * sc, Offset(feet.x + 4.5f * sc, feet.y - 43f * sc))
            }
            "andariel" -> {
                for (side in listOf(-1f, 1f)) {
                    drawLine(Color(0xFF14532D), Offset(feet.x, feet.y - 29f * sc), Offset(feet.x + side * 28f * sc, feet.y - 52f * sc + wobble), 4f * worldScale, StrokeCap.Round)
                    drawLine(Color(0xFF4ADE80), Offset(feet.x, feet.y - 23f * sc), Offset(feet.x + side * 24f * sc, feet.y - 36f * sc - wobble), 3.2f * worldScale, StrokeCap.Round)
                }
                drawRoundRect(bodyTint, Offset(feet.x - 10.5f * sc, feet.y - 36f * sc), Size(21f * sc, 28f * sc), CornerRadius(7f * sc, 7f * sc))
                drawCircle(accentTint, 9.5f * sc, Offset(feet.x, feet.y - 44f * sc))
                drawCircle(Color(0xFFEF4444), 2.4f * sc, Offset(feet.x - 3f * sc, feet.y - 44f * sc))
                drawCircle(Color(0xFFEF4444), 2.4f * sc, Offset(feet.x + 3f * sc, feet.y - 44f * sc))
            }
            "mephisto" -> {
                val floatY = sin(worldTime * 3.5).toFloat() * 4.5f * worldScale
                val mist = Path().apply {
                    moveTo(feet.x, feet.y - 4f * sc)
                    lineTo(feet.x - 15f * sc, feet.y - 33f * sc + floatY)
                    lineTo(feet.x + 15f * sc, feet.y - 33f * sc + floatY)
                    close()
                }
                drawPath(mist, Color(0x990E7490))
                drawCircle(Color(0xFFE0F2FE), 12f * sc, Offset(feet.x, feet.y - 42f * sc + floatY))
                drawCircle(Color(0xFF38BDF8), 3.2f * sc, Offset(feet.x - 4f * sc, feet.y - 42f * sc + floatY))
                drawCircle(Color(0xFF38BDF8), 3.2f * sc, Offset(feet.x + 4f * sc, feet.y - 42f * sc + floatY))
            }
            "duriel", "baal" -> {
                for (i in -2..2) {
                    if (i == 0) continue
                    drawLine(accentTint, Offset(feet.x, feet.y - 23f * sc), Offset(feet.x + i * 13f * sc, feet.y - 7f * sc + wobble), 3.6f * worldScale, StrokeCap.Round)
                }
                drawOval(bodyTint, Offset(feet.x - 17f * sc, feet.y - 40f * sc), Size(34f * sc, 30f * sc))
                drawCircle(accentTint, 10.5f * sc, Offset(feet.x, feet.y - 46f * sc))
                drawCircle(Color(0xFFFACC15), 2.6f * sc, Offset(feet.x - 3.8f * sc, feet.y - 47f * sc))
                drawCircle(Color(0xFFFACC15), 2.6f * sc, Offset(feet.x + 3.8f * sc, feet.y - 47f * sc))
            }
            "hell_bovine", "cow_king" -> {
                drawRoundRect(Color(0xFFF5F5F4), Offset(feet.x - 10f * sc, feet.y - 33f * sc), Size(20f * sc, 25f * sc), CornerRadius(5f * sc, 5f * sc))
                drawCircle(Color(0xFF1C1917), 4.5f * sc, Offset(feet.x - 3.8f * sc, feet.y - 23f * sc))
                drawCircle(Color(0xFF1C1917), 3.8f * sc, Offset(feet.x + 4.5f * sc, feet.y - 15f * sc))
                drawCircle(Color(0xFFF5F5F4), 8.5f * sc, Offset(feet.x, feet.y - 40f * sc))
                drawLine(Color(0xFF78716C), Offset(feet.x - 6.5f * sc, feet.y - 45f * sc), Offset(feet.x - 13f * sc, feet.y - 52f * sc), 2.8f * worldScale)
                drawLine(Color(0xFF78716C), Offset(feet.x + 6.5f * sc, feet.y - 45f * sc), Offset(feet.x + 13f * sc, feet.y - 52f * sc), 2.8f * worldScale)
                drawLine(Color(0xFF92400E), Offset(feet.x + 11f * sc, feet.y - 4f * sc), Offset(feet.x + 19f * sc, feet.y - 48f * sc), 3.2f * worldScale)
                drawRect(Color(0xFFCBD5E1), Offset(feet.x + 14f * sc, feet.y - 50f * sc), Size(10f * sc, 9f * sc))
                if (m.archetype.id == "cow_king") {
                    drawRect(GothicColors.AccentGold, Offset(feet.x - 6.5f * sc, feet.y - 53f * sc), Size(13f * sc, 5.5f * sc))
                }
            }
            else -> {
                // Articulated legs + torso + head + weapon so monsters match human hero stature!
                drawLine(Color(0xFF27272A), Offset(feet.x - 4f * sc, feet.y - 13f * sc), Offset(feet.x - 4.5f * sc, feet.y - 2f * sc), 4.5f * sc, StrokeCap.Round)
                drawLine(Color(0xFF27272A), Offset(feet.x + 4f * sc, feet.y - 13f * sc), Offset(feet.x + 4.5f * sc, feet.y - 2f * sc), 4.5f * sc, StrokeCap.Round)
                drawRoundRect(
                    color = bodyTint,
                    topLeft = Offset(feet.x - 9.5f * sc, feet.y - 31f * sc + wobble * 0.4f),
                    size = Size(19f * sc, 20f * sc),
                    cornerRadius = CornerRadius(5f * sc, 5f * sc)
                )
                drawRoundRect(
                    color = Color.Black,
                    topLeft = Offset(feet.x - 9.5f * sc, feet.y - 31f * sc + wobble * 0.4f),
                    size = Size(19f * sc, 20f * sc),
                    cornerRadius = CornerRadius(5f * sc, 5f * sc),
                    style = Stroke(1.6f * worldScale)
                )
                drawCircle(accentTint, 7.2f * sc, Offset(feet.x, feet.y - 37.5f * sc + wobble * 0.4f))
                drawCircle(Color.Black, 7.2f * sc, Offset(feet.x, feet.y - 37.5f * sc + wobble * 0.4f), style = Stroke(1.4f * worldScale))
                drawCircle(Color(0xFFFDE047), 1.8f * sc, Offset(feet.x - 2.4f * sc, feet.y - 38f * sc + wobble * 0.4f))
                drawCircle(Color(0xFFFDE047), 1.8f * sc, Offset(feet.x + 2.4f * sc, feet.y - 38f * sc + wobble * 0.4f))
                if (m.archetype.isRanged) {
                    drawArc(Color(0xFFD97706), -60f, 120f, false, Offset(feet.x + 6f * sc, feet.y - 34f * sc), Size(10f * sc, 22f * sc), style = Stroke(2.4f * worldScale))
                } else {
                    drawLine(Color(0xFFCBD5E1), Offset(feet.x + 9.5f * sc, feet.y - 20f * sc), Offset(feet.x + 18f * sc, feet.y - 32f * sc), 2.8f * worldScale, StrokeCap.Round)
                }
            }
        }
    }

    // Grand Hero-Scale Campfire Showcase for Landscape Title & Character Creation Screens
    fun DrawScope.drawCampfireHeroScene(
        heroClass: HeroClass,
        timeSec: Double
    ) {
        if (size.width <= 1f || size.height <= 1f) return
        val cx = size.width * 0.5f
        val groundY = size.height * 0.76f
        val flicker = 0.88f + 0.12f * sin(timeSec * 9.0).toFloat()

        // Warm sanctuary dusk sky & campfire light pool
        val fireCenter = Offset(cx + size.width * 0.18f, groundY + size.height * 0.02f)
        val glowRadius = (size.minDimension * 0.92f * flicker).coerceAtLeast(10f)
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x88F97316), Color(0x447C2D12), Color(0xFF0D090E)),
                center = fireCenter,
                radius = glowRadius
            )
        )

        // Gothic Ruined Archway Silhouette in Background (adds depth to Campfire scene!)
        val archColor = Color(0xFF19131B)
        drawRect(archColor, Offset(size.width * 0.08f, size.height * 0.20f), Size(size.width * 0.07f, groundY - size.height * 0.20f))
        drawRect(archColor, Offset(size.width * 0.85f, size.height * 0.24f), Size(size.width * 0.07f, groundY - size.height * 0.24f))
        drawArc(archColor, 180f, 180f, false, Offset(size.width * 0.10f, size.height * 0.12f), Size(size.width * 0.80f, size.height * 0.36f), style = Stroke(size.width * 0.03f))

        // Stone campfire circle
        drawOval(Color(0xFF211C19), Offset(cx - size.width * 0.42f, groundY - size.height * 0.05f), Size(size.width * 0.84f, size.height * 0.16f))
        drawOval(GothicColors.BorderGold.copy(alpha = 0.38f), Offset(cx - size.width * 0.42f, groundY - size.height * 0.05f), Size(size.width * 0.84f, size.height * 0.16f), style = Stroke(2f))

        // Larger Roaring Campfire Logs & Flames
        val fireScale = (size.minDimension / 240f).coerceIn(1.0f, 2.8f)
        drawLine(Color(0xFF5C3A21), Offset(fireCenter.x - 26f * fireScale, fireCenter.y + 5f * fireScale), Offset(fireCenter.x + 26f * fireScale, fireCenter.y - 6f * fireScale), 7.5f * fireScale, StrokeCap.Round)
        drawLine(Color(0xFF452815), Offset(fireCenter.x - 24f * fireScale, fireCenter.y - 6f * fireScale), Offset(fireCenter.x + 24f * fireScale, fireCenter.y + 6f * fireScale), 7.5f * fireScale, StrokeCap.Round)

        val flamePath = Path().apply {
            moveTo(fireCenter.x - 18f * fireScale, fireCenter.y)
            lineTo(fireCenter.x - 7f * fireScale, fireCenter.y - 38f * fireScale * flicker)
            lineTo(fireCenter.x + 2f * fireScale, fireCenter.y - 24f * fireScale)
            lineTo(fireCenter.x + 11f * fireScale, fireCenter.y - 46f * fireScale * flicker)
            lineTo(fireCenter.x + 18f * fireScale, fireCenter.y)
            close()
        }
        drawPath(flamePath, Color(0xFFF97316))
        drawCircle(Color(0xFFFDE047), 11f * fireScale * flicker, Offset(fireCenter.x, fireCenter.y - 13f * fireScale))

        // Rising embers
        for (i in 0..9) {
            val phase = ((timeSec * 0.58 + i * 0.14) % 1.0).toFloat()
            val ex = fireCenter.x + sin(timeSec * 2.5 + i * 1.4).toFloat() * 24f * fireScale
            val ey = fireCenter.y - 16f * fireScale - phase * (size.height * 0.55f)
            drawCircle(Color(0xFFFBBF24).copy(alpha = (1f - phase) * 0.9f), 2.4f * fireScale * (1f - phase * 0.4f), Offset(ex, ey))
        }

        // Heroic-scale character standing proudly beside the campfire (sized to fill ~45% of scene height!)
        val weapon = when (heroClass) {
            HeroClass.AMAZON -> ItemCategory.WEAPON_JAVELIN
            HeroClass.NECROMANCER -> ItemCategory.WEAPON_WAND
            HeroClass.BARBARIAN -> ItemCategory.WEAPON_AXE
            HeroClass.SORCERESS -> ItemCategory.WEAPON_STAFF
            HeroClass.PALADIN -> ItemCategory.WEAPON_SCEPTER
        }
        val showShield = heroClass == HeroClass.PALADIN || heroClass == HeroClass.AMAZON
        val previewScale = (size.minDimension / 115f).coerceIn(1.6f, 4.4f)
        drawDetailedHero(
            feet = Offset(cx - size.width * 0.15f, groundY + size.height * 0.03f),
            heroClass = heroClass,
            facingRight = true,
            walkPhase = sin(timeSec * 1.8) * 0.12,
            swingProgress = 0.0,
            hasShield = showShield,
            weaponCategory = weapon,
            hasActiveAura = heroClass == HeroClass.PALADIN,
            worldTime = timeSec,
            scale = previewScale
        )
    }
}
