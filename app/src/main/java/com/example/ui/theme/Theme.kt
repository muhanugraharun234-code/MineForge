package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val CraftVaultDarkColorScheme = darkColorScheme(
    primary = ElectricBlue,
    onPrimary = DeepObsidian,
    primaryContainer = DeepRoyalBlue,
    onPrimaryContainer = TextPrimary,
    secondary = RgbCyan,
    onSecondary = DeepObsidian,
    secondaryContainer = ElevatedBlueSurface,
    onSecondaryContainer = IceBlueGlow,
    tertiary = RgbMagenta,
    onTertiary = TextPrimary,
    tertiaryContainer = RgbViolet,
    onTertiaryContainer = TextPrimary,
    background = DeepObsidian,
    onBackground = TextPrimary,
    surface = MidnightNavy,
    onSurface = TextPrimary,
    surfaceVariant = CardBlueSurface,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = DeepObsidian,
    surfaceContainerLow = MidnightNavy,
    surfaceContainer = CardBlueSurface,
    surfaceContainerHigh = ElevatedBlueSurface,
    surfaceContainerHighest = ColorTokens.SurfaceHighest,
    outline = OutlineBlue,
    outlineVariant = ColorTokens.OutlineSubtle,
    error = ErrorCrimson,
    onError = TextPrimary
)

private object ColorTokens {
    val SurfaceHighest = androidx.compose.ui.graphics.Color(0xFF1D2F5E)
    val OutlineSubtle = androidx.compose.ui.graphics.Color(0xFF1A2950)
}

val CraftVaultShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun CraftVaultTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = CraftVaultDarkColorScheme,
        typography = CraftVaultTypography,
        shapes = CraftVaultShapes,
        content = content
    )
}
