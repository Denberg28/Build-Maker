package com.denberg28.buildmaker.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// UI — Theme colors
// Authoritative palette for Build Maker. Edit these tokens to adjust brand, accent, and status contrast
// across both light and dark themes. Check text contrast (>= 4.5:1) after changing surface/primary pairs.
object BuildMakerColors {
    val BlueprintNavy = Color(0xFF0F2942)
    val BlueprintTeal = Color(0xFF0E7490)
    val AccentAmber = Color(0xFFD97706)
    val SurfaceLight = Color(0xFFF8FAFC)
    val CardLight = Color(0xFFFFFFFF)
    val SurfaceDark = Color(0xFF0B1220)
    val CardDark = Color(0xFF132033)
    val StatusPass = Color(0xFF15803D)
    val StatusWarn = Color(0xFFB45309)
    val StatusError = Color(0xFFB91C1C)
    val CanvasGridLight = Color(0xFFE2E8F0)
    val CanvasGridDark = Color(0xFF1E324B)
}

// UI — Spacing
// Padding adds room inside cards/buttons (dp); gap/spacing adds room outside between siblings (dp).
object BuildMakerSpacing {
    val ScreenHorizontalPadding = 16.dp
    val ScreenVerticalPadding = 12.dp
    val CardPadding = 14.dp
    val SectionGap = 14.dp
    val ItemGap = 8.dp
    val ChipGap = 6.dp
    val CardCornerRadius = 12.dp
}

// UI — Typography
// Adjust font size (sp) and weight here to change hierarchy app-wide without editing individual screens.
val BuildMakerTypography = Typography(
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 21.sp,
        lineHeight = 28.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp
    )
)

private val LightColorScheme = lightColorScheme(
    primary = BuildMakerColors.BlueprintNavy,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD6E6F5),
    onPrimaryContainer = BuildMakerColors.BlueprintNavy,
    secondary = BuildMakerColors.BlueprintTeal,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFCFFAFE),
    onSecondaryContainer = Color(0xFF164E63),
    tertiary = BuildMakerColors.AccentAmber,
    onTertiary = Color.White,
    background = BuildMakerColors.SurfaceLight,
    onBackground = Color(0xFF0F172A),
    surface = BuildMakerColors.CardLight,
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFE2E8F0),
    onSurfaceVariant = Color(0xFF334155),
    error = BuildMakerColors.StatusError
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF7DD3FC),
    onPrimary = Color(0xFF082F49),
    primaryContainer = Color(0xFF163A59),
    onPrimaryContainer = Color(0xFFE0F2FE),
    secondary = Color(0xFF22D3EE),
    onSecondary = Color(0xFF083344),
    secondaryContainer = Color(0xFF164E63),
    onSecondaryContainer = Color(0xFFCFFAFE),
    tertiary = Color(0xFFFBBF24),
    onTertiary = Color(0xFF451A03),
    background = BuildMakerColors.SurfaceDark,
    onBackground = Color(0xFFF1F5F9),
    surface = BuildMakerColors.CardDark,
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = Color(0xFF1E293B),
    onSurfaceVariant = Color(0xFFCBD5E1),
    error = Color(0xFFFCA5A5)
)

@Composable
fun BuildMakerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
        typography = BuildMakerTypography,
        content = content
    )
}
