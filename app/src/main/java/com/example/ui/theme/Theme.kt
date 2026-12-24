package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val LightColors = lightColorScheme(
    primary = ForgeAmber,
    onPrimary = OnForgeAmber,
    primaryContainer = ForgeAmberContainer,
    onPrimaryContainer = OnForgeAmberContainer,
    secondary = SteelSlate,
    onSecondary = OnSteelSlate,
    secondaryContainer = SteelSlateContainer,
    onSecondaryContainer = OnSteelSlateContainer,
    tertiary = WorkshopEmerald,
    onTertiary = OnWorkshopEmerald,
    tertiaryContainer = WorkshopEmeraldContainer,
    onTertiaryContainer = OnWorkshopEmeraldContainer,
    background = ConcreteBackground,
    onBackground = InkText,
    surface = CardSurface,
    onSurface = InkText,
    surfaceVariant = CardSurfaceVariant,
    onSurfaceVariant = MutedInk,
    outline = CardBorder,
    outlineVariant = CardSurfaceVariant,
    error = StatusCancelledFg,
    onError = OnForgeAmber,
    errorContainer = StatusCancelledBg,
    onErrorContainer = StatusCancelledFg,
)

private val DarkColors = darkColorScheme(
    primary = ForgeAmberLight,
    onPrimary = OnForgeAmberContainer,
    primaryContainer = ForgeAmber,
    onPrimaryContainer = OnForgeAmber,
    secondary = SteelSlateContainer,
    onSecondary = SteelSlate,
    secondaryContainer = SteelSlateLight,
    onSecondaryContainer = DarkInk,
    tertiary = WorkshopEmeraldContainer,
    onTertiary = OnWorkshopEmeraldContainer,
    tertiaryContainer = WorkshopEmerald,
    onTertiaryContainer = OnWorkshopEmerald,
    background = DarkBackground,
    onBackground = DarkInk,
    surface = DarkSurface,
    onSurface = DarkInk,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkMutedInk,
    outline = DarkBorder,
    outlineVariant = DarkSurfaceVariant,
    error = StatusCancelledBg,
    onError = StatusCancelledFg,
    errorContainer = StatusCancelledFg,
    onErrorContainer = StatusCancelledBg,
)

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun ShivamWeldingTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colors = if (darkTheme) DarkColors else LightColors
    MaterialTheme(
        colorScheme = colors,
        typography = AppTypography,
        shapes = AppShapes,
        content = content,
    )
}
