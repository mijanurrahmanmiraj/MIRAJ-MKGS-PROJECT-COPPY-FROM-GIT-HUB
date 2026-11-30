package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class PortalExtendedColors(
    val cardBorder: Color,
    val subtleSurface: Color,
    val softBlueCard: Color,
    val softBlueBorder: Color,
    val softRoseCard: Color,
    val roseAccent: Color,
    val mutedText: Color,
    val navyAction: Color,
    val onNavyAction: Color,
    val orangeAction: Color,
    val onOrangeAction: Color,
    val emerald: Color,
    val emeraldTint: Color,
    val goldAccent: Color,
    val navBarBackground: Color,
    val activeNavPill: Color
)

val LightExtendedColors = PortalExtendedColors(
    cardBorder = SoftBorderLight,
    subtleSurface = SubtleSurfaceLight,
    softBlueCard = SoftBlueTint,
    softBlueBorder = SoftBlueBorder,
    softRoseCard = SoftRoseTint,
    roseAccent = RoseAccent,
    mutedText = InkMuted,
    navyAction = DeepNavy,
    onNavyAction = CrispWhite,
    orangeAction = BurntOrange,
    onOrangeAction = CrispWhite,
    emerald = EmeraldGreen,
    emeraldTint = EmeraldTint,
    goldAccent = WarmGold,
    navBarBackground = CrispWhite,
    activeNavPill = Color(0xFFE0ECFF)
)

val DarkExtendedColors = PortalExtendedColors(
    cardBorder = DarkBorder,
    subtleSurface = DarkCardElevated,
    softBlueCard = Color(0xFF15243B),
    softBlueBorder = Color(0xFF263F66),
    softRoseCard = Color(0xFF2D1722),
    roseAccent = Color(0xFFFB7185),
    mutedText = DarkInkMuted,
    navyAction = Color(0xFF1D4ED8),
    onNavyAction = CrispWhite,
    orangeAction = Color(0xFFF97316),
    onOrangeAction = CrispWhite,
    emerald = Color(0xFF22C55E),
    emeraldTint = Color(0xFF112D21),
    goldAccent = WarmGold,
    navBarBackground = DarkCard,
    activeNavPill = Color(0xFF1E3A5F)
)

val LocalPortalColors = staticCompositionLocalOf { LightExtendedColors }

private val LightColorScheme = lightColorScheme(
    primary = DeepNavy,
    onPrimary = CrispWhite,
    primaryContainer = SoftBlueTint,
    onPrimaryContainer = DeepNavy,
    secondary = BurntOrange,
    onSecondary = CrispWhite,
    secondaryContainer = BurntOrangeLight,
    onSecondaryContainer = BurntOrange,
    tertiary = EmeraldGreen,
    onTertiary = CrispWhite,
    background = LightGrayCanvas,
    onBackground = InkPrimary,
    surface = CrispWhite,
    onSurface = InkPrimary,
    surfaceVariant = SubtleSurfaceLight,
    onSurfaceVariant = InkSecondary,
    outline = SoftBorderLight
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF60A5FA),
    onPrimary = DeepNavy,
    primaryContainer = DarkCardElevated,
    onPrimaryContainer = DarkInkPrimary,
    secondary = Color(0xFFFB923C),
    onSecondary = Color(0xFF1F0C02),
    secondaryContainer = Color(0xFF3A1D0D),
    onSecondaryContainer = Color(0xFFFDBA74),
    tertiary = Color(0xFF34D399),
    onTertiary = Color(0xFF042F1E),
    background = DarkCanvas,
    onBackground = DarkInkPrimary,
    surface = DarkCard,
    onSurface = DarkInkPrimary,
    surfaceVariant = DarkCardElevated,
    onSurfaceVariant = DarkInkSecondary,
    outline = DarkBorder
)

val PortalShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp)
)

@Composable
fun SchoolPortalTheme(
    darkTheme: Boolean = false,
    isBangla: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors

    CompositionLocalProvider(LocalPortalColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = schoolTypography(isBangla),
            shapes = PortalShapes,
            content = content
        )
    }
}
