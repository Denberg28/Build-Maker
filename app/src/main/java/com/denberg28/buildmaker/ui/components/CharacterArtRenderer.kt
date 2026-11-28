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
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// Art — Articulated dark-fantasy vector renderer for all 5 hero classes, minions, monsters, and Act Bosses
// Scale = 1.0f for isometric arena sprites; scale = 2.2f..2.6f for the Campfire Hero Selection showcase.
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
        val bob = (kotlin.math.abs(sin(walkPhase)) * 2.5f * scale).toFloat()
        val cloakFlutter = (sin(worldTime * 4.5 + walkPhase) * 3.5f * scale).toFloat()

        // Active Paladin / Buff Aura sigil ring under feet
        if (hasActiveAura) {
            val pulse = (0.85f + 0.15f * sin(worldTime * 6.0).toFloat())
            drawOval(
                color = GothicColors.AccentGold.copy(alpha = 0.25f),
                topLeft = Offset(feet.x - 32f * scale * pulse, feet.y - 13f * scale * pulse),
                size = Size(64f * scale * pulse, 26f * scale * pulse)
            )
            drawOval(
                color = GothicColors.AccentGold.copy(alpha = 0.85f),
                topLeft = Offset(feet.x - 30f * scale * pulse, feet.y - 12f * scale * pulse),
                size = Size(60f * scale * pulse, 24f * scale * pulse),
                style = Stroke(2.5f * scale)
            )
        }

        // Contact shadow
        drawOval(
            color = Color(0x88000000),
            topLeft = Offset(feet.x - 19f * scale, feet.y - 7f * scale),
            size = Size(38f * scale, 15f * scale)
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
            moveTo(feet.x - 6f * dir * scale, feet.y - 34f * scale - bob)
            lineTo(feet.x - (18f * dir + cloakFlutter * 0.6f) * scale, feet.y - 7f * scale)
            lineTo(feet.x - 2f * dir * scale, feet.y - 5f * scale)
            lineTo(feet.x + 5f * dir * scale, feet.y - 28f * scale - bob)
            close()
        }
        drawPath(cloakPath, color = cloakColor)
        drawPath(cloakPath, color = Color(0x55000000), style = Stroke(1.4f * scale))

        // Articulated Legs / Boots
        val legColor = when (heroClass) {
            HeroClass.PALADIN -> Color(0xFFCBD5E1)
            HeroClass.NECROMANCER -> Color(0xFF334155)
            HeroClass.SORCERESS -> Color(0xFF1D4ED8)
            else -> Color(0xFF574434)
        }
        drawLine(
            color = legColor,
            start = Offset(feet.x - 4f * scale, feet.y - 16f * scale - bob),
            end = Offset(feet.x - 5f * scale - stride * 0.7f, feet.y - 2f * scale),
            strokeWidth = 5.5f * scale,
            cap = StrokeCap.Round
        )
        drawLine(
            color = legColor,
            start = Offset(feet.x + 4f * scale, feet.y - 16f * scale - bob),
            end = Offset(feet.x + 5f * scale + stride * 0.7f, feet.y - 2f * scale),
            strokeWidth = 5.5f * scale,
            cap = StrokeCap.Round
        )

        // Armored Torso / Tunic
        val torsoTop = feet.y - 37f * scale - bob
        val armorPrimary = when (heroClass) {
            HeroClass.AMAZON -> Color(0xFFB45309)
            HeroClass.NECROMANCER -> Color(0xFFD6D3D1) // bone cuirass
            HeroClass.BARBARIAN -> Color(0xFFC28E6B) // bare muscular torso + warpaint
            HeroClass.SORCERESS -> Color(0xFF1D4ED8)
            HeroClass.PALADIN -> Color(0xFFE2E8F0)   // shining Zakarum plate
        }
        val armorTrim = when (heroClass) {
            HeroClass.AMAZON -> GothicColors.AccentGold
            HeroClass.NECROMANCER -> Color(0xFF10B981)
            HeroClass.BARBARIAN -> Color(0xFF991B1B)
            HeroClass.SORCERESS -> GothicColors.AccentGold
            HeroClass.PALADIN -> GothicColors.AccentGold
        }

        val torsoW = if (heroClass == HeroClass.BARBARIAN) 22f * scale else 18f * scale
        drawRoundRect(
            color = armorPrimary,
            topLeft = Offset(feet.x - torsoW / 2f, torsoTop),
            size = Size(torsoW, 21f * scale),
            cornerRadius = CornerRadius(5f * scale, 5f * scale)
        )
        drawRoundRect(
            color = armorTrim,
            topLeft = Offset(feet.x - torsoW / 2f, torsoTop),
            size = Size(torsoW, 21f * scale),
            cornerRadius = CornerRadius(5f * scale, 5f * scale),
            style = Stroke(1.8f * scale)
        )

        // Class-specific chest accents
        when (heroClass) {
            HeroClass.NECROMANCER -> {
                // Skeletal rib lines on bone armor
                for (i in 0..2) {
                    val ry = torsoTop + (6f + i * 4.5f) * scale
                    drawLine(Color(0xFF1F2937), Offset(feet.x - 6f * scale, ry), Offset(feet.x + 6f * scale, ry), 1.6f * scale)
                }
            }
            HeroClass.BARBARIAN -> {
                // Crimson diagonal war-strap & warpaint
                drawLine(Color(0xFF991B1B), Offset(feet.x - 9f * scale, torsoTop + 2f * scale), Offset(feet.x + 9f * scale, torsoTop + 18f * scale), 3.2f * scale)
            }
            HeroClass.PALADIN -> {
                // Zakarum golden cross on tabard
                drawLine(GothicColors.AccentGold, Offset(feet.x, torsoTop + 4f * scale), Offset(feet.x, torsoTop + 17f * scale), 2.4f * scale)
                drawLine(GothicColors.AccentGold, Offset(feet.x - 5f * scale, torsoTop + 9f * scale), Offset(feet.x + 5f * scale, torsoTop + 9f * scale), 2.4f * scale)
            }
            else -> {
                // Golden sash / belt buckle
                drawRect(armorTrim, Offset(feet.x - torsoW / 2f, torsoTop + 15f * scale), Size(torsoW, 3.5f * scale))
            }
        }

        // Shoulder Pauldrons
        val pauldronCol = if (heroClass == HeroClass.BARBARIAN) Color(0xFF6B4F3B) else armorTrim
        drawCircle(pauldronCol, radius = 5.2f * scale, center = Offset(feet.x - torsoW / 2f, torsoTop + 3f * scale))
        drawCircle(pauldronCol, radius = 5.2f * scale, center = Offset(feet.x + torsoW / 2f, torsoTop + 3f * scale))

        // Head & Signature Class Headgear
        val headCenter = Offset(feet.x, torsoTop - 8f * scale)
        val skinColor = when (heroClass) {
            HeroClass.NECROMANCER -> Color(0xFFD1D5DB) // pale deathly skin
            HeroClass.PALADIN -> Color(0xFF8D5524)
            else -> Color(0xFFE0AC69)
        }
        drawCircle(skinColor, radius = 7.8f * scale, center = headCenter)
        drawCircle(Color(0x88000000), radius = 7.8f * scale, center = headCenter, style = Stroke(1.4f * scale))

        when (heroClass) {
            HeroClass.AMAZON -> {
                // Flowing golden ponytail + winged Valkyrie circlet
                val hair = Path().apply {
                    moveTo(headCenter.x - 3f * dir * scale, headCenter.y - 5f * scale)
                    lineTo(headCenter.x - 14f * dir * scale, headCenter.y + 5f * scale + cloakFlutter * 0.4f)
                    lineTo(headCenter.x - 7f * dir * scale, headCenter.y + 7f * scale)
                    close()
                }
                drawPath(hair, Color(0xFFFACC15))
                drawLine(GothicColors.AccentGold, Offset(headCenter.x - 8f * scale, headCenter.y - 4f * scale), Offset(headCenter.x + 8f * scale, headCenter.y - 4f * scale), 2.5f * scale)
            }
            HeroClass.NECROMANCER -> {
                // Dark hooded shroud + glowing ghostly green eyes
                val hood = Path().apply {
                    moveTo(headCenter.x - 9f * scale, headCenter.y + 2f * scale)
                    lineTo(headCenter.x, headCenter.y - 11f * scale)
                    lineTo(headCenter.x + 9f * scale, headCenter.y + 2f * scale)
                    close()
                }
                drawPath(hood, Color(0xFF1A2E25))
                drawCircle(Color(0xFF34D399), 1.8f * scale, Offset(headCenter.x + 2.5f * dir * scale, headCenter.y - 1f * scale))
            }
            HeroClass.BARBARIAN -> {
                // Iron horned barbarian helm
                drawArc(Color(0xFF64748B), 180f, 180f, true, Offset(headCenter.x - 8f * scale, headCenter.y - 9f * scale), Size(16f * scale, 13f * scale))
                drawLine(Color(0xFFE5E7EB), Offset(headCenter.x - 7f * scale, headCenter.y - 5f * scale), Offset(headCenter.x - 13f * scale, headCenter.y - 14f * scale), 2.8f * scale, StrokeCap.Round)
                drawLine(Color(0xFFE5E7EB), Offset(headCenter.x + 7f * scale, headCenter.y - 5f * scale), Offset(headCenter.x + 13f * scale, headCenter.y - 14f * scale), 2.8f * scale, StrokeCap.Round)
            }
            HeroClass.SORCERESS -> {
                // Dark hair + floating golden arcane halo
                drawArc(Color(0xFF1F1622), 160f, 220f, true, Offset(headCenter.x - 8.5f * scale, headCenter.y - 9f * scale), Size(17f * scale, 14f * scale))
                drawOval(GothicColors.PortalBlue, Offset(headCenter.x - 9f * scale, headCenter.y - 13f * scale), Size(18f * scale, 5f * scale), style = Stroke(1.8f * scale))
            }
            HeroClass.PALADIN -> {
                // Crested Zakarum crusader great-helm
                drawArc(Color(0xFFE2E8F0), 170f, 200f, true, Offset(headCenter.x - 8.5f * scale, headCenter.y - 9f * scale), Size(17f * scale, 15f * scale))
                drawLine(GothicColors.AccentGold, Offset(headCenter.x, headCenter.y - 13f * scale), Offset(headCenter.x, headCenter.y - 1f * scale), 2.6f * scale)
            }
        }

        // Off-hand Shield (for Paladin / Amazon / Barbarian / Shield users)
        if (hasShield) {
            val shieldCenter = Offset(feet.x - 11f * dir * scale, torsoTop + 11f * scale)
            val shieldPath = Path().apply {
                moveTo(shieldCenter.x, shieldCenter.y - 9f * scale)
                lineTo(shieldCenter.x + 7f * scale, shieldCenter.y - 5f * scale)
                lineTo(shieldCenter.x + 5f * scale, shieldCenter.y + 8f * scale)
                lineTo(shieldCenter.x, shieldCenter.y + 12f * scale)
                lineTo(shieldCenter.x - 5f * scale, shieldCenter.y + 8f * scale)
                lineTo(shieldCenter.x - 7f * scale, shieldCenter.y - 5f * scale)
                close()
            }
            drawPath(shieldPath, if (heroClass == HeroClass.PALADIN) Color(0xFF1E3A8A) else Color(0xFF52525B))
            drawPath(shieldPath, GothicColors.AccentGold, style = Stroke(2f * scale))
            drawLine(GothicColors.AccentGold, Offset(shieldCenter.x, shieldCenter.y - 6f * scale), Offset(shieldCenter.x, shieldCenter.y + 8f * scale), 1.8f * scale)
        }

        // Main-hand Signature Weapon with Animated Swing Arc
        val hand = Offset(feet.x + 11f * dir * scale, torsoTop + 11f * scale)
        val swingAngleOffset = (-swingProgress * 1.45).toFloat() * dir
        when (weaponCategory) {
            ItemCategory.WEAPON_BOW -> {
                drawArc(
                    color = Color(0xFFD97706),
                    startAngle = if (facingRight) -65f else 115f,
                    sweepAngle = 130f,
                    useCenter = false,
                    topLeft = Offset(hand.x - 8f * scale, hand.y - 16f * scale),
                    size = Size(16f * scale, 32f * scale),
                    style = Stroke(3f * scale)
                )
            }
            ItemCategory.WEAPON_STAFF, ItemCategory.WEAPON_WAND -> {
                val tip = Offset(hand.x + (14f * dir + swingAngleOffset * 8f) * scale, hand.y - 22f * scale)
                drawLine(Color(0xFF78350F), Offset(hand.x, hand.y + 10f * scale), tip, 3.2f * scale, StrokeCap.Round)
                val orbColor = if (heroClass == HeroClass.NECROMANCER) Color(0xFF34D399) else Color(0xFF60A5FA)
                drawCircle(orbColor.copy(alpha = 0.4f), 8f * scale, tip)
                drawCircle(orbColor, 4.2f * scale, tip)
            }
            ItemCategory.WEAPON_AXE -> {
                val tip = Offset(hand.x + (17f * dir + swingAngleOffset * 14f) * scale, hand.y - (14f - swingProgress.toFloat() * 20f) * scale)
                drawLine(Color(0xFF78350F), hand, tip, 3.2f * scale, StrokeCap.Round)
                drawCircle(Color(0xFFE2E8F0), 6.5f * scale, tip)
                drawCircle(GothicColors.AccentGold, 6.5f * scale, tip, style = Stroke(1.5f * scale))
            }
            ItemCategory.WEAPON_JAVELIN, ItemCategory.WEAPON_POLEARM -> {
                val tip = Offset(hand.x + 22f * dir * scale, hand.y - (18f - swingProgress.toFloat() * 14f) * scale)
                drawLine(Color(0xFF92400E), Offset(hand.x - 8f * dir * scale, hand.y + 8f * scale), tip, 2.8f * scale, StrokeCap.Round)
                drawCircle(Color(0xFFFDE047), 3.6f * scale, tip)
            }
            else -> {
                // Gleaming Sword / Scepter
                val tip = Offset(hand.x + (18f * dir + swingAngleOffset * 12f) * scale, hand.y - (17f - swingProgress.toFloat() * 22f) * scale)
                drawLine(Color(0xFFF1F5F9), hand, tip, 3.6f * scale, StrokeCap.Round)
                drawLine(GothicColors.AccentGold, Offset(hand.x - 4f * scale, hand.y), Offset(hand.x + 4f * scale, hand.y), 3f * scale)
            }
        }
    }

    fun DrawScope.drawDetailedMinion(
        feet: Offset,
        minion: ActiveMinion,
        worldTime: Double
    ) {
        drawOval(Color(0x66000000), Offset(feet.x - 14f, feet.y - 5f), Size(28f, 11f))
        when (minion.kind) {
            "skeleton" -> {
                // Ribcage + skull + rusty blade
                drawLine(Color(0xFFE5E7EB), Offset(feet.x, feet.y - 26f), Offset(feet.x, feet.y - 6f), 4f)
                for (i in 0..2) {
                    val y = feet.y - 22f + i * 4f
                    drawLine(Color(0xFFD6D3D1), Offset(feet.x - 7f, y), Offset(feet.x + 7f, y), 2f)
                }
                drawCircle(Color(0xFFF5F5F4), 6.5f, Offset(feet.x, feet.y - 31f))
                drawCircle(Color(0xFF10B981), 1.6f, Offset(feet.x + 2f, feet.y - 31f))
                drawLine(Color(0xFF94A3B8), Offset(feet.x + 7f, feet.y - 16f), Offset(feet.x + 17f, feet.y - 28f), 2.8f)
            }
            "golem" -> {
                // Hulking Clay Golem with glowing amber core
                drawRoundRect(Color(0xFF92400E), Offset(feet.x - 14f, feet.y - 34f), Size(28f, 28f), CornerRadius(7f, 7f))
                drawCircle(Color(0xFFB45309), 9f, Offset(feet.x, feet.y - 39f))
                drawCircle(Color(0xFFFACC15), 3f, Offset(feet.x, feet.y - 22f))
                drawRoundRect(Color(0xFF451A03), Offset(feet.x - 14f, feet.y - 34f), Size(28f, 28f), CornerRadius(7f, 7f), style = Stroke(2f))
            }
            "valkyrie" -> {
                // Radiant Golden Valkyrie
                drawRoundRect(Color(0xFFEAB308), Offset(feet.x - 9f, feet.y - 32f), Size(18f, 22f), CornerRadius(4f, 4f))
                drawCircle(Color(0xFFFEF08A), 7.5f, Offset(feet.x, feet.y - 38f))
                drawLine(Color.White, Offset(feet.x - 12f, feet.y - 42f), Offset(feet.x - 4f, feet.y - 38f), 3f)
                drawLine(Color.White, Offset(feet.x + 12f, feet.y - 42f), Offset(feet.x + 4f, feet.y - 38f), 3f)
                drawLine(Color(0xFFFDE047), Offset(feet.x + 9f, feet.y - 12f), Offset(feet.x + 18f, feet.y - 42f), 3f)
            }
            else -> {
                // Mercenary Companion with Holy Freeze frost ring
                val pulse = 0.9f + 0.1f * sin(worldTime * 5.0).toFloat()
                drawOval(Color(0x5538BDF8), Offset(feet.x - 22f * pulse, feet.y - 9f * pulse), Size(44f * pulse, 18f * pulse), style = Stroke(2.2f))
                drawRoundRect(Color(0xFF1D4ED8), Offset(feet.x - 9f, feet.y - 32f), Size(18f, 22f), CornerRadius(5f, 5f))
                drawCircle(Color(0xFFE2E8F0), 7.5f, Offset(feet.x, feet.y - 39f))
                drawLine(Color(0xFFCBD5E1), Offset(feet.x + 9f, feet.y - 8f), Offset(feet.x + 17f, feet.y - 44f), 3.2f)
            }
        }
    }

    fun DrawScope.drawDetailedMonster(
        feet: Offset,
        m: ActiveMonster,
        worldTime: Double
    ) {
        val sc = m.archetype.scale
        val wobble = (sin(worldTime * 5.5 + m.x) * 2.5f * sc).toFloat()
        val bodyTint = when {
            m.chillTimer > 0.0 -> Color(0xFF38BDF8)
            m.poisonTimer > 0.0 -> Color(0xFF22C55E)
            else -> Color(m.archetype.bodyColorHex)
        }
        val accentTint = Color(m.archetype.accentColorHex)

        // Shadow
        drawOval(Color(0x80000000), Offset(feet.x - 18f * sc, feet.y - 6f * sc), Size(36f * sc, 13f * sc))

        // Elite / Champion / Boss ground aura
        if (m.archetype.isBoss || m.isUniqueElite || m.isChampion) {
            val auraCol = when {
                m.archetype.isBoss -> Color(0xDDDC2626)
                m.isUniqueElite -> GothicColors.AccentGold
                else -> Color(0xFF60A5FA)
            }
            drawOval(auraCol, Offset(feet.x - 26f * sc, feet.y - 10f * sc), Size(52f * sc, 21f * sc), style = Stroke(3f))
        }

        when (m.archetype.id) {
            "diablo" -> {
                // Iconic Prime Evil: massive crimson body, curving obsidian horns, bone spines, blazing eyes
                val body = Path().apply {
                    moveTo(feet.x - 20f * sc, feet.y - 6f * sc)
                    lineTo(feet.x - 26f * sc, feet.y - 34f * sc)
                    lineTo(feet.x, feet.y - 46f * sc)
                    lineTo(feet.x + 26f * sc, feet.y - 34f * sc)
                    lineTo(feet.x + 20f * sc, feet.y - 6f * sc)
                    close()
                }
                drawPath(body, bodyTint)
                drawPath(body, Color.Black, style = Stroke(2.5f))
                // Dorsal spikes & huge curving horns
                drawLine(Color(0xFF18181B), Offset(feet.x - 12f * sc, feet.y - 44f * sc), Offset(feet.x - 28f * sc, feet.y - 64f * sc), 5f, StrokeCap.Round)
                drawLine(Color(0xFF18181B), Offset(feet.x + 12f * sc, feet.y - 44f * sc), Offset(feet.x + 28f * sc, feet.y - 64f * sc), 5f, StrokeCap.Round)
                drawCircle(Color(0xFF991B1B), 14f * sc, Offset(feet.x, feet.y - 44f * sc))
                drawCircle(Color(0xFFFDE047), 3.2f * sc, Offset(feet.x - 5f * sc, feet.y - 45f * sc))
                drawCircle(Color(0xFFFDE047), 3.2f * sc, Offset(feet.x + 5f * sc, feet.y - 45f * sc))
            }
            "andariel" -> {
                // Spider-maiden with 4 arching emerald back pincers
                for (side in listOf(-1f, 1f)) {
                    drawLine(Color(0xFF14532D), Offset(feet.x, feet.y - 30f * sc), Offset(feet.x + side * 30f * sc, feet.y - 54f * sc + wobble), 4.5f, StrokeCap.Round)
                    drawLine(Color(0xFF4ADE80), Offset(feet.x, feet.y - 24f * sc), Offset(feet.x + side * 26f * sc, feet.y - 38f * sc - wobble), 3.5f, StrokeCap.Round)
                }
                drawRoundRect(bodyTint, Offset(feet.x - 11f * sc, feet.y - 38f * sc), Size(22f * sc, 30f * sc), CornerRadius(8f, 8f))
                drawCircle(accentTint, 10f * sc, Offset(feet.x, feet.y - 46f * sc))
                drawCircle(Color(0xFFEF4444), 2.5f * sc, Offset(feet.x - 3f * sc, feet.y - 46f * sc))
                drawCircle(Color(0xFFEF4444), 2.5f * sc, Offset(feet.x + 3f * sc, feet.y - 46f * sc))
            }
            "mephisto" -> {
                // Floating skeletal Lord of Hatred with misty spectral tail & glowing skull
                val floatY = sin(worldTime * 3.5).toFloat() * 5f
                val mist = Path().apply {
                    moveTo(feet.x, feet.y - 4f)
                    lineTo(feet.x - 16f * sc, feet.y - 34f * sc + floatY)
                    lineTo(feet.x + 16f * sc, feet.y - 34f * sc + floatY)
                    close()
                }
                drawPath(mist, Color(0x990E7490))
                drawCircle(Color(0xFFE0F2FE), 13f * sc, Offset(feet.x, feet.y - 44f * sc + floatY))
                drawCircle(Color(0xFF38BDF8), 3.5f * sc, Offset(feet.x - 4f * sc, feet.y - 44f * sc + floatY))
                drawCircle(Color(0xFF38BDF8), 3.5f * sc, Offset(feet.x + 4f * sc, feet.y - 44f * sc + floatY))
            }
            "duriel", "baal" -> {
                // Armored arachnid/demonic overlord with jagged tendrils & carapace
                for (i in -2..2) {
                    if (i == 0) continue
                    drawLine(accentTint, Offset(feet.x, feet.y - 24f * sc), Offset(feet.x + i * 14f * sc, feet.y - 8f * sc + wobble), 4f, StrokeCap.Round)
                }
                drawOval(bodyTint, Offset(feet.x - 18f * sc, feet.y - 42f * sc), Size(36f * sc, 32f * sc))
                drawCircle(accentTint, 11f * sc, Offset(feet.x, feet.y - 48f * sc))
                drawCircle(Color(0xFFFACC15), 2.8f * sc, Offset(feet.x - 4f * sc, feet.y - 49f * sc))
                drawCircle(Color(0xFFFACC15), 2.8f * sc, Offset(feet.x + 4f * sc, feet.y - 49f * sc))
            }
            "hell_bovine", "cow_king" -> {
                // Standing spotted Hell Bovine wielding giant poleaxe!
                drawRoundRect(Color(0xFFF5F5F4), Offset(feet.x - 11f * sc, feet.y - 34f * sc), Size(22f * sc, 26f * sc), CornerRadius(6f, 6f))
                drawCircle(Color(0xFF1C1917), 5f * sc, Offset(feet.x - 4f * sc, feet.y - 24f * sc))
                drawCircle(Color(0xFF1C1917), 4f * sc, Offset(feet.x + 5f * sc, feet.y - 16f * sc))
                drawCircle(Color(0xFFF5F5F4), 9f * sc, Offset(feet.x, feet.y - 41f * sc))
                drawLine(Color(0xFF78716C), Offset(feet.x - 7f * sc, feet.y - 47f * sc), Offset(feet.x - 14f * sc, feet.y - 54f * sc), 3f)
                drawLine(Color(0xFF78716C), Offset(feet.x + 7f * sc, feet.y - 47f * sc), Offset(feet.x + 14f * sc, feet.y - 54f * sc), 3f)
                // Giant Halberd
                drawLine(Color(0xFF92400E), Offset(feet.x + 12f * sc, feet.y - 4f * sc), Offset(feet.x + 20f * sc, feet.y - 50f * sc), 3.5f)
                drawRect(Color(0xFFCBD5E1), Offset(feet.x + 15f * sc, feet.y - 52f * sc), Size(11f * sc, 10f * sc))
                if (m.archetype.id == "cow_king") {
                    drawRect(GothicColors.AccentGold, Offset(feet.x - 7f * sc, feet.y - 55f * sc), Size(14f * sc, 6f * sc))
                }
            }
            else -> {
                // Articulated standard monsters (Fallen, Zombie, Skeleton Archer, Goatman, Venom Lord, etc.)
                drawRoundRect(
                    color = bodyTint,
                    topLeft = Offset(feet.x - 10f * sc, feet.y - 30f * sc + wobble * 0.4f),
                    size = Size(20f * sc, 22f * sc),
                    cornerRadius = CornerRadius(6f * sc, 6f * sc)
                )
                drawRoundRect(
                    color = Color.Black,
                    topLeft = Offset(feet.x - 10f * sc, feet.y - 30f * sc + wobble * 0.4f),
                    size = Size(20f * sc, 22f * sc),
                    cornerRadius = CornerRadius(6f * sc, 6f * sc),
                    style = Stroke(1.8f)
                )
                drawCircle(accentTint, 7.5f * sc, Offset(feet.x, feet.y - 36f * sc + wobble * 0.4f))
                drawCircle(Color.Black, 7.5f * sc, Offset(feet.x, feet.y - 36f * sc + wobble * 0.4f), style = Stroke(1.6f))
                // Glowing menacing eyes
                drawCircle(Color(0xFFFDE047), 1.8f * sc, Offset(feet.x - 2.5f * sc, feet.y - 37f * sc + wobble * 0.4f))
                drawCircle(Color(0xFFFDE047), 1.8f * sc, Offset(feet.x + 2.5f * sc, feet.y - 37f * sc + wobble * 0.4f))
                // Horns or weapon silhouette
                if (m.archetype.isRanged) {
                    drawArc(Color(0xFFD97706), -60f, 120f, false, Offset(feet.x + 6f * sc, feet.y - 34f * sc), Size(10f * sc, 22f * sc), style = Stroke(2.5f))
                } else {
                    drawLine(Color(0xFFCBD5E1), Offset(feet.x + 10f * sc, feet.y - 20f * sc), Offset(feet.x + 19f * sc, feet.y - 32f * sc), 3f, StrokeCap.Round)
                }
            }
        }
    }

    // Campfire Hero Showcase for Landscape Title & Character Creation Screens
    fun DrawScope.drawCampfireHeroScene(
        heroClass: HeroClass,
        timeSec: Double
    ) {
        if (size.width <= 1f || size.height <= 1f) return
        val cx = size.width * 0.5f
        val groundY = size.height * 0.78f
        val flicker = 0.88f + 0.12f * sin(timeSec * 9.0).toFloat()

        // Night sky & warm campfire ground glow
        val fireCenter = Offset(cx + size.width * 0.2f, groundY + 12f)
        val glowRadius = (size.minDimension * 0.78f * flicker).coerceAtLeast(10f)
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x66F97316), Color(0x337C2D12), Color(0xFF0A080C)),
                center = fireCenter,
                radius = glowRadius
            )
        )

        // Stone campfire ring
        drawOval(Color(0xFF1F1B18), Offset(cx - size.width * 0.38f, groundY - 12f), Size(size.width * 0.76f, 44f))
        drawOval(GothicColors.BorderGold.copy(alpha = 0.35f), Offset(cx - size.width * 0.38f, groundY - 12f), Size(size.width * 0.76f, 44f), style = Stroke(2f))

        // Animated Campfire logs & flames on right side
        drawLine(Color(0xFF5C3A21), Offset(fireCenter.x - 24f, fireCenter.y + 4f), Offset(fireCenter.x + 24f, fireCenter.y - 6f), 8f, StrokeCap.Round)
        drawLine(Color(0xFF452815), Offset(fireCenter.x - 22f, fireCenter.y - 6f), Offset(fireCenter.x + 22f, fireCenter.y + 5f), 8f, StrokeCap.Round)

        val flamePath = Path().apply {
            moveTo(fireCenter.x - 16f, fireCenter.y)
            lineTo(fireCenter.x - 6f, fireCenter.y - 34f * flicker)
            lineTo(fireCenter.x + 2f, fireCenter.y - 22f)
            lineTo(fireCenter.x + 10f, fireCenter.y - 42f * flicker)
            lineTo(fireCenter.x + 16f, fireCenter.y)
            close()
        }
        drawPath(flamePath, Color(0xFFF97316))
        drawCircle(Color(0xFFFDE047), 10f * flicker, Offset(fireCenter.x, fireCenter.y - 12f))

        // Rising embers
        for (i in 0..7) {
            val phase = ((timeSec * 0.65 + i * 0.17) % 1.0).toFloat()
            val ex = fireCenter.x + sin(timeSec * 2.5 + i * 1.4).toFloat() * 26f
            val ey = fireCenter.y - 14f - phase * (size.height * 0.55f)
            drawCircle(Color(0xFFFBBF24).copy(alpha = (1f - phase) * 0.9f), 2.8f * (1f - phase * 0.5f), Offset(ex, ey))
        }

        // Showcase Hero standing beside the campfire at heroic 2.3x scale!
        val weapon = when (heroClass) {
            HeroClass.AMAZON -> ItemCategory.WEAPON_JAVELIN
            HeroClass.NECROMANCER -> ItemCategory.WEAPON_WAND
            HeroClass.BARBARIAN -> ItemCategory.WEAPON_AXE
            HeroClass.SORCERESS -> ItemCategory.WEAPON_STAFF
            HeroClass.PALADIN -> ItemCategory.WEAPON_SCEPTER
        }
        val showShield = heroClass == HeroClass.PALADIN || heroClass == HeroClass.AMAZON
        val previewScale = (size.minDimension / 165f).coerceIn(1.3f, 2.5f)
        drawDetailedHero(
            feet = Offset(cx - size.width * 0.12f, groundY + 6f),
            heroClass = heroClass,
            facingRight = true,
            walkPhase = sin(timeSec * 1.8) * 0.15,
            swingProgress = 0.0,
            hasShield = showShield,
            weaponCategory = weapon,
            hasActiveAura = heroClass == HeroClass.PALADIN,
            worldTime = timeSec,
            scale = previewScale
        )
    }
}
