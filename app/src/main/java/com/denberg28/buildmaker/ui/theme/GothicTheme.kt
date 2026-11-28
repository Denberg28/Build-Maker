package com.denberg28.buildmaker.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.denberg28.buildmaker.model.ItemRarity

// UI — Theme colors (Gothic Sanctuary palette)
// Authoritative dark-fantasy colors and Diablo II item rarity colors.
// Edit these tokens to adjust global contrast, life/mana orb tones, or rarity highlights.
object GothicColors {
    val ObsidianBg = Color(0xFF0A090C)
    val PanelDark = Color(0xFF151218)
    val PanelElevated = Color(0xFF1E1A22)
    val BorderGold = Color(0xFF8C6D32)
    val AccentGold = Color(0xFFD4AF37)
    val ParchmentText = Color(0xFFEAE0CC)
    val MutedText = Color(0xFFA89F91)

    val LifeCrimson = Color(0xFFB91C1C)
    val LifeBright = Color(0xFFEF4444)
    val ManaSapphire = Color(0xFF1D4ED8)
    val ManaBright = Color(0xFF3B82F6)
    val StaminaGold = Color(0xFFEAB308)
    val XpAmber = Color(0xFFD97706)
    val PoisonGreen = Color(0xFF22C55E)
    val PortalBlue = Color(0xFF38BDF8)

    // Authentic Diablo II Item Rarity Colors
    val RarityNormal = Color(0xFFF3F4F6)
    val RaritySuperior = Color(0xFFD1D5DB)
    val RarityMagic = Color(0xFF60A5FA)
    val RarityRare = Color(0xFFFACC15)
    val RaritySet = Color(0xFF4ADE80)
    val RarityUnique = Color(0xFFD9A75B)
    val RarityRune = Color(0xFFFB923C)
    val RarityGem = Color(0xFF34D399)
    val RarityCharm = Color(0xFFA78BFA)
    val RarityQuest = Color(0xFFFDE047)

    fun forRarity(rarity: ItemRarity): Color = when (rarity) {
        ItemRarity.NORMAL -> RarityNormal
        ItemRarity.SUPERIOR -> RaritySuperior
        ItemRarity.MAGIC -> RarityMagic
        ItemRarity.RARE -> RarityRare
        ItemRarity.SET -> RaritySet
        ItemRarity.UNIQUE -> RarityUnique
        ItemRarity.RUNE -> RarityRune
        ItemRarity.GEM -> RarityGem
        ItemRarity.CHARM -> RarityCharm
        ItemRarity.CONSUMABLE -> Color(0xFFE2E8F0)
        ItemRarity.QUEST -> RarityQuest
    }
}

// UI — Spacing
// Padding adds room inside panels (dp); gap adds room outside between sibling elements (dp).
object GothicSpacing {
    val PanelPadding = 12.dp
    val SectionGap = 10.dp
    val ItemGap = 6.dp
    val CornerRadius = 8.dp
}

// UI — Typography
// Serif display headlines evoke gothic parchment while monospace numbers keep stats crisp.
val GothicTypography = Typography(
    headlineSmall = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        color = GothicColors.AccentGold
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Bold,
        fontSize = 15.sp,
        lineHeight = 20.sp,
        color = GothicColors.ParchmentText
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        color = GothicColors.ParchmentText
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        color = GothicColors.ParchmentText
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 11.sp,
        lineHeight = 15.sp,
        color = GothicColors.MutedText
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        color = GothicColors.ParchmentText
    )
)

private val SanctuaryDarkScheme = darkColorScheme(
    primary = GothicColors.AccentGold,
    onPrimary = Color(0xFF1A1205),
    primaryContainer = Color(0xFF3B2D14),
    onPrimaryContainer = GothicColors.ParchmentText,
    secondary = GothicColors.LifeCrimson,
    onSecondary = Color.White,
    tertiary = GothicColors.ManaSapphire,
    onTertiary = Color.White,
    background = GothicColors.ObsidianBg,
    onBackground = GothicColors.ParchmentText,
    surface = GothicColors.PanelDark,
    onSurface = GothicColors.ParchmentText,
    surfaceVariant = GothicColors.PanelElevated,
    onSurfaceVariant = GothicColors.MutedText,
    outline = GothicColors.BorderGold,
    error = GothicColors.LifeBright
)

@Composable
fun GothicSanctuaryTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = SanctuaryDarkScheme,
        typography = GothicTypography,
        content = content
    )
}
